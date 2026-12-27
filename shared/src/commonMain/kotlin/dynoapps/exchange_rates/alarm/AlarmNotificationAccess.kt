package dynoapps.exchange_rates.alarm

/** Whether a fired alarm can show its notification. */
fun interface AlarmNotificationAccess {
    fun canNotify(): Boolean
}
