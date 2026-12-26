package dynoapps.exchange_rates

import dynoapps.exchange_rates.data.SourceType

/** Sources as the rates server lists them, for the tests. The app itself knows none. */
object TestSources {
    val ALTININ = SourceType(1, "ALTININ")
    val BIGPARA = SourceType(3, "BIGPARA")
    val YAPIKREDI = SourceType(5, "YAPIKREDI")
    val BLOOMBERGHT = SourceType(8, "BLOOMBERGHT")
    val TCMB = SourceType(10, "TCMB")
}
