package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TimeTogetherBreakdown(
    val years: Int,
    val months: Int,
    val days: Int,
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val totalDays: Long,
    val daysUntilNextAnniversary: Long,
    val nextAnniversaryNumber: Int,
    val anniversaryProgress: Float,
    val nextMilestoneLabel: String,
    val nextMilestoneDaysLeft: Long
)

object TimeTogetherCalculator {

    fun calculate(
        startEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): TimeTogetherBreakdown {
        if (startEpochMillis <= 0L || nowEpochMillis <= startEpochMillis) {
            return TimeTogetherBreakdown(
                years = 0,
                months = 0,
                days = 0,
                hours = 0,
                minutes = 0,
                seconds = 0,
                totalDays = 0L,
                daysUntilNextAnniversary = 365L,
                nextAnniversaryNumber = 1,
                anniversaryProgress = 0f,
                nextMilestoneLabel = "100 días",
                nextMilestoneDaysLeft = 100L
            )
        }

        val startCal = Calendar.getInstance(timeZone).apply { timeInMillis = startEpochMillis }
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMillis }

        val cursor = Calendar.getInstance(timeZone).apply { timeInMillis = startEpochMillis }

        var years = nowCal.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)
        cursor.add(Calendar.YEAR, years)
        if (cursor.timeInMillis > nowCal.timeInMillis) {
            years--
            cursor.timeInMillis = startEpochMillis
            cursor.add(Calendar.YEAR, years)
        }

        var months = 0
        while (true) {
            val probe = (cursor.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            if (probe.timeInMillis <= nowCal.timeInMillis) {
                months++
                cursor.timeInMillis = probe.timeInMillis
            } else {
                break
            }
        }

        var days = 0
        while (true) {
            val probe = (cursor.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            if (probe.timeInMillis <= nowCal.timeInMillis) {
                days++
                cursor.timeInMillis = probe.timeInMillis
            } else {
                break
            }
        }

        val remainingMillis = (nowCal.timeInMillis - cursor.timeInMillis).coerceAtLeast(0L)
        val hours = (remainingMillis / 3_600_000L).toInt()
        val minutes = ((remainingMillis % 3_600_000L) / 60_000L).toInt()
        val seconds = ((remainingMillis % 60_000L) / 1_000L).toInt()

        val totalDays = (nowEpochMillis - startEpochMillis) / 86_400_000L

        val nextAnniversaryNum = years + 1
        val prevAnniversaryCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = startEpochMillis
            add(Calendar.YEAR, years)
        }
        val nextAnniversaryCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = startEpochMillis
            add(Calendar.YEAR, nextAnniversaryNum)
        }

        val yearSpanMillis = (nextAnniversaryCal.timeInMillis - prevAnniversaryCal.timeInMillis).coerceAtLeast(1L)
        val elapsedInYearMillis = (nowEpochMillis - prevAnniversaryCal.timeInMillis).coerceIn(0L, yearSpanMillis)
        val anniversaryProgress = (elapsedInYearMillis.toDouble() / yearSpanMillis.toDouble()).toFloat()
        val daysUntilAnniv = ((nextAnniversaryCal.timeInMillis - nowEpochMillis) + 86_399_999L) / 86_400_000L

        val milestones = listOf(
            30L to "1 mes juntos",
            100L to "100 días",
            180L to "6 meses",
            365L to "1 año",
            500L to "500 días",
            730L to "2 años",
            1000L to "1,000 días",
            1095L to "3 años",
            1500L to "1,500 días",
            1825L to "5 años",
            2000L to "2,000 días",
            3650L to "10 años"
        )
        val nextMilestone = milestones.firstOrNull { it.first > totalDays }
            ?: (((totalDays / 500L) + 1L) * 500L).let { it to "$it días" }

        return TimeTogetherBreakdown(
            years = years,
            months = months,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            totalDays = totalDays,
            daysUntilNextAnniversary = daysUntilAnniv.coerceAtLeast(0L),
            nextAnniversaryNumber = nextAnniversaryNum,
            anniversaryProgress = anniversaryProgress.coerceIn(0f, 1f),
            nextMilestoneLabel = nextMilestone.second,
            nextMilestoneDaysLeft = (nextMilestone.first - totalDays).coerceAtLeast(0L)
        )
    }

    private val spanishLocale: Locale = Locale.Builder().setLanguage("es").setRegion("ES").build()

    fun formatStartDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Sin fecha configurada"
        val formatter = SimpleDateFormat("d 'de' MMMM yyyy · HH:mm", spanishLocale)
        return formatter.format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long): String {
        val formatter = SimpleDateFormat("d MMM yyyy", spanishLocale)
        return formatter.format(Date(epochMillis))
    }
}
