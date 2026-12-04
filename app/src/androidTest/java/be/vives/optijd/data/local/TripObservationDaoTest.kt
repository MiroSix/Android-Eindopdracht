package be.vives.optijd.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.vives.optijd.data.local.TestData.brugge
import be.vives.optijd.data.local.TestData.brussel
import be.vives.optijd.data.local.TestData.gent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripObservationDaoTest {

    private lateinit var db: OpTijdDatabase
    private lateinit var routeDao: RouteDao
    private lateinit var observationDao: TripObservationDao

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OpTijdDatabase::class.java,
        ).build()
        routeDao = db.routeDao()
        observationDao = db.tripObservationDao()
        runBlocking { db.stationDao().upsertAll(listOf(brugge, gent, brussel)) }
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun deletingRoute_deletesItsTripObservations() = runTest {
        val routeId = routeDao.insert(TestData.route(userId = "user-a"))
        observationDao.insertAll(
            listOf(
                TestData.observation(routeId, vehicleId = "IC1832"),
                TestData.observation(routeId, vehicleId = "IC1833"),
            ),
        )

        routeDao.delete(routeId, "user-a")

        assertEquals(emptyList<TripObservationEntity>(), observationDao.getForRoute(routeId, "user-a"))
    }

    @Test
    fun deletingStationUsedByRoute_isImpossible() = runTest {
        routeDao.insert(TestData.route(userId = "user-a"))

        assertThrows(SQLiteConstraintException::class.java) {
            db.openHelper.writableDatabase.execSQL("DELETE FROM stations WHERE id = ?", arrayOf(gent.id))
        }
    }

    @Test
    fun insertAll_sameRouteTrainAndDepartureTwice_keepsTheExistingRow() = runTest {
        val routeId = routeDao.insert(TestData.route(userId = "user-a"))
        val manualId = observationDao.insert(TestData.observation(routeId).copy(arrivalDelay = 3, isManual = true))

        observationDao.insertAll(listOf(TestData.observation(routeId).copy(arrivalDelay = 8)))

        val stored = observationDao.getForRoute(routeId, "user-a").single()
        assertEquals(manualId, stored.id)
        assertEquals(3, stored.arrivalDelay)
        assertTrue(stored.isManual)
    }

    @Test
    fun insert_duplicateRouteTrainAndDeparture_throws() = runTest {
        val routeId = routeDao.insert(TestData.route(userId = "user-a"))
        observationDao.insert(TestData.observation(routeId))

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { observationDao.insert(TestData.observation(routeId)) }
        }
    }

    @Test
    fun observeForUser_returnsOnlyThatUsersObservationsNewestFirst() = runTest {
        val routeA1 = routeDao.insert(TestData.route(userId = "user-a", label = "A1"))
        val routeA2 = routeDao.insert(TestData.route(userId = "user-a", label = "A2"))
        val routeB = routeDao.insert(TestData.route(userId = "user-b", label = "B"))
        observationDao.insertAll(
            listOf(
                TestData.observation(routeA1, vehicleId = "IC1", scheduledDeparture = 1_000),
                TestData.observation(routeA2, vehicleId = "IC2", scheduledDeparture = 3_000),
                TestData.observation(routeA1, vehicleId = "IC3", scheduledDeparture = 2_000),
                TestData.observation(routeB, vehicleId = "IC4", scheduledDeparture = 4_000),
            ),
        )

        val all = observationDao.observeForUser("user-a", routeId = null).first()
        val onlyA1 = observationDao.observeForUser("user-a", routeId = routeA1).first()
        val otherUsersRoute = observationDao.observeForUser("user-a", routeId = routeB).first()

        assertEquals(listOf("IC2", "IC3", "IC1"), all.map { it.vehicleId })
        assertEquals(listOf("IC3", "IC1"), onlyA1.map { it.vehicleId })
        assertEquals(emptyList<TripObservationEntity>(), otherUsersRoute)
    }

    @Test
    fun readsAndDeleteById_ofAnotherUsersObservation_returnNothing() = runTest {
        val routeId = routeDao.insert(TestData.route(userId = "user-a"))
        val id = observationDao.insert(TestData.observation(routeId))

        assertNull(observationDao.getById(id, "user-b"))
        assertEquals(emptyList<TripObservationEntity>(), observationDao.getForRoute(routeId, "user-b"))
        assertEquals(emptyList<TripObservationEntity>(), observationDao.observeForRoute(routeId, "user-b").first())
        assertEquals(0, observationDao.delete(id, "user-b"))
        assertEquals(id, observationDao.getById(id, "user-a")?.id)
    }
}
