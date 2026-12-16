package com.screen.browser

import android.app.Application

class ScreenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.d("Application started")
    }
}
