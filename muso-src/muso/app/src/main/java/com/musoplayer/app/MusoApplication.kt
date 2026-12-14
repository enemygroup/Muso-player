package com.musoplayer.app

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MusoApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
    }

    /**
     * Saves the stack trace of any crash to Downloads/muso_crash.txt, so it can be read and shared
     * without a computer. Then the app crashes as usual.
     */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                writeCrashReport(throwable, thread.name)
            } catch (_: Throwable) {
                // Never let the logger itself hide the original crash.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun writeCrashReport(throwable: Throwable, threadName: String) {
        val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val report = "Time: $time\nThread: $threadName\nAndroid: ${Build.VERSION.SDK_INT} (${Build.MODEL})\n\n$stack"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "muso_crash.txt")
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri, "wt")?.use { it.write(report.toByteArray()) }
                return
            }
        }
        // Older Android versions, or if Downloads is not reachable: keep it in the app folder.
        File(filesDir, "muso_crash.txt").writeText(report)
    }
}
