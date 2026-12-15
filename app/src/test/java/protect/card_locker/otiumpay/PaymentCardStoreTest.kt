package protect.card_locker.otiumpay

import android.database.sqlite.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import protect.card_locker.TestHelpers

@RunWith(RobolectricTestRunner::class)
class PaymentCardStoreTest {
    private lateinit var db: SQLiteDatabase
    private lateinit var store: PaymentCardStore

    @Before
    fun setUp() {
        db = TestHelpers.getEmptyDb(RuntimeEnvironment.getApplication()).writableDatabase
        store = PaymentCardStore(db)
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun insertAndList() {
        val id = store.add("VISA", "0010", "2912", "OTIUM USER")
        val cards = store.list()
        assertEquals(1, cards.size)
        assertEquals(PaymentCard(id, "VISA", "0010", "2912", "OTIUM USER", false, false), cards[0])
    }

    @Test
    fun fullPanNotAcceptedAsLast4() {
        try {
            store.add("VISA", "4761739001010010", "2912", "X")
            throw AssertionError("full PAN accepted")
        } catch (e: IllegalArgumentException) {}
    }

    @Test
    fun defaultIsExclusive() {
        val a = store.add("VISA", "0010", "2912", "A")
        val b = store.add("MC", "1234", "3012", "B")
        store.setDefault(a)
        store.setDefault(b)
        assertFalse(store.list().first { it.id == a }.isDefault)
        assertTrue(store.list().first { it.id == b }.isDefault)
    }

    @Test
    fun lockAndRemove() {
        val id = store.add("VISA", "0010", "2912", "A")
        store.setLocked(id, true)
        assertTrue(store.list()[0].locked)
        store.remove(id)
        assertEquals(0, store.list().size)
    }

    @Test
    fun tapsArePersistedNewestFirst() {
        val id = store.add("VISA", "0010", "2912", "A")
        store.recordTap(id, 1, 1234, 0, 1000L)
        store.recordTap(id, 2, 500, 5, 2000L)
        val taps = store.taps(id)
        assertEquals(2, taps.size)
        assertEquals(PaymentRecord(2, 500, 5), taps[0].record)
        assertEquals(PaymentRecord(1, 1234, 0), taps[1].record)
    }
}
