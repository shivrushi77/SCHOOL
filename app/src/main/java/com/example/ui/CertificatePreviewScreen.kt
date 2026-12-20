package com.example.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CertificatePreviewScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    students: List<StudentRecord>,
    selectedStudentIds: List<String>,
    initialCertType: String,
    onBack: () -> Unit,
    onEditStudent: (StudentRecord) -> Unit,
    onGeneratePdf: suspend (String, List<StudentRecord>) -> File?,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit
) {
    val scope = rememberCoroutineScope()
    var certType by remember(initialCertType) { mutableStateOf(initialCertType) }
    var activeStudentId by remember(selectedStudentIds, students) {
        mutableStateOf(selectedStudentIds.firstOrNull() ?: students.firstOrNull()?.id.orEmpty())
    }
    var busyPdf by remember { mutableStateOf(false) }

    val selectedList = remember(students, selectedStudentIds, activeStudentId, certType) {
        if (certType == "nirgam" && selectedStudentIds.size > 1) {
            students.filter { it.id in selectedStudentIds }
        } else {
            val single = students.find { it.id == activeStudentId } ?: students.firstOrNull()
            listOfNotNull(single)
        }
    }
    val currentStudent = selectedList.firstOrNull()

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "दाखले पूर्वावलोकन व PDF",
                subtitle = profile.schoolName,
                userRole = userRole,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Controls Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "lc" to "शाळा सोडल्याचा दाखला",
                            "bonafide" to "बोनाफाईड",
                            "nirgam" to "प्रवेश निर्गम"
                        ).forEach { (key, label) ->
                            val isSel = certType == key
                            Button(
                                onClick = { certType = key },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) SchoolRoyalBlue else Color(0xFFE2E8F0),
                                    contentColor = if (isSel) Color.White else SchoolNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cert_type_$key")
                            ) {
                                Text(label, maxLines = 1, fontSize = 12.sp)
                            }
                        }
                    }

                    if (students.isNotEmpty() && !(certType == "nirgam" && selectedStudentIds.size > 1)) {
                        val stuOptions = students.map { "${it.regNo} - ${it.studentName}" }
                        val selIndex = students.indexOfFirst { it.id == activeStudentId }.coerceAtLeast(0)
                        SimpleDropdown(
                            label = "विद्यार्थी निवडा",
                            selected = stuOptions.getOrElse(selIndex) { "" },
                            options = stuOptions,
                            onSelect = { chosen ->
                                val idx = stuOptions.indexOf(chosen)
                                if (idx >= 0) activeStudentId = students[idx].id
                            }
                        )
                    }

                    // Action Buttons: Open, Download, Share, Edit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = !busyPdf && selectedList.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    busyPdf = true
                                    val f = onGeneratePdf(certType, selectedList)
                                    busyPdf = false
                                    if (f != null) onOpenPdf(f)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("cert_open_pdf_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("पहा", maxLines = 1)
                        }
                        Button(
                            enabled = !busyPdf && selectedList.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    busyPdf = true
                                    val f = onGeneratePdf(certType, selectedList)
                                    busyPdf = false
                                    if (f != null) onDownloadPdf(f)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("cert_download_pdf_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("डाऊनलोड", maxLines = 1)
                        }
                        Button(
                            enabled = !busyPdf && selectedList.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    busyPdf = true
                                    val f = onGeneratePdf(certType, selectedList)
                                    busyPdf = false
                                    if (f != null) onSharePdf(f)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("cert_share_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("शेअर", maxLines = 1)
                        }
                    }

                    if (currentStudent != null) {
                        OutlinedButton(
                            onClick = { onEditStudent(currentStudent) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${currentStudent.studentName} ची माहिती एडिट करा")
                        }
                    }
                }
            }

            // Live Paper Preview matching uploaded PDFs
            if (currentStudent == null) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Text(
                        text = "कृपया प्रथम विद्यार्थी निवडा किंवा नोंदवा.",
                        modifier = Modifier.padding(20.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                when (certType) {
                    "lc" -> LeavingCertificateSheetPreview(profile, currentStudent)
                    "bonafide" -> BonafideSheetPreview(profile, currentStudent)
                    else -> PraveshNirgamSheetPreview(profile, selectedList)
                }
            }
        }
    }
}

