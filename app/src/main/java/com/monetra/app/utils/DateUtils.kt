package com.monetra.app.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    const val DAY = 86_400_000L
    private val id: Locale = Locale.forLanguageTag("id-ID")

    private fun cal(m: Long) = Calendar.getInstance().apply { timeInMillis = m }

    fun startOfDay(m: Long): Long = cal(m).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun endOfDay(m: Long): Long = addDays(startOfDay(m), 1) - 1
    fun addDays(m: Long, d: Int): Long = cal(m).apply { add(Calendar.DAY_OF_YEAR, d) }.timeInMillis
    fun addMonths(m: Long, n: Int): Long = cal(m).apply { add(Calendar.MONTH, n) }.timeInMillis
    fun startOfMonth(m: Long): Long = cal(startOfDay(m)).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    /** Month encoded as yyyyMM, e.g. 202606. */
    fun monthKey(m: Long): Int { val c = cal(m); return c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH) + 1 }

    fun monthLabel(key: Int): String {
        val c = Calendar.getInstance().apply { clear(); set(key / 100, key % 100 - 1, 1) }
        return SimpleDateFormat("MMMM yyyy", id).format(c.time)
    }

    fun daysBetween(fromStart: Long, toStart: Long): Int = Math.round((toStart - fromStart).toDouble() / DAY).toInt()

    fun formatDate(m: Long): String = SimpleDateFormat("d MMM yyyy", id).format(Date(m))
    fun formatTime(m: Long): String = SimpleDateFormat("HH:mm", id).format(Date(m))
    fun formatShort(m: Long): String = SimpleDateFormat("d MMM, HH:mm", id).format(Date(m))
    fun formatStamp(m: Long): String = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(m))
    fun shortMonth(m: Long): String = SimpleDateFormat("MMM", id).format(Date(m))
    fun shortDay(m: Long): String = SimpleDateFormat("d", id).format(Date(m))
    fun weekday(m: Long): String = SimpleDateFormat("EEE", id).format(Date(m))

    fun groupLabel(m: Long, now: Long = System.currentTimeMillis()): String {
        val d = startOfDay(m); val today = startOfDay(now)
        return when (d) {
            today -> "Hari ini"
            addDays(today, -1) -> "Kemarin"
            else -> SimpleDateFormat("EEEE, d MMMM yyyy", id).format(Date(m))
        }
    }

    fun greeting(now: Long = System.currentTimeMillis()): String =
        when (cal(now).get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }

    fun timeAgo(m: Long, now: Long = System.currentTimeMillis()): String {
        val diff = now - m
        return when {
            diff < 60_000 -> "Baru saja"
            diff < 3_600_000 -> "${diff / 60_000} menit lalu"
            diff < DAY -> "${diff / 3_600_000} jam lalu"
            diff < 7 * DAY -> "${diff / DAY} hari lalu"
            else -> formatDate(m)
        }
    }

    // Material date pickers work in UTC midnight; these convert to/from local midnight of the same calendar date.
    fun pickerToLocalStart(utc: Long): Long {
        val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
        return Calendar.getInstance().apply { clear(); set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH)) }.timeInMillis
    }

    fun localToPicker(local: Long): Long {
        val l = cal(local)
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
