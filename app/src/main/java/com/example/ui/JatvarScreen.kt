package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.JatvarCasteRow
import com.example.model.JatvarMinorityRow
import com.example.model.JatvarReport
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun JatvarScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    reports: List<JatvarReport>,
    students: List<StudentRecord>,
    onBack: () -> Unit,
    onSaveReport: (JatvarReport) -> Unit,
    onDeleteReport: (JatvarReport) -> Unit,
    onGeneratePdf: suspend (JatvarReport) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onDownloadAndShareExcel: (JatvarReport) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeId by remember { mutableStateOf(reports.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(reports) {
        if (reports.isNotEmpty() && reports.none { it.id == activeId }) {
            activeId = reports.first().id
        }
    }
    val activeReport = reports.firstOrNull { it.id == activeId } ?: reports.firstOrNull()

    var editingHeader by remember { mutableStateOf<JatvarReport?>(null) }
    var editingCasteIdx by remember { mutableStateOf<Int?>(null) }
    var editingMinorityIdx by remember { mutableStateOf<Int?>(null) }
    var deleteConfirm by remember { mutableStateOf<JatvarReport?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (deleteConfirm != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("जातवार अहवाल हटवायचा का?") },
            text = { Text("${deleteConfirm!!.title} (${deleteConfirm!!.academicYear}) हा अहवाल काढून टाकला जाईल.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReport(deleteConfirm!!)
                        deleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("हटवा") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = null }) { Text("रद्द करा") } }
        )
    }

    if (editingHeader != null) {
        JatvarHeaderDialog(
            initial = editingHeader!!,
            onConfirm = { updated ->
                onSaveReport(updated)
                activeId = updated.id
                editingHeader = null
            },
            onDismiss = { editingHeader = null }
        )
    }

    if (editingCasteIdx != null && activeReport != null) {
        val idx = editingCasteIdx!!
        val initialRow = activeReport.casteRows.getOrNull(idx) ?: JatvarCasteRow(className = "५ वी")
        JatvarCasteRowEditDialog(
            initial = initialRow,
            canDelete = idx in activeReport.casteRows.indices && activeReport.casteRows.size > 1,
            onConfirm = { updated ->
                val list = activeReport.casteRows.toMutableList()
                if (idx in list.indices) list[idx] = updated else list.add(updated)
                onSaveReport(activeReport.copy(casteRows = list))
                editingCasteIdx = null
            },
            onDeleteRow = {
                val list = activeReport.casteRows.toMutableList()
                if (idx in list.indices) list.removeAt(idx)
                onSaveReport(activeReport.copy(casteRows = list))
                editingCasteIdx = null
            },
            onDismiss = { editingCasteIdx = null }
        )
    }

    if (editingMinorityIdx != null && activeReport != null) {
        val idx = editingMinorityIdx!!
        val initialRow = activeReport.minorityRows.getOrNull(idx) ?: JatvarMinorityRow(className = "५ वी")
        JatvarMinorityRowEditDialog(
            initial = initialRow,
            canDelete = idx in activeReport.minorityRows.indices && activeReport.minorityRows.size > 1,
            onConfirm = { updated ->
                val list = activeReport.minorityRows.toMutableList()
                if (idx in list.indices) list[idx] = updated else list.add(updated)
                onSaveReport(activeReport.copy(minorityRows = list))
                editingMinorityIdx = null
            },
            onDeleteRow = {
                val list = activeReport.minorityRows.toMutableList()
                if (idx in list.indices) list.removeAt(idx)
                onSaveReport(activeReport.copy(minorityRows = list))
                editingMinorityIdx = null
            },
            onDismiss = { editingMinorityIdx = null }
        )
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "जातवार व अल्पसंख्याक अहवाल",
                subtitle = "${profile.schoolName} • शैक्षणिक पटसंख्या",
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Switcher + Create New Report
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    reports.forEach { rep ->
                        FilterChip(
                            selected = activeReport?.id == rep.id,
                            onClick = { activeId = rep.id },
                            label = { Text(rep.academicYear, fontWeight = FontWeight.Bold) }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            editingHeader = JatvarReport(
                                id = "jatvar_${System.currentTimeMillis()}",
                                academicYear = "२०२७-२०२८",
                                casteRows = listOf(
                                    JatvarCasteRow("१ ला"),
                                    JatvarCasteRow("२ रा"),
                                    JatvarCasteRow("३ रा"),
                                    JatvarCasteRow("४ था")
                                ),
                                minorityRows = listOf(
                                    JatvarMinorityRow("१ ला"),
                                    JatvarMinorityRow("२ रा"),
                                    JatvarMinorityRow("३ रा"),
                                    JatvarMinorityRow("४ था")
                                )
                            )
                        },
                        modifier = Modifier.height(48.dp).testTag("create_jatvar_report_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("नवीन अहवाल बनवा")
                    }
                }
            }

            if (activeReport != null) {
                // Header Summary & Export Controls
                item {
                    val totBoys = activeReport.casteRows.sumOf { it.totalBoys }
                    val totGirls = activeReport.casteRows.sumOf { it.totalGirls }
                    val grandTot = activeReport.casteRows.sumOf { it.grandTotal }
                    val totMinority = activeReport.minorityRows.sumOf { it.totalMinority }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${activeReport.title} (${activeReport.academicYear})", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                                }
                                Row {
                                    IconButton(onClick = { editingHeader = activeReport }) {
                                        Icon(Icons.Default.Edit, contentDescription = "अहवाल शीर्षक एडिट", tint = SchoolRoyalBlue)
                                    }
                                    if (reports.size > 1) {
                                        IconButton(onClick = { deleteConfirm = activeReport }) {
                                            Icon(Icons.Default.Delete, contentDescription = "अहवाल हटवा", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }

                            Surface(color = Color(0xFFF0FDF4), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatCol("मुले", "$totBoys", SchoolRoyalBlue)
                                    StatCol("मुली", "$totGirls", SchoolPurple)
                                    StatCol("एकूण पट", "$grandTot", SchoolEmerald)
                                    StatCol("अल्पसंख्याक", "$totMinority", SchoolTeal)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    enabled = !busyPdf,
                                    onClick = {
                                        scope.launch {
                                            busyPdf = true
                                            val f = onGeneratePdf(activeReport)
                                            busyPdf = false
                                            onOpenPdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("jatvar_print_pdf_button")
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
                                            val f = onGeneratePdf(activeReport)
                                            busyPdf = false
                                            onDownloadPdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("jatvar_download_pdf_button")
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
                                            val f = onGeneratePdf(activeReport)
                                            busyPdf = false
                                            onSharePdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("jatvar_share_pdf_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("शेअर", maxLines = 1)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onDownloadAndShareExcel(activeReport) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("jatvar_excel_button")
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, tint = SchoolEmerald, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Excel शेअर", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val synced = autoComputeJatvarFromStudents(activeReport, students)
                                        onSaveReport(synced)
                                        onShowToast("जनरल रजिस्टरमधील ${students.count { it.leaveDate.isBlank() }} विद्यार्थ्यांवरून जातवार संख्या अद्ययावत झाली!")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = SchoolPurple, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("रजिस्टर संकलन", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Table 1: जातवार विद्यार्थी संख्या तक्ता (Interactive Table)
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("१. जातवार विद्यार्थी संख्या तक्ता (टॅप करून एडिट करा)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy, fontSize = 13.sp)
                                TextButton(onClick = { editingCasteIdx = -1 }) {
                                    Text("+ वर्ग")
                                }
                            }

                            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Row(modifier = Modifier.background(Color(0xFF0F3D5E))) {
                                    HdrCell("वर्ग", 58)
                                    HdrCell("SC\nमु|मुली", 64)
                                    HdrCell("ST\nमु|मुली", 64)
                                    HdrCell("NT\nमु|मुली", 64)
                                    HdrCell("VJ\nमु|मुली", 64)
                                    HdrCell("OBC\nमु|मुली", 68)
                                    HdrCell("बि.मा.\nमु|मुली", 64)
                                    HdrCell("एकूण\nमु|मुली|ए", 84)
                                }
                                activeReport.casteRows.forEachIndexed { idx, r ->
                                    Row(
                                        modifier = Modifier
                                            .background(if (idx % 2 == 1) Color(0xFFF8FAFC) else Color.White)
                                            .clickable { editingCasteIdx = idx }
                                    ) {
                                        BodyCell(r.className, 58, bold = true)
                                        BodyCell("${r.scBoys} | ${r.scGirls}", 64)
                                        BodyCell("${r.stBoys} | ${r.stGirls}", 64)
                                        BodyCell("${r.ntBoys} | ${r.ntGirls}", 64)
                                        BodyCell("${r.vjBoys} | ${r.vjGirls}", 64)
                                        BodyCell("${r.obcBoys} | ${r.obcGirls}", 68)
                                        BodyCell("${r.openBoys} | ${r.openGirls}", 64)
                                        BodyCell("${r.totalBoys}|${r.totalGirls}|${r.grandTotal}", 84, bold = true, bg = Color(0xFFE0F2FE))
                                    }
                                }
                                // Total row
                                val rs = activeReport.casteRows
                                Row(modifier = Modifier.background(Color(0xFFE2E8F0))) {
                                    BodyCell("एकूण", 58, bold = true)
                                    BodyCell("${rs.sumOf { it.scBoys }}|${rs.sumOf { it.scGirls }}", 64, bold = true)
                                    BodyCell("${rs.sumOf { it.stBoys }}|${rs.sumOf { it.stGirls }}", 64, bold = true)
                                    BodyCell("${rs.sumOf { it.ntBoys }}|${rs.sumOf { it.ntGirls }}", 64, bold = true)
                                    BodyCell("${rs.sumOf { it.vjBoys }}|${rs.sumOf { it.vjGirls }}", 64, bold = true)
                                    BodyCell("${rs.sumOf { it.obcBoys }}|${rs.sumOf { it.obcGirls }}", 68, bold = true)
                                    BodyCell("${rs.sumOf { it.openBoys }}|${rs.sumOf { it.openGirls }}", 64, bold = true)
                                    BodyCell("${rs.sumOf { it.totalBoys }}|${rs.sumOf { it.totalGirls }}|${rs.sumOf { it.grandTotal }}", 84, bold = true)
                                }
                            }
                            Text(activeReport.noteText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Table 2: अल्पसंख्याक विद्यार्थी स्वतंत्र अहवाल
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("२. अल्पसंख्याक विद्यार्थी स्वतंत्र अहवाल (टॅप करून एडिट करा)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy, fontSize = 13.sp)
                                TextButton(onClick = { editingMinorityIdx = -1 }) {
                                    Text("+ वर्ग")
                                }
                            }

                            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Row(modifier = Modifier.background(Color(0xFF0F3D5E))) {
                                    HdrCell("अ.क्र.", 44)
                                    HdrCell("वर्ग", 62)
                                    HdrCell("मुले", 64)
                                    HdrCell("मुली", 64)
                                    HdrCell("एकूण", 70)
                                    HdrCell("शेरा", 110)
                                }
                                activeReport.minorityRows.forEachIndexed { idx, mr ->
                                    Row(
                                        modifier = Modifier
                                            .background(if (idx % 2 == 1) Color(0xFFF8FAFC) else Color.White)
                                            .clickable { editingMinorityIdx = idx }
                                    ) {
                                        BodyCell("${idx + 1}", 44)
                                        BodyCell(mr.className, 62, bold = true)
                                        BodyCell("${mr.minorityBoys}", 64)
                                        BodyCell("${mr.minorityGirls}", 64)
                                        BodyCell("${mr.totalMinority}", 70, bold = true, bg = Color(0xFFE0F2FE))
                                        BodyCell(mr.remark.ifBlank { "-" }, 110)
                                    }
                                }
                                val mrs = activeReport.minorityRows
                                Row(modifier = Modifier.background(Color(0xFFE2E8F0))) {
                                    BodyCell("एकूण", 106, bold = true)
                                    BodyCell("${mrs.sumOf { it.minorityBoys }}", 64, bold = true)
                                    BodyCell("${mrs.sumOf { it.minorityGirls }}", 64, bold = true)
                                    BodyCell("${mrs.sumOf { it.totalMinority }}", 70, bold = true)
                                    BodyCell("", 110)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun StatCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
        Text(label, fontSize = 11.sp, color = Color.DarkGray)
    }
}

@Composable
private fun HdrCell(text: String, widthDp: Int) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(38.dp)
            .border(0.5.dp, Color.White.copy(alpha = 0.5f))
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 12.sp)
    }
}

@Composable
private fun BodyCell(text: String, widthDp: Int, bold: Boolean = false, bg: Color = Color.Transparent) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(34.dp)
            .background(bg)
            .border(0.5.dp, Color(0xFFCBD5E1))
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun JatvarHeaderDialog(
    initial: JatvarReport,
    onConfirm: (JatvarReport) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var year by remember { mutableStateOf(initial.academicYear) }
    var note by remember { mutableStateOf(initial.noteText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("जातवार अहवाल माहिती", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("अहवाल शीर्षक") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(year, { year = it }, label = { Text("शैक्षणिक वर्ष") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("तळटीप") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(initial.copy(title = title.trim().ifBlank { "जातवार अहवाल" }, academicYear = year.trim().ifBlank { "२०२६-२०२७" }, noteText = note.trim()))
            }) { Text("सेव्ह करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}

@Composable
private fun JatvarCasteRowEditDialog(
    initial: JatvarCasteRow,
    canDelete: Boolean,
    onConfirm: (JatvarCasteRow) -> Unit,
    onDeleteRow: () -> Unit,
    onDismiss: () -> Unit
) {
    var cls by remember { mutableStateOf(initial.className) }
    var scB by remember { mutableStateOf(initial.scBoys.toString()) }
    var scG by remember { mutableStateOf(initial.scGirls.toString()) }
    var stB by remember { mutableStateOf(initial.stBoys.toString()) }
    var stG by remember { mutableStateOf(initial.stGirls.toString()) }
    var ntB by remember { mutableStateOf(initial.ntBoys.toString()) }
    var ntG by remember { mutableStateOf(initial.ntGirls.toString()) }
    var vjB by remember { mutableStateOf(initial.vjBoys.toString()) }
    var vjG by remember { mutableStateOf(initial.vjGirls.toString()) }
    var obcB by remember { mutableStateOf(initial.obcBoys.toString()) }
    var obcG by remember { mutableStateOf(initial.obcGirls.toString()) }
    var opB by remember { mutableStateOf(initial.openBoys.toString()) }
    var opG by remember { mutableStateOf(initial.openGirls.toString()) }

    fun toN(s: String) = s.toIntOrNull()?.coerceAtLeast(0) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("जातवार संख्या एडिट ($cls)", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(cls, { cls = it }, label = { Text("वर्ग (उदा. १ ला, २ रा)") }, modifier = Modifier.fillMaxWidth())
                NumPairRow("SC (मुले / मुली)", scB, { scB = it }, scG, { scG = it })
                NumPairRow("ST (मुले / मुली)", stB, { stB = it }, stG, { stG = it })
                NumPairRow("NT (मुले / मुली)", ntB, { ntB = it }, ntG, { ntG = it })
                NumPairRow("VJ (मुले / मुली)", vjB, { vjB = it }, vjG, { vjG = it })
                NumPairRow("OBC (मुले / मुली)", obcB, { obcB = it }, obcG, { obcG = it })
                NumPairRow("बिगर मागास (मुले / मुली)", opB, { opB = it }, opG, { opG = it })
                if (canDelete) {
                    TextButton(onClick = onDeleteRow) {
                        Text("हा वर्ग तक्त्यातून काढून टाका", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    JatvarCasteRow(
                        className = cls.trim().ifBlank { "१ ला" },
                        scBoys = toN(scB), scGirls = toN(scG),
                        stBoys = toN(stB), stGirls = toN(stG),
                        ntBoys = toN(ntB), ntGirls = toN(ntG),
                        vjBoys = toN(vjB), vjGirls = toN(vjG),
                        obcBoys = toN(obcB), obcGirls = toN(obcG),
                        openBoys = toN(opB), openGirls = toN(opG)
                    )
                )
            }) { Text("सेव्ह करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}

@Composable
private fun NumPairRow(
    title: String,
    v1: String, onV1: (String) -> Unit,
    v2: String, onV2: (String) -> Unit
) {
    Column {
        Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SchoolNavy)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(v1, { onV1(it.filter { c -> c.isDigit() }) }, label = { Text("मुले") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            OutlinedTextField(v2, { onV2(it.filter { c -> c.isDigit() }) }, label = { Text("मुली") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun JatvarMinorityRowEditDialog(
    initial: JatvarMinorityRow,
    canDelete: Boolean,
    onConfirm: (JatvarMinorityRow) -> Unit,
    onDeleteRow: () -> Unit,
    onDismiss: () -> Unit
) {
    var cls by remember { mutableStateOf(initial.className) }
    var mBoys by remember { mutableStateOf(initial.minorityBoys.toString()) }
    var mGirls by remember { mutableStateOf(initial.minorityGirls.toString()) }
    var remark by remember { mutableStateOf(initial.remark) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("अल्पसंख्याक संख्या एडिट ($cls)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(cls, { cls = it }, label = { Text("वर्ग") }, modifier = Modifier.fillMaxWidth())
                NumPairRow("अल्पसंख्याक (मुले / मुली)", mBoys, { mBoys = it }, mGirls, { mGirls = it })
                OutlinedTextField(remark, { remark = it }, label = { Text("शेरा") }, modifier = Modifier.fillMaxWidth())
                if (canDelete) {
                    TextButton(onClick = onDeleteRow) {
                        Text("हा वर्ग काढून टाका", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    JatvarMinorityRow(
                        className = cls.trim().ifBlank { "१ ला" },
                        minorityBoys = mBoys.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        minorityGirls = mGirls.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        remark = remark.trim()
                    )
                )
            }) { Text("सेव्ह करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}

private fun autoComputeJatvarFromStudents(report: JatvarReport, students: List<StudentRecord>): JatvarReport {
    val active = students.filter { it.leaveDate.isBlank() }
    val classNames = report.casteRows.map { it.className }.ifEmpty { listOf("१ ला", "२ रा", "३ रा", "४ था") }

    fun normalizeCls(c: String): String {
        val d = c.replace("१", "1").replace("२", "2").replace("३", "3").replace("४", "4")
            .replace("५", "5").replace("६", "6").replace("७", "7").replace("८", "8")
        return when {
            d.contains("1") -> "१"
            d.contains("2") -> "२"
            d.contains("3") -> "३"
            d.contains("4") -> "४"
            d.contains("5") -> "५"
            d.contains("6") -> "६"
            d.contains("7") -> "७"
            d.contains("8") -> "८"
            else -> c.trim()
        }
    }

    val newCasteRows = classNames.map { cls ->
        val key = normalizeCls(cls)
        val inCls = active.filter { normalizeCls(it.currentClass) == key }
        var scB = 0; var scG = 0
        var stB = 0; var stG = 0
        var ntB = 0; var ntG = 0
        var vjB = 0; var vjG = 0
        var obcB = 0; var obcG = 0
        var opB = 0; var opG = 0
        inCls.forEach { s ->
            val isGirl = !s.prefix.contains("श्री")
            val cStr = "${s.caste} ${s.subCaste}".lowercase()
            when {
                cStr.contains("sc") || cStr.contains("महार") || cStr.contains("बौद्ध") || cStr.contains("मांग") || cStr.contains("मातंग") || cStr.contains("मेहतर") || cStr.contains("चांभार") -> if (isGirl) scG++ else scB++
                cStr.contains("st") || cStr.contains("भिल्ल") || cStr.contains("कोळी") || cStr.contains("आदिवासी") -> if (isGirl) stG++ else stB++
                cStr.contains("vj") || cStr.contains("विमुक्त") || cStr.contains("बंजारा") || cStr.contains("वढार") -> if (isGirl) vjG++ else vjB++
                cStr.contains("nt") || cStr.contains("धनगर") || cStr.contains("केवट") || cStr.contains("गोसावी") || cStr.contains("भटक्या") -> if (isGirl) ntG++ else ntB++
                cStr.contains("obc") || cStr.contains("कुणबी") || cStr.contains("माळी") || cStr.contains("तेली") || cStr.contains("सुतार") || cStr.contains("न्हावी") -> if (isGirl) obcG++ else obcB++
                else -> if (isGirl) opG++ else opB++
            }
        }
        JatvarCasteRow(cls, scB, scG, stB, stG, ntB, ntG, vjB, vjG, obcB, obcG, opB, opG)
    }

    val newMinRows = classNames.map { cls ->
        val key = normalizeCls(cls)
        val inCls = active.filter { normalizeCls(it.currentClass) == key }
        var mb = 0; var mg = 0
        inCls.forEach { s ->
            val rStr = "${s.religion} ${s.caste}".lowercase()
            if (rStr.contains("मुस्लिम") || rStr.contains("बौद्ध") || rStr.contains("जैन") || rStr.contains("ख्रिश्चन") || rStr.contains("शीख")) {
                if (!s.prefix.contains("श्री")) mg++ else mb++
            }
        }
        JatvarMinorityRow(cls, mb, mg, "")
    }

    return report.copy(casteRows = newCasteRows, minorityRows = newMinRows)
}
