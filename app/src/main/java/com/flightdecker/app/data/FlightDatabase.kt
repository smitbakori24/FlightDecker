package com.flightdecker.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.flightdecker.app.widget.FlightWidgetHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FlightDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val appContext = context.applicationContext
    private val lock = Any()
    private val _flights = MutableStateFlow<List<Flight>>(emptyList())
    val flights: StateFlow<List<Flight>> = _flights.asStateFlow()

    init {
        _flights.value = getAll()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_FLIGHTS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_FLIGHT_NUMBER TEXT NOT NULL,
                $COL_AIRLINE_NAME TEXT NOT NULL,
                $COL_ORIGIN_CODE TEXT NOT NULL,
                $COL_ORIGIN_CITY TEXT NOT NULL,
                $COL_ORIGIN_TZ TEXT NOT NULL,
                $COL_DEP_TIME INTEGER NOT NULL,
                $COL_DEP_DELAY INTEGER NOT NULL DEFAULT 0,
                $COL_DEST_CODE TEXT NOT NULL,
                $COL_DEST_CITY TEXT NOT NULL,
                $COL_DEST_TZ TEXT NOT NULL,
                $COL_ARR_TIME INTEGER NOT NULL,
                $COL_ARR_DELAY INTEGER NOT NULL DEFAULT 0,
                $COL_TERM_DEP TEXT NOT NULL DEFAULT '',
                $COL_GATE_DEP TEXT NOT NULL DEFAULT '',
                $COL_TERM_ARR TEXT NOT NULL DEFAULT '',
                $COL_GATE_ARR TEXT NOT NULL DEFAULT '',
                $COL_BAGGAGE TEXT NOT NULL DEFAULT '',
                $COL_SEAT TEXT NOT NULL DEFAULT '',
                $COL_PNR TEXT NOT NULL DEFAULT '',
                $COL_AGENCY_REF TEXT NOT NULL DEFAULT '',
                $COL_TICKET_NUMBER TEXT NOT NULL DEFAULT '',
                $COL_PASSENGER_NAME TEXT NOT NULL DEFAULT '',
                $COL_BAGGAGE_ALLOWANCE TEXT NOT NULL DEFAULT '',
                $COL_CABIN_CLASS TEXT NOT NULL DEFAULT '',
                $COL_BOOKING_STATUS TEXT NOT NULL DEFAULT '',
                $COL_NOTES TEXT NOT NULL DEFAULT '',
                $COL_STATUS TEXT NOT NULL DEFAULT 'on_time',
                $COL_REMIND_24H INTEGER NOT NULL DEFAULT 1,
                $COL_REMIND_3H INTEGER NOT NULL DEFAULT 1,
                $COL_REMIND_45M INTEGER NOT NULL DEFAULT 1,
                $COL_IS_SAMPLE INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_flights_dep ON $TABLE_FLIGHTS ($COL_DEP_TIME)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            listOf(
                COL_AGENCY_REF,
                COL_TICKET_NUMBER,
                COL_PASSENGER_NAME,
                COL_BAGGAGE_ALLOWANCE,
                COL_CABIN_CLASS,
                COL_BOOKING_STATUS
            ).forEach { col ->
                try {
                    db.execSQL("ALTER TABLE $TABLE_FLIGHTS ADD COLUMN $col TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }
            }
        }
    }

    fun getAll(): List<Flight> = synchronized(lock) {
        val list = mutableListOf<Flight>()
        readableDatabase.query(
            TABLE_FLIGHTS,
            null,
            null,
            null,
            null,
            null,
            "$COL_DEP_TIME ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toFlight())
            }
        }
        list
    }

    fun getById(id: Long): Flight? = synchronized(lock) {
        readableDatabase.query(
            TABLE_FLIGHTS,
            null,
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toFlight() else null
        }
    }

    fun insert(flight: Flight): Flight {
        val now = System.currentTimeMillis()
        val withTs = flight.copy(createdAtMillis = now, updatedAtMillis = now)
        val id = synchronized(lock) {
            writableDatabase.insertOrThrow(TABLE_FLIGHTS, null, withTs.toContentValues())
        }
        refreshFlow()
        return withTs.copy(id = id)
    }

    fun update(flight: Flight): Flight {
        val updated = flight.copy(updatedAtMillis = System.currentTimeMillis())
        synchronized(lock) {
            writableDatabase.update(
                TABLE_FLIGHTS,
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
            writableDatabase.delete(TABLE_FLIGHTS, "$COL_ID = ?", arrayOf(id.toString()))
        }
        refreshFlow()
    }

    fun deleteSampleFlights() {
        synchronized(lock) {
            writableDatabase.delete(TABLE_FLIGHTS, "$COL_IS_SAMPLE = 1", null)
        }
        refreshFlow()
    }

    fun refreshFlow() {
        _flights.value = getAll()
        try {
            FlightWidgetHelper.updateAll(appContext)
        } catch (_: Exception) {
        }
    }

    private fun Flight.toContentValues(): ContentValues = ContentValues().apply {
        put(COL_FLIGHT_NUMBER, flightNumber.trim().uppercase())
        put(COL_AIRLINE_NAME, airlineName.trim())
        put(COL_ORIGIN_CODE, originCode.trim().uppercase())
        put(COL_ORIGIN_CITY, originCity.trim())
        put(COL_ORIGIN_TZ, originTimeZone)
        put(COL_DEP_TIME, departureTimeMillis)
        put(COL_DEP_DELAY, departureDelayMinutes)
        put(COL_DEST_CODE, destCode.trim().uppercase())
        put(COL_DEST_CITY, destCity.trim())
        put(COL_DEST_TZ, destTimeZone)
        put(COL_ARR_TIME, arrivalTimeMillis)
        put(COL_ARR_DELAY, arrivalDelayMinutes)
        put(COL_TERM_DEP, terminalDep.trim())
        put(COL_GATE_DEP, gateDep.trim())
        put(COL_TERM_ARR, terminalArr.trim())
        put(COL_GATE_ARR, gateArr.trim())
        put(COL_BAGGAGE, baggageBelt.trim())
        put(COL_SEAT, seat.trim().uppercase())
        put(COL_PNR, pnr.trim().uppercase())
        put(COL_AGENCY_REF, agencyRef.trim().uppercase())
        put(COL_TICKET_NUMBER, ticketNumber.trim())
        put(COL_PASSENGER_NAME, passengerName.trim())
        put(COL_BAGGAGE_ALLOWANCE, baggageAllowance.trim())
        put(COL_CABIN_CLASS, cabinClass.trim())
        put(COL_BOOKING_STATUS, bookingStatus.trim().uppercase())
        put(COL_NOTES, notes.trim())
        put(COL_STATUS, status.code)
        put(COL_REMIND_24H, if (remindCheckIn24h) 1 else 0)
        put(COL_REMIND_3H, if (remindLeave3h) 1 else 0)
        put(COL_REMIND_45M, if (remindBoarding45m) 1 else 0)
        put(COL_IS_SAMPLE, if (isSample) 1 else 0)
        put(COL_CREATED_AT, createdAtMillis)
        put(COL_UPDATED_AT, updatedAtMillis)
    }

    private fun Cursor.toFlight(): Flight = Flight(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        flightNumber = getString(getColumnIndexOrThrow(COL_FLIGHT_NUMBER)),
        airlineName = getString(getColumnIndexOrThrow(COL_AIRLINE_NAME)),
        originCode = getString(getColumnIndexOrThrow(COL_ORIGIN_CODE)),
        originCity = getString(getColumnIndexOrThrow(COL_ORIGIN_CITY)),
        originTimeZone = getString(getColumnIndexOrThrow(COL_ORIGIN_TZ)),
        departureTimeMillis = getLong(getColumnIndexOrThrow(COL_DEP_TIME)),
        departureDelayMinutes = getInt(getColumnIndexOrThrow(COL_DEP_DELAY)),
        destCode = getString(getColumnIndexOrThrow(COL_DEST_CODE)),
        destCity = getString(getColumnIndexOrThrow(COL_DEST_CITY)),
        destTimeZone = getString(getColumnIndexOrThrow(COL_DEST_TZ)),
        arrivalTimeMillis = getLong(getColumnIndexOrThrow(COL_ARR_TIME)),
        arrivalDelayMinutes = getInt(getColumnIndexOrThrow(COL_ARR_DELAY)),
        terminalDep = getString(getColumnIndexOrThrow(COL_TERM_DEP)),
        gateDep = getString(getColumnIndexOrThrow(COL_GATE_DEP)),
        terminalArr = getString(getColumnIndexOrThrow(COL_TERM_ARR)),
        gateArr = getString(getColumnIndexOrThrow(COL_GATE_ARR)),
        baggageBelt = getString(getColumnIndexOrThrow(COL_BAGGAGE)),
        seat = getString(getColumnIndexOrThrow(COL_SEAT)),
        pnr = getString(getColumnIndexOrThrow(COL_PNR)),
        agencyRef = optString(COL_AGENCY_REF),
        ticketNumber = optString(COL_TICKET_NUMBER),
        passengerName = optString(COL_PASSENGER_NAME),
        baggageAllowance = optString(COL_BAGGAGE_ALLOWANCE),
        cabinClass = optString(COL_CABIN_CLASS),
        bookingStatus = optString(COL_BOOKING_STATUS),
        notes = getString(getColumnIndexOrThrow(COL_NOTES)),
        status = FlightStatus.fromCode(getString(getColumnIndexOrThrow(COL_STATUS))),
        remindCheckIn24h = getInt(getColumnIndexOrThrow(COL_REMIND_24H)) == 1,
        remindLeave3h = getInt(getColumnIndexOrThrow(COL_REMIND_3H)) == 1,
        remindBoarding45m = getInt(getColumnIndexOrThrow(COL_REMIND_45M)) == 1,
        isSample = getInt(getColumnIndexOrThrow(COL_IS_SAMPLE)) == 1,
        createdAtMillis = getLong(getColumnIndexOrThrow(COL_CREATED_AT)),
        updatedAtMillis = getLong(getColumnIndexOrThrow(COL_UPDATED_AT))
    )

    private fun Cursor.optString(columnName: String): String {
        val idx = getColumnIndex(columnName)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else ""
    }

    companion object {
        private const val DATABASE_NAME = "flight_decker.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_FLIGHTS = "flights"

        private const val COL_ID = "id"
        private const val COL_FLIGHT_NUMBER = "flight_number"
        private const val COL_AIRLINE_NAME = "airline_name"
        private const val COL_ORIGIN_CODE = "origin_code"
        private const val COL_ORIGIN_CITY = "origin_city"
        private const val COL_ORIGIN_TZ = "origin_tz"
        private const val COL_DEP_TIME = "dep_time"
        private const val COL_DEP_DELAY = "dep_delay"
        private const val COL_DEST_CODE = "dest_code"
        private const val COL_DEST_CITY = "dest_city"
        private const val COL_DEST_TZ = "dest_tz"
        private const val COL_ARR_TIME = "arr_time"
        private const val COL_ARR_DELAY = "arr_delay"
        private const val COL_TERM_DEP = "term_dep"
        private const val COL_GATE_DEP = "gate_dep"
        private const val COL_TERM_ARR = "term_arr"
        private const val COL_GATE_ARR = "gate_arr"
        private const val COL_BAGGAGE = "baggage"
        private const val COL_SEAT = "seat"
        private const val COL_PNR = "pnr"
        private const val COL_AGENCY_REF = "agency_ref"
        private const val COL_TICKET_NUMBER = "ticket_number"
        private const val COL_PASSENGER_NAME = "passenger_name"
        private const val COL_BAGGAGE_ALLOWANCE = "baggage_allowance"
        private const val COL_CABIN_CLASS = "cabin_class"
        private const val COL_BOOKING_STATUS = "booking_status"
        private const val COL_NOTES = "notes"
        private const val COL_STATUS = "status"
        private const val COL_REMIND_24H = "remind_24h"
        private const val COL_REMIND_3H = "remind_3h"
        private const val COL_REMIND_45M = "remind_45m"
        private const val COL_IS_SAMPLE = "is_sample"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"

        @Volatile
        private var INSTANCE: FlightDatabase? = null

        fun getInstance(context: Context): FlightDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: FlightDatabase(context).also { INSTANCE = it }
            }
    }
}
