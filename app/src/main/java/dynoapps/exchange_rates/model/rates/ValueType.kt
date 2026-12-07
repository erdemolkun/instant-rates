package dynoapps.exchange_rates.model.rates

/** Which value of a rate: buy/sell sources have both, average sources one. [id] is stored in alarms. */
enum class ValueType(val id: Int) {
    BUY(1),
    SELL(2),
    AVG(3),
    ;

    companion object {
        /** The value type stored as [id], or null when none was (the old `ValueType.NONE`, -1). */
        fun fromId(id: Int): ValueType? = entries.firstOrNull { it.id == id }
    }
}
