package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MarathiDateUtils
import com.example.model.SCHOOL_CLASSES
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolSaffron
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SchoolManagementScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    students: List<StudentRecord>,
    editingStudent: StudentRecord?,
    ocrDraftStudents: List<StudentRecord>,
    aiLoading: Boolean,
    importLoading: Boolean = false,
    initialSubTab: Int = 0,
    onBack: () -> Unit,
    onStartNewStudent: () -> Unit,
    onEditStudent: (StudentRecord) -> Unit,
    onClearEditing: () -> Unit,
    onSaveStudent: (StudentRecord, ((String) -> Unit)?) -> Unit,
    onDeleteStudent: (StudentRecord) -> Unit,
    onOpenCertificate: (List<String>, String) -> Unit,
    onAiFillStudent: (String, (StudentRecord) -> Unit) -> Unit,
    onExtractPhotoOcr: (Bitmap) -> Unit,
    onSaveAllOcrStudents: () -> Unit,
    onClearOcrDraft: () -> Unit,
    onImportSheetOrBackupUri: (Uri) -> Unit,
    onImportFromUrlOrText: (String) -> Unit,
    onDownloadSampleSheet: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenBhatta: () -> Unit = {},
    onOpenJatvar: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    var selectedTab by remember(initialSubTab, editingStudent) {
        mutableIntStateOf(if (editingStudent != null) 1 else initialSubTab)
    }
    var searchQuery by remember { mutableStateOf("") }
    val selectedMultiIds = remember { mutableStateListOf<String>() }
    var deleteCandidate by remember { mutableStateOf<StudentRecord?>(null) }

    BackHandler {
        if (selectedTab != 0) {
            selectedTab = 0
            onClearEditing()
        } else {
            onBack()
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("नोंद काढून टाकायची का?") },
            text = { Text("${deleteCandidate!!.studentName} (र.नं. ${deleteCandidate!!.regNo}) ही नोंद कायमची काढली जाईल.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudent(deleteCandidate!!)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("होय, काढून टाका") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("रद्द करा") }
            }
        )
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "शाळा व्यवस्थापन व दाखल खारीज",
                subtitle = "${profile.schoolName} (${students.size} नोंदी)",
                userRole = userRole,
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("export_students_csv_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "रजिस्टर CSV डाऊनलोड", tint = Color.White)
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        onStartNewStudent()
                        selectedTab = 1
                    },
                    containerColor = SchoolRoyalBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_student")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "नवीन विद्यार्थी नोंदवा")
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
                    text = { Text("📚 रजिस्टर यादी (${students.size})", maxLines = 1) },
                    modifier = Modifier.testTag("tab_student_list")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        if (editingStudent == null) onStartNewStudent()
                        selectedTab = 1
                    },
                    text = { Text("✍️ फॉर्म भरा / एडिट", maxLines = 1) },
                    modifier = Modifier.testTag("tab_student_form")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("📷 OCR व शीट", maxLines = 1) },
                    modifier = Modifier.testTag("tab_photo_ocr")
                )
            }

            when (selectedTab) {
                0 -> {
                    val filtered = remember(students, searchQuery) {
                        val q = searchQuery.trim()
                        if (q.isEmpty()) students
                        else students.filter {
                            it.studentName.contains(q, ignoreCase = true) ||
                                it.regNo.contains(q, ignoreCase = true) ||
                                it.currentClass.contains(q, ignoreCase = true) ||
                                it.aadhaar.contains(q, ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("नाव, रजि. नं., इयत्ता किंवा आधार क्र. ने शोधा...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "शोधा") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_search_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenBhatta,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mgmt_open_bhatta_button")
                                ) {
                                    Text("💰 उपस्थिती भत्ता", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = onOpenJatvar,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mgmt_open_jatvar_button")
                                ) {
                                    Text("📊 जातवार अहवाल", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (selectedMultiIds.isNotEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFE0F2FE),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "निवडलेले विद्यार्थी: ${selectedMultiIds.size}",
                                            fontWeight = FontWeight.Bold,
                                            color = SchoolNavy
                                        )
                                        Button(
                                            onClick = { onOpenCertificate(selectedMultiIds.toList(), "nirgam") },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("एकत्रित निर्गम PDF")
                                        }
                                    }
                                }
                            }
                        }

                        items(filtered, key = { it.id }) { stu ->
                            val isChecked = selectedMultiIds.contains(stu.id)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                if (checked) selectedMultiIds.add(stu.id)
                                                else selectedMultiIds.remove(stu.id)
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = SchoolNavy
                                                ) {
                                                    Text(
                                                        text = "र.नं. ${stu.regNo}",
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFDCFCE7)
                                                ) {
                                                    Text(
                                                        text = "इ. ${stu.currentClass}",
                                                        color = SchoolEmerald,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "${stu.prefix} ${stu.studentName}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "आई: ${stu.motherName} | ज.दि.: ${stu.dobFormatted} | जात: ${stu.caste} ${stu.subCaste}".trim(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (stu.parentMobile.isNotBlank()) {
                                                Text(
                                                    text = "📱 ${stu.parentMobile}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SchoolTeal,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Action buttons: LC, Bonafide, Nirgam, Edit, Delete
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onOpenCertificate(listOf(stu.id), "lc") },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("दाखला", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        FilledTonalButton(
                                            onClick = { onOpenCertificate(listOf(stu.id), "bonafide") },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("बोनाफाईड", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        FilledTonalButton(
                                            onClick = { onOpenCertificate(listOf(stu.id), "nirgam") },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("निर्गम", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(
                                            onClick = {
                                                onEditStudent(stu)
                                                selectedTab = 1
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "एडिट करा", tint = SchoolRoyalBlue)
                                        }
                                        IconButton(
                                            onClick = { deleteCandidate = stu },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "हटवा", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }

                1 -> {
                    StudentEditForm(
                        student = editingStudent ?: StudentRecord(
                            regNo = ((students.mapNotNull { it.regNo.toIntOrNull() }.maxOrNull() ?: 3098) + 1).toString(),
                            serialNo = (students.size + 1).toString().padStart(2, '0'),
                            birthTaluka = profile.taluka,
                            birthDistrict = profile.district,
                            issuePlace = profile.kendra
                        ),
                        aiLoading = aiLoading,
                        onAiFillStudent = onAiFillStudent,
                        onSave = { updated, openCert ->
                            onSaveStudent(updated) { savedId ->
                                if (openCert) {
                                    onOpenCertificate(listOf(savedId), "lc")
                                } else {
                                    selectedTab = 0
                                }
                            }
                        },
                        onCancel = {
                            onClearEditing()
                            selectedTab = 0
                        },
                        onShowToast = onShowToast
                    )
                }

                2 -> {
                    RegisterPhotoOcrTab(
                        ocrDraftStudents = ocrDraftStudents,
                        aiLoading = aiLoading,
                        importLoading = importLoading,
                        onExtractPhotoOcr = onExtractPhotoOcr,
                        onSaveAllOcrStudents = {
                            onSaveAllOcrStudents()
                            selectedTab = 0
                        },
                        onClearOcrDraft = onClearOcrDraft,
                        onEditSingle = { stu ->
                            onEditStudent(stu)
                            selectedTab = 1
                        },
                        onImportSheetOrBackupUri = onImportSheetOrBackupUri,
                        onImportFromUrlOrText = onImportFromUrlOrText,
                        onDownloadSampleSheet = onDownloadSampleSheet
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentEditForm(
    student: StudentRecord,
    aiLoading: Boolean,
    onAiFillStudent: (String, (StudentRecord) -> Unit) -> Unit,
    onSave: (StudentRecord, Boolean) -> Unit,
    onCancel: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var regNo by remember(student.id, student.regNo) { mutableStateOf(student.regNo) }
    var serialNo by remember(student.id, student.serialNo) { mutableStateOf(student.serialNo) }
    var penId by remember(student.id, student.penId) { mutableStateOf(student.penId) }
    var aadhaar by remember(student.id, student.aadhaar) { mutableStateOf(student.aadhaar) }
    var prefix by remember(student.id, student.prefix) { mutableStateOf(student.prefix) }
    var studentName by remember(student.id, student.studentName) { mutableStateOf(student.studentName) }
    var fatherName by remember(student.id, student.fatherName) { mutableStateOf(student.fatherName) }
    var motherName by remember(student.id, student.motherName) { mutableStateOf(student.motherName) }
    var parentMobile by remember(student.id, student.parentMobile) { mutableStateOf(student.parentMobile) }
    var altMobile by remember(student.id, student.altMobile) { mutableStateOf(student.altMobile) }
    var nationality by remember(student.id, student.nationality) { mutableStateOf(student.nationality) }
    var motherTongue by remember(student.id, student.motherTongue) { mutableStateOf(student.motherTongue) }
    var religion by remember(student.id, student.religion) { mutableStateOf(student.religion) }
    var caste by remember(student.id, student.caste) { mutableStateOf(student.caste) }
    var subCaste by remember(student.id, student.subCaste) { mutableStateOf(student.subCaste) }
    var birthPlace by remember(student.id, student.birthPlace) { mutableStateOf(student.birthPlace) }
    var birthTaluka by remember(student.id, student.birthTaluka) { mutableStateOf(student.birthTaluka) }
    var birthDistrict by remember(student.id, student.birthDistrict) { mutableStateOf(student.birthDistrict) }
    var dobFormatted by remember(student.id, student.dobFormatted) { mutableStateOf(student.dobFormatted) }
    var dobWords by remember(student.id, student.dobWords) { mutableStateOf(student.dobWords) }
    var prevSchool by remember(student.id, student.prevSchool) { mutableStateOf(student.prevSchool) }
    var prevClass by remember(student.id, student.prevClass) { mutableStateOf(student.prevClass) }
    var admDate by remember(student.id, student.admDate) { mutableStateOf(student.admDate) }
    var admClass by remember(student.id, student.admClass) { mutableStateOf(student.admClass) }
    var academicYear by remember(student.id, student.academicYear) { mutableStateOf(student.academicYear) }
    var progress by remember(student.id, student.progress) { mutableStateOf(student.progress) }
    var conduct by remember(student.id, student.conduct) { mutableStateOf(student.conduct) }
    var leaveDate by remember(student.id, student.leaveDate) { mutableStateOf(student.leaveDate) }
    var currentClass by remember(student.id, student.currentClass) { mutableStateOf(student.currentClass) }
    var studyingSince by remember(student.id, student.studyingSince) { mutableStateOf(student.studyingSince) }
    var leaveReason by remember(student.id, student.leaveReason) { mutableStateOf(student.leaveReason) }
    var remark by remember(student.id, student.remark) { mutableStateOf(student.remark) }
    var issueDate by remember(student.id, student.issueDate) { mutableStateOf(student.issueDate) }
    var issuePlace by remember(student.id, student.issuePlace) { mutableStateOf(student.issuePlace) }
    var photoBase64 by remember(student.id, student.photoBase64) { mutableStateOf(student.photoBase64) }

    var aiVoicePrompt by remember { mutableStateOf("") }
    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) } // dob, adm, leave

    val voiceLauncher = rememberMarathiVoiceLauncher(
        onResult = { spoken ->
            aiVoicePrompt = spoken
            onAiFillStudent(spoken) {}
        },
        onUnavailable = { onShowToast("व्हॉईस इनपुट उपलब्ध नाही; खाली मजकूर लिहा.") }
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val b64 = withContext(Dispatchers.IO) {
                    compressUriToBase64(context.contentResolver.openInputStream(uri)?.readBytes())
                }
                if (b64 != null) {
                    photoBase64 = b64
                    onShowToast("विद्यार्थ्याचा फोटो जोडला गेला!")
                }
            }
        }
    }

    if (activeDatePickerTarget != null) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(millis))
                        when (activeDatePickerTarget) {
                            "dob" -> {
                                dobFormatted = fmt
                                val w = MarathiDateUtils.convertDDMMYYYYToMarathiWords(fmt)
                                if (w.isNotBlank()) dobWords = w
                            }
                            "adm" -> admDate = fmt
                            "leave" -> leaveDate = fmt
                        }
                    }
                    activeDatePickerTarget = null
                }) { Text("निवडा") }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePickerTarget = null }) { Text("रद्द करा") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    fun buildCurrentRecord(): StudentRecord = student.copy(
        regNo = regNo.trim(),
        serialNo = serialNo.trim(),
        penId = penId.filter { it.isDigit() }.take(11),
        aadhaar = aadhaar.filter { it.isDigit() }.take(12),
        prefix = prefix,
        studentName = studentName.trim(),
        fatherName = fatherName.trim(),
        motherName = motherName.trim(),
        parentMobile = parentMobile.filter { it.isDigit() }.take(10),
        altMobile = altMobile.filter { it.isDigit() }.take(10),
        nationality = nationality,
        motherTongue = motherTongue,
        religion = religion,
        caste = caste,
        subCaste = subCaste,
        birthPlace = birthPlace,
        birthTaluka = birthTaluka,
        birthDistrict = birthDistrict,
        dobFormatted = dobFormatted.trim(),
        dobWords = dobWords.trim().ifBlank { MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFormatted) },
        prevSchool = prevSchool,
        prevClass = prevClass,
        admDate = admDate,
        admClass = admClass,
        academicYear = academicYear,
        progress = progress,
        conduct = conduct,
        leaveDate = leaveDate,
        currentClass = currentClass,
        studyingSince = studyingSince.ifBlank { "इयत्ता $currentClass मध्ये जून २०२६ पासून" },
        leaveReason = leaveReason,
        remark = remark,
        issueDate = issueDate,
        issuePlace = issuePlace,
        photoBase64 = photoBase64
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Voice & Text Smart Form Fill
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFEEF2FF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🤖 एआय (AI) व्हॉईस / मजकूर स्मार्ट फॉर्म भरणे",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SchoolNavy
                )
                OutlinedTextField(
                    value = aiVoicePrompt,
                    onValueChange = { aiVoicePrompt = it },
                    placeholder = { Text("उदा. कु. तन्वी सुरेश जाधव, आई सुनंदा, जात मराठा, जन्म १५ ऑगस्ट २०१८, इयत्ता ३ री...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = voiceLauncher,
                        enabled = !aiLoading,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "बोलून भरा")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("बोलून भरा")
                    }
                    Button(
                        onClick = {
                            if (aiVoicePrompt.isNotBlank()) onAiFillStudent(aiVoicePrompt) {}
                            else onShowToast("कृपया विद्यार्थ्याची माहिती बोला किंवा लिहा.")
                        },
                        enabled = !aiLoading,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        if (aiLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI फॉर्म भरा")
                        }
                    }
                }
            }
        }

        // Section 1
        FormSectionCard("१. नोंदणी क्रमांक व ओळखपत्र तपशील") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(regNo, { regNo = it }, label = { Text("जनरल रजि. नं. *") }, modifier = Modifier.weight(1f))
                OutlinedTextField(serialNo, { serialNo = it }, label = { Text("अनु. क्र.") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                value = penId,
                onValueChange = { penId = it.filter { ch -> ch.isDigit() }.take(11) },
                label = { Text("१) पेन आय डी (PEN ID - ११ अंकी)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = aadhaar,
                onValueChange = { aadhaar = it.filter { ch -> ch.isDigit() }.take(12) },
                label = { Text("२) आधार कार्ड नं. (१२ अंकी)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 2
        FormSectionCard("२. विद्यार्थ्याची वैयक्तिक माहिती") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdown("अभिवादन", prefix, listOf("कु.", "श्री.", "श्री / कु."), { prefix = it }, Modifier.weight(0.35f))
                OutlinedTextField(studentName, { studentName = it }, label = { Text("३) विद्यार्थ्याचे संपूर्ण नाव *") }, modifier = Modifier.weight(0.65f))
            }
            OutlinedTextField(fatherName, { fatherName = it }, label = { Text("वडिलांचे संपूर्ण नाव") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(motherName, { motherName = it }, label = { Text("४) आईचे नाव *") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = parentMobile,
                    onValueChange = { parentMobile = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("पालक WhatsApp क्र.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = altMobile,
                    onValueChange = { altMobile = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("पर्यायी मोबाईल") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nationality, { nationality = it }, label = { Text("५) राष्ट्रीयत्व") }, modifier = Modifier.weight(1f))
                OutlinedTextField(motherTongue, { motherTongue = it }, label = { Text("६) मातृभाषा") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(religion, { religion = it }, label = { Text("७) धर्म") }, modifier = Modifier.weight(1f))
                OutlinedTextField(caste, { caste = it }, label = { Text("८) जात") }, modifier = Modifier.weight(1f))
                OutlinedTextField(subCaste, { subCaste = it }, label = { Text("९) पोटजात") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(birthPlace, { birthPlace = it }, label = { Text("१०) जन्मस्थळ") }, modifier = Modifier.weight(1f))
                OutlinedTextField(birthTaluka, { birthTaluka = it }, label = { Text("ता.") }, modifier = Modifier.weight(1f))
                OutlinedTextField(birthDistrict, { birthDistrict = it }, label = { Text("जि.") }, modifier = Modifier.weight(1f))
            }
        }

        // Section 3: DOB
        FormSectionCard("३. जन्मदिनांक तपशील (अंकी व आपोआप अक्षरी)") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dobFormatted,
                    onValueChange = { txt ->
                        dobFormatted = txt
                        val w = MarathiDateUtils.convertDDMMYYYYToMarathiWords(txt)
                        if (w.isNotBlank()) dobWords = w
                    },
                    label = { Text("११) जन्मदिनांक (DD/MM/YYYY)") },
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { activeDatePickerTarget = "dob" },
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "तारीख निवडा")
                }
            }
            OutlinedTextField(
                value = dobWords,
                onValueChange = { dobWords = it },
                label = { Text("जन्मदिनांक अक्षरी (आपोआप तयार होते)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 4: Admission & Leaving
        FormSectionCard("४. प्रवेश, प्रगती व शाळा सोडण्याचा तपशील") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(prevSchool, { prevSchool = it }, label = { Text("१२) यापूर्वीची शाळा") }, modifier = Modifier.weight(0.65f))
                OutlinedTextField(prevClass, { prevClass = it }, label = { Text("इयत्ता") }, modifier = Modifier.weight(0.35f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(admDate, { admDate = it }, label = { Text("१३) प्रवेश दिनांक") }, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { activeDatePickerTarget = "adm" }, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "प्रवेश तारीख")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdown("प्रवेश इयत्ता", admClass, SCHOOL_CLASSES, { admClass = it }, Modifier.weight(1f))
                SimpleDropdown(
                    "सध्याची इयत्ता",
                    currentClass,
                    SCHOOL_CLASSES,
                    {
                        currentClass = it
                        studyingSince = "इयत्ता $it मध्ये जून २०२६ पासून"
                    },
                    Modifier.weight(1f)
                )
                OutlinedTextField(academicYear, { academicYear = it }, label = { Text("शै. वर्ष") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdown("१४) प्रगती", progress, listOf("उत्तम", "चांगली", "समाधानकारक", "साधारण"), { progress = it }, Modifier.weight(1f))
                SimpleDropdown("१५) वर्तणूक", conduct, listOf("चांगली", "उत्तम", "समाधानकारक"), { conduct = it }, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(leaveDate, { leaveDate = it }, label = { Text("१६) शाळा सोडण्याचा दिनांक (असल्यास)") }, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { activeDatePickerTarget = "leave" }, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "सोडल्याची तारीख")
                }
            }
            OutlinedTextField(studyingSince, { studyingSince = it }, label = { Text("१७) कोणत्या इयत्तेत शिकत होता व केव्हापासून") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(leaveReason, { leaveReason = it }, label = { Text("१८) शाळा सोडण्याचे कारण") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(remark, { remark = it }, label = { Text("१९) शेरा") }, modifier = Modifier.fillMaxWidth())
        }

        // Section 5: Issue Date & Photo
        FormSectionCard("५. दाखला दिनांक, ठिकाण व फोटो (बोनाफाईडसाठी)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(issueDate, { issueDate = it }, label = { Text("दाखला दिनांक") }, modifier = Modifier.weight(1f))
                OutlinedTextField(issuePlace, { issuePlace = it }, label = { Text("स्थळ") }, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("फोटो निवडा")
                }
                if (photoBase64.isNotBlank()) {
                    Text("फोटो जोडला ✓", color = SchoolEmerald, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { photoBase64 = "" }) { Text("काढा") }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Text("रद्द करा")
            }
            Button(
                onClick = {
                    if (regNo.isBlank() || studentName.isBlank()) {
                        onShowToast("कृपया जनरल रजि. नं. आणि विद्यार्थ्याचे नाव भरा!")
                    } else {
                        onSave(buildCurrentRecord(), false)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                modifier = Modifier.weight(1.2f).height(52.dp).testTag("save_student_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("सेव्ह करा")
            }
            Button(
                onClick = {
                    if (regNo.isBlank() || studentName.isBlank()) {
                        onShowToast("कृपया जनरल रजि. नं. आणि विद्यार्थ्याचे नाव भरा!")
                    } else {
                        onSave(buildCurrentRecord(), true)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                modifier = Modifier.weight(1.2f).height(52.dp)
            ) {
                Icon(Icons.Default.Description, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("सेव्ह व दाखला")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun RegisterPhotoOcrTab(
    ocrDraftStudents: List<StudentRecord>,
    aiLoading: Boolean,
    importLoading: Boolean,
    onExtractPhotoOcr: (Bitmap) -> Unit,
    onSaveAllOcrStudents: () -> Unit,
    onClearOcrDraft: () -> Unit,
    onEditSingle: (StudentRecord) -> Unit,
    onImportSheetOrBackupUri: (Uri) -> Unit,
    onImportFromUrlOrText: (String) -> Unit,
    onDownloadSampleSheet: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sheetUrlOrText by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (bmp != null) {
                    previewBitmap = bmp
                    onExtractPhotoOcr(bmp)
                }
            }
        }
    }

    val sheetAndBackupPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportSheetOrBackupUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "📊 Excel / CSV / Google Sheet किंवा बॅकअप फाईलमधून आणा",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SchoolNavy
                    )
                    Text(
                        text = "तुमच्याकडे विद्यार्थ्यांची माहिती भरलेली Excel (.xlsx / .xls), CSV शीट, Google Sheet लिंक किंवा जुनी JSON बॅकअप फाईल असल्यास येथून थेट अ‍ॅपमध्ये आणा.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            sheetAndBackupPicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/vnd.ms-excel",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/json",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !importLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mgmt_import_sheet_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald)
                    ) {
                        if (importLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("शीट / बॅकअप वाचत आहे...")
                        } else {
                            Icon(Icons.Default.TableChart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("शीट / बॅकअप फाईल निवडा (Excel/CSV/JSON)")
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = sheetUrlOrText,
                        onValueChange = { sheetUrlOrText = it },
                        label = { Text("Google Sheet लिंक किंवा कॉपी केलेला CSV/JSON डेटा") },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("mgmt_sheet_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onImportFromUrlOrText(sheetUrlOrText) },
                            enabled = !importLoading && sheetUrlOrText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("mgmt_import_url_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("लिंक / डेटा आणा", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onDownloadSampleSheet,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mgmt_sample_sheet_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("नमुना शीट", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "📷 जनरल रजिस्टर फोटो OCR स्कॅनर (AI)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SchoolNavy
                    )
                    Text(
                        text = "शाळेच्या दाखल खारीज रजिस्टरच्या पानाचा फोटो निवडा. AI त्यातील सर्व विद्यार्थ्यांची नावे, र.नं., आधार, जन्मदिनांक व जात आपोआप वाचून यादी तयार करेल.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !aiLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_register_photo_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolPurple)
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI फोटो वाचत आहे...")
                        } else {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("रजिस्टर फोटो निवडा व स्कॅन करा")
                        }
                    }

                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "निवडलेला रजिस्टर फोटो",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }

        if (ocrDraftStudents.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ओळखलेल्या नोंदी (${ocrDraftStudents.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onClearOcrDraft) { Text("रद्द करा") }
                        Button(
                            onClick = onSaveAllOcrStudents,
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald)
                        ) { Text("सर्व सेव्ह करा") }
                    }
                }
            }

            items(ocrDraftStudents) { stu ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("र.नं. ${stu.regNo} • ${stu.studentName}", fontWeight = FontWeight.Bold)
                            Text("आई: ${stu.motherName} | ज.दि.: ${stu.dobFormatted} | इ. ${stu.currentClass}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onEditSingle(stu) }) {
                            Icon(Icons.Default.Edit, contentDescription = "एडिट करून सेव्ह करा", tint = SchoolRoyalBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormSectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = SchoolNavy
            )
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun compressUriToBase64(bytes: ByteArray?): String? {
    if (bytes == null) return null
    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val targetW = 240
    val scale = targetW.toFloat() / rawBmp.width.coerceAtLeast(1)
    val targetH = (rawBmp.height * scale).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(rawBmp, targetW, targetH, true)
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
    return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
