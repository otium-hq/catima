package protect.card_locker.otiumpay

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** One approved or declined demo payment. amountCents is in US cents. */
data class PaymentRecord(val atc: Int, val amountCents: Long, val code: Int) {
    val approved: Boolean get() = code == 0
}

/**
 * The wallet's on-phone pay demo: the card side signs a tap with the issuer's per-ATC key and the
 * offline DemoIssuer decides it. No reader, no network; the real card in Otium Pay signs the real one.
 */
class WalletEngine(val issuer: DemoIssuer = DemoIssuer()) {
    var nextAtc: Int = 1
        private set
    private val _records = mutableListOf<PaymentRecord>()
    val records: List<PaymentRecord> get() = _records

    fun pay(amountCents: Long, now: Instant = Instant.now()): PaymentRecord {
        require(amountCents in 0..99_999_999_999L) { "amount out of range" }
        val atc = nextAtc++
        val tags = tagsFor(amountCents, atc, now)
        val cryptogram = OtiumHmac.cryptogram(issuer.atcKey(atc), DemoIssuer.SIGNED_TAGS.map(tags::getValue))
        val record = PaymentRecord(atc, amountCents, issuer.authorise(tags + ("9F26" to cryptogram), now))
        _records.add(0, record)
        return record
    }

    private fun tagsFor(amountCents: Long, atc: Int, now: Instant): Map<String, ByteArray> {
        val date = DATE.format(now.atOffset(ZoneOffset.UTC))
        return mapOf(
            "9F02" to "%012d".format(amountCents), "9F03" to "000000000000", "9F1A" to "0840",
            "95" to "0000000000", "5F2A" to "0840", "9A" to date, "9C" to "00",
            "9F37" to "12345678", "82" to "0000", "9F36" to "%04X".format(atc), "9F10" to "06011203A00000",
        ).mapValues { hex(it.value) }
    }

    companion object {
        private val DATE = DateTimeFormatter.ofPattern("yyMMdd")
        fun hex(s: String): ByteArray = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
