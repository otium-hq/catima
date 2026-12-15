package protect.card_locker.otiumpay

import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** pay-client's otium-hmac key chain, ported for the local Otium Pay demo. TEST-ONLY keys. */
object OtiumHmac {
    private const val ATC_KEY_BYTES = 32
    private const val CRYPTOGRAM_BYTES = 8

    /** EMV Book 2 A1.4.1 Option A: 3DES the rightmost 16 digits of PAN|PSN and their complement, then odd parity. */
    fun deriveMkAc(imk: ByteArray, pan: String, psn: String): ByteArray {
        val y = (pan + psn).takeLast(16).padStart(16, '0').chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val cipher = Cipher.getInstance("DESede/ECB/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(imk + imk.copyOf(8), "DESede"))
        }
        val zl = cipher.doFinal(y)
        val zr = cipher.doFinal(ByteArray(8) { (y[it].toInt() xor 0xFF).toByte() })
        return (zl + zr).map(::oddParity).toByteArray()
    }

    /** HKDF-SHA256 of MK_AC, no salt, info = pan|psn|atc as 4 hex digits. */
    fun deriveAtcKey(mkAc: ByteArray, pan: String, psn: String, atc: Int): ByteArray {
        val prk = hmac(ByteArray(32), mkAc)
        val info = (pan + "|" + psn + "|" + "%04X".format(atc)).toByteArray()
        return hmac(prk, info + byteArrayOf(1)).copyOf(ATC_KEY_BYTES)
    }

    /** 9F26: HMAC-SHA256 over the 11 raw values back to back (CVN 18 order), first 8 bytes. */
    fun cryptogram(atcKey: ByteArray, values: List<ByteArray>): ByteArray =
        hmac(atcKey, values.reduce(ByteArray::plus)).copyOf(CRYPTOGRAM_BYTES)

    private fun hmac(key: ByteArray, data: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(data) }

    private fun oddParity(b: Byte): Byte {
        val high = b.toInt() and 0xFE
        return (if (Integer.bitCount(high) % 2 == 0) high or 1 else high).toByte()
    }
}
