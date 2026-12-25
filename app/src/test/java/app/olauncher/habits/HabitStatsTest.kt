package app.olauncher.habits

import app.olauncher.habits.HabitStats.bestStreak
import app.olauncher.habits.HabitStats.currentStreak
import app.olauncher.habits.HabitStats.isDue
import app.olauncher.habits.HabitStats.rate30
import app.olauncher.habits.HabitStats.weekProgress
import app.olauncher.habits.HabitStats.weekday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitStatsTest {
    // 2026-12-21 is a Monday: epoch day 20808
    private val mon = 20808
    private val monStart = 1

    private fun habit(schedule: Schedule, createdOn: Int, vararg done: Int) =
        Habit(1, "h", schedule, createdOn, done = done.toSet())

    @Test fun weekdayOfKnownDates() {
        assertEquals(4, weekday(0)) // 1970-01-01 Thursday
        assertEquals(1, weekday(mon))
        assertEquals(7, weekday(mon - 1))
    }

    @Test fun weekdayHabitNotDueOnOtherDay() {
        val h = habit(Schedule.Weekdays(setOf(1, 3)), mon - 30)
        assertTrue(isDue(h, mon))
        assertFalse(isDue(h, mon + 1)) // Tuesday
    }

    @Test fun weeklyProgressCountsThisWeekOnly() {
        val h = habit(Schedule.Weekly(3), mon - 30, mon - 1, mon, mon + 1)
        assertEquals(2, weekProgress(h, mon + 2, monStart))
        // with a Sunday week start, Sunday mon-1 belongs to the same week
        assertEquals(3, weekProgress(h, mon + 2, 7))
    }

    @Test fun weekdayStreakSkipsDaysOff() {
        // Mon/Wed/Fri habit, today is Friday mon+4; done on the last Mon, Wed, Fri
        val h = habit(Schedule.Weekdays(setOf(1, 3, 5)), mon - 14, mon, mon + 2, mon + 4)
        assertEquals(3, currentStreak(h, mon + 4, monStart))
    }

    @Test fun weeklyStreakSkipsUnfinishedCurrentWeek() {
        val h = habit(Schedule.Weekly(3), mon - 21,
            mon - 14, mon - 13, mon - 12, // met
            mon - 7, mon - 5, mon - 3, // met
            mon) // current week in progress
        assertEquals(2, currentStreak(h, mon + 1, monStart))
        assertEquals(2, bestStreak(h, mon + 1, monStart))
    }

    @Test fun todayNotYetDoneKeepsStreak() {
        val h = habit(Schedule.Daily, mon - 10, mon - 3, mon - 2, mon - 1)
        assertEquals(3, currentStreak(h, mon, monStart))
        assertEquals(4, currentStreak(h.copy(done = h.done + mon), mon, monStart))
    }

    @Test fun missedDayBreaksStreakButBestRemembers() {
        val h = habit(Schedule.Daily, mon - 10, mon - 9, mon - 8, mon - 7, mon - 1)
        assertEquals(1, currentStreak(h, mon, monStart))
        assertEquals(3, bestStreak(h, mon, monStart))
    }

    @Test fun newHabitRate() {
        // created 5 days ago counting today, done on 4 of them including today
        val h = habit(Schedule.Daily, mon - 4, mon - 4, mon - 3, mon - 1, mon)
        assertEquals(0.8f, rate30(h, mon)!!, 0.001f)
    }

    @Test fun rateIgnoresUntickedToday() {
        val h = habit(Schedule.Daily, mon - 1, mon - 1)
        assertEquals(1f, rate30(h, mon)!!, 0.001f)
        assertNull(rate30(habit(Schedule.Daily, mon), mon))
    }

    @Test fun leftToday() {
        val data = HabitData(
            habits = listOf(
                habit(Schedule.Daily, mon - 5, mon), // ticked today: not left
                habit(Schedule.Daily, mon - 5), // left
                habit(Schedule.Weekdays(setOf(2)), mon - 5), // not due on Monday
                habit(Schedule.Weekly(1), mon - 5, mon - 1), // met on Sunday, the first day of this week
                habit(Schedule.Weekly(3), mon - 5), // left
            ),
            tasks = listOf(Task(1, "open"), Task(2, "done", doneOn = mon), Task(3, "open too")),
        )
        assertEquals(2 to 2, HabitStats.leftToday(data, mon, weekStart = 7))
        assertTrue(HabitStats.anythingToday(data, mon))
        assertFalse(HabitStats.anythingToday(HabitData(habits = listOf(habit(Schedule.Weekdays(setOf(2)), mon))), mon))
    }

    @Test fun weeklyNotLeftOnceTickedToday() {
        // reminders use this: a 3-a-week habit ticked today must not remind, though the week isn't met yet
        assertFalse(HabitStats.isLeftToday(habit(Schedule.Weekly(3), mon - 5, mon), mon, monStart))
        assertTrue(HabitStats.isLeftToday(habit(Schedule.Weekly(3), mon - 5), mon, monStart))
    }

    @Test fun weeklyRate() {
        // 14 days, 3/week expected = 6, done 3
        val h = habit(Schedule.Weekly(3), mon - 14, mon - 14, mon - 10, mon - 3)
        assertEquals(0.5f, rate30(h, mon)!!, 0.001f)
    }
}
