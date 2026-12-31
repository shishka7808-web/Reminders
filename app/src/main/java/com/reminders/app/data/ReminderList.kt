package com.reminders.app.data

/**
 * A user-visible reminder list. Every reminder belongs to exactly one list.
 *
 * @param id             Unique id. The main system list always uses [ReminderLists.SYSTEM_ID].
 * @param name           User-facing name. The system list's display name comes from
 *                       resources (it follows the app language and cannot be renamed).
 * @param nameColorArgb  ARGB color of the list name (0 = theme default text color).
 *                       Never affects the icon color, which is always the app violet.
 * @param iconKey        Key of the list icon (see [ListIcons]).
 * @param isSystem       True for the main "Основные напоминания" list: it is created
 *                       automatically and can neither be deleted nor renamed.
 * @param createdAtEpoch Creation timestamp (epoch ms), used for stable ordering.
 */
data class ReminderList(
    val id: String,
    val name: String,
    val nameColorArgb: Long = 0L,
    val iconKey: String = ListIcons.DEFAULT_KEY,
    val isSystem: Boolean = false,
    val createdAtEpoch: Long = System.currentTimeMillis()
)

object ReminderLists {
    /** Fixed id of the main system list (stable across installs, upgrades and backups). */
    const val SYSTEM_ID = "system-main"

    /** Stored name of the system list (the UI shows a localized name from resources). */
    const val SYSTEM_NAME = "Основные"
}

/**
 * Icon keys available for reminder lists. Every list icon is rendered with the app's
 * violet accent color; the chosen name color never changes the icon color.
 */
object ListIcons {
    const val CHECK = "check"
    const val WORK = "work"
    const val SHOPPING = "shopping"
    const val HOME = "home"
    const val FAVORITE = "favorite"
    const val STAR = "star"
    const val CLOCK = "clock"
    const val FLAG = "flag"
    const val SCHOOL = "school"

    /** Icon keys offered when creating/editing a custom list (the system list is always CHECK). */
    val CUSTOM_KEYS = listOf(WORK, SHOPPING, HOME, FAVORITE, STAR, CLOCK, FLAG, SCHOOL)

    /** Default icon for a newly created custom list. */
    const val DEFAULT_KEY = WORK

    /** The system list icon is always a check mark. */
    const val SYSTEM_KEY = CHECK

    fun isValid(key: String): Boolean = key == CHECK || key in CUSTOM_KEYS
}
