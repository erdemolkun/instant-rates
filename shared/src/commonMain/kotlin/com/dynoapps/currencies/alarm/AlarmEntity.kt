package com.dynoapps.currencies.alarm

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import kotlin.jvm.JvmField

/**
 * How an [Alarm] is stored. Fields are exposed with [JvmField] so Room sees exactly the same
 * columns as the original Java entity; the database has no migrations, so the schema must not
 * change. The ids are those of [SourceType], [RateType] and [ValueType].
 */
@Entity(tableName = AlarmEntity.TABLE_NAME)
class AlarmEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(index = true, name = COLUMN_ID)
    @JvmField
    var id: Long = 0

    @ColumnInfo(name = "value")
    @JvmField
    var value: Float? = null

    @ColumnInfo(name = "is_above")
    @JvmField
    var isAbove: Boolean = false

    @ColumnInfo(name = "is_enabled")
    @JvmField
    var isEnabled: Boolean = true

    /** A [RateType.id]. */
    @ColumnInfo(name = "rate_type")
    @JvmField
    var rateType: Int = 0

    /** A [SourceType.id]. */
    @ColumnInfo(name = "source_type")
    @JvmField
    var sourceType: Int = 0

    /** A [ValueType.id], or -1 for none. */
    @JvmField
    var value_type: Int = -1

    companion object {
        const val TABLE_NAME = "tables"
        const val COLUMN_ID = "_id"

    }
}


/** The alarm, or null if it has no value or an unknown rate type. Its source may no longer exist. */
fun AlarmEntity.toAlarm(): Alarm? = Alarm(
    id = id,
    value = value ?: return null,
    isAbove = isAbove,
    source = SourceType(sourceType),
    rateType = RateType.fromId(rateType) ?: return null,
    valueType = ValueType.fromId(value_type),
    isEnabled = isEnabled,
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity().also {
    it.id = id
    it.value = value
    it.isAbove = isAbove
    it.sourceType = source.id
    it.rateType = rateType.id
    it.value_type = valueType?.id ?: -1
    it.isEnabled = isEnabled
}
