package com.example

import com.example.util.TimeTogetherCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TimeTogetherCalculatorTest {

    @Test
    fun calculatesExactYearsMonthsDaysHoursMinutes() {
        val tz = TimeZone.getTimeZone("UTC")
        val start = Calendar.getInstance(tz).apply {
            clear()
            set(2024, Calendar.JANUARY, 15, 10, 30, 0)
        }.timeInMillis

        val now = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.MARCH, 20, 14, 45, 0)
        }.timeInMillis

        val result = TimeTogetherCalculator.calculate(start, now, tz)
        assertEquals(2, result.years)
        assertEquals(2, result.months)
        assertEquals(5, result.days)
        assertEquals(4, result.hours)
        assertEquals(15, result.minutes)
    }

    @Test
    fun handlesSameDayMinutesAndHours() {
        val tz = TimeZone.getTimeZone("UTC")
        val start = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 9, 0, 0)
        }.timeInMillis

        val now = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 11, 27, 0)
        }.timeInMillis

        val result = TimeTogetherCalculator.calculate(start, now, tz)
        assertEquals(0, result.years)
        assertEquals(0, result.months)
        assertEquals(0, result.days)
        assertEquals(2, result.hours)
        assertEquals(27, result.minutes)
        assertEquals(0L, result.totalDays)
    }

    @Test
    fun clampsFutureStartDateToZero() {
        val tz = TimeZone.getTimeZone("UTC")
        val start = 2_000_000_000_000L
        val now = 1_700_000_000_000L

        val result = TimeTogetherCalculator.calculate(start, now, tz)
        assertEquals(0, result.years)
        assertEquals(0, result.months)
        assertEquals(0, result.days)
        assertEquals(0, result.hours)
        assertEquals(0, result.minutes)
    }
}
