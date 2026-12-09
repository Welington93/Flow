package com.welington.flow.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val FLOW_ZONE: ZoneId = ZoneId.of("America/Campo_Grande")

fun todayKey(): String = LocalDate.now(FLOW_ZONE).toString()

fun dateKey(date: LocalDate): String = date.toString()

fun formatTime(millis: Long): String {
    val time = Instant.ofEpochMilli(millis).atZone(FLOW_ZONE).toLocalTime()
    return time.format(DateTimeFormatter.ofPattern("HH:mm"))
}

fun formatDateLong(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", java.util.Locale("pt", "BR")))

fun formatTimer(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
