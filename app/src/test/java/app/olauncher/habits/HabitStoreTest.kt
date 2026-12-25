package app.olauncher.habits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.nio.file.Files

class HabitStoreTest {

    private val data = HabitData(
        habits = listOf(
            Habit(1, "Read", Schedule.Daily, 20800, reminder = 21 * 60, done = setOf(20801, 20802)),
            Habit(2, "Gym", Schedule.Weekdays(setOf(1, 3, 5)), 20790, icon = "fitness_center"),
            Habit(3, "Run \"far\"", Schedule.Weekly(3), 20795, done = setOf(20808)),
        ),
        tasks = listOf(Task(4, "Call the bank", icon = "call"), Task(5, "Done one", doneOn = 20808)),
    )

    @Test fun roundTripThroughFile() {
        val dir = Files.createTempDirectory("habits").toFile()
        val store = HabitStore(dir.resolve("habits.json"))
        assertEquals(HabitData(), store.load()) // missing file means empty
        store.save(data)
        assertEquals(data, store.load())
        assertFalse(dir.resolve("habits.json.tmp").exists())
        assertEquals(6, data.nextId())
        dir.deleteRecursively()
    }

    @Test fun iconsResolveWithDefaults() {
        assertEquals(HabitIcons.all.getValue("call"), HabitIcons.resolve("call", isTask = true))
        assertEquals(HabitIcons.all.getValue(HabitIcons.DEFAULT_HABIT), HabitIcons.resolve(null, isTask = false))
        assertEquals(HabitIcons.all.getValue(HabitIcons.DEFAULT_TASK), HabitIcons.resolve("removed_icon", isTask = true))
        // a stored key the app no longer knows still loads; it just shows the default
        val old = HabitStore.decode("""{"habits":[],"tasks":[{"id":1,"title":"t","icon":"removed_icon"}]}""")
        assertEquals("removed_icon", old.tasks.single().icon)
    }

    @Test fun updateAppliesChange() {
        val dir = Files.createTempDirectory("habits").toFile()
        val store = HabitStore(dir.resolve("habits.json"))
        store.save(data)
        store.update { it.copy(tasks = emptyList()) }
        assertEquals(emptyList<Task>(), store.load().tasks)
        dir.deleteRecursively()
    }
}
