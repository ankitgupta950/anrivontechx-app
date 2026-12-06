package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToLong

data class GstBreakdown(
    val subtotalInr: Long,
    val gstRatePercent: Int,
    val gstAmountInr: Long,
    val cgstInr: Long,
    val sgstInr: Long,
    val grandTotalInr: Long,
)

object GstInvoicePdfGenerator {

    fun calculateGst(subtotalInr: Long, gstRatePercent: Int): GstBreakdown {
        val safeSubtotal = subtotalInr.coerceAtLeast(0L)
        val safeRate = gstRatePercent.coerceIn(0, 28)
        val totalGst = ((safeSubtotal * safeRate) / 100.0).roundToLong()
        val cgst = totalGst / 2L
        val sgst = totalGst - cgst
        return GstBreakdown(
            subtotalInr = safeSubtotal,
            gstRatePercent = safeRate,
            gstAmountInr = totalGst,
            cgstInr = cgst,
            sgstInr = sgst,
            grandTotalInr = safeSubtotal + totalGst
        )
    }

    fun generateInvoicePdf(
        context: Context,
        invoice: InvoiceItem,
        siteContent: SiteContentConfig = SiteContentConfig.defaultContent(),
    ): Result<File> = runCatching {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 @ 72dpi
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply {
            color = Color.parseColor("#101D3A")
            style = Paint.Style.FILL
        }
        val cyanPaint = Paint().apply {
            color = Color.parseColor("#00C2FF")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#DDF6FF")
            textSize = 10f
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#101D3A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#172033")
            textSize = 11f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#52627A")
            textSize = 10f
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D5E1F0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val tableHeaderBg = Paint().apply {
            color = Color.parseColor("#EAF1F9")
            style = Paint.Style.FILL
        }

        // Top Navy Header
        canvas.drawRect(0f, 0f, 595f, 108f, navyPaint)
        canvas.drawRect(0f, 104f, 595f, 108f, cyanPaint)
        canvas.drawText("ANRIVONTECHX", 36f, 44f, titlePaint)
        canvas.drawText(siteContent.companyLegalName, 36f, 62f, subtitlePaint)
        canvas.drawText("GSTIN: ${siteContent.companyGstin}  |  ${siteContent.supportEmail}", 36f, 78f, subtitlePaint)
        canvas.drawText(siteContent.companyAddress.take(75), 36f, 94f, subtitlePaint)

        val docTitle = if (invoice.status == "PAID") "TAX INVOICE & PAYMENT RECEIPT" else "GST TAX INVOICE"
        val rightTitlePaint = Paint(titlePaint).apply {
            textSize = 14f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(docTitle, 559f, 44f, rightTitlePaint)
        val rightSubPaint = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Invoice #: ${invoice.invoiceNumber}", 559f, 64f, rightSubPaint)
        canvas.drawText("Status: ${invoice.status}  (INR ₹)", 559f, 80f, rightSubPaint)
        if (invoice.receiptNumber.isNotBlank()) {
            canvas.drawText("Receipt #: ${invoice.receiptNumber}", 559f, 95f, rightSubPaint)
        }

        var y = 142f

        // Bill To & Invoice Metadata Box
        canvas.drawRect(36f, y - 16f, 559f, y + 78f, borderPaint)
        canvas.drawText("BILLED TO", 48f, y, headingPaint)
        canvas.drawText(invoice.clientName, 48f, y + 18f, bodyPaint)
        if (invoice.clientGstin.isNotBlank()) {
            canvas.drawText("Client GSTIN: ${invoice.clientGstin}", 48f, y + 36f, mutedPaint)
        }
        canvas.drawText("Currency: Indian Rupees (INR ₹)", 48f, y + 54f, mutedPaint)

        canvas.drawText("INVOICE DETAILS", 340f, y, headingPaint)
        canvas.drawText("Issued Date: ${invoice.issuedDate}", 340f, y + 18f, bodyPaint)
        canvas.drawText("Due Date: ${invoice.dueDate}", 340f, y + 36f, bodyPaint)
        canvas.drawText("SAC Code: ${invoice.sacCode.ifBlank { "998314" }}", 340f, y + 54f, mutedPaint)

        y += 116f

        // Compute GST breakdown cleanly
        val gst = if (invoice.subtotalInr > 0L && invoice.gstAmountInr > 0L) {
            GstBreakdown(
                subtotalInr = invoice.subtotalInr,
                gstRatePercent = invoice.gstRatePercent,
                gstAmountInr = invoice.gstAmountInr,
                cgstInr = invoice.gstAmountInr / 2L,
                sgstInr = invoice.gstAmountInr - (invoice.gstAmountInr / 2L),
                grandTotalInr = invoice.effectiveAmountInr
            )
        } else {
            // Treat legacy or zero-GST invoice transparently
            val rate = if (invoice.subtotalInr > 0L) invoice.gstRatePercent else 0
            calculateGst(invoice.effectiveAmountInr, rate)
        }

        // Line Items Table
        canvas.drawRect(36f, y, 559f, y + 28f, tableHeaderBg)
        canvas.drawRect(36f, y, 559f, y + 28f, borderPaint)
        canvas.drawText("DESCRIPTION OF SERVICES", 48f, y + 18f, headingPaint)
        canvas.drawText("SAC", 360f, y + 18f, headingPaint)
        canvas.drawText("AMOUNT (INR)", 445f, y + 18f, headingPaint)

        y += 28f
        canvas.drawRect(36f, y, 559f, y + 48f, borderPaint)
        canvas.drawText(invoice.productName.take(46), 48f, y + 22f, bodyPaint)
        canvas.drawText("Software Development & AI Services", 48f, y + 38f, mutedPaint)
        canvas.drawText(invoice.sacCode.ifBlank { "998314" }, 360f, y + 24f, bodyPaint)
        canvas.drawText(formatInr(gst.subtotalInr), 445f, y + 24f, bodyPaint)

        y += 74f

        // Tax & Grand Total Summary Box
        canvas.drawRect(310f, y, 559f, y + 128f, borderPaint)
        canvas.drawText("Taxable Subtotal:", 324f, y + 24f, bodyPaint)
        canvas.drawText(formatInr(gst.subtotalInr), 458f, y + 24f, bodyPaint)

        if (gst.gstAmountInr > 0L) {
            val halfRate = gst.gstRatePercent / 2.0
            canvas.drawText("CGST ($halfRate%):", 324f, y + 46f, mutedPaint)
            canvas.drawText(formatInr(gst.cgstInr), 458f, y + 46f, mutedPaint)
            canvas.drawText("SGST ($halfRate%):", 324f, y + 66f, mutedPaint)
            canvas.drawText(formatInr(gst.sgstInr), 458f, y + 66f, mutedPaint)
        } else {
            canvas.drawText("GST (0% / Exempt):", 324f, y + 46f, mutedPaint)
            canvas.drawText(formatInr(0L), 458f, y + 46f, mutedPaint)
        }

        canvas.drawRect(310f, y + 86f, 559f, y + 128f, navyPaint)
        val grandLabelPaint = Paint(titlePaint).apply { textSize = 13f }
        canvas.drawText("GRAND TOTAL", 324f, y + 112f, grandLabelPaint)
        val grandAmtPaint = Paint(titlePaint).apply {
            textSize = 14f
            color = Color.parseColor("#00C2FF")
        }
        canvas.drawText(formatInr(gst.grandTotalInr), 445f, y + 112f, grandAmtPaint)

        y += 160f

        // Payment & Refund Information
        canvas.drawText("PAYMENT & SETTLEMENT RECORD", 36f, y, headingPaint)
        y += 18f
        canvas.drawText("Payment Status: ${invoice.status}", 36f, y, bodyPaint)
        y += 16f
        if (invoice.paymentMethod.isNotBlank() || invoice.paymentReference.isNotBlank()) {
            canvas.drawText(
                "Method: ${invoice.paymentMethod.ifBlank { "Bank / UPI" }}  |  Reference: ${invoice.paymentReference.ifBlank { "Recorded by Admin" }}",
                36f,
                y,
                bodyPaint
            )
            y += 16f
        }
        if (invoice.paidAtDate.isNotBlank()) {
            canvas.drawText("Paid On: ${invoice.paidAtDate}", 36f, y, mutedPaint)
            y += 16f
        }
        if (invoice.refundStatus.isNotBlank() && invoice.refundStatus != "NONE") {
            canvas.drawText("Refund Status: ${invoice.refundStatus}", 36f, y, mutedPaint)
            y += 16f
        }

        // Footer Note
        canvas.drawLine(36f, 775f, 559f, 775f, borderPaint)
        canvas.drawText(
            "Note: Domain registration, hosting, third-party AI API usage, and external add-ons are billed separately unless stated.",
            36f,
            795f,
            mutedPaint
        )
        canvas.drawText(
            "This is a computer-generated GST invoice / receipt from ANRIVONTECHX (${siteContent.supportEmail}).",
            36f,
            812f,
            mutedPaint
        )

        pdfDocument.finishPage(page)

        val outDir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeName = invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "invoice" }
        val pdfFile = File(outDir, "${safeName}.pdf")
        FileOutputStream(pdfFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()
        pdfFile
    }

    fun shareOrOpenInvoicePdf(context: Context, pdfFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val viewIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ANRIVONTECHX GST Invoice - ${pdfFile.nameWithoutExtension}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(viewIntent, "Save or Share GST Invoice PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
