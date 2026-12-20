package com.tunerchords.studio.core.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Owns microphone capture and keeps pitch analysis off the audio thread. */
class TunerController(
    context: Context,
    private val onReading: (TunerReading?) -> Unit,
    private val onError: (String) -> Unit
) : Closeable {
    private val capture = AudioRecordCapture(context.applicationContext)
    private val analyzer = TunerFrameAnalyzer()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "TunerPitchAnalysis").apply { isDaemon = true }
    }
    private val processingFrame = AtomicBoolean(false)
    private var session: AudioCaptureSession? = null
    private var closed = false

    @Synchronized
    fun start() {
        check(!closed) { "Tuner controller is already closed." }
        if (session != null) return

        session = capture.start(
            onFrame = { samples ->
                if (processingFrame.compareAndSet(false, true)) {
                    runCatching {
                        worker.execute {
                            try {
                                val reading = analyzer.analyze(samples, 48_000)
                                mainHandler.post { onReading(reading) }
                            } catch (error: Throwable) {
                                mainHandler.post {
                                    stop()
                                    onError(error.message ?: "Pitch analysis failed.")
                                }
                            } finally {
                                processingFrame.set(false)
                            }
                        }
                    }.onFailure { error ->
                        processingFrame.set(false)
                        mainHandler.post {
                            onError(error.message ?: "Could not process microphone audio.")
                        }
                    }
                }
            },
            onError = { error ->
                mainHandler.post {
                    stop()
                    onError(error.message ?: "Microphone capture failed.")
                }
            }
        )
    }

    @Synchronized
    fun stop() {
        session?.close()
        session = null
        mainHandler.post { onReading(null) }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        stop()
        closed = true
        worker.shutdownNow()
    }
}
