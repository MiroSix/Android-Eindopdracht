package be.vives.optijd.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.vives.optijd.data.local.TestData.brugge
import be.vives.optijd.data.local.TestData.brussel
import be.vives.optijd.data.local.TestData.gent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StationDaoTest {

    private lateinit var db: OpTijdDatabase
    private lateinit var stationDao: StationDao

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OpTijdDatabase::class.java,
        ).build()
        stationDao = db.stationDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun search_matchesPartOfTheNameCaseInsensitiveSortedByName() = runTest {
        stationDao.upsertAll(listOf(gent, brussel, brugge, gent.copy(id = "BE.NMBS.008893120", name = "Gent-Dampoort")))

        val result = stationDao.search("gent").first()

        assertEquals(listOf("Gent-Dampoort", "Gent-Sint-Pieters"), result.map { it.name })
    }

    @Test
    fun upsertAll_refreshesExistingStationsAndCountReflectsTable() = runTest {
        stationDao.upsertAll(listOf(brugge, gent))
        stationDao.upsertAll(listOf(brugge.copy(name = "Brugge (nieuw)")))

        assertEquals(2, stationDao.count())
        assertEquals("Brugge (nieuw)", stationDao.getById(brugge.id)?.name)
    }
}
