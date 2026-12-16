package com.flipanddown.app

import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flipanddown.app.data.DatabaseStore
import com.flipanddown.app.domain.Session
import com.flipanddown.app.domain.Status
import com.flipanddown.app.sensor.FlipDetector
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun motionAndRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
            val readings = runBlocking {
                withTimeout(10000) { FlipDetector(context, 1).samples.take(5).toList() }
            }
            assertTrue(readings.all { it.first.isFinite() })
            assertEquals(5, readings.size)
        }
    }

    @Test
    fun roomIsIdempotentAndOrdered() {
        val db = Room.inMemoryDatabaseBuilder(context, DatabaseStore::class.java).build()
        try {
            runBlocking {
                val dao = db.history()
                val first = Session("one", 0, 60000, 60000, 60000, Status.COMPLETED, 1, "")
                val second = first.copy(id = "two", endedAt = 120000, status = Status.INTERRUPTED)
                dao.add(first, second, first)
                assertEquals(listOf(second, first), dao.observe().first())
                dao.clear()
                assertTrue(dao.observe().first().isEmpty())
            }
        } finally {
            db.close()
        }
    }
}
