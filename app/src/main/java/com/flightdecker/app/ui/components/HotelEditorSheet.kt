package com.flightdecker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.flightdecker.app.data.HotelStay
import com.flightdecker.app.util.FlightTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HotelEditorSheet(
    editingHotel: HotelStay?,
    onDismiss: () -> Unit,
    onSave: (HotelStay) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayIso = remember { FlightTimeUtils.todayIsoDateKey() }

    var hotelName by remember(editingHotel) { mutableStateOf(editingHotel?.hotelName ?: "") }
    var city by remember(editingHotel) { mutableStateOf(editingHotel?.city ?: "") }
    var bookingNumber by remember(editingHotel) { mutableStateOf(editingHotel?.bookingNumber ?: "") }
    var checkInDate by remember(editingHotel) { mutableStateOf(editingHotel?.checkInDateIso ?: todayIso) }
    var checkInTime by remember(editingHotel) { mutableStateOf(editingHotel?.checkInTime ?: "14:00") }
    var checkOutDate by remember(editingHotel) {
        mutableStateOf(editingHotel?.checkOutDateIso ?: FlightTimeUtils.addDaysToIsoDate(todayIso, 2))
    }
    var checkOutTime by remember(editingHotel) { mutableStateOf(editingHotel?.checkOutTime ?: "12:00") }
    var guests by remember(editingHotel) { mutableStateOf((editingHotel?.guests ?: 2).toString()) }
    var rooms by remember(editingHotel) { mutableStateOf((editingHotel?.rooms ?: 1).toString()) }
    var roomType by remember(editingHotel) { mutableStateOf(editingHotel?.roomType ?: "") }
    var address by remember(editingHotel) { mutableStateOf(editingHotel?.address ?: "") }
    var email by remember(editingHotel) { mutableStateOf(editingHotel?.hotelEmail ?: "") }
    var phone by remember(editingHotel) { mutableStateOf(editingHotel?.hotelPhone ?: "") }
    var guestName by remember(editingHotel) { mutableStateOf(editingHotel?.guestName ?: "") }
    var totalAmount by remember(editingHotel) { mutableStateOf(editingHotel?.totalAmount ?: "") }
    var amountDue by remember(editingHotel) { mutableStateOf(editingHotel?.amountDueText ?: "") }
    var cancellation by remember(editingHotel) { mutableStateOf(editingHotel?.cancellationPolicy ?: "") }
    var status by remember(editingHotel) { mutableStateOf(editingHotel?.status ?: "Confirmed") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                text = if (editingHotel == null) "Add Hotel Stay" else "Edit Hotel Stay",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Save voucher details for quick offline access during your trip.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = hotelName,
                onValueChange = { hotelName = it; errorMsg = null },
                label = { Text("Hotel Name *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bookingNumber,
                    onValueChange = { bookingNumber = it.uppercase() },
                    label = { Text("Booking #") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = checkInDate,
                    onValueChange = { checkInDate = it; errorMsg = null },
                    label = { Text("Check-in (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = checkInTime,
                    onValueChange = { checkInTime = it },
                    label = { Text("From") },
                    placeholder = { Text("14:00") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.7f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = checkOutDate,
                    onValueChange = { checkOutDate = it; errorMsg = null },
                    label = { Text("Check-out (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = checkOutTime,
                    onValueChange = { checkOutTime = it },
                    label = { Text("By") },
                    placeholder = { Text("12:00") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.7f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = guests,
                    onValueChange = { guests = it.filter(Char::isDigit) },
                    label = { Text("Guests") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rooms,
                    onValueChange = { rooms = it.filter(Char::isDigit) },
                    label = { Text("Rooms") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = { Text("Status") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = roomType,
                onValueChange = { roomType = it },
                label = { Text("Room Type") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Hotel Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it },
                label = { Text("Guest Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it },
                    label = { Text("Total Amount") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = amountDue,
                    onValueChange = { amountDue = it },
                    label = { Text("Due at Hotel") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = cancellation,
                onValueChange = { cancellation = it },
                label = { Text("Cancellation Policy") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Cancel") }
                Spacer(modifier = Modifier.width(2.dp))
                Button(
                    onClick = {
                        if (hotelName.trim().isEmpty()) {
                            errorMsg = "Enter a hotel name."
                            return@Button
                        }
                        val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
                        if (!isoRegex.matches(checkInDate.trim()) || !isoRegex.matches(checkOutDate.trim())) {
                            errorMsg = "Use YYYY-MM-DD format for dates."
                            return@Button
                        }
                        val nightsComputed = FlightTimeUtils.daysBetweenIsoDates(checkInDate.trim(), checkOutDate.trim())
                            .coerceAtLeast(1)
                        val saved = (editingHotel ?: HotelStay(
                            hotelName = hotelName.trim(),
                            checkInDateIso = checkInDate.trim(),
                            checkOutDateIso = checkOutDate.trim()
                        )).copy(
                            hotelName = hotelName.trim(),
                            city = city.trim(),
                            bookingNumber = bookingNumber.trim().uppercase(),
                            checkInDateIso = checkInDate.trim(),
                            checkInTime = checkInTime.trim(),
                            checkOutDateIso = checkOutDate.trim(),
                            checkOutTime = checkOutTime.trim(),
                            nights = nightsComputed,
                            guests = guests.toIntOrNull() ?: 0,
                            rooms = (rooms.toIntOrNull() ?: 1).coerceAtLeast(1),
                            roomType = roomType.trim(),
                            address = address.trim(),
                            hotelEmail = email.trim(),
                            hotelPhone = phone.trim(),
                            guestName = guestName.trim(),
                            totalAmount = totalAmount.trim(),
                            amountDueText = amountDue.trim(),
                            cancellationPolicy = cancellation.trim(),
                            status = status.trim().ifBlank { "Confirmed" }
                        )
                        onSave(saved)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (editingHotel == null) "Save Hotel" else "Update Hotel", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
