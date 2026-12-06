package be.vives.optijd.domain.model

/** The user's app settings, stored on the device (DataStore). */
data class Settings(
    /** Minimum transfer time `m` in minutes (0–10), used to decide Missed Transfers. */
    val minTransferMinutes: Int,
    val autoLoggingEnabled: Boolean,
)
