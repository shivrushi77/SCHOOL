package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SCHOOL_CLASSES
import com.example.model.SchoolProfile
import com.example.model.TeacherRecord
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun TeachersScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    teachers: List<TeacherRecord>,
    onBack: () -> Unit,
    onSaveTeacher: (TeacherRecord) -> Unit,
    onDeleteTeacher: (TeacherRecord) -> Unit,
    onGeneratePdf: suspend () -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onDownloadAndShareExcel: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<TeacherRecord?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    BackHandler {
        if (selectedTab != 0) {
            selectedTab = 0
            editingTeacher = null
        } else {
            onBack()
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("शिक्षक नोंद काढून टाकायची का?") },
            text = { Text("${deleteCandidate!!.fullName} (अ.क्र. ${deleteCandidate!!.serialNo}) ही नोंद हटवली जाईल.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTeacher(deleteCandidate!!)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("होय, हटवा") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("रद्द करा") }
            }
        )
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "शिक्षक विभाग — अ नमुना",
                subtitle = "${profile.schoolName} (${teachers.size} कार्यरत शिक्षक)",
                userRole = userRole,
                onBack = {
                    if (selectedTab != 0) {
                        selectedTab = 0
                        editingTeacher = null
                    } else {
                        onBack()
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        val nextSr = ((teachers.mapNotNull { it.serialNo.toIntOrNull() }.maxOrNull() ?: teachers.size) + 1).toString()
                        editingTeacher = TeacherRecord(serialNo = nextSr)
                        selectedTab = 1
                    },
                    containerColor = SchoolRoyalBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_teacher")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "नवीन शिक्षक जोडा")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = SchoolNavy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("👨‍🏫 शिक्षक यादी (${teachers.size})", maxLines = 1) },
                    modifier = Modifier.testTag("tab_teacher_list")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        if (editingTeacher == null) {
                            val nextSr = ((teachers.mapNotNull { it.serialNo.toIntOrNull() }.maxOrNull() ?: teachers.size) + 1).toString()
                            editingTeacher = TeacherRecord(serialNo = nextSr)
                        }
                        selectedTab = 1
                    },
                    text = { Text("✍️ अ नमुना फॉर्म", maxLines = 1) },
                    modifier = Modifier.testTag("tab_teacher_form")
                )
            }

            if (selectedTab == 0) {
                val filtered = remember(teachers, searchQuery) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) teachers
                    else teachers.filter {
                        it.fullName.contains(q, true) ||
                            it.designation.contains(q, true) ||
                            it.caste.contains(q, true) ||
                            it.nativePlacePs.contains(q, true)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Export, Print, Excel Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "🖨️ अ नमुना PDF प्रिंट व Excel शीट निर्यात",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SchoolNavy,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGeneratePdf()
                                                busyPdf = false
                                                onOpenPdf(f)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("teacher_print_pdf_button")
                                    ) {
                                        if (busyPdf) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        else {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("प्रिंट", maxLines = 1)
                                        }
                                    }
                                    Button(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGeneratePdf()
                                                busyPdf = false
                                                onDownloadPdf(f)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("teacher_download_pdf_button")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("PDF", maxLines = 1)
                                    }
                                    Button(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGeneratePdf()
                                                busyPdf = false
                                                onSharePdf(f)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("teacher_share_pdf_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("शेअर", maxLines = 1)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onDownloadAndShareExcel,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("teacher_export_excel_button")
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, tint = SchoolEmerald)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("एक्सेल शीट (.xlsx) डाऊनलोड व शेअर करा", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("शिक्षकाचे नाव, हुद्दा, जात किंवा मूळ गाव शोधा...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "शोधा") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("teacher_search_input")
                        )
                    }

                    items(filtered, key = { it.id.ifBlank { it.serialNo + it.fullName } }) { t ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = SchoolNavy) {
                                                Text(
                                                    text = "अ.क्र. ${t.serialNo}",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE0F2FE)) {
                                                Text(
                                                    text = t.designation,
                                                    color = SchoolRoyalBlue,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(t.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingTeacher = t
                                                selectedTab = 1
                                            }
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "एडिट करा", tint = SchoolRoyalBlue)
                                        }
                                        IconButton(onClick = { deleteCandidate = t }) {
                                            Icon(Icons.Default.Delete, contentDescription = "डिलीट करा", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                Text(
                                    text = "जन्मतारीख: ${t.dob.ifBlank { "-" }} | जात: ${t.caste.ifBlank { "-" }} | मूळ पगार: ${t.basicPay.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "पदावर रुजू: ${t.currentPostJoinDate.ifBlank { "-" }} | खात्यात नेमणूक: ${t.deptJoinDate.ifBlank { "-" }} | या शाळेत: ${t.thisSchoolJoinDate.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "पात्रता: ${t.eduQualification.ifBlank { "-" }} ${t.profQualification.takeIf { it.isNotBlank() && it != "-" } ?: ""} | MS-CIT: ${t.msCit} | मुख्यालय: ${t.staysAtHq}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SchoolTeal,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(76.dp)) }
                }
            } else {
                TeacherEditForm(
                    initial = editingTeacher ?: TeacherRecord(serialNo = (teachers.size + 1).toString()),
                    onSave = { updated ->
                        onSaveTeacher(updated)
                        editingTeacher = null
                        selectedTab = 0
                    },
                    onCancel = {
                        editingTeacher = null
                        selectedTab = 0
                    },
                    onShowToast = onShowToast
                )
            }
        }
    }
}

