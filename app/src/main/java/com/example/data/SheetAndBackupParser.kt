package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.MarathiDateUtils
import com.example.model.POSHAN_ITEMS
import com.example.model.PoshanStockEntry
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream

enum class DetectedImportKind {
    BACKUP_JSON,
    STUDENT_SHEET,
    POSHAN_STOCK_SHEET,
    UNKNOWN_SHEET
}

data class ParsedTabularSheet(
    val sourceName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val rawTextIfJson: String? = null
)

data class SheetImportResult(
    val kind: DetectedImportKind,
    val sourceName: String,
    val headers: List<String> = emptyList(),
    val rawRows: List<List<String>> = emptyList(),
    val students: List<StudentRecord> = emptyList(),
    val poshanStock: Map<String, PoshanStockEntry> = emptyMap(),
    val matchedColumnsCount: Int = 0,
    val rawJsonText: String? = null
)

object SheetAndBackupParser {

    private val DEVANAGARI_DIGITS = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(DEVANAGARI_DIGITS[ch] ?: ch)
        }
        return sb.toString()
    }

    fun normalizeDateString(raw: String): String {
        val trimmed = normalizeDigits(raw.trim())
        if (trimmed.isBlank()) return ""

        // Check Excel serial date (between ~1950 and ~2099 -> serial 18264..73050)
        val asNum = trimmed.toDoubleOrNull()
        if (asNum != null && asNum in 18000.0..75000.0 && !trimmed.contains("/") && !trimmed.contains("-") && !trimmed.contains(".")) {
            return excelSerialToDDMMYYYY(asNum)
        }

        // ISO YYYY-MM-DD
        val isoMatch = Regex("^(\\d{4})[./-](\\d{1,2})[./-](\\d{1,2})$").find(trimmed)
        if (isoMatch != null) {
            val y = isoMatch.groupValues[1]
            val m = isoMatch.groupValues[2].padStart(2, '0')
            val d = isoMatch.groupValues[3].padStart(2, '0')
            return "$d/$m/$y"
        }

        // DD/MM/YYYY or DD.MM.YYYY or DD-MM-YYYY or 2-digit year
        val dmyMatch = Regex("^(\\d{1,2})[./-](\\d{1,2})[./-](\\d{2,4})$").find(trimmed)
        if (dmyMatch != null) {
            val d = dmyMatch.groupValues[1].padStart(2, '0')
            val m = dmyMatch.groupValues[2].padStart(2, '0')
            var y = dmyMatch.groupValues[3]
            if (y.length == 2) {
                val yi = y.toIntOrNull() ?: 0
                y = if (yi >= 50) "19$y" else "20$y"
            }
            return "$d/$m/$y"
        }

        return trimmed
    }

    private fun excelSerialToDDMMYYYY(serial: Double): String {
        val wholeDays = serial.toInt()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, wholeDays)
        }
        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    suspend fun parseUri(context: Context, uri: Uri): ParsedTabularSheet = withContext(Dispatchers.IO) {
        val fileName = getDisplayName(context, uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("निवडलेली फाईल वाचता आली नाही.")

        if (bytes.isEmpty()) {
            throw IllegalStateException("निवडलेली फाईल रिकामी आहे.")
        }

        // 1) Detect ZIP / .xlsx (magic PK\x03\x04)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            val grid = parseXlsxBytes(bytes)
            val (headers, dataRows) = extractHeaderAndRows(grid)
            return@withContext ParsedTabularSheet(
                sourceName = fileName,
                headers = headers,
                rows = dataRows
            )
        }

        val text = decodeTextBytes(bytes).trimStart('\uFEFF').trim()

        // 2) Detect JSON backup file
        if (text.startsWith("{") || text.startsWith("[")) {
            return@withContext ParsedTabularSheet(
                sourceName = fileName,
                headers = emptyList(),
                rows = emptyList(),
                rawTextIfJson = text
            )
        }

        // 3) Detect Excel SpreadsheetML XML or HTML <table> (.xls portal exports)
        val lowerPrefix = text.take(600).lowercase(Locale.US)
        if (lowerPrefix.contains("<workbook") || lowerPrefix.contains("schemas-microsoft-com:office:spreadsheet")) {
            val grid = parseSpreadsheetMlXml(text)
            val (headers, dataRows) = extractHeaderAndRows(grid)
            return@withContext ParsedTabularSheet(sourceName = fileName, headers = headers, rows = dataRows)
        }
        if (lowerPrefix.contains("<html") || lowerPrefix.contains("<table") || lowerPrefix.contains("<tr")) {
            val grid = parseHtmlTableRows(text)
            val (headers, dataRows) = extractHeaderAndRows(grid)
            return@withContext ParsedTabularSheet(sourceName = fileName, headers = headers, rows = dataRows)
        }

        // 4) CSV / TSV / TXT delimited text
        val grid = parseDelimitedText(text)
        val (headers, dataRows) = extractHeaderAndRows(grid)
        ParsedTabularSheet(sourceName = fileName, headers = headers, rows = dataRows)
    }

    suspend fun parseUrlOrPastedText(rawInput: String): ParsedTabularSheet = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim().trimStart('\uFEFF')
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return@withContext ParsedTabularSheet(
                sourceName = "पेस्ट केलेला JSON बॅकअप",
                headers = emptyList(),
                rows = emptyList(),
                rawTextIfJson = trimmed
            )
        }

        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val fetchUrl = convertGoogleSheetUrlToCsvExport(trimmed)
            val conn = (URL(fetchUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "KanyaShalaSultanpurAndroid/1.0")
            }
            val code = conn.responseCode
            val bytes = if (code in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else {
                val errTxt = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("Google Sheet / लिंक उघडता आली नाही (HTTP $code). कृपया शीट 'Anyone with the link can view' करा किंवा CSV/Excel फाईल वापरा. $errTxt".take(220))
            }
            if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                val grid = parseXlsxBytes(bytes)
                val (headers, dataRows) = extractHeaderAndRows(grid)
                return@withContext ParsedTabularSheet(sourceName = "Google/Web Excel Sheet", headers = headers, rows = dataRows)
            }
            val body = decodeTextBytes(bytes).trimStart('\uFEFF').trim()
            if (body.startsWith("{") || body.startsWith("[")) {
                return@withContext ParsedTabularSheet(sourceName = "Web JSON Backup", headers = emptyList(), rows = emptyList(), rawTextIfJson = body)
            }
            if (body.take(400).lowercase(Locale.US).let { it.contains("<html") && !it.contains("<table") }) {
                throw IllegalStateException("हा Google Sheet खाजगी (Private) आहे. कृपया Share -> 'Anyone with the link' करा किंवा Google Sheet मधून File -> Download -> Excel (.xlsx) / CSV वापरा.")
            }
            val grid = if (body.take(500).lowercase(Locale.US).contains("<table")) parseHtmlTableRows(body) else parseDelimitedText(body)
            val (headers, dataRows) = extractHeaderAndRows(grid)
            return@withContext ParsedTabularSheet(sourceName = "Google Sheet", headers = headers, rows = dataRows)
        }

        // Raw CSV / TSV pasted text
        val grid = parseDelimitedText(trimmed)
        val (headers, dataRows) = extractHeaderAndRows(grid)
        ParsedTabularSheet(sourceName = "पेस्ट केलेली शीट", headers = headers, rows = dataRows)
    }

    private fun convertGoogleSheetUrlToCsvExport(url: String): String {
        val sheetIdMatch = Regex("docs\\.google\\.com/spreadsheets/d/([a-zA-Z0-9_-]+)").find(url)
            ?: return url
        val docId = sheetIdMatch.groupValues[1]
        val gidMatch = Regex("[?&#]gid=(\\d+)").find(url)
        val gidParam = if (gidMatch != null) "&gid=${gidMatch.groupValues[1]}" else ""
        return "https://docs.google.com/spreadsheets/d/$docId/export?format=csv$gidParam"
    }

    private fun getDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment ?: "imported_file"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "imported_file"
        }
    }

    private fun decodeTextBytes(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16LE"))
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16BE"))
            }
        }
        return String(bytes, Charsets.UTF_8)
    }

    // --- Pure Kotlin XLSX Parser (ZipInputStream + XmlPullParser) ---
    private fun parseXlsxBytes(bytes: ByteArray): List<List<String>> {
        var sharedStringsXml: ByteArray? = null
        val sheetEntries = linkedMapOf<String, ByteArray>()
        var stylesXml: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.US)
                when {
                    name == "xl/sharedstrings.xml" -> sharedStringsXml = zis.readBytes()
                    name == "xl/styles.xml" -> stylesXml = zis.readBytes()
                    name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                        sheetEntries[name] = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = sharedStringsXml?.let { parseSharedStringsXml(it) } ?: emptyList()
        val dateStyleIndices = stylesXml?.let { parseDateStyleIndices(it) } ?: emptySet()

        val sortedSheets = sheetEntries.entries.sortedBy { entry ->
            Regex("sheet(\\d+)\\.xml").find(entry.key)?.groupValues?.get(1)?.toIntOrNull() ?: 999
        }
        for ((_, sheetBytes) in sortedSheets) {
            val grid = parseWorksheetXml(sheetBytes, sharedStrings, dateStyleIndices)
            if (grid.any { row -> row.any { it.isNotBlank() } }) {
                return grid
            }
        }
        return emptyList()
    }

    private fun parseSharedStringsXml(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inSi = false
        var inT = false
        val sb = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    if (tag == "si") {
                        inSi = true
                        sb.setLength(0)
                    } else if (tag == "t" && inSi) {
                        inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) {
                        sb.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    if (tag == "t") {
                        inT = false
                    } else if (tag == "si") {
                        inSi = false
                        result.add(sb.toString())
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseDateStyleIndices(xmlBytes: ByteArray): Set<Int> {
        val customDateFmtIds = mutableSetOf(14, 15, 16, 17, 18, 19, 20, 21, 22, 45, 46, 47)
        val dateStyleIndices = mutableSetOf<Int>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
            var inCellXfs = false
            var xfIndex = 0
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "numFmt" -> {
                            val id = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull()
                            val code = parser.getAttributeValue(null, "formatCode").orEmpty().lowercase(Locale.US)
                            if (id != null && (code.contains("dd") || code.contains("yy") || code.contains("mm/"))) {
                                customDateFmtIds.add(id)
                            }
                        }
                        "cellXfs" -> {
                            inCellXfs = true
                            xfIndex = 0
                        }
                        "xf" -> if (inCellXfs) {
                            val numFmtId = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull() ?: 0
                            if (numFmtId in customDateFmtIds) {
                                dateStyleIndices.add(xfIndex)
                            }
                            xfIndex++
                        }
                    }
                } else if (event == XmlPullParser.END_TAG && parser.name.substringAfter(':') == "cellXfs") {
                    inCellXfs = false
                }
                event = parser.next()
            }
        } catch (_: Exception) {
        }
        return dateStyleIndices
    }

    private fun parseWorksheetXml(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        dateStyleIndices: Set<Int>
    ): List<List<String>> {
        val rows = mutableListOf<MutableList<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow: MutableList<String>? = null
        var currentColIdx = 0
        var cellType = ""
        var cellStyle = -1
        var inV = false
        var inIsT = false
        val valueSb = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "row" -> {
                            currentRow = mutableListOf()
                            currentColIdx = 0
                        }
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = if (!ref.isNullOrBlank()) colRefToIndex(ref) else (currentRow?.size ?: 0)
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellStyle = parser.getAttributeValue(null, "s")?.toIntOrNull() ?: -1
                            valueSb.setLength(0)
                        }
                        "v" -> inV = true
                        "t" -> if (cellType == "inlineStr") inIsT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inV || inIsT) {
                        valueSb.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "v" -> inV = false
                        "t" -> inIsT = false
                        "c" -> {
                            val raw = valueSb.toString()
                            val decoded = when (cellType) {
                                "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                "inlineStr", "str", "e" -> raw
                                "b" -> if (raw == "1") "होय" else "नाही"
                                else -> {
                                    val num = raw.toDoubleOrNull()
                                    if (num != null && cellStyle in dateStyleIndices && num in 18000.0..75000.0) {
                                        excelSerialToDDMMYYYY(num)
                                    } else if (num != null && raw.endsWith(".0")) {
                                        raw.removeSuffix(".0")
                                    } else {
                                        raw
                                    }
                                }
                            }
                            currentRow?.let { r ->
                                while (r.size <= currentColIdx) r.add("")
                                r[currentColIdx] = decoded.trim()
                            }
                        }
                        "row" -> {
                            currentRow?.let { r ->
                                if (r.any { it.isNotBlank() }) rows.add(r)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun colRefToIndex(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else break
        }
        return (col - 1).coerceAtLeast(0)
    }

    // --- SpreadsheetML 2003 XML Parser ---
    private fun parseSpreadsheetMlXml(xmlText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xmlText))

        var currentRow: MutableList<String>? = null
        var inData = false
        var sb = StringBuilder()
        var targetIdx = -1

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "Row" -> currentRow = mutableListOf()
                        "Cell" -> {
                            targetIdx = (parser.getAttributeValue(null, "ss:Index")
                                ?: parser.getAttributeValue(null, "Index"))?.toIntOrNull()?.minus(1) ?: -1
                            sb = StringBuilder()
                        }
                        "Data" -> inData = true
                    }
                }
                XmlPullParser.TEXT -> if (inData) sb.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "Data" -> inData = false
                        "Cell" -> currentRow?.let { r ->
                            val col = if (targetIdx >= 0) targetIdx else r.size
                            while (r.size <= col) r.add("")
                            r[col] = sb.toString().trim()
                        }
                        "Row" -> {
                            currentRow?.let { if (it.any { c -> c.isNotBlank() }) rows.add(it) }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    // --- HTML Table (.xls export) Parser ---
    private fun parseHtmlTableRows(html: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val trRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val tdRegex = Regex("<t[hd][^>]*>(.*?)</t[hd]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        for (tr in trRegex.findAll(html)) {
            val cells = mutableListOf<String>()
            for (td in tdRegex.findAll(tr.groupValues[1])) {
                val stripped = td.groupValues[1]
                    .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .trim()
                cells.add(stripped)
            }
            if (cells.any { it.isNotBlank() }) rows.add(cells)
        }
        return rows
    }

    // --- RFC 4180 CSV / TSV Parser ---
    fun parseDelimitedText(text: String): List<List<String>> {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val commaCount = firstLine.count { it == ',' }
        val tabCount = firstLine.count { it == '\t' }
        val semiCount = firstLine.count { it == ';' }
        val delim = when {
            tabCount > commaCount && tabCount >= semiCount -> '\t'
            semiCount > commaCount && commaCount == 0 -> ';'
            else -> ','
        }

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> if (cell.isEmpty()) inQuotes = true else cell.append(ch)
                    delim -> {
                        currentRow.add(cell.toString().trim())
                        cell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        currentRow.add(cell.toString().trim())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(cell.toString().trim())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun extractHeaderAndRows(grid: List<List<String>>): Pair<List<String>, List<List<String>>> {
        val nonEmpty = grid.filter { r -> r.any { it.isNotBlank() } }
        if (nonEmpty.isEmpty()) return emptyList<String>() to emptyList()

        // Find the best header row in the first 6 rows (skips school banner/title rows at row 0 if present)
        val headerKeywords = listOf(
            "रजि", "नाव", "जन्म", "आधार", "पेन", "इयत्ता", "जात", "मोबाईल", "प्रवेश",
            "reg", "name", "dob", "aadhaar", "pen", "class", "caste", "mobile", "वस्तूचे नाव", "तांदूळ"
        )
        var bestIdx = 0
        var bestScore = -1
        for (idx in 0 until minOf(6, nonEmpty.size)) {
            val row = nonEmpty[idx]
            val nonBlankCells = row.count { it.isNotBlank() }
            val kwHits = row.count { cell ->
                val lc = cell.lowercase(Locale.US)
                headerKeywords.any { kw -> lc.contains(kw) }
            }
            val score = kwHits * 10 + nonBlankCells
            if (score > bestScore) {
                bestScore = score
                bestIdx = idx
            }
        }
        val headers = nonEmpty[bestIdx]
        val dataRows = nonEmpty.drop(bestIdx + 1)
        return headers to dataRows
    }

    // --- Smart Column Mapping & Conversion to StudentRecord / Poshan Stock ---
    fun mapSheetToImportResult(
        parsed: ParsedTabularSheet,
        profile: SchoolProfile,
        existingStudents: List<StudentRecord>,
        aiFieldMap: Map<Int, String>? = null
    ): SheetImportResult {
        if (parsed.rawTextIfJson != null) {
            return SheetImportResult(
                kind = DetectedImportKind.BACKUP_JSON,
                sourceName = parsed.sourceName,
                rawJsonText = parsed.rawTextIfJson
            )
        }

        val headers = parsed.headers
        val rows = parsed.rows
        if (headers.isEmpty() || rows.isEmpty()) {
            return SheetImportResult(DetectedImportKind.UNKNOWN_SHEET, parsed.sourceName, headers, rows)
        }

        // Check if this is a PM POSHAN Stock CSV/Sheet
        val joinedHeaders = headers.joinToString(" ").lowercase(Locale.US)
        if (joinedHeaders.contains("वस्तूचे नाव") ||
            (joinedHeaders.contains("मागील शिल्लक") && joinedHeaders.contains("चालू प्राप्त"))
        ) {
            val stockMap = parsePoshanStockSheet(headers, rows)
            if (stockMap.isNotEmpty()) {
                return SheetImportResult(
                    kind = DetectedImportKind.POSHAN_STOCK_SHEET,
                    sourceName = parsed.sourceName,
                    headers = headers,
                    rawRows = rows,
                    poshanStock = stockMap,
                    matchedColumnsCount = stockMap.size
                )
            }
        }

        val fieldToCol = mutableMapOf<String, Int>()
        headers.forEachIndexed { idx, rawHeader ->
            val mappedField = aiFieldMap?.get(idx) ?: matchHeaderToStudentField(rawHeader)
            if (mappedField != null && !fieldToCol.containsKey(mappedField)) {
                fieldToCol[mappedField] = idx
            }
        }

        if (!fieldToCol.containsKey("studentName") && !fieldToCol.containsKey("regNo")) {
            return SheetImportResult(
                kind = DetectedImportKind.UNKNOWN_SHEET,
                sourceName = parsed.sourceName,
                headers = headers,
                rawRows = rows,
                matchedColumnsCount = fieldToCol.size
            )
        }

        val existingByReg = existingStudents.associateBy { normalizeDigits(it.regNo.trim()) }
        var maxReg = existingStudents.mapNotNull { normalizeDigits(it.regNo).toIntOrNull() }.maxOrNull() ?: 3098
        val studentsOut = mutableListOf<StudentRecord>()

        rows.forEachIndexed { rowIndex, row ->
            fun cell(field: String): String {
                val cIdx = fieldToCol[field] ?: return ""
                return row.getOrNull(cIdx)?.trim().orEmpty()
            }

            var name = cell("studentName")
            var reg = normalizeDigits(cell("regNo")).trim()
            if (name.isBlank() && reg.isBlank()) return@forEachIndexed
            if (name.equals("एकूण", true) || name.equals("Total", true)) return@forEachIndexed

            if (reg.isBlank()) {
                maxReg++
                reg = maxReg.toString()
            }
            if (name.isBlank()) name = "विद्यार्थी $reg"

            val rawPrefix = cell("prefix")
            val finalPrefix = if (rawPrefix.isNotBlank()) rawPrefix else "कु."

            val dobFmt = normalizeDateString(cell("dobFormatted"))
            val dobWords = cell("dobWords").ifBlank { MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFmt) }
            val admDate = normalizeDateString(cell("admDate"))
            val leaveDate = normalizeDateString(cell("leaveDate"))

            val curClass = cell("currentClass").ifBlank {
                cell("admClass").ifBlank { "१ ली" }
            }
            val admClass = cell("admClass").ifBlank { "१ ली" }

            val existing = existingByReg[reg]
            val safeRegId = reg.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val docId = existing?.id?.ifBlank { "reg_$safeRegId" } ?: "reg_${safeRegId}_${rowIndex}"

            val cleanMobile = normalizeDigits(cell("parentMobile")).filter { it.isDigit() }.takeLast(10)
            val cleanAlt = normalizeDigits(cell("altMobile")).filter { it.isDigit() }.takeLast(10)
            val cleanPen = normalizeDigits(cell("penId")).filter { it.isDigit() }.take(11)
            val cleanAadhaar = normalizeDigits(cell("aadhaar")).filter { it.isDigit() }.take(12)

            studentsOut.add(
                StudentRecord(
                    id = docId,
                    regNo = reg,
                    serialNo = cell("serialNo").ifBlank {
                        existing?.serialNo ?: (existingStudents.size + studentsOut.size + 1).toString().padStart(2, '0')
                    },
                    penId = cleanPen.ifBlank { existing?.penId.orEmpty() },
                    aadhaar = cleanAadhaar.ifBlank { existing?.aadhaar.orEmpty() },
                    prefix = finalPrefix,
                    studentName = name,
                    fatherName = cell("fatherName"),
                    motherName = cell("motherName"),
                    parentMobile = cleanMobile.ifBlank { existing?.parentMobile.orEmpty() },
                    altMobile = cleanAlt.ifBlank { existing?.altMobile.orEmpty() },
                    nationality = cell("nationality").ifBlank { "भारतीय" },
                    motherTongue = cell("motherTongue").ifBlank { "मराठी" },
                    religion = cell("religion").ifBlank { "हिंदू" },
                    caste = cell("caste").ifBlank { "कुणबी" },
                    subCaste = cell("subCaste"),
                    birthPlace = cell("birthPlace").ifBlank { profile.kendra.ifBlank { "सुलतानपूर" } },
                    birthTaluka = cell("birthTaluka").ifBlank { profile.taluka.ifBlank { "लोणार" } },
                    birthDistrict = cell("birthDistrict").ifBlank { profile.district.ifBlank { "बुलढाणा" } },
                    dobFormatted = dobFmt,
                    dobWords = dobWords,
                    prevSchool = cell("prevSchool").ifBlank { "अंगणवाडी केंद्र सुलतानपूर" },
                    prevClass = cell("prevClass").ifBlank { "अंगणवाडी" },
                    admDate = admDate,
                    admClass = admClass,
                    academicYear = cell("academicYear").ifBlank { "२०२६-२०२७" },
                    progress = cell("progress").ifBlank { "उत्तम" },
                    conduct = cell("conduct").ifBlank { "चांगली" },
                    leaveDate = leaveDate,
                    currentClass = curClass,
                    studyingSince = cell("studyingSince").ifBlank {
                        "इयत्ता $curClass मध्ये जून २०२६ पासून"
                    },
                    leaveReason = cell("leaveReason").ifBlank {
                        if (leaveDate.isNotBlank()) "पुढील शिक्षणासाठी" else "पुढील शिक्षणासाठी"
                    },
                    remark = cell("remark").ifBlank {
                        if (leaveDate.isNotBlank()) "दाखला दिला" else "सदर वर्गात शिकत आहे"
                    },
                    issueDate = cell("issueDate").ifBlank { MarathiDateUtils.todayDDMMYYYY() },
                    issuePlace = cell("issuePlace").ifBlank { profile.kendra.ifBlank { "सुलतानपूर" } },
                    photoBase64 = existing?.photoBase64.orEmpty()
                )
            )
        }

        return SheetImportResult(
            kind = DetectedImportKind.STUDENT_SHEET,
            sourceName = parsed.sourceName,
            headers = headers,
            rawRows = rows,
            students = studentsOut,
            matchedColumnsCount = fieldToCol.size
        )
    }

    private fun parsePoshanStockSheet(headers: List<String>, rows: List<List<String>>): Map<String, PoshanStockEntry> {
        var nameCol = -1
        var opCol = -1
        var recCol = -1
        headers.forEachIndexed { idx, h ->
            val lc = h.lowercase(Locale.US)
            when {
                lc.contains("वस्तू") || lc.contains("item") -> nameCol = idx
                lc.contains("मागील") || lc.contains("opening") -> opCol = idx
                lc.contains("प्राप्त") || lc.contains("received") -> recCol = idx
            }
        }
        if (nameCol == -1) return emptyMap()
        val result = mutableMapOf<String, PoshanStockEntry>()
        rows.forEach { row ->
            val itemName = row.getOrNull(nameCol)?.trim().orEmpty()
            val itemDef = POSHAN_ITEMS.find { itemName.contains(it.name) || itemName.equals(it.key, ignoreCase = true) }
            if (itemDef != null) {
                val op = normalizeDigits(row.getOrNull(opCol).orEmpty()).toDoubleOrNull() ?: 0.0
                val rec = normalizeDigits(row.getOrNull(recCol).orEmpty()).toDoubleOrNull() ?: 0.0
                result[itemDef.key] = PoshanStockEntry(opening = op, received = rec)
            }
        }
        return result
    }

    fun matchHeaderToStudentField(rawHeader: String): String? {
        val h = rawHeader.trim().lowercase(Locale.US)
        if (h.isBlank()) return null

        return when {
            h.contains("अनु") || h.contains("serial") || h == "sr" || h == "sr." -> "serialNo"
            h.contains("रजि") || h.contains("दा.खा") || h.contains("दाखला क्र") || h.contains("reg") || h == "gr" || h == "gr no" || h == "g.r.no" || h == "र.नं." -> "regNo"
            h.contains("पेन") || h.contains("pen") || h.contains("student id") -> "penId"
            h.contains("आधार") || h.contains("aadhar") || h.contains("aadhaar") || h.contains("uid") -> "aadhaar"
            h.contains("अभिवादन") || h.contains("prefix") -> "prefix"
            h.contains("वडिलांचे") || h.contains("वडील") || h.contains("father") -> "fatherName"
            h.contains("आईचे") || h.contains("आई") || h.contains("mother name") || h == "mother" -> "motherName"
            h.contains("विद्यार्थ्याचे") || h.contains("विद्यार्थ्यांचे") || h.contains("विद्यार्थी") || h.contains("student") || h.contains("full name") || h == "नाव" || h == "name" -> "studentName"
            h.contains("पर्यायी") || h.contains("alt") -> "altMobile"
            h.contains("मोबाईल") || h.contains("mobile") || h.contains("phone") || h.contains("whatsapp") || h.contains("संपर्क") -> "parentMobile"
            h.contains("राष्ट्रीय") || h.contains("nationality") -> "nationality"
            h.contains("मातृभाषा") || h.contains("tongue") -> "motherTongue"
            h.contains("धर्म") || h.contains("religion") -> "religion"
            h.contains("पोटजात") || h.contains("subcaste") || h.contains("sub caste") || h.contains("sub-caste") -> "subCaste"
            h.contains("जात") || h.contains("caste") -> "caste"
            h.contains("तालुका") || h.contains("taluka") || h.contains("पं.स") -> "birthTaluka"
            h.contains("जिल्हा") || h.contains("district") || h.contains("जि.प") -> "birthDistrict"
            h.contains("जन्मस्थळ") || h.contains("birth place") || h.contains("birthplace") || h == "place" -> "birthPlace"
            h.contains("अक्षरी") || h.contains("words") -> "dobWords"
            h.contains("जन्म") || h.contains("dob") || h.contains("birth date") || h.contains("date of birth") -> "dobFormatted"
            h.contains("यापूर्वीची इयत्ता") || h.contains("prev class") || h.contains("previous class") -> "prevClass"
            h.contains("यापूर्वीची") || h.contains("मागील शाळा") || h.contains("prev") -> "prevSchool"
            h.contains("प्रवेश दिनांक") || h.contains("दाखल") && h.contains("तारीख") || h.contains("adm date") || h.contains("admission date") -> "admDate"
            h.contains("प्रवेश इयत्ता") || h.contains("adm class") || h.contains("admission class") -> "admClass"
            h.contains("शैक्षणिक") || h.contains("शै.") || h.contains("academic") -> "academicYear"
            h.contains("प्रगती") || h.contains("progress") -> "progress"
            h.contains("वर्तणूक") || h.contains("वर्तणुक") || h.contains("conduct") -> "conduct"
            h.contains("सोडण्याचा") || h.contains("सोडल्याचा") || h.contains("काढण्याची") || h.contains("leave date") || h.contains("leaving") -> "leaveDate"
            h.contains("केव्हापासून") || h.contains("studying") -> "studyingSince"
            h.contains("कारण") || h.contains("reason") -> "leaveReason"
            h.contains("शेरा") || h.contains("remark") -> "remark"
            h.contains("सध्याची") || h.contains("वर्ग") || h.contains("इयत्ता") || h.contains("class") || h == "std" || h == "standard" -> "currentClass"
            else -> null
        }
    }
}
