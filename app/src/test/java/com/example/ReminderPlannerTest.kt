package com.example

import com.example.sromiksathi.notifications.ReminderPlanner
import com.example.sromiksathi.notifications.ReminderPlanner.Kind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderPlannerTest {

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun millis(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long =
        Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, h, min, 0)
        }.timeInMillis

    @Test
    fun dailyOvertime_beforeEightPm_firesToday() {
        val now = millis(2026, 12, 2, 11)
        assertEquals(millis(2026, 12, 2, 20), ReminderPlanner.nextTriggerMillis(Kind.DAILY_OT, 1, now))
    }

    @Test
    fun dailyOvertime_afterEightPm_firesTomorrow() {
        val now = millis(2026, 12, 2, 21)
        assertEquals(millis(2026, 12, 3, 20), ReminderPlanner.nextTriggerMillis(Kind.DAILY_OT, 1, now))
    }

    @Test
    fun salary_dayStillAhead_firesThisMonth() {
        val now = millis(2026, 12, 2, 11)
        assertEquals(millis(2026, 12, 10, 9), ReminderPlanner.nextTriggerMillis(Kind.SALARY, 10, now))
    }

    @Test
    fun salary_dayPassed_firesNextMonth() {
        val now = millis(2026, 12, 2, 11)
        assertEquals(millis(2027, 1, 1, 9), ReminderPlanner.nextTriggerMillis(Kind.SALARY, 1, now))
    }

    @Test
    fun salary_day31_isClampedToShortMonth() {
        val now = millis(2027, 2, 5, 11)
        assertEquals(millis(2027, 2, 28, 9), ReminderPlanner.nextTriggerMillis(Kind.SALARY, 31, now))
    }

    @Test
    fun salary_day31_afterMonthEnd_rollsToNextMonth() {
        val now = millis(2026, 12, 31, 20)
        assertEquals(millis(2027, 1, 31, 9), ReminderPlanner.nextTriggerMillis(Kind.SALARY, 31, now))
    }

    @Test
    fun dues_midWeek_firesComingFriday() {
        val now = millis(2026, 12, 2, 11) // Wednesday
        assertEquals(millis(2026, 12, 4, 10), ReminderPlanner.nextTriggerMillis(Kind.DUES, 1, now))
    }

    @Test
    fun dues_fridayBeforeTen_firesSameDay() {
        val now = millis(2026, 12, 4, 9)
        assertEquals(millis(2026, 12, 4, 10), ReminderPlanner.nextTriggerMillis(Kind.DUES, 1, now))
    }

    @Test
    fun dues_fridayAfterTen_firesNextFriday() {
        val now = millis(2026, 12, 4, 11)
        assertEquals(millis(2026, 12, 11, 10), ReminderPlanner.nextTriggerMillis(Kind.DUES, 1, now))
    }
}
