package com.flightdecker.app.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.util.FlightTimeUtils
import com.flightdecker.app.widget.FlightWidgetHelper

private val GoogleCardBg = Color(0xFF202124)
private val GoogleCardBorder = Color(0xFF3C4043)
private val GoogleTextPrimary = Color.White
private val GoogleTextMuted = Color(0xFFF1F5F9)
private val GoogleGreen = Color(0xFF4ADE80)
private val GoogleAmber = Color(0xFFFBBF24)
private val GoogleBlue = Color(0xFF38BDF8)
private val GoogleRed = Color(0xFFF87171)

@Composable
fun GoogleStyleFlightCard(
    flight: Flight,
    nowMillis: Long = System.currentTimeMillis(),
    use24HourClock: Boolean = false,
    footerLabel: String = "Local airport times",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effStatus = flight.effectiveStatus(nowMillis)
    val accent = when (effStatus) {
        FlightStatus.SCHEDULED, FlightStatus.ON_TIME, FlightStatus.LANDED -> GoogleGreen
        FlightStatus.IN_FLIGHT -> GoogleBlue
        FlightStatus.BOARDING, FlightStatus.DELAYED -> GoogleAmber
        FlightStatus.CANCELLED -> GoogleRed
    }
    val depClock = if (use24HourClock) {
        FlightTimeUtils.formatClock(flight.effectiveDepartureMillis, flight.originTimeZone)
    } else {
        FlightTimeUtils.formatClock12h(flight.effectiveDepartureMillis, flight.originTimeZone)
    }
    val arrClock = if (use24HourClock) {
        FlightTimeUtils.formatClock(flight.effectiveArrivalMillis, flight.destTimeZone)
    } else {
        FlightTimeUtils.formatClock12h(flight.effectiveArrivalMillis, flight.destTimeZone)
    }
    val arrDisplay = if (flight.dayOffset > 0) "$arrClock +${flight.dayOffset}d" else arrClock

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GoogleCardBg,
        border = BorderStroke(1.dp, GoogleCardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${flight.airlineName} ${flight.flightNumber}".trim(),
                        color = GoogleTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${flight.originCity} to ${flight.destCity}",
                        color = GoogleTextMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent)
                ) {
                    Text(
                        text = effStatus.label.uppercase(),
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Route line: BOM ✈ ── 3h 35m ── DXB
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = flight.originCode,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Flight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(90f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = FlightTimeUtils.formatDurationMinutes(flight.durationMinutes),
                        color = GoogleTextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { flight.progress(nowMillis).coerceIn(0f, 1f) },
                        color = accent,
                        trackColor = Color(0xFF4B5056),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = flight.destCode,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Departure Block
            Text(
                text = "${flight.originCity} · ${FlightTimeUtils.formatDateShort(flight.effectiveDepartureMillis, flight.originTimeZone)}",
                color = GoogleTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1.8f)) {
                    Text(
                        text = if (flight.departureDelayMinutes >= 15) "Delayed +${flight.departureDelayMinutes}m" else "Scheduled departure",
                        color = GoogleTextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = depClock,
                        color = if (flight.departureDelayMinutes >= 15) GoogleAmber else accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Column(modifier = Modifier.weight(0.75f)) {
                    Text("Terminal", color = GoogleTextMuted, fontSize = 11.sp)
                    Text(flight.terminalDep.ifBlank { "-" }, color = GoogleTextPrimary, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(0.75f)) {
                    Text("Gate", color = GoogleTextMuted, fontSize = 11.sp)
                    Text(flight.gateDep.ifBlank { "-" }, color = GoogleTextPrimary, fontSize = 20.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Arrival Block
            Text(
                text = "${flight.destCity} · ${FlightTimeUtils.formatDateShort(flight.effectiveArrivalMillis, flight.destTimeZone)}",
                color = GoogleTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1.8f)) {
                    Text(
                        text = if (flight.arrivalDelayMinutes >= 15) "Estimated arrival" else "Scheduled arrival",
                        color = GoogleTextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = arrDisplay,
                        color = if (flight.arrivalDelayMinutes >= 15) GoogleAmber else accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Column(modifier = Modifier.weight(0.75f)) {
                    Text("Terminal", color = GoogleTextMuted, fontSize = 11.sp)
                    Text(flight.terminalArr.ifBlank { "-" }, color = GoogleTextPrimary, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(0.75f)) {
                    Text("Gate", color = GoogleTextMuted, fontSize = 11.sp)
                    Text(flight.gateArr.ifBlank { "-" }, color = GoogleTextPrimary, fontSize = 20.sp)
                }
            }

            if (flight.seat.isNotBlank() || flight.pnr.isNotBlank() || flight.baggageBelt.isNotBlank() ||
                flight.baggageAllowance.isNotBlank() || flight.cabinClass.isNotBlank()
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (flight.baggageAllowance.isNotBlank()) {
                        MetaPill("${flight.baggageAllowance} Bag")
                    }
                    if (flight.cabinClass.isNotBlank()) {
                        MetaPill(flight.cabinClass)
                    }
                    if (flight.seat.isNotBlank()) {
                        MetaPill("Seat ${flight.seat}")
                    }
                    if (flight.pnr.isNotBlank() && flight.baggageAllowance.isBlank()) {
                        MetaPill("PNR ${flight.pnr}")
                    }
                    if (flight.baggageBelt.isNotBlank()) {
                        MetaPill("Belt ${flight.baggageBelt}")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = GoogleCardBorder)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerLabel,
                    color = GoogleTextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, FlightWidgetHelper.formatShareText(flight, use24HourClock))
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share ${flight.flightNumber}"))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share flight",
                        tint = GoogleTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    Box(
        modifier = Modifier
            .background(Color(0xFF2C2D30), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = GoogleTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
