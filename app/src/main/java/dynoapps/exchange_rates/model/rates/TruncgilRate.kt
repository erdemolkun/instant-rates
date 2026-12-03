package dynoapps.exchange_rates.model.rates

/** A Truncgil Finans rate. [type] is the feed's key, such as "USD" or "GRA" (gram gold). */
class TruncgilRate : BuySellRate() {

    override fun toRateType() {
        rateType = when (type) {
            "USD" -> IRate.USD
            "EUR" -> IRate.EUR
            "GRA" -> IRate.ONS_TRY
            else -> IRate.UNKNOWN
        }
    }
}
