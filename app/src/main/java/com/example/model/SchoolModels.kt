package com.example.model

import androidx.annotation.Keep
import com.example.core.MarathiDateUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    ADMIN,
    TEACHER
}

@Keep
@IgnoreExtraProperties
data class CookInfo(
    val name: String = "",
    val gender: String = "स्त्री",
    val cat: String = "",
    val bpl: String = "नाही",
    val pay: Long = 2500L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "gender" to gender,
        "cat" to cat,
        "bpl" to bpl,
        "pay" to pay
    )
}

@Keep
@IgnoreExtraProperties
data class SchoolProfile(
    @DocumentId val id: String = "school",
    val userId: String = "",
    val schoolName: String = "जिल्हा परिषद मराठी प्राथमिक कन्या शाळा सुलतानपूर",
    val taluka: String = "लोणार",
    val district: String = "बुलढाणा",
    val kendra: String = "सुलतानपूर",
    val udise: String = "27040601902",
    val phone: String = "9823249442",
    val email: String = "kanyaschools@gmail.com",
    val pat1to5: Int = 113,
    val pat6to8: Int = 0,
    val rate1to5: Double = 2.36,
    val rate6to8: Double = 3.54,
    val adminPin: String = "1234",
    val cooks: List<CookInfo> = DEFAULT_COOKS,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "schoolName" to schoolName.take(200),
        "taluka" to taluka.take(100),
        "district" to district.take(100),
        "kendra" to kendra.take(100),
        "udise" to udise.take(30),
        "phone" to phone.take(30),
        "email" to email.take(120),
        "pat1to5" to pat1to5.coerceIn(0, 5000),
        "pat6to8" to pat6to8.coerceIn(0, 5000),
        "rate1to5" to rate1to5.coerceIn(0.0, 1000.0),
        "rate6to8" to rate6to8.coerceIn(0.0, 1000.0),
        "adminPin" to adminPin.take(20),
        "cooks" to cooks.take(20).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val regNo: String = "",
    val serialNo: String = "01",
    val penId: String = "",
    val aadhaar: String = "",
    val prefix: String = "कु.",
    val studentName: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val parentMobile: String = "",
    val altMobile: String = "",
    val nationality: String = "भारतीय",
    val motherTongue: String = "मराठी",
    val religion: String = "हिंदू",
    val caste: String = "कुणबी",
    val subCaste: String = "",
    val birthPlace: String = "सुलतानपूर",
    val birthTaluka: String = "लोणार",
    val birthDistrict: String = "बुलढाणा",
    val dobFormatted: String = "",
    val dobWords: String = "",
    val prevSchool: String = "अंगणवाडी केंद्र सुलतानपूर",
    val prevClass: String = "अंगणवाडी",
    val admDate: String = "",
    val admClass: String = "१ ली",
    val academicYear: String = "२०२६-२०२७",
    val progress: String = "उत्तम",
    val conduct: String = "चांगली",
    val leaveDate: String = "",
    val currentClass: String = "४ थी",
    val studyingSince: String = "",
    val leaveReason: String = "पुढील शिक्षणासाठी",
    val remark: String = "सदर वर्गात शिकत आहे",
    val issueDate: String = MarathiDateUtils.todayDDMMYYYY(),
    val issuePlace: String = "सुलतानपूर",
    val photoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "regNo" to regNo.ifBlank { "0" }.take(40),
        "serialNo" to serialNo.take(30),
        "penId" to penId.take(30),
        "aadhaar" to aadhaar.take(30),
        "prefix" to prefix.take(30),
        "studentName" to studentName.ifBlank { "-" }.take(160),
        "fatherName" to fatherName.take(160),
        "motherName" to motherName.take(160),
        "parentMobile" to parentMobile.take(20),
        "altMobile" to altMobile.take(20),
        "nationality" to nationality.take(60),
        "motherTongue" to motherTongue.take(60),
        "religion" to religion.take(60),
        "caste" to caste.take(80),
        "subCaste" to subCaste.take(80),
        "birthPlace" to birthPlace.take(120),
        "birthTaluka" to birthTaluka.take(100),
        "birthDistrict" to birthDistrict.take(100),
        "dobFormatted" to dobFormatted.take(30),
        "dobWords" to dobWords.take(200),
        "prevSchool" to prevSchool.take(200),
        "prevClass" to prevClass.take(40),
        "admDate" to admDate.take(30),
        "admClass" to admClass.take(40),
        "academicYear" to academicYear.take(40),
        "progress" to progress.take(60),
        "conduct" to conduct.take(60),
        "leaveDate" to leaveDate.take(30),
        "currentClass" to currentClass.take(40),
        "studyingSince" to studyingSince.take(200),
        "leaveReason" to leaveReason.take(200),
        "remark" to remark.take(300),
        "issueDate" to issueDate.take(30),
        "issuePlace" to issuePlace.take(120),
        "photoBase64" to photoBase64.take(250000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "regNo" to regNo.ifBlank { "0" }.take(40),
        "serialNo" to serialNo.take(30),
        "penId" to penId.take(30),
        "aadhaar" to aadhaar.take(30),
        "prefix" to prefix.take(30),
        "studentName" to studentName.ifBlank { "-" }.take(160),
        "fatherName" to fatherName.take(160),
        "motherName" to motherName.take(160),
        "parentMobile" to parentMobile.take(20),
        "altMobile" to altMobile.take(20),
        "nationality" to nationality.take(60),
        "motherTongue" to motherTongue.take(60),
        "religion" to religion.take(60),
        "caste" to caste.take(80),
        "subCaste" to subCaste.take(80),
        "birthPlace" to birthPlace.take(120),
        "birthTaluka" to birthTaluka.take(100),
        "birthDistrict" to birthDistrict.take(100),
        "dobFormatted" to dobFormatted.take(30),
        "dobWords" to dobWords.take(200),
        "prevSchool" to prevSchool.take(200),
        "prevClass" to prevClass.take(40),
        "admDate" to admDate.take(30),
        "admClass" to admClass.take(40),
        "academicYear" to academicYear.take(40),
        "progress" to progress.take(60),
        "conduct" to conduct.take(60),
        "leaveDate" to leaveDate.take(30),
        "currentClass" to currentClass.take(40),
        "studyingSince" to studyingSince.take(200),
        "leaveReason" to leaveReason.take(200),
        "remark" to remark.take(300),
        "issueDate" to issueDate.take(30),
        "issuePlace" to issuePlace.take(120),
        "photoBase64" to photoBase64.take(250000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DailyAttendance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val records: Map<String, String> = emptyMap(),
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "dateKey" to dateKey.take(20),
        "records" to records,
        "presentCount" to presentCount.coerceAtLeast(0),
        "absentCount" to absentCount.coerceAtLeast(0),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class PoshanItemDef(
    val key: String,
    val name: String,
    val unit: String,
    val riceFlag: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PoshanStockEntry(
    val opening: Double = 0.0,
    val received: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "opening" to opening,
        "received" to received
    )
}

@Keep
@IgnoreExtraProperties
data class PoshanDayEntry(
    val day: Int = 1,
    val dow: Int = 1,
    val type: String = "working", // working, govt_holiday, other_holiday, sunday
    val pat: Int = 113,
    val beneficiaries: Int = 0,
    val recipeId: String = "w1d1",
    val savedFlag: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "day" to day,
        "dow" to dow,
        "type" to type,
        "pat" to pat,
        "beneficiaries" to beneficiaries,
        "recipeId" to recipeId,
        "savedFlag" to savedFlag
    )
}

@Keep
@IgnoreExtraProperties
data class PoshanMonthData(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val riceDate: String = "",
    val grocDate: String = "",
    val fundOp: Double = 0.0,
    val fundRec: Double = 0.0,
    val demandDays: Int = 20,
    val stock: Map<String, PoshanStockEntry> = emptyMap(),
    val days: Map<String, PoshanDayEntry> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "monthKey" to monthKey.take(30),
        "riceDate" to riceDate.take(30),
        "grocDate" to grocDate.take(30),
        "fundOp" to fundOp,
        "fundRec" to fundRec,
        "demandDays" to demandDays,
        "stock" to stock.mapValues { it.value.toMap() },
        "days" to days.mapValues { it.value.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PoshanRecipe(
    val id: String = "w1d1",
    val week: Int = 1,
    val dow: Int = 1,
    val name: String = "",
    val mainPulses: List<String> = emptyList(),
    val p1: Map<String, Double> = emptyMap(),
    val p2: Map<String, Double> = emptyMap()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "week" to week,
        "dow" to dow,
        "name" to name,
        "mainPulses" to mainPulses,
        "p1" to p1,
        "p2" to p2
    )
}

@Keep
@IgnoreExtraProperties
data class PoshanConfig(
    @DocumentId val id: String = "master",
    val userId: String = "",
    val weekPattern: String = "alt_13_24", // alt_13_24, same_all, custom_manual
    val masterNorms1to5: Map<String, Double> = DEFAULT_NORMS_1_TO_5,
    val masterNorms6to8: Map<String, Double> = DEFAULT_NORMS_6_TO_8,
    val recipes: List<PoshanRecipe> = DEFAULT_RECIPES,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "weekPattern" to weekPattern.take(40),
        "masterNorms1to5" to masterNorms1to5,
        "masterNorms6to8" to masterNorms6to8,
        "recipes" to recipes.take(30).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CustomReportColumn(
    val key: String = "",
    val label: String = "",
    val fieldType: String = "text" // text, number, date
) {
    fun toMap(): Map<String, Any> = mapOf(
        "key" to key,
        "label" to label,
        "fieldType" to fieldType
    )
}

@Keep
@IgnoreExtraProperties
data class CustomReportTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "सामान्य",
    val orientation: String = "portrait", // portrait or landscape
    val dataSource: String = "custom", // students, attendance, poshan, combined, custom
    val headerNote: String = "",
    val footerLeft: String = "वर्गशिक्षक स्वाक्षरी",
    val footerRight: String = "मुख्याध्यापक स्वाक्षरी व शिक्का",
    val columns: List<CustomReportColumn> = emptyList(),
    val rows: List<Map<String, String>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.ifBlank { "अहवाल" }.take(200),
        "subtitle" to subtitle.take(250),
        "category" to category.take(80),
        "orientation" to if (orientation == "landscape") "landscape" else "portrait",
        "dataSource" to dataSource.take(60),
        "headerNote" to headerNote.take(500),
        "footerLeft" to footerLeft.take(150),
        "footerRight" to footerRight.take(150),
        "columns" to columns.take(25).map { it.toMap() },
        "rows" to rows.take(150),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.ifBlank { "अहवाल" }.take(200),
        "subtitle" to subtitle.take(250),
        "category" to category.take(80),
        "orientation" to if (orientation == "landscape") "landscape" else "portrait",
        "dataSource" to dataSource.take(60),
        "headerNote" to headerNote.take(500),
        "footerLeft" to footerLeft.take(150),
        "footerRight" to footerRight.take(150),
        "columns" to columns.take(25).map { it.toMap() },
        "rows" to rows.take(150),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SavedApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val recipient: String = "",
    val subject: String = "",
    val bodyText: String = "",
    val category: String = "अर्ज",
    val relatedStudentName: String = "",
    val issueDate: String = MarathiDateUtils.todayDDMMYYYY(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.ifBlank { "अर्ज" }.take(200),
        "recipient" to recipient.take(250),
        "subject" to subject.ifBlank { title.ifBlank { "विषय" } }.take(300),
        "bodyText" to bodyText.ifBlank { "-" }.take(20000),
        "category" to category.take(80),
        "relatedStudentName" to relatedStudentName.take(160),
        "issueDate" to issueDate.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val noticeDate: String = MarathiDateUtils.todayDDMMYYYY(),
    val category: String = "सूचना",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.ifBlank { "सूचना" }.take(200),
        "content" to content.ifBlank { "-" }.take(5000),
        "noticeDate" to noticeDate.take(40),
        "category" to category.take(60),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class DownloadedPdfRecord(
    val fileName: String,
    val title: String,
    val category: String,
    val uriString: String,
    val createdAtLabel: String
)

data class PoshanMonthSummary(
    val cookedDays: Int,
    val workingDays: Int,
    val totalPlates: Int,
    val totalFund: Double,
    val usedKg: Map<String, Double>,
    val remRice: Double,
    val remFund: Double
)

// =========================================================================
// AUTHORITATIVE DEFAULTS (EXACTLY MATCHING UPLOADED HTML & PDF TEMPLATES)
// =========================================================================

val POSHAN_ITEMS = listOf(
    PoshanItemDef("rice", "तांदूळ", "kg", riceFlag = true),
    PoshanItemDef("moongDal", "मुंगडाळ", "g"),
    PoshanItemDef("turDal", "तूर डाळ", "g"),
    PoshanItemDef("masoorDal", "मसूर डाळ", "g"),
    PoshanItemDef("matki", "मटकी", "g"),
    PoshanItemDef("wholeMoong", "मूग", "g"),
    PoshanItemDef("chawli", "चवळी", "g"),
    PoshanItemDef("harbhara", "हरभरा", "g"),
    PoshanItemDef("watana", "वाटाणा", "g"),
    PoshanItemDef("soyaWadi", "सोया वडी", "g"),
    PoshanItemDef("jeera", "जिरे", "g"),
    PoshanItemDef("mohari", "मोहरी", "g"),
    PoshanItemDef("halad", "हळद", "g"),
    PoshanItemDef("masala", "मसाला", "g"),
    PoshanItemDef("oil", "तेल", "g"),
    PoshanItemDef("salt", "मीठ", "g")
)

val COMMON_NORM_KEYS = listOf("rice", "salt", "halad", "masala", "mohari", "oil", "jeera")
val PULSE_NORM_KEYS = listOf("watana", "harbhara", "chawli", "turDal", "wholeMoong", "matki", "masoorDal", "moongDal", "soyaWadi")

val DEFAULT_NORMS_1_TO_5 = mapOf(
    "rice" to 100.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1,
    "watana" to 20.0, "harbhara" to 20.0, "chawli" to 20.0, "turDal" to 10.0, "wholeMoong" to 10.0,
    "matki" to 20.0, "masoorDal" to 20.0, "moongDal" to 20.0, "soyaWadi" to 20.0
)

val DEFAULT_NORMS_6_TO_8 = mapOf(
    "rice" to 150.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1,
    "watana" to 30.0, "harbhara" to 30.0, "chawli" to 30.0, "turDal" to 15.0, "wholeMoong" to 15.0,
    "matki" to 30.0, "masoorDal" to 30.0, "moongDal" to 30.0, "soyaWadi" to 30.0
)

val DEFAULT_RECIPES = listOf(
    PoshanRecipe("w1d1", 1, 1, "व्हेजिटेबल पुलाव", listOf("watana"),
        mapOf("rice" to 100.0, "watana" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "watana" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w1d2", 1, 2, "चवळी खिचडी", listOf("chawli"),
        mapOf("rice" to 100.0, "chawli" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "chawli" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w1d3", 1, 3, "मटार पुलाव", listOf("watana"),
        mapOf("rice" to 100.0, "watana" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "watana" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w1d4", 1, 4, "मुग शेवगा वरण भात", listOf("turDal", "wholeMoong"),
        mapOf("rice" to 100.0, "turDal" to 10.0, "wholeMoong" to 10.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "turDal" to 15.0, "wholeMoong" to 15.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w1d5", 1, 5, "सोयाबीन वडी पुलाव", listOf("soyaWadi"),
        mapOf("rice" to 100.0, "soyaWadi" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "soyaWadi" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w1d6", 1, 6, "मसुरी पुलाव", listOf("masoorDal"),
        mapOf("rice" to 100.0, "masoorDal" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "masoorDal" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d1", 2, 1, "मोड आलेल्या मटकीची उसळ व भात", listOf("matki"),
        mapOf("rice" to 100.0, "matki" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "matki" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d2", 2, 2, "मसाले भात", listOf("watana"),
        mapOf("rice" to 100.0, "watana" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "watana" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d3", 2, 3, "चवळी खिचडी (२रा आठवडा)", listOf("chawli"),
        mapOf("rice" to 100.0, "chawli" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "chawli" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d4", 2, 4, "व्हेजिटेबल पुलाव (२रा आठवडा)", listOf("watana"),
        mapOf("rice" to 100.0, "watana" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "watana" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d5", 2, 5, "चणा / हरभरा पुलाव", listOf("harbhara"),
        mapOf("rice" to 100.0, "harbhara" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "harbhara" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1)),
    PoshanRecipe("w2d6", 2, 6, "मुगदाळ खिचडी", listOf("moongDal"),
        mapOf("rice" to 100.0, "moongDal" to 20.0, "salt" to 1.3, "halad" to 0.15, "masala" to 1.4, "mohari" to 0.1, "oil" to 5.0, "jeera" to 0.1),
        mapOf("rice" to 150.0, "moongDal" to 30.0, "salt" to 1.4, "halad" to 0.3, "masala" to 2.2, "mohari" to 0.1, "oil" to 7.5, "jeera" to 0.1))
)

val DEFAULT_COOKS = listOf(
    CookInfo("सौ. मंदा सुभाष गायकवाड", "स्त्री", "NT", "होय", 2500L),
    CookInfo("सौ. मंगला समाधान धांडे", "स्त्री", "OBC", "नाही", 2500L)
)

val DEFAULT_SEED_STUDENTS = listOf(
    StudentRecord(
        id = "reg_3095",
        regNo = "3095",
        serialNo = "01",
        penId = "20232704060",
        aadhaar = "656047751434",
        prefix = "कु.",
        studentName = "भाग्यश्री रामदास फलके",
        fatherName = "रामदास फलके",
        motherName = "मंगला",
        parentMobile = "9823249442",
        nationality = "भारतीय",
        motherTongue = "मराठी",
        religion = "हिंदू",
        caste = "कुणबी",
        subCaste = "धनगर",
        birthPlace = "सुलतानपूर",
        birthTaluka = "लोणार",
        birthDistrict = "बुलढाणा",
        dobFormatted = "23/04/2017",
        dobWords = "तेवीस एप्रिल दोन हजार सतरा",
        prevSchool = "नवीन",
        prevClass = "पहिली",
        admDate = "28/06/2023",
        admClass = "१ ली",
        academicYear = "२०२६-२०२७",
        progress = "उत्तम",
        conduct = "चांगली",
        leaveDate = "",
        currentClass = "४ थी",
        studyingSince = "इयत्ता ४ थी (चौथी) मध्ये जून २०२६ पासून",
        leaveReason = "पुढील शिक्षणासाठी",
        remark = "सदर वर्गात शिकत आहे",
        issueDate = "14/12/2026",
        issuePlace = "सुलतानपूर"
    ),
    StudentRecord(
        id = "reg_3096",
        regNo = "3096",
        serialNo = "02",
        penId = "20232704060",
        aadhaar = "635104345013",
        prefix = "कु.",
        studentName = "राधिका अनंता खरात",
        fatherName = "अनंता खरात",
        motherName = "शिवकन्या",
        parentMobile = "",
        nationality = "भारतीय",
        motherTongue = "मराठी",
        religion = "हिंदू",
        caste = "कुणबी",
        subCaste = "",
        birthPlace = "सुलतानपूर",
        birthTaluka = "लोणार",
        birthDistrict = "बुलढाणा",
        dobFormatted = "05/05/2017",
        dobWords = "पाच मे दोन हजार सतरा",
        prevSchool = "नवीन",
        prevClass = "पहिली",
        admDate = "28/06/2023",
        admClass = "१ ली",
        academicYear = "२०२६-२०२७",
        progress = "समाधानकारक",
        conduct = "चांगली",
        leaveDate = "05/02/2024",
        currentClass = "१ ली",
        studyingSince = "इयत्ता १ ली (पहिली) मध्ये जून २०२३ पासून",
        leaveReason = "पालकांच्या विनंतीवरून",
        remark = "दाखला दिला सबब कमी केले दि. २२/०२/२४",
        issueDate = "14/12/2026",
        issuePlace = "सुलतानपूर"
    ),
    StudentRecord(
        id = "reg_3097",
        regNo = "3097",
        serialNo = "03",
        penId = "20232704060",
        aadhaar = "817709578740",
        prefix = "कु.",
        studentName = "मानवी ओम भानापुरे",
        fatherName = "ओम भानापुरे",
        motherName = "वर्षा",
        parentMobile = "",
        nationality = "भारतीय",
        motherTongue = "मराठी",
        religion = "हिंदू",
        caste = "कुणबी",
        subCaste = "",
        birthPlace = "सुलतानपूर",
        birthTaluka = "लोणार",
        birthDistrict = "बुलढाणा",
        dobFormatted = "27/11/2017",
        dobWords = "सत्तावीस नोव्हेंबर दोन हजार सतरा",
        prevSchool = "नवीन",
        prevClass = "पहिली",
        admDate = "28/06/2023",
        admClass = "१ ली",
        academicYear = "२०२६-२०२७",
        progress = "उत्तम",
        conduct = "चांगली",
        leaveDate = "",
        currentClass = "४ थी",
        studyingSince = "इयत्ता ४ थी (चौथी) मध्ये जून २०२६ पासून",
        leaveReason = "पुढील शिक्षणासाठी",
        remark = "सदर वर्गात शिकत आहे",
        issueDate = "14/12/2026",
        issuePlace = "सुलतानपूर"
    ),
    StudentRecord(
        id = "reg_3098",
        regNo = "3098",
        serialNo = "04",
        penId = "20232704060",
        aadhaar = "207711962148",
        prefix = "कु.",
        studentName = "रोशनी रविंद्र सोनुने",
        fatherName = "रविंद्र सोनुने",
        motherName = "पुजा",
        parentMobile = "",
        nationality = "भारतीय",
        motherTongue = "मराठी",
        religion = "हिंदू",
        caste = "माळी",
        subCaste = "",
        birthPlace = "सुलतानपूर",
        birthTaluka = "लोणार",
        birthDistrict = "बुलढाणा",
        dobFormatted = "27/08/2017",
        dobWords = "सत्तावीस ऑगस्ट दोन हजार सतरा",
        prevSchool = "नवीन",
        prevClass = "पहिली",
        admDate = "28/06/2023",
        admClass = "१ ली",
        academicYear = "२०२६-२०२७",
        progress = "उत्तम",
        conduct = "चांगली",
        leaveDate = "",
        currentClass = "४ थी",
        studyingSince = "इयत्ता ४ थी (चौथी) मध्ये जून २०२६ पासून",
        leaveReason = "पुढील शिक्षणासाठी",
        remark = "सदर वर्गात शिकत आहे",
        issueDate = "14/12/2026",
        issuePlace = "सुलतानपूर"
    )
)

val SCHOOL_CLASSES = listOf("१ ली", "२ री", "३ री", "४ थी", "५ वी", "६ वी", "७ वी", "८ वी")
