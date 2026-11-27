package com.example.potioncalc

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.potioncalc.data.db.AppDatabase
import com.example.potioncalc.data.db.UserPriceDao
import com.example.potioncalc.data.db.UserPriceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPriceDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: UserPriceDao

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        dao = db.userPriceDao()
    }

    @After fun tearDown() = db.close()

    @Test fun writeReadResetOneAndAll() = runBlocking {
        dao.upsert(UserPriceEntity("T4_BURDOCK", 12000))
        dao.upsert(UserPriceEntity("T6_MILK", 45050))
        assertEquals(2, dao.observeAll().first().size)
        dao.delete("T4_BURDOCK")
        assertEquals(listOf("T6_MILK"), dao.observeAll().first().map { it.itemId })
        dao.deleteAll()
        assertEquals(0, dao.observeAll().first().size)
    }
}
