package dynoapps.exchange_rates.alarm

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType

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

/**
 * A price alarm: it fires when the [rateType] from [source] crosses [value], upwards if [isAbove],
 * downwards otherwise. [valueType] picks buy or sell for buy/sell sources (sell when null).
 */
data class Alarm(
    val id: Long = 0,
    val value: Float,
    val isAbove: Boolean,
    val source: SourceType,
    val rateType: RateType,
    val valueType: ValueType? = null,
    val isEnabled: Boolean = true,
) {
    /** Identifies the alarm's notification: one per rate type and source. */
    val notificationId: Int
        get() = rateType.id * 100 + source.id

    companion object {
        /** By source, then rate type, then value. */
        val COMPARATOR: Comparator<Alarm> = compareBy<Alarm>({ it.source.id }, { it.rateType.id }).thenBy { it.value }
    }
}

/** The alarm, or null if it has no value or refers to a removed source or rate type. */
fun AlarmEntity.toAlarm(): Alarm? = Alarm(
    id = id,
    value = value ?: return null,
    isAbove = isAbove,
    source = SourceType.fromId(sourceType) ?: return null,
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
