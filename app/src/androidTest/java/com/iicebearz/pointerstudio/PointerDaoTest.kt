package com.iicebearz.pointerstudio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.iicebearz.pointerstudio.data.AppDb
import com.iicebearz.pointerstudio.data.GlobalSettings
import com.iicebearz.pointerstudio.data.TypeConfig
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PointerDaoTest {
    private lateinit var db: AppDb

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDb::class.java).allowMainThreadQueries().build()
    }
    @After fun close() = db.close()

    @Test fun rowsAreKeyedByTypeInt() {
        val d = db.dao()
        d.upsert(TypeConfig.blank(1000).copy(enabled = true))
        d.upsert(TypeConfig.blank(1002).copy(sizeDp = 64))
        d.upsert(TypeConfig.blank(1000).copy(enabled = false)) // upsert menimpa baris int yang sama
        assertEquals(2, d.allTypes().size)
        assertFalse(d.type(1000)!!.enabled)
        assertEquals(64, d.type(1002)!!.sizeDp)
        assertNull(d.type(1008))
    }

    @Test fun overridesDefaultToNullAndFollowGlobal() {
        val d = db.dao()
        d.upsert(TypeConfig.blank(1008))
        val c = d.type(1008)!!
        assertNull(c.sizeDp); assertNull(c.opacityPercent); assertNull(c.rotationDeg)
        d.upsertSettings(GlobalSettings(sizeDp = 80))
        assertEquals(80, c.sizeDp ?: d.settings()!!.sizeDp)
        d.upsert(c.copy(sizeDp = 32))
        assertEquals(32, d.type(1008)!!.sizeDp)
        d.upsert(d.type(1008)!!.copy(sizeDp = null))
        assertNull(d.type(1008)!!.sizeDp) // null tersimpan sebagai null, bukan 0
    }

    @Test fun revIncrementsPerType() {
        val d = db.dao()
        val a = TypeConfig.blank(1000); d.upsert(a)
        d.upsert(d.type(1000)!!.copy(rev = d.type(1000)!!.rev + 1))
        d.upsert(TypeConfig.blank(1002).copy(rev = 5))
        assertEquals(1, d.type(1000)!!.rev)
        assertEquals(5, d.type(1002)!!.rev)
    }
}
