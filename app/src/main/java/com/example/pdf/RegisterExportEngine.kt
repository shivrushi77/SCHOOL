package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.MarathiDateUtils
import com.example.model.BhattaRegister
import com.example.model.JatvarReport
import com.example.model.SchoolProfile
import com.example.model.TeacherRecord
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class XlsxSheet(
    val sheetName: String,
    val bannerTitle: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

object RegisterExportEngine {

    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private val NAVY_HDR = Color.rgb(15, 61, 94)
    private val SUB_HDR = Color.rgb(30, 82, 118)
    private val ACCENT_TEAL = Color.rgb(13, 148, 136)
    private val ROW_ALT = Color.rgb(248, 250, 252)
    private val HIGHLIGHT_BLUE = Color.rgb(224, 242, 254)
    private val TOTAL_BG = Color.rgb(226, 232, 240)
    private val BORDER_GRAY = Color.rgb(148, 163, 184)

    private fun baseTypeface(context: Context): Typeface =
        ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.DEFAULT

    private fun makePaint(
        tf: Typeface,
        size: Float,
        bold: Boolean = false,
        color: Int = Color.BLACK,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (bold) Typeface.create(tf, Typeface.BOLD) else tf
        textSize = size
        this.color = color
        textAlign = align
    }

    private fun fillP(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun strokeP(width: Float = 0.7f, color: Int = BORDER_GRAY) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        this.color = color
    }

    private fun drawCellText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        paint: TextPaint,
        align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER
    ) {
        val availW = (w - 4f).coerceAtLeast(4f).toInt()
        val clean = text.ifBlank { "" }
        if (clean.isEmpty()) return
        val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, availW)
            .setAlignment(align)
            .setLineSpacing(1.0f, 1.0f)
            .setIncludePad(false)
            .build()
        val dy = ((h - layout.height) / 2f).coerceAtLeast(2f)
        canvas.save()
        canvas.clipRect(x + 1f, y + 1f, x + w - 1f, y + h - 1f)
        canvas.translate(x + 2f, y + dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawBannerHeader(
        canvas: Canvas,
        tf: Typeface,
        pageW: Int,
        profile: SchoolProfile,
        sectionTitle: String
    ): Float {
        canvas.drawRect(0f, 0f, pageW.toFloat(), 44f, fillP(NAVY_HDR))
        canvas.drawText(
            profile.schoolName,
            pageW / 2f,
            20f,
            makePaint(tf, 13.5f, bold = true, color = Color.WHITE, align = Paint.Align.CENTER)
        )
        canvas.drawText(
            "केंद्र: ${profile.kendra} | पं.स.: ${profile.taluka} | जि.: ${profile.district} | UDISE: ${profile.udise} — एकत्रित अहवाल",
            pageW / 2f,
            36f,
            makePaint(tf, 8.2f, bold = false, color = Color.rgb(203, 213, 225), align = Paint.Align.CENTER)
        )
        canvas.drawRect(14f, 52f, 19f, 68f, fillP(ACCENT_TEAL))
        canvas.drawText(
            sectionTitle,
            25f,
            64f,
            makePaint(tf, 10.5f, bold = true, color = NAVY_HDR)
        )
        return 74f
    }

    private fun drawFooter(canvas: Canvas, tf: Typeface, pageW: Int, pageH: Int, profile: SchoolProfile) {
        val y = pageH - 18f
        canvas.drawText(
            "दिनांक : ${MarathiDateUtils.todayDDMMYYYY()}    ठिकाण : ${profile.kendra}",
            16f,
            y,
            makePaint(tf, 8.5f, bold = true, color = Color.DKGRAY)
        )
        canvas.drawText(
            "मुख्याध्यापक स्वाक्षरी व शिक्का",
            pageW - 16f,
            y - 10f,
            makePaint(tf, 8.8f, bold = true, color = Color.BLACK, align = Paint.Align.RIGHT)
        )
        canvas.drawText(
            profile.schoolName,
            pageW - 16f,
            y + 2f,
            makePaint(tf, 7.5f, bold = false, color = Color.DKGRAY, align = Paint.Align.RIGHT)
        )
    }

    private fun savePdf(context: Context, doc: PdfDocument, rawName: String): File {
        val dir = FileExportHelper.getPdfCacheDir(context)
        val outFile = File(dir, FileExportHelper.sanitizeFileName(rawName).let {
            if (it.endsWith(".pdf", true)) it else "$it.pdf"
        })
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    // =========================================================================
    // 1. अ नमुना — कार्यरत शिक्षकांची सविस्तर माहिती PDF (a nmuna.pdf layout)
    // =========================================================================
    fun generateTeachersANamunaPdf(
        context: Context,
        profile: SchoolProfile,
        teachers: List<TeacherRecord>
    ): File {
        val tf = baseTypeface(context)
        val doc = PdfDocument()
        val pageW = 842
        val pageH = 595
        val margin = 14f
        val contentW = pageW - margin * 2f

        val headers = listOf(
            "अ.क्र.", "शिक्षकाचे पूर्ण नाव", "हुद्दा", "सध्याच्या\nपदावर रुजू दि.", "मूळ\nपगार",
            "जात", "जन्मतारीख", "खात्यात\nनेमणूक दि.", "पं.स.\nआल्याची दि.", "या शाळेवर\nनेमणूक दि.",
            "यापूर्वीची शाळा व पं.स.", "मूळ गाव व पं.स.", "अंतर", "शैक्षणिक\nपात्रता", "व्यावसायिक\nपात्रता",
            "MS-\nCIT", "अपंग\nप्रकार", "आंतरजिल्हा\nबदली दि.", "मुख्यालय\nराहतात?", "सध्याचा\nवर्ग",
            "गतवर्षीचा वर्ग\nव निकाल", "स्वाक्षरी"
        )
        val ratios = floatArrayOf(
            0.025f, 0.080f, 0.048f, 0.048f, 0.032f,
            0.035f, 0.046f, 0.048f, 0.046f, 0.048f,
            0.072f, 0.058f, 0.026f, 0.048f, 0.044f,
            0.028f, 0.032f, 0.048f, 0.038f, 0.032f,
            0.044f, 0.042f
        )
        val totalRatio = ratios.sum()
        val widths = FloatArray(ratios.size) { (ratios[it] / totalRatio) * contentW }

        val rowsPerPage = 11
        val chunks = teachers.ifEmpty { listOf(TeacherRecord(serialNo = "-", fullName = "नोंद नाही")) }.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIdx, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            var y = drawBannerHeader(canvas, tf, pageW, profile, "कार्यरत शिक्षकांची सविस्तर माहिती अ नमुना")

            // Header row
            val hdrH = 30f
            var cx = margin
            headers.forEachIndexed { i, h ->
                val w = widths[i]
                canvas.drawRect(cx, y, cx + w, y + hdrH, fillP(NAVY_HDR))
                canvas.drawRect(cx, y, cx + w, y + hdrH, strokeP(0.6f, Color.WHITE))
                drawCellText(canvas, h, cx, y, w, hdrH, makePaint(tf, 6.2f, bold = true, color = Color.WHITE))
                cx += w
            }
            y += hdrH

            val rowH = 38f
            chunk.forEachIndexed { rIdx, t ->
                val bg = if (rIdx % 2 == 1) ROW_ALT else Color.WHITE
                val vals = listOf(
                    t.serialNo, t.fullName, t.designation, t.currentPostJoinDate, t.basicPay,
                    t.caste, t.dob, t.deptJoinDate, t.psArrivalDate, t.thisSchoolJoinDate,
                    t.prevSchoolPs, t.nativePlacePs, t.distanceKm, t.eduQualification, t.profQualification,
                    t.msCit, t.disabilityType, t.interDistrictTransferDate, t.staysAtHq, t.currentClass,
                    t.lastYearClassResult, t.signatureNote
                )
                var rx = margin
                vals.forEachIndexed { i, v ->
                    val w = widths[i]
                    canvas.drawRect(rx, y, rx + w, y + rowH, fillP(bg))
                    canvas.drawRect(rx, y, rx + w, y + rowH, strokeP(0.6f))
                    drawCellText(
                        canvas,
                        v.ifBlank { "-" },
                        rx,
                        y,
                        w,
                        rowH,
                        makePaint(tf, if (i == 1) 6.6f else 6.1f, bold = (i == 1))
                    )
                    rx += w
                }
                y += rowH
            }

            drawFooter(canvas, tf, pageW, pageH, profile)
            doc.finishPage(page)
        }

        return savePdf(context, doc, "Teacher_A_Namuna_${MarathiDateUtils.todayIsoDate()}.pdf")
    }

    // =========================================================================
    // 2. उपस्थिती भत्ता रजिस्टर PDF (bhatta.pdf layout)
    // =========================================================================
    fun generateBhattaRegisterPdf(
        context: Context,
        profile: SchoolProfile,
        registers: List<BhattaRegister>
    ): File {
        val tf = baseTypeface(context)
        val doc = PdfDocument()
        val pageW = 842
        val pageH = 595
        val margin = 16f
        val contentW = pageW - margin * 2f

        val ratios = floatArrayOf(0.05f, 0.24f, 0.08f, 0.10f, 0.10f, 0.10f, 0.09f, 0.07f, 0.09f, 0.08f)
        val widths = FloatArray(ratios.size) { ratios[it] * contentW }

        var pageNo = 1
        val targetList = registers.ifEmpty { listOf(BhattaRegister()) }

        targetList.forEach { reg ->
            val maxRowsPerPage = 18
            val rowChunks = reg.rows.ifEmpty { emptyList() }.chunked(maxRowsPerPage).ifEmpty { listOf(emptyList()) }
            var globalIdx = 1

            rowChunks.forEachIndexed { chunkIdx, chunk ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo++).create())
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val secTitle = "उपस्थिती भत्ता रजिस्टर — लेखाशीर्ष : ${reg.accountHead} (${reg.title} | लाभार्थी: ${reg.rows.size} | दर: ₹${String.format(Locale.US, "%.2f", reg.ratePerDay)})"
                var y = drawBannerHeader(canvas, tf, pageW, profile, secTitle)

                val headers = listOf(
                    "अ.क्र.", "विद्यार्थिनीचे पूर्ण नाव", "वर्ग", "जात",
                    reg.month1Label, reg.month2Label, "एकूण दिवस", "दर (₹)", "देय रक्कम (₹)", "पालकांची स्वाक्षरी"
                )
                val hdrH = 24f
                var cx = margin
                headers.forEachIndexed { i, h ->
                    val w = widths[i]
                    canvas.drawRect(cx, y, cx + w, y + hdrH, fillP(NAVY_HDR))
                    canvas.drawRect(cx, y, cx + w, y + hdrH, strokeP(0.7f, Color.WHITE))
                    drawCellText(canvas, h, cx, y, w, hdrH, makePaint(tf, 7.6f, bold = true, color = Color.WHITE))
                    cx += w
                }
                y += hdrH

                val rowH = 22f
                chunk.forEachIndexed { idxInChunk, row ->
                    val bgBase = if (idxInChunk % 2 == 1) ROW_ALT else Color.WHITE
                    val payableStr = "₹${String.format(Locale.US, "%.2f", row.payable(reg.ratePerDay))}"
                    val rateStr = "₹${String.format(Locale.US, "%.2f", reg.ratePerDay)}"
                    val vals = listOf(
                        (globalIdx++).toString(),
                        row.studentName,
                        row.studentClass,
                        row.caste,
                        row.month1Days.toString(),
                        row.month2Days.toString(),
                        row.totalDays.toString(),
                        rateStr,
                        payableStr,
                        row.parentSignature
                    )
                    var rx = margin
                    vals.forEachIndexed { i, v ->
                        val w = widths[i]
                        val cellBg = if (i == 6 || i == 8) HIGHLIGHT_BLUE else bgBase
                        canvas.drawRect(rx, y, rx + w, y + rowH, fillP(cellBg))
                        canvas.drawRect(rx, y, rx + w, y + rowH, strokeP(0.65f))
                        val align = if (i == 1) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
                        drawCellText(
                            canvas,
                            v,
                            rx,
                            y,
                            w,
                            rowH,
                            makePaint(tf, 8.0f, bold = (i == 6 || i == 8)),
                            align = align
                        )
                        rx += w
                    }
                    y += rowH
                }

                // Grand total row on final chunk of this register
                if (chunkIdx == rowChunks.lastIndex) {
                    val totH = 23f
                    val firstSpanW = widths[0] + widths[1] + widths[2] + widths[3]
                    var rx = margin
                    canvas.drawRect(rx, y, rx + firstSpanW, y + totH, fillP(TOTAL_BG))
                    canvas.drawRect(rx, y, rx + firstSpanW, y + totH, strokeP(0.8f))
                    drawCellText(canvas, "एकूण (${reg.accountHeadShort})", rx, y, firstSpanW, totH, makePaint(tf, 8.2f, bold = true))
                    rx += firstSpanW

                    val tailVals = listOf(
                        reg.totalMonth1Days.toString(),
                        reg.totalMonth2Days.toString(),
                        reg.grandTotalDays.toString(),
                        "-",
                        "₹${String.format(Locale.US, "%.2f", reg.grandTotalPayable)}",
                        ""
                    )
                    tailVals.forEachIndexed { idx, tv ->
                        val w = widths[4 + idx]
                        canvas.drawRect(rx, y, rx + w, y + totH, fillP(TOTAL_BG))
                        canvas.drawRect(rx, y, rx + w, y + totH, strokeP(0.8f))
                        drawCellText(canvas, tv, rx, y, w, totH, makePaint(tf, 8.2f, bold = true))
                        rx += w
                    }
                }

                drawFooter(canvas, tf, pageW, pageH, profile)
                doc.finishPage(page)
            }
        }

        val nameSuffix = if (targetList.size == 1) targetList.first().accountHeadShort else "All"
        return savePdf(context, doc, "Bhatta_${nameSuffix}_${MarathiDateUtils.todayIsoDate()}.pdf")
    }

    // =========================================================================
    // 3. जातवार विद्यार्थी संख्या व अल्पसंख्याक अहवाल PDF (jatvar.pdf layout)
    // =========================================================================
    fun generateJatvarPdf(
        context: Context,
        profile: SchoolProfile,
        report: JatvarReport
    ): File {
        val tf = baseTypeface(context)
        val doc = PdfDocument()
        val pageW = 842
        val pageH = 595
        val margin = 18f
        val contentW = pageW - margin * 2f

        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        var y = drawBannerHeader(canvas, tf, pageW, profile, "जातवार विद्यार्थी संख्या तक्ता (${report.academicYear})")

        // 17 columns: अ.क्र., वर्ग, SC(2), ST(2), NT(2), VJ(2), OBC(2), बिगर मागास(2), एकूण पटसंख्या(3)
        val wSr = 0.045f * contentW
        val wCls = 0.065f * contentW
        val wCatSub = 0.055f * contentW // 12 cols * 0.055 = 0.66
        val wTotSub = (1f - 0.045f - 0.065f - 12f * 0.055f) / 3f * contentW // 0.0766 each * 3
        val colWidths = FloatArray(17) { idx ->
            when {
                idx == 0 -> wSr
                idx == 1 -> wCls
                idx in 2..13 -> wCatSub
                else -> wTotSub
            }
        }

        // Merged Top Header (2 rows, 18f each = 36f)
        val topH = 19f
        val subH = 18f
        var cx = margin

        // अ.क्र. & वर्ग spanning 2 rows
        listOf("अ.क्र." to wSr, "वर्ग" to wCls).forEach { (lbl, w) ->
            canvas.drawRect(cx, y, cx + w, y + topH + subH, fillP(NAVY_HDR))
            canvas.drawRect(cx, y, cx + w, y + topH + subH, strokeP(0.7f, Color.WHITE))
            drawCellText(canvas, lbl, cx, y, w, topH + subH, makePaint(tf, 8.2f, bold = true, color = Color.WHITE))
            cx += w
        }

        val groupDefs = listOf(
            "SC" to 2, "ST" to 2, "NT" to 2, "VJ" to 2, "OBC" to 2, "बिगर मागास" to 2, "एकूण पटसंख्या" to 3
        )
        groupDefs.forEach { (gTitle, span) ->
            val gw = if (span == 2) wCatSub * 2f else wTotSub * 3f
            canvas.drawRect(cx, y, cx + gw, y + topH, fillP(NAVY_HDR))
            canvas.drawRect(cx, y, cx + gw, y + topH, strokeP(0.7f, Color.WHITE))
            drawCellText(canvas, gTitle, cx, y, gw, topH, makePaint(tf, 8.2f, bold = true, color = Color.WHITE))

            val subLabels = if (span == 2) listOf("मुले", "मुली") else listOf("मुले", "मुली", "एकूण")
            var scx = cx
            subLabels.forEach { sLbl ->
                val sw = if (span == 2) wCatSub else wTotSub
                canvas.drawRect(scx, y + topH, scx + sw, y + topH + subH, fillP(SUB_HDR))
                canvas.drawRect(scx, y + topH, scx + sw, y + topH + subH, strokeP(0.7f, Color.WHITE))
                drawCellText(canvas, sLbl, scx, y + topH, sw, subH, makePaint(tf, 7.8f, bold = true, color = Color.WHITE))
                scx += sw
            }
            cx += gw
        }
        y += topH + subH

        val rowH = 22f
        val rows = report.casteRows
        rows.forEachIndexed { idx, r ->
            val vals = listOf(
                (idx + 1).toString(), r.className,
                r.scBoys.toString(), r.scGirls.toString(),
                r.stBoys.toString(), r.stGirls.toString(),
                r.ntBoys.toString(), r.ntGirls.toString(),
                r.vjBoys.toString(), r.vjGirls.toString(),
                r.obcBoys.toString(), r.obcGirls.toString(),
                r.openBoys.toString(), r.openGirls.toString(),
                r.totalBoys.toString(), r.totalGirls.toString(), r.grandTotal.toString()
            )
            var rx = margin
            vals.forEachIndexed { cIdx, v ->
                val w = colWidths[cIdx]
                val bg = when {
                    cIdx >= 14 -> HIGHLIGHT_BLUE
                    idx % 2 == 1 -> ROW_ALT
                    else -> Color.WHITE
                }
                canvas.drawRect(rx, y, rx + w, y + rowH, fillP(bg))
                canvas.drawRect(rx, y, rx + w, y + rowH, strokeP(0.7f))
                drawCellText(canvas, v, rx, y, w, rowH, makePaint(tf, 8.2f, bold = (cIdx == 1 || cIdx >= 14)))
                rx += w
            }
            y += rowH
        }

        // Totals Row
        val totRowH = 23f
        val sumCols = listOf(
            rows.sumOf { it.scBoys }, rows.sumOf { it.scGirls },
            rows.sumOf { it.stBoys }, rows.sumOf { it.stGirls },
            rows.sumOf { it.ntBoys }, rows.sumOf { it.ntGirls },
            rows.sumOf { it.vjBoys }, rows.sumOf { it.vjGirls },
            rows.sumOf { it.obcBoys }, rows.sumOf { it.obcGirls },
            rows.sumOf { it.openBoys }, rows.sumOf { it.openGirls },
            rows.sumOf { it.totalBoys }, rows.sumOf { it.totalGirls }, rows.sumOf { it.grandTotal }
        )
        var rx = margin
        val first2W = wSr + wCls
        canvas.drawRect(rx, y, rx + first2W, y + totRowH, fillP(TOTAL_BG))
        canvas.drawRect(rx, y, rx + first2W, y + totRowH, strokeP(0.8f))
        drawCellText(canvas, "एकूण", rx, y, first2W, totRowH, makePaint(tf, 8.6f, bold = true))
        rx += first2W
        sumCols.forEachIndexed { idx, v ->
            val w = colWidths[idx + 2]
            canvas.drawRect(rx, y, rx + w, y + totRowH, fillP(TOTAL_BG))
            canvas.drawRect(rx, y, rx + w, y + totRowH, strokeP(0.8f))
            drawCellText(canvas, v.toString(), rx, y, w, totRowH, makePaint(tf, 8.5f, bold = true))
            rx += w
        }
        y += totRowH + 14f

        // Note text
        if (report.noteText.isNotBlank()) {
            canvas.drawText(report.noteText, margin, y, makePaint(tf, 8.0f, bold = false, color = Color.DKGRAY))
            y += 18f
        }

        // Table 2: अल्पसंख्याक विद्यार्थी स्वतंत्र अहवाल
        canvas.drawRect(margin, y, margin + 5f, y + 15f, fillP(ACCENT_TEAL))
        canvas.drawText("अल्पसंख्याक विद्यार्थी स्वतंत्र अहवाल", margin + 11f, y + 12f, makePaint(tf, 10.5f, bold = true, color = NAVY_HDR))
        y += 22f

        val mRatios = floatArrayOf(0.06f, 0.10f, 0.18f, 0.18f, 0.18f, 0.30f)
        val mWidths = FloatArray(6) { mRatios[it] * contentW }
        val mHeaders = listOf("अ.क्र.", "वर्ग", "अल्पसंख्याक मुले", "अल्पसंख्याक मुली", "एकूण अल्पसंख्याक", "शेरा")

        cx = margin
        mHeaders.forEachIndexed { i, h ->
            val w = mWidths[i]
            canvas.drawRect(cx, y, cx + w, y + 22f, fillP(NAVY_HDR))
            canvas.drawRect(cx, y, cx + w, y + 22f, strokeP(0.7f, Color.WHITE))
            drawCellText(canvas, h, cx, y, w, 22f, makePaint(tf, 8.2f, bold = true, color = Color.WHITE))
            cx += w
        }
        y += 22f

        report.minorityRows.forEachIndexed { idx, mr ->
            val mVals = listOf(
                (idx + 1).toString(), mr.className,
                mr.minorityBoys.toString(), mr.minorityGirls.toString(),
                mr.totalMinority.toString(), mr.remark
            )
            rx = margin
            mVals.forEachIndexed { cIdx, v ->
                val w = mWidths[cIdx]
                val bg = if (cIdx == 4) HIGHLIGHT_BLUE else if (idx % 2 == 1) ROW_ALT else Color.WHITE
                canvas.drawRect(rx, y, rx + w, y + rowH, fillP(bg))
                canvas.drawRect(rx, y, rx + w, y + rowH, strokeP(0.7f))
                drawCellText(canvas, v, rx, y, w, rowH, makePaint(tf, 8.2f, bold = (cIdx == 4)))
                rx += w
            }
            y += rowH
        }

        // Minority total row
        rx = margin
        val mFirst2 = mWidths[0] + mWidths[1]
        canvas.drawRect(rx, y, rx + mFirst2, y + totRowH, fillP(TOTAL_BG))
        canvas.drawRect(rx, y, rx + mFirst2, y + totRowH, strokeP(0.8f))
        drawCellText(canvas, "एकूण अल्पसंख्याक विद्यार्थी", rx, y, mFirst2, totRowH, makePaint(tf, 8.2f, bold = true))
        rx += mFirst2

        val mTotTail = listOf(
            report.minorityRows.sumOf { it.minorityBoys }.toString(),
            report.minorityRows.sumOf { it.minorityGirls }.toString(),
            report.minorityRows.sumOf { it.totalMinority }.toString(),
            ""
        )
        mTotTail.forEachIndexed { idx, tv ->
            val w = mWidths[2 + idx]
            canvas.drawRect(rx, y, rx + w, y + totRowH, fillP(TOTAL_BG))
            canvas.drawRect(rx, y, rx + w, y + totRowH, strokeP(0.8f))
            drawCellText(canvas, tv, rx, y, w, totRowH, makePaint(tf, 8.4f, bold = true))
            rx += w
        }

        drawFooter(canvas, tf, pageW, pageH, profile)
        doc.finishPage(page)

        return savePdf(context, doc, "Jatvar_${report.academicYear}_${MarathiDateUtils.todayIsoDate()}.pdf")
    }

    // =========================================================================
    // 4. REAL EXCEL (.xlsx) WORKBOOK WRITER FOR TEACHERS, BHATTA & JATVAR
    // =========================================================================
    fun buildTeachersXlsx(context: Context, profile: SchoolProfile, teachers: List<TeacherRecord>): File {
        val headers = listOf(
            "अ.क्र.", "शिक्षकाचे पूर्ण नाव", "हुद्दा", "सध्याच्या पदावर रुजू दि.", "मूळ पगार",
            "जात", "जन्मतारीख", "खात्यात नेमणूक दि.", "पं.स. आल्याची दि.", "या शाळेवर नेमणूक दि.",
            "यापूर्वीची शाळा व पं.स.", "मूळ गाव व पं.स.", "अंतर", "शैक्षणिक पात्रता", "व्यावसायिक पात्रता",
            "MS-CIT", "अपंग प्रकार", "आंतरजिल्हा बदली दि.", "मुख्यालय राहतात?", "सध्याचा वर्ग",
            "गतवर्षीचा वर्ग व निकाल", "स्वाक्षरी"
        )
        val rows = teachers.map { t ->
            listOf(
                t.serialNo, t.fullName, t.designation, t.currentPostJoinDate, t.basicPay,
                t.caste, t.dob, t.deptJoinDate, t.psArrivalDate, t.thisSchoolJoinDate,
                t.prevSchoolPs, t.nativePlacePs, t.distanceKm, t.eduQualification, t.profQualification,
                t.msCit, t.disabilityType, t.interDistrictTransferDate, t.staysAtHq, t.currentClass,
                t.lastYearClassResult, t.signatureNote
            )
        }
        return writeXlsxFile(
            context = context,
            fileName = "Shikshak_A_Namuna_${MarathiDateUtils.todayIsoDate()}.xlsx",
            sheets = listOf(
                XlsxSheet(
                    sheetName = "शिक्षक अ नमुना",
                    bannerTitle = "${profile.schoolName} — कार्यरत शिक्षकांची सविस्तर माहिती अ नमुना",
                    headers = headers,
                    rows = rows
                )
            )
        )
    }

    fun buildBhattaXlsx(context: Context, profile: SchoolProfile, registers: List<BhattaRegister>): File {
        val sheets = registers.ifEmpty { listOf(BhattaRegister()) }.mapIndexed { idx, reg ->
            val headers = listOf(
                "अ.क्र.", "विद्यार्थिनीचे पूर्ण नाव", "वर्ग", "जात",
                reg.month1Label, reg.month2Label, "एकूण दिवस", "दर (₹)", "देय रक्कम (₹)", "पालकांची स्वाक्षरी"
            )
            val rows = reg.rows.mapIndexed { rIdx, r ->
                listOf(
                    (rIdx + 1).toString(), r.studentName, r.studentClass, r.caste,
                    r.month1Days.toString(), r.month2Days.toString(), r.totalDays.toString(),
                    String.format(Locale.US, "%.2f", reg.ratePerDay),
                    String.format(Locale.US, "%.2f", r.payable(reg.ratePerDay)),
                    r.parentSignature
                )
            } + listOf(
                listOf(
                    "एकूण", reg.accountHeadShort, "", "",
                    reg.totalMonth1Days.toString(), reg.totalMonth2Days.toString(),
                    reg.grandTotalDays.toString(), "-",
                    String.format(Locale.US, "%.2f", reg.grandTotalPayable), ""
                )
            )
            val cleanSheetName = reg.accountHeadShort.ifBlank { "Sheet${idx + 1}" }
                .replace(Regex("[\\\\/?*\\[\\]:]"), "_")
                .take(28)
            XlsxSheet(
                sheetName = cleanSheetName,
                bannerTitle = "${profile.schoolName} — उपस्थिती भत्ता (${reg.accountHead} | ${reg.title})",
                headers = headers,
                rows = rows
            )
        }
        return writeXlsxFile(
            context = context,
            fileName = "Bhatta_Register_${MarathiDateUtils.todayIsoDate()}.xlsx",
            sheets = sheets
        )
    }

    fun buildJatvarXlsx(context: Context, profile: SchoolProfile, report: JatvarReport): File {
        val casteHeaders = listOf(
            "अ.क्र.", "वर्ग",
            "SC मुले", "SC मुली", "ST मुले", "ST मुली",
            "NT मुले", "NT मुली", "VJ मुले", "VJ मुली",
            "OBC मुले", "OBC मुली", "बिगर मागास मुले", "बिगर मागास मुली",
            "एकूण मुले", "एकूण मुली", "एकूण पटसंख्या"
        )
        val casteRows = report.casteRows.mapIndexed { idx, r ->
            listOf(
                (idx + 1).toString(), r.className,
                r.scBoys.toString(), r.scGirls.toString(),
                r.stBoys.toString(), r.stGirls.toString(),
                r.ntBoys.toString(), r.ntGirls.toString(),
                r.vjBoys.toString(), r.vjGirls.toString(),
                r.obcBoys.toString(), r.obcGirls.toString(),
                r.openBoys.toString(), r.openGirls.toString(),
                r.totalBoys.toString(), r.totalGirls.toString(), r.grandTotal.toString()
            )
        } + listOf(
            listOf(
                "एकूण", "",
                report.casteRows.sumOf { it.scBoys }.toString(), report.casteRows.sumOf { it.scGirls }.toString(),
                report.casteRows.sumOf { it.stBoys }.toString(), report.casteRows.sumOf { it.stGirls }.toString(),
                report.casteRows.sumOf { it.ntBoys }.toString(), report.casteRows.sumOf { it.ntGirls }.toString(),
                report.casteRows.sumOf { it.vjBoys }.toString(), report.casteRows.sumOf { it.vjGirls }.toString(),
                report.casteRows.sumOf { it.obcBoys }.toString(), report.casteRows.sumOf { it.obcGirls }.toString(),
                report.casteRows.sumOf { it.openBoys }.toString(), report.casteRows.sumOf { it.openGirls }.toString(),
                report.casteRows.sumOf { it.totalBoys }.toString(), report.casteRows.sumOf { it.totalGirls }.toString(),
                report.casteRows.sumOf { it.grandTotal }.toString()
            )
        )

        val minHeaders = listOf("अ.क्र.", "वर्ग", "अल्पसंख्याक मुले", "अल्पसंख्याक मुली", "एकूण अल्पसंख्याक", "शेरा")
        val minRows = report.minorityRows.mapIndexed { idx, mr ->
            listOf(
                (idx + 1).toString(), mr.className,
                mr.minorityBoys.toString(), mr.minorityGirls.toString(),
                mr.totalMinority.toString(), mr.remark
            )
        } + listOf(
            listOf(
                "एकूण", "",
                report.minorityRows.sumOf { it.minorityBoys }.toString(),
                report.minorityRows.sumOf { it.minorityGirls }.toString(),
                report.minorityRows.sumOf { it.totalMinority }.toString(),
                ""
            )
        )

        return writeXlsxFile(
            context = context,
            fileName = "Jatvar_Ahaval_${MarathiDateUtils.todayIsoDate()}.xlsx",
            sheets = listOf(
                XlsxSheet(
                    sheetName = "जातवार पटसंख्या",
                    bannerTitle = "${profile.schoolName} — जातवार विद्यार्थी संख्या तक्ता (${report.academicYear})",
                    headers = casteHeaders,
                    rows = casteRows
                ),
                XlsxSheet(
                    sheetName = "अल्पसंख्याक अहवाल",
                    bannerTitle = "${profile.schoolName} — अल्पसंख्याक विद्यार्थी स्वतंत्र अहवाल (${report.academicYear})",
                    headers = minHeaders,
                    rows = minRows
                )
            )
        )
    }

    fun writeXlsxFile(
        context: Context,
        fileName: String,
        sheets: List<XlsxSheet>
    ): File {
        val dir = FileExportHelper.getBackupCacheDir(context)
        val outFile = File(dir, FileExportHelper.sanitizeFileName(fileName).let {
            if (it.endsWith(".xlsx", true)) it else "$it.xlsx"
        })

        fun xmlEsc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        fun colRef(zeroIdx: Int): String {
            var n = zeroIdx + 1
            val sb = StringBuilder()
            while (n > 0) {
                val rem = (n - 1) % 26
                sb.append(('A'.code + rem).toChar())
                n = (n - 1) / 26
            }
            return sb.reverse().toString()
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            fun addEntry(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/contenttypes">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )

            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            val sheetTags = sheets.mapIndexed { i, sh ->
                """    <sheet name="${xmlEsc(sh.sheetName.take(30))}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetTags
  </sheets>
</workbook>"""
            )

            val relTags = sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            } + """
  <Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>"""
            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$relTags
</Relationships>"""
            )

            addEntry(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Noto Sans Devanagari"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Noto Sans Devanagari"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F3D5E"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left style="thin"/><right style="thin"/><top style="thin"/><bottom style="thin"/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
  </cellXfs>
</styleSheet>"""
            )

            sheets.forEachIndexed { idx, sheet ->
                val sb = StringBuilder()
                sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
                sb.append("""<sheetData>""")
                // Row 1: Banner title
                sb.append("""<row r="1"><c r="A1" s="1" t="inlineStr"><is><t>${xmlEsc(sheet.bannerTitle)}</t></is></c></row>""")
                // Row 2: Column headers
                sb.append("""<row r="2">""")
                sheet.headers.forEachIndexed { cIdx, h ->
                    val ref = "${colRef(cIdx)}2"
                    sb.append("""<c r="$ref" s="1" t="inlineStr"><is><t>${xmlEsc(h)}</t></is></c>""")
                }
                sb.append("""</row>""")
                // Data rows
                sheet.rows.forEachIndexed { rIdx, rowVals ->
                    val rowNum = rIdx + 3
                    sb.append("""<row r="$rowNum">""")
                    rowVals.forEachIndexed { cIdx, cellVal ->
                        val ref = "${colRef(cIdx)}$rowNum"
                        val trimmedVal = cellVal.trim()
                        val num = trimmedVal.toDoubleOrNull()
                        if (num != null && (trimmedVal == "0" || !trimmedVal.startsWith("0")) && trimmedVal.length <= 10 && !trimmedVal.contains(".00") && trimmedVal.all { it.isDigit() || it == '.' }) {
                            sb.append("""<c r="$ref" s="0"><v>$trimmedVal</v></c>""")
                        } else {
                            sb.append("""<c r="$ref" s="0" t="inlineStr"><is><t>${xmlEsc(cellVal)}</t></is></c>""")
                        }
                    }
                    sb.append("""</row>""")
                }
                sb.append("""</sheetData></worksheet>""")
                addEntry("xl/worksheets/sheet${idx + 1}.xml", sb.toString())
            }
        }

        return outFile
    }
}
