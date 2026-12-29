package com.bhashavoiceai.asr

import android.content.Context
import android.util.Log
import com.bhashavoiceai.domain.model.RecognitionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Whisper.cpp based offline speech recognition engine.
 *
 * Native library: libwhisper.so + libbhashavoiceai_asr.so (built with Android NDK,
 * placed in src/main/jniLibs/<abi>/).
 * Model files: quantized GGML whisper models copied from assets/models/ to app files dir.
 *
 * Supports: Marathi, Hindi, English (priority) + other Indic languages via multilingual whisper models.
 * Runs 100% on-device. No cloud, no paid API, no internet after model install.
 */
class WhisperEngine(
    private val context: Context,
    private val scope: CoroutineScope
) : AsrEngine {

    private companion object {
        const val TAG = "WhisperEngine"
        static {
            try {
                System.loadLibrary("whisper")
                System.loadLibrary("bhashavoiceai_asr")
            } catch (e: UnsatisfiedLinkError) {
                Log.w(TAG, "Native libs not loaded yet (expected before NDK build): $e")
            }
        }
    }

    private val _status = MutableStateFlow(AsrStatus.IDLE)
    override val status = _status.asStateFlow()
    override val statusValue: AsrStatus get() = _status.value

    private var currentLanguage = "en"
    private var isInitialized = false
    private var partialText = ""

    // native methods
    external fun whisperInit(modelPath: String): Boolean
    external fun whisperRelease()
    external fun whisperSetLanguage(lang: String)
    external fun whisperFeedPcm(samples: FloatArray, offset: Int, length: Int)
    external fun whisperProcess(): String
    external fun whisperPartial(): String
    external fun whisperReset()
    external fun whisperVersion(): String

    override suspend fun loadModel(modelPath: String, language: String) {
        _status.value = AsrStatus.LOADING
        this.currentLanguage = language
        try {
            val ok = withContext(Dispatchers.Default) {
                whisperInit(modelPath)
            }
            if (!ok) throw RuntimeException("whisperInit returned false for $modelPath")
            withContext(Dispatchers.Default) {
                whisperSetLanguage(language)
            }
            isInitialized = true
            partialText = ""
            _status.value = AsrStatus.LOADED
            Log.d(TAG, "Whisper model loaded: $modelPath lang=$language")
        } catch (e: Exception) {
            _status.value = AsrStatus.ERROR
            Log.e(TAG, "Failed to load whisper model", e)
            throw e
        }
    }

    override fun feedPcm(data: ByteArray, offset: Int, length: Int) {
        if (!isInitialized) return
        val floatLen = length / 2
        val samples = FloatArray(floatLen)
        var idx = offset
        for (i in 0 until floatLen) {
            val sample = (data[idx].toInt() and 0xFF) or ((data[idx + 1].toInt() and 0xFF) shl 8)
            val signed = if (sample > 32767) sample - 65536 else sample
            samples[i] = signed / 32768f
            idx += 2
        }
        // Called from audio thread — do native call directly, then capture partial.
        whisperFeedPcm(samples, 0, floatLen)
        whisperProcess()
        partialText = whisperPartial()
    }

    override fun transcribe(): RecognitionResult {
        if (!isInitialized) return RecognitionResult.error("Engine not initialized")
        val text = whisperPartial().trim()
        return if (text.isNotEmpty()) RecognitionResult(text, isFinal = false) else RecognitionResult("", false)
    }

    override suspend fun finalizeUtterance(): String {
        if (!isInitialized) return ""
        return withContext(Dispatchers.Default) {
            val finalText = whisperProcess().trim()
            partialText = ""
            finalText
        }
    }

    override fun reset() {
        partialText = ""
        whisperReset()
    }

    override fun release() {
        reset()
        whisperRelease()
        isInitialized = false
        _status.value = AsrStatus.IDLE
    }

    /**
     * Copies a model asset from APK assets to the app's internal files directory
     * so whisper can memory-map it. Returns the absolute path.
     */
    suspend fun copyModelFromAssets(assetName: String): String {
        return withContext(Dispatchers.Default) {
            val dest = File(context.filesDir, assetName)
            if (dest.exists()) {
                @Suppress("DEPRECATION")
                dest.absolutePath
            } else {
                context.assets.open(assetName).use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output, 8192)
                    }
                }
                dest.absolutePath
            }
        }
    }
}
