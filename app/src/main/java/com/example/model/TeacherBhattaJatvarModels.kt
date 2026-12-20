package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class TeacherRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serialNo: String = "1",
    val fullName: String = "",
    val designation: String = "सहाय्यक शिक्षक",
    val currentPostJoinDate: String = "",
    val basicPay: String = "-",
    val caste: String = "",
    val dob: String = "",
    val deptJoinDate: String = "",
    val psArrivalDate: String = "",
    val thisSchoolJoinDate: String = "",
    val prevSchoolPs: String = "",
    val nativePlacePs: String = "",
    val distanceKm: String = "-",
    val eduQualification: String = "",
    val profQualification: String = "",
    val msCit: String = "होय",
    val disabilityType: String = "नाही",
    val interDistrictTransferDate: String = "-",
    val staysAtHq: String = "होय",
    val currentClass: String = "-",
    val lastYearClassResult: String = "-",
    val signatureNote: String = "स्वाक्षरी केली",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "serialNo" to serialNo.ifBlank { "1" }.take(20),
        "fullName" to fullName.ifBlank { "-" }.take(160),
        "designation" to designation.take(100),
        "currentPostJoinDate" to currentPostJoinDate.take(40),
        "basicPay" to basicPay.take(40),
        "caste" to caste.take(80),
        "dob" to dob.take(40),
        "deptJoinDate" to deptJoinDate.take(40),
        "psArrivalDate" to psArrivalDate.take(40),
        "thisSchoolJoinDate" to thisSchoolJoinDate.take(40),
        "prevSchoolPs" to prevSchoolPs.take(200),
        "nativePlacePs" to nativePlacePs.take(160),
        "distanceKm" to distanceKm.take(40),
        "eduQualification" to eduQualification.take(120),
        "profQualification" to profQualification.take(120),
        "msCit" to msCit.take(30),
        "disabilityType" to disabilityType.take(80),
        "interDistrictTransferDate" to interDistrictTransferDate.take(40),
        "staysAtHq" to staysAtHq.take(30),
        "currentClass" to currentClass.take(40),
        "lastYearClassResult" to lastYearClassResult.take(80),
        "signatureNote" to signatureNote.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "serialNo" to serialNo.ifBlank { "1" }.take(20),
        "fullName" to fullName.ifBlank { "-" }.take(160),
        "designation" to designation.take(100),
        "currentPostJoinDate" to currentPostJoinDate.take(40),
        "basicPay" to basicPay.take(40),
        "caste" to caste.take(80),
        "dob" to dob.take(40),
        "deptJoinDate" to deptJoinDate.take(40),
        "psArrivalDate" to psArrivalDate.take(40),
        "thisSchoolJoinDate" to thisSchoolJoinDate.take(40),
        "prevSchoolPs" to prevSchoolPs.take(200),
        "nativePlacePs" to nativePlacePs.take(160),
        "distanceKm" to distanceKm.take(40),
        "eduQualification" to eduQualification.take(120),
        "profQualification" to profQualification.take(120),
        "msCit" to msCit.take(30),
        "disabilityType" to disabilityType.take(80),
        "interDistrictTransferDate" to interDistrictTransferDate.take(40),
        "staysAtHq" to staysAtHq.take(30),
        "currentClass" to currentClass.take(40),
        "lastYearClassResult" to lastYearClassResult.take(80),
        "signatureNote" to signatureNote.take(80),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BhattaEntryRow(
    val id: String = "",
    val studentName: String = "",
    val studentClass: String = "१ ला",
    val caste: String = "",
    val month1Days: Int = 0,
    val month2Days: Int = 0,
    val parentSignature: String = ""
) {
    val totalDays: Int get() = (month1Days + month2Days).coerceAtLeast(0)
    fun payable(ratePerDay: Double): Double = totalDays * ratePerDay

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(80),
        "studentName" to studentName.take(160),
        "studentClass" to studentClass.take(40),
        "caste" to caste.take(80),
        "month1Days" to month1Days.coerceIn(0, 31),
        "month2Days" to month2Days.coerceIn(0, 31),
        "parentSignature" to parentSignature.take(100)
    )
}

