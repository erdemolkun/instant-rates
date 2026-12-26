package dynoapps.exchange_rates

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import dynoapps.exchange_rates.alarm.AlarmDao
import dynoapps.exchange_rates.alarm.AlarmEntity

/**
 * The user's alarms. Each platform opens it with its own SQLite: Android with the phone's, which keeps
 * the app small, and iOS with a bundled one.
 */
@Database(entities = [AlarmEntity::class], version = 1, exportSchema = false)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun alarm(): AlarmDao
}

/** Makes the database where Room can't look its class up by name. Room generates the actual ones. */
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
