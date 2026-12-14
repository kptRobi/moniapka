package pl.moniapka.planer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CompletionDaoTest {
    private lateinit var db: AppDatabase

    @Before fun open() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
    }

    @After fun close() = db.close()

    @Test fun zapisujeIUsuwaOdhaczenia() = runBlocking {
        val dao = db.completionDao()
        dao.insert(CompletionEntity("a"))
        dao.insert(CompletionEntity("a"))
        dao.insert(CompletionEntity("b"))
        assertEquals(setOf("a", "b"), dao.observeKeys().first().toSet())
        dao.delete("a")
        assertEquals(listOf("b"), dao.observeKeys().first())
    }
}
