package com.dynoapps.currencies

import java.io.File

/** Where the app keeps its settings and alarms, in the place that each system has for that. */
internal fun appFolder(
    osName: String = System.getProperty("os.name"),
    home: String = System.getProperty("user.home"),
    environment: (String) -> String? = System::getenv,
): File {
    val parent = when {
        osName.startsWith("Mac") -> File(home, "Library/Application Support")
        osName.startsWith("Windows") -> File(environment("APPDATA") ?: "$home\\AppData\\Roaming")
        else -> File(environment("XDG_DATA_HOME")?.takeIf { it.isNotEmpty() } ?: "$home/.local/share")
    }
    return File(parent, "Instant Rates")
}
