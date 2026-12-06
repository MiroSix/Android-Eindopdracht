package be.vives.optijd.data.repository

import be.vives.optijd.data.remote.irail.IRailApi
import be.vives.optijd.data.remote.irail.toDirectJourneyOrNull
import be.vives.optijd.data.remote.irail.toTransferJourneyOrNull
import be.vives.optijd.domain.model.Journey
import be.vives.optijd.domain.model.Route
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** [JourneyRepository] on top of iRail `/connections`. */
class JourneyRepositoryImpl(private val api: IRailApi, private val clock: Clock) : JourneyRepository {

    override suspend fun refresh(route: Route): List<Journey> {
        return journeysFrom(route, clock.instant())
    }

    override suspend fun journeysFrom(route: Route, from: Instant): List<Journey> {
        // iRail expects Belgian local time.
        val local = from.atZone(BRUSSELS)
        val response = api.connections(
            fromId = route.from.id,
            toId = route.to.id,
            date = local.format(DATE_FORMAT),
            time = local.format(TIME_FORMAT),
        )
        val transfer = route.transfer
        return if (transfer == null) {
            // An empty `vias` list also means "no transfer".
            response.connection.filter { it.vias?.via.isNullOrEmpty() }.mapNotNull { it.toDirectJourneyOrNull() }
        } else {
            response.connection.mapNotNull { it.toTransferJourneyOrNull(transfer.id) }
        }
    }

    private companion object {
        val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")
        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("ddMMyy")
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HHmm")
    }
}
