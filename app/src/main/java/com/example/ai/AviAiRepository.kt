package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AviAiRepository"
private const val MODEL_ID = "gemini-3.1-flash-lite"

sealed interface AviStreamEvent {
    data object Thinking : AviStreamEvent
    data class Streaming(val partialText: String) : AviStreamEvent
    data class Completed(val fullText: String, val latencyMs: Long) : AviStreamEvent
    data class Error(val message: String, val isOfflineFallback: Boolean = false) : AviStreamEvent
}

class AviAiRepository(private val context: Context) {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ID,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 320
            },
            systemInstruction = content {
                text(
                    "You are Avi, the ultra-fast built-in launcher assistant for MARK 31 Android Launcher. " +
                        "Answer concisely in 1-3 crisp sentences suitable for Spotlight search and a compact " +
                        "Unified Island pill. Never fabricate system actions you cannot run. If the user asks " +
                        "to open an app, set a timer, or open Control Center/Vault/Themes, give a brief helpful note."
                )
            }
        )
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun askStream(prompt: String, installedAppNames: List<String> = emptyList()): Flow<AviStreamEvent> = flow {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) {
            emit(AviStreamEvent.Error("Enter a question or launcher command for Avi."))
            return@flow
        }

        if (!isOnline()) {
            emit(
                AviStreamEvent.Error(
                    message = "Device is offline. Avi AI live responses require connectivity; local app search and timer commands remain active.",
                    isOfflineFallback = true
                )
            )
            return@flow
        }

        val startMs = System.currentTimeMillis()
        emit(AviStreamEvent.Thinking)
        val accumulated = StringBuilder()

        val contextualPrompt = if (installedAppNames.isNotEmpty()) {
            "User prompt: \"$trimmed\"\nContext (top apps on device): ${installedAppNames.take(15).joinToString(", ")}"
        } else {
            trimmed
        }

        try {
            withTimeout(60_000L) {
                model.generateContentStream(contextualPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(AviStreamEvent.Streaming(accumulated.toString()))
                    }
                }
            }
            val finalText = accumulated.toString().trim()
            if (finalText.isNotEmpty()) {
                emit(AviStreamEvent.Completed(finalText, System.currentTimeMillis() - startMs))
            } else {
                emit(AviStreamEvent.Error("Avi returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Avi AI request timed out", e)
            emit(AviStreamEvent.Error("Avi AI timed out after 60 seconds. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Avi AI inference failed", e)
            emit(AviStreamEvent.Error(e.localizedMessage ?: "Avi AI request failed."))
        }
    }
}