@Keep
@IgnoreExtraProperties
data class BhattaRegister(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "सप्टेंबर २०२६ व ऑक्टोबर २०२६",
    val accountHead: String = "VJNT (विमुक्त जाती व भटक्या जमाती)",
    val accountHeadShort: String = "VJNT",
    val month1Label: String = "सप्टेंबर २०२६ दिवस",
    val month2Label: String = "ऑक्टोबर २०२६ दिवस",
    val ratePerDay: Double = 1.0,
    val rows: List<BhattaEntryRow> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalMonth1Days: Int get() = rows.sumOf { it.month1Days }
    val totalMonth2Days: Int get() = rows.sumOf { it.month2Days }
    val grandTotalDays: Int get() = rows.sumOf { it.totalDays }
    val grandTotalPayable: Double get() = grandTotalDays * ratePerDay

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.ifBlank { "उपस्थिती भत्ता" }.take(200),
        "accountHead" to accountHead.ifBlank { "VJNT" }.take(160),
        "accountHeadShort" to accountHeadShort.ifBlank { "VJNT" }.take(40),
        "month1Label" to month1Label.ifBlank { "महिना १ दिवस" }.take(80),
        "month2Label" to month2Label.ifBlank { "महिना २ दिवस" }.take(80),
        "ratePerDay" to ratePerDay.coerceIn(0.0, 500.0),
        "rows" to rows.take(200).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.ifBlank { "उपस्थिती भत्ता" }.take(200),
        "accountHead" to accountHead.ifBlank { "VJNT" }.take(160),
        "accountHeadShort" to accountHeadShort.ifBlank { "VJNT" }.take(40),
        "month1Label" to month1Label.ifBlank { "महिना १ दिवस" }.take(80),
        "month2Label" to month2Label.ifBlank { "महिना २ दिवस" }.take(80),
        "ratePerDay" to ratePerDay.coerceIn(0.0, 500.0),
        "rows" to rows.take(200).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class JatvarCasteRow(
    val className: String = "१ ला",
    val scBoys: Int = 0,
    val scGirls: Int = 0,
    val stBoys: Int = 0,
    val stGirls: Int = 0,
    val ntBoys: Int = 0,
    val ntGirls: Int = 0,
    val vjBoys: Int = 0,
    val vjGirls: Int = 0,
    val obcBoys: Int = 0,
    val obcGirls: Int = 0,
    val openBoys: Int = 0,
    val openGirls: Int = 0
) {
    val totalBoys: Int get() = scBoys + stBoys + ntBoys + vjBoys + obcBoys + openBoys
    val totalGirls: Int get() = scGirls + stGirls + ntGirls + vjGirls + obcGirls + openGirls
    val grandTotal: Int get() = totalBoys + totalGirls

    fun toMap(): Map<String, Any> = mapOf(
        "className" to className.take(40),
        "scBoys" to scBoys.coerceAtLeast(0),
        "scGirls" to scGirls.coerceAtLeast(0),
        "stBoys" to stBoys.coerceAtLeast(0),
        "stGirls" to stGirls.coerceAtLeast(0),
        "ntBoys" to ntBoys.coerceAtLeast(0),
        "ntGirls" to ntGirls.coerceAtLeast(0),
        "vjBoys" to vjBoys.coerceAtLeast(0),
        "vjGirls" to vjGirls.coerceAtLeast(0),
        "obcBoys" to obcBoys.coerceAtLeast(0),
        "obcGirls" to obcGirls.coerceAtLeast(0),
        "openBoys" to openBoys.coerceAtLeast(0),
        "openGirls" to openGirls.coerceAtLeast(0)
    )
}

@Keep
@IgnoreExtraProperties
data class JatvarMinorityRow(
    val className: String = "१ ला",
    val minorityBoys: Int = 0,
    val minorityGirls: Int = 0,
    val remark: String = ""
) {
    val totalMinority: Int get() = minorityBoys + minorityGirls

    fun toMap(): Map<String, Any> = mapOf(
        "className" to className.take(40),
        "minorityBoys" to minorityBoys.coerceAtLeast(0),
        "minorityGirls" to minorityGirls.coerceAtLeast(0),
        "remark" to remark.take(150)
    )
}

@Keep
@IgnoreExtraProperties
data class JatvarReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "जातवार विद्यार्थी संख्या व अल्पसंख्याक अहवाल",
    val academicYear: String = "२०२६-२०२७",
    val noteText: String = "* टीप: अल्पसंख्याक विद्यार्थी मुख्य प्रवर्गांमध्ये समाविष्ट असल्याने एकूण पटसंख्येत दुहेरी बेरीज केलेली नाही.",
    val casteRows: List<JatvarCasteRow> = emptyList(),
    val minorityRows: List<JatvarMinorityRow> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.ifBlank { "जातवार अहवाल" }.take(200),
        "academicYear" to academicYear.ifBlank { "२०२६-२०२७" }.take(40),
        "noteText" to noteText.take(400),
        "casteRows" to casteRows.take(20).map { it.toMap() },
        "minorityRows" to minorityRows.take(20).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.ifBlank { "जातवार अहवाल" }.take(200),
        "academicYear" to academicYear.ifBlank { "२०२६-२०२७" }.take(40),
        "noteText" to noteText.take(400),
        "casteRows" to casteRows.take(20).map { it.toMap() },
        "minorityRows" to minorityRows.take(20).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

// =========================================================================
// SEED DATA FROM ATTACHED REFERENCE PDFs (a nmuna.pdf, bhatta.pdf, jatvar.pdf)
// =========================================================================

val DEFAULT_SEED_TEACHERS = listOf(
    TeacherRecord(
        id = "tch_1",
        serialNo = "1",
        fullName = "सुनंदा भिमराव इंगळे",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "14.12.2023",
        basicPay = "-",
        caste = "महार",
        dob = "27.10.1968",
        deptJoinDate = "20.07.1990",
        psArrivalDate = "-",
        thisSchoolJoinDate = "-",
        prevSchoolPs = "-",
        nativePlacePs = "-",
        distanceKm = "-",
        eduQualification = "B.A. 1967",
        profQualification = "B.Ed 2002",
        msCit = "होय",
        disabilityType = "नाही",
        interDistrictTransferDate = "-",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "-",
        signatureNote = "स्वाक्षरी केली"
    ),
    TeacherRecord(
        id = "tch_2",
        serialNo = "2",
        fullName = "श्री. दिलीप वाघ",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "29.06.1989",
        basicPay = "-",
        caste = "-",
        dob = "29.06.1989",
        deptJoinDate = "14.05.2018",
        psArrivalDate = "14.05.2018",
        thisSchoolJoinDate = "14.05.2018",
        prevSchoolPs = "जि.प.प्रा.शा. धानोरा, लोणार",
        nativePlacePs = "धानोरा, लोणार",
        distanceKm = "-",
        eduQualification = "B.A. 1904",
        profQualification = "-",
        msCit = "होय",
        disabilityType = "नाही",
        interDistrictTransferDate = "16.06.2001",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "100%",
        signatureNote = "स्वाक्षरी केली"
    ),
    TeacherRecord(
        id = "tch_3",
        serialNo = "3",
        fullName = "शिक्षक ३ (मूळ प्रत तपासा)",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "22.07.1992",
        basicPay = "-",
        caste = "-",
        dob = "22.07.1992",
        deptJoinDate = "05.07.1997",
        psArrivalDate = "14.05.2018",
        thisSchoolJoinDate = "14.05.2018",
        prevSchoolPs = "जि.प.म.प्रा. कन्या शाळा, सुलतानपूर",
        nativePlacePs = "सुलतानपूर, लोणार",
        distanceKm = "-",
        eduQualification = "-",
        profQualification = "-",
        msCit = "होय",
        disabilityType = "नाही",
        interDistrictTransferDate = "-",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "100%",
        signatureNote = ""
    ),
    TeacherRecord(
        id = "tch_4",
        serialNo = "4",
        fullName = "श्री. गोपाल रमेश कानुन",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "18.11.1996",
        basicPay = "-",
        caste = "कुणबी",
        dob = "18.11.1996",
        deptJoinDate = "18.05.2018",
        psArrivalDate = "14.05.2018",
        thisSchoolJoinDate = "14.05.2018",
        prevSchoolPs = "क. शाळा, लोणार",
        nativePlacePs = "मेहकर",
        distanceKm = "-",
        eduQualification = "B.A. हिंदी 2002",
        profQualification = "-",
        msCit = "होय",
        disabilityType = "नाही",
        interDistrictTransferDate = "-",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "100%",
        signatureNote = "स्वाक्षरी केली"
    ),
    TeacherRecord(
        id = "tch_5",
        serialNo = "5",
        fullName = "श्री. मनोज वसंतराव खुळे",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "09.10.2001",
        basicPay = "-",
        caste = "-",
        dob = "09.10.2001",
        deptJoinDate = "14.05.2018",
        psArrivalDate = "14.05.2018",
        thisSchoolJoinDate = "14.05.2018",
        prevSchoolPs = "पालापूर, ता. मेहकर",
        nativePlacePs = "मेहकर",
        distanceKm = "-",
        eduQualification = "M.A. 2012",
        profQualification = "-",
        msCit = "होय",
        disabilityType = "नाही",
        interDistrictTransferDate = "-",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "100%",
        signatureNote = "स्वाक्षरी केली"
    ),
    TeacherRecord(
        id = "tch_6",
        serialNo = "6",
        fullName = "शिक्षक ६ (मूळ प्रत तपासा)",
        designation = "सहाय्यक शिक्षक",
        currentPostJoinDate = "21.03.2001",
        basicPay = "-",
        caste = "-",
        dob = "21.03.2001",
        deptJoinDate = "-",
        psArrivalDate = "11.09.2005",
        thisSchoolJoinDate = "-",
        prevSchoolPs = "धानोरा",
        nativePlacePs = "टिटवी, लोणार",
        distanceKm = "-",
        eduQualification = "B.A. 2012",
        profQualification = "-",
        msCit = "नाही",
        disabilityType = "नाही",
        interDistrictTransferDate = "-",
        staysAtHq = "होय",
        currentClass = "-",
        lastYearClassResult = "-",
        signatureNote = ""
    )
)

val DEFAULT_SEED_BHATTA_REGISTERS = listOf(
    BhattaRegister(
        id = "bhatta_vjnt_sep_oct_2026",
        title = "सप्टेंबर २०२६ व ऑक्टोबर २०२६",
        accountHead = "VJNT (विमुक्त जाती व भटक्या जमाती)",
        accountHeadShort = "VJNT",
        month1Label = "सप्टेंबर २०२६ दिवस",
        month2Label = "ऑक्टोबर २०२६ दिवस",
        ratePerDay = 1.0,
        rows = listOf(
            BhattaEntryRow("vj1", "कु. शिवानी रामदास फुलेके", "१ ला", "धनगर", 0, 0),
            BhattaEntryRow("vj2", "ब्रह्मा समाधान कंबळे", "१ ला", "धनगर", 0, 0),
            BhattaEntryRow("vj3", "प्राची विलास राजे", "१ ला", "भेद", 0, 0),
            BhattaEntryRow("vj4", "आरसी लक्ष्मण साखरे", "२ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj5", "रवीता अमोल बिलधे", "२ रा", "केवट", 0, 0),
            BhattaEntryRow("vj6", "स्वरांगी रवि राजे", "२ रा", "भेद", 0, 0),
            BhattaEntryRow("vj7", "पूजा डागमल साखरे", "२ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj8", "प्रची रवि साखरे", "२ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj9", "दिव्या अमोल गायकवाड", "२ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj10", "गंगा पूंजाजी साखरे", "२ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj11", "अक्षरा किशोर शिंदे", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("vj12", "कृष्णाली लक्ष्मण तोतरे", "३ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj13", "तेजस्वरी संभाजी राजे", "३ रा", "भेद", 0, 0),
            BhattaEntryRow("vj14", "समृद्धी ज्ञाननाथ साखरे", "३ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj15", "स्वरा भारत साखरे", "३ रा", "धनगर", 0, 0),
            BhattaEntryRow("vj16", "भाग्यश्री रामदास फुलेके", "४ था", "धनगर", 0, 0)
        )
    ),
    BhattaRegister(
        id = "bhatta_sc_sep_oct_2026",
        title = "सप्टेंबर २०२६ व ऑक्टोबर २०२६",
        accountHead = "SC (अनुसूचित जाती)",
        accountHeadShort = "SC",
        month1Label = "सप्टेंबर २०२६ दिवस",
        month2Label = "ऑक्टोबर २०२६ दिवस",
        ratePerDay = 1.0,
        rows = listOf(
            BhattaEntryRow("sc1", "रुचा संतोष पनाड", "१ ला", "बौद्ध", 0, 0),
            BhattaEntryRow("sc2", "शुभा सचिन मोरे", "१ ला", "बौद्ध", 0, 0),
            BhattaEntryRow("sc3", "समीक्षा आदित्य पनाड", "१ ला", "बौद्ध", 0, 0),
            BhattaEntryRow("sc4", "हर्षिका मंथन धामणे", "१ ला", "मेहतर", 0, 0),
            BhattaEntryRow("sc5", "नंदिनी लक्ष्मण हाळमोठ", "२ रा", "मांग", 0, 0),
            BhattaEntryRow("sc6", "दिव्या दीपक पनाड", "२ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc7", "श्रावणी श्रावण अवचार", "२ रा", "मांग", 0, 0),
            BhattaEntryRow("sc8", "पौर्णिमा संभपाल पनाड", "२ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc9", "प्रगती धुळू जाधव", "२ रा", "महार", 0, 0),
            BhattaEntryRow("sc10", "नंदिनी हत्ता मानवतकर", "२ रा", "मातंग", 0, 0),
            BhattaEntryRow("sc11", "श्रद्धा सचिन बघाटे", "२ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc12", "रक्षा किशन पवार", "२ रा", "फासेपारधी", 0, 0),
            BhattaEntryRow("sc13", "भाग्यश्री माधव अवचार", "३ रा", "मांग", 0, 0),
            BhattaEntryRow("sc14", "ईशानी बळवंत पनाड", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc15", "प्रांजल धनु जाधव", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc16", "रिया मनोज पंदरे", "३ रा", "मांग", 0, 0),
            BhattaEntryRow("sc17", "सांची संभपाल पनाड", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc18", "श्रेय्या संतोष गावले", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc19", "श्रुती संभपाल पनाड", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc20", "वेदिका अमोल पनाड", "३ रा", "बौद्ध", 0, 0),
            BhattaEntryRow("sc21", "शुभांगी हत्ता मानवतकर", "३ रा", "मातंग", 0, 0),
            BhattaEntryRow("sc22", "स्वराजली सिद्धार्थ पनाड", "४ था", "बौद्ध", 0, 0),
            BhattaEntryRow("sc23", "समीक्षा सतीश अवचार", "४ था", "बौद्ध", 0, 0),
            BhattaEntryRow("sc24", "आरोही विकास शेंडगे", "४ था", "बौद्ध", 0, 0),
            BhattaEntryRow("sc25", "आदिती अनिल्य घोंगडे", "४ था", "बौद्ध", 0, 0),
            BhattaEntryRow("sc26", "शुभ्रा राजेश गावले", "४ था", "बौद्ध", 0, 0),
            BhattaEntryRow("sc27", "पल्लवी तानाजी अवचार", "४ था", "मांग", 0, 0),
            BhattaEntryRow("sc28", "पूनम शिवाजी अवचार", "४ था", "मांग", 0, 0),
            BhattaEntryRow("sc29", "शिवानी विजय उबाळे", "४ था", "मांग", 0, 0)
        )
    )
)

val DEFAULT_SEED_JATVAR_REPORTS = listOf(
    JatvarReport(
        id = "jatvar_2026_2027",
        title = "जातवार विद्यार्थी संख्या व अल्पसंख्याक अहवाल",
        academicYear = "२०२६-२०२७",
        casteRows = listOf(
            JatvarCasteRow("१ ला", scBoys = 1, scGirls = 4, stBoys = 0, stGirls = 0, ntBoys = 0, ntGirls = 3, vjBoys = 0, vjGirls = 0, obcBoys = 4, obcGirls = 9, openBoys = 1, openGirls = 1),
            JatvarCasteRow("२ रा", scBoys = 0, scGirls = 7, stBoys = 0, stGirls = 1, ntBoys = 0, ntGirls = 6, vjBoys = 0, vjGirls = 0, obcBoys = 2, obcGirls = 14, openBoys = 0, openGirls = 0),
            JatvarCasteRow("३ रा", scBoys = 0, scGirls = 9, stBoys = 0, stGirls = 0, ntBoys = 0, ntGirls = 5, vjBoys = 0, vjGirls = 0, obcBoys = 1, obcGirls = 17, openBoys = 0, openGirls = 0),
            JatvarCasteRow("४ था", scBoys = 0, scGirls = 8, stBoys = 0, stGirls = 0, ntBoys = 1, ntGirls = 2, vjBoys = 0, vjGirls = 0, obcBoys = 0, obcGirls = 14, openBoys = 0, openGirls = 3)
        ),
        minorityRows = listOf(
            JatvarMinorityRow("१ ला", minorityBoys = 1, minorityGirls = 4, remark = ""),
            JatvarMinorityRow("२ रा", minorityBoys = 0, minorityGirls = 3, remark = ""),
            JatvarMinorityRow("३ रा", minorityBoys = 0, minorityGirls = 6, remark = ""),
            JatvarMinorityRow("४ था", minorityBoys = 0, minorityGirls = 9, remark = "")
        )
    )
)
