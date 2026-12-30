package com.flightdecker.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.flightdecker.app.R
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightDatabase
import com.flightdecker.app.data.FlightPreferences
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.network.FlightLookupResult
import com.flightdecker.app.network.FlightStatusClient
import com.flightdecker.app.ui.MainActivity
import com.flightdecker.app.util.FlightTimeUtils
import kotlinx.coroutines.runBlocking

object FlightWidgetHelper {
    const val ACTION_NEXT_FLIGHT = "com.flightdecker.app.widget.ACTION_NEXT_FLIGHT"
    const val ACTION_REFRESH = "com.flightdecker.app.widget.ACTION_REFRESH"
    const val EXTRA_WIDGET_ID = "extra_widget_id"

    private const val PREFS_NAME = "flight_decker_widget_prefs"
    private const val KEY_INDEX_PREFIX = "widget_index_"
    private const val KEY_LAST_REFRESH_PREFIX = "widget_last_refresh_"

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val fullIds = manager.getAppWidgetIds(ComponentName(context, FlightCardWidgetProvider::class.java))
        if (fullIds.isNotEmpty()) {
            fullIds.forEach { updateFullCard(context, manager, it) }
        }
        val compactIds = manager.getAppWidgetIds(ComponentName(context, FlightCompactWidgetProvider::class.java))
        if (compactIds.isNotEmpty()) {
            compactIds.forEach { updateCompactCard(context, manager, it) }
        }
    }

    fun cycleNextFlight(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val flights = orderedFlights(context)
        if (flights.isEmpty()) return
        val current = prefs.getInt(KEY_INDEX_PREFIX + appWidgetId, 0)
        val next = (current + 1) % flights.size
        prefs.edit().putInt(KEY_INDEX_PREFIX + appWidgetId, next).apply()
        updateAll(context)
    }

    fun refreshWidgetFlight(context: Context, appWidgetId: Int) {
        val appPrefs = FlightPreferences(context)
        val widgetPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val flight = selectFlight(context, appWidgetId)

        if (flight != null && appPrefs.apiKey.isNotBlank()) {
            try {
                runBlocking {
                    val res = FlightStatusClient.lookupFlight(
                        flightNumberRaw = flight.flightNumber,
                        provider = appPrefs.apiProvider,
                        apiKey = appPrefs.apiKey
                    )
                    if (res is FlightLookupResult.Success) {
                        FlightDatabase.getInstance(context).update(
                            flight.copy(
                                departureTimeMillis = res.flight.departureTimeMillis,
                                departureDelayMinutes = res.flight.departureDelayMinutes,
                                arrivalTimeMillis = res.flight.arrivalTimeMillis,
                                arrivalDelayMinutes = res.flight.arrivalDelayMinutes,
                                terminalDep = res.flight.terminalDep.ifBlank { flight.terminalDep },
                                gateDep = res.flight.gateDep.ifBlank { flight.gateDep },
                                terminalArr = res.flight.terminalArr.ifBlank { flight.terminalArr },
                                gateArr = res.flight.gateArr.ifBlank { flight.gateArr },
                                baggageBelt = res.flight.baggageBelt.ifBlank { flight.baggageBelt },
                                status = res.flight.status
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
        widgetPrefs.edit().putLong(KEY_LAST_REFRESH_PREFIX + appWidgetId, System.currentTimeMillis()).apply()
        updateAll(context)
    }

    fun updateFullCard(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_flight_card)
        val flights = orderedFlights(context)
        val openAppIntent = openAppPendingIntent(context, appWidgetId)

        if (flights.isEmpty()) {
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_content, View.GONE)
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            manager.updateAppWidget(appWidgetId, views)
            return
        }

        val flight = selectFlight(context, appWidgetId) ?: flights.first()
        val now = System.currentTimeMillis()
        val effStatus = flight.effectiveStatus(now)
        val (badgeBg, accentColor) = statusStyle(effStatus)
        val use24h = FlightPreferences(context).use24HourClock

        val depClock = formatClock(flight.effectiveDepartureMillis, flight.originTimeZone, use24h)
        val arrClock = formatClock(flight.effectiveArrivalMillis, flight.destTimeZone, use24h)
        val arrText = if (flight.dayOffset > 0) "$arrClock +${flight.dayOffset}d" else arrClock

        val depLabel = if (flight.departureDelayMinutes >= 15) {
            "Delayed +${flight.departureDelayMinutes}m · departure"
        } else {
            "Scheduled departure"
        }
        val arrLabel = if (flight.arrivalDelayMinutes >= 15) {
            "Estimated arrival"
        } else {
            "Scheduled arrival"
        }

        val lastRefresh = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_REFRESH_PREFIX + appWidgetId, flight.updatedAtMillis)
        val updatedAgo = FlightTimeUtils.formatAgo(lastRefresh, now)

        views.setViewVisibility(R.id.widget_empty, View.GONE)
        views.setViewVisibility(R.id.widget_content, View.VISIBLE)

        views.setTextViewText(R.id.widget_title, "${flight.airlineName} ${flight.flightNumber}".trim())
        views.setTextViewText(R.id.widget_subtitle, "${flight.originCity} to ${flight.destCity}")
        views.setTextViewText(R.id.widget_status_badge, effStatus.label.uppercase())
        views.setInt(R.id.widget_status_badge, "setBackgroundResource", badgeBg)
        views.setTextColor(R.id.widget_status_badge, accentColor)

        views.setTextViewText(R.id.widget_origin_code, flight.originCode)
        views.setTextViewText(R.id.widget_dest_code, flight.destCode)
        views.setTextViewText(R.id.widget_duration, FlightTimeUtils.formatDurationMinutes(flight.durationMinutes))
        views.setProgressBar(R.id.widget_progress, 100, (flight.progress(now) * 100f).toInt(), false)

        views.setTextViewText(
            R.id.widget_dep_city_date,
            "${flight.originCity} · ${FlightTimeUtils.formatDateShort(flight.effectiveDepartureMillis, flight.originTimeZone)}"
        )
        views.setTextViewText(R.id.widget_dep_label, depLabel)
        views.setTextViewText(R.id.widget_dep_time, depClock)
        views.setTextColor(R.id.widget_dep_time, if (flight.departureDelayMinutes >= 15) Color.parseColor("#FBBF24") else accentColor)
        views.setTextViewText(R.id.widget_dep_terminal, flight.terminalDep.ifBlank { "-" })
        views.setTextViewText(R.id.widget_dep_gate, flight.gateDep.ifBlank { "-" })

        views.setTextViewText(
            R.id.widget_arr_city_date,
            "${flight.destCity} · ${FlightTimeUtils.formatDateShort(flight.effectiveArrivalMillis, flight.destTimeZone)}"
        )
        views.setTextViewText(R.id.widget_arr_label, arrLabel)
        views.setTextViewText(R.id.widget_arr_time, arrText)
        views.setTextColor(R.id.widget_arr_time, if (flight.arrivalDelayMinutes >= 15) Color.parseColor("#FBBF24") else accentColor)
        views.setTextViewText(R.id.widget_arr_terminal, flight.terminalArr.ifBlank { "-" })
        views.setTextViewText(R.id.widget_arr_gate, flight.gateArr.ifBlank { "-" })

        views.setTextViewText(R.id.widget_footer, "Updated $updatedAgo · Local airport times")

        views.setViewVisibility(R.id.widget_btn_next, if (flights.size > 1) View.VISIBLE else View.GONE)

        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_btn_next, nextFlightPendingIntent(context, appWidgetId, compact = false))
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent(context, appWidgetId))
        views.setOnClickPendingIntent(R.id.widget_btn_share, sharePendingIntent(context, flight, appWidgetId, use24h))

        manager.updateAppWidget(appWidgetId, views)
    }

    fun updateCompactCard(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_flight_compact)
        val flights = orderedFlights(context)
        val openAppIntent = openAppPendingIntent(context, appWidgetId + 10_000)

        if (flights.isEmpty()) {
            val prefs = FlightPreferences(context)
            val dateLabel = FlightTimeUtils.formatIsoDateShort(activeFilterDate(context))
            views.setTextViewText(R.id.compact_flight_title, if (prefs.widgetTodayOnly) dateLabel else "Flight & Stay Decker")
            views.setTextViewText(R.id.compact_route, "")
            views.setTextViewText(R.id.compact_status_badge, "NONE")
            views.setTextViewText(R.id.compact_times, nextUpcomingHint(context))
            views.setViewVisibility(R.id.compact_btn_next, View.GONE)
            views.setOnClickPendingIntent(R.id.compact_root, openAppIntent)
            manager.updateAppWidget(appWidgetId, views)
            return
        }

        val flight = selectFlight(context, appWidgetId) ?: flights.first()
        val now = System.currentTimeMillis()
        val effStatus = flight.effectiveStatus(now)
        val (badgeBg, accentColor) = statusStyle(effStatus)
        val use24h = FlightPreferences(context).use24HourClock

        val depClock = formatClock(flight.effectiveDepartureMillis, flight.originTimeZone, use24h)
        val arrClock = formatClock(flight.effectiveArrivalMillis, flight.destTimeZone, use24h)
        val term = flight.terminalDep.ifBlank { "-" }
        val gate = flight.gateDep.ifBlank { "-" }

        views.setTextViewText(R.id.compact_flight_title, flight.flightNumber)
        views.setTextViewText(R.id.compact_route, "${flight.originCode} → ${flight.destCode}")
        views.setTextViewText(R.id.compact_status_badge, effStatus.label.uppercase())
        views.setInt(R.id.compact_status_badge, "setBackgroundResource", badgeBg)
        views.setTextColor(R.id.compact_status_badge, accentColor)
        views.setTextViewText(R.id.compact_times, "$depClock – $arrClock · T$term · Gate $gate")

        views.setViewVisibility(R.id.compact_btn_next, if (flights.size > 1) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(R.id.compact_root, openAppIntent)
        views.setOnClickPendingIntent(R.id.compact_btn_next, nextFlightPendingIntent(context, appWidgetId, compact = true))

        manager.updateAppWidget(appWidgetId, views)
    }

    fun formatShareText(flight: Flight, use24h: Boolean = false): String {
        val depClock = formatClock(flight.effectiveDepartureMillis, flight.originTimeZone, use24h)
        val arrClock = formatClock(flight.effectiveArrivalMillis, flight.destTimeZone, use24h)
        val depDate = FlightTimeUtils.formatDateShort(flight.effectiveDepartureMillis, flight.originTimeZone)
        val arrDate = FlightTimeUtils.formatDateShort(flight.effectiveArrivalMillis, flight.destTimeZone)
        val status = flight.effectiveStatus().label.uppercase()
        return buildString {
            append("${flight.airlineName} ${flight.flightNumber} — $status\n")
            append("${flight.originCity} (${flight.originCode}) → ${flight.destCity} (${flight.destCode})\n")
            append("Duration: ${FlightTimeUtils.formatDurationMinutes(flight.durationMinutes)}\n")
            append("Departure: $depClock · $depDate · Term ${flight.terminalDep.ifBlank { "-" }} · Gate ${flight.gateDep.ifBlank { "-" }}\n")
            append("Arrival: $arrClock · $arrDate · Term ${flight.terminalArr.ifBlank { "-" }} · Gate ${flight.gateArr.ifBlank { "-" }}")
            if (flight.seat.isNotBlank()) append("\nSeat: ${flight.seat}")
            if (flight.pnr.isNotBlank()) append(" · PNR: ${flight.pnr}")
            append("\n(Local airport times • Flight & Stay Decker)")
        }
    }

    fun requestPinWidget(context: Context, compact: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val cls = if (compact) FlightCompactWidgetProvider::class.java else FlightCardWidgetProvider::class.java
        return manager.requestPinAppWidget(ComponentName(context, cls), null, null)
    }

    private fun activeFilterDate(context: Context): String {
        val prefs = FlightPreferences(context)
        return prefs.widgetSelectedDate.ifBlank { FlightTimeUtils.todayIsoDateKey() }
    }

    private fun orderedFlights(context: Context): List<Flight> {
        val all = FlightDatabase.getInstance(context).getAll()
        val now = System.currentTimeMillis()
        val prefs = FlightPreferences(context)
        if (prefs.widgetTodayOnly) {
            val targetDate = activeFilterDate(context)
            return all.filter { flight ->
                flight.isOnDate(targetDate) ||
                    (targetDate == FlightTimeUtils.todayIsoDateKey(now) &&
                        flight.effectiveStatus(now) == FlightStatus.IN_FLIGHT)
            }.sortedBy { it.effectiveDepartureMillis }
        }
        val upcoming = all.filter { it.isUpcoming(now) }.sortedBy { it.effectiveDepartureMillis }
        return if (upcoming.isNotEmpty()) upcoming else all.sortedByDescending { it.effectiveDepartureMillis }
    }

    private fun nextUpcomingHint(context: Context): String {
        val all = FlightDatabase.getInstance(context).getAll()
        val now = System.currentTimeMillis()
        val next = all.filter { it.effectiveDepartureMillis > now }.minByOrNull { it.effectiveDepartureMillis }
        return if (next != null) {
            val dateStr = FlightTimeUtils.formatDateShort(next.effectiveDepartureMillis, next.originTimeZone)
            "Next: ${next.flightNumber} · $dateStr"
        } else {
            "Tap to add a flight in Flight & Stay Decker"
        }
    }

    private fun selectFlight(context: Context, appWidgetId: Int): Flight? {
        val list = orderedFlights(context)
        if (list.isEmpty()) return null
        val idx = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_INDEX_PREFIX + appWidgetId, 0)
        return list[idx.mod(list.size)]
    }

    private fun formatClock(timeMillis: Long, zoneId: String, use24h: Boolean): String =
        if (use24h) FlightTimeUtils.formatClock(timeMillis, zoneId)
        else FlightTimeUtils.formatClock12h(timeMillis, zoneId)

    private fun statusStyle(status: FlightStatus): Pair<Int, Int> = when (status) {
        FlightStatus.SCHEDULED, FlightStatus.ON_TIME, FlightStatus.LANDED ->
            R.drawable.bg_widget_badge_green to Color.parseColor("#4ADE80")
        FlightStatus.IN_FLIGHT ->
            R.drawable.bg_widget_badge_blue to Color.parseColor("#38BDF8")
        FlightStatus.BOARDING, FlightStatus.DELAYED ->
            R.drawable.bg_widget_badge_amber to Color.parseColor("#FBBF24")
        FlightStatus.CANCELLED ->
            R.drawable.bg_widget_badge_red to Color.parseColor("#F87171")
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun nextFlightPendingIntent(context: Context, appWidgetId: Int, compact: Boolean): PendingIntent {
        val target = if (compact) FlightCompactWidgetProvider::class.java else FlightCardWidgetProvider::class.java
        return PendingIntent.getBroadcast(
            context,
            appWidgetId + if (compact) 30_000 else 20_000,
            Intent(context, target).apply {
                action = ACTION_NEXT_FLIGHT
                data = Uri.parse("flightdecker://widget/next/$appWidgetId")
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun refreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            appWidgetId + 40_000,
            Intent(context, FlightCardWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
                data = Uri.parse("flightdecker://widget/refresh/$appWidgetId")
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun sharePendingIntent(
        context: Context,
        flight: Flight,
        appWidgetId: Int,
        use24h: Boolean
    ): PendingIntent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, formatShareText(flight, use24h))
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${flight.flightNumber}").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId + 50_000,
            chooser,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
