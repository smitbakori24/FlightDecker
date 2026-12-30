package com.flightdecker.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HotelDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val lock = Any()
    private val _hotels = MutableStateFlow<List<HotelStay>>(emptyList())
    val hotels: StateFlow<List<HotelStay>> = _hotels.asStateFlow()

    init {
        _hotels.value = getAll()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_HOTELS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_HOTEL_NAME TEXT NOT NULL,
                $COL_CITY TEXT NOT NULL DEFAULT '',
                $COL_STAR_RATING INTEGER NOT NULL DEFAULT 0,
                $COL_ADDRESS TEXT NOT NULL DEFAULT '',
                $COL_BOOKING_NUMBER TEXT NOT NULL DEFAULT '',
                $COL_STATUS TEXT NOT NULL DEFAULT 'Confirmed',
                $COL_CHECK_IN_DATE TEXT NOT NULL,
                $COL_CHECK_IN_TIME TEXT NOT NULL DEFAULT '14:00',
                $COL_CHECK_OUT_DATE TEXT NOT NULL,
                $COL_CHECK_OUT_TIME TEXT NOT NULL DEFAULT '12:00',
                $COL_NIGHTS INTEGER NOT NULL DEFAULT 0,
                $COL_GUESTS INTEGER NOT NULL DEFAULT 0,
                $COL_ROOMS INTEGER NOT NULL DEFAULT 1,
                $COL_ROOM_TYPE TEXT NOT NULL DEFAULT '',
                $COL_GUEST_NAME TEXT NOT NULL DEFAULT '',
                $COL_BOOKED_BY TEXT NOT NULL DEFAULT '',
                $COL_HOTEL_EMAIL TEXT NOT NULL DEFAULT '',
                $COL_HOTEL_PHONE TEXT NOT NULL DEFAULT '',
                $COL_CANCELLATION TEXT NOT NULL DEFAULT '',
                $COL_TOTAL_AMOUNT TEXT NOT NULL DEFAULT '',
                $COL_LOCAL_AMOUNT TEXT NOT NULL DEFAULT '',
                $COL_AMOUNT_DUE TEXT NOT NULL DEFAULT '',
                $COL_NOTES TEXT NOT NULL DEFAULT '',
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_hotels_checkin ON $TABLE_HOTELS ($COL_CHECK_IN_DATE)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations go here with ALTER TABLE.
    }

    fun getAll(): List<HotelStay> = synchronized(lock) {
        val list = mutableListOf<HotelStay>()
        readableDatabase.query(
            TABLE_HOTELS,
            null,
            null,
            null,
            null,
            null,
            "$COL_CHECK_IN_DATE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toHotelStay())
            }
        }
        list
    }

    fun insert(stay: HotelStay): HotelStay {
        val now = System.currentTimeMillis()
        val withTs = stay.copy(createdAtMillis = now, updatedAtMillis = now)
        val id = synchronized(lock) {
            writableDatabase.insertOrThrow(TABLE_HOTELS, null, withTs.toContentValues())
        }
        refreshFlow()
        return withTs.copy(id = id)
    }

    fun update(stay: HotelStay): HotelStay {
        val updated = stay.copy(updatedAtMillis = System.currentTimeMillis())
        synchronized(lock) {
            writableDatabase.update(
                TABLE_HOTELS,
                updated.toContentValues(),
                "$COL_ID = ?",
                arrayOf(updated.id.toString())
            )
        }
        refreshFlow()
        return updated
    }

    fun delete(id: Long) {
        synchronized(lock) {
            writableDatabase.delete(TABLE_HOTELS, "$COL_ID = ?", arrayOf(id.toString()))
        }
        refreshFlow()
    }

    private fun refreshFlow() {
        _hotels.value = getAll()
    }

    private fun HotelStay.toContentValues(): ContentValues = ContentValues().apply {
        put(COL_HOTEL_NAME, hotelName.trim())
        put(COL_CITY, city.trim())
        put(COL_STAR_RATING, starRating)
        put(COL_ADDRESS, address.trim())
        put(COL_BOOKING_NUMBER, bookingNumber.trim().uppercase())
        put(COL_STATUS, status.trim().ifBlank { "Confirmed" })
        put(COL_CHECK_IN_DATE, checkInDateIso.trim())
        put(COL_CHECK_IN_TIME, checkInTime.trim())
        put(COL_CHECK_OUT_DATE, checkOutDateIso.trim())
        put(COL_CHECK_OUT_TIME, checkOutTime.trim())
        put(COL_NIGHTS, nights)
        put(COL_GUESTS, guests)
        put(COL_ROOMS, rooms)
        put(COL_ROOM_TYPE, roomType.trim())
        put(COL_GUEST_NAME, guestName.trim())
        put(COL_BOOKED_BY, bookedBy.trim())
        put(COL_HOTEL_EMAIL, hotelEmail.trim())
        put(COL_HOTEL_PHONE, hotelPhone.trim())
        put(COL_CANCELLATION, cancellationPolicy.trim())
        put(COL_TOTAL_AMOUNT, totalAmount.trim())
        put(COL_LOCAL_AMOUNT, localAmount.trim())
        put(COL_AMOUNT_DUE, amountDueText.trim())
        put(COL_NOTES, notes.trim())
        put(COL_CREATED_AT, createdAtMillis)
        put(COL_UPDATED_AT, updatedAtMillis)
    }

    private fun Cursor.toHotelStay(): HotelStay = HotelStay(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        hotelName = getString(getColumnIndexOrThrow(COL_HOTEL_NAME)),
        city = getString(getColumnIndexOrThrow(COL_CITY)),
        starRating = getInt(getColumnIndexOrThrow(COL_STAR_RATING)),
        address = getString(getColumnIndexOrThrow(COL_ADDRESS)),
        bookingNumber = getString(getColumnIndexOrThrow(COL_BOOKING_NUMBER)),
        status = getString(getColumnIndexOrThrow(COL_STATUS)),
        checkInDateIso = getString(getColumnIndexOrThrow(COL_CHECK_IN_DATE)),
        checkInTime = getString(getColumnIndexOrThrow(COL_CHECK_IN_TIME)),
        checkOutDateIso = getString(getColumnIndexOrThrow(COL_CHECK_OUT_DATE)),
        checkOutTime = getString(getColumnIndexOrThrow(COL_CHECK_OUT_TIME)),
        nights = getInt(getColumnIndexOrThrow(COL_NIGHTS)),
        guests = getInt(getColumnIndexOrThrow(COL_GUESTS)),
        rooms = getInt(getColumnIndexOrThrow(COL_ROOMS)),
        roomType = getString(getColumnIndexOrThrow(COL_ROOM_TYPE)),
        guestName = getString(getColumnIndexOrThrow(COL_GUEST_NAME)),
        bookedBy = getString(getColumnIndexOrThrow(COL_BOOKED_BY)),
        hotelEmail = getString(getColumnIndexOrThrow(COL_HOTEL_EMAIL)),
        hotelPhone = getString(getColumnIndexOrThrow(COL_HOTEL_PHONE)),
        cancellationPolicy = getString(getColumnIndexOrThrow(COL_CANCELLATION)),
        totalAmount = getString(getColumnIndexOrThrow(COL_TOTAL_AMOUNT)),
        localAmount = getString(getColumnIndexOrThrow(COL_LOCAL_AMOUNT)),
        amountDueText = getString(getColumnIndexOrThrow(COL_AMOUNT_DUE)),
        notes = getString(getColumnIndexOrThrow(COL_NOTES)),
        createdAtMillis = getLong(getColumnIndexOrThrow(COL_CREATED_AT)),
        updatedAtMillis = getLong(getColumnIndexOrThrow(COL_UPDATED_AT))
    )

    companion object {
        private const val DATABASE_NAME = "flight_decker_hotels.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_HOTELS = "hotels"

        private const val COL_ID = "id"
        private const val COL_HOTEL_NAME = "hotel_name"
        private const val COL_CITY = "city"
        private const val COL_STAR_RATING = "star_rating"
        private const val COL_ADDRESS = "address"
        private const val COL_BOOKING_NUMBER = "booking_number"
        private const val COL_STATUS = "status"
        private const val COL_CHECK_IN_DATE = "check_in_date"
        private const val COL_CHECK_IN_TIME = "check_in_time"
        private const val COL_CHECK_OUT_DATE = "check_out_date"
        private const val COL_CHECK_OUT_TIME = "check_out_time"
        private const val COL_NIGHTS = "nights"
        private const val COL_GUESTS = "guests"
        private const val COL_ROOMS = "rooms"
        private const val COL_ROOM_TYPE = "room_type"
        private const val COL_GUEST_NAME = "guest_name"
        private const val COL_BOOKED_BY = "booked_by"
        private const val COL_HOTEL_EMAIL = "hotel_email"
        private const val COL_HOTEL_PHONE = "hotel_phone"
        private const val COL_CANCELLATION = "cancellation"
        private const val COL_TOTAL_AMOUNT = "total_amount"
        private const val COL_LOCAL_AMOUNT = "local_amount"
        private const val COL_AMOUNT_DUE = "amount_due"
        private const val COL_NOTES = "notes"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"

        @Volatile
        private var INSTANCE: HotelDatabase? = null

        fun getInstance(context: Context): HotelDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: HotelDatabase(context).also { INSTANCE = it }
            }
    }
}
