package com.screen.browser

import android.app.Application
import com.screen.browser.crash.CrashReporter

class ScreenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        AppLog.d("Application started")
    }
}
