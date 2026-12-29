package com.bhashavoiceai.asr

import android.content.Context
import android.util.Log
import com.bhashavoiceai.audio.AudioRecorder
import com.bhashavoiceai.audio.RecordingSession
import com.bhashavoiceai.domain.model.RecognitionResult
import com.bhashavoiceai.domain.model.VoiceCommand
import com.bhashavoiceai.domain.model.CommandType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AsrController(
    private val context: Context,
    private val engine: AsrEngine,
    private val recorder: AudioRecorder,
    private val session: RecordingSession,
    scope: CoroutineScope
) {
    private companion object { const val TAG = "AsrController" }

    private val scope = scope
    private var asrJob: Job? = null

    var onPartialResult: ((String) -> Unit)? = null
    var onFinalResult: ((String) -> Unit)? = null
    var onVoiceCommand: ((VoiceCommand) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onStatusChanged: ((AsrStatus) -> Unit)? = null

    private val currentLanguage: String
        get() = "en" // default; set from language settings

    fun initialize(modelPath: String, language: String) {
        scope.launch {
            try {
                engine.status.collect { status ->
                    onStatusChanged?.invoke(status)
                }
                engine.loadModel(modelPath, language)
                Log.d(TAG, "Model loaded: $modelPath ($language)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load model", e)
                onError?.invoke("Failed to load speech model: ${e.message}")
            }
        }
    }

    fun startListening() {
        if (session.state.value != com.bhashavoiceai.audio.RecordingState.IDLE &&
            session.state.value != com.bhashavoiceai.audio.RecordingState.STOPPED) {
            return
        }
        engine.reset()
        session.onResult = { result ->
            handleResult(result)
        }
        session.onError = { err ->
            onError?.invoke(err)
        }
        session.start()
        asrJob = scope.launch {
            streamTranscribe()
        }
    }

    fun stopListening(): String {
        asrJob?.cancel()
        val duration = session.stop()
        // finalize any pending utterance
        scope.launch {
            val finalText = engine.finalizeUtterance()
            if (finalText.isNotEmpty()) {
                onFinalResult?.invoke(finalText)
            }
        }
        return duration
    }

    fun pauseListening() { session.pause() }
    fun resumeListening() { session.resume() }
    fun reset() { session.reset(); engine.reset() }

    private fun streamTranscribe() = scope.launch {
        while (session.state.value == com.bhashavoiceai.audio.RecordingState.RECORDING && isActive) {
            withContext(Dispatchers.Default) { delay(300) }
            val result = engine.transcribe()
            if (result.error != null) {
                onError?.invoke(result.error)
            } else if (result.text.isNotEmpty()) {
                handleResult(result)
            }
        }
    }

    private fun handleResult(result: RecognitionResult) {
        val text = result.text.trim()
        if (text.isEmpty()) return

        // Check for voice formatting commands
        val cmdType = VoiceCommandParser.parse(text)
        if (cmdType != CommandType.UNKNOWN && text.length <= 40) {
            onVoiceCommand?.invoke(VoiceCommand(cmdType, text))
            return
        }

        if (result.isFinal) {
            onFinalResult?.invoke(text)
        } else {
            onPartialResult?.invoke(text)
        }
    }

    fun release() {
        asrJob?.cancel()
        session.stop()
        engine.release()
        recorder.release()
    }

    fun getModelDir(): File = context.getExternalFilesDir(null)!!
    fun getModelsDir(): File {
        val dir = File(context.getExternalFilesDir(null), "models")
        dir.mkdirs()
        return dir
    }
}
