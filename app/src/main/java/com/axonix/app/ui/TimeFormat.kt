package com.axonix.app.ui

/** Formats a real timestamp as a short relative time string. */
fun formatRelativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - timestamp).coerceAtLeast(0L)
    val seconds = diff / 1_000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        seconds < 60L -> "Just now"
        minutes < 60L -> if (minutes == 1L) "1 min ago" else "$minutes min ago"
        hours < 24L -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
        days == 1L -> "Yesterday"
        days < 30L -> "$days days ago"
        else -> {
            val months = days / 30L
            if (months == 1L) "1 month ago" else "$months months ago"
        }
    }
}
