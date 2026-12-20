package com.tunerchords.studio.core.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

class AudioCaptureSession internal constructor(
    private val stopAction: () -> Unit
) : Closeable {
    override fun close() = stopAction()
}

/**
 * Mono PCM16 capture adapter. The callback runs on a dedicated audio-priority thread;
 * callers should hand frames to a processing dispatcher rather than blocking this thread.
 */
class AudioRecordCapture(
    private val context: Context,
    private val sampleRateHz: Int = 48_000,
    private val frameSizeSamples: Int = 4_096
) {
    init {
        require(sampleRateHz > 0)
        require(frameSizeSamples >= 256)
    }

    @SuppressLint("MissingPermission")
    fun start(
        onFrame: (ShortArray) -> Unit,
        onError: (Throwable) -> Unit = {}
    ): AudioCaptureSession {
        check(
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        ) { "Microphone permission has not been granted." }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val supportsUnprocessed = audioManager.getProperty(
            AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED
        ) == "true"
        val source = if (supportsUnprocessed) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.MIC
        }

        val minimumBufferBytes = AudioRecord.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minimumBufferBytes > 0) {
            "The device does not support the requested audio format."
        }

        val bufferBytes = maxOf(minimumBufferBytes, frameSizeSamples * 2 * 2)
        val recorder = AudioRecord(
            source,
            sampleRateHz,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferBytes
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            error("AudioRecord could not be initialized.")
        }

        try {
            recorder.startRecording()
        } catch (error: Throwable) {
            recorder.release()
            throw error
        }

        val running = AtomicBoolean(true)
        val closed = AtomicBoolean(false)
        val worker = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val buffer = ShortArray(frameSizeSamples)
            try {
                while (running.get()) {
                    val count = recorder.read(
                        buffer,
                        0,
                        buffer.size,
                        AudioRecord.READ_BLOCKING
                    )
                    when {
                        count > 0 -> onFrame(buffer.copyOf(count))
                        count == 0 -> Unit
                        count == AudioRecord.ERROR_DEAD_OBJECT ->
                            error("Audio input device was disconnected.")
                        else -> error("AudioRecord read failed with code $count.")
                    }
                }
            } catch (error: Throwable) {
                if (running.getAndSet(false)) onError(error)
            }
        }, "TunerAudioCapture").apply {
            isDaemon = true
            start()
        }

        return AudioCaptureSession {
            if (closed.compareAndSet(false, true)) {
                running.set(false)
                runCatching { recorder.stop() }
                worker.interrupt()
                runCatching { worker.join(750) }
                recorder.release()
            }
        }
    }
}
