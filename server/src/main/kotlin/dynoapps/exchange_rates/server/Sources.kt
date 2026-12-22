package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType

/**
 * The sources this server fetches. The app stores the ids in alarms and settings, so they never
 * change and are never reused: 2 (Enpara), 4 (TlKur), 6 (Yahoo) and 7 (Paragaranti) belonged to
 * sources removed because their endpoints no longer exist, and 9 to Truncgil, removed because its
 * answers were often cut off.
 */
object Sources {
    val ALTININ = SourceType(1, "ALTININ")
    val BIGPARA = SourceType(3, "BIGPARA")
    val YAPIKREDI = SourceType(5, "YAPIKREDI")
    val BLOOMBERGHT = SourceType(8, "BLOOMBERGHT")
    val TCMB = SourceType(10, "TCMB")
}
