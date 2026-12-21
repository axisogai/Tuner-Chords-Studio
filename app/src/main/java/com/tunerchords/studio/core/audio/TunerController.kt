package com.tunerchords.studio.core.audio

import android.content.Context
import com.tunerchords.studio.AppDiagnostics
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Owns microphone capture and keeps pitch analysis off the audio thread. */
class TunerController(
    context: Context,
    private val onReading: (TunerReading?) -> Unit,
    private val onError: (String) -> Unit,
    referenceA4Hz: Double = 440.0
) : Closeable {
    private val capture = AudioRecordCapture(context.applicationContext)
    private val analyzer = TunerFrameAnalyzer(referenceA4Hz = referenceA4Hz)
    private val stabilizer = TunerReadingStabilizer(referenceA4Hz = referenceA4Hz)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "TunerPitchAnalysis").apply { isDaemon = true }
    }
    private val processingFrame = AtomicBoolean(false)
    private val firstFrameLogged = AtomicBoolean(false)
    private var session: AudioCaptureSession? = null
    private var closed = false

    @Synchronized
    fun start() {
        AppDiagnostics.record("tuner", "Start requested")
        firstFrameLogged.set(false)
        check(!closed) { "Tuner controller is already closed." }
        if (session != null) return
        stabilizer.reset()

        session = capture.start(
            onFrame = { samples ->
                if (firstFrameLogged.compareAndSet(false, true)) {
                    AppDiagnostics.record("audio", "First frame received: ${samples.size} samples")
                }
                if (processingFrame.compareAndSet(false, true)) {
                    runCatching {
                        worker.execute {
                            try {
                                val analyzed = analyzer.analyze(samples, 48_000)
                                val reading = stabilizer.accept(analyzed)
                                mainHandler.post { onReading(reading) }
                            } catch (error: Throwable) {
                                AppDiagnostics.record("analysis-error", error.stackTraceToString())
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
                AppDiagnostics.record("capture-error", error.stackTraceToString())
                mainHandler.post {
                    stop()
                    onError(error.message ?: "Microphone capture failed.")
                }
            }
        )
    }

    @Synchronized
    fun stop() {
        AppDiagnostics.record("tuner", "Stop requested")
        session?.close()
        session = null
        stabilizer.reset()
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
