package com.flightdecker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flightdecker.app.util.FlightTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTabStrip(
    selectedIsoDate: String,
    todayIsoDate: String,
    datesWithFlights: Set<String> = emptySet(),
    showAllChip: Boolean = false,
    allSelected: Boolean = false,
    onSelectDate: (String) -> Unit,
    onSelectAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCalendar by remember { mutableStateOf(false) }

    // Build rolling strip matching the Google Flight card: Yesterday, Today, +5 days, plus selectedDate if outside
    val stripDates = remember(todayIsoDate, selectedIsoDate, datesWithFlights) {
        val rolling = (-1..5).map { FlightTimeUtils.addDaysToIsoDate(todayIsoDate, it) }
        (rolling + datesWithFlights + selectedIsoDate).distinct().sorted()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (showAllChip && onSelectAll != null) {
                    DateStripItem(
                        label = "All",
                        selected = allSelected,
                        hasDot = false,
                        isToday = false,
                        onClick = onSelectAll
                    )
                }

                stripDates.forEach { iso ->
                    val label = FlightTimeUtils.formatIsoDateShort(iso)
                    val isSelected = !allSelected && iso == selectedIsoDate
                    val isToday = iso == todayIsoDate
                    DateStripItem(
                        label = if (isToday) "Today" else label,
                        subLabel = if (isToday) label else null,
                        selected = isSelected,
                        hasDot = iso in datesWithFlights,
                        isToday = isToday,
                        onClick = { onSelectDate(iso) }
                    )
                }
            }

            IconButton(onClick = { showCalendar = true }) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Pick specific date",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    if (showCalendar) {
        val initUtc = remember(selectedIsoDate) { FlightTimeUtils.isoDateToUtcMillis(selectedIsoDate) }
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initUtc)
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { utcMillis ->
                            onSelectDate(FlightTimeUtils.utcMillisToIsoDate(utcMillis))
                        }
                        showCalendar = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }
}

@Composable
private fun DateStripItem(
    label: String,
    subLabel: String? = null,
    selected: Boolean,
    hasDot: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val textColor = when {
        selected -> activeColor
        isToday -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )
            if (hasDot) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(if (selected) activeColor else MaterialTheme.colorScheme.secondary, CircleShape)
                )
            }
        }
        if (subLabel != null) {
            Text(
                text = subLabel,
                fontSize = 10.sp,
                color = if (selected) activeColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(3.dp)
                .background(
                    color = if (selected) activeColor else androidx.compose.ui.graphics.Color.Transparent,
                    shape = RoundedCornerShape(2.dp)
                )
        )
    }
}
