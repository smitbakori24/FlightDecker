package com.flightdecker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.ui.theme.StatusAmber
import com.flightdecker.app.ui.theme.StatusGreen
import com.flightdecker.app.ui.theme.StatusRed
import com.flightdecker.app.ui.theme.StatusSky
import com.flightdecker.app.util.FlightTimeUtils
import java.util.TimeZone

@Composable
fun statusColors(status: FlightStatus): Pair<Color, Color> = when (status) {
    FlightStatus.ON_TIME, FlightStatus.LANDED -> Color(0xFF4ADE80).copy(alpha = 0.16f) to Color(0xFF4ADE80)
    FlightStatus.IN_FLIGHT -> Color(0xFF38BDF8).copy(alpha = 0.18f) to Color(0xFF38BDF8)
    FlightStatus.BOARDING, FlightStatus.DELAYED -> Color(0xFFFBBF24).copy(alpha = 0.18f) to Color(0xFFFBBF24)
    FlightStatus.CANCELLED -> Color(0xFFF87171).copy(alpha = 0.18f) to Color(0xFFF87171)
    FlightStatus.SCHEDULED -> MaterialTheme.colorScheme.surfaceVariant to Color.White
}

@Composable
fun FlightCard(
    flight: Flight,
    nowMillis: Long,
    use24HourClock: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effStatus = flight.effectiveStatus(nowMillis)
    val (badgeBg, badgeFg) = statusColors(effStatus)
    val progress = flight.progress(nowMillis)
    val dayOffset = flight.dayOffset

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
    val depScheduledClock = if (use24HourClock) {
        FlightTimeUtils.formatClock(flight.departureTimeMillis, flight.originTimeZone)
    } else {
        FlightTimeUtils.formatClock12h(flight.departureTimeMillis, flight.originTimeZone)
    }

    val depZone = FlightTimeUtils.formatZoneAbbr(flight.effectiveDepartureMillis, flight.originTimeZone)
    val arrZone = FlightTimeUtils.formatZoneAbbr(flight.effectiveArrivalMillis, flight.destTimeZone)
    val hasActiveAlert = flight.remindCheckIn24h || flight.remindLeave3h || flight.remindBoarding45m

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        tonalElevation = if (highlighted) 3.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top bar: airline + flight number + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = flight.flightNumber,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (flight.airlineName.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "• ${flight.airlineName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (flight.isSample) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "DEMO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = flight.countdownHeadline(nowMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = badgeFg,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (hasActiveAlert && effStatus != FlightStatus.LANDED) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Alerts enabled",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        modifier = Modifier
                            .size(16.dp)
                            .padding(end = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = effStatus.label.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Route display: ORIGIN ────✈──── DEST
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.width(86.dp)) {
                    Text(
                        text = flight.originCode,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = flight.originCity,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = FlightTimeUtils.formatDurationMinutes(flight.durationMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RouteProgressTrack(
                        progress = progress,
                        activeColor = badgeFg
                    )
                }

                Column(
                    modifier = Modifier.width(86.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = flight.destCode,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = flight.destCity,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Times & dates row (with timezone abbreviation & delay strikethrough)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = depClock,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (flight.departureDelayMinutes >= 15) StatusAmber else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = depZone,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    if (flight.departureDelayMinutes > 0) {
                        Text(
                            text = "Was $depScheduledClock",
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = FlightTimeUtils.formatDateShort(flight.effectiveDepartureMillis, flight.originTimeZone),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = arrClock,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (flight.arrivalDelayMinutes >= 15) StatusAmber else MaterialTheme.colorScheme.onSurface
                        )
                        if (dayOffset != 0) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (dayOffset > 0) "+${dayOffset}d" else "${dayOffset}d",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = arrZone,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = FlightTimeUtils.formatDateShort(flight.effectiveArrivalMillis, flight.destTimeZone),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (FlightTimeUtils.isDifferentFromDeviceZone(flight.effectiveArrivalMillis, flight.destTimeZone)) {
                        val deviceArr = if (use24HourClock) {
                            FlightTimeUtils.formatClock(flight.effectiveArrivalMillis, TimeZone.getDefault().id)
                        } else {
                            FlightTimeUtils.formatClock12h(flight.effectiveArrivalMillis, TimeZone.getDefault().id)
                        }
                        Text(
                            text = "$deviceArr your time",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Metadata pills (Outbound/Return / Terminal / Gate / Seat / PNR / Baggage)
            val pills = buildList {
                when {
                    flight.notes.contains("Outbound", ignoreCase = true) ->
                        add(Triple(Icons.Rounded.Flight, "Outbound", true))
                    flight.notes.contains("Return", ignoreCase = true) ->
                        add(Triple(Icons.Rounded.Flight, "Return", true))
                }
                if (flight.terminalDep.isNotBlank() || flight.gateDep.isNotBlank()) {
                    val termLabel = flight.terminalDep.trim().takeIf { it.isNotBlank() }?.let { raw ->
                        if (raw.startsWith("T", ignoreCase = true)) "Term ${raw.drop(1)}" else "Term $raw"
                    }
                    val label = listOfNotNull(
                        termLabel,
                        flight.gateDep.takeIf { it.isNotBlank() }?.let { "Gate $it" }
                    ).joinToString(" • ")
                    add(Triple(Icons.Rounded.MeetingRoom, label, false))
                }
                if (flight.seat.isNotBlank()) {
                    add(Triple(Icons.Rounded.ConfirmationNumber, "Seat ${flight.seat}", false))
                }
                if (flight.pnr.isNotBlank()) {
                    add(Triple(Icons.Rounded.ConfirmationNumber, "PNR ${flight.pnr}", true))
                }
                if (flight.baggageBelt.isNotBlank()) {
                    add(Triple(Icons.Rounded.Luggage, flight.baggageBelt, false))
                }
            }

            if (pills.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pills.take(3).forEach { (_, text, accent) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (accent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (accent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RouteProgressTrack(
    progress: Float,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        // Background track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
        // Elapsed track
        Box(
            modifier = Modifier
                .width(totalWidth * clamped)
                .height(3.dp)
                .background(activeColor, CircleShape)
        )
        // Start & end dots
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(7.dp)
                .background(activeColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(7.dp)
                .background(
                    if (clamped >= 1f) activeColor else MaterialTheme.colorScheme.outline,
                    CircleShape
                )
        )
        // Airplane icon moving smoothly along route
        val iconOffset = (totalWidth - 20.dp) * clamped
        Icon(
            imageVector = Icons.Rounded.Flight,
            contentDescription = null,
            tint = activeColor,
            modifier = Modifier
                .offset(x = iconOffset)
                .size(20.dp)
                .rotate(90f)
        )
    }
}
