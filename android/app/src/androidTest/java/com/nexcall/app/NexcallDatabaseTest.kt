package com.nexcall.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexcall.app.data.local.BlockedNumberEntity
import com.nexcall.app.data.local.NexcallDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NexcallDatabaseTest {

    private lateinit var db: NexcallDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NexcallDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun blockAndUnblockNumberInRoom() = runBlocking {
        val dao = db.blockedNumberDao()
        dao.upsert(BlockedNumberEntity("+573001234567", "300 123 4567", "Spam"))
        assertTrue(dao.isBlocked("+573001234567"))
        dao.delete("+573001234567")
        assertFalse(dao.isBlocked("+573001234567"))
    }
}
