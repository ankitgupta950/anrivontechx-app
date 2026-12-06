package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.viewmodel.BusinessAnalyticsSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Production PDF & Excel (SpreadsheetML .xls + UTF-8 CSV) Report Exporter for ANRIVONTECHX.
 * Uses Android's zero-permission cache FileProvider sharing — 100% Google Play Policy compliant.
 * Exports ONLY genuine Firestore data passed from live app state.
 */
object BusinessReportExporter {

    const val MIME_PDF = "application/pdf"
    const val MIME_EXCEL = "application/vnd.ms-excel"
    const val MIME_CSV = "text/csv"

    /**
     * Neutralizes spreadsheet formula injection (=, +, -, @, tab, CR) before XML/CSV output.
     */
    internal fun sanitizeSpreadsheetCell(raw: String): String {
        val trimmed = raw.replace('\r', ' ').replace('\n', ' ')
        return if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$trimmed"
        } else {
            trimmed
        }
    }

    internal fun escapeXml(raw: String): String =
        sanitizeSpreadsheetCell(raw)
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    internal fun escapeCsv(raw: String): String {
        val safe = sanitizeSpreadsheetCell(raw)
        return if (safe.contains(',') || safe.contains('"')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    /**
     * Builds a real multi-worksheet Excel Workbook (SpreadsheetML 2003 XML .xls) that opens cleanly
     * in Microsoft Excel, Google Sheets, LibreOffice Calc, and WPS Office with styled headers.
     */
    fun buildFullAdminExcelWorkbook(
        analytics: BusinessAnalyticsSummary,
        invoices: List<InvoiceItem>,
        projects: List<ProjectItem>,
        quotations: List<QuotationItem>,
        leads: List<LeadItem>,
        clients: List<UserProfile>,
        activityLogs: List<ActivityLogItem>,
        timeframeLabel: String = "All Time",
        generatedAt: String = currentDateStamp()
    ): String {
        val sb = StringBuilder(8192)
        sb.append(excelHeader())

        // Sheet 1: Executive Summary
        sb.append(
            buildWorksheet(
                name = "Executive Summary",
                headers = listOf("Metric", "Value", "Notes"),
                rows = listOf(
                    listOf("Company", "ANRIVONTECHX", "Currency: Indian Rupees (INR ₹)"),
                    listOf("Report Timeframe", timeframeLabel, "Generated: $generatedAt"),
                    listOf("Total Revenue (INR)", formatInr(analytics.totalRevenueInr), "Paid Invoices: ${formatInr(analytics.paidInvoicesTotalInr)}"),
                    listOf("Pending Payments (INR)", formatInr(analytics.dueInvoicesTotalInr), "Collection Rate: ${analytics.collectionRatePercent}%"),
                    listOf("Average Invoice Value", formatInr(analytics.averageInvoiceInr), "${invoices.size} total invoices"),
                    listOf("Clients", "${analytics.totalClients}", "${analytics.activeSubscriptions} active subscriptions"),
                    listOf("Projects", "${analytics.totalProjects}", "${analytics.activeProjects} active / ${analytics.completedProjects} completed (${analytics.averageProjectProgress}% avg)"),
                    listOf("Quotations", "${analytics.pendingQuotations + analytics.confirmedQuotations}", "${analytics.confirmedQuotations} confirmed (${analytics.quotationApprovalRatePercent}% approval)"),
                    listOf("CRM Leads", "${leads.size}", "${analytics.convertedLeads} converted (${analytics.conversionRatePercent}% conversion)"),
                    listOf("Open Support Tickets", "${analytics.openTickets}", "Pending Demos: ${analytics.pendingDemos}")
                )
            )
        )

        // Sheet 2: GST Invoices
        sb.append(
            buildWorksheet(
                name = "GST Invoices",
                headers = listOf("Invoice #", "Client", "Service / Product", "Subtotal (INR)", "GST %", "GST Amount (INR)", "Grand Total (INR)", "Status", "Issued Date", "Due Date", "Payment Ref", "Refund"),
                rows = invoices.map { inv ->
                    listOf(
                        inv.invoiceNumber,
                        inv.clientName,
                        inv.productName,
                        inv.subtotalInr.toString(),
                        inv.gstRatePercent.toString(),
                        inv.gstAmountInr.toString(),
                        inv.effectiveAmountInr.toString(),
                        inv.status,
                        inv.issuedDate,
                        inv.dueDate,
                        inv.paymentReference,
                        inv.refundStatus
                    )
                }
            )
        )

        // Sheet 3: Projects
        sb.append(
            buildWorksheet(
                name = "Projects",
                headers = listOf("Title", "Client", "Service Type", "Status", "Progress %", "Lead Assignee", "Budget (INR)", "Start Date", "Est. Delivery"),
                rows = projects.map { p ->
                    listOf(
                        p.title,
                        p.clientName,
                        p.serviceType,
                        p.status,
                        "${p.progressPercent}%",
                        p.leadAssignee,
                        p.budgetInr.toString(),
                        p.startDate,
                        p.estimatedDeliveryDate
                    )
                }
            )
        )

        // Sheet 4: Quotations
        sb.append(
            buildWorksheet(
                name = "Quotations",
                headers = listOf("Client", "Email", "Phone", "Services", "Indicative Estimate (INR)", "Confirmed Quote (INR)", "Status", "Timeline"),
                rows = quotations.map { q ->
                    listOf(
                        q.clientName,
                        q.clientEmail,
                        q.clientPhone,
                        q.selectedServices.joinToString("; "),
                        q.estimatedAmountInr.toString(),
                        q.quotedAmountInr.toString(),
                        q.status,
                        q.timeline
                    )
                }
            )
        )

        // Sheet 5: CRM Leads
        sb.append(
            buildWorksheet(
                name = "CRM Leads",
                headers = listOf("Name", "Email", "Phone", "Company", "Source", "Subject", "Status", "Assigned To", "Follow-up Date"),
                rows = leads.map { l ->
                    listOf(
                        l.name,
                        l.email,
                        l.phone,
                        l.company,
                        l.source,
                        l.subject,
                        l.status,
                        l.assignedTo,
                        l.followUpDate
                    )
                }
            )
        )

        // Sheet 6: Clients
        sb.append(
            buildWorksheet(
                name = "Clients",
                headers = listOf("Full Name", "Email", "Company", "Phone", "Industry", "Role", "Status"),
                rows = clients.map { c ->
                    listOf(c.fullName, c.email, c.companyName, c.phone, c.industry, c.role, c.accountStatus)
                }
            )
        )

        // Sheet 7: Activity Logs
        sb.append(
            buildWorksheet(
                name = "Audit Logs",
                headers = listOf("Action", "Actor Email", "Role", "Collection", "Summary"),
                rows = activityLogs.map { log ->
                    listOf(log.action, log.actorEmail, log.actorRole, log.targetCollection, log.summary)
                }
            )
        )

        sb.append("</Workbook>")
        return sb.toString()
    }

    /**
     * Builds a single-dataset Excel workbook for focused exports (e.g., Client Invoices or CRM Leads).
     */
    fun buildSingleSheetExcelWorkbook(
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): String = buildString(2048) {
        append(excelHeader())
        append(buildWorksheet(sheetName, headers, rows))
        append("</Workbook>")
    }

    /**
     * Builds a clean UTF-8 BOM CSV string for universal spreadsheet compatibility.
     */
    fun buildCsvContent(headers: List<String>, rows: List<List<String>>): String = buildString {
        append('\uFEFF') // UTF-8 BOM so ₹ renders crisply in Excel
        appendLine(headers.joinToString(",") { escapeCsv(it) })
        rows.forEach { row ->
            appendLine(row.joinToString(",") { escapeCsv(it) })
        }
    }

    private fun excelHeader(): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <?mso-application progid="Excel.Sheet"?>
        <Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
         xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
         <Styles>
          <Style ss:ID="Header">
           <Font ss:Bold="1" ss:Color="#FFFFFF" ss:Size="11"/>
           <Interior ss:Color="#2563EB" ss:Pattern="Solid"/>
          </Style>
          <Style ss:ID="Default">
           <Font ss:Size="10"/>
          </Style>
         </Styles>
    """.trimIndent() + "\n"

    private fun buildWorksheet(
        name: String,
        headers: List<String>,
        rows: List<List<String>>
    ): String {
        val safeSheetName = name.replace(Regex("[\\\\/*?:\\[\\]]"), "").take(31).ifBlank { "Sheet" }
        val sb = StringBuilder()
        sb.append(" <Worksheet ss:Name=\"").append(escapeXml(safeSheetName)).append("\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row>\n")
        headers.forEach { h ->
            sb.append("    <Cell ss:StyleID=\"Header\"><Data ss:Type=\"String\">")
                .append(escapeXml(h))
                .append("</Data></Cell>\n")
        }
        sb.append("   </Row>\n")
        if (rows.isEmpty()) {
            sb.append("   <Row><Cell><Data ss:Type=\"String\">No records available yet.</Data></Cell></Row>\n")
        } else {
            rows.forEach { row ->
                sb.append("   <Row>\n")
                row.forEach { cell ->
                    sb.append("    <Cell><Data ss:Type=\"String\">")
                        .append(escapeXml(cell))
                        .append("</Data></Cell>\n")
                }
                sb.append("   </Row>\n")
            }
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")
        return sb.toString()
    }

    /**
     * Generates a branded A4 Executive PDF Report from live Firestore records on Dispatchers.IO.
     */
    suspend fun exportExecutivePdfReport(
        context: Context,
        analytics: BusinessAnalyticsSummary,
        invoices: List<InvoiceItem>,
        projects: List<ProjectItem>,
        leads: List<LeadItem>,
        quotations: List<QuotationItem>,
        siteContent: SiteContentConfig,
        timeframeLabel: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val primaryBg = Paint().apply { color = Color.parseColor("#2563EB"); style = Paint.Style.FILL }
            val accentBar = Paint().apply { color = Color.parseColor("#06B6D4"); style = Paint.Style.FILL }
            val cardBg = Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
            val borderPaint = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f }
            val titlePaint = Paint().apply { color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val subPaint = Paint().apply { color = Color.parseColor("#E0F2FE"); textSize = 10f; isAntiAlias = true }
            val headingPaint = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 12.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val bodyPaint = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 10f; isAntiAlias = true }
            val mutedPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 9.2f; isAntiAlias = true }

            // Header Banner
            canvas.drawRect(0f, 0f, 595f, 94f, primaryBg)
            canvas.drawRect(0f, 90f, 595f, 94f, accentBar)
            canvas.drawText("ANRIVONTECHX — EXECUTIVE BUSINESS REPORT", 32f, 40f, titlePaint)
            canvas.drawText("${siteContent.companyLegalName}  |  Timeframe: $timeframeLabel  |  Generated: ${currentDateStamp()}", 32f, 60f, subPaint)
            canvas.drawText("100% Genuine Live Firestore Records · Currency: Indian Rupees (INR ₹)", 32f, 76f, subPaint)

            var y = 120f

            // KPI Summary Grid (2x3)
            canvas.drawText("KEY PERFORMANCE INDICATORS (INR)", 32f, y, headingPaint)
            y += 14f
            val kpis = listOf(
                "Total Revenue" to formatInr(analytics.totalRevenueInr),
                "Paid / Collection" to "${formatInr(analytics.paidInvoicesTotalInr)} (${analytics.collectionRatePercent}%)",
                "Pending Due (INR)" to formatInr(analytics.dueInvoicesTotalInr),
                "Projects" to "${analytics.totalProjects} (${analytics.averageProjectProgress}% avg)",
                "CRM Conversion" to "${analytics.conversionRatePercent}% (${analytics.convertedLeads}/${leads.size})",
                "Quote Approval" to "${analytics.quotationApprovalRatePercent}% (${analytics.confirmedQuotations} confirmed)"
            )
            kpis.chunked(3).forEach { row ->
                row.forEachIndexed { idx, (label, value) ->
                    val left = 32f + idx * 178f
                    canvas.drawRect(left, y, left + 170f, y + 48f, cardBg)
                    canvas.drawRect(left, y, left + 170f, y + 48f, borderPaint)
                    canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
                    canvas.drawText(value.take(24), left + 10f, y + 36f, headingPaint)
                }
                y += 58f
            }

            y += 10f
            // Recent GST Invoices Ledger
            canvas.drawText("GST INVOICES LEDGER (${invoices.size} records)", 32f, y, headingPaint)
            y += 14f
            if (invoices.isEmpty()) {
                canvas.drawText("No GST invoices recorded in this timeframe.", 32f, y + 12f, mutedPaint)
                y += 28f
            } else {
                canvas.drawRect(32f, y, 563f, y + 20f, cardBg)
                canvas.drawRect(32f, y, 563f, y + 20f, borderPaint)
                canvas.drawText("Invoice #", 38f, y + 14f, bodyPaint)
                canvas.drawText("Client", 130f, y + 14f, bodyPaint)
                canvas.drawText("Service", 255f, y + 14f, bodyPaint)
                canvas.drawText("Amount (INR)", 420f, y + 14f, bodyPaint)
                canvas.drawText("Status", 505f, y + 14f, bodyPaint)
                y += 20f
                invoices.take(8).forEach { inv ->
                    canvas.drawRect(32f, y, 563f, y + 20f, borderPaint)
                    canvas.drawText(inv.invoiceNumber.take(14), 38f, y + 14f, mutedPaint)
                    canvas.drawText(inv.clientName.take(18), 130f, y + 14f, bodyPaint)
                    canvas.drawText(inv.productName.take(24), 255f, y + 14f, bodyPaint)
                    canvas.drawText(formatInr(inv.effectiveAmountInr), 420f, y + 14f, bodyPaint)
                    canvas.drawText(inv.status, 505f, y + 14f, mutedPaint)
                    y += 20f
                }
            }

            y += 22f
            // Projects Summary
            canvas.drawText("PROJECTS PIPELINE (${projects.size} records)", 32f, y, headingPaint)
            y += 14f
            if (projects.isEmpty()) {
                canvas.drawText("No projects recorded yet.", 32f, y + 12f, mutedPaint)
                y += 26f
            } else {
                projects.take(6).forEach { p ->
                    canvas.drawText("• ${p.title.take(36)} — ${p.clientName.take(20)} | ${p.status} (${p.progressPercent}%) | ${formatInr(p.budgetInr)}", 36f, y + 12f, bodyPaint)
                    y += 16f
                }
            }

            y += 16f
            if (y < 730f) {
                canvas.drawText("QUOTATIONS & CRM SUMMARY", 32f, y, headingPaint)
                y += 16f
                canvas.drawText(
                    "Total Quotations: ${quotations.size} (Pending: ${analytics.pendingQuotations}, Confirmed: ${analytics.confirmedQuotations})  |  Total Leads: ${leads.size} (Converted: ${analytics.convertedLeads})",
                    32f,
                    y,
                    bodyPaint
                )
            }

            // Footer
            canvas.drawLine(32f, 795f, 563f, 795f, borderPaint)
            canvas.drawText(
                "Generated by ANRIVONTECHX Platform · ${siteContent.supportEmail} · Confidential Business Report",
                32f,
                814f,
                mutedPaint
            )

            pdf.finishPage(page)
            val file = File(exportsDir(context), "ANRIVONTECHX_Report_${fileTimestamp()}.pdf")
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            file
        }
    }

    /**
     * Generates a Client Billing & Project Statement PDF for the signed-in client.
     */
    suspend fun exportClientStatementPdf(
        context: Context,
        clientName: String,
        clientEmail: String,
        invoices: List<InvoiceItem>,
        projects: List<ProjectItem>,
        siteContent: SiteContentConfig
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val primaryBg = Paint().apply { color = Color.parseColor("#2563EB"); style = Paint.Style.FILL }
            val accentBar = Paint().apply { color = Color.parseColor("#7C3AED"); style = Paint.Style.FILL }
            val borderPaint = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f }
            val titlePaint = Paint().apply { color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val subPaint = Paint().apply { color = Color.parseColor("#E0F2FE"); textSize = 10f; isAntiAlias = true }
            val headingPaint = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 12.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val bodyPaint = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 10.5f; isAntiAlias = true }
            val mutedPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 9.5f; isAntiAlias = true }

            canvas.drawRect(0f, 0f, 595f, 92f, primaryBg)
            canvas.drawRect(0f, 88f, 595f, 92f, accentBar)
            canvas.drawText("ANRIVONTECHX — CLIENT ACCOUNT STATEMENT", 32f, 40f, titlePaint)
            canvas.drawText("Client: $clientName ($clientEmail)  |  Date: ${currentDateStamp()}", 32f, 60f, subPaint)
            canvas.drawText("Currency: Indian Rupees (INR ₹)  |  ${siteContent.supportEmail}", 32f, 76f, subPaint)

            var y = 122f
            val paidTotal = invoices.filter { it.status == "PAID" }.sumOf { it.effectiveAmountInr }
            val dueTotal = invoices.filter { it.status == "DUE" || it.status == "OVERDUE" }.sumOf { it.effectiveAmountInr }
            canvas.drawText("ACCOUNT SUMMARY", 32f, y, headingPaint)
            y += 18f
            canvas.drawText("Total Paid: ${formatInr(paidTotal)}   |   Balance Due: ${formatInr(dueTotal)}   |   Active Projects: ${projects.size}", 32f, y, bodyPaint)
            y += 28f

            canvas.drawText("INVOICES (${invoices.size})", 32f, y, headingPaint)
            y += 16f
            if (invoices.isEmpty()) {
                canvas.drawText("No invoices found on your account yet.", 32f, y, mutedPaint)
                y += 22f
            } else {
                invoices.take(15).forEach { inv ->
                    canvas.drawText(
                        "${inv.invoiceNumber}  |  ${inv.productName.take(30)}  |  ${formatInr(inv.effectiveAmountInr)}  |  ${inv.status}  |  Due: ${inv.dueDate}",
                        32f,
                        y,
                        bodyPaint
                    )
                    y += 18f
                }
            }

            y += 18f
            canvas.drawText("PROJECTS (${projects.size})", 32f, y, headingPaint)
            y += 16f
            if (projects.isEmpty()) {
                canvas.drawText("No active projects assigned yet.", 32f, y, mutedPaint)
            } else {
                projects.take(10).forEach { p ->
                    canvas.drawText("• ${p.title.take(40)} — ${p.status} (${p.progressPercent}%) · Delivery: ${p.estimatedDeliveryDate.ifBlank { "TBD" }}", 32f, y, bodyPaint)
                    y += 18f
                }
            }

            canvas.drawLine(32f, 795f, 563f, 795f, borderPaint)
            canvas.drawText("ANRIVONTECHX (${siteContent.companyLegalName}) · ${siteContent.supportEmail}", 32f, 814f, mutedPaint)

            pdf.finishPage(page)
            val file = File(exportsDir(context), "ANRIVONTECHX_Statement_${fileTimestamp()}.pdf")
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            file
        }
    }

    /**
     * Writes an Excel (.xls SpreadsheetML) file to cache/exports on Dispatchers.IO.
     */
    suspend fun writeExcelFile(
        context: Context,
        fileNamePrefix: String,
        workbookXml: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safePrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(exportsDir(context), "${safePrefix}_${fileTimestamp()}.xls")
            file.writeText(workbookXml, Charsets.UTF_8)
            file
        }
    }

    /**
     * Shares any exported PDF, Excel (.xls), or CSV file using Android's zero-permission FileProvider.
     */
    fun shareExportedFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ANRIVONTECHX Export - ${file.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun currentDateStamp(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun fileTimestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
}
