package com.example.data

import kotlinx.coroutines.flow.Flow

class GameHistoryRepository(private val gameHistoryDao: GameHistoryDao) {
    val allHistory: Flow<List<GameHistory>> = gameHistoryDao.getAllHistory()

    suspend fun insert(history: GameHistory): Long {
        return gameHistoryDao.insertHistory(history)
    }

    suspend fun deleteById(id: Int) {
        gameHistoryDao.deleteHistoryById(id)
    }

    suspend fun clearAll() {
        gameHistoryDao.clearAllHistory()
    }
}
