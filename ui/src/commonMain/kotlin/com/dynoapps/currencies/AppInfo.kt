package com.dynoapps.currencies

/** What only the app itself knows about it. A debug build has a [name] of its own. */
data class AppInfo(
    val name: String,
    /** Without the build type, e.g. "0.4.10" for "0.4.10 Debug". */
    val version: String,
    /** The rates server's address. */
    val ratesServerUrl: String,
)
