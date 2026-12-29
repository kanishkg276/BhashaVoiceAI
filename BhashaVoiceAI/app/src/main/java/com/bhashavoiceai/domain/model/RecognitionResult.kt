package com.bhashavoiceai.domain.model

data class RecognitionResult(
    val text: String,
    val isFinal: Boolean,
    val language: String? = null,
    val confidence: Float = 0f,
    val error: String? = null
) {
    companion object {
        fun error(msg: String) = RecognitionResult("", false, null, 0f, msg)
    }
}

data class VoiceCommand(val type: CommandType, val text: String)

enum class CommandType {
    NEW_PARAGRAPH, NEW_LINE, FULL_STOP, COMMA, COLON, SEMICOLON, QUESTION_MARK,
    START_RECORDING, STOP_RECORDING, PAUSE_RECORDING, RESUME_RECORDING, UNKNOWN
}
