package com.apexpad.app.service

import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Small on-device ring buffer for diagnosing touch delivery without ADB. */
object TouchDiagnostics {
    private const val PREFS = "apexpad_touch_diagnostics"
    private const val KEY_LOG = "events"
    private const val MAX_CHARS = 72_000

    @Synchronized
    fun record(context: Context, event: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val old = prefs.getString(KEY_LOG, "") ?: ""
        val updated = (old + stamp + "  " + event.replace('\n', ' ') + "\n").takeLast(MAX_CHARS)
        prefs.edit().putString(KEY_LOG, updated).apply()
    }

    @Synchronized
    fun startNewSession(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LOG, "").apply()
        record(context, "SESSION_START | diagnostic session reset")
    }

    fun shareReport(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val report = prefs.getString(KEY_LOG, "") ?: ""
        val body = if (report.isBlank()) "No diagnostic events recorded." else report
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ApexPad touch diagnostic report")
            putExtra(Intent.EXTRA_TEXT, "ApexPad touch diagnostic report\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nAndroid: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\n\n$body")
        }
        context.startActivity(Intent.createChooser(send, "إرسال تقرير تشخيص ApexPad"))
    }
}
