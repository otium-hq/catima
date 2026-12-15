package protect.card_locker.otiumpay

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OtiumHmacTest {
    private val vector = load("otium-hmac-vector.json")

    @Test
    fun derivesMkAcWithEmvOptionA() {
        val actual = OtiumHmac.deriveMkAc(hex(vector.getString("imk")), vector.getString("pan"), vector.getString("psn"))
        assertEquals(vector.getString("mk_ac"), actual.hex())
    }

    @Test
    fun derivesTheAtcKeyWithHkdf() {
        val actual = OtiumHmac.deriveAtcKey(hex(vector.getString("mk_ac")), vector.getString("pan"), vector.getString("psn"), vector.getInt("atc"))
        assertEquals(vector.getString("atc_key"), actual.hex())
    }

    @Test
    fun cryptogramIsTruncatedHmacOverTheRawValues() {
        val objects = vector.getJSONArray("data_objects")
        val values = (0 until objects.length()).map { objects.getJSONArray(it).getString(1) }
        val actual = OtiumHmac.cryptogram(hex(vector.getString("hmac_key")), values.map(::hex))
        assertEquals(vector.getString("expected_9F26"), actual.hex())
    }

    companion object {
        fun load(name: String): JSONObject =
            JSONObject(requireNotNull(OtiumHmacTest::class.java.getResourceAsStream(name)).bufferedReader().readText())

        fun hex(s: String): ByteArray = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

        fun ByteArray.hex(): String = joinToString("") { "%02X".format(it) }
    }
}
