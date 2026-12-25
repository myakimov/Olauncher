package app.olauncher.habits

import java.util.Calendar
import java.util.TimeZone

/** Pure date logic for habits. [weekStart] is the first weekday of the week, 1 = Monday .. 7 = Sunday. */
object HabitStats {

    /** 1970-01-01 was a Thursday (4). */
    fun weekday(day: Int): Int = Math.floorMod(day + 3, 7) + 1

    fun weekStartOf(day: Int, weekStart: Int): Int = day - Math.floorMod(weekday(day) - weekStart, 7)

    fun isDue(habit: Habit, day: Int): Boolean = when (val s = habit.schedule) {
        Schedule.Daily, is Schedule.Weekly -> true
        is Schedule.Weekdays -> weekday(day) in s.days
    }

    /** Ticks in the week containing [day]. */
    fun weekProgress(habit: Habit, day: Int, weekStart: Int): Int {
        val start = weekStartOf(day, weekStart)
        return habit.done.count { it in start until start + 7 }
    }

    private fun weekMet(habit: Habit, weekFirstDay: Int, weekStart: Int): Boolean =
        weekProgress(habit, weekFirstDay, weekStart) >= (habit.schedule as Schedule.Weekly).target

    /** Consecutive done due days (or met weeks) up to [today]; an unfinished today or current week doesn't break it. */
    fun currentStreak(habit: Habit, today: Int, weekStart: Int): Int {
        if (habit.schedule is Schedule.Weekly) {
            var week = weekStartOf(today, weekStart)
            if (!weekMet(habit, week, weekStart)) week -= 7
            var streak = 0
            while (week + 6 >= habit.createdOn && weekMet(habit, week, weekStart)) {
                streak++
                week -= 7
            }
            return streak
        }
        var day = if (today in habit.done) today else today - 1
        var streak = 0
        while (day >= habit.createdOn) {
            if (isDue(habit, day)) {
                if (day !in habit.done) break
                streak++
            }
            day--
        }
        return streak
    }

    fun bestStreak(habit: Habit, today: Int, weekStart: Int): Int {
        var best = 0
        var run = 0
        if (habit.schedule is Schedule.Weekly) {
            var week = weekStartOf(habit.createdOn, weekStart)
            while (week <= today) {
                if (weekMet(habit, week, weekStart)) best = maxOf(best, ++run)
                else if (week + 6 < today) run = 0 // the unfinished current week doesn't reset the run
                week += 7
            }
            return best
        }
        for (day in habit.createdOn..today) {
            if (!isDue(habit, day)) continue
            if (day in habit.done) best = maxOf(best, ++run)
            else if (day != today) run = 0
        }
        return best
    }

    /** Done ÷ due over the last 30 days since creation, 0..1; today counts only once ticked. Null when nothing was due yet. */
    fun rate30(habit: Habit, today: Int): Float? {
        val from = maxOf(habit.createdOn, today - 29)
        val to = if (today in habit.done) today else today - 1
        if (to < from) return if (today in habit.done) 1f else null
        val days = from..to
        val done = habit.done.count { it in days }
        return when (val s = habit.schedule) {
            is Schedule.Weekly -> {
                val expected = s.target * (to - from + 1) / 7f
                minOf(1f, done / expected)
            }
            else -> {
                val due = days.count { isDue(habit, it) }
                if (due == 0) null else days.count { isDue(habit, it) && it in habit.done } / due.toFloat()
            }
        }
    }

    /** Still to do [today]: due, not ticked today and, for weekly ones, target not yet met. Decides reminders too. */
    fun isLeftToday(habit: Habit, today: Int, weekStart: Int): Boolean =
        isDue(habit, today) && today !in habit.done &&
            (habit.schedule as? Schedule.Weekly)?.let { weekProgress(habit, today, weekStart) < it.target } != false

    /** Open tasks and habits left today. */
    fun leftToday(data: HabitData, today: Int, weekStart: Int): Pair<Int, Int> =
        data.tasks.count { it.doneOn == null } to data.habits.count { isLeftToday(it, today, weekStart) }

    /** Whether anything is on today's list at all: a task, or a habit due today. */
    fun anythingToday(data: HabitData, today: Int): Boolean =
        data.tasks.any { it.doneOn == null || it.doneOn == today } || data.habits.any { isDue(it, today) }

    /** Today's local epoch day. */
    fun today(now: Long = System.currentTimeMillis(), tz: TimeZone = TimeZone.getDefault()): Int =
        Math.floorDiv(now + tz.getOffset(now), 86_400_000L).toInt()

    /** Locale's first day of week, as 1 = Monday .. 7 = Sunday. */
    fun localeWeekStart(): Int = when (val d = Calendar.getInstance().firstDayOfWeek) {
        Calendar.SUNDAY -> 7
        else -> d - 1
    }
}
