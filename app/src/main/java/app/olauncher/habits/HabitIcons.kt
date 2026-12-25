package app.olauncher.habits

import androidx.annotation.DrawableRes
import app.olauncher.R

/** The icons a habit or task can show, by stable key (stored in habits.json), in picker order. */
object HabitIcons {
    const val DEFAULT_HABIT = "repeat"
    const val DEFAULT_TASK = "task_alt"

    val all: Map<String, Int> = linkedMapOf(
        "repeat" to R.drawable.habit_icon_repeat,
        "task_alt" to R.drawable.habit_icon_task_alt,
        "fitness_center" to R.drawable.habit_icon_fitness_center,
        "directions_run" to R.drawable.habit_icon_directions_run,
        "directions_walk" to R.drawable.habit_icon_directions_walk,
        "directions_bike" to R.drawable.habit_icon_directions_bike,
        "pool" to R.drawable.habit_icon_pool,
        "self_improvement" to R.drawable.habit_icon_self_improvement,
        "sports_soccer" to R.drawable.habit_icon_sports_soccer,
        "water_drop" to R.drawable.habit_icon_water_drop,
        "bedtime" to R.drawable.habit_icon_bedtime,
        "restaurant" to R.drawable.habit_icon_restaurant,
        "nutrition" to R.drawable.habit_icon_nutrition,
        "medication" to R.drawable.habit_icon_medication,
        "smoke_free" to R.drawable.habit_icon_smoke_free,
        "no_drinks" to R.drawable.habit_icon_no_drinks,
        "menu_book" to R.drawable.habit_icon_menu_book,
        "edit_note" to R.drawable.habit_icon_edit_note,
        "school" to R.drawable.habit_icon_school,
        "translate" to R.drawable.habit_icon_translate,
        "music_note" to R.drawable.habit_icon_music_note,
        "palette" to R.drawable.habit_icon_palette,
        "chess_knight" to R.drawable.habit_icon_chess_knight,
        "mobile_off" to R.drawable.habit_icon_mobile_off,
        "do_not_disturb_on" to R.drawable.habit_icon_do_not_disturb_on,
        "timer" to R.drawable.habit_icon_timer,
        "cleaning_services" to R.drawable.habit_icon_cleaning_services,
        "local_laundry_service" to R.drawable.habit_icon_local_laundry_service,
        "shopping_cart" to R.drawable.habit_icon_shopping_cart,
        "pets" to R.drawable.habit_icon_pets,
        "potted_plant" to R.drawable.habit_icon_potted_plant,
        "call" to R.drawable.habit_icon_call,
        "savings" to R.drawable.habit_icon_savings,
        "payments" to R.drawable.habit_icon_payments,
        "work" to R.drawable.habit_icon_work,
        "mail" to R.drawable.habit_icon_mail,
        "favorite" to R.drawable.habit_icon_favorite,
        "star" to R.drawable.habit_icon_star,
    )

    /** The picked icon, or the default for its kind when none was picked or the key is no longer known. */
    @DrawableRes
    fun resolve(key: String?, isTask: Boolean): Int =
        all[key] ?: all.getValue(if (isTask) DEFAULT_TASK else DEFAULT_HABIT)
}
