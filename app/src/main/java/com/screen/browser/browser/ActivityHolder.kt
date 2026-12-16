package com.screen.browser.browser

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient.FileChooserParams
import java.lang.ref.WeakReference

/**
 * Bridges WebView file chooser requests to the foreground activity without
 * leaking it into the ViewModel or WebView clients.
 */
object ActivityHolder {
    private const val REQUEST_FILE_CHOOSER = 0x5C33

    private var activityRef: WeakReference<Activity>? = null
    private var pendingCallback: ValueCallback<Array<Uri>>? = null

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
            pendingCallback?.onReceiveValue(null)
            pendingCallback = null
        }
    }

    fun openFileChooser(
        params: FileChooserParams?,
        callback: ValueCallback<Array<Uri>>,
    ): Boolean {
        val activity = activityRef?.get() ?: return false
        pendingCallback?.onReceiveValue(null)
        pendingCallback = callback

        val intent = params?.createIntent()
            ?: Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
        intent.addCategory(Intent.CATEGORY_OPENABLE)

        return runCatching {
            activity.startActivityForResult(intent, REQUEST_FILE_CHOOSER)
            true
        }.getOrElse {
            pendingCallback = null
            callback.onReceiveValue(null)
            false
        }
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        if (requestCode != REQUEST_FILE_CHOOSER) return false
        val callback = pendingCallback ?: return false
        pendingCallback = null

        if (resultCode != Activity.RESULT_OK || data == null) {
            callback.onReceiveValue(null)
            return true
        }

        val clip = data.clipData
        val uris: Array<Uri> = when {
            clip != null && clip.itemCount > 0 -> Array(clip.itemCount) { index ->
                clip.getItemAt(index).uri
            }
            data.data != null -> arrayOf(data.data!!)
            else -> emptyArray()
        }
        callback.onReceiveValue(uris)
        return true
    }
}
