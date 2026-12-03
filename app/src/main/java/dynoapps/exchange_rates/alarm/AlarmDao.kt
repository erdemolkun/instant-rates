package dynoapps.exchange_rates.alarm

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Data access object for [Alarm]. */
@Dao
interface AlarmDao {

    /** @return the row ID of the newly inserted alarm. */
    @Insert
    suspend fun insert(alarm: Alarm): Long

    /** Every alarm, emitted again whenever the table changes. */
    @Query("SELECT * FROM " + Alarm.TABLE_NAME)
    fun observeAll(): Flow<List<Alarm>>

    /** @return the number of deleted alarms, which should always be 1. */
    @Query("DELETE FROM " + Alarm.TABLE_NAME + " WHERE " + Alarm.COLUMN_ID + " = :id")
    suspend fun deleteById(id: Long): Int

    /** @return the number of updated alarms, which should always be 1. */
    @Query("UPDATE " + Alarm.TABLE_NAME + " SET is_enabled = :enabled WHERE " + Alarm.COLUMN_ID + " = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean): Int
}
