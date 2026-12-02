package io.github.jakesmith0.refeepowerscheduler

import android.content.Context
import java.time.Instant

class EventLogRepository(context: Context) {
    private val prefs = context.getSharedPreferences("event_log", Context.MODE_PRIVATE)

    @Synchronized
    fun add(message: String) {
        val current = prefs.getString("entries", "") ?: ""
        val line = "${Instant.now()} | $message"
        val lines = (listOf(line) + current.lines().filter { it.isNotBlank() }).take(100)
        prefs.edit().putString("entries", lines.joinToString("\n")).apply()
    }

    fun read(): String = prefs.getString("entries", "") ?: ""
}
