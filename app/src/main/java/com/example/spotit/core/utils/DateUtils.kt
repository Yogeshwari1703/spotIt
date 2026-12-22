package com.example.spotit.core.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private fun dateFormat() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private fun dateTimeFormat() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun formatDate(timestamp: Long): String =
        if (timestamp <= 0L) "—" else dateFormat().format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String =
        if (timestamp <= 0L) "—" else dateTimeFormat().format(Date(timestamp))

    fun formatDurationMs(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun greetingBucket(): GreetingBucket {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> GreetingBucket.MORNING
            in 12..16 -> GreetingBucket.AFTERNOON
            else -> GreetingBucket.EVENING
        }
    }

    enum class GreetingBucket { MORNING, AFTERNOON, EVENING }
}