@Composable
private fun LeavingCertificateSheetPreview(profile: SchoolProfile, s: StudentRecord) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.5.dp, Color.Black),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("शाळेचे नाव : ${profile.schoolName}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.Black)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("पं.स. ${profile.taluka}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                Text("जि.प. ${profile.district}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("शाळेचा यु.डायस नं. ${profile.udise}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                Text("फोन ${profile.phone}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            }
            Text("ई-मेल ${profile.email}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            HorizontalDivider(thickness = 1.5.dp, color = Color.Black)

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("अनु.क्र. ${s.serialNo}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, Color.Black),
                    color = Color.White
                ) {
                    Text(
                        text = "शाळा सोडल्याचे प्रमाणपत्र",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text("जनरल रजि.नं. ${s.regNo}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            }

            DigitBoxesPreviewRow("१) पेन आय डी", s.penId, 11)
            DigitBoxesPreviewRow("२) आधार कार्ड नं.", s.aadhaar, 12)

            LcLine("३) विद्यार्थ्याचे संपूर्ण नाव", s.studentName)
            LcLine("४) आईचे नाव", "${s.motherName}   ५) राष्ट्रीयत्व - ${s.nationality}   ६) मातृभाषा ${s.motherTongue}")
            LcLine("७) धर्म", "${s.religion}   ८) जात ${s.caste}   ९) पोटजात ${s.subCaste}")
            LcLine("१०) जन्मस्थळ", "${s.birthPlace}   ता. ${s.birthTaluka}   जि. ${s.birthDistrict}")
            LcLine("११) इ.सनाप्रमाणे जन्मदिनांक", "${s.dobFormatted}\nअक्षरी: ${s.dobWords}")
            LcLine("१२) यापूर्वीची शाळा", "${s.prevSchool}   इयत्ता ${s.prevClass}")
            LcLine("१३) प्रवेश दिनांक", "${s.admDate}   इयत्ता ${s.admClass}")
            LcLine("१४) अभ्यासातील प्रगती", "${s.progress}   १५) वर्तणुक ${s.conduct}")
            LcLine("१६) शाळा सोडण्याचा दिनांक", s.leaveDate)
            LcLine("१७) कोणत्या इयत्तेत शिकत होता व केव्हापासून", s.studyingSince)
            LcLine("१८) शाळा सोडण्याचे कारण", s.leaveReason)
            LcLine("१९) शेरा", s.remark)

            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.Black)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "दाखला देण्यात येतो की, वरील माहिती जनरल रजिस्टर नं.१ प्रमाणे आहे.",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Black
                )
            }
            Text("दिनांक - ${s.issueDate}", fontSize = 12.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("वर्गशिक्षक स्वाक्षरी", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                Text("मु.अ.स्वाक्षरी व शिक्का", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            }
            HorizontalDivider(thickness = 1.dp, color = Color.Black)
            Text(
                "टिप :- शाळा सोडल्याचे प्रमाणपत्रामध्ये अनाधिकृतरीत्या बदल केल्यास संबंधितावर कायदेशीर कारवाई करण्यात येईल.",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.Black
            )
        }
    }
}

@Composable
private fun DigitBoxesPreviewRow(label: String, digits: String, count: Int) {
    val clean = digits.filter { it.isDigit() }.padEnd(count, ' ')
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 12.sp, color = Color.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 0 until count) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(1.dp, Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = clean[i].toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun LcLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$label :", fontSize = 12.sp, color = Color.Black)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

@Composable
private fun BonafideSheetPreview(profile: SchoolProfile, s: StudentRecord) {
    val photoBmp = remember(s.photoBase64) {
        if (s.photoBase64.isBlank()) null
        else try {
            val pure = s.photoBase64.substringAfter("base64,", s.photoBase64)
            val bytes = Base64.decode(pure, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) { null }
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Color.Black),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.2.dp, Color.Black)) {
                        Text("बोनाफाईड", fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                    Text("दा.खा.क्रमांक : ${s.regNo}", fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Box(
                    modifier = Modifier
                        .size(width = 80.dp, height = 96.dp)
                        .border(1.dp, Color.Black, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBmp != null) {
                        Image(photoBmp.asImageBitmap(), contentDescription = "विद्यार्थी फोटो", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text("विद्यार्थ्याचा\nफोटो", fontSize = 10.sp, textAlign = TextAlign.Center, color = Color.DarkGray)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.5.dp, Color.Black)) {
                    Text(
                        "जात व जन्मतारीख प्रमाणपत्र",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            Row {
                Text("प्रमाणपत्र देण्यात येते की, कु. ", fontSize = 13.sp, color = Color.Black)
                Text(s.studentName, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textDecoration = TextDecoration.Underline, color = Color.Black)
            }
            Text("${profile.schoolName} हा / ही या शाळेचा विद्यार्थी असून", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            Text("येथे सन ${s.academicYear} ह्या वर्षात वर्ग ${s.currentClass} मध्ये शिकत आहे / होता.", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            val casteStr = if (s.subCaste.isNotBlank()) "${s.caste} (${s.subCaste})" else s.caste
            Text("शाळेच्या दाखल खारीज रजिस्टर नुसार त्याची जात $casteStr", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            Text("ही असून जन्मतारीख (अंकी) ${s.dobFormatted}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            Text("अक्षरी ${s.dobWords}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            Text("आहे. करिता हे प्रमाणपत्र देण्यात येत आहे.", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text("स्थळ : ${s.issuePlace}", fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("दिनांक : ${s.issueDate}", fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Text("मुख्याध्यापक", fontWeight = FontWeight.ExtraBold, color = Color.Black)
            }
        }
    }
}

@Composable
private fun PraveshNirgamSheetPreview(profile: SchoolProfile, list: List<StudentRecord>) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, Color.Gray),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.2.dp, Color.Black)) {
                    Text("प्रवेश निर्गम उतारा", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.Black, modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                }
            }
            Text("शाळेचे नाव : ${profile.schoolName} | ता. ${profile.taluka} | जि. ${profile.district}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)

            // Horizontal Scrollable 14-column table
            val headers = listOf("र.नं.", "नाव", "वडील/आई", "जन्मदिनांक", "जन्मस्थळ", "धर्म/जात", "दाखल दि.", "वर्ग", "सोड. दि.", "वर्ग", "प्रगती", "वर्तणूक", "कारण", "शेरा")
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Row(modifier = Modifier.background(Color(0xFFE2E8F0))) {
                    headers.forEach { h ->
                        Box(modifier = Modifier.width(86.dp).border(1.dp, Color.Black).padding(4.dp)) {
                            Text(h, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = Color.Black)
                        }
                    }
                }
                list.forEach { s ->
                    val vals = listOf(
                        s.regNo, s.studentName, "${s.fatherName}/${s.motherName}",
                        "${s.dobFormatted}\n${s.dobWords}", s.birthPlace,
                        listOf(s.religion, s.caste, s.subCaste).filter { it.isNotBlank() }.joinToString("-"),
                        s.admDate, s.admClass, s.leaveDate, s.currentClass,
                        s.progress, s.conduct, s.leaveReason, s.remark
                    )
                    Row {
                        vals.forEach { v ->
                            Box(modifier = Modifier.width(86.dp).height(64.dp).border(1.dp, Color.Black).padding(4.dp)) {
                                Text(v, fontSize = 9.5.sp, color = Color.Black)
                            }
                        }
                    }
                }
            }

            val first = list.first()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("दिनांक :- ${first.issueDate}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                    Text("ठिकाण :- ${first.issuePlace}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                }
                Text("मुख्याध्यापकाची स्वाक्षरी", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
            }
        }
    }
}
