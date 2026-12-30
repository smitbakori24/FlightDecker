package com.flightdecker.app.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flightdecker.app.data.HotelStay
import com.flightdecker.app.util.FlightTimeUtils

private val HotelCardBg = Color(0xFF202124)
private val HotelCardBorder = Color(0xFF3C4043)
private val HotelTextPrimary = Color.White
private val HotelTextMuted = Color(0xFFF1F5F9)
private val HotelGreen = Color(0xFF4ADE80)
private val HotelAmber = Color(0xFFFBBF24)
private val HotelRed = Color(0xFFF87171)

@Composable
fun GoogleHotelCard(
    hotel: HotelStay,
    footerLabel: String = "Offline voucher details",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = when {
        hotel.status.contains("cancel", ignoreCase = true) -> HotelRed
        hotel.status.contains("pending", ignoreCase = true) -> HotelAmber
        else -> HotelGreen
    }
    val starsText = if (hotel.starRating in 1..5) " · ${"★".repeat(hotel.starRating)}" else ""

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = HotelCardBg,
        border = BorderStroke(1.dp, HotelCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hotel,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hotel.hotelName,
                        color = HotelTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            hotel.city.takeIf { it.isNotBlank() },
                            hotel.shortStaySummary()
                        ).joinToString(" · ") + starsText,
                        color = HotelTextMuted,
                        fontSize = 12.sp,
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
                        text = hotel.status.uppercase(),
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Check-in / Nights / Check-out row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CHECK-IN", color = HotelTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = FlightTimeUtils.formatIsoDateShort(hotel.checkInDateIso),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "From ${hotel.checkInTime.ifBlank { "14:00" }}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF2C2D30),
                    border = BorderStroke(1.dp, HotelCardBorder)
                ) {
                    Text(
                        text = "${hotel.computedNights}N",
                        color = HotelTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("CHECK-OUT", color = HotelTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = FlightTimeUtils.formatIsoDateShort(hotel.checkOutDateIso),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "By ${hotel.checkOutTime.ifBlank { "12:00" }}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (hotel.address.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = HotelTextMuted,
                        modifier = Modifier
                            .size(15.dp)
                            .padding(top = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = hotel.address,
                        color = HotelTextMuted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hotel.roomType.isNotBlank() || hotel.bookingNumber.isNotBlank() || hotel.totalAmount.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hotel.bookingNumber.isNotBlank()) {
                        HotelMetaPill("Ref ${hotel.bookingNumber}")
                    }
                    if (hotel.roomType.isNotBlank()) {
                        HotelMetaPill(
                            text = hotel.roomType,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = HotelCardBorder)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hotel.amountDueText.isNotBlank()) {
                        "Due at hotel: ${hotel.amountDueText}"
                    } else if (hotel.totalAmount.isNotBlank()) {
                        "Total: ${hotel.totalAmount}"
                    } else {
                        footerLabel
                    },
                    color = HotelTextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, hotel.formatShareText())
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share ${hotel.hotelName}"))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share hotel",
                        tint = HotelTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HotelMetaPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color(0xFF2C2D30), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = HotelTextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
