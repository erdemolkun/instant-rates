package dynoapps.exchange_rates.model.rates

/**
 * A Central Bank of the Republic of Türkiye (TCMB) indicative rate. [type] is "USD", "EUR" or
 * "EURUSD" for the EUR/USD cross rate.
 */
class TcmbRate : BuySellRate() {

    override fun toRateType() {
        rateType = when (type) {
            "USD" -> IRate.USD
            "EUR" -> IRate.EUR
            "EURUSD" -> IRate.EUR_USD
            else -> IRate.UNKNOWN
        }
    }
}
