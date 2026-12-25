package app.olauncher.habits

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** Habits and tasks in one small JSON file, rewritten whole through a temp file so a crash can't corrupt it. */
class HabitStore(private val file: File) {

    constructor(context: Context) : this(File(context.filesDir, FILE_NAME))

    fun load(): HabitData = synchronized(lock) {
        if (!file.exists()) HabitData() else decode(file.readText())
    }

    fun save(data: HabitData) = synchronized(lock) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        // synced before the rename, or a power cut can leave an empty file on some filesystems (F2FS)
        FileOutputStream(tmp).use { it.write(encode(data).toByteArray()); it.fd.sync() }
        if (!tmp.renameTo(file)) {
            tmp.delete()
            error("Could not write ${file.name}")
        }
    }

    /** Load, change and save under one lock, so concurrent writers can't drop each other's edits. */
    fun update(change: (HabitData) -> HabitData): HabitData = synchronized(lock) {
        change(load()).also { save(it) }
    }

    companion object {
        private const val FILE_NAME = "habits.json"
        private val lock = Any()

        fun encode(data: HabitData): String = JSONObject()
            .put("habits", JSONArray(data.habits.map { h ->
                JSONObject()
                    .put("id", h.id)
                    .put("name", h.name)
                    .put("schedule", when (val s = h.schedule) {
                        Schedule.Daily -> JSONObject().put("type", "daily")
                        is Schedule.Weekdays -> JSONObject().put("type", "weekdays").put("days", JSONArray(s.days.sorted()))
                        is Schedule.Weekly -> JSONObject().put("type", "weekly").put("target", s.target)
                    })
                    .put("createdOn", h.createdOn)
                    .apply { h.reminder?.let { put("reminder", it) } }
                    .put("done", JSONArray(h.done.sorted()))
                    .apply { h.icon?.let { put("icon", it) } }
            }))
            .put("tasks", JSONArray(data.tasks.map { t ->
                JSONObject().put("id", t.id).put("title", t.title)
                    .apply { t.doneOn?.let { put("doneOn", it) } }
                    .apply { t.icon?.let { put("icon", it) } }
            }))
            .toString()

        fun decode(json: String): HabitData {
            val root = JSONObject(json)
            val habits = root.optJSONArray("habits").objects().map { o ->
                val s = o.getJSONObject("schedule")
                Habit(
                    id = o.getInt("id"),
                    name = o.getString("name"),
                    schedule = when (s.getString("type")) {
                        "weekdays" -> Schedule.Weekdays(s.getJSONArray("days").ints().toSet())
                        "weekly" -> Schedule.Weekly(s.getInt("target"))
                        else -> Schedule.Daily
                    },
                    createdOn = o.getInt("createdOn"),
                    reminder = if (o.has("reminder")) o.getInt("reminder") else null,
                    done = o.optJSONArray("done").ints().toSet(),
                    icon = o.optStringOrNull("icon"),
                )
            }
            val tasks = root.optJSONArray("tasks").objects().map { o ->
                Task(o.getInt("id"), o.getString("title"), if (o.has("doneOn")) o.getInt("doneOn") else null, o.optStringOrNull("icon"))
            }
            return HabitData(habits, tasks)
        }

        private fun JSONObject.optStringOrNull(name: String): String? = if (has(name)) getString(name) else null
        private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else List(length()) { getJSONObject(it) }
        private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else List(length()) { getInt(it) }
    }
}
