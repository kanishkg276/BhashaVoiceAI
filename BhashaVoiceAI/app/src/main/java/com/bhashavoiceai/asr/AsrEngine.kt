package com.bhashavoiceai.asr

import com.bhashavoiceai.domain.model.RecognitionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class AsrStatus {
    IDLE, LOADING, LOADED, ERROR
}

/**
 * Abstraction over the offline speech recognition engine.
 * Implementations must run entirely on-device (no cloud, no paid API).
 */
interface AsrEngine {
    val status: Flow<AsrStatus>
    val statusValue: AsrStatus

    /**
     * Loads the quantized model from [modelPath]. Must be called before transcribe().
     * Runs off the UI thread (implementation handles its own threading).
     */
    suspend fun loadModel(modelPath: String, language: String)

    /**
     * Feeds raw PCM16 mono audio at 16kHz. Implementations buffer and stream.
     */
    fun feedPcm(data: ByteArray, offset: Int, length: Int)

    /**
     * Returns the latest partial/final transcription.
     */
    fun transcribe(): RecognitionResult

    /**
     * Finalizes the current utterance and returns final text.
     */
    suspend fun finalizeUtterance(): String

    fun reset()

    fun release()
}

/**
 * Detects voice formatting commands in recognized text.
 * Returns the command if the text matches a known voice command, else UNKNOWN.
 */
object VoiceCommandParser {
    private val commands = mapOf(
        "new paragraph" to CommandType.NEW_PARAGRAPH,
        "new line" to CommandType.NEW_LINE,
        "next line" to CommandType.NEW_LINE,
        "full stop" to CommandType.FULL_STOP,
        "period" to CommandType.FULL_STOP,
        "comma" to CommandType.COMMA,
        "colon" to CommandType.COLON,
        "semicolon" to CommandType.SEMICOLON,
        "question mark" to CommandType.QUESTION_MARK,
        "start recording" to CommandType.START_RECORDING,
        "stop recording" to CommandType.STOP_RECORDING,
        "pause recording" to CommandType.PAUSE_RECORDING,
        "resume recording" to CommandType.RESUME_RECORDING
    )

    fun parse(text: String): CommandType {
        val t = text.trim().lowercase()
        return commands[t] ?: CommandType.UNKNOWN
    }

    fun isCommand(text: String): Boolean = parse(text) != CommandType.UNKNOWN
}
