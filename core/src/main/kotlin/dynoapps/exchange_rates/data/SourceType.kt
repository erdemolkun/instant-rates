package dynoapps.exchange_rates.data

/**
 * A rate source. [id] is stored in preferences and in alarms, so ids never change and are never
 * reused: 2 (Enpara), 4 (TlKur), 6 (Yahoo) and 7 (Paragaranti) belonged to sources removed because
 * their endpoints no longer exist, and 9 to Truncgil, removed because its answers were often cut off.
 */
enum class SourceType(val id: Int) {
    ALTININ(1),
    BIGPARA(3),
    YAPIKREDI(5),
    BLOOMBERGHT(8),
    TCMB(10),
    ;

    companion object {
        /** The source stored as [id], or null for a removed source or none. */
        fun fromId(id: Int): SourceType? = entries.firstOrNull { it.id == id }
    }
}
