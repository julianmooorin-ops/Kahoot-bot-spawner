package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.GameHistory
import com.example.data.GameHistoryRepository
import com.example.network.JsEvaluator
import com.example.network.KahootSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameHistoryRepository
    val historyList: StateFlow<List<GameHistory>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = GameHistoryRepository(database.gameHistoryDao())
        historyList = repository.allHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    private val jsEvaluator = JsEvaluator(application)
    private val activeSessions = mutableListOf<KahootSession>()

    val isSpawning = MutableStateFlow(false)
    val botStates = mutableStateMapOf<String, String>()
    val consoleLogs = mutableStateListOf<String>()

    fun addLog(msg: String) {
        viewModelScope.launch(Dispatchers.Main) {
            // Keep logs within reasonable size (e.g. 100 entries) to avoid memory bloating
            if (consoleLogs.size > 100) {
                consoleLogs.removeAt(consoleLogs.size - 1)
            }
            consoleLogs.add(0, msg)
        }
    }

    fun spawnBots(pin: String, prefix: String, count: Int) {
        if (isSpawning.value) return
        isSpawning.value = true
        consoleLogs.clear()
        botStates.clear()
        activeSessions.clear()

        addLog("Initiating spawn of $count bots with prefix '$prefix' on game PIN $pin...")

        viewModelScope.launch(Dispatchers.IO) {
            val sessionsToStart = mutableListOf<KahootSession>()
            for (i in 1..count) {
                val botName = if (count == 1) prefix else "$prefix$i"
                viewModelScope.launch(Dispatchers.Main) {
                    botStates[botName] = "Init"
                }

                val session = KahootSession(
                    context = getApplication(),
                    gamePin = pin,
                    nickname = botName,
                    jsEvaluator = jsEvaluator,
                    onStateChange = { state ->
                        viewModelScope.launch(Dispatchers.Main) {
                            botStates[botName] = state
                        }
                    },
                    onLog = { log ->
                        addLog(log)
                    }
                )
                sessionsToStart.add(session)
                activeSessions.add(session)
            }

            // Start bots with small delays to mimic natural join & protect connection pool
            sessionsToStart.forEachIndexed { _, session ->
                if (!isSpawning.value) return@forEachIndexed
                session.start()
                kotlinx.coroutines.delay(150)
            }
        }
    }

    fun stopSpawning(pin: String, prefix: String, count: Int) {
        if (!isSpawning.value) return
        isSpawning.value = false
        addLog("Stopping and disconnecting all bots...")

        viewModelScope.launch(Dispatchers.IO) {
            activeSessions.forEach {
                it.close()
            }
            activeSessions.clear()
            addLog("All bots disconnected.")

            // Log details into history
            val successCount = botStates.values.count { it == "Joined" }
            val status = if (successCount > 0) "Completed" else "Failed"
            val summaryLogs = "Spawned $successCount / $count bots successfully."

            repository.insert(
                GameHistory(
                    gamePin = pin,
                    botCount = count,
                    botNamePrefix = prefix,
                    status = status,
                    logs = summaryLogs
                )
            )
        }
    }

    fun deleteHistory(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeSessions.forEach { it.close() }
    }
}
