package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.MarathiDateUtils
import com.example.model.CustomReportTemplate
import com.example.model.POSHAN_ITEMS
import com.example.model.PoshanConfig
import com.example.model.PoshanDayEntry
import com.example.model.PoshanMonthData
import com.example.model.PoshanMonthSummary
import com.example.model.SavedApplication
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class PdfGenerator(private val context: Context) {

    private val baseTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.DEFAULT
    }

    private val boldTypeface: Typeface by lazy {
        Typeface.create(baseTypeface, Typeface.BOLD)
    }

    private fun makePaint(
        size: Float = 11f,
        bold: Boolean = false,
        color: Int = Color.BLACK,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (bold) boldTypeface else baseTypeface
        textSize = size
        this.color = color
        textAlign = align
    }

    private fun strokePaint(width: Float = 1.1f, color: Int = Color.BLACK, dashed: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            this.color = color
            if (dashed) {
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }
        }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun drawStaticText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        if (maxWidth <= 4f) return 0f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt())
            .setAlignment(alignment)
            .setLineSpacing(1.5f, 1.0f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun writePdfToCache(doc: PdfDocument, fileName: String): File {
        val dir = FileExportHelper.getPdfCacheDir(context)
        val outFile = File(dir, FileExportHelper.sanitizeFileName(fileName).let {
            if (it.endsWith(".pdf", true)) it else "$it.pdf"
        })
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()
        return outFile
    }

    private fun decodeBase64Photo(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val pure = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    // =========================================================================
    // 1. शाळा सोडल्याचे प्रमाणपत्र (LEAVING CERTIFICATE - A4 Portrait)
    // =========================================================================
    fun generateLeavingCertificatePdf(profile: SchoolProfile, student: StudentRecord): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)
        val borderP = strokePaint(1.2f)
        // Outer sheet rectangle
        canvas.drawRect(26f, 24f, 569f, 816f, borderP)

        val pHdrBold = makePaint(13f, bold = true)
        val pSubBold = makePaint(10.5f, bold = true)
        val pLabel = makePaint(10.5f, bold = false)
        val pVal = makePaint(10.8f, bold = true)
        val pSmallBold = makePaint(9.2f, bold = true)

        // Header school details
        canvas.drawText("शाळेचे नाव : ${profile.schoolName}", 40f, 44f, pHdrBold)
        canvas.drawText("पं.स. ${profile.taluka}", 40f, 64f, pSubBold)
        canvas.drawText("जि.प. ${profile.district}", 420f, 64f, pSubBold)
        canvas.drawText("शाळेचा यु.डायस नं. ${profile.udise}", 40f, 82f, pSubBold)
        canvas.drawText("फोन ${profile.phone}", 420f, 82f, pSubBold)
        canvas.drawText("ई-मेल ${profile.email}", 40f, 100f, pSubBold)

        canvas.drawLine(26f, 112f, 569f, 112f, borderP)

        // Title Row: अनु.क्र. + Pill Title + जनरल रजि.नं.
        canvas.drawText("अनु.क्र. ${student.serialNo}", 40f, 140f, pSubBold)
        val pillRect = RectF(182f, 121f, 412f, 150f)
        canvas.drawRoundRect(pillRect, 14f, 14f, strokePaint(1.5f))
        canvas.drawText("शाळा सोडल्याचे प्रमाणपत्र", 297f, 140f, makePaint(13f, bold = true, align = Paint.Align.CENTER))
        canvas.drawText("जनरल रजि.नं. ${student.regNo}", 426f, 140f, pSubBold)

        // 1) PEN ID (11 digit boxes)
        var y = 178f
        canvas.drawText("१) पेन आय डी", 40f, y, pLabel)
        val penChars = student.penId.filter { it.isDigit() }.padEnd(11, ' ')
        val boxStartX = 185f
        val boxW = 20f
        val boxH = 22f
        for (i in 0 until 11) {
            val rx = boxStartX + i * boxW
            canvas.drawRect(rx, y - 16f, rx + boxW, y - 16f + boxH, strokePaint(1.1f))
            val ch = penChars[i]
            if (ch != ' ') {
                canvas.drawText(ch.toString(), rx + boxW / 2f, y - 1f, makePaint(11f, bold = true, align = Paint.Align.CENTER))
            }
        }

        // 2) Aadhaar (12 digit boxes)
        y += 32f
        canvas.drawText("२) आधार कार्ड नं.", 40f, y, pLabel)
        val aadhaarChars = student.aadhaar.filter { it.isDigit() }.padEnd(12, ' ')
        for (i in 0 until 12) {
            val rx = boxStartX + i * boxW
            canvas.drawRect(rx, y - 16f, rx + boxW, y - 16f + boxH, strokePaint(1.1f))
            val ch = aadhaarChars[i]
            if (ch != ' ') {
                canvas.drawText(ch.toString(), rx + boxW / 2f, y - 1f, makePaint(11f, bold = true, align = Paint.Align.CENTER))
            }
        }

        // Items 3 to 19
        fun drawField(label: String, value: String, x: Float, yPos: Float, maxValueX: Float = 555f) {
            canvas.drawText(label, x, yPos, pLabel)
            val lw = pLabel.measureText(label)
            val valX = x + lw + 8f
            val avail = (maxValueX - valX).coerceAtLeast(60f)
            drawStaticText(canvas, value, valX, yPos - 11f, avail, pVal)
        }

        y += 32f
        drawField("३) विद्यार्थ्याचे संपूर्ण नाव", student.studentName, 40f, y)

        y += 26f
        drawField("४) आईचे नाव", student.motherName, 40f, y, 220f)
        drawField("५) राष्ट्रीयत्व -", student.nationality, 225f, y, 390f)
        drawField("६) मातृभाषा", student.motherTongue, 400f, y, 558f)

        y += 26f
        drawField("७) धर्म", student.religion, 40f, y, 200f)
        drawField("८) जात", student.caste, 225f, y, 385f)
        drawField("९) पोटजात", student.subCaste, 400f, y, 558f)

        y += 26f
        drawField("१०) जन्मस्थळ", student.birthPlace, 40f, y, 250f)
        drawField("ता.", student.birthTaluka, 260f, y, 400f)
        drawField("जि.", student.birthDistrict, 410f, y, 558f)

        y += 28f
        drawField("११) इ.सनाप्रमाणे जन्मदिनांक", student.dobFormatted, 40f, y, 555f)
        y += 22f
        drawField("      जन्मदिनांक अक्षरी", student.dobWords, 40f, y, 555f)

        y += 28f
        drawField("१२) यापूर्वीची शाळा", student.prevSchool, 40f, y, 395f)
        drawField("इयत्ता", student.prevClass, 405f, y, 558f)

        y += 26f
        drawField("१३) या शाळेत प्रवेश घेतल्याचा दिनांक", student.admDate, 40f, y, 395f)
        drawField("इयत्ता", student.admClass, 405f, y, 558f)

        y += 26f
        drawField("१४) अभ्यासातील प्रगती", student.progress, 40f, y, 310f)
        drawField("१५) वर्तणुक", student.conduct, 325f, y, 558f)

        y += 26f
        drawField("१६) शाळा सोडण्याचा दिनांक", student.leaveDate, 40f, y, 555f)

        y += 26f
        val lbl17 = "१७) कोणत्या इयत्तेत शिकत होता व केव्हापासून (अक्षरी व अंकी)"
        canvas.drawText(lbl17, 40f, y, pLabel)
        val w17 = pLabel.measureText(lbl17)
        val h17 = if (40f + w17 + 160f < 560f) {
            drawStaticText(canvas, student.studyingSince, 40f + w17 + 8f, y - 11f, 558f - (40f + w17 + 8f), pVal)
        } else {
            y += 18f
            drawStaticText(canvas, student.studyingSince, 60f, y - 11f, 495f, pVal)
        }
        if (h17 > 18f) y += (h17 - 15f)

        y += 26f
        drawField("१८) शाळा सोडण्याचे कारण", student.leaveReason, 40f, y, 555f)

        y += 26f
        drawField("१९) शेरा", student.remark, 40f, y, 555f)

        // Boxed attestation note
        y += 28f
        val boxTop = y.coerceAtLeast(570f)
        canvas.drawRect(110f, boxTop, 485f, boxTop + 34f, strokePaint(1.1f))
        canvas.drawText(
            "दाखला देण्यात येतो की, वरील माहिती जनरल रजिस्टर नं.१ प्रमाणे आहे.",
            297.5f,
            boxTop + 21f,
            makePaint(10.5f, bold = true, align = Paint.Align.CENTER)
        )

        // Issue date
        val dateY = boxTop + 62f
        canvas.drawText("दिनांक -  ${student.issueDate}", 40f, dateY, pLabel)

        // Signatures
        val sigY = 740f
        canvas.drawText("वर्गशिक्षक स्वाक्षरी", 48f, sigY, pSubBold)
        canvas.drawText("मु.अ.स्वाक्षरी व शिक्का", 435f, sigY, pSubBold)

        // Bottom line & warning note
        canvas.drawLine(26f, 760f, 569f, 760f, borderP)
        canvas.drawText(
            "टिप :- शाळा सोडल्याचे प्रमाणपत्रामध्ये अनाधिकृतरीत्या बदल केल्यास संबंधितावर कायदेशीर कारवाई करण्यात येईल.",
            297.5f,
            780f,
            makePaint(9.2f, bold = true, align = Paint.Align.CENTER)
        )

        doc.finishPage(page)
        val fileName = "LC_${student.regNo}_${student.studentName}.pdf"
        return writePdfToCache(doc, fileName)
    }

    // =========================================================================
    // 2. बोनाफाईड / जात व जन्मतारीख प्रमाणपत्र (BONAFIDE - A4 Portrait)
    // =========================================================================
    fun generateBonafidePdf(profile: SchoolProfile, student: StudentRecord): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)
        canvas.drawRoundRect(RectF(28f, 28f, 567f, 814f), 22f, 22f, strokePaint(1.5f))

        // Top left pill "बोनाफाईड"
        canvas.drawRoundRect(RectF(56f, 52f, 146f, 80f), 14f, 14f, strokePaint(1.3f))
        canvas.drawText("बोनाफाईड", 101f, 70f, makePaint(12f, bold = true, align = Paint.Align.CENTER))
        canvas.drawText("दा.खा.क्रमांक : ${student.regNo}", 56f, 112f, makePaint(12f, bold = true))

        // Top right photo box
        val photoBox = RectF(445f, 52f, 536f, 165f)
        canvas.drawRoundRect(photoBox, 10f, 10f, strokePaint(1.1f))
        val bmp = decodeBase64Photo(student.photoBase64)
        if (bmp != null) {
            val inner = RectF(photoBox.left + 4f, photoBox.top + 4f, photoBox.right - 4f, photoBox.bottom - 4f)
            canvas.drawBitmap(bmp, null, inner, null)
        } else {
            canvas.drawText("विद्यार्थ्याचा", 490.5f, 104f, makePaint(10f, color = Color.DKGRAY, align = Paint.Align.CENTER))
            canvas.drawText("फोटो", 490.5f, 120f, makePaint(10f, color = Color.DKGRAY, align = Paint.Align.CENTER))
        }

        // Centered pill title "जात व जन्मतारीख प्रमाणपत्र"
        val titlePill = RectF(182f, 184f, 412f, 218f)
        canvas.drawRoundRect(titlePill, 16f, 16f, strokePaint(1.4f))
        canvas.drawText("जात व जन्मतारीख प्रमाणपत्र", 297f, 206f, makePaint(13f, bold = true, align = Paint.Align.CENTER))

        val pBody = makePaint(12f, bold = false)
        val pBodyBold = makePaint(12.2f, bold = true)
        var y = 264f

        canvas.drawText("प्रमाणपत्र देण्यात येते की, कु.", 56f, y, pBody)
        val nameX = 56f + pBody.measureText("प्रमाणपत्र देण्यात येते की, कु. ")
        canvas.drawText(student.studentName, nameX, y, pBodyBold)
        val nameW = pBodyBold.measureText(student.studentName).coerceAtLeast(180f)
        canvas.drawLine(nameX - 4f, y + 4f, nameX + nameW + 10f, y + 4f, strokePaint(0.9f))

        y += 38f
        val line2H = drawStaticText(
            canvas,
            "${profile.schoolName} हा / ही या शाळेचा विद्यार्थी असून",
            56f,
            y - 12f,
            482f,
            pBodyBold
        )

        y += line2H + 22f
        canvas.drawText("येथे सन  ${student.academicYear}  ह्या वर्षात वर्ग  ${student.currentClass}  मध्ये शिकत आहे / होता.", 56f, y, pBodyBold)

        val casteText = if (student.subCaste.isNotBlank()) "${student.caste} (${student.subCaste})" else student.caste
        y += 38f
        canvas.drawText("शाळेच्या दाखल खारीज रजिस्टर नुसार त्याची जात  $casteText", 56f, y, pBodyBold)

        y += 38f
        canvas.drawText("ही असून जन्मतारीख (अंकी)  ${student.dobFormatted}", 56f, y, pBodyBold)

        y += 38f
        drawStaticText(canvas, "अक्षरी  ${student.dobWords}", 56f, y - 12f, 482f, pBodyBold)

        y += 42f
        canvas.drawText("आहे. करिता हे प्रमाणपत्र देण्यात येत आहे.", 56f, y, pBodyBold)

        // Footer
        canvas.drawText("स्थळ :  ${student.issuePlace}", 56f, 680f, makePaint(11.5f, bold = true))
        canvas.drawText("दिनांक :  ${student.issueDate}", 56f, 704f, makePaint(11.5f, bold = true))
        canvas.drawText("मुख्याध्यापक", 498f, 760f, makePaint(12f, bold = true, align = Paint.Align.RIGHT))

        doc.finishPage(page)
        val fileName = "Bonafide_${student.regNo}_${student.studentName}.pdf"
        return writePdfToCache(doc, fileName)
    }

    // =========================================================================
    // 3. प्रवेश निर्गम उतारा (PRAVESH NIRGAM EXTRACT - A4 Landscape)
    // =========================================================================
    fun generatePraveshNirgamPdf(profile: SchoolProfile, students: List<StudentRecord>): File {
        val doc = PdfDocument()
        val list = students.ifEmpty { return writePdfToCache(doc, "Nirgam_Empty.pdf") }

        val colWidths = floatArrayOf(38f, 70f, 68f, 74f, 46f, 60f, 52f, 34f, 52f, 34f, 44f, 44f, 64f, 102f)
        // Total = 782f (margins 30f..812f on 842f Landscape)
        val headers = listOf(
            "र.नं.", "विद्यार्थ्यांचे पूर्ण नाव", "वडिलांचे व आईचे नाव", "जन्म तारीख आकड्यात व अक्षरी",
            "जन्मस्थळ", "धर्म किंवा जात पोटजात", "शाळेत दाखल झाल्याची तारीख", "वर्ग",
            "शाळेतून काढण्याची तारीख", "वर्ग", "प्रगती", "वर्तणूक", "शाळा सोडण्याचे कारण", "शेरा"
        )

        val pHdr = makePaint(8.5f, bold = true, align = Paint.Align.CENTER)
        val pCell = makePaint(8.5f, bold = false, align = Paint.Align.CENTER)
        val pCellBold = makePaint(8.8f, bold = true, align = Paint.Align.CENTER)

        val rowsPerPage = 7
        val chunks = list.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIdx, chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, pageIdx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            // Outer light border
            canvas.drawRoundRect(RectF(20f, 20f, 822f, 575f), 14f, 14f, strokePaint(1.0f, Color.LTGRAY))

            // Dashed pill title
            canvas.drawRoundRect(RectF(330f, 32f, 512f, 66f), 14f, 14f, strokePaint(1.3f, Color.BLACK, dashed = true))
            canvas.drawText("प्रवेश निर्गम उतारा", 421f, 53f, makePaint(13f, bold = true, align = Paint.Align.CENTER))

            // Header line
            canvas.drawText("शाळेचे नाव : ${profile.schoolName}", 32f, 90f, makePaint(10.5f, bold = true))
            canvas.drawText("ता. ${profile.taluka}", 515f, 90f, makePaint(10.5f, bold = true))
            canvas.drawText("जि. ${profile.district}", 730f, 90f, makePaint(10.5f, bold = true))

            // Table Header
            var x = 30f
            val tblTop = 104f
            val hdrH = 44f
            headers.forEachIndexed { idx, hText ->
                val w = colWidths[idx]
                canvas.drawRect(x, tblTop, x + w, tblTop + hdrH, strokePaint(1.1f))
                drawStaticText(canvas, hText, x + 2f, tblTop + 4f, w - 4f, makePaint(8.0f, bold = true), Layout.Alignment.ALIGN_CENTER)
                x += w
            }

            // Table Rows
            var y = tblTop + hdrH
            chunk.forEach { s ->
                val rowVals = listOf(
                    s.regNo,
                    s.studentName,
                    "${s.fatherName} /\n${s.motherName}",
                    "${s.dobFormatted}\n${s.dobWords}",
                    s.birthPlace,
                    listOf(s.religion, s.caste, s.subCaste).filter { it.isNotBlank() }.joinToString(" - "),
                    s.admDate,
                    s.admClass,
                    s.leaveDate,
                    s.currentClass,
                    s.progress,
                    s.conduct,
                    s.leaveReason,
                    s.remark
                )
                val rowH = 52f
                var cx = 30f
                rowVals.forEachIndexed { cIdx, v ->
                    val w = colWidths[cIdx]
                    canvas.drawRect(cx, y, cx + w, y + rowH, strokePaint(1.0f))
                    val tp = if (cIdx <= 1) makePaint(8.3f, bold = true) else makePaint(8.0f, bold = false)
                    drawStaticText(canvas, v, cx + 2f, y + 4f, w - 4f, tp, Layout.Alignment.ALIGN_CENTER)
                    cx += w
                }
                y += rowH
            }

            val refStudent = chunk.first()
            val footerTop = (y + 22f).coerceAtMost(500f)
            canvas.drawText("दिनांक :-  ${refStudent.issueDate}", 36f, footerTop, makePaint(10.5f, bold = true))
            canvas.drawText("ठिकाण :-  ${refStudent.issuePlace}", 36f, footerTop + 20f, makePaint(10.5f, bold = true))
            canvas.drawText("मुख्याध्यापकाची स्वाक्षरी", 790f, 545f, makePaint(11f, bold = true, align = Paint.Align.RIGHT))

            doc.finishPage(page)
        }

        val label = if (list.size == 1) "${list.first().regNo}_${list.first().studentName}" else "${list.size}_विद्यार्थी"
        return writePdfToCache(doc, "Pravesh_Nirgam_$label.pdf")
    }

    // =========================================================================
    // 4. PM POSHAN OFFICIAL A4 REPORTS (r1, r2, r3, r4)
    // =========================================================================
    fun generatePoshanReportPdf(
        reportType: String,
        orientation: String,
        profile: SchoolProfile,
        classGroup: String,
        year: Int,
        monthZeroBased: Int,
        monthData: PoshanMonthData,
        summary: PoshanMonthSummary,
        config: PoshanConfig,
        monthData1to5: PoshanMonthData,
        summary1to5: PoshanMonthSummary,
        monthData6to8: PoshanMonthData,
        summary6to8: PoshanMonthSummary,
        dayUsageCalculator: (PoshanDayEntry, String) -> Pair<Map<String, Double>, Double>
    ): File {
        val doc = PdfDocument()
        val isLand = orientation == "landscape"
        val pageW = if (isLand) 842 else 595
        val pageH = if (isLand) 595 else 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val margin = 22f
        val contentW = pageW - margin * 2
        val mTitle = "${MarathiDateUtils.MONTHS_MR[monthZeroBased]} $year"
        val cgTitle = if (classGroup == "1to5") "इ. १ ली ते ५ वी" else "इ. ६ वी ते ८ वी"
        val rate = if (classGroup == "1to5") profile.rate1to5 else profile.rate6to8

        fun drawTblRow(yTop: Float, rowH: Float, widths: FloatArray, cells: List<String>, bold: Boolean = false, bgColor: Int? = null, fontSize: Float = 7.2f) {
            var cx = margin
            cells.forEachIndexed { idx, txt ->
                val w = widths[idx]
                if (bgColor != null) {
                    canvas.drawRect(cx, yTop, cx + w, yTop + rowH, fillPaint(bgColor))
                }
                canvas.drawRect(cx, yTop, cx + w, yTop + rowH, strokePaint(0.7f))
                val tp = makePaint(fontSize, bold = bold)
                drawStaticText(canvas, txt, cx + 1.5f, yTop + 1.5f, w - 3f, tp, Layout.Alignment.ALIGN_CENTER)
                cx += w
            }
        }

        val sortedDays = monthData.days.values.sortedBy { it.day }

        when (reportType) {
            "r1" -> {
                canvas.drawText("प्रधानमंत्री पोषणशक्ती निर्माण योजना ($cgTitle)", pageW / 2f, 34f, makePaint(11.5f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("शाळा स्तरावर ठेवण्याची दैनंदिन खर्च नोंदवही भाग-१ (तांदळाचे हिशोब)", pageW / 2f, 48f, makePaint(9.5f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("शाळा: ${profile.schoolName} (${profile.udise}) | केंद्र: ${profile.kendra} | महिना: $mTitle (तांदूळ kg)", pageW / 2f, 62f, makePaint(8.0f, bold = true, align = Paint.Align.CENTER))

                val ratios = floatArrayOf(0.06f, 0.10f, 0.08f, 0.11f, 0.10f, 0.11f, 0.10f, 0.11f, 0.11f, 0.12f)
                val widths = FloatArray(ratios.size) { ratios[it] * contentW }
                val hdrs = listOf("दिनांक", "वार", "पटसंख्या", "मागील शिल्लक", "चालू प्राप्त", "एकूण तांदूळ", "ताट संख्या", "शिजवला तांदूळ", "अखेर शिल्लक", "स्वाक्षरी")
                var y = 70f
                val hdrH = 22f
                drawTblRow(y, hdrH, widths, hdrs, bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 7.4f)
                y += hdrH

                val availableRowSpace = (pageH - 70f - y)
                val rowCount = (sortedDays.size + 1).coerceAtLeast(1)
                val rH = (availableRowSpace / rowCount).coerceIn(11f, 18f)
                val fSize = if (rH < 13f) 6.5f else 7.2f

                val rOp = monthData.stock["rice"]?.opening ?: 0.0
                val rRec = monthData.stock["rice"]?.received ?: 0.0
                var bal = rOp + rRec

                sortedDays.forEach { d ->
                    val dowStr = MarathiDateUtils.DAYS_MR.getOrElse(d.dow) { "" }
                    val cells = when {
                        d.dow == 0 -> listOf(d.day.toString(), dowStr, if (d.savedFlag) d.pat.toString() else "", "", "", "", "रविवार", "सुट्टी", "", "")
                        d.savedFlag && d.type != "working" -> listOf(d.day.toString(), dowStr, d.pat.toString(), "", "", "", if (d.type == "govt_holiday") "शासकीय" else "इतर", "सुट्टी", "", "")
                        d.savedFlag && d.type == "working" && d.beneficiaries > 0 -> {
                            val (mats, _) = dayUsageCalculator(d, classGroup)
                            val usedR = mats["rice"] ?: 0.0
                            val prevB = bal
                            bal -= usedR
                            listOf(
                                d.day.toString(), dowStr, d.pat.toString(),
                                String.format(Locale.US, "%.3f", prevB),
                                if (d.day == 1) String.format(Locale.US, "%.3f", rRec) else "",
                                String.format(Locale.US, "%.3f", prevB),
                                d.beneficiaries.toString(),
                                String.format(Locale.US, "%.3f", usedR),
                                String.format(Locale.US, "%.3f", bal),
                                ""
                            )
                        }
                        else -> listOf(d.day.toString(), dowStr, "", "", "", "", "", "", "", "")
                    }
                    val bg = if (d.dow == 0) Color.rgb(248, 250, 252) else null
                    drawTblRow(y, rH, widths, cells, bgColor = bg, fontSize = fSize)
                    y += rH
                }

                drawTblRow(
                    y, rH + 2f, widths,
                    listOf(
                        "एकूण", "-", "-",
                        String.format(Locale.US, "%.3f", rOp),
                        String.format(Locale.US, "%.3f", rRec),
                        String.format(Locale.US, "%.3f", rOp + rRec),
                        summary.totalPlates.toString(),
                        String.format(Locale.US, "%.3f", summary.usedKg["rice"] ?: 0.0),
                        String.format(Locale.US, "%.3f", summary.remRice),
                        ""
                    ),
                    bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = fSize
                )

                val sigY = pageH - 22f
                canvas.drawText("मुख्याध्यापक स्वाक्षरी", margin + 10f, sigY, makePaint(8.5f, bold = true))
                canvas.drawText("टोल फ्री क्र. १८००२३३९९८८", pageW / 2f, sigY, makePaint(8f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("अध्यक्ष - शा.व्य. समिती", pageW - margin - 10f, sigY, makePaint(8.5f, bold = true, align = Paint.Align.RIGHT))
            }

            "r2" -> {
                val otherItems = POSHAN_ITEMS.filter { !it.riceFlag }
                canvas.drawText("प्रधानमंत्री पोषणशक्ती निर्माण योजना ($cgTitle)", pageW / 2f, 32f, makePaint(11f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("दैनंदिन खर्च नोंदवही भाग-२ (धान्यादी मालाचा हिशोब - kg) | $mTitle | दर: ₹${String.format(Locale.US, "%.2f", rate)}", pageW / 2f, 45f, makePaint(8.5f, bold = true, align = Paint.Align.CENTER))

                val fixedRatios = floatArrayOf(0.035f, 0.135f, 0.04f, 0.04f) // दि, तपशील, पट, ताट = 0.25
                val itemRatio = 0.69f / otherItems.size
                val allRatios = fixedRatios + FloatArray(otherItems.size) { itemRatio } + floatArrayOf(0.06f)
                val widths = FloatArray(allRatios.size) { allRatios[it] * contentW }

                var y = 52f
                val hdrH = 22f
                val hdrCells = listOf("दि.", "तपशील", "पट", "ताट") + otherItems.map { it.name } + listOf("खर्च रु.")
                drawTblRow(y, hdrH, widths, hdrCells, bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 6.2f)
                y += hdrH

                val rH = ((pageH - 55f - y) / (sortedDays.size + 4).coerceAtLeast(1)).coerceIn(10f, 16f)
                drawTblRow(y, rH, widths, listOf("-", "मागील शिल्लक", "-", "-") + otherItems.map { String.format(Locale.US, "%.2f", monthData.stock[it.key]?.opening ?: 0.0) } + listOf("-"), bold = true, fontSize = 5.8f)
                y += rH
                drawTblRow(y, rH, widths, listOf("-", "चालू प्राप्त", "-", "-") + otherItems.map { String.format(Locale.US, "%.2f", monthData.stock[it.key]?.received ?: 0.0) } + listOf("-"), bold = true, fontSize = 5.8f)
                y += rH

                sortedDays.forEach { d ->
                    val cells = when {
                        d.dow == 0 -> listOf(d.day.toString(), "रविवार सुट्टी", "", "") + List(otherItems.size + 1) { "" }
                        d.savedFlag && d.type != "working" -> listOf(d.day.toString(), if (d.type == "govt_holiday") "शासकीय सुट्टी" else "इतर सुट्टी", "", "") + List(otherItems.size + 1) { "" }
                        d.savedFlag && d.type == "working" && d.beneficiaries > 0 -> {
                            val recName = config.recipes.find { it.id == d.recipeId }?.name ?: ""
                            val (mats, fund) = dayUsageCalculator(d, classGroup)
                            listOf(d.day.toString(), recName.take(16), d.pat.toString(), d.beneficiaries.toString()) +
                                otherItems.map {
                                    val g = mats[it.key] ?: 0.0
                                    if (g > 0) String.format(Locale.US, "%.3f", g / 1000.0) else ""
                                } + listOf(String.format(Locale.US, "%.2f", fund))
                        }
                        else -> listOf(d.day.toString()) + List(otherItems.size + 4) { "" }
                    }
                    drawTblRow(y, rH, widths, cells, fontSize = 5.6f)
                    y += rH
                }

                drawTblRow(
                    y, rH, widths,
                    listOf("-", "एकूण वापर", "-", summary.totalPlates.toString()) +
                        otherItems.map { String.format(Locale.US, "%.3f", summary.usedKg[it.key] ?: 0.0) } +
                        listOf(String.format(Locale.US, "%.2f", summary.totalFund)),
                    bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 5.7f
                )
                y += rH
                drawTblRow(
                    y, rH, widths,
                    listOf("-", "अखेर शिल्लक", "-", "-") +
                        otherItems.map {
                            val st = monthData.stock[it.key]
                            val rem = (st?.opening ?: 0.0) + (st?.received ?: 0.0) - (summary.usedKg[it.key] ?: 0.0)
                            String.format(Locale.US, "%.3f", rem)
                        } + listOf("-"),
                    bold = true, bgColor = Color.rgb(220, 252, 231), fontSize = 5.7f
                )

                val sigY = pageH - 18f
                canvas.drawText("मुख्याध्यापक स्वाक्षरी", margin + 10f, sigY, makePaint(8.5f, bold = true))
                canvas.drawText("अध्यक्ष - शाळा व्यवस्थापन समिती", pageW - margin - 10f, sigY, makePaint(8.5f, bold = true, align = Paint.Align.RIGHT))
            }

            "r3" -> {
                canvas.drawText("राष्ट्रीय मध्यान्ह भोजन योजना कार्यक्रम प्रपत्र ब ($cgTitle)", pageW / 2f, 36f, makePaint(12f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("शाळेने केंद्रप्रमुखांना दरमहा १ तारखेपर्यंत द्यावयाचा अहवाल (२ प्रतीत)", pageW / 2f, 52f, makePaint(9.5f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("शाळा: ${profile.schoolName} (${profile.udise}) | केंद्र: ${profile.kendra} | ता. ${profile.taluka} | जि. ${profile.district}", margin, 72f, makePaint(8.5f, bold = true))
                val pat = if (classGroup == "1to5") profile.pat1to5 else profile.pat6to8
                canvas.drawText("महिना: $mTitle | पटसंख्या: $pat | एकूण उपस्थित ताट: ${summary.totalPlates} | कार्यदिवस: ${summary.workingDays} | शिजवलेले दिवस: ${summary.cookedDays}", margin, 88f, makePaint(8.5f, bold = true))

                val dDays = monthData.demandDays.coerceAtLeast(1)
                val ratios = floatArrayOf(0.06f, 0.22f, 0.11f, 0.11f, 0.11f, 0.11f, 0.11f, 0.11f, 0.06f)
                val widths = FloatArray(ratios.size) { ratios[it] * contentW }
                var y = 100f
                drawTblRow(y, 24f, widths, listOf("अ.क्र.", "वस्तूचे नाव", "मागील शिल्लक", "चालू प्राप्त", "एकूण", "वापर", "शिल्लक", "मागणी ($dDays दि.)", "शेरा"), bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 8f)
                y += 24f

                val rH = ((pageH - 130f - y) / POSHAN_ITEMS.size).coerceIn(14f, 22f)
                POSHAN_ITEMS.forEachIndexed { idx, it ->
                    val op = monthData.stock[it.key]?.opening ?: 0.0
                    val rec = monthData.stock[it.key]?.received ?: 0.0
                    val tot = op + rec
                    val u = summary.usedKg[it.key] ?: 0.0
                    val rem = tot - u
                    val avg = if (summary.cookedDays > 0) u / summary.cookedDays else 0.0
                    val dem = ((avg * dDays) - rem).coerceAtLeast(0.0)
                    drawTblRow(
                        y, rH, widths,
                        listOf(
                            (idx + 1).toString(), it.name,
                            String.format(Locale.US, "%.2f", op),
                            String.format(Locale.US, "%.2f", rec),
                            String.format(Locale.US, "%.2f", tot),
                            String.format(Locale.US, "%.3f", u),
                            String.format(Locale.US, "%.3f", rem),
                            String.format(Locale.US, "%.2f", dem),
                            ""
                        ),
                        fontSize = 8f
                    )
                    y += rH
                }

                val paySum = profile.cooks.sumOf { it.pay }
                canvas.drawText("१) महिन्यातील ताटांची एकूण संख्या : ${summary.totalPlates}", margin, y + 18f, makePaint(9f, bold = true))
                canvas.drawText("२) इंधन व भाजीपाला खर्च : ₹${String.format(Locale.US, "%.2f", summary.totalFund)} (${summary.totalPlates} × ₹$rate)", margin, y + 34f, makePaint(9f, bold = true))
                canvas.drawText("३) स्वयंपाकी मानधन : ₹$paySum (संख्या: ${profile.cooks.size})", margin, y + 50f, makePaint(9f, bold = true))

                val sigY = pageH - 22f
                canvas.drawText("दिनांक : ____/____/$year", margin, sigY, makePaint(9f, bold = true))
                canvas.drawText("मुख्याध्यापक / सचिव शा.व्य.समिती", pageW / 2f, sigY, makePaint(9f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("केंद्रप्रमुख (${profile.kendra})", pageW - margin, sigY, makePaint(9f, bold = true, align = Paint.Align.RIGHT))
            }

            else -> { // r4 - ऑनलाईन मासिक माहिती पत्रक
                canvas.drawText("शालेय पोषण आहार योजना ऑनलाईन मासिक माहिती पत्रक", pageW / 2f, 38f, makePaint(12.5f, bold = true, align = Paint.Align.CENTER))
                canvas.drawText("शाळेचे नाव : ${profile.schoolName} (${profile.udise}) | माहे : $mTitle", pageW / 2f, 54f, makePaint(9.5f, bold = true, align = Paint.Align.CENTER))

                var y = 72f
                val w3 = floatArrayOf(0.50f * contentW, 0.25f * contentW, 0.25f * contentW)
                drawTblRow(y, 24f, w3, listOf("तपशील", "वर्ग १ ते ५ (दर ₹${profile.rate1to5})", "वर्ग ६ ते ८ (दर ₹${profile.rate6to8})"), bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 8.5f)
                y += 24f
                val has68 = profile.pat6to8 > 0
                drawTblRow(y, 22f, w3, listOf("या महिन्याचे शालेय दिवस किती ?", summary1to5.workingDays.toString(), if (has68) summary6to8.workingDays.toString() else "-"), fontSize = 8.5f)
                y += 22f
                drawTblRow(y, 22f, w3, listOf("प्रत्यक्षात अन्न शिजवलेले दिवस", summary1to5.cookedDays.toString(), if (has68) summary6to8.cookedDays.toString() else "-"), fontSize = 8.5f)
                y += 22f
                drawTblRow(y, 22f, w3, listOf("या महिन्यातील एकूण ताटांची संख्या", summary1to5.totalPlates.toString(), if (has68) summary6to8.totalPlates.toString() else "-"), bold = true, fontSize = 8.5f)
                y += 34f

                val wCooks = floatArrayOf(0.32f, 0.14f, 0.14f, 0.18f, 0.14f, 0.08f).map { it * contentW }.toFloatArray()
                drawTblRow(y, 22f, wCooks, listOf("स्वयंपाकी मदतनीसाचे नाव", "स्त्री/पुरुष", "जात प्रवर्ग", "BPL?", "मानधन", "शेरा"), bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 8f)
                y += 22f
                profile.cooks.forEach { c ->
                    drawTblRow(y, 22f, wCooks, listOf(c.name, c.gender, c.cat, c.bpl, "${c.pay}/-", ""), fontSize = 8f)
                    y += 22f
                }
                y += 16f

                val w8 = FloatArray(8) { contentW / 8f }
                drawTblRow(y, 22f, w8, listOf("१-५ सुरुवात रु.", "१-५ प्राप्त रु.", "१-५ खर्च रु.", "१-५ शिल्लक रु.", "६-८ सुरुवात रु.", "६-८ प्राप्त रु.", "६-८ खर्च रु.", "६-८ शिल्लक रु."), bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 7.2f)
                y += 22f
                drawTblRow(
                    y, 24f, w8,
                    listOf(
                        String.format(Locale.US, "%.2f", monthData1to5.fundOp),
                        String.format(Locale.US, "%.2f", monthData1to5.fundRec),
                        String.format(Locale.US, "%.2f", summary1to5.totalFund),
                        String.format(Locale.US, "%.2f", summary1to5.remFund),
                        if (has68) String.format(Locale.US, "%.2f", monthData6to8.fundOp) else "-",
                        if (has68) String.format(Locale.US, "%.2f", monthData6to8.fundRec) else "-",
                        if (has68) String.format(Locale.US, "%.2f", summary6to8.totalFund) else "-",
                        if (has68) String.format(Locale.US, "%.2f", summary6to8.remFund) else "-"
                    ),
                    bold = true, fontSize = 7.5f
                )
                y += 34f

                drawTblRow(y, 22f, w8, listOf("१-५ तांदूळ शिल्लक", "१-५ तांदूळ प्राप्त", "१-५ वापर", "१-५ अखेर शिल्लक", "६-८ शिल्लक", "६-८ प्राप्त", "६-८ वापर", "६-८ अखेर शिल्लक"), bold = true, bgColor = Color.rgb(226, 232, 240), fontSize = 7.0f)
                y += 22f
                drawTblRow(
                    y, 24f, w8,
                    listOf(
                        String.format(Locale.US, "%.3f", monthData1to5.stock["rice"]?.opening ?: 0.0),
                        String.format(Locale.US, "%.3f", monthData1to5.stock["rice"]?.received ?: 0.0),
                        String.format(Locale.US, "%.3f", summary1to5.usedKg["rice"] ?: 0.0),
                        String.format(Locale.US, "%.3f", summary1to5.remRice),
                        if (has68) String.format(Locale.US, "%.3f", monthData6to8.stock["rice"]?.opening ?: 0.0) else "-",
                        if (has68) String.format(Locale.US, "%.3f", monthData6to8.stock["rice"]?.received ?: 0.0) else "-",
                        if (has68) String.format(Locale.US, "%.3f", summary6to8.usedKg["rice"] ?: 0.0) else "-",
                        if (has68) String.format(Locale.US, "%.3f", summary6to8.remRice) else "-"
                    ),
                    bold = true, fontSize = 7.5f
                )

                canvas.drawText("मुख्याध्यापक स्वाक्षरी व शिक्का", pageW - margin, pageH - 42f, makePaint(9.5f, bold = true, align = Paint.Align.RIGHT))
                canvas.drawText(profile.schoolName, pageW - margin, pageH - 28f, makePaint(8.5f, bold = false, align = Paint.Align.RIGHT))
            }
        }

        doc.finishPage(page)
        val rName = when (reportType) {
            "r1" -> "POSHAN_Nondvahi_Bhag1"
            "r2" -> "POSHAN_Nondvahi_Bhag2"
            "r3" -> "POSHAN_Prapatra_B"
            else -> "POSHAN_Masik_Patrak"
        }
        return writePdfToCache(doc, "${rName}_${mTitle}_$classGroup.pdf")
    }

    // =========================================================================
    // 5. AI / VOICE APPLICATION LETTER PDF (A4 Portrait)
    // =========================================================================
    fun generateApplicationPdf(profile: SchoolProfile, app: SavedApplication): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        canvas.drawRect(28f, 28f, 567f, 814f, strokePaint(1.1f))
        canvas.drawText(profile.schoolName, 297.5f, 54f, makePaint(13f, bold = true, align = Paint.Align.CENTER))
        canvas.drawText("ता. ${profile.taluka}, जि. ${profile.district} | UDISE: ${profile.udise} | फोन: ${profile.phone}", 297.5f, 72f, makePaint(9.5f, bold = true, align = Paint.Align.CENTER))
        canvas.drawLine(28f, 86f, 567f, 86f, strokePaint(1.0f))

        canvas.drawText("दिनांक : ${app.issueDate}", 545f, 108f, makePaint(10.5f, bold = true, align = Paint.Align.RIGHT))
        if (app.recipient.isNotBlank()) {
            drawStaticText(canvas, "प्रति,\n${app.recipient}", 46f, 122f, 490f, makePaint(11f, bold = true))
        }
        canvas.drawText("विषय : ${app.subject}", 46f, 182f, makePaint(11.5f, bold = true))
        canvas.drawLine(46f, 190f, 545f, 190f, strokePaint(0.7f, Color.GRAY))

        drawStaticText(canvas, app.bodyText, 46f, 206f, 502f, makePaint(10.8f))

        canvas.drawText("मुख्याध्यापक / शिक्षक स्वाक्षरी", 545f, 780f, makePaint(10.5f, bold = true, align = Paint.Align.RIGHT))
        doc.finishPage(page)

        return writePdfToCache(doc, "Arj_${app.title}.pdf")
    }

    // =========================================================================
    // 6. ADMIN CUSTOM REPORT PDF (Portrait or Landscape, Multi-page)
    // =========================================================================
    fun generateCustomReportPdf(
        profile: SchoolProfile,
        template: CustomReportTemplate,
        resolvedRows: List<Map<String, String>>
    ): File {
        val doc = PdfDocument()
        val isLand = template.orientation == "landscape"
        val pageW = if (isLand) 842 else 595
        val pageH = if (isLand) 595 else 842
        val margin = 26f
        val contentW = pageW - margin * 2

        val cols = template.columns.ifEmpty {
            listOf(com.example.model.CustomReportColumn("col1", "तपशील"))
        }
        val colW = contentW / cols.size
        val widths = FloatArray(cols.size) { colW }

        val rowsToPrint = resolvedRows.ifEmpty { listOf(emptyMap()) }
        val maxRowsPerPage = if (isLand) 14 else 22
        val chunks = rowsToPrint.chunked(maxRowsPerPage)

        chunks.forEachIndexed { pageIdx, chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            canvas.drawRect(18f, 18f, pageW - 18f, pageH - 18f, strokePaint(1.1f))
            canvas.drawText(profile.schoolName, pageW / 2f, 40f, makePaint(12f, bold = true, align = Paint.Align.CENTER))
            canvas.drawText("UDISE: ${profile.udise} | ता. ${profile.taluka}, जि. ${profile.district}", pageW / 2f, 54f, makePaint(9f, align = Paint.Align.CENTER))
            canvas.drawText(template.title, pageW / 2f, 74f, makePaint(12.5f, bold = true, align = Paint.Align.CENTER))
            var y = 84f
            if (template.subtitle.isNotBlank()) {
                canvas.drawText(template.subtitle, pageW / 2f, y + 6f, makePaint(9.5f, bold = true, align = Paint.Align.CENTER))
                y += 18f
            }
            if (template.headerNote.isNotBlank()) {
                val hNote = drawStaticText(canvas, template.headerNote, margin, y, contentW, makePaint(8.8f), Layout.Alignment.ALIGN_CENTER)
                y += hNote + 8f
            }

            // Table Header
            var cx = margin
            val hdrH = 26f
            cols.forEachIndexed { idx, col ->
                val w = widths[idx]
                canvas.drawRect(cx, y, cx + w, y + hdrH, fillPaint(Color.rgb(226, 232, 240)))
                canvas.drawRect(cx, y, cx + w, y + hdrH, strokePaint(0.9f))
                drawStaticText(canvas, col.label, cx + 2f, y + 4f, w - 4f, makePaint(8.5f, bold = true), Layout.Alignment.ALIGN_CENTER)
                cx += w
            }
            y += hdrH

            // Rows
            val rowH = 24f
            chunk.forEach { rowMap ->
                var rx = margin
                cols.forEachIndexed { idx, col ->
                    val w = widths[idx]
                    val value = rowMap[col.key] ?: ""
                    canvas.drawRect(rx, y, rx + w, y + rowH, strokePaint(0.8f))
                    drawStaticText(canvas, value, rx + 3f, y + 4f, w - 6f, makePaint(8.2f), Layout.Alignment.ALIGN_CENTER)
                    rx += w
                }
                y += rowH
            }

            // Footers
            val sigY = pageH - 28f
            canvas.drawText("दिनांक : ${MarathiDateUtils.todayDDMMYYYY()}", margin, sigY - 14f, makePaint(8.8f, bold = true))
            canvas.drawText(template.footerLeft, margin, sigY, makePaint(9f, bold = true))
            canvas.drawText(template.footerRight, pageW - margin, sigY, makePaint(9f, bold = true, align = Paint.Align.RIGHT))

            doc.finishPage(page)
        }

        return writePdfToCache(doc, "Report_${template.title}.pdf")
    }
}
