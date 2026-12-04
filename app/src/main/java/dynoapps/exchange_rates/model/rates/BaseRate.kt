package dynoapps.exchange_rates.model.rates

abstract class BaseRate internal constructor() : IConvertable, IRate {

    var type: String? = null

    @get:IRate.RateDef
    override var rateType: Int = IRate.UNKNOWN
        protected set
}
