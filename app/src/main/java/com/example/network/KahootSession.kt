package com.example.network

import android.content.Context
import android.util.Base64
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*

class KahootSession(
    private val context: Context,
    private val gamePin: String,
    private val nickname: String,
    private val jsEvaluator: JsEvaluator,
    private val onStateChange: (String) -> Unit,
    private val onLog: (String) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var clientId: String? = null
    private var isJoined = false
    private var isClosed = false
    private var messageId = 1
    private var heartbeatJob: Job? = null
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun start() {
        onStateChange("Starting")
        coroutineScope.launch {
            try {
                onStateChange("Reserving")
                onLog("[$nickname] Requesting game session reservation...")
                val url = "https://kahoot.it/reserve/session/$gamePin/?${System.currentTimeMillis()}"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}: Game Pin not found or invalid.")
                    }

                    val sessionTokenHeader = response.header("x-kahoot-session-token")
                    if (sessionTokenHeader == null) {
                        throw IOException("No x-kahoot-session-token found in headers.")
                    }

                    val bodyString = response.body?.string() ?: ""
                    val json = JSONObject(bodyString)
                    val challenge = json.optString("challenge", "")
                    if (challenge.isEmpty()) {
                        throw IOException("No challenge found in response body.")
                    }

                    onLog("[$nickname] Solving challenge...")
                    onStateChange("Solving")

                    val solvedChallengeResult = jsEvaluator.evaluateChallenge(challenge)
                    if (solvedChallengeResult.startsWith("ERROR:")) {
                        throw IOException("Challenge solving failed: $solvedChallengeResult")
                    }

                    onLog("[$nickname] Challenge solved successfully.")

                    val decodedBase64Bytes = Base64.decode(sessionTokenHeader, Base64.DEFAULT)
                    val encodedToken = String(decodedBase64Bytes, Charsets.ISO_8859_1)
                    val cometToken = getCombinedToken(encodedToken, solvedChallengeResult)

                    onStateChange("Connecting")
                    onLog("[$nickname] Connecting WebSocket...")
                    connectWebSocket(cometToken)
                }
            } catch (e: Exception) {
                onLog("[$nickname] Error: ${e.localizedMessage}")
                onStateChange("Failed")
                close()
            }
        }
    }

    private fun getCombinedToken(encodedToken: String, decodedToken: String): String {
        val sb = StringBuilder()
        for (i in encodedToken.indices) {
            val e = encodedToken[i].code
            val d = decodedToken[i % decodedToken.length].code
            sb.append((e xor d).toChar())
        }
        return sb.toString()
    }

    private fun connectWebSocket(cometToken: String) {
        val wsUrl = "wss://kahoot.it/cometd/$gamePin/$cometToken"
        val request = Request.Builder()
            .url(wsUrl)
            .header("Origin", "https://kahoot.it")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onLog("[$nickname] WebSocket opened. Initiating handshake...")
                sendHandshake()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                onLog("[$nickname] WebSocket closing...")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onLog("[$nickname] WebSocket closed.")
                onStateChange("Closed")
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onLog("[$nickname] Failure: ${t.localizedMessage}")
                onStateChange("Failed")
                close()
            }
        })
    }

    private fun sendHandshake() {
        val message = JSONArray().apply {
            put(JSONObject().apply {
                put("id", (messageId++).toString())
                put("version", "1.0")
                put("minimumVersion", "1.0")
                put("channel", "/meta/handshake")
                put("supportedConnectionTypes", JSONArray(listOf("websocket")))
                put("advice", JSONObject().apply {
                    put("timeout", 60000)
                    put("interval", 0)
                })
            })
        }
        webSocket?.send(message.toString())
    }

    private fun handleMessage(text: String) {
        try {
            val messages = JSONArray(text)
            for (i in 0 until messages.length()) {
                val msg = messages.getJSONObject(i)
                val channel = msg.optString("channel", "")
                val successful = msg.optBoolean("successful", false)

                when (channel) {
                    "/meta/handshake" -> {
                        if (successful) {
                            clientId = msg.optString("clientId", "")
                            onLog("[$nickname] Handshake OK. Registering connection...")
                            sendConnectFirst()
                        } else {
                            onLog("[$nickname] Handshake rejected.")
                            onStateChange("Failed")
                            close()
                        }
                    }
                    "/meta/connect" -> {
                        if (successful && !isJoined) {
                            onLog("[$nickname] Session established. Authenticating...")
                            sendLogin()
                        }
                    }
                    "/service/controller" -> {
                        val data = msg.optJSONObject("data")
                        if (data != null) {
                            val type = data.optString("type", "")
                            if (type == "loginResponse") {
                                val error = data.optString("error", "")
                                if (error.isNotEmpty()) {
                                    onLog("[$nickname] Login failed: $error")
                                    onStateChange("Failed")
                                    close()
                                } else {
                                    isJoined = true
                                    onLog("[$nickname] Successfully joined!")
                                    onStateChange("Joined")
                                    startHeartbeat()
                                }
                            }
                        }
                    }
                    "/service/player" -> {
                        val data = msg.optJSONObject("data")
                        if (data != null) {
                            val contentStr = data.optString("content", "")
                            if (contentStr.isNotEmpty()) {
                                try {
                                    val content = JSONObject(contentStr)
                                    if (content.has("questionIndex") && !content.has("timeLeft")) {
                                        val questionIndex = content.optInt("questionIndex", 0)
                                        val answers = content.optJSONArray("quizQuestionAnswers")?.optInt(questionIndex) ?: 4
                                        val randomAnswer = (0 until answers).random()
                                        onLog("[$nickname] Question $questionIndex! Choosing Option $randomAnswer...")
                                        submitAnswer(questionIndex, randomAnswer)
                                    }
                                } catch (e: Exception) {
                                    // ignore parse error
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            onLog("[$nickname] Parse Error: ${e.localizedMessage}")
        }
    }

    private fun sendConnectFirst() {
        val cid = clientId ?: return
        val message = JSONArray().apply {
            put(JSONObject().apply {
                put("id", (messageId++).toString())
                put("channel", "/meta/connect")
                put("connectionType", "websocket")
                put("clientId", cid)
                put("advice", JSONObject().apply {
                    put("timeout", 0)
                })
            })
        }
        webSocket?.send(message.toString())
    }

    private fun sendLogin() {
        val cid = clientId ?: return
        val message = JSONArray().apply {
            put(JSONObject().apply {
                put("id", (messageId++).toString())
                put("channel", "/service/controller")
                put("clientId", cid)
                put("data", JSONObject().apply {
                    put("type", "login")
                    put("gameid", gamePin)
                    put("host", "kahoot.it")
                    put("name", nickname)
                })
            })
        }
        webSocket?.send(message.toString())
    }

    private fun submitAnswer(questionIndex: Int, choice: Int) {
        val cid = clientId ?: return
        val message = JSONArray().apply {
            put(JSONObject().apply {
                put("id", (messageId++).toString())
                put("channel", "/service/controller")
                put("clientId", cid)
                put("data", JSONObject().apply {
                    put("type", "message")
                    put("gameid", gamePin)
                    put("host", "kahoot.it")
                    put("id", 45)
                    put("content", JSONObject().apply {
                        put("type", "quiz")
                        put("choice", choice)
                        put("questionIndex", questionIndex)
                    }.toString())
                })
            })
        }
        webSocket?.send(message.toString())
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = coroutineScope.launch {
            while (isActive && !isClosed) {
                delay(15000)
                sendHeartbeat()
            }
        }
    }

    private fun sendHeartbeat() {
        val cid = clientId ?: return
        val message = JSONArray().apply {
            put(JSONObject().apply {
                put("id", (messageId++).toString())
                put("channel", "/meta/connect")
                put("connectionType", "websocket")
                put("clientId", cid)
            })
        }
        webSocket?.send(message.toString())
    }

    fun close() {
        if (isClosed) return
        isClosed = true
        heartbeatJob?.cancel()
        coroutineScope.cancel()
        try {
            webSocket?.close(1000, "Closed")
        } catch (e: Exception) {
            // ignore
        }
    }
}
