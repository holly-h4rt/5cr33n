package com.screen.browser

import android.app.Application
import java.io.File

class ScreenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.configureCapture(File(filesDir, "debug/5cr33n-debug.log"))
        AppLog.d("Application started")
    }
}
