package dynoapps.exchange_rates.alarm

/** Tells the user an alarm fired. */
fun interface AlarmNotifier {
    fun notify(triggered: TriggeredAlarm)
}
