package app.olauncher.habits

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.olauncher.MainActivity
import app.olauncher.R
import java.util.Calendar

/** One inexact daily alarm per habit with a reminder; the alarm's request code is the habit id. */
object Reminders {
    private const val CHANNEL_ID = "habit_reminders"
    const val EXTRA_ID = "habit_id"
    const val EXTRA_OPEN = "open"
    const val OPEN_HABITS = "habits"
    private const val WINDOW_MS = 10 * 60 * 1000L

    fun schedule(context: Context, habit: Habit) {
        val minutes = habit.reminder ?: return cancel(context, habit.id)
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60)
            set(Calendar.MINUTE, minutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        // A 10-minute window (the shortest allowed without SCHEDULE_EXACT_ALARM) keeps within the spec's 15 minutes;
        // setAndAllowWhileIdle would let the system defer it by up to an hour
        context.getSystemService(AlarmManager::class.java)
            .setWindow(AlarmManager.RTC_WAKEUP, at.timeInMillis, WINDOW_MS, alarmIntent(context, habit.id))
    }

    fun cancel(context: Context, habitId: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context, habitId))
    }

    /** Setting an alarm again replaces it, so this is safe to call at every start. A damaged file schedules nothing. */
    fun scheduleAll(context: Context) =
        runCatching { HabitStore(context).load() }.getOrNull()?.habits?.forEach { schedule(context, it) }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.habit_reminders_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    private fun alarmIntent(context: Context, habitId: Int): PendingIntent = PendingIntent.getBroadcast(
        context, habitId,
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_ID, habitId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun onAlarm(context: Context, habitId: Int) {
        val habit = HabitStore(context).load().habits.firstOrNull { it.id == habitId } ?: return
        schedule(context, habit) // next day
        if (!HabitStats.isLeftToday(habit, HabitStats.today(), HabitStats.localeWeekStart())) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, habitId,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN, OPEN_HABITS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(habit.name)
            .setContentText(context.getString(R.string.habits))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(habitId, notification)
        } catch (_: SecurityException) {
            // permission revoked between the check and the post
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(Reminders.EXTRA_ID, -1)
        if (id >= 0) Reminders.onAlarm(context, id)
    }
}

/** Alarms are dropped on reboot and on app update; put them back. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED)
            Reminders.scheduleAll(context)
    }
}
