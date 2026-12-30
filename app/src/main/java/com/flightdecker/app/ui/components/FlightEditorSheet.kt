package com.flightdecker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.flightdecker.app.data.Airport
import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.util.FlightTimeUtils
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightEditorSheet(
    editingFlight: Flight?,
    onDismiss: () -> Unit,
    onSave: (Flight) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = remember { System.currentTimeMillis() }

    var flightNumber by remember(editingFlight) { mutableStateOf(editingFlight?.flightNumber ?: "") }
    var airlineName by remember(editingFlight) { mutableStateOf(editingFlight?.airlineName ?: "") }

    var origin by remember(editingFlight) {
        mutableStateOf(
            AirportDirectory.findByCode(editingFlight?.originCode)
                ?: editingFlight?.let {
                    Airport(it.originCode, it.originCity, it.originCity, "", it.originTimeZone)
                }
                ?: AirportDirectory.findByCode("AMD")!!
        )
    }
    var dest by remember(editingFlight) {
        mutableStateOf(
            AirportDirectory.findByCode(editingFlight?.destCode)
                ?: editingFlight?.let {
                    Airport(it.destCode, it.destCity, it.destCity, "", it.destTimeZone)
                }
                ?: AirportDirectory.findByCode("DEL")!!
        )
    }

    var depMillis by remember(editingFlight) {
        mutableStateOf(editingFlight?.departureTimeMillis ?: (now + 5 * 3_600_000L))
    }
    var arrMillis by remember(editingFlight) {
        mutableStateOf(editingFlight?.arrivalTimeMillis ?: (now + 7 * 3_600_000L))
    }
    var depDelay by remember(editingFlight) { mutableStateOf((editingFlight?.departureDelayMinutes ?: 0).toString()) }
    var terminalDep by remember(editingFlight) { mutableStateOf(editingFlight?.terminalDep ?: "") }
    var gateDep by remember(editingFlight) { mutableStateOf(editingFlight?.gateDep ?: "") }
    var terminalArr by remember(editingFlight) { mutableStateOf(editingFlight?.terminalArr ?: "") }
    var gateArr by remember(editingFlight) { mutableStateOf(editingFlight?.gateArr ?: "") }
    var baggageBelt by remember(editingFlight) { mutableStateOf(editingFlight?.baggageBelt ?: "") }
    var seat by remember(editingFlight) { mutableStateOf(editingFlight?.seat ?: "") }
    var pnr by remember(editingFlight) { mutableStateOf(editingFlight?.pnr ?: "") }
    var agencyRef by remember(editingFlight) { mutableStateOf(editingFlight?.agencyRef ?: "") }
    var ticketNumber by remember(editingFlight) { mutableStateOf(editingFlight?.ticketNumber ?: "") }
    var passengerName by remember(editingFlight) { mutableStateOf(editingFlight?.passengerName ?: "") }
    var baggageAllowance by remember(editingFlight) { mutableStateOf(editingFlight?.baggageAllowance ?: "") }
    var cabinClass by remember(editingFlight) { mutableStateOf(editingFlight?.cabinClass ?: "") }
    var bookingStatus by remember(editingFlight) { mutableStateOf(editingFlight?.bookingStatus ?: "") }
    var notes by remember(editingFlight) { mutableStateOf(editingFlight?.notes ?: "") }
    var status by remember(editingFlight) { mutableStateOf(editingFlight?.status ?: FlightStatus.ON_TIME) }
    var remind24h by remember(editingFlight) { mutableStateOf(editingFlight?.remindCheckIn24h ?: true) }
    var remind3h by remember(editingFlight) { mutableStateOf(editingFlight?.remindLeave3h ?: true) }
    var remind45m by remember(editingFlight) { mutableStateOf(editingFlight?.remindBoarding45m ?: true) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pickingOrigin by remember { mutableStateOf(false) }
    var pickingDest by remember { mutableStateOf(false) }
    var dateTarget by remember { mutableStateOf<String?>(null) } // "dep" or "arr"
    var timeTarget by remember { mutableStateOf<String?>(null) }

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
                .imePadding()
        ) {
            Text(
                text = if (editingFlight == null) "Add Flight" else "Edit Flight",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Times are saved in each airport's own local timezone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = flightNumber,
                    onValueChange = { raw ->
                        flightNumber = raw.uppercase()
                        errorMsg = null
                        val resolved = AirportDirectory.resolveAirlineName(raw)
                        if (resolved.isNotBlank() && airlineName.isBlank()) {
                            airlineName = resolved
                        }
                    },
                    label = { Text("Flight # *") },
                    placeholder = { Text("6E 2041") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = airlineName,
                    onValueChange = { airlineName = it },
                    label = { Text("Airline") },
                    placeholder = { Text("IndiGo") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Airport Pickers
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { pickingOrigin = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(origin.code, fontWeight = FontWeight.Bold)
                        }
                        Text(origin.city, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = { pickingDest = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FlightLand, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(dest.code, fontWeight = FontWeight.Bold)
                        }
                        Text(dest.city, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Departure Date & Time in origin timezone
            Text(
                text = "Departure (${origin.code} • ${FlightTimeUtils.formatZoneAbbr(depMillis, origin.timeZoneId)})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { dateTarget = "dep" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FlightTimeUtils.formatDateShort(depMillis, origin.timeZoneId))
                }
                OutlinedButton(
                    onClick = { timeTarget = "dep" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FlightTimeUtils.formatClock(depMillis, origin.timeZoneId))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Arrival Date & Time in dest timezone
            Text(
                text = "Arrival (${dest.code} • ${FlightTimeUtils.formatZoneAbbr(arrMillis, dest.timeZoneId)})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { dateTarget = "arr" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FlightTimeUtils.formatDateShort(arrMillis, dest.timeZoneId))
                }
                OutlinedButton(
                    onClick = { timeTarget = "arr" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FlightTimeUtils.formatClock(arrMillis, dest.timeZoneId))
                }
            }

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Terminal / Gate / Seat / PNR / Baggage / Delay
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = terminalDep,
                    onValueChange = { terminalDep = it },
                    label = { Text("Dep Term") },
                    placeholder = { Text("T1") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = gateDep,
                    onValueChange = { gateDep = it },
                    label = { Text("Gate") },
                    placeholder = { Text("12A") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = seat,
                    onValueChange = { seat = it.uppercase() },
                    label = { Text("Seat") },
                    placeholder = { Text("14F") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = terminalArr,
                    onValueChange = { terminalArr = it },
                    label = { Text("Arr Term") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = gateArr,
                    onValueChange = { gateArr = it },
                    label = { Text("Arr Gate") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = baggageBelt,
                    onValueChange = { baggageBelt = it },
                    label = { Text("Belt") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pnr,
                    onValueChange = { pnr = it.uppercase() },
                    label = { Text("Airline PNR") },
                    placeholder = { Text("K7M2QP") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = depDelay,
                    onValueChange = { depDelay = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Delay (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = baggageAllowance,
                    onValueChange = { baggageAllowance = it },
                    label = { Text("Baggage") },
                    placeholder = { Text("25K") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cabinClass,
                    onValueChange = { cabinClass = it },
                    label = { Text("Cabin") },
                    placeholder = { Text("Economy · V") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = bookingStatus,
                    onValueChange = { bookingStatus = it.uppercase() },
                    label = { Text("Ticket") },
                    placeholder = { Text("CONFIRMED") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = agencyRef,
                    onValueChange = { agencyRef = it.uppercase() },
                    label = { Text("Agency Ref") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ticketNumber,
                    onValueChange = { ticketNumber = it },
                    label = { Text("e-Ticket #") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = passengerName,
                onValueChange = { passengerName = it },
                label = { Text("Passenger Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    placeholder = { Text("Passport, lounge, cab...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Status", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    FlightStatus.ON_TIME,
                    FlightStatus.SCHEDULED,
                    FlightStatus.DELAYED,
                    FlightStatus.BOARDING,
                    FlightStatus.LANDED,
                    FlightStatus.CANCELLED
                ).forEach { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { status = s },
                        label = { Text(s.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Alarm reminders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = remind24h, onClick = { remind24h = !remind24h }, label = { Text("24h Check-in") })
                FilterChip(selected = remind3h, onClick = { remind3h = !remind3h }, label = { Text("3h Leave") })
                FilterChip(selected = remind45m, onClick = { remind45m = !remind45m }, label = { Text("45m Board") })
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Cancel") }

                Button(
                    onClick = {
                        val cleanedNumber = AirportDirectory.formatFlightNumber(flightNumber)
                        if (cleanedNumber.length < 3) {
                            errorMsg = "Enter a valid flight number (e.g. 6E 2041)."
                            return@Button
                        }
                        if (arrMillis <= depMillis) {
                            errorMsg = "Arrival time must be after departure time."
                            return@Button
                        }
                        val delayMins = depDelay.toIntOrNull()?.coerceIn(0, 1440) ?: 0
                        val finalAirline = airlineName.trim().ifBlank {
                            AirportDirectory.resolveAirlineName(cleanedNumber).ifBlank { "Airline" }
                        }
                        val saved = (editingFlight ?: Flight(
                            flightNumber = cleanedNumber,
                            airlineName = finalAirline,
                            originCode = origin.code,
                            originCity = origin.city,
                            originTimeZone = origin.timeZoneId,
                            departureTimeMillis = depMillis,
                            destCode = dest.code,
                            destCity = dest.city,
                            destTimeZone = dest.timeZoneId,
                            arrivalTimeMillis = arrMillis
                        )).copy(
                            flightNumber = cleanedNumber,
                            airlineName = finalAirline,
                            originCode = origin.code,
                            originCity = origin.city,
                            originTimeZone = origin.timeZoneId,
                            departureTimeMillis = depMillis,
                            departureDelayMinutes = delayMins,
                            destCode = dest.code,
                            destCity = dest.city,
                            destTimeZone = dest.timeZoneId,
                            arrivalTimeMillis = arrMillis,
                            arrivalDelayMinutes = delayMins,
                            terminalDep = terminalDep.trim(),
                            gateDep = gateDep.trim(),
                            terminalArr = terminalArr.trim(),
                            gateArr = gateArr.trim(),
                            baggageBelt = baggageBelt.trim(),
                            seat = seat.trim().uppercase(),
                            pnr = pnr.trim().uppercase(),
                            agencyRef = agencyRef.trim().uppercase(),
                            ticketNumber = ticketNumber.trim(),
                            passengerName = passengerName.trim(),
                            baggageAllowance = baggageAllowance.trim(),
                            cabinClass = cabinClass.trim(),
                            bookingStatus = bookingStatus.trim().uppercase(),
                            notes = notes.trim(),
                            status = status,
                            remindCheckIn24h = remind24h,
                            remindLeave3h = remind3h,
                            remindBoarding45m = remind45m,
                            isSample = false
                        )
                        onSave(saved)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (editingFlight == null) "Save Flight" else "Update Flight", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (pickingOrigin) {
        AirportSearchDialog(
            title = "Select Departure Airport",
            onSelect = {
                origin = it
                pickingOrigin = false
            },
            onDismiss = { pickingOrigin = false }
        )
    }
    if (pickingDest) {
        AirportSearchDialog(
            title = "Select Arrival Airport",
            onSelect = {
                dest = it
                pickingDest = false
            },
            onDismiss = { pickingDest = false }
        )
    }

    dateTarget?.let { target ->
        val isDep = target == "dep"
        val currentMillis = if (isDep) depMillis else arrMillis
        val zoneId = if (isDep) origin.timeZoneId else dest.timeZoneId
        val localCal = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply { timeInMillis = currentMillis }
        val initUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initUtc)

        DatePickerDialog(
            onDismissRequest = { dateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUtc = dpState.selectedDateMillis
                        if (selectedUtc != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = selectedUtc }
                            val merged = FlightTimeUtils.combineDateAndTimeInZone(
                                year = utcCal.get(Calendar.YEAR),
                                monthZeroBased = utcCal.get(Calendar.MONTH),
                                dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH),
                                hourOfDay = localCal.get(Calendar.HOUR_OF_DAY),
                                minute = localCal.get(Calendar.MINUTE),
                                timeZoneId = zoneId
                            )
                            if (isDep) {
                                val delta = arrMillis - depMillis
                                depMillis = merged
                                if (arrMillis <= merged) arrMillis = merged + delta.coerceAtLeast(3_600_000L)
                            } else {
                                arrMillis = merged
                            }
                            errorMsg = null
                        }
                        dateTarget = null
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { dateTarget = null }) { Text("Cancel") } }
        ) { DatePicker(state = dpState) }
    }

    timeTarget?.let { target ->
        val isDep = target == "dep"
        val currentMillis = if (isDep) depMillis else arrMillis
        val zoneId = if (isDep) origin.timeZoneId else dest.timeZoneId
        val localCal = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply { timeInMillis = currentMillis }
        val tpState = rememberTimePickerState(
            initialHour = localCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = localCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        Dialog(onDismissRequest = { timeTarget = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isDep) "Departure time (${origin.code})" else "Arrival time (${dest.code})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    )
                    TimePicker(state = tpState)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { timeTarget = null }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val merged = FlightTimeUtils.combineDateAndTimeInZone(
                                    year = localCal.get(Calendar.YEAR),
                                    monthZeroBased = localCal.get(Calendar.MONTH),
                                    dayOfMonth = localCal.get(Calendar.DAY_OF_MONTH),
                                    hourOfDay = tpState.hour,
                                    minute = tpState.minute,
                                    timeZoneId = zoneId
                                )
                                if (isDep) {
                                    val delta = arrMillis - depMillis
                                    depMillis = merged
                                    if (arrMillis <= merged) arrMillis = merged + delta.coerceAtLeast(3_600_000L)
                                } else {
                                    arrMillis = merged
                                }
                                errorMsg = null
                                timeTarget = null
                            }
                        ) { Text("Set") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AirportSearchDialog(
    title: String,
    onSelect: (Airport) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query) { AirportDirectory.search(query, limit = 20) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city or IATA (DEL, DXB, LHR)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    items(matches, key = { it.code }) { airport ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(airport) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.width(54.dp)
                            ) {
                                Text(
                                    text = airport.code,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${airport.city}, ${airport.country}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(airport.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}
