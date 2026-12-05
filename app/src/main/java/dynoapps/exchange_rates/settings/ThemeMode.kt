package dynoapps.exchange_rates.settings

/** Whether the app is light, dark, or follows the device's dark theme setting. */
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
    ;

    /** Whether the app is dark in this mode, with [systemDark] the device setting. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemDark
    }
}
