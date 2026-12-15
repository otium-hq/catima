package protect.card_locker.otiumpay

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import protect.card_locker.DBHelper

/** A stored payment card. Holds metadata only: scheme, last 4, expiry, holder. Never a full PAN or a key. */
data class PaymentCard(
    val id: Long,
    val scheme: String,
    val last4: String,
    val expiry: String,
    val holder: String,
    val isDefault: Boolean,
    val locked: Boolean
)

/** One persisted tap for a payment card. */
data class PaymentTap(val id: Long, val cardId: Long, val record: PaymentRecord, val timestamp: Long)

/**
 * Persistence for OTIUM Pay payment cards and their tap history. Lives in its own tables so the
 * normal card list, CSV import/export and sync paths never see payment cards.
 */
class PaymentCardStore(private val db: SQLiteDatabase) {
    fun add(scheme: String, last4: String, expiry: String, holder: String): Long {
        require(scheme.isNotBlank()) { "scheme required" }
        require(holder.isNotBlank()) { "holder required" }
        require(Regex("^[0-9]{4}$").matches(last4)) { "last4 must be exactly 4 digits" }
        require(Regex("^[0-9]{4}$").matches(expiry)) { "expiry must be YYMM" }
        val values = ContentValues().apply {
            put(DBHelper.PaymentCardDb.SCHEME, scheme)
            put(DBHelper.PaymentCardDb.LAST4, last4)
            put(DBHelper.PaymentCardDb.EXPIRY, expiry)
            put(DBHelper.PaymentCardDb.HOLDER, holder)
            put(DBHelper.PaymentCardDb.IS_DEFAULT, 0)
            put(DBHelper.PaymentCardDb.LOCKED, 0)
        }
        return db.insertOrThrow(DBHelper.PaymentCardDb.TABLE, null, values)
    }

    fun list(): List<PaymentCard> {
        val out = mutableListOf<PaymentCard>()
        db.rawQuery("SELECT * FROM " + DBHelper.PaymentCardDb.TABLE + " ORDER BY " + DBHelper.PaymentCardDb.ID, null).use { c ->
            while (c.moveToNext()) {
                out.add(PaymentCard(
                    id = c.getLong(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.ID)),
                    scheme = c.getString(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.SCHEME)),
                    last4 = c.getString(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.LAST4)),
                    expiry = c.getString(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.EXPIRY)),
                    holder = c.getString(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.HOLDER)),
                    isDefault = c.getInt(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.IS_DEFAULT)) != 0,
                    locked = c.getInt(c.getColumnIndexOrThrow(DBHelper.PaymentCardDb.LOCKED)) != 0
                ))
            }
        }
        return out
    }

    fun setDefault(id: Long) {
        db.beginTransaction()
        try {
            db.execSQL("UPDATE " + DBHelper.PaymentCardDb.TABLE + " SET " + DBHelper.PaymentCardDb.IS_DEFAULT + " = 0")
            db.execSQL("UPDATE " + DBHelper.PaymentCardDb.TABLE + " SET " + DBHelper.PaymentCardDb.IS_DEFAULT + " = 1 WHERE " + DBHelper.PaymentCardDb.ID + " = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setLocked(id: Long, locked: Boolean) {
        val values = ContentValues().apply { put(DBHelper.PaymentCardDb.LOCKED, if (locked) 1 else 0) }
        db.update(DBHelper.PaymentCardDb.TABLE, values, DBHelper.PaymentCardDb.ID + " = ?", arrayOf(id.toString()))
    }

    fun remove(id: Long) {
        db.delete(DBHelper.PaymentTapDb.TABLE, DBHelper.PaymentTapDb.CARD_ID + " = ?", arrayOf(id.toString()))
        db.delete(DBHelper.PaymentCardDb.TABLE, DBHelper.PaymentCardDb.ID + " = ?", arrayOf(id.toString()))
    }

    fun recordTap(cardId: Long, atc: Int, amountCents: Long, code: Int, timestamp: Long) {
        val values = ContentValues().apply {
            put(DBHelper.PaymentTapDb.CARD_ID, cardId)
            put(DBHelper.PaymentTapDb.ATC, atc)
            put(DBHelper.PaymentTapDb.AMOUNT_CENTS, amountCents)
            put(DBHelper.PaymentTapDb.CODE, code)
            put(DBHelper.PaymentTapDb.TIMESTAMP, timestamp)
        }
        db.insertOrThrow(DBHelper.PaymentTapDb.TABLE, null, values)
    }

    fun taps(cardId: Long): List<PaymentTap> {
        val out = mutableListOf<PaymentTap>()
        db.rawQuery(
            "SELECT * FROM " + DBHelper.PaymentTapDb.TABLE + " WHERE " + DBHelper.PaymentTapDb.CARD_ID + " = ? ORDER BY " + DBHelper.PaymentTapDb.ID + " DESC",
            arrayOf(cardId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out.add(PaymentTap(
                    id = c.getLong(c.getColumnIndexOrThrow(DBHelper.PaymentTapDb.ID)),
                    cardId = cardId,
                    record = PaymentRecord(
                        atc = c.getInt(c.getColumnIndexOrThrow(DBHelper.PaymentTapDb.ATC)),
                        amountCents = c.getLong(c.getColumnIndexOrThrow(DBHelper.PaymentTapDb.AMOUNT_CENTS)),
                        code = c.getInt(c.getColumnIndexOrThrow(DBHelper.PaymentTapDb.CODE))
                    ),
                    timestamp = c.getLong(c.getColumnIndexOrThrow(DBHelper.PaymentTapDb.TIMESTAMP))
                ))
            }
        }
        return out
    }
}
