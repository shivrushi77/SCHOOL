package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.MarathiDateUtils
import com.example.model.DownloadedPdfRecord
import com.example.model.POSHAN_ITEMS
import com.example.model.PoshanMonthData
import com.example.model.PoshanMonthSummary
import com.example.model.StudentRecord
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileExportHelper {

    fun getPdfCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getBackupCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
        return cleaned.ifBlank { "document_${System.currentTimeMillis()}" }
    }

    fun getContentUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun saveFileToDownloads(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Result<Uri> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KanyaShalaSultanpur")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("MediaStore URI तयार करता आला नाही."))
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success(uri)
            } else {
                val appDownloads = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                if (!appDownloads.exists()) appDownloads.mkdirs()
                val dest = File(appDownloads, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                Result.success(getContentUriForFile(context, dest))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = getContentUriForFile(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun openPdfFile(context: Context, file: File) {
        val uri = getContentUriForFile(context, file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: Exception) {
            shareFile(context, file, "application/pdf", "PDF उघडा / शेअर करा")
        }
    }

    fun writeTextToCacheFile(context: Context, subDir: String, fileName: String, content: String): File {
        val dir = if (subDir == "backups") getBackupCacheDir(context) else getPdfCacheDir(context)
        val file = File(dir, fileName)
        file.writeText("\uFEFF$content", Charsets.UTF_8)
        return file
    }

    fun listCachedPdfRecords(context: Context): List<DownloadedPdfRecord> {
        val dir = getPdfCacheDir(context)
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        val fmt = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US)
        return files.map { f ->
            val uri = getContentUriForFile(context, f)
            val category = when {
                f.name.contains("LC", true) || f.name.contains("दाखला", true) -> "शाळा सोडल्याचा दाखला"
                f.name.contains("Bonafide", true) || f.name.contains("बोनाफाईड", true) -> "बोनाफाईड"
                f.name.contains("Nirgam", true) || f.name.contains("निर्गम", true) -> "प्रवेश निर्गम"
                f.name.contains("POSHAN", true) || f.name.contains("पोषण", true) -> "शालेय पोषण आहार"
                f.name.contains("Teacher", true) || f.name.contains("Shikshak", true) || f.name.contains("Namuna", true) -> "शिक्षक अ नमुना"
                f.name.contains("Bhatta", true) || f.name.contains("भत्ता", true) -> "उपस्थिती भत्ता"
                f.name.contains("Jatvar", true) || f.name.contains("जातवार", true) -> "जातवार अहवाल"
                f.name.contains("Arj", true) || f.name.contains("अर्ज", true) -> "एआय अर्ज"
                else -> "शाळा अहवाल"
            }
            DownloadedPdfRecord(
                fileName = f.name,
                title = f.nameWithoutExtension.replace('_', ' '),
                category = category,
                uriString = uri.toString(),
                createdAtLabel = fmt.format(Date(f.lastModified()))
            )
        }
    }

    fun buildStudentsCsv(students: List<StudentRecord>): String {
        val headers = listOf(
            "जनरल रजि. नं.", "अनु.क्र.", "PEN ID", "आधार क्र.", "अभिवादन",
            "विद्यार्थ्याचे नाव", "वडिलांचे नाव", "आईचे नाव", "पालक मोबाईल",
            "पर्यायी मोबाईल", "राष्ट्रीयत्व", "मातृभाषा", "धर्म", "जात", "पोटजात",
            "जन्मस्थळ", "तालुका", "जिल्हा", "जन्मतारीख", "जन्मतारीख अक्षरी",
            "यापूर्वीची शाळा", "प्रवेश दिनांक", "प्रवेश इयत्ता", "सध्याची इयत्ता",
            "शैक्षणिक वर्ष", "प्रगती", "वर्तणूक", "सोडल्याचा दिनांक", "कारण", "शेरा"
        )
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { csvEscape(it) }).append("\n")
        students.forEach { s ->
            val cols = listOf(
                s.regNo, s.serialNo, s.penId, s.aadhaar, s.prefix,
                s.studentName, s.fatherName, s.motherName, s.parentMobile,
                s.altMobile, s.nationality, s.motherTongue, s.religion, s.caste, s.subCaste,
                s.birthPlace, s.birthTaluka, s.birthDistrict, s.dobFormatted, s.dobWords,
                s.prevSchool, s.admDate, s.admClass, s.currentClass,
                s.academicYear, s.progress, s.conduct, s.leaveDate, s.leaveReason, s.remark
            )
            sb.append(cols.joinToString(",") { csvEscape(it) }).append("\n")
        }
        return sb.toString()
    }

    fun buildPoshanCsv(
        monthKey: String,
        monthData: PoshanMonthData,
        summary: PoshanMonthSummary
    ): String {
        val sb = StringBuilder()
        sb.append("अ.क्र.,वस्तूचे नाव,मागील शिल्लक (kg),चालू प्राप्त (kg),एकूण (kg),वापर (kg),अखेर शिल्लक (kg)\n")
        POSHAN_ITEMS.forEachIndexed { idx, it ->
            val st = monthData.stock[it.key]
            val op = st?.opening ?: 0.0
            val rec = st?.received ?: 0.0
            val tot = op + rec
            val used = summary.usedKg[it.key] ?: 0.0
            val rem = tot - used
            sb.append(
                listOf(
                    (idx + 1).toString(),
                    it.name,
                    String.format(Locale.US, "%.3f", op),
                    String.format(Locale.US, "%.3f", rec),
                    String.format(Locale.US, "%.3f", tot),
                    String.format(Locale.US, "%.4f", used),
                    String.format(Locale.US, "%.4f", rem)
                ).joinToString(",") { csvEscape(it) }
            ).append("\n")
        }
        sb.append("\nसारांश,मूल्य\n")
        sb.append("महिना,${csvEscape(monthKey)}\n")
        sb.append("शिजवलेले दिवस,${summary.cookedDays}\n")
        sb.append("एकूण ताट संख्या,${summary.totalPlates}\n")
        sb.append("इंधन व भाजीपाला खर्च,${String.format(Locale.US, "%.2f", summary.totalFund)}\n")
        sb.append("शिल्लक अनुदान,${String.format(Locale.US, "%.2f", summary.remFund)}\n")
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun openWhatsAppMessage(context: Context, rawPhone: String, message: String): Boolean {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 10) return false
        val phone10 = digits.takeLast(10)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = "https://wa.me/91$phone10?text=$encoded"
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSmsComposer(context: Context, phoneNumbers: List<String>, message: String): Boolean {
        val cleanNumbers = phoneNumbers.mapNotNull {
            val d = it.filter { ch -> ch.isDigit() }
            if (d.length >= 10) d.takeLast(10) else null
        }.distinct()
        if (cleanNumbers.isEmpty()) return false
        val target = cleanNumbers.joinToString(",")
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$target")
                putExtra("sms_body", message)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun todayFileStamp(): String = MarathiDateUtils.todayIsoDate()
}
