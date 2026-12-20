package com.tunerchords.studio

import android.app.Application
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDiagnostics {
    private const val FILE_NAME = "tuner-diagnostics.txt"
    @Volatile private var logFile: File? = null

    fun install(application: Application) {
        logFile = File(application.filesDir, FILE_NAME)
        record("app", "Diagnostics initialized")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            record("uncaught", "Thread: ${thread.name}\n${error.stackTraceToString()}")
            previous?.uncaughtException(thread, error)
        }
    }

    @Synchronized
    fun record(stage: String, detail: String) {
        val file = logFile ?: return
        runCatching {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            file.appendText("[$timestamp] [$stage] $detail\n")
            if (file.length() > 256 * 1024) {
                val recent = file.readLines().takeLast(1200).joinToString("\n", postfix = "\n")
                file.writeText(recent)
            }
        }
    }

    fun read(): String {
        val file = logFile ?: return "Diagnóstico ainda não inicializado."
        return runCatching { file.readText() }
            .getOrDefault("Não foi possível ler o diagnóstico.")
            .ifBlank { "Nenhum evento registrado." }
    }
}
