package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AppMonth
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.FormatUtils
import com.example.domain.WorkerMonthSummary
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    private const val PDF_WIDTH = 842  // A4 Landscape points
    private const val PDF_HEIGHT = 595

    fun generatePdf(
        outputStream: OutputStream,
        month: AppMonth,
        summaries: List<WorkerMonthSummary>,
        settings: AppSettings
    ) {
        val document = PdfDocument()
        val daysInMonth = month.lengthOfMonth()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F3D5E")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9f
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#0F3D5E") }
        val altRowPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.6f
            style = Paint.Style.STROKE
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7f
            textAlign = Paint.Align.CENTER
        }
        val cellLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.5f
            textAlign = Paint.Align.LEFT
        }
        val boldLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val boldCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // ---- Page(s) 1..N: Monthly Attendance Register ----
        val margin = 24f
        val contentWidth = PDF_WIDTH - (margin * 2) // 794pt
        val nameColW = 104f
        val summaryColsW = 28f * 6 // P, H, A, PL, OT, Pay
        val dayColW = (contentWidth - nameColW - summaryColsW) / daysInMonth
        val rowH = 19f
        val headerH = 22f
        val rowsPerPage = 21

        val chunks = if (summaries.isEmpty()) listOf(emptyList()) else summaries.chunked(rowsPerPage)
        var pageNum = 1

        chunks.forEachIndexed { chunkIdx, chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, pageNum++).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawText("LABOUR ATTENDANCE REGISTER — ${month.displayTitle().uppercase()}", margin, 32f, titlePaint)
            canvas.drawText(
                "Workers: ${summaries.size}   |   Legend: P=Present, H=Half Day, A=Absent, PL=Paid Leave, UL=Unpaid Leave, WO=Weekly Off, HD=Holiday",
                margin, 46f, subtitlePaint
            )

            var y = 58f
            // Table Header
            canvas.drawRect(margin, y, margin + contentWidth, y + headerH, headerBgPaint)
            headerTextPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Labourer Name", margin + 4f, y + 14f, headerTextPaint)
            headerTextPaint.textAlign = Paint.Align.CENTER

            var x = margin + nameColW
            for (d in 1..daysInMonth) {
                canvas.drawText(d.toString(), x + dayColW / 2f, y + 14f, headerTextPaint)
                canvas.drawLine(x, y, x, y + headerH, borderPaint)
                x += dayColW
            }
            val sumLabels = listOf("P", "H", "A", "PL/UL", "OT(h)", "Days")
            sumLabels.forEach { label ->
                canvas.drawText(label, x + 14f, y + 14f, headerTextPaint)
                canvas.drawLine(x, y, x, y + headerH, borderPaint)
                x += 28f
            }
            y += headerH

            if (chunk.isEmpty()) {
                canvas.drawText("No labourers added yet.", margin + 8f, y + 18f, cellLeftPaint)
            } else {
                chunk.forEachIndexed { rIdx, s ->
                    if (rIdx % 2 == 1) {
                        canvas.drawRect(margin, y, margin + contentWidth, y + rowH, altRowPaint)
                    }
                    canvas.drawRect(margin, y, margin + contentWidth, y + rowH, borderPaint)

                    val clippedName = if (s.worker.name.length > 20) s.worker.name.take(19) + "…" else s.worker.name
                    canvas.drawText(clippedName, margin + 4f, y + 12.5f, cellLeftPaint)

                    var cx = margin + nameColW
                    for (d in 1..daysInMonth) {
                        val rec = s.dailyRecords[d]
                        if (rec != null) {
                            val code = rec.parsedStatus.code
                            cellPaint.color = statusColorInt(rec.parsedStatus)
                            canvas.drawText(code, cx + dayColW / 2f, y + 11.5f, cellPaint)
                            if (rec.overtimeHours > 0) {
                                val otPaint = Paint(cellPaint).apply {
                                    color = Color.parseColor("#C2410C")
                                    textSize = 5.2f
                                }
                                canvas.drawText("+${FormatUtils.number(rec.overtimeHours)}", cx + dayColW / 2f, y + 17.2f, otPaint)
                            }
                            cellPaint.color = Color.parseColor("#0F172A")
                        }
                        canvas.drawLine(cx, y, cx, y + rowH, borderPaint)
                        cx += dayColW
                    }

                    val vals = listOf(
                        s.fullDays.toString(),
                        s.halfDays.toString(),
                        s.absentDays.toString(),
                        "${s.paidLeaves}/${s.unpaidLeaves}",
                        FormatUtils.number(s.totalOtHours),
                        FormatUtils.number(s.payableDays)
                    )
                    vals.forEach { v ->
                        canvas.drawText(v, cx + 14f, y + 12.5f, cellPaint)
                        canvas.drawLine(cx, y, cx, y + rowH, borderPaint)
                        cx += 28f
                    }
                    y += rowH
                }
            }

            canvas.drawText("Page ${chunkIdx + 1} • Generated by Labour Register (100% Free & Offline)", margin, PDF_HEIGHT - 16f, subtitlePaint)
            document.finishPage(page)
        }

        // ---- Salary & Payment Summary Page(s) ----
        val salaryCols = listOf(
            "Labourer" to 124f,
            "Type / Rate" to 96f,
            "Days" to 42f,
            "Base Wage" to 72f,
            "OT Pay" to 62f,
            "Prev Bal" to 64f,
            "Advances" to 64f,
            "Payable" to 74f,
            "Paid" to 68f,
            "Balance" to 74f,
            "Status" to 54f
        )
        val salaryChunks = if (summaries.isEmpty()) listOf(emptyList()) else summaries.chunked(20)
        salaryChunks.forEachIndexed { sIdx, chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, pageNum++).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawText("SALARY & PAYMENT SUMMARY — ${month.displayTitle().uppercase()}", margin, 32f, titlePaint)
            val totalEarned = summaries.sumOf { it.totalEarnings }
            val totalAdv = summaries.sumOf { it.advanceDeductions }
            val totalPaid = summaries.sumOf { it.salaryPaid }
            val totalBal = summaries.sumOf { it.remainingBalance.coerceAtLeast(0.0) }
            val sym = settings.currencySymbol

            canvas.drawText(
                "Total Earned: ${FormatUtils.currency(totalEarned, sym)}   |   Advances: ${FormatUtils.currency(totalAdv, sym)}   |   Paid: ${FormatUtils.currency(totalPaid, sym)}   |   Pending: ${FormatUtils.currency(totalBal, sym)}",
                margin, 46f, subtitlePaint
            )

            var y = 60f
            drawSalaryHeader(canvas, margin, y, headerH, salaryCols, headerBgPaint, headerTextPaint, borderPaint)
            y += headerH

            chunk.forEachIndexed { idx, s ->
                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, margin + contentWidth, y + rowH, altRowPaint)
                }
                canvas.drawRect(margin, y, margin + contentWidth, y + rowH, borderPaint)
                val rowValues = listOf(
                    if (s.worker.name.length > 22) s.worker.name.take(21) + "…" else s.worker.name,
                    "${s.worker.parsedSalaryType.shortLabel} ${FormatUtils.currency(s.worker.wageAmount, sym)}",
                    FormatUtils.number(s.payableDays),
                    FormatUtils.currency(s.baseEarnings, sym),
                    FormatUtils.currency(s.overtimeEarnings, sym),
                    FormatUtils.currency(s.previousPendingBalance, sym),
                    FormatUtils.currency(s.advanceDeductions, sym),
                    FormatUtils.currency(s.finalPayableSalary, sym),
                    FormatUtils.currency(s.salaryPaid, sym),
                    FormatUtils.currency(s.remainingBalance, sym),
                    s.settlementStatus.label
                )
                var sx = margin
                rowValues.forEachIndexed { cIdx, text ->
                    val w = salaryCols[cIdx].second
                    if (cIdx <= 1) {
                        canvas.drawText(text, sx + 4f, y + 12.5f, cellLeftPaint)
                    } else {
                        canvas.drawText(text, sx + w / 2f, y + 12.5f, cellPaint)
                    }
                    canvas.drawLine(sx, y, sx, y + rowH, borderPaint)
                    sx += w
                }
                y += rowH
            }

            // Grand Total Row on last salary page
            if (sIdx == salaryChunks.lastIndex && summaries.isNotEmpty()) {
                val totBg = Paint().apply { color = Color.parseColor("#E2E8F0") }
                canvas.drawRect(margin, y, margin + contentWidth, y + rowH + 2f, totBg)
                canvas.drawRect(margin, y, margin + contentWidth, y + rowH + 2f, borderPaint)
                val totals = listOf(
                    "TOTAL (${summaries.size} Workers)",
                    "",
                    FormatUtils.number(summaries.sumOf { it.payableDays }),
                    FormatUtils.currency(summaries.sumOf { it.baseEarnings }, sym),
                    FormatUtils.currency(summaries.sumOf { it.overtimeEarnings }, sym),
                    FormatUtils.currency(summaries.sumOf { it.previousPendingBalance }, sym),
                    FormatUtils.currency(summaries.sumOf { it.advanceDeductions }, sym),
                    FormatUtils.currency(summaries.sumOf { it.finalPayableSalary }, sym),
                    FormatUtils.currency(summaries.sumOf { it.salaryPaid }, sym),
                    FormatUtils.currency(summaries.sumOf { it.remainingBalance }, sym),
                    ""
                )
                var sx = margin
                totals.forEachIndexed { cIdx, text ->
                    val w = salaryCols[cIdx].second
                    if (cIdx == 0) canvas.drawText(text, sx + 4f, y + 13.5f, boldLeftPaint)
                    else canvas.drawText(text, sx + w / 2f, y + 13.5f, boldCenterPaint)
                    sx += w
                }
            }

            canvas.drawText("Salary Report • Generated by Labour Register (100% Free & Offline)", margin, PDF_HEIGHT - 16f, subtitlePaint)
            document.finishPage(page)
        }

        document.writeTo(outputStream)
        document.close()
    }

    private fun drawSalaryHeader(
        canvas: Canvas,
        margin: Float,
        y: Float,
        headerH: Float,
        cols: List<Pair<String, Float>>,
        bgPaint: Paint,
        textPaint: Paint,
        borderPaint: Paint
    ) {
        val totalW = cols.sumOf { it.second.toDouble() }.toFloat()
        canvas.drawRect(RectF(margin, y, margin + totalW, y + headerH), bgPaint)
        var x = margin
        cols.forEachIndexed { idx, (label, w) ->
            if (idx <= 1) {
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(label, x + 4f, y + 14f, textPaint)
                textPaint.textAlign = Paint.Align.CENTER
            } else {
                canvas.drawText(label, x + w / 2f, y + 14f, textPaint)
            }
            canvas.drawLine(x, y, x, y + headerH, borderPaint)
            x += w
        }
    }

    private fun statusColorInt(status: AttendanceStatus): Int = when (status) {
        AttendanceStatus.PRESENT -> Color.parseColor("#15803D")
        AttendanceStatus.HALF_DAY -> Color.parseColor("#B45309")
        AttendanceStatus.ABSENT -> Color.parseColor("#B91C1C")
        AttendanceStatus.PAID_LEAVE -> Color.parseColor("#0F766E")
        AttendanceStatus.UNPAID_LEAVE -> Color.parseColor("#7E22CE")
        AttendanceStatus.WEEKLY_OFF -> Color.parseColor("#475569")
        AttendanceStatus.HOLIDAY -> Color.parseColor("#1D4ED8")
    }

    /**
     * Generates a real, multi-sheet OpenXML (.xlsx) Excel workbook without external libraries.
     * Sheet 1: Attendance Register (1..31 + summary columns)
     * Sheet 2: Salary Summary (earnings, overtime, deductions, paid, balance)
     */
    fun generateExcelXlsx(
        outputStream: OutputStream,
        month: AppMonth,
        summaries: List<WorkerMonthSummary>,
        settings: AppSettings
    ) {
        ZipOutputStream(outputStream).use { zip ->
            fun putEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putEntry("[Content_Types].xml", CONTENT_TYPES_XML)
            putEntry("_rels/.rels", ROOT_RELS_XML)
            putEntry("xl/workbook.xml", WORKBOOK_XML)
            putEntry("xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            putEntry("xl/styles.xml", STYLES_XML)
            putEntry("xl/worksheets/sheet1.xml", buildAttendanceSheetXml(month, summaries))
            putEntry("xl/worksheets/sheet2.xml", buildSalarySheetXml(month, summaries, settings))
        }
    }

    private fun buildAttendanceSheetXml(month: AppMonth, summaries: List<WorkerMonthSummary>): String {
        val days = month.lengthOfMonth()
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>""")
        sb.append("""<col min="1" max="1" width="22" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="14" customWidth="1"/>""")
        sb.append("""<col min="3" max="${2 + days}" width="5.5" customWidth="1"/>""")
        sb.append("""<col min="${3 + days}" max="${10 + days}" width="10" customWidth="1"/>""")
        sb.append("</cols><sheetData>")

        // Title Row
        var r = 1
        sb.append(rowXml(r++, listOf(strCell("A1", "Labour Attendance Register — ${month.displayTitle()}", style = 1))))
        r++ // Blank row

        // Header Row
        val headerCells = mutableListOf<String>()
        var c = 1
        headerCells.add(strCell("${colName(c++)}$r", "Labourer Name", style = 2))
        headerCells.add(strCell("${colName(c++)}$r", "Phone", style = 2))
        for (d in 1..days) {
            headerCells.add(numCell("${colName(c++)}$r", d.toDouble(), style = 2))
        }
        listOf("Full Days", "Half Days", "Absent", "Paid Leave", "Unpaid Leave", "WO/Hol", "OT Hours", "Payable Days").forEach {
            headerCells.add(strCell("${colName(c++)}$r", it, style = 2))
        }
        sb.append(rowXml(r++, headerCells))

        // Data rows
        summaries.forEach { s ->
            val cells = mutableListOf<String>()
            var cc = 1
            cells.add(strCell("${colName(cc++)}$r", s.worker.name, style = 0))
            cells.add(strCell("${colName(cc++)}$r", s.worker.phone, style = 0))
            for (d in 1..days) {
                val rec = s.dailyRecords[d]
                val text = when {
                    rec == null -> ""
                    rec.overtimeHours > 0 -> "${rec.parsedStatus.code}+${FormatUtils.number(rec.overtimeHours)}h"
                    else -> rec.parsedStatus.code
                }
                cells.add(strCell("${colName(cc++)}$r", text, style = 3))
            }
            cells.add(numCell("${colName(cc++)}$r", s.fullDays.toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.halfDays.toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.absentDays.toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.paidLeaves.toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.unpaidLeaves.toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", (s.weeklyOffs + s.holidays).toDouble(), style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.totalOtHours, style = 3))
            cells.add(numCell("${colName(cc++)}$r", s.payableDays, style = 4))
            sb.append(rowXml(r++, cells))
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildSalarySheetXml(
        month: AppMonth,
        summaries: List<WorkerMonthSummary>,
        settings: AppSettings
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>""")
        sb.append("""<col min="1" max="1" width="22" customWidth="1"/>""")
        sb.append("""<col min="2" max="3" width="14" customWidth="1"/>""")
        sb.append("""<col min="4" max="13" width="14" customWidth="1"/>""")
        sb.append("</cols><sheetData>")

        var r = 1
        sb.append(rowXml(r++, listOf(strCell("A1", "Salary & Payment Summary — ${month.displayTitle()} (${settings.currencySymbol.trim()})", style = 1))))
        r++

        val headers = listOf(
            "Labourer Name", "Phone", "Salary Type", "Wage Rate",
            "Payable Days", "Base Earnings", "OT Hours", "OT Earnings",
            "Previous Pending", "Advance Deducted", "Final Payable", "Paid Amount", "Remaining Balance", "Status"
        )
        sb.append(rowXml(r, headers.mapIndexed { idx, h -> strCell("${colName(idx + 1)}$r", h, style = 2) }))
        r++

        summaries.forEach { s ->
            val cells = listOf(
                strCell("A$r", s.worker.name, 0),
                strCell("B$r", s.worker.phone, 0),
                strCell("C$r", s.worker.parsedSalaryType.shortLabel, 3),
                numCell("D$r", s.worker.wageAmount, 0),
                numCell("E$r", s.payableDays, 3),
                numCell("F$r", s.baseEarnings, 0),
                numCell("G$r", s.totalOtHours, 3),
                numCell("H$r", s.overtimeEarnings, 0),
                numCell("I$r", s.previousPendingBalance, 0),
                numCell("J$r", s.advanceDeductions, 0),
                numCell("K$r", s.finalPayableSalary, 4),
                numCell("L$r", s.salaryPaid, 0),
                numCell("M$r", s.remainingBalance, 4),
                strCell("N$r", s.settlementStatus.label, 3)
            )
            sb.append(rowXml(r++, cells))
        }

        // Totals row
        if (summaries.isNotEmpty()) {
            val totCells = listOf(
                strCell("A$r", "TOTAL (${summaries.size})", 4),
                strCell("B$r", "", 4),
                strCell("C$r", "", 4),
                strCell("D$r", "", 4),
                numCell("E$r", summaries.sumOf { it.payableDays }, 4),
                numCell("F$r", summaries.sumOf { it.baseEarnings }, 4),
                numCell("G$r", summaries.sumOf { it.totalOtHours }, 4),
                numCell("H$r", summaries.sumOf { it.overtimeEarnings }, 4),
                numCell("I$r", summaries.sumOf { it.previousPendingBalance }, 4),
                numCell("J$r", summaries.sumOf { it.advanceDeductions }, 4),
                numCell("K$r", summaries.sumOf { it.finalPayableSalary }, 4),
                numCell("L$r", summaries.sumOf { it.salaryPaid }, 4),
                numCell("M$r", summaries.sumOf { it.remainingBalance }, 4),
                strCell("N$r", "", 4)
            )
            sb.append(rowXml(r, totCells))
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun rowXml(rowNum: Int, cells: List<String>): String =
        "<row r=\"$rowNum\">${cells.joinToString("")}</row>"

    private fun strCell(ref: String, value: String, style: Int): String =
        """<c r="$ref" t="inlineStr" s="$style"><is><t>${escapeXml(value)}</t></is></c>"""

    private fun numCell(ref: String, value: Double, style: Int): String {
        val clean = if (value.isFinite()) String.format(java.util.Locale.US, "%.2f", value).removeSuffix(".00") else "0"
        return """<c r="$ref" s="$style"><v>$clean</v></c>"""
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun colName(indexOneBased: Int): String {
        var n = indexOneBased
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    fun shareFile(context: Context, fileName: String, mimeType: String, writer: (OutputStream) -> Unit) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { writer(it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Attendance Register" sheetId="1" r:id="rId1"/>
    <sheet name="Salary Summary" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF0F3D5E"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F3D5E"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""
}
