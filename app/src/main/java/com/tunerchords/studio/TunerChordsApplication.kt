package com.tunerchords.studio

import android.app.Application

class TunerChordsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.install(this)
    }
}
