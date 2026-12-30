package com.flightdecker.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed class TicketImportOutcome {
    data class SuccessFlight(val itinerary: ParsedItineraryResult) : TicketImportOutcome()
    data class SuccessHotel(val hotel: ParsedHotelResult) : TicketImportOutcome()
    data class Error(val message: String) : TicketImportOutcome()
}

object TicketImportHelper {
    @Volatile
    private var pdfBoxReady = false

    suspend fun importFromPdf(context: Context, uri: Uri): TicketImportOutcome = withContext(Dispatchers.IO) {
        try {
            if (!pdfBoxReady) {
                PDFBoxResourceLoader.init(context.applicationContext)
                pdfBoxReady = true
            }

            var extractedText = ""
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    val stripper = PDFTextStripper().apply {
                        sortByPosition = true
                        startPage = 1
                        endPage = doc.numberOfPages.coerceAtMost(6)
                    }
                    extractedText = stripper.getText(doc).orEmpty().trim()
                }
            }

            var sourceLabel = "PDF"
            // Fallback to on-device OCR for scanned / image-only PDFs (up to 2 pages for return/connecting legs)
            if (extractedText.length < 40) {
                val pagesText = renderPdfPagesAndOcr(context, uri, maxPages = 2)
                if (pagesText.isNotBlank()) {
                    extractedText = pagesText
                    sourceLabel = "Scanned PDF"
                }
            }

            if (extractedText.isBlank()) {
                return@withContext TicketImportOutcome.Error("Couldn't read text from this PDF. It may be password-protected or empty.")
            }

            classifyAndParse(extractedText, sourceLabel)
        } catch (e: Exception) {
            TicketImportOutcome.Error("Could not open PDF: ${e.message ?: "unsupported or encrypted file"}")
        }
    }

    suspend fun importFromImage(context: Context, uri: Uri): TicketImportOutcome = withContext(Dispatchers.IO) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            val text = runOcrOnInputImage(image)
            if (text.isBlank()) {
                return@withContext TicketImportOutcome.Error("No readable text found in this screenshot.")
            }
            classifyAndParse(text, "Screenshot OCR")
        } catch (e: Exception) {
            TicketImportOutcome.Error("Could not scan image: ${e.message ?: "unknown error"}")
        }
    }

    private fun classifyAndParse(text: String, baseLabel: String): TicketImportOutcome {
        val hotelLike = HotelVoucherParser.looksLikeHotelVoucher(text)
        val flightLabel = if (baseLabel == "PDF") "Ticket PDF" else baseLabel
        val hotelLabel = if (baseLabel == "PDF") "Hotel Voucher" else baseLabel

        if (hotelLike) {
            val parsedHotel = HotelVoucherParser.parse(text, sourceLabel = hotelLabel)
            if (parsedHotel != null) {
                return TicketImportOutcome.SuccessHotel(parsedHotel)
            }
        }

        val parsedFlight = FlightTicketParser.parseAll(text, sourceLabel = flightLabel)
        if (parsedFlight != null) {
            return TicketImportOutcome.SuccessFlight(parsedFlight)
        }

        val fallbackHotel = HotelVoucherParser.parse(text, sourceLabel = hotelLabel)
        if (fallbackHotel != null) {
            return TicketImportOutcome.SuccessHotel(fallbackHotel)
        }

        return TicketImportOutcome.Error(
            "No flight ticket or hotel voucher details detected. Try editing manually or selecting another PDF."
        )
    }

    private suspend fun renderPdfPagesAndOcr(context: Context, uri: Uri, maxPages: Int): String {
        val sb = StringBuilder()
        try {
            val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return ""
            pfd.use {
                PdfRenderer(it).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until count) {
                        val bmp = renderer.openPage(i).use { page ->
                            val scale = 2.0f
                            val width = (page.width * scale).toInt().coerceIn(600, 2200)
                            val height = (page.height * scale).toInt().coerceIn(600, 3000)
                            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                                eraseColor(Color.WHITE)
                                page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                        val pageText = runOcrOnBitmap(bmp)
                        bmp.recycle()
                        if (pageText.isNotBlank()) {
                            sb.append(pageText).append("\n\n")
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return sb.toString().trim()
    }

    private suspend fun runOcrOnBitmap(bitmap: Bitmap): String =
        runOcrOnInputImage(InputImage.fromBitmap(bitmap, 0))

    private suspend fun runOcrOnInputImage(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text.orEmpty())
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }
}
