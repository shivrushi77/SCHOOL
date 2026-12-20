package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomReportColumn
import com.example.model.CustomReportTemplate
import com.example.model.SchoolProfile
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportsAndAdminScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    customReports: List<CustomReportTemplate>,
    activeTemplate: CustomReportTemplate?,
    aiLoading: Boolean,
    onBack: () -> Unit,
    onVerifyAdminPin: (String) -> Boolean,
    onSetActiveTemplate: (CustomReportTemplate?) -> Unit,
    onSaveReport: (CustomReportTemplate) -> Unit,
    onDeleteReport: (String) -> Unit,
    onResolveRows: (CustomReportTemplate) -> List<Map<String, String>>,
    onAiDesignReport: (String, (CustomReportTemplate) -> Unit) -> Unit,
    onGenerateReportPdf: suspend (CustomReportTemplate) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showPinDialog by remember { mutableStateOf(false) }
    var editingTemplate by remember(activeTemplate) { mutableStateOf<CustomReportTemplate?>(null) }
    var previewingTemplate by remember { mutableStateOf<CustomReportTemplate?>(null) }
    var busyPdf by remember { mutableStateOf(false) }

    val builtInPresets = remember {
        listOf(
            CustomReportTemplate(
                id = "preset_students",
                title = "शाळा सर्वसमावेशक विद्यार्थी पट व आधार अहवाल",
                subtitle = "जनरल रजिस्टरमधील सर्व विद्यार्थ्यांची एकत्रित यादी",
                category = "विद्यार्थी गोषवारा",
                orientation = "landscape",
                dataSource = "students",
                columns = listOf(
                    CustomReportColumn("sr", "क्र."),
                    CustomReportColumn("regNo", "र.नं."),
                    CustomReportColumn("name", "विद्यार्थ्याचे नाव"),
                    CustomReportColumn("class", "इयत्ता"),
                    CustomReportColumn("dob", "जन्मतारीख"),
                    CustomReportColumn("caste", "जात"),
                    CustomReportColumn("aadhaar", "आधार क्र."),
                    CustomReportColumn("mobile", "मोबाईल")
                )
            ),
            CustomReportTemplate(
                id = "preset_attendance",
                title = "दैनिक विद्यार्थी उपस्थिती गोषवारा अहवाल",
                subtitle = "हजर / गैरहजर यादी व पालक संपर्क",
                category = "उपस्थिती",
                orientation = "portrait",
                dataSource = "attendance",
                columns = listOf(
                    CustomReportColumn("sr", "क्र."),
                    CustomReportColumn("regNo", "र.नं."),
                    CustomReportColumn("name", "विद्यार्थ्याचे नाव"),
                    CustomReportColumn("class", "इयत्ता"),
                    CustomReportColumn("date", "दिनांक"),
                    CustomReportColumn("status", "उपस्थिती")
                )
            ),
            CustomReportTemplate(
                id = "preset_combined",
                title = "शाळा एकत्रित प्रगती व सांख्यिकी अहवाल",
                subtitle = "पटसंख्या, उपस्थिती व पोषण आहार एकत्रित गोषवारा",
                category = "एकत्रित",
                orientation = "portrait",
                dataSource = "combined",
                columns = listOf(
                    CustomReportColumn("metric", "विभाग / तपशील"),
                    CustomReportColumn("value", "सद्यस्थिती आकडेवारी")
                )
            )
        )
    }

    BackHandler {
        when {
            editingTemplate != null -> editingTemplate = null
            previewingTemplate != null -> previewingTemplate = null
            else -> onBack()
        }
    }

    if (showPinDialog) {
        AdminPinDialog(
            onDismiss = { showPinDialog = false },
            onVerify = onVerifyAdminPin
        )
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "कस्टम अहवाल व अ‍ॅडमिन बिल्डर",
                subtitle = if (userRole == UserRole.ADMIN) "अ‍ॅडमिन मोड — नवीन अहवाल तयार करा" else "तयार अहवाल पहा व कस्टमाईज करा",
                userRole = userRole,
                onBack = {
                    when {
                        editingTemplate != null -> editingTemplate = null
                        previewingTemplate != null -> previewingTemplate = null
                        else -> onBack()
                    }
                }
            )
        },
        floatingActionButton = {
            if (editingTemplate == null && previewingTemplate == null) {
                FloatingActionButton(
                    onClick = {
                        if (userRole == UserRole.ADMIN) {
                            editingTemplate = CustomReportTemplate(
                                title = "नवीन शाळा अहवाल",
                                orientation = "portrait",
                                dataSource = "custom",
                                columns = listOf(
                                    CustomReportColumn("sr", "अ.क्र."),
                                    CustomReportColumn("name", "तपशील / नाव"),
                                    CustomReportColumn("remark", "शेरा")
                                )
                            )
                        } else {
                            showPinDialog = true
                        }
                    },
                    containerColor = SchoolPurple,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_new_custom_report")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "नवीन अहवाल प्रकार जोडा")
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                editingTemplate != null -> {
                    CustomReportBuilderEditor(
                        initial = editingTemplate!!,
                        aiLoading = aiLoading,
                        onAiDesignReport = onAiDesignReport,
                        onSave = { updated ->
                            onSaveReport(updated)
                            editingTemplate = null
                        },
                        onCancel = { editingTemplate = null },
                        onShowToast = onShowToast
                    )
                }

                previewingTemplate != null -> {
                    val tpl = previewingTemplate!!
                    val rows = onResolveRows(tpl)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tpl.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                                if (tpl.subtitle.isNotBlank()) Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall)
                                Text("आकार: ${if (tpl.orientation == "landscape") "आडवे A4" else "उभे A4"} | नोंदी: ${rows.size}", fontSize = 12.sp, color = SchoolTeal, fontWeight = FontWeight.Bold)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGenerateReportPdf(tpl)
                                                busyPdf = false
                                                onOpenPdf(f)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("पहा")
                                    }
                                    Button(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGenerateReportPdf(tpl)
                                                busyPdf = false
                                                onDownloadPdf(f)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("custom_report_download_pdf")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("डाऊनलोड")
                                    }
                                    Button(
                                        enabled = !busyPdf,
                                        onClick = {
                                            scope.launch {
                                                busyPdf = true
                                                val f = onGenerateReportPdf(tpl)
                                                busyPdf = false
                                                onSharePdf(f)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("शेअर")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        editingTemplate = if (tpl.id.startsWith("preset_")) tpl.copy(id = "") else tpl
                                        previewingTemplate = null
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("हा अहवाल कस्टमाईज / एडिट करा")
                                }
                            }
                        }

                        // Table preview
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                Row(modifier = Modifier.background(Color(0xFFE2E8F0))) {
                                    tpl.columns.forEach { col ->
                                        Box(modifier = Modifier.width(105.dp).border(1.dp, Color.Black).padding(6.dp)) {
                                            Text(col.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                rows.forEach { r ->
                                    Row {
                                        tpl.columns.forEach { col ->
                                            Box(modifier = Modifier.width(105.dp).border(1.dp, Color.Gray).padding(6.dp)) {
                                                Text(r[col.key] ?: "", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (userRole != UserRole.ADMIN) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF5FF)), shape = RoundedCornerShape(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("नवीन अहवाल प्रकार जोडण्यासाठी अ‍ॅडमिन लॉगिन आवश्यक", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SchoolPurple)
                                            Text("अ‍ॅडमिन नवीन रकाने, AI डिझाईन व स्वतःचे अहवाल जोडू शकतात.", fontSize = 11.5.sp)
                                        }
                                        Button(
                                            onClick = { showPinDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = SchoolPurple),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("अ‍ॅडमिन")
                                        }
                                    }
                                }
                            }
                        }

                        if (customReports.isNotEmpty()) {
                            item {
                                Text("✨ अ‍ॅडमिनचे कस्टम अहवाल (${customReports.size})", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                            }
                            items(customReports, key = { it.id }) { rep ->
                                ReportTemplateCard(
                                    template = rep,
                                    canDelete = userRole == UserRole.ADMIN,
                                    onPreview = { previewingTemplate = rep },
                                    onEdit = { editingTemplate = rep },
                                    onDelete = { onDeleteReport(rep.id) }
                                )
                            }
                        }

                        item {
                            Text("📋 मानक कस्टमायझेबल अहवाल (${builtInPresets.size})", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        }
                        items(builtInPresets, key = { it.id }) { preset ->
                            ReportTemplateCard(
                                template = preset,
                                canDelete = false,
                                onPreview = { previewingTemplate = preset },
                                onEdit = { editingTemplate = preset.copy(id = "") },
                                onDelete = {}
                            )
                        }

                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportTemplateCard(
    template: CustomReportTemplate,
    canDelete: Boolean,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(template.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(
                        "${template.category} • ${template.columns.size} रकाने • स्रोत: ${template.dataSource}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "हटवा", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("पहा व PDF काढा")
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("कस्टमाईज")
                }
            }
        }
    }
}

@Composable
private fun CustomReportBuilderEditor(
    initial: CustomReportTemplate,
    aiLoading: Boolean,
    onAiDesignReport: (String, (CustomReportTemplate) -> Unit) -> Unit,
    onSave: (CustomReportTemplate) -> Unit,
    onCancel: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var subtitle by remember(initial) { mutableStateOf(initial.subtitle) }
    var category by remember(initial) { mutableStateOf(initial.category) }
    var orientation by remember(initial) { mutableStateOf(initial.orientation) }
    var dataSource by remember(initial) { mutableStateOf(initial.dataSource) }
    var headerNote by remember(initial) { mutableStateOf(initial.headerNote) }
    var footerLeft by remember(initial) { mutableStateOf(initial.footerLeft) }
    var footerRight by remember(initial) { mutableStateOf(initial.footerRight) }
    val columns = remember(initial) { mutableStateListOf(*initial.columns.toTypedArray()) }
    val customRows = remember(initial) { mutableStateListOf(*initial.rows.toTypedArray()) }

    var aiDesc by remember { mutableStateOf("") }
    var newColLabel by remember { mutableStateOf("") }

    val sourceOptions = listOf(
        "students" to "विद्यार्थी रजिस्टर (ऑटो)",
        "attendance" to "दैनिक उपस्थिती (ऑटो)",
        "poshan" to "शालेय पोषण आहार (ऑटो)",
        "combined" to "एकत्रित शाळा माहिती (ऑटो)",
        "custom" to "स्वतंत्र नोंदी (Custom Rows)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Report Designer
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF5FF)), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("✨ एआय (AI) नवीन अहवाल डिझायनर", fontWeight = FontWeight.ExtraBold, color = SchoolPurple)
                OutlinedTextField(
                    value = aiDesc,
                    onValueChange = { aiDesc = it },
                    placeholder = { Text("उदा. विद्यार्थिनी आरोग्य तपासणी व उंची-वजन नोंद अहवाल तयार कर...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !aiLoading,
                    onClick = {
                        if (aiDesc.isBlank()) onShowToast("कृपया अहवालाचे वर्णन लिहा.")
                        else onAiDesignReport(aiDesc) { tpl ->
                            title = tpl.title
                            subtitle = tpl.subtitle
                            category = tpl.category
                            orientation = tpl.orientation
                            dataSource = tpl.dataSource
                            headerNote = tpl.headerNote
                            columns.clear()
                            columns.addAll(tpl.columns)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolPurple),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (aiLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI ने रकाने व नमुना तयार करा")
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("अहवालाचे शीर्षक *") }, modifier = Modifier.fillMaxWidth().testTag("custom_report_title_input"))
                OutlinedTextField(subtitle, { subtitle = it }, label = { Text("उपशीर्षक") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(category, { category = it }, label = { Text("प्रकार") }, modifier = Modifier.weight(1f))
                    SimpleDropdown(
                        label = "कागद आकार",
                        selected = if (orientation == "landscape") "आडवे A4" else "उभे A4",
                        options = listOf("उभे A4", "आडवे A4"),
                        onSelect = { orientation = if (it.contains("आडवे")) "landscape" else "portrait" },
                        modifier = Modifier.weight(1f)
                    )
                }
                SimpleDropdown(
                    label = "माहिती स्रोत (Intercommunication)",
                    selected = sourceOptions.find { it.first == dataSource }?.second ?: "स्वतंत्र नोंदी",
                    options = sourceOptions.map { it.second },
                    onSelect = { chosen ->
                        dataSource = sourceOptions.find { it.second == chosen }?.first ?: "custom"
                    }
                )
                OutlinedTextField(headerNote, { headerNote = it }, label = { Text("वरची टीप (ऐच्छिक)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(footerLeft, { footerLeft = it }, label = { Text("डावी स्वाक्षरी") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(footerRight, { footerRight = it }, label = { Text("उजवी स्वाक्षरी") }, modifier = Modifier.weight(1f))
                }
            }
        }

        // Columns Editor
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("तक्त्याचे रकाने (${columns.size})", fontWeight = FontWeight.ExtraBold)
                columns.forEachIndexed { idx, col ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = col.label,
                            onValueChange = { lbl -> columns[idx] = col.copy(label = lbl) },
                            label = { Text("रकाना ${idx + 1} (${col.key})") },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { if (columns.size > 1) columns.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "रकाना काढा", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newColLabel, { newColLabel = it }, label = { Text("नवीन रकाना नाव") }, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (newColLabel.isNotBlank()) {
                                columns.add(CustomReportColumn("col_${columns.size + 1}", newColLabel.trim()))
                                newColLabel = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text("+ जोडा") }
                }
            }
        }

        // Custom rows editor when dataSource == custom
        if (dataSource == "custom") {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("माहिती ओळी (${customRows.size})", fontWeight = FontWeight.ExtraBold)
                        FilledTonalButton(
                            onClick = {
                                val blankRow = columns.associate { col ->
                                    col.key to if (col.key == "sr") (customRows.size + 1).toString() else ""
                                }
                                customRows.add(blankRow)
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("+ ओळ जोडा") }
                    }
                    customRows.forEachIndexed { rIdx, rowMap ->
                        Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("ओळ ${rIdx + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    IconButton(onClick = { customRows.removeAt(rIdx) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "ओळ काढा", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                columns.forEach { col ->
                                    OutlinedTextField(
                                        value = rowMap[col.key] ?: "",
                                        onValueChange = { v ->
                                            customRows[rIdx] = rowMap.toMutableMap().apply { put(col.key, v) }
                                        },
                                        label = { Text(col.label) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(50.dp)) { Text("रद्द करा") }
            Button(
                onClick = {
                    if (title.isBlank()) onShowToast("कृपया अहवालाचे शीर्षक भरा.")
                    else onSave(
                        initial.copy(
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            category = category.trim(),
                            orientation = orientation,
                            dataSource = dataSource,
                            headerNote = headerNote.trim(),
                            footerLeft = footerLeft.trim(),
                            footerRight = footerRight.trim(),
                            columns = columns.toList(),
                            rows = customRows.toList()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                modifier = Modifier.weight(1.3f).height(50.dp).testTag("save_custom_report_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("अहवाल सेव्ह करा")
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
