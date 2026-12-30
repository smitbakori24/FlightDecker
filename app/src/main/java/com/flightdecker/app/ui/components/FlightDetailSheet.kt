package com.flightdecker.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flightdecker.app.data.Flight
import com.flightdecker.app.util.FlightTimeUtils
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightDetailSheet(
    flight: Flight,
    nowMillis: Long,
    use24HourClock: Boolean,
    isRefreshing: Boolean,
    relatedFlights: List<Flight> = emptyList(),
    onOpenFlight: (Flight) -> Unit = {},
    onRefreshLive: () -> Unit,
    onToggleAlert: (checkIn: Boolean, leave3h: Boolean, boarding: Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effStatus = flight.effectiveStatus(nowMillis)
    val (badgeBg, badgeFg) = statusColors(effStatus)
    val progress = flight.progress(nowMillis)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${flight.flightNumber} • ${flight.airlineName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = flight.countdownHeadline(nowMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = badgeFg,
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                    Text(
                        text = effStatus.label.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = {
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                android.content.Intent.EXTRA_TEXT,
                                com.flightdecker.app.widget.FlightWidgetHelper.formatShareText(flight, use24HourClock)
                            )
                        }
                        context.startActivity(
                            android.content.Intent.createChooser(shareIntent, "Share ${flight.flightNumber}")
                        )
                    }
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Share,
                        contentDescription = "Share flight"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Boarding pass route box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(80.dp)) {
                            Text(flight.originCode, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = flight.originCity,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            RouteProgressTrack(progress = progress, activeColor = badgeFg)
                        }
                        Column(
                            modifier = Modifier.width(80.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(flight.destCode, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = flight.destCity,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("DEPARTURE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$depClock ${FlightTimeUtils.formatZoneAbbr(flight.effectiveDepartureMillis, flight.originTimeZone)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = FlightTimeUtils.formatDateFull(flight.effectiveDepartureMillis, flight.originTimeZone),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (FlightTimeUtils.isDifferentFromDeviceZone(flight.effectiveDepartureMillis, flight.originTimeZone)) {
                                val dev = if (use24HourClock) {
                                    FlightTimeUtils.formatClock(flight.effectiveDepartureMillis, TimeZone.getDefault().id)
                                } else {
                                    FlightTimeUtils.formatClock12h(flight.effectiveDepartureMillis, TimeZone.getDefault().id)
                                }
                                Text("$dev your device time", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("ARRIVAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$arrClock ${FlightTimeUtils.formatZoneAbbr(flight.effectiveArrivalMillis, flight.destTimeZone)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = FlightTimeUtils.formatDateFull(flight.effectiveArrivalMillis, flight.destTimeZone),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (FlightTimeUtils.isDifferentFromDeviceZone(flight.effectiveArrivalMillis, flight.destTimeZone)) {
                                val dev = if (use24HourClock) {
                                    FlightTimeUtils.formatClock(flight.effectiveArrivalMillis, TimeZone.getDefault().id)
                                } else {
                                    FlightTimeUtils.formatClock12h(flight.effectiveArrivalMillis, TimeZone.getDefault().id)
                                }
                                Text("$dev your device time", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Point 1: Baggage Allowance + Cabin Class + Booking Status pills
            if (flight.baggageAllowance.isNotBlank() || flight.cabinClass.isNotBlank() || flight.bookingStatus.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (flight.baggageAllowance.isNotBlank()) {
                        val bagLabel = if (
                            flight.baggageAllowance.contains("check", ignoreCase = true) ||
                            flight.baggageAllowance.contains("pc", ignoreCase = true)
                        ) {
                            flight.baggageAllowance
                        } else {
                            "${flight.baggageAllowance} Check-in"
                        }
                        StatusMetaPill(
                            text = bagLabel,
                            bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            fg = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (flight.cabinClass.isNotBlank()) {
                        StatusMetaPill(
                            text = flight.cabinClass,
                            bg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            fg = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (flight.bookingStatus.isNotBlank()) {
                        StatusMetaPill(
                            text = flight.bookingStatus.uppercase(),
                            bg = com.flightdecker.app.ui.theme.StatusGreen.copy(alpha = 0.16f),
                            fg = com.flightdecker.app.ui.theme.StatusGreen
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Info grid (Terminal / Gate / Baggage / Seat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoTile("DEP TERM", flight.terminalDep.ifBlank { "—" }, Modifier.weight(1f))
                InfoTile("DEP GATE", flight.gateDep.ifBlank { "—" }, Modifier.weight(1f))
                InfoTile("SEAT", flight.seat.ifBlank { "—" }, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoTile("ARR TERM", flight.terminalArr.ifBlank { "—" }, Modifier.weight(1f))
                InfoTile("ARR GATE", flight.gateArr.ifBlank { "—" }, Modifier.weight(1f))
                InfoTile("BELT", flight.baggageBelt.ifBlank { "—" }, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Point 4: Collapsible Booking & Passenger Details (Airline PNR, Agency/GDS Ref, e-Ticket #, Passenger)
            var showBookingDetails by androidx.compose.runtime.remember(flight.id) {
                androidx.compose.runtime.mutableStateOf(false)
            }
            val copyField: (String, String) -> Unit = { label, value ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
            }
            val hasBookingDetails = flight.pnr.isNotBlank() ||
                flight.agencyRef.isNotBlank() ||
                flight.ticketNumber.isNotBlank() ||
                flight.passengerName.isNotBlank()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasBookingDetails) { showBookingDetails = !showBookingDetails }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Booking & Passenger Details",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !hasBookingDetails -> "No PNR, ticket #, or passenger saved yet"
                                    showBookingDetails -> "Tap any row to copy"
                                    flight.pnr.isNotBlank() -> "Airline PNR ${flight.pnr} · Tap to view all"
                                    else -> "Tap to view booking refs & ticket #"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasBookingDetails) {
                            Icon(
                                imageVector = if (showBookingDetails) {
                                    androidx.compose.material.icons.Icons.Rounded.ExpandLess
                                } else {
                                    androidx.compose.material.icons.Icons.Rounded.ExpandMore
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    androidx.compose.animation.AnimatedVisibility(visible = showBookingDetails && hasBookingDetails) {
                        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (flight.pnr.isNotBlank()) {
                                CopyableDetailRow("Airline PNR", flight.pnr) { copyField("Airline PNR", flight.pnr) }
                            }
                            if (flight.agencyRef.isNotBlank() && !flight.agencyRef.equals(flight.pnr, ignoreCase = true)) {
                                CopyableDetailRow("Agency / GDS Ref", flight.agencyRef) { copyField("Agency Ref", flight.agencyRef) }
                            }
                            if (flight.ticketNumber.isNotBlank()) {
                                CopyableDetailRow("e-Ticket #", flight.ticketNumber) { copyField("e-Ticket #", flight.ticketNumber) }
                            }
                            if (flight.passengerName.isNotBlank()) {
                                CopyableDetailRow("Passenger", flight.passengerName) { copyField("Passenger", flight.passengerName) }
                            }
                        }
                    }
                }
            }

            if (flight.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("NOTES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(flight.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (relatedFlights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (flight.pnr.isNotBlank()) "Other flights in booking ${flight.pnr}" else "Other flights in this trip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                relatedFlights.forEach { other ->
                    val role = when {
                        other.notes.contains("Return", ignoreCase = true) -> "Return"
                        other.notes.contains("Outbound", ignoreCase = true) -> "Outbound"
                        else -> "Leg"
                    }
                    Surface(
                        onClick = { onOpenFlight(other) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$role: ${other.flightNumber} • ${other.originCode} → ${other.destCode}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = FlightTimeUtils.formatDateShort(other.effectiveDepartureMillis, other.originTimeZone) +
                                        " · " +
                                        (if (use24HourClock) FlightTimeUtils.formatClock(other.effectiveDepartureMillis, other.originTimeZone)
                                        else FlightTimeUtils.formatClock12h(other.effectiveDepartureMillis, other.originTimeZone)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Text(
                                text = "View →",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Alarm reminders", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = flight.remindCheckIn24h,
                    onClick = { onToggleAlert(!flight.remindCheckIn24h, flight.remindLeave3h, flight.remindBoarding45m) },
                    label = { Text("24h Check-in") }
                )
                FilterChip(
                    selected = flight.remindLeave3h,
                    onClick = { onToggleAlert(flight.remindCheckIn24h, !flight.remindLeave3h, flight.remindBoarding45m) },
                    label = { Text("3h Leave") }
                )
                FilterChip(
                    selected = flight.remindBoarding45m,
                    onClick = { onToggleAlert(flight.remindCheckIn24h, flight.remindLeave3h, !flight.remindBoarding45m) },
                    label = { Text("45m Board") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onRefreshLive,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refreshing live status...")
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refresh Live Status", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusMetaPill(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(126.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "Copy $label",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
    }
}
