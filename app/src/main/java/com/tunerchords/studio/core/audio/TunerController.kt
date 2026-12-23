package com.tunerchords.studio.core.audio

import android.content.Context
import com.tunerchords.studio.AppDiagnostics
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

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
    private val sessionGeneration = AtomicLong(0)
    private var session: AudioCaptureSession? = null
    private var closed = false

    @Synchronized
    fun start() {
        AppDiagnostics.record("tuner", "Start requested")
        firstFrameLogged.set(false)
        check(!closed) { "Tuner controller is already closed." }
        if (session != null) return
        val generation = sessionGeneration.incrementAndGet()
        enqueueStabilizerReset(generation)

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
                                if (generation != sessionGeneration.get()) return@execute
                                val reading = stabilizer.accept(analyzed)
                                mainHandler.post {
                                    if (generation == sessionGeneration.get()) onReading(reading)
                                }
                            } catch (error: Throwable) {
                                if (generation == sessionGeneration.get()) {
                                    AppDiagnostics.record("analysis-error", error.stackTraceToString())
                                    mainHandler.post {
                                        if (generation == sessionGeneration.get()) {
                                            stop()
                                            onError(error.message ?: "Pitch analysis failed.")
                                        }
                                    }
                                }
                            } finally {
                                processingFrame.set(false)
                            }
                        }
                    }.onFailure { error ->
                        processingFrame.set(false)
                        if (generation == sessionGeneration.get()) {
                            mainHandler.post {
                                if (generation == sessionGeneration.get()) {
                                    onError(error.message ?: "Could not process microphone audio.")
                                }
                            }
                        }
                    }
                }
            },
            onError = { error ->
                if (generation == sessionGeneration.get()) {
                    AppDiagnostics.record("capture-error", error.stackTraceToString())
                    mainHandler.post {
                        if (generation == sessionGeneration.get()) {
                            stop()
                            onError(error.message ?: "Microphone capture failed.")
                        }
                    }
                }
            }
        )
    }

    @Synchronized
    fun stop() {
        AppDiagnostics.record("tuner", "Stop requested")
        val generation = sessionGeneration.incrementAndGet()
        session?.close()
        session = null
        enqueueStabilizerReset(generation)
        mainHandler.post { onReading(null) }
    }

    /** All stabilizer mutations stay on the analysis worker, in session order. */
    private fun enqueueStabilizerReset(generation: Long) {
        runCatching {
            worker.execute {
                if (generation == sessionGeneration.get()) stabilizer.reset()
            }
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        stop()
        closed = true
        worker.shutdownNow()
    }
}
