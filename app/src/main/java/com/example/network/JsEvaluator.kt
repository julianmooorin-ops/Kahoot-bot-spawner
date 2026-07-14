package com.example.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class JsEvaluator(private val context: Context) {
    private var webView: WebView? = null

    init {
        Handler(Looper.getMainLooper()).post {
            try {
                // Pre-create the WebView Code Cache directories to silence benign Chromium opendir errors
                try {
                    val cacheDir = context.cacheDir
                    java.io.File(cacheDir, "WebView/Default/HTTP Cache/Code Cache/wasm").mkdirs()
                    java.io.File(cacheDir, "WebView/Default/HTTP Cache/Code Cache/js").mkdirs()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                webView = WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun evaluateChallenge(challengeCode: String): String = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            try {
                val wv = webView ?: WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                    webView = this
                }

                val fullJsCode = """
                    (function() {
                        var angular = {
                            isString: function() { return true; },
                            isArray: function() { return true; },
                            isObject: function() { return true; },
                            isDate: function() { return true; }
                        };
                        var _ = {
                            replace: function(str, pattern, replacement) {
                                return str.replace(new RegExp(pattern, 'g'), replacement);
                            }
                        };
                        try {
                            return eval(${escapeStringToJs(challengeCode)});
                        } catch (err) {
                            return "ERROR: " + err.message;
                        }
                    })()
                """.trimIndent()

                wv.evaluateJavascript(fullJsCode) { result ->
                    var parsedResult = result ?: ""
                    if (parsedResult.startsWith("\"") && parsedResult.endsWith("\"")) {
                        parsedResult = parsedResult.substring(1, parsedResult.length - 1)
                        parsedResult = unescapeJavaString(parsedResult)
                    }
                    if (continuation.isActive) {
                        continuation.resume(parsedResult)
                    }
                }
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume("ERROR: " + e.localizedMessage)
                }
            }
        }
    }

    private fun escapeStringToJs(str: String): String {
        return "\"" + str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\""
    }

    private fun unescapeJavaString(str: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < str.length) {
            val c = str[i]
            if (c == '\\' && i + 1 < str.length) {
                val next = str[i + 1]
                when (next) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '\\' -> sb.append('\\')
                    '\"' -> sb.append('\"')
                    '\'' -> sb.append('\'')
                    'u' -> {
                        if (i + 5 < str.length) {
                            try {
                                val hex = str.substring(i + 2, i + 6)
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            } catch (e: Exception) {
                                sb.append("\\u")
                            }
                        } else {
                            sb.append("\\u")
                        }
                    }
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
