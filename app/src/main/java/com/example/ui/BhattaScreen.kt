package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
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
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BhattaEntryRow
import com.example.model.BhattaRegister
import com.example.model.SCHOOL_CLASSES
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
import java.util.Locale

@Composable
fun BhattaScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    registers: List<BhattaRegister>,
    students: List<StudentRecord>,
    onBack: () -> Unit,
    onSaveRegister: (BhattaRegister) -> Unit,
    onDeleteRegister: (BhattaRegister) -> Unit,
    onGeneratePdf: suspend (List<BhattaRegister>) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onDownloadAndShareExcel: (List<BhattaRegister>) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeRegId by remember { mutableStateOf(registers.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(registers) {
        if (registers.isNotEmpty() && registers.none { it.id == activeRegId }) {
            activeRegId = registers.first().id
        }
    }
    val activeReg = registers.firstOrNull { it.id == activeRegId } ?: registers.firstOrNull()

    var editingHeaderReg by remember { mutableStateOf<BhattaRegister?>(null) }
    var editingRowPair by remember { mutableStateOf<Pair<Int, BhattaEntryRow>?>(null) }
    var deleteRegConfirm by remember { mutableStateOf<BhattaRegister?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (deleteRegConfirm != null) {
        AlertDialog(
            onDismissRequest = { deleteRegConfirm = null },
            title = { Text("भत्ता रजिस्टर हटवायचे का?") },
            text = { Text("${deleteRegConfirm!!.accountHead} (${deleteRegConfirm!!.title}) हे रजिस्टर कायमचे काढले जाईल.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRegister(deleteRegConfirm!!)
                        deleteRegConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("हटवा") }
            },
            dismissButton = {
                TextButton(onClick = { deleteRegConfirm = null }) { Text("रद्द करा") }
            }
        )
    }

    if (editingHeaderReg != null) {
        BhattaHeaderEditDialog(
            initial = editingHeaderReg!!,
            onConfirm = { updated ->
                onSaveRegister(updated)
                activeRegId = updated.id
                editingHeaderReg = null
            },
            onDismiss = { editingHeaderReg = null }
        )
    }

    if (editingRowPair != null && activeReg != null) {
        val (rowIdx, rowObj) = editingRowPair!!
        BhattaRowEditDialog(
            initial = rowObj,
            month1Label = activeReg.month1Label,
            month2Label = activeReg.month2Label,
            ratePerDay = activeReg.ratePerDay,
            onConfirm = { updatedRow ->
                val newRows = activeReg.rows.toMutableList()
                if (rowIdx in newRows.indices) newRows[rowIdx] = updatedRow
                else newRows.add(updatedRow)
                onSaveRegister(activeReg.copy(rows = newRows))
                editingRowPair = null
            },
            onDismiss = { editingRowPair = null }
        )
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "उपस्थिती भत्ता रजिस्टर",
                subtitle = "${profile.schoolName} • लेखाशीर्षनिहाय भत्ता",
                userRole = userRole,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeReg != null) {
                FloatingActionButton(
                    onClick = {
                        editingRowPair = -1 to BhattaEntryRow(
                            id = "row_${System.currentTimeMillis()}"
                        )
                    },
                    containerColor = SchoolEmerald,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_add_bhatta_student")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "लाभार्थी विद्यार्थिनी जोडा")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Register Switcher + Create New Register
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    registers.forEach { reg ->
                        FilterChip(
                            selected = activeReg?.id == reg.id,
                            onClick = { activeRegId = reg.id },
                            label = {
                                Text(
                                    "${reg.accountHeadShort} (${reg.rows.size})",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            editingHeaderReg = BhattaRegister(
                                id = "bhatta_${System.currentTimeMillis()}",
                                title = "सप्टेंबर २०२६ व ऑक्टोबर २०२६",
                                accountHead = "ST (अनुसूचित जमाती)",
                                accountHeadShort = "ST"
                            )
                        },
                        modifier = Modifier.height(48.dp).testTag("create_bhatta_register_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("नवीन रजिस्टर")
                    }
                }
            }

            if (activeReg != null) {
                item {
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
                                    Text(activeReg.accountHead, fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                                    Text(
                                        text = "${activeReg.title} | लाभार्थी: ${activeReg.rows.size} | दर: ₹${String.format(Locale.US, "%.2f", activeReg.ratePerDay)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SchoolRoyalBlue
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingHeaderReg = activeReg }) {
                                        Icon(Icons.Default.Edit, contentDescription = "रजिस्टर तपशील एडिट", tint = SchoolRoyalBlue)
                                    }
                                    IconButton(onClick = { deleteRegConfirm = activeReg }) {
                                        Icon(Icons.Default.Delete, contentDescription = "रजिस्टर हटवा", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            Surface(color = Color(0xFFF0F9FF), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(activeReg.month1Label, fontSize = 11.sp, color = Color.Gray)
                                        Text("${activeReg.totalMonth1Days} दि.", fontWeight = FontWeight.Bold, color = SchoolNavy)
                                    }
                                    Column {
                                        Text(activeReg.month2Label, fontSize = 11.sp, color = Color.Gray)
                                        Text("${activeReg.totalMonth2Days} दि.", fontWeight = FontWeight.Bold, color = SchoolNavy)
                                    }
                                    Column {
                                        Text("एकूण दिवस", fontSize = 11.sp, color = Color.Gray)
                                        Text("${activeReg.grandTotalDays}", fontWeight = FontWeight.ExtraBold, color = SchoolRoyalBlue)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("एकूण देय", fontSize = 11.sp, color = Color.Gray)
                                        Text("₹${String.format(Locale.US, "%.2f", activeReg.grandTotalPayable)}", fontWeight = FontWeight.ExtraBold, color = SchoolEmerald)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    enabled = !busyPdf,
                                    onClick = {
                                        scope.launch {
                                            busyPdf = true
                                            val f = onGeneratePdf(listOf(activeReg))
                                            busyPdf = false
                                            onOpenPdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bhatta_print_pdf_button")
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
                                            val f = onGeneratePdf(registers)
                                            busyPdf = false
                                            onDownloadPdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bhatta_download_pdf_button")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("सर्व PDF", maxLines = 1)
                                }
                                Button(
                                    enabled = !busyPdf,
                                    onClick = {
                                        scope.launch {
                                            busyPdf = true
                                            val f = onGeneratePdf(listOf(activeReg))
                                            busyPdf = false
                                            onSharePdf(f)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bhatta_share_pdf_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("शेअर", maxLines = 1)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onDownloadAndShareExcel(registers) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bhatta_excel_button")
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, tint = SchoolEmerald, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Excel शेअर", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val existingNames = activeReg.rows.map { it.studentName.trim() }.toSet()
                                        val activeStudents = students.filter { it.leaveDate.isBlank() }
                                        val toAdd = activeStudents.filter { !existingNames.contains(it.studentName.trim()) }
                                        if (toAdd.isEmpty()) {
                                            onShowToast("जनरल रजिस्टरमधील सर्व सक्रिय विद्यार्थी आधीच जोडलेले आहेत.")
                                        } else {
                                            val addedRows = toAdd.mapIndexed { idx, s ->
                                                BhattaEntryRow(
                                                    id = "gr_${s.id}_${System.currentTimeMillis()}_$idx",
                                                    studentName = "${s.prefix} ${s.studentName}".trim(),
                                                    studentClass = s.currentClass,
                                                    caste = s.caste.ifBlank { s.subCaste },
                                                    month1Days = 0,
                                                    month2Days = 0
                                                )
                                            }
                                            onSaveRegister(activeReg.copy(rows = activeReg.rows + addedRows))
                                            onShowToast("${addedRows.size} विद्यार्थी जनरल रजिस्टरमधून जोडले!")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.GroupAdd, contentDescription = null, tint = SchoolPurple, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("रजिस्टरमधून आणा", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                itemsIndexed(activeReg.rows, key = { idx, r -> r.id.ifBlank { "${idx}_${r.studentName}" } }) { idx, row ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = SchoolNavy) {
                                Text(
                                    text = "${idx + 1}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.studentName, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "वर्ग: ${row.studentClass} | जात: ${row.caste.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${row.month1Days} + ${row.month2Days} = ${row.totalDays} दि. • देय: ₹${String.format(Locale.US, "%.2f", row.payable(activeReg.ratePerDay))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolEmerald
                                )
                            }
                            IconButton(onClick = { editingRowPair = idx to row }) {
                                Icon(Icons.Default.Edit, contentDescription = "लाभार्थी एडिट", tint = SchoolRoyalBlue)
                            }
                            IconButton(onClick = {
                                val nextRows = activeReg.rows.toMutableList().apply { removeAt(idx) }
                                onSaveRegister(activeReg.copy(rows = nextRows))
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "लाभार्थी हटवा", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun BhattaHeaderEditDialog(
    initial: BhattaRegister,
    onConfirm: (BhattaRegister) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var accountHead by remember { mutableStateOf(initial.accountHead) }
    var shortName by remember { mutableStateOf(initial.accountHeadShort) }
    var m1 by remember { mutableStateOf(initial.month1Label) }
    var m2 by remember { mutableStateOf(initial.month2Label) }
    var rate by remember { mutableStateOf(initial.ratePerDay.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("भत्ता रजिस्टर सेटिंग्ज", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(accountHead, { accountHead = it }, label = { Text("लेखाशीर्ष (उदा. VJNT / SC)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(shortName, { shortName = it }, label = { Text("संक्षिप्त नाव (उदा. VJNT)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(title, { title = it }, label = { Text("कालावधी / महिने") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(m1, { m1 = it }, label = { Text("महिना १ कॉलम") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(m2, { m2 = it }, label = { Text("महिना २ कॉलम") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(rate, { rate = it }, label = { Text("दर प्रति दिन (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    initial.copy(
                        title = title.trim().ifBlank { "उपस्थिती भत्ता" },
                        accountHead = accountHead.trim().ifBlank { "VJNT" },
                        accountHeadShort = shortName.trim().ifBlank { "VJNT" },
                        month1Label = m1.trim().ifBlank { "महिना १ दिवस" },
                        month2Label = m2.trim().ifBlank { "महिना २ दिवस" },
                        ratePerDay = rate.toDoubleOrNull() ?: 1.0
                    )
                )
            }) { Text("सेव्ह करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}

@Composable
private fun BhattaRowEditDialog(
    initial: BhattaEntryRow,
    month1Label: String,
    month2Label: String,
    ratePerDay: Double,
    onConfirm: (BhattaEntryRow) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial.studentName) }
    var cls by remember { mutableStateOf(initial.studentClass) }
    var caste by remember { mutableStateOf(initial.caste) }
    var d1 by remember { mutableStateOf(initial.month1Days.toString()) }
    var d2 by remember { mutableStateOf(initial.month2Days.toString()) }
    var sig by remember { mutableStateOf(initial.parentSignature) }

    val n1 = d1.toIntOrNull() ?: 0
    val n2 = d2.toIntOrNull() ?: 0
    val tot = n1 + n2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("लाभार्थी भत्ता नोंद", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("विद्यार्थिनीचे पूर्ण नाव *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown("वर्ग", cls, listOf("१ ला", "२ रा", "३ रा", "४ था") + SCHOOL_CLASSES, { cls = it }, Modifier.weight(1f))
                    OutlinedTextField(caste, { caste = it }, label = { Text("जात") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(d1, { d1 = it.filter { c -> c.isDigit() }.take(2) }, label = { Text(month1Label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(d2, { d2 = it.filter { c -> c.isDigit() }.take(2) }, label = { Text(month2Label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                HorizontalDivider()
                Text(
                    text = "एकूण दिवस: $tot | देय रक्कम: ₹${String.format(Locale.US, "%.2f", tot * ratePerDay)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = SchoolEmerald
                )
                OutlinedTextField(sig, { sig = it }, label = { Text("पालकांची स्वाक्षरी / शेरा") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onConfirm(
                        initial.copy(
                            studentName = name.trim(),
                            studentClass = cls,
                            caste = caste.trim(),
                            month1Days = n1.coerceIn(0, 31),
                            month2Days = n2.coerceIn(0, 31),
                            parentSignature = sig.trim()
                        )
                    )
                }
            ) { Text("सेव्ह करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}
