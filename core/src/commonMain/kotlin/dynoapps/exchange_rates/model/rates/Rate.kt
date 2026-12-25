package dynoapps.exchange_rates.model.rates

/** A rate a source reported, as the source's converter parsed it. */
sealed interface Rate {
    val type: RateType

    /** The value of [valueType]; average rates have one value for every type. */
    fun value(valueType: ValueType): Float
}

/** A rate with one value, such as a market average. */
data class AvgRate(override val type: RateType, val value: Float) : Rate {
    override fun value(valueType: ValueType): Float = value
}

/** A rate with separate buying (Alış) and selling (Satış) prices. */
data class BuySellRate(override val type: RateType, val buy: Float, val sell: Float) : Rate {
    override fun value(valueType: ValueType): Float = when (valueType) {
        ValueType.BUY -> buy
        ValueType.SELL -> sell
        ValueType.AVG -> (buy + sell) / 2
    }
}

/** The rate of [type] in this list, if any. */
fun List<Rate>?.rateOf(type: RateType): Rate? = this?.firstOrNull { it.type == type }
