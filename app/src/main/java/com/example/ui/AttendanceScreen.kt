package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MarathiDateUtils
import com.example.model.SCHOOL_CLASSES
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.UserRole
import com.example.pdf.FileExportHelper
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolSaffron
import com.example.ui.theme.SchoolTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    students: List<StudentRecord>,
    attendanceDateIso: String,
    attendanceDraft: Map<String, String>,
    absentTemplate: String,
    onBack: () -> Unit,
    onDateChange: (String) -> Unit,
    onToggleAttendance: (String, String) -> Unit,
    onMarkAllPresent: (List<String>) -> Unit,
    onSaveAttendance: (Boolean) -> Unit,
    onSyncToPoshan: () -> Unit,
    onUpdateAbsentTemplate: (String) -> Unit,
    onFormatAbsentMessage: (StudentRecord) -> String,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var classFilter by remember { mutableStateOf("सर्व इयत्ता") }
    var showDatePicker by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (showDatePicker) {
        val dpState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                        onDateChange(iso)
                    }
                    showDatePicker = false
                }) { Text("निवडा") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("रद्द करा") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    val activeStudents = remember(students, classFilter) {
        students.filter { it.leaveDate.isBlank() }
            .filter { classFilter == "सर्व इयत्ता" || it.currentClass == classFilter }
    }
    val total = activeStudents.size
    val presentCount = activeStudents.count { (attendanceDraft[it.id] ?: "P") == "P" }
    val absentStudents = activeStudents.filter { (attendanceDraft[it.id] ?: "P") == "A" }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "दैनिक उपस्थिती व पालक संदेश",
                subtitle = "दि. ${MarathiDateUtils.formatIsoToDDMMYYYY(attendanceDateIso)}",
                userRole = userRole,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Controls & Counters
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.weight(1f).height(52.dp).testTag("attendance_date_button")
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(MarathiDateUtils.formatIsoToDDMMYYYY(attendanceDateIso))
                            }
                            SimpleDropdown(
                                label = "इयत्ता",
                                selected = classFilter,
                                options = listOf("सर्व इयत्ता") + SCHOOL_CLASSES,
                                onSelect = { classFilter = it },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AttendanceCounterBox("एकूण पट", "$total", SchoolNavy, Modifier.weight(1f))
                            AttendanceCounterBox("आज हजर", "$presentCount", SchoolEmerald, Modifier.weight(1f))
                            AttendanceCounterBox("आज गैरहजर", "${absentStudents.size}", Color(0xFFDC2626), Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onMarkAllPresent(activeStudents.map { it.id }) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("सर्व हजर", maxLines = 1)
                            }
                            Button(
                                onClick = { onSaveAttendance(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_attendance_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("सेव्ह करा", maxLines = 1)
                            }
                        }

                        // Intercommunication Button: Send directly to PM POSHAN
                        Button(
                            onClick = { onSaveAttendance(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolSaffron),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_attendance_poshan_button")
                        ) {
                            Icon(Icons.Default.Restaurant, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("सेव्ह करा व शालेय पोषण आहारात पाठवा")
                        }
                    }
                }
            }

            // Student Attendance List
            items(activeStudents, key = { it.id }) { stu ->
                val status = attendanceDraft[stu.id] ?: "P"
                val isPresent = status == "P"
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPresent) Color.White else Color(0xFFFEF2F2)
                    ),
                    border = if (!isPresent) BorderStroke(1.dp, Color(0xFFFCA5A5)) else null,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stu.regNo} • ${stu.studentName}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text(
                                text = "इ. ${stu.currentClass}" + if (stu.parentMobile.isNotBlank()) " • 📱 ${stu.parentMobile}" else " • मोबाईल नाही",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onToggleAttendance(stu.id, "P") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPresent) SchoolEmerald else Color(0xFFE2E8F0),
                                    contentColor = if (isPresent) Color.White else SchoolNavy
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("हजर", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onToggleAttendance(stu.id, "A") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!isPresent) Color(0xFFDC2626) else Color(0xFFE2E8F0),
                                    contentColor = if (!isPresent) Color.White else SchoolNavy
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("गैर", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Absent Message Template & WhatsApp / SMS Alerts
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "📩 गैरहजर पालक WhatsApp व SMS संदेश",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolNavy
                        )
                        OutlinedTextField(
                            value = absentTemplate,
                            onValueChange = onUpdateAbsentTemplate,
                            label = { Text("संदेश नमुना ([नाव], [वर्ग], [तारीख])") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (absentStudents.isEmpty()) {
                            Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SchoolEmerald)
                                    Text("आज कोणीही गैरहजर नाही! सर्व विद्यार्थी हजर आहेत.", color = SchoolEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            absentStudents.forEach { stu ->
                                val msg = onFormatAbsentMessage(stu)
                                Surface(
                                    color = Color(0xFFFFF1F2),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stu.studentName, fontWeight = FontWeight.Bold)
                                            Text("इ. ${stu.currentClass} | 📱 ${stu.parentMobile.ifBlank { "मोबाईल नाही" }}", fontSize = 11.5.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                onClick = {
                                                    if (!FileExportHelper.openWhatsAppMessage(context, stu.parentMobile, msg)) {
                                                        onShowToast("${stu.studentName} चा वैध १० अंकी मोबाईल नोंदवा.")
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Default.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp))
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    if (!FileExportHelper.openSmsComposer(context, listOf(stu.parentMobile), msg)) {
                                                        onShowToast("${stu.studentName} चा वैध १० अंकी मोबाईल नोंदवा.")
                                                    }
                                                },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Default.Sms, contentDescription = "SMS", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val phones = absentStudents.mapNotNull { it.parentMobile.takeIf { m -> m.isNotBlank() } }
                                        val bulkMsg = "सस्नेह नमस्कार, ${profile.schoolName}. आपली पाल्य आज दि. ${MarathiDateUtils.formatIsoToDDMMYYYY(attendanceDateIso)} रोजी शाळेत गैरहजर आहे."
                                        if (!FileExportHelper.openSmsComposer(context, phones, bulkMsg)) {
                                            onShowToast("गैरहजर विद्यार्थ्यांचे मोबाईल क्रमांक उपलब्ध नाहीत.")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bulk SMS")
                                }
                                Button(
                                    onClick = {
                                        val summary = "दि. ${MarathiDateUtils.formatIsoToDDMMYYYY(attendanceDateIso)} गैरहजर यादी:\n" +
                                            absentStudents.joinToString("\n") { "• ${it.studentName} (${it.currentClass})" }
                                        FileExportHelper.sharePlainText(context, "गैरहजर विद्यार्थी यादी", summary)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("यादी शेअर करा")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceCounterBox(label: String, count: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}
