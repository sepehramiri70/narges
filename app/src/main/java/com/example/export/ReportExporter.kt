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
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.JalaliCalendar
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.ShiftStatus
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Generates a genuine OOXML Excel workbook (.xlsx) with RTL Persian sheet layout,
     * monthly financial summary, and day-by-day attendance/bonus/penalty ledger.
     */
    fun exportExcelAndShare(context: Context, summary: MonthlyPayrollSummary): Result<File> {
        return runCatching {
            val fileName = "gozaresh_hoghoogh_${summary.yearMonth.key}.xlsx"
            val outFile = File(reportsDir(context), fileName)

            val sheetXml = buildWorksheetXml(summary)
            ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                writeZipEntry(zos, "[Content_Types].xml", CONTENT_TYPES_XML)
                writeZipEntry(zos, "_rels/.rels", ROOT_RELS_XML)
                writeZipEntry(zos, "xl/workbook.xml", WORKBOOK_XML)
                writeZipEntry(zos, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
                writeZipEntry(zos, "xl/styles.xml", STYLES_XML)
                writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml)
            }

            shareFile(
                context = context,
                file = outFile,
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                chooserTitle = "اشتراک‌گذاری گزارش اکسل ماهانه"
            )
            outFile
        }
    }

    /**
     * Generates a styled RTL Persian PDF payslip & daily shift table using bundled Vazirmatn font.
     */
    fun exportPdfAndShare(context: Context, summary: MonthlyPayrollSummary): Result<File> {
        return runCatching {
            val fileName = "gozaresh_hoghoogh_${summary.yearMonth.key}.pdf"
            val outFile = File(reportsDir(context), fileName)

            val vazirTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
            val pdf = PdfDocument()

            val pageWidth = 595
            val pageHeight = 842
            val margin = 32f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(vazirTypeface, Typeface.BOLD)
                textSize = 18f
                color = Color.WHITE
                textAlign = Paint.Align.RIGHT
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = vazirTypeface
                textSize = 11f
                color = Color.parseColor("#E0F2F1")
                textAlign = Paint.Align.RIGHT
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(vazirTypeface, Typeface.BOLD)
                textSize = 12f
                color = Color.parseColor("#0D5C63")
                textAlign = Paint.Align.RIGHT
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = vazirTypeface
                textSize = 10f
                color = Color.parseColor("#37474F")
                textAlign = Paint.Align.RIGHT
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(vazirTypeface, Typeface.BOLD)
                textSize = 10.5f
                color = Color.parseColor("#102A2E")
                textAlign = Paint.Align.LEFT
            }
            val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(vazirTypeface, Typeface.BOLD)
                textSize = 8.5f
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
            }
            val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = vazirTypeface
                textSize = 8.2f
                color = Color.parseColor("#1C2B2D")
                textAlign = Paint.Align.CENTER
            }
            val bgTeal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D5C63") }
            val bgCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2F8F8") }
            val bgHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2F1") }
            val bgRowAlt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFA") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CFD8DC")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }

            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            var page = pdf.startPage(pageInfo)
            var canvas: Canvas = page.canvas

            // Header Banner
            val bannerRect = RectF(margin, margin, pageWidth - margin, margin + 78f)
            canvas.drawRoundRect(bannerRect, 14f, 14f, bgTeal)
            canvas.drawText(
                "گزارش ماهانه حقوق و کارکرد پرستار",
                pageWidth - margin - 18f,
                margin + 32f,
                titlePaint
            )
            canvas.drawText(
                "پرستار: ${summary.caregiverName}   |   دوره: ${summary.yearMonth.formatPersianTitle()}",
                pageWidth - margin - 18f,
                margin + 56f,
                subHeaderPaint
            )

            // Summary Box
            var y = margin + 94f
            val summaryRect = RectF(margin, y, pageWidth - margin, y + 132f)
            canvas.drawRoundRect(summaryRect, 12f, 12f, bgCard)
            canvas.drawRoundRect(summaryRect, 12f, 12f, borderPaint)

            val summaryRows = listOf(
                "حقوق پایه ماهانه (شنبه تا پنج‌شنبه - ${JalaliCalendar.toPersianDigits(summary.regularWorkingDaysInMonth.toString())} روز)" to
                    JalaliCalendar.formatMoney(summary.monthlyBaseSalary, summary.currencyUnit),
                "نرخ هر روز عادی / نرخ هر روز جمعه (${JalaliCalendar.toPersianDigits(summary.fridayMultiplier.toString())} برابر)" to
                    "${JalaliCalendar.formatMoney(summary.dailyWage, "")} / ${JalaliCalendar.formatMoney(summary.fridayDailyWage, summary.currencyUnit)}",
                "جمعه‌های کاری (${JalaliCalendar.toPersianDigits(summary.fridayWorkedDays.toString())} روز)" to
                    JalaliCalendar.formatMoney(summary.fridayOvertimePay, summary.currencyUnit, showSign = true),
                "کسر هزینه پرستار جایگزین (${JalaliCalendar.toPersianDigits(summary.leaveWithSubstituteDays.toString())} روز) / غیبت (${JalaliCalendar.toPersianDigits(summary.absentDays.toString())} روز)" to
                    JalaliCalendar.formatMoney(-summary.totalLeaveAndAbsenceDeductions, summary.currencyUnit),
                "جمع پاداش / جمع جریمه" to
                    "${JalaliCalendar.formatMoney(summary.totalBonuses, "", showSign = true)} / ${JalaliCalendar.formatMoney(-summary.totalPenalties, summary.currencyUnit)}"
            )

            var sy = y + 20f
            for ((lbl, vl) in summaryRows) {
                canvas.drawText(lbl, pageWidth - margin - 14f, sy, labelPaint)
                canvas.drawText(vl, margin + 14f, sy, valuePaint)
                sy += 19f
            }

            // Net payable highlight bar
            val netRect = RectF(margin + 10f, y + 102f, pageWidth - margin - 10f, y + 126f)
            canvas.drawRoundRect(netRect, 8f, 8f, bgHighlight)
            val netLabelPaint = Paint(sectionPaint).apply { textSize = 11f }
            val netValuePaint = Paint(valuePaint).apply {
                textSize = 12f
                color = Color.parseColor("#0D5C63")
            }
            canvas.drawText("مبلغ خالص قابل پرداخت:", pageWidth - margin - 20f, y + 118f, netLabelPaint)
            canvas.drawText(
                JalaliCalendar.formatMoney(summary.netPayableSalary, summary.currencyUnit),
                margin + 20f,
                y + 118f,
                netValuePaint
            )

            y += 150f
            canvas.drawText("جزئیات روزانه تقویم شمسی", pageWidth - margin, y, sectionPaint)
            y += 10f

            // Table columns (right-to-left visual order)
            // Cols from right to left: Date | Day | Status | Wage/Deduct | Bonus | Penalty | Note
            val colBounds = floatArrayOf(
                margin,           // Note left (0)
                margin + 125f,    // Penalty left (1)
                margin + 185f,    // Bonus left (2)
                margin + 245f,    // Wage left (3)
                margin + 325f,    // Status left (4)
                margin + 415f,    // Weekday left (5)
                margin + 470f,    // Date left (6)
                pageWidth - margin // Date right (7)
            )
            val headers = listOf("جایگزین / توضیحات", "جریمه", "پاداش", "دستمزد/کسر", "وضعیت", "روز", "تاریخ")

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                val hdrRect = RectF(margin, topY, pageWidth - margin, topY + 22f)
                c.drawRect(hdrRect, bgTeal)
                for (i in headers.indices) {
                    val cx = (colBounds[i] + colBounds[i + 1]) / 2f
                    c.drawText(headers[i], cx, topY + 14.5f, tableHeaderPaint)
                }
                return topY + 22f
            }

            y = drawTableHeader(canvas, y)
            val rowH = 19f

            summary.dailyBreakdowns.forEachIndexed { index, item ->
                if (y + rowH > pageHeight - margin) {
                    pdf.finishPage(page)
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    page = pdf.startPage(pageInfo)
                    canvas = page.canvas
                    y = margin
                    y = drawTableHeader(canvas, y)
                }

                if (index % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + rowH, bgRowAlt)
                }
                canvas.drawLine(margin, y + rowH, pageWidth - margin, y + rowH, borderPaint)

                val wageText = when {
                    item.deduction > 0L -> JalaliCalendar.formatMoney(-item.deduction, "")
                    item.baseOrOvertimePay > 0L -> JalaliCalendar.formatMoney(item.baseOrOvertimePay, "", showSign = true)
                    else -> "۰"
                }
                val statusText = when {
                    item.isFriday && item.status == ShiftStatus.PRESENT -> "جمعه ۱.۵×"
                    item.substituteCost > 0L -> "مرخصی(جایگزین)"
                    else -> item.status.shortLabel
                }
                val noteBase = buildString {
                    if (item.substituteName.isNotBlank()) append(item.substituteName)
                    if (!item.record?.note.isNullOrBlank()) {
                        if (isNotEmpty()) append(" - ")
                        append(item.record!!.note)
                    }
                }
                val noteText = noteBase.take(22)

                val values = listOf(
                    noteText,
                    if (item.penalty > 0L) JalaliCalendar.formatMoney(item.penalty, "") else "—",
                    if (item.bonus > 0L) JalaliCalendar.formatMoney(item.bonus, "") else "—",
                    wageText,
                    statusText,
                    JalaliCalendar.weekdayName(item.date),
                    item.date.formatPersianShort()
                )

                for (i in values.indices) {
                    val cx = (colBounds[i] + colBounds[i + 1]) / 2f
                    canvas.drawText(values[i], cx, y + 13f, cellPaint)
                }
                y += rowH
            }

            pdf.finishPage(page)
            FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
            pdf.close()

            shareFile(
                context = context,
                file = outFile,
                mimeType = "application/pdf",
                chooserTitle = "اشتراک‌گذاری گزارش PDF ماهانه"
            )
            outFile
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun xmlEscape(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun strCell(ref: String, text: String, style: Int = 0): String {
        return """<c r="$ref" t="inlineStr" s="$style"><is><t>${xmlEscape(text)}</t></is></c>"""
    }

    private fun numCell(ref: String, value: Long, style: Int = 3): String {
        return """<c r="$ref" s="$style"><v>$value</v></c>"""
    }

    private fun buildWorksheetXml(summary: MonthlyPayrollSummary): String {
        val rows = StringBuilder()
        var r = 1

        fun addRow(cells: String) {
            rows.append("""<row r="$r">$cells</row>""")
            r++
        }

        // Title & summary block
        addRow(strCell("A$r", "گزارش ماهانه حقوق پرستار - ${summary.caregiverName}", 1))
        addRow(strCell("A$r", "ماه شمسی", 2) + strCell("B$r", summary.yearMonth.formatPersianTitle(), 0))
        addRow(strCell("A$r", "حقوق پایه ماهانه (شنبه تا پنج‌شنبه)", 2) + numCell("B$r", summary.monthlyBaseSalary, 3) + strCell("C$r", summary.currencyUnit, 0))
        addRow(strCell("A$r", "تعداد روزهای عادی ماه", 2) + numCell("B$r", summary.regularWorkingDaysInMonth.toLong(), 3))
        addRow(strCell("A$r", "نرخ روزانه عادی", 2) + numCell("B$r", summary.dailyWage, 3))
        addRow(strCell("A$r", "نرخ جمعه (${summary.fridayMultiplier} برابر)", 2) + numCell("B$r", summary.fridayDailyWage, 3))
        addRow(strCell("A$r", "تعداد جمعه‌های کاری", 2) + numCell("B$r", summary.fridayWorkedDays.toLong(), 3) + numCell("C$r", summary.fridayOvertimePay, 3))
        addRow(strCell("A$r", "کسر هزینه پرستار جایگزین (روز مرخصی)", 2) + numCell("B$r", summary.leaveWithSubstituteDays.toLong(), 3) + numCell("C$r", -summary.substituteDeductions, 3))
        addRow(strCell("A$r", "کسر غیبت بدون جایگزین", 2) + numCell("B$r", summary.absentDays.toLong(), 3) + numCell("C$r", -summary.absenceDeductions, 3))
        addRow(strCell("A$r", "جمع پاداش‌ها", 2) + numCell("B$r", summary.totalBonuses, 3))
        addRow(strCell("A$r", "جمع جریمه‌ها", 2) + numCell("B$r", summary.totalPenalties, 3))
        addRow(strCell("A$r", "خالص قابل پرداخت (${summary.currencyUnit})", 1) + numCell("B$r", summary.netPayableSalary, 1))
        r++ // Blank separator row

        // Daily ledger header
        addRow(
            strCell("A$r", "تاریخ شمسی", 1) +
                strCell("B$r", "روز هفته", 1) +
                strCell("C$r", "نوع روز", 1) +
                strCell("D$r", "وضعیت حضور", 1) +
                strCell("E$r", "دستمزد روز", 1) +
                strCell("F$r", "هزینه پرستار جایگزین", 1) +
                strCell("G$r", "کسر از حقوق", 1) +
                strCell("H$r", "پاداش", 1) +
                strCell("I$r", "جریمه", 1) +
                strCell("J$r", "پرستار جایگزین", 1) +
                strCell("K$r", "توضیحات", 1)
        )

        for (day in summary.dailyBreakdowns) {
            addRow(
                strCell("A$r", day.date.dateKey, 0) +
                    strCell("B$r", JalaliCalendar.weekdayName(day.date), 0) +
                    strCell("C$r", if (day.isFriday) "جمعه (۱.۵×)" else "عادی", 0) +
                    strCell("D$r", day.status.persianLabel, 0) +
                    numCell("E$r", day.baseOrOvertimePay, 3) +
                    numCell("F$r", day.substituteCost, 3) +
                    numCell("G$r", day.deduction, 3) +
                    numCell("H$r", day.bonus, 3) +
                    numCell("I$r", day.penalty, 3) +
                    strCell("J$r", day.substituteName, 0) +
                    strCell("K$r", day.record?.note ?: "", 0)
            )
        }

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews>
    <sheetView workbookViewId="0" rightToLeft="1"/>
  </sheetViews>
  <cols>
    <col min="1" max="1" width="28" customWidth="1"/>
    <col min="2" max="2" width="16" customWidth="1"/>
    <col min="3" max="3" width="16" customWidth="1"/>
    <col min="4" max="4" width="22" customWidth="1"/>
    <col min="5" max="9" width="18" customWidth="1"/>
    <col min="10" max="10" width="20" customWidth="1"/>
    <col min="11" max="11" width="32" customWidth="1"/>
  </cols>
  <sheetData>$rows</sheetData>
</worksheet>"""
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="گزارش حقوق" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FF0D5C63"/><name val="Tahoma"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D5C63"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE0F2F1"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>"""
}
