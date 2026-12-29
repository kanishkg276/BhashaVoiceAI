package com.bhashavoiceai.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

class AudioRecorder private constructor() {
    private companion object {
        const val TAG = "AudioRecorder"
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private val recorder: AudioRecord
    private val isRecording = AtomicBoolean(false)
    private var recordThread: Thread? = null
    private val bufferSize: Int

    var onAudioData: ((ByteArray, Int) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    init {
        bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
            .coerceAtLeast(4096)
        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )
    }

    fun start() {
        if (isRecording.getAndSet(true)) return
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            onError?.invoke("AudioRecord not initialized")
            isRecording.set(false)
            return
        }
        recorder.startRecording()
        recordThread = Thread { captureLoop() }
        recordThread?.start()
        Log.d(TAG, "Recording started")
    }

    fun stop() {
        if (!isRecording.compareAndSet(true, false)) return
        recordThread?.interrupt()
        recordThread?.join(2000)
        recorder.stop()
        recorder.release()
        Log.d(TAG, "Recording stopped")
    }

    private fun captureLoop() {
        val buffer = ByteArray(bufferSize)
        while (isRecording.get() && !Thread.currentThread().isInterrupted) {
            val read = recorder.read(buffer, 0, buffer.size)
            if (read > 0) {
                onAudioData?.invoke(buffer, read)
            } else if (read < 0) {
                onError?.invoke("Audio read error: $read")
                break
            }
        }
    }

    fun release() {
        stop()
    }
}

fun createAudioRecorder(): AudioRecorder = AudioRecorder()
