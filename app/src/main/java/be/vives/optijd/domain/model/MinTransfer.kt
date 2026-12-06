package be.vives.optijd.domain.model

/**
 * `m`: the minimum transfer time in minutes (spec 03). A Transfer is missed when
 * d1 − d2 > S − m. It is a fixed value: the app has no setting to change it.
 */
const val MIN_TRANSFER_MINUTES = 2
