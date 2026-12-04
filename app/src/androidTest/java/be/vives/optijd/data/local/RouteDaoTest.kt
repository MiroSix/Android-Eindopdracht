package be.vives.optijd.data.local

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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RouteDaoTest {

    private lateinit var db: OpTijdDatabase
    private lateinit var routeDao: RouteDao

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OpTijdDatabase::class.java,
        ).build()
        routeDao = db.routeDao()
        runBlocking { db.stationDao().upsertAll(listOf(brugge, gent, brussel)) }
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun observeForUser_returnsOnlyThatUsersRoutesWithTheirStations() = runTest {
        routeDao.insert(TestData.route(userId = "user-a", label = "A"))
        routeDao.insert(TestData.route(userId = "user-b", label = "B"))

        val routes = routeDao.observeForUser("user-a").first()

        assertEquals(listOf("A"), routes.map { it.route.label })
        assertEquals(brugge, routes.single().from)
        assertEquals(brussel, routes.single().to)
        assertEquals(gent, routes.single().transfer)
    }

    @Test
    fun observeById_ofAnotherUsersRoute_isNull() = runTest {
        val id = routeDao.insert(TestData.route(userId = "user-a"))

        assertEquals("user-a", routeDao.observeById(id, "user-a").first()?.route?.userId)
        assertNull(routeDao.observeById(id, "user-b").first())
    }

    @Test
    fun updateDetails_changesTheRouteButKeepsLastLoggedDate() = runTest {
        val id = routeDao.insert(TestData.route(userId = "user-a", label = "Oud"))
        routeDao.setLastLoggedDate(id, epochDay = 20_000)

        val updated = routeDao.updateDetails(TestData.route(userId = "user-a", label = "Nieuw").copy(id = id))

        val stored = routeDao.getForUser("user-a").single().route
        assertEquals(1, updated)
        assertEquals("Nieuw", stored.label)
        assertEquals(20_000L, stored.lastLoggedDate)
    }

    @Test
    fun updateDetailsAndDelete_byAnotherUser_changeNothing() = runTest {
        val id = routeDao.insert(TestData.route(userId = "user-a", label = "A"))

        val updated = routeDao.updateDetails(TestData.route(userId = "user-b", label = "B").copy(id = id))
        val deleted = routeDao.delete(id, "user-b")

        assertEquals(0, updated)
        assertEquals(0, deleted)
        assertEquals(listOf("A"), routeDao.getForUser("user-a").map { it.route.label })
    }
}
