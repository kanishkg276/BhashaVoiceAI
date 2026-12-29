package com.bhashavoiceai.audio

import com.bhashavoiceai.domain.model.RecognitionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

enum class RecordingState { IDLE, RECORDING, PAUSED, STOPPED }

class RecordingSession(
    private val audioRecorder: AudioRecorder,
    scope: CoroutineScope
) {
    private val _state = MutableStateFlow(RecordingState.IDLE)
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val _durationMillis = MutableStateFlow(0L)
    val durationMillis: StateFlow<Long> = _durationMillis.asStateFlow()

    private var startTime: Long = 0
    private var pausedTime: Long = 0
    private var pauseStart: Long = 0
    private var durationJob: Job? = null

    var onResult: ((RecognitionResult) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    init {
        audioRecorder.onAudioData = { data, len ->
            // PCM data handed to ASR engine externally via feedAudio()
            feedAudio(data, len)
        }
        audioRecorder.onError = { err ->
            _state.value = RecordingState.IDLE
            onError?.invoke(err)
        }
    }

    fun start() {
        if (_state.value == RecordingState.RECORDING) return
        if (_state.value == RecordingState.PAUSED) {
            resume()
            return
        }
        _state.value = RecordingState.RECORDING
        startTime = System.currentTimeMillis() - pausedTime
        pausedTime = 0
        audioRecorder.start()
        startDurationTimer()
    }

    fun pause() {
        if (_state.value != RecordingState.RECORDING) return
        _state.value = RecordingState.PAUSED
        audioRecorder.stop()
        pauseStart = System.currentTimeMillis()
        durationJob?.cancel()
    }

    fun resume() {
        if (_state.value != RecordingState.PAUSED) return
        _state.value = RecordingState.RECORDING
        pausedTime += System.currentTimeMillis() - pauseStart
        audioRecorder.start()
        startDurationTimer()
    }

    fun stop(): String {
        _state.value = RecordingState.STOPPED
        audioRecorder.stop()
        durationJob?.cancel()
        val total = System.currentTimeMillis() - startTime - pausedTime
        _durationMillis.value = total
        return formatDuration(total)
    }

    fun reset() {
        _state.value = RecordingState.IDLE
        _durationMillis.value = 0
        startTime = 0
        pausedTime = 0
        pauseStart = 0
        durationJob?.cancel()
    }

    private fun startDurationTimer() {
        durationJob?.cancel()
        durationJob = scope.launch {
            while (_state.value == RecordingState.RECORDING && isActive) {
                _durationMillis.value = System.currentTimeMillis() - startTime - pausedTime
                withContext(Dispatchers.Default) { delay(500) }
            }
        }
    }

    fun getDurationText(): String = formatDuration(_durationMillis.value)

    private fun formatDuration(ms: Long): String {
        val totalSecs = TimeUnit.MILLISECONDS.toSeconds(ms)
        val h = totalSecs / 3600
        val m = (totalSecs % 3600) / 60
        val s = totalSecs % 60
        return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    // Called by ASR integration to feed PCM audio; here exposed so the engine can pull
    internal fun feedAudio(data: ByteArray, len: Int) {
        // Overridden by the ASR controller
    }
}
