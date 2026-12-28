package app.olauncher.habits

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.AdapterHabitBinding
import app.olauncher.databinding.DialogHabitEditBinding
import app.olauncher.databinding.DialogHabitProgressBinding
import app.olauncher.databinding.FragmentHabitsBinding
import app.olauncher.helper.OlDialog
import app.olauncher.helper.accentColor
import app.olauncher.helper.createDialog
import app.olauncher.helper.dpToPx
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.showPopupMenu
import app.olauncher.helper.showToast
import app.olauncher.ui.BaseFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormatSymbols
import java.util.Calendar
import kotlin.math.abs

class HabitsFragment : BaseFragment() {

    private companion object {
        const val DEFAULT_REMINDER = 20 * 60
        const val ITEM = 0
        const val HEADER = 1
        const val SWIPE_BACK_DISTANCE = 100 // px, as the home screen's swipes
    }

    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!
    private lateinit var store: HabitStore
    private var data = HabitData()
    private var today = HabitStats.today()
    private val weekStart = HabitStats.localeWeekStart()
    private var dialog: OlDialog? = null
    /** Lists habits not due today too; a fragment field, so it's off each time Habits opens. */
    private var showAll = false
    private val adapter = Adapter()

    private val viewModel: MainViewModel by activityViewModels()

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.isRequestingPermission = false
        if (!granted) requireContext().showToast(R.string.habit_notifications_blocked)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        store = HabitStore(requireContext())
        binding.list.layoutManager = LinearLayoutManager(requireContext())
        binding.list.adapter = adapter
        val swipeBack = SwipeBack()
        binding.root.setOnTouchListener(swipeBack)
        binding.list.addOnItemTouchListener(swipeBack)
        binding.add.setOnClickListener { showEditor(null, null) }
        binding.showAll.setOnClickListener {
            showAll = !showAll
            binding.showAll.setTextColor(requireContext().getColorFromAttr(if (showAll) R.attr.primaryColor else R.attr.primaryColorTrans50))
            render()
        }
        tintLabel(binding.habitsLabel)
    }

    override fun onResume() {
        super.onResume()
        today = HabitStats.today() // the day may have changed while we were away
        change { d -> d.copy(tasks = d.tasks.filter { it.doneOn == null || it.doneOn >= today }) }
    }

    override fun onDestroyView() {
        dialog?.dismiss()
        dialog = null
        _binding = null
        super.onDestroyView()
    }

    /** Applies [edit] to the stored data off the main thread, then redraws. */
    private fun change(edit: (HabitData) -> HabitData) {
        viewLifecycleOwner.lifecycleScope.launch {
            data = withContext(Dispatchers.IO) { store.update(edit) }
            render()
            progressRefresh?.invoke()
        }
    }

    private fun render() {
        // added order whatever the state: ticking never moves an item
        val tasks = data.tasks.filter { it.doneOn == null || it.doneOn == today }.map { Row.TaskRow(it) }
        val rows = data.habits.filter { showAll || HabitStats.isDue(it, today) }.map { Row.HabitRow(it) } +
            (if (tasks.isEmpty()) emptyList() else listOf(Row.TasksHeader) + tasks)
        adapter.rows = rows
        adapter.notifyDataSetChanged()
        binding.empty.isVisible = rows.isEmpty()
    }

    private fun toggle(habit: Habit, day: Int) = change { d ->
        d.copy(habits = d.habits.map {
            if (it.id != habit.id) it
            else it.copy(
                done = if (day in it.done) it.done - day else it.done + day,
                createdOn = minOf(it.createdOn, day), // ticking before creation extends the history
            )
        })
    }

    private fun toggle(task: Task) = change { d ->
        d.copy(tasks = d.tasks.map { if (it.id == task.id) it.copy(doneOn = if (it.doneOn == null) today else null) else it })
    }

    private fun showDialog(newDialog: OlDialog) {
        dialog?.dismiss()
        dialog = newDialog
        newDialog.showRespectingStatusBar()
    }

    private fun confirmDelete(onConfirm: () -> Unit) = showDialog(
        requireContext().createDialog(
            title = R.string.habit_delete_title,
            action = R.string.habit_delete,
            message = R.string.habit_delete_message,
            onAction = onConfirm,
        )
    )

    private fun delete(habit: Habit) = confirmDelete {
        Reminders.cancel(requireContext(), habit.id)
        change { d -> d.copy(habits = d.habits.filter { it.id != habit.id }) }
    }

    private fun delete(task: Task) = confirmDelete {
        change { d -> d.copy(tasks = d.tasks.filter { it.id != task.id }) }
    }

    // --- add / edit -------------------------------------------------------------------------

    /** Adds when both are null, otherwise edits the given habit or task. */
    private fun showEditor(habit: Habit?, task: Task?) {
        val context = requireContext()
        var b: DialogHabitEditBinding? = null
        var isTask = task != null
        var schedule: Schedule = habit?.schedule ?: Schedule.Daily
        var days = (habit?.schedule as? Schedule.Weekdays)?.days ?: emptySet()
        var target = (habit?.schedule as? Schedule.Weekly)?.target ?: 3
        var reminder = habit?.reminder
        var icon = habit?.icon ?: task?.icon
        val accent = context.accentColor()

        fun TextView.selected(on: Boolean) =
            setTextColor(context.getColorFromAttr(if (on) R.attr.primaryColor else R.attr.primaryColorTrans50))

        fun refresh() = b?.apply {
            kindHabit.selected(!isTask)
            kindTask.selected(isTask)
            habitOptions.isVisible = !isTask
            scheduleDaily.selected(schedule is Schedule.Daily)
            scheduleWeekdays.selected(schedule is Schedule.Weekdays)
            scheduleWeekly.selected(schedule is Schedule.Weekly)
            weekdays.isVisible = schedule is Schedule.Weekdays
            for (i in 0 until weekdays.childCount) {
                val v = weekdays.getChildAt(i) as TextView
                v.selected(v.tag as Int in days)
            }
            weeklyTarget.isVisible = schedule is Schedule.Weekly
            targetValue.text = resources.getQuantityString(R.plurals.habit_times_per_week, target, target)
            reminderTime.text = reminder?.let { formatTime(it) } ?: getString(R.string.off)
            reminderTime.selected(reminder != null)
            reminderRemove.isVisible = reminder != null
            reminderStepper.isVisible = reminder != null
            val shown = icon?.takeIf { it in HabitIcons.all } ?: if (isTask) HabitIcons.DEFAULT_TASK else HabitIcons.DEFAULT_HABIT
            for (i in 0 until iconRow.childCount) {
                val v = iconRow.getChildAt(i) as ImageView
                v.setColorFilter(if (v.tag == shown) accent!! else context.getColorFromAttr(R.attr.primaryColorTrans50))
            }
        }

        val title = when {
            habit != null || task != null -> R.string.habit_edit
            else -> R.string.habit_new
        }
        val editor = context.createDialog(
            title = title,
            action = R.string.habit_save,
            validate = {
                val name = b?.name?.text?.toString()?.trim().orEmpty()
                when {
                    name.isEmpty() -> { context.showToast(R.string.habit_name_required); false }
                    !isTask && schedule is Schedule.Weekdays && days.isEmpty() -> { context.showToast(R.string.habit_weekday_required); false }
                    else -> true
                }
            },
            onAction = {
                val name = b!!.name.text.toString().trim()
                val finalSchedule = when (schedule) {
                    is Schedule.Weekdays -> Schedule.Weekdays(days)
                    is Schedule.Weekly -> Schedule.Weekly(target)
                    Schedule.Daily -> Schedule.Daily
                }
                if (isTask) saveTask(task, name, icon) else saveHabit(habit, name, finalSchedule, reminder, icon)
            },
        ) { container ->
            DialogHabitEditBinding.inflate(layoutInflater, container, false).also { b = it }.root
        }

        b!!.apply {
            kindRow.isVisible = habit == null && task == null
            name.setText(habit?.name ?: task?.title)
            kindHabit.setOnClickListener { isTask = false; refresh() }
            iconPicker.isVisible = accent != null // no accent color, and no icons, before Android 12
            if (accent != null) for ((key, res) in HabitIcons.all) {
                val size = 40.dpToPx()
                iconRow.addView(ImageView(context).apply {
                    tag = key
                    setImageResource(res)
                    setPadding(8.dpToPx(), 8.dpToPx(), 8.dpToPx(), 8.dpToPx())
                    setBackgroundResource(android.R.drawable.list_selector_background)
                    contentDescription = key.replace('_', ' ')
                    setOnClickListener { icon = key; refresh() }
                }, LinearLayout.LayoutParams(size, size))
            }
            kindTask.setOnClickListener { isTask = true; refresh() }
            scheduleDaily.setOnClickListener { schedule = Schedule.Daily; refresh() }
            scheduleWeekdays.setOnClickListener { schedule = Schedule.Weekdays(days); refresh() }
            scheduleWeekly.setOnClickListener { schedule = Schedule.Weekly(target); refresh() }
            targetMinus.setOnClickListener { target = (target - 1).coerceAtLeast(1); refresh() }
            targetPlus.setOnClickListener { target = (target + 1).coerceAtMost(7); refresh() }
            val names = DateFormatSymbols.getInstance().shortWeekdays // indexed by Calendar.SUNDAY..SATURDAY
            for (i in 0 until 7) {
                val day = (weekStart - 1 + i) % 7 + 1
                weekdays.addView(TextView(context, null, 0, R.style.TextSmallBold).apply {
                    tag = day
                    text = names[day % 7 + 1] // 1 = Monday -> Calendar.MONDAY (2) .. 7 = Sunday -> Calendar.SUNDAY (1)
                    gravity = Gravity.CENTER
                    setPadding(0, 8.dpToPx(), 0, 8.dpToPx())
                    setBackgroundResource(android.R.drawable.list_selector_background)
                    setOnClickListener { days = if (day in days) days - day else days + day; refresh() }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            reminderTime.setOnClickListener { if (reminder == null) { reminder = DEFAULT_REMINDER; refresh() } }
            // shortcut: 5-minute steps keep tapping short; reminders may arrive 15 minutes late anyway
            fun step(by: Int) { reminder = Math.floorMod((reminder ?: DEFAULT_REMINDER) + by, 24 * 60); refresh() }
            hourMinus.setOnClickListener { step(-60) }
            hourPlus.setOnClickListener { step(60) }
            minuteMinus.setOnClickListener { step(-5) }
            minutePlus.setOnClickListener { step(5) }
            reminderRemove.setOnClickListener { reminder = null; refresh() }
        }
        refresh()
        showDialog(editor)
    }

    private fun saveTask(task: Task?, title: String, icon: String?) = change { d ->
        if (task == null) d.copy(tasks = d.tasks + Task(d.nextId(), title, icon = icon))
        else d.copy(tasks = d.tasks.map { if (it.id == task.id) it.copy(title = title, icon = icon) else it })
    }

    private fun saveHabit(habit: Habit?, name: String, schedule: Schedule, reminder: Int?, icon: String?) {
        val context = requireContext().applicationContext
        if (reminder != null && habit?.reminder == null) askForNotifications()
        viewLifecycleOwner.lifecycleScope.launch {
            var saved: Habit? = null
            data = withContext(Dispatchers.IO) {
                store.update { d ->
                    if (habit == null) {
                        val h = Habit(d.nextId(), name, schedule, today, reminder, icon = icon).also { saved = it }
                        d.copy(habits = d.habits + h)
                    } else d.copy(habits = d.habits.map {
                        if (it.id == habit.id) it.copy(name = name, schedule = schedule, reminder = reminder, icon = icon).also { h -> saved = h } else it
                    })
                }
            }
            saved?.let { Reminders.schedule(context, it) }
            if (_binding != null) render()
        }
    }

    private fun askForNotifications() {
        val context = requireContext()
        Reminders.ensureChannel(context)
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            viewModel.isRequestingPermission = true
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        else context.showToast(R.string.habit_notifications_blocked)
    }

    private fun formatTime(minutes: Int): String {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60)
            set(Calendar.MINUTE, minutes % 60)
        }
        return DateFormat.getTimeFormat(requireContext()).format(c.time)
    }

    // --- progress ---------------------------------------------------------------------------

    private fun showProgress(habitId: Int) {
        val context = requireContext()
        var b: DialogHabitProgressBinding? = null
        val habit = data.habits.firstOrNull { it.id == habitId } ?: return
        val progress = context.createDialog(
            title = 0,
            titleText = habit.name,
            action = R.string.okay,
        ) { container ->
            DialogHabitProgressBinding.inflate(layoutInflater, container, false).also { b = it }.root
        }

        fun fill() {
            val h = data.habits.firstOrNull { it.id == habitId } ?: return
            val unit = if (h.schedule is Schedule.Weekly) R.plurals.habit_weeks else R.plurals.habit_days
            val cur = HabitStats.currentStreak(h, today, weekStart)
            val best = HabitStats.bestStreak(h, today, weekStart)
            val rate = HabitStats.rate30(h, today)?.let { "${Math.round(it * 100)}%" } ?: "\u2013"
            b!!.stats.text = listOf(
                getString(R.string.habit_streak_current, resources.getQuantityString(unit, cur, cur)),
                getString(R.string.habit_streak_best, resources.getQuantityString(unit, best, best)),
                getString(R.string.habit_rate, rate),
            ).joinToString("\n")
            fillGrid(b!!.grid, h)
        }

        fill()
        // redraw the dialog after each tick in it
        progressRefresh = { fill() }
        progress.setOnDismissListener { progressRefresh = null }
        showDialog(progress)
    }

    private var progressRefresh: (() -> Unit)? = null

    private fun fillGrid(grid: LinearLayout, habit: Habit) {
        val context = grid.context
        grid.removeAllViews()
        val names = DateFormatSymbols.getInstance().shortWeekdays
        val firstWeek = HabitStats.weekStartOf(today, weekStart) - 7 * 7
        val header = LinearLayout(context)
        for (i in 0 until 7) {
            val day = (weekStart - 1 + i) % 7 + 1
            header.addView(cell(context, names[day % 7 + 1].take(2), R.attr.primaryColorTrans50), weight())
        }
        grid.addView(header)
        for (w in 0 until 8) {
            val row = LinearLayout(context)
            for (i in 0 until 7) {
                val day = firstWeek + w * 7 + i
                val done = day in habit.done
                val color = when {
                    day > today -> R.attr.primaryColorTrans50
                    done -> R.attr.primaryColor
                    else -> R.attr.primaryColorTrans50
                }
                val label = if (done) "\u25CF" else if (day > today) "" else "\u00B7"
                row.addView(cell(context, label, color).apply {
                    if (day <= today) {
                        setBackgroundResource(android.R.drawable.list_selector_background)
                        setOnClickListener { toggle(habit, day) }
                    }
                }, weight())
            }
            grid.addView(row)
        }
    }

    private fun cell(context: android.content.Context, text: String, colorAttr: Int) =
        TextView(context, null, 0, R.style.TextSmall).apply {
            this.text = text
            gravity = Gravity.CENTER
            setPadding(0, 6.dpToPx(), 0, 6.dpToPx())
            setTextColor(context.getColorFromAttr(colorAttr))
        }

    /** The row the user just tapped: its strike is drawn on or erased; every other bind shows the end state. */
    private var animateRow: String? = null

    private fun strike(name: StrikeTextView, key: String, done: Boolean) {
        name.strikeColor = name.context.accentColor() ?: name.context.getColorFromAttr(R.attr.primaryColor)
        val animate = animateRow == key
        if (animate) animateRow = null
        name.setStruck(done, animate)
        name.setTextColor(name.context.getColorFromAttr(if (done) R.attr.primaryColorTrans50 else R.attr.primaryColor))
    }

    /** The icon before a row's name, sized and spaced like app icons on the home screen; none before Android 12. */
    private fun setRowIcon(name: TextView, @DrawableRes res: Int) {
        val accent = name.context.accentColor()
        val size = name.textSize.toInt()
        val icon = accent?.let {
            ContextCompat.getDrawable(name.context, res)?.mutate()?.apply {
                setTint(it)
                setBounds(0, 0, size, size)
            }
        }
        name.compoundDrawablePadding = size / 2
        name.setCompoundDrawablesRelative(icon, null, null, null)
    }

    /** Section labels take the icons' accent color; before Android 12 they keep their dimmed XML color. */
    private fun tintLabel(label: TextView) {
        label.context.accentColor()?.let { label.setTextColor(it) }
    }

    /** Short weekday names in the locale's week order, e.g. "Mon, Wed". */
    private fun weekdayNames(days: Set<Int>): String {
        val names = DateFormatSymbols.getInstance().shortWeekdays // indexed by Calendar.SUNDAY..SATURDAY
        return (0 until 7).map { (weekStart - 1 + it) % 7 + 1 }.filter { it in days }.joinToString(", ") { names[it % 7 + 1] }
    }

    private fun weight() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    // --- swipe back ------------------------------------------------------------------------

    /**
     * A horizontal swipe opposite to the one that opens Habits (either way when that's Off) goes back home.
     * On the list it takes over the touch once clearly sideways, so the row under the finger isn't ticked.
     */
    private inner class SwipeBack : View.OnTouchListener, RecyclerView.OnItemTouchListener {
        private val slop = ViewConfiguration.get(requireContext()).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f

        private fun isBackSwipe(e: MotionEvent, minDistance: Int): Boolean {
            val dx = e.x - downX
            val dy = e.y - downY
            if (abs(dx) < minDistance || abs(dx) < abs(dy)) return false
            return when (Prefs(requireContext()).habitsSwipeSide) {
                Constants.HabitsSwipe.LEFT -> dx > 0
                Constants.HabitsSwipe.RIGHT -> dx < 0
                else -> true
            }
        }

        private fun handleUp(e: MotionEvent) {
            if (isBackSwipe(e, SWIPE_BACK_DISTANCE)) findNavController().popBackStack()
        }

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y }
                MotionEvent.ACTION_UP -> handleUp(e)
            }
            return true
        }

        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y }
                MotionEvent.ACTION_MOVE -> return isBackSwipe(e, slop)
            }
            return false
        }

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
            if (e.actionMasked == MotionEvent.ACTION_UP) handleUp(e)
        }

        override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit
    }

    // --- list -------------------------------------------------------------------------------

    private sealed interface Row {
        data class HabitRow(val habit: Habit) : Row
        data class TaskRow(val task: Task) : Row
        data object TasksHeader : Row
    }

    private inner class Adapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        var rows: List<Row> = emptyList()

        inner class Holder(val b: AdapterHabitBinding) : RecyclerView.ViewHolder(b.root)

        override fun getItemCount() = rows.size

        override fun getItemViewType(position: Int) = if (rows[position] == Row.TasksHeader) HEADER else ITEM

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == HEADER)
                object : RecyclerView.ViewHolder(inflater.inflate(R.layout.adapter_habit_header, parent, false).also { tintLabel(it as TextView) }) {}
            else Holder(AdapterHabitBinding.inflate(inflater, parent, false))
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val b = (holder as? Holder)?.b ?: return // the header has nothing to bind
            val context = b.root.context
            when (val row = rows[position]) {
                Row.TasksHeader -> Unit
                is Row.HabitRow -> {
                    val h = row.habit
                    val due = HabitStats.isDue(h, today) // false only while "All" is on
                    val done = due && today in h.done
                    b.name.text = h.name
                    setRowIcon(b.name, HabitIcons.resolve(h.icon, isTask = false))
                    strike(b.name, "h${h.id}", done)
                    b.detail.setTextColor(context.accentColor() ?: context.getColorFromAttr(R.attr.primaryColorTrans50))
                    b.detail.text = when (val s = h.schedule) {
                        is Schedule.Weekly -> getString(R.string.habit_this_week, HabitStats.weekProgress(h, today, weekStart), s.target)
                        is Schedule.Weekdays -> if (due) "" else weekdayNames(s.days)
                        Schedule.Daily -> ""
                    }
                    // not due today: not tickable, but the long-press menu still edits or deletes it
                    b.root.setOnClickListener { if (due) { animateRow = "h${h.id}"; toggle(h, today) } }
                    b.root.setOnLongClickListener {
                        b.name.showPopupMenu(configure = { menu ->
                            menu.add(0, 1, 0, R.string.habit_progress)
                            menu.add(0, 2, 1, R.string.habit_edit)
                            menu.add(0, 3, 2, R.string.habit_delete)
                        }) { item ->
                            when (item.itemId) {
                                1 -> showProgress(h.id)
                                2 -> showEditor(h, null)
                                3 -> delete(h)
                            }
                        }
                        true
                    }
                }
                is Row.TaskRow -> {
                    val t = row.task
                    b.name.text = t.title
                    setRowIcon(b.name, HabitIcons.resolve(t.icon, isTask = true))
                    strike(b.name, "t${t.id}", t.doneOn != null)
                    b.detail.text = ""
                    b.root.setOnClickListener { animateRow = "t${t.id}"; toggle(t) }
                    b.root.setOnLongClickListener {
                        b.name.showPopupMenu(configure = { menu ->
                            menu.add(0, 2, 0, R.string.habit_edit)
                            menu.add(0, 3, 1, R.string.habit_delete)
                        }) { item ->
                            when (item.itemId) {
                                2 -> showEditor(null, t)
                                3 -> delete(t)
                            }
                        }
                        true
                    }
                }
            }
        }
    }
}
