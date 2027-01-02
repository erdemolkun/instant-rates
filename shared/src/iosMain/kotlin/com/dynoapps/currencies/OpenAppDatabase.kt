package com.dynoapps.currencies

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** Opens the database in the file at [path], which it creates if it isn't there. Open it only once. */
fun openAppDatabase(path: String): AppDatabase = Room.databaseBuilder<AppDatabase>(name = path)
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
