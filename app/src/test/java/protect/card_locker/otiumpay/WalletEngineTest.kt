package protect.card_locker.otiumpay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WalletEngineTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    @Test
    fun paysAndRecordsApproval() {
        val engine = WalletEngine()
        val record = engine.pay(1234, now)
        assertEquals(0, record.code)
        assertTrue(record.approved)
        assertEquals(listOf(record), engine.records)
    }

    @Test
    fun eachTapUsesTheNextAtc() {
        val engine = WalletEngine()
        engine.pay(100, now)
        engine.pay(200, now)
        assertEquals(listOf(2, 1), engine.records.map { it.atc })
        assertEquals(3, engine.nextAtc)
    }

    @Test
    fun declinesOverThePerTapLimit() {
        val engine = WalletEngine(DemoIssuer(DemoIssuer.Limits(perTapMax = 1000, dailyMax = null, tapsPerHour = null)))
        val record = engine.pay(1001, now)
        assertEquals(61, record.code)
    }
}
