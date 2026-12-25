package app.olauncher.habits

/** Dates are local epoch days (days since 1970-01-01); weekdays are 1 = Monday .. 7 = Sunday. */
sealed interface Schedule {
    data object Daily : Schedule
    data class Weekdays(val days: Set<Int>) : Schedule
    data class Weekly(val target: Int) : Schedule
}

data class Habit(
    val id: Int,
    val name: String,
    val schedule: Schedule,
    val createdOn: Int,
    /** Minutes after midnight, or null for no reminder. */
    val reminder: Int? = null,
    val done: Set<Int> = emptySet(),
    /** Key in [HabitIcons], or null for the default habit icon. */
    val icon: String? = null,
)

data class Task(
    val id: Int,
    val title: String,
    /** Epoch day the task was ticked, or null while open. */
    val doneOn: Int? = null,
    /** Key in [HabitIcons], or null for the default task icon. */
    val icon: String? = null,
)

data class HabitData(
    val habits: List<Habit> = emptyList(),
    val tasks: List<Task> = emptyList(),
) {
    /** One id space for habits and tasks, so a habit id is also a unique alarm request code. */
    fun nextId(): Int = (habits.map { it.id } + tasks.map { it.id }).maxOrNull()?.plus(1) ?: 1
}