@Composable
private fun TeacherEditForm(
    initial: TeacherRecord,
    onSave: (TeacherRecord) -> Unit,
    onCancel: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var serialNo by remember(initial.id) { mutableStateOf(initial.serialNo) }
    var fullName by remember(initial.id) { mutableStateOf(initial.fullName) }
    var designation by remember(initial.id) { mutableStateOf(initial.designation) }
    var currentPostJoinDate by remember(initial.id) { mutableStateOf(initial.currentPostJoinDate) }
    var basicPay by remember(initial.id) { mutableStateOf(initial.basicPay) }
    var caste by remember(initial.id) { mutableStateOf(initial.caste) }
    var dob by remember(initial.id) { mutableStateOf(initial.dob) }
    var deptJoinDate by remember(initial.id) { mutableStateOf(initial.deptJoinDate) }
    var psArrivalDate by remember(initial.id) { mutableStateOf(initial.psArrivalDate) }
    var thisSchoolJoinDate by remember(initial.id) { mutableStateOf(initial.thisSchoolJoinDate) }
    var prevSchoolPs by remember(initial.id) { mutableStateOf(initial.prevSchoolPs) }
    var nativePlacePs by remember(initial.id) { mutableStateOf(initial.nativePlacePs) }
    var distanceKm by remember(initial.id) { mutableStateOf(initial.distanceKm) }
    var eduQualification by remember(initial.id) { mutableStateOf(initial.eduQualification) }
    var profQualification by remember(initial.id) { mutableStateOf(initial.profQualification) }
    var msCit by remember(initial.id) { mutableStateOf(initial.msCit) }
    var disabilityType by remember(initial.id) { mutableStateOf(initial.disabilityType) }
    var interDistrictTransferDate by remember(initial.id) { mutableStateOf(initial.interDistrictTransferDate) }
    var staysAtHq by remember(initial.id) { mutableStateOf(initial.staysAtHq) }
    var currentClass by remember(initial.id) { mutableStateOf(initial.currentClass) }
    var lastYearClassResult by remember(initial.id) { mutableStateOf(initial.lastYearClassResult) }
    var signatureNote by remember(initial.id) { mutableStateOf(initial.signatureNote) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("१. शिक्षकाची मूळ माहिती (अ नमुना)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(serialNo, { serialNo = it }, label = { Text("अ.क्र.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.3f))
                    OutlinedTextField(fullName, { fullName = it }, label = { Text("शिक्षकाचे पूर्ण नाव *") }, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown("हुद्दा", designation, listOf("सहाय्यक शिक्षक", "मुख्याध्यापक", "पदवीधर शिक्षक", "उपशिक्षक", "केंद्रप्रमुख"), { designation = it }, Modifier.weight(1f))
                    OutlinedTextField(basicPay, { basicPay = it }, label = { Text("मूळ पगार") }, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(caste, { caste = it }, label = { Text("जात") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(dob, { dob = it }, label = { Text("जन्मतारीख") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("२. सेवा व नेमणूक दिनांक तपशील", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(currentPostJoinDate, { currentPostJoinDate = it }, label = { Text("सध्याच्या पदावर रुजू दि.") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(deptJoinDate, { deptJoinDate = it }, label = { Text("खात्यात नेमणूक दि.") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(psArrivalDate, { psArrivalDate = it }, label = { Text("पं.स. आल्याची दि.") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(thisSchoolJoinDate, { thisSchoolJoinDate = it }, label = { Text("या शाळेवर नेमणूक दि.") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(prevSchoolPs, { prevSchoolPs = it }, label = { Text("यापूर्वीची शाळा व पं.स.") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(nativePlacePs, { nativePlacePs = it }, label = { Text("मूळ गाव व पं.स.") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(distanceKm, { distanceKm = it }, label = { Text("अंतर (कि.मी.)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(interDistrictTransferDate, { interDistrictTransferDate = it }, label = { Text("आंतरजिल्हा बदली दि.") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("३. पात्रता, वर्ग व इतर माहिती", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(eduQualification, { eduQualification = it }, label = { Text("शैक्षणिक पात्रता") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(profQualification, { profQualification = it }, label = { Text("व्यावसायिक पात्रता") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown("MS-CIT", msCit, listOf("होय", "नाही"), { msCit = it }, Modifier.weight(1f))
                    SimpleDropdown("मुख्यालय राहतात?", staysAtHq, listOf("होय", "नाही"), { staysAtHq = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(disabilityType, { disabilityType = it }, label = { Text("अपंग प्रकार") }, modifier = Modifier.weight(1f))
                    SimpleDropdown("सध्याचा वर्ग", currentClass, listOf("-") + SCHOOL_CLASSES, { currentClass = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(lastYearClassResult, { lastYearClassResult = it }, label = { Text("गतवर्षीचा वर्ग व निकाल") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(signatureNote, { signatureNote = it }, label = { Text("स्वाक्षरी / शेरा") }, modifier = Modifier.weight(1f))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(50.dp)) {
                Text("रद्द करा")
            }
            Button(
                onClick = {
                    if (fullName.isBlank()) {
                        onShowToast("कृपया शिक्षकाचे पूर्ण नाव भरा!")
                    } else {
                        onSave(
                            initial.copy(
                                serialNo = serialNo.trim().ifBlank { "1" },
                                fullName = fullName.trim(),
                                designation = designation.trim(),
                                currentPostJoinDate = currentPostJoinDate.trim(),
                                basicPay = basicPay.trim().ifBlank { "-" },
                                caste = caste.trim().ifBlank { "-" },
                                dob = dob.trim(),
                                deptJoinDate = deptJoinDate.trim(),
                                psArrivalDate = psArrivalDate.trim(),
                                thisSchoolJoinDate = thisSchoolJoinDate.trim(),
                                prevSchoolPs = prevSchoolPs.trim(),
                                nativePlacePs = nativePlacePs.trim(),
                                distanceKm = distanceKm.trim().ifBlank { "-" },
                                eduQualification = eduQualification.trim(),
                                profQualification = profQualification.trim(),
                                msCit = msCit,
                                disabilityType = disabilityType.trim().ifBlank { "नाही" },
                                interDistrictTransferDate = interDistrictTransferDate.trim().ifBlank { "-" },
                                staysAtHq = staysAtHq,
                                currentClass = currentClass,
                                lastYearClassResult = lastYearClassResult.trim().ifBlank { "-" },
                                signatureNote = signatureNote.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                modifier = Modifier.weight(1.4f).height(50.dp).testTag("save_teacher_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("शिक्षक माहिती सेव्ह करा")
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
