package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.core.MarathiDateUtils
import com.example.model.COMMON_NORM_KEYS
import com.example.model.POSHAN_ITEMS
import com.example.model.PULSE_NORM_KEYS
import com.example.model.PoshanConfig
import com.example.model.PoshanDayEntry
import com.example.model.PoshanMonthData
import com.example.model.PoshanMonthSummary
import com.example.model.PoshanStockEntry
import com.example.model.SchoolProfile
import com.example.model.UserRole
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolSaffron
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun PoshanScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    classGroup: String,
    year: Int,
    monthZero: Int,
    activeDay: Int,
    monthData: PoshanMonthData,
    summary: PoshanMonthSummary,
    config: PoshanConfig,
    aiLoading: Boolean,
    onBack: () -> Unit,
    onContextChange: (String, Int, Int) -> Unit,
    onDaySelect: (Int) -> Unit,
    onSaveDay: (PoshanDayEntry) -> Unit,
    onDeleteDay: (Int) -> Unit,
    onAddSunday: () -> Unit,
    onPullAttendanceForDay: () -> Pair<Int, Int>?,
    onSaveStock: (PoshanMonthData) -> Unit,
    onCarryForwardPrev: () -> Unit,
    onCarryForwardNext: () -> Unit,
    onSaveConfig: (PoshanConfig, Boolean) -> Unit,
    onApplyShortcutMaster: (Map<String, Double>, String) -> Unit,
    onResetRecipes: () -> Unit,
    onCalcDayUsage: (PoshanDayEntry, String) -> Pair<Map<String, Double>, Double>,
    onAiFillPoshan: (String, (Int, Int, String, String) -> Unit) -> Unit,
    onGeneratePoshanPdf: suspend (String, String) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onExportCsv: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    BackHandler {
        if (subTab != 0) subTab = 0 else onBack()
    }

    val classOptions = listOf("1to5" to "वर्ग १ ते ५", "6to8" to "वर्ग ६ ते ८")
    val monthYearOptions = remember {
        buildList {
            listOf(2025, 2026, 2027).forEach { y ->
                for (m in 0 until 12) {
                    add((y to m) to "${MarathiDateUtils.MONTHS_MR[m]} $y")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "शालेय पोषण आहार (PM POSHAN)",
                subtitle = "${MarathiDateUtils.MONTHS_MR[monthZero]} $year • ${if (classGroup == "1to5") "वर्ग १ ते ५" else "वर्ग ६ ते ८"}",
                userRole = userRole,
                onBack = onBack,
                actions = {
                    IconButton(onClick = onExportCsv, modifier = Modifier.testTag("poshan_csv_button")) {
                        Icon(Icons.Default.Download, contentDescription = "पोषण CSV", tint = Color.White)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Context Selectors + 4 Summary Cards
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimpleDropdown(
                            label = "इयत्ता गट",
                            selected = classOptions.find { it.first == classGroup }?.second ?: "वर्ग १ ते ५",
                            options = classOptions.map { it.second },
                            onSelect = { chosen ->
                                val key = classOptions.find { it.second == chosen }?.first ?: "1to5"
                                onContextChange(key, year, monthZero)
                            },
                            modifier = Modifier.weight(0.42f)
                        )
                        SimpleDropdown(
                            label = "महिना व वर्ष",
                            selected = "${MarathiDateUtils.MONTHS_MR[monthZero]} $year",
                            options = monthYearOptions.map { it.second },
                            onSelect = { chosen ->
                                val found = monthYearOptions.find { it.second == chosen }?.first
                                if (found != null) onContextChange(classGroup, found.first, found.second)
                            },
                            modifier = Modifier.weight(0.58f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PoshanStatChip("शिजवलेले", "${summary.cookedDays} दि.", SchoolRoyalBlue, Modifier.weight(1f))
                        PoshanStatChip("एकूण ताट", "${summary.totalPlates}", SchoolEmerald, Modifier.weight(1f))
                        PoshanStatChip("तांदूळ शिल्लक", "${String.format(Locale.US, "%.1f", summary.remRice)} kg", SchoolSaffron, Modifier.weight(1f))
                        PoshanStatChip("अनुदान", "₹${String.format(Locale.US, "%.0f", summary.remFund)}", SchoolPurple, Modifier.weight(1f))
                    }
                }
            }

            TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = SchoolNavy) {
                Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("📝 नोंद", maxLines = 1) })
                Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("📦 साठा", maxLines = 1) })
                Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("🍛 मेनू", maxLines = 1) })
                Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("📊 अहवाल", maxLines = 1) })
            }

            when (subTab) {
                0 -> PoshanDailyEntryTab(
                    profile = profile,
                    classGroup = classGroup,
                    year = year,
                    monthZero = monthZero,
                    activeDay = activeDay,
                    monthData = monthData,
                    config = config,
                    aiLoading = aiLoading,
                    onDaySelect = onDaySelect,
                    onSaveDay = onSaveDay,
                    onDeleteDay = onDeleteDay,
                    onAddSunday = onAddSunday,
                    onPullAttendanceForDay = onPullAttendanceForDay,
                    onCalcDayUsage = onCalcDayUsage,
                    onAiFillPoshan = onAiFillPoshan,
                    onGoReports = { subTab = 3 },
                    onShowToast = onShowToast
                )
                1 -> PoshanStockTab(
                    monthData = monthData,
                    summary = summary,
                    onSaveStock = onSaveStock,
                    onCarryForwardPrev = onCarryForwardPrev,
                    onCarryForwardNext = onCarryForwardNext
                )
                2 -> PoshanMenuSettingTab(
                    classGroup = classGroup,
                    config = config,
                    onSaveConfig = onSaveConfig,
                    onApplyShortcutMaster = onApplyShortcutMaster,
                    onResetRecipes = onResetRecipes
                )
                3 -> PoshanReportsTab(
                    profile = profile,
                    classGroup = classGroup,
                    year = year,
                    monthZero = monthZero,
                    monthData = monthData,
                    summary = summary,
                    config = config,
                    onGeneratePoshanPdf = onGeneratePoshanPdf,
                    onOpenPdf = onOpenPdf,
                    onDownloadPdf = onDownloadPdf,
                    onSharePdf = onSharePdf,
                    onExportCsv = onExportCsv
                )
            }
        }
    }
}

@Composable
private fun PoshanStatChip(label: String, valText: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valText, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = accent, maxLines = 1)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun PoshanDailyEntryTab(
    profile: SchoolProfile,
    classGroup: String,
    year: Int,
    monthZero: Int,
    activeDay: Int,
    monthData: PoshanMonthData,
    config: PoshanConfig,
    aiLoading: Boolean,
    onDaySelect: (Int) -> Unit,
    onSaveDay: (PoshanDayEntry) -> Unit,
    onDeleteDay: (Int) -> Unit,
    onAddSunday: () -> Unit,
    onPullAttendanceForDay: () -> Pair<Int, Int>?,
    onCalcDayUsage: (PoshanDayEntry, String) -> Pair<Map<String, Double>, Double>,
    onAiFillPoshan: (String, (Int, Int, String, String) -> Unit) -> Unit,
    onGoReports: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val daysList = remember(monthData) { monthData.days.values.sortedBy { it.day } }
    val currentDayEntry = remember(daysList, activeDay) {
        daysList.find { it.day == activeDay } ?: daysList.firstOrNull() ?: PoshanDayEntry()
    }

    var dayType by remember(currentDayEntry) { mutableStateOf(currentDayEntry.type) }
    var recipeId by remember(currentDayEntry) { mutableStateOf(currentDayEntry.recipeId.ifBlank { "w1d1" }) }
    var patText by remember(currentDayEntry) { mutableStateOf(currentDayEntry.pat.toString()) }
    var benText by remember(currentDayEntry) { mutableStateOf(currentDayEntry.beneficiaries.toString()) }
    var aiPrompt by remember { mutableStateOf("") }

    val voiceLauncher = rememberMarathiVoiceLauncher(
        onResult = { spoken ->
            aiPrompt = spoken
            onAiFillPoshan(spoken) { ben, pat, type, rec ->
                benText = ben.toString()
                patText = pat.toString()
                if (currentDayEntry.dow != 0) dayType = type
                recipeId = rec
            }
        },
        onUnavailable = { onShowToast("व्हॉईस उपलब्ध नाही; खाली मजकूर लिहा.") }
    )

    val dayOptions = daysList.map { d ->
        val dd = d.day.toString().padStart(2, '0')
        val mm = (monthZero + 1).toString().padStart(2, '0')
        val dowName = MarathiDateUtils.DAYS_MR.getOrElse(d.dow) { "" }.take(3)
        "$dd/$mm/$year ($dowName)"
    }
    val currentDayLabel = dayOptions.getOrElse((currentDayEntry.day - 1).coerceAtLeast(0)) { "" }

    val typeOptions = listOf(
        "working" to "कार्यदिवस (अन्न शिजवलेले)",
        "govt_holiday" to "शासकीय सुट्टी",
        "other_holiday" to "इतर सुट्टी",
        "sunday" to "रविवार सुट्टी"
    )
    val recipes = config.recipes
    val selectedRecipe = recipes.find { it.id == recipeId } ?: recipes.firstOrNull()

    val previewEntry = currentDayEntry.copy(
        type = if (currentDayEntry.dow == 0) "sunday" else dayType,
        pat = patText.toIntOrNull() ?: 0,
        beneficiaries = benText.toIntOrNull() ?: 0,
        recipeId = recipeId,
        savedFlag = true
    )
    val (liveMats, liveFund) = onCalcDayUsage(previewEntry, classGroup)
    val savedDays = remember(daysList) { daysList.filter { it.savedFlag } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI + Intercommunication Bar
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEEF2FF)), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val res = onPullAttendanceForDay()
                                if (res != null) {
                                    patText = res.first.toString()
                                    benText = res.second.toString()
                                    if (currentDayEntry.dow != 0) dayType = "working"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("poshan_pull_attendance_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("उपस्थिती मधून ताट घ्या", maxLines = 1, fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = voiceLauncher,
                            enabled = !aiLoading,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "बोलून भरा")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("बोलून भरा")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = { Text("उदा. आज ८५ मुली जेवल्या मटार पुलाव...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (aiPrompt.isNotBlank()) {
                                    onAiFillPoshan(aiPrompt) { ben, pat, type, rec ->
                                        benText = ben.toString()
                                        patText = pat.toString()
                                        if (currentDayEntry.dow != 0) dayType = type
                                        recipeId = rec
                                    }
                                }
                            },
                            enabled = !aiLoading,
                            modifier = Modifier.height(52.dp)
                        ) {
                            if (aiLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            else Icon(Icons.Default.AutoAwesome, contentDescription = "AI भरा")
                        }
                    }
                }
            }
        }

        // Daily Entry Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val rate = if (classGroup == "1to5") profile.rate1to5 else profile.rate6to8
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("✍️ दैनंदिन नोंद भरा", fontWeight = FontWeight.ExtraBold, color = SchoolSaffron)
                        Text("दर: ₹${String.format(Locale.US, "%.2f", rate)} / ताट", fontWeight = FontWeight.Bold, color = SchoolRoyalBlue, fontSize = 12.sp)
                    }

                    SimpleDropdown(
                        label = "दिनांक (तारीख)",
                        selected = currentDayLabel,
                        options = dayOptions,
                        onSelect = { chosen ->
                            val idx = dayOptions.indexOf(chosen)
                            if (idx >= 0) onDaySelect(daysList[idx].day)
                        }
                    )

                    if (currentDayEntry.dow != 0) {
                        SimpleDropdown(
                            label = "दिवसाचा प्रकार",
                            selected = typeOptions.find { it.first == dayType }?.second ?: "कार्यदिवस",
                            options = typeOptions.take(3).map { it.second },
                            onSelect = { chosen ->
                                dayType = typeOptions.find { it.second == chosen }?.first ?: "working"
                            }
                        )
                    } else {
                        Text("रविवार सुट्टी (आपोआप)", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                    }

                    val recLabels = recipes.map { "आ.${it.week} (${MarathiDateUtils.DAYS_MR.getOrElse(it.dow) { "" }}): ${it.name}" }
                    SimpleDropdown(
                        label = "मेनू निवडा",
                        selected = selectedRecipe?.let { "आ.${it.week} (${MarathiDateUtils.DAYS_MR.getOrElse(it.dow) { "" }}): ${it.name}" } ?: "",
                        options = recLabels,
                        onSelect = { chosen ->
                            val idx = recLabels.indexOf(chosen)
                            if (idx >= 0) recipeId = recipes[idx].id
                        }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = patText,
                            onValueChange = { patText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("एकूण पटसंख्या") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = benText,
                            onValueChange = { benText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("लाभार्थी (ताट संख्या)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("poshan_beneficiaries_input")
                        )
                    }

                    Text(
                        text = "इंधन व भाजीपाला खर्च: ₹ ${String.format(Locale.US, "%.2f", liveFund)}",
                        fontWeight = FontWeight.ExtraBold,
                        color = SchoolNavy
                    )

                    // Live 16 materials grid
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF8FAFC), border = BorderStroke(1.dp, Color(0xFFE2E8F0))) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("वापरलेले साहित्य (तांदूळ kg, इतर सर्व साहित्य g):", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            POSHAN_ITEMS.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { it ->
                                        val v = liveMats[it.key] ?: 0.0
                                        val formatted = if (it.riceFlag) String.format(Locale.US, "%.3f kg", v) else String.format(Locale.US, "%.1f g", v)
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(it.name, fontSize = 12.sp)
                                            Text(formatted, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SchoolRoyalBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveDay(previewEntry) },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("poshan_save_day_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("नोंद सेव्ह करा")
                        }
                        OutlinedButton(
                            onClick = onGoReports,
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("तयार अहवाल पहा")
                        }
                    }
                }
            }
        }

        // Saved Days List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📌 सेव्ह केलेल्या दिवसांची नोंद (${savedDays.size} दिवस)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedButton(onClick = onAddSunday, modifier = Modifier.height(48.dp)) {
                    Text("+ रविवार जोडा")
                }
            }
        }

        itemsIndexed(savedDays, key = { _, d -> d.day }) { idx, d ->
            val (mats, fund) = onCalcDayUsage(d, classGroup)
            val recName = recipes.find { it.id == d.recipeId }?.name ?: ""
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}) दि. ${d.day} (${MarathiDateUtils.DAYS_MR.getOrElse(d.dow) { "" }}) — ${if (d.type == "working") recName else "सुट्टी"}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "पट: ${d.pat} | ताट: ${d.beneficiaries} | तांदूळ: ${String.format(Locale.US, "%.3f", mats["rice"] ?: 0.0)} kg | ₹${String.format(Locale.US, "%.2f", fund)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDaySelect(d.day) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "बदला", tint = SchoolRoyalBlue)
                    }
                    IconButton(onClick = { onDeleteDay(d.day) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "काढून टाका", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun PoshanStockTab(
    monthData: PoshanMonthData,
    summary: PoshanMonthSummary,
    onSaveStock: (PoshanMonthData) -> Unit,
    onCarryForwardPrev: () -> Unit,
    onCarryForwardNext: () -> Unit
) {
    var riceDate by remember(monthData) { mutableStateOf(monthData.riceDate) }
    var grocDate by remember(monthData) { mutableStateOf(monthData.grocDate) }
    var fundOp by remember(monthData) { mutableStateOf(monthData.fundOp.toString()) }
    var fundRec by remember(monthData) { mutableStateOf(monthData.fundRec.toString()) }
    var demandDays by remember(monthData) { mutableStateOf(monthData.demandDays.toString()) }

    val openingMap = remember(monthData) {
        mutableStateMapOf<String, String>().apply {
            POSHAN_ITEMS.forEach { put(it.key, (monthData.stock[it.key]?.opening ?: 0.0).toString()) }
        }
    }
    val receivedMap = remember(monthData) {
        mutableStateMapOf<String, String>().apply {
            POSHAN_ITEMS.forEach { put(it.key, (monthData.stock[it.key]?.received ?: 0.0).toString()) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📦 धान्यादी साठा व कॅरी फॉरवर्ड", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCarryForwardPrev, colors = ButtonDefaults.buttonColors(containerColor = SchoolSaffron), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("⬅️ मागील शिल्लक आणा", fontSize = 11.5.sp, maxLines = 1)
                        }
                        Button(onClick = onCarryForwardNext, colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("➡️ पुढील महिन्यात पाठवा", fontSize = 11.5.sp, maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(riceDate, { riceDate = it }, label = { Text("तांदूळ प्राप्त दि.") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(grocDate, { grocDate = it }, label = { Text("धान्यादी प्राप्त दि.") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(fundOp, { fundOp = it }, label = { Text("सुरुवात अनुदान ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(fundRec, { fundRec = it }, label = { Text("प्राप्त अनुदान ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(demandDays, { demandDays = it.filter { c -> c.isDigit() } }, label = { Text("मागणी दि.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.75f))
                    }
                    Button(
                        onClick = {
                            val newStock = POSHAN_ITEMS.associate { it.key to PoshanStockEntry(
                                opening = openingMap[it.key]?.toDoubleOrNull() ?: 0.0,
                                received = receivedMap[it.key]?.toDoubleOrNull() ?: 0.0
                            ) }
                            onSaveStock(
                                monthData.copy(
                                    riceDate = riceDate,
                                    grocDate = grocDate,
                                    fundOp = fundOp.toDoubleOrNull() ?: 0.0,
                                    fundRec = fundRec.toDoubleOrNull() ?: 0.0,
                                    demandDays = demandDays.toIntOrNull() ?: 20,
                                    stock = newStock
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("poshan_save_stock_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("साठा सेव्ह करा")
                    }
                }
            }
        }

        itemsIndexed(POSHAN_ITEMS) { idx, it ->
            val op = openingMap[it.key]?.toDoubleOrNull() ?: 0.0
            val rec = receivedMap[it.key]?.toDoubleOrNull() ?: 0.0
            val used = summary.usedKg[it.key] ?: 0.0
            val rem = (op + rec) - used
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${idx + 1}. ${it.name} (kg)", fontWeight = FontWeight.Bold)
                        Text(
                            text = "वापर: ${String.format(Locale.US, "%.3f", used)} | शिल्लक: ${String.format(Locale.US, "%.3f", rem)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (rem < 0) MaterialTheme.colorScheme.error else SchoolEmerald
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = openingMap[it.key] ?: "0",
                            onValueChange = { valStr -> openingMap[it.key] = valStr },
                            label = { Text("मागील शिल्लक (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = receivedMap[it.key] ?: "0",
                            onValueChange = { valStr -> receivedMap[it.key] = valStr },
                            label = { Text("चालू प्राप्त (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PoshanMenuSettingTab(
    classGroup: String,
    config: PoshanConfig,
    onSaveConfig: (PoshanConfig, Boolean) -> Unit,
    onApplyShortcutMaster: (Map<String, Double>, String) -> Unit,
    onResetRecipes: () -> Unit
) {
    var weekPattern by remember(config.weekPattern) { mutableStateOf(config.weekPattern) }
    val normsSource = if (classGroup == "1to5") config.masterNorms1to5 else config.masterNorms6to8
    val normsMap = remember(config, classGroup) {
        mutableStateMapOf<String, String>().apply {
            POSHAN_ITEMS.forEach { put(it.key, (normsSource[it.key] ?: 0.0).toString()) }
        }
    }

    val patternOptions = listOf(
        "alt_13_24" to "१ ला व ३ रा आठवडा समान | २ रा व ४ था समान",
        "same_all" to "चारही आठवडे १ ल्या आठवड्याचाच मेनू",
        "custom_manual" to "कस्टमाईज (प्रत्येक दिवस स्वतंत्र)"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📅 १. आठवडा पॅटर्न सेटिंग", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                    SimpleDropdown(
                        label = "आठवडा पॅटर्न",
                        selected = patternOptions.find { it.first == weekPattern }?.second ?: "",
                        options = patternOptions.map { it.second },
                        onSelect = { chosen ->
                            weekPattern = patternOptions.find { it.second == chosen }?.first ?: "alt_13_24"
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveConfig(config.copy(weekPattern = weekPattern), true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolSaffron),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("चालू महिन्यावर लागू करा", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onResetRecipes, modifier = Modifier.height(48.dp)) {
                            Text("शासन रिसेट")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚡ २. शॉर्टकट मास्टर (तांदूळ, मसाले व कडधान्य)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                    (COMMON_NORM_KEYS + PULSE_NORM_KEYS).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { k ->
                                val itemName = POSHAN_ITEMS.find { it.key == k }?.name ?: k
                                OutlinedTextField(
                                    value = normsMap[k] ?: "0",
                                    onValueChange = { normsMap[k] = it },
                                    label = { Text("$itemName (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val parsed = normsMap.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
                            onApplyShortcutMaster(parsed, classGroup)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("⚡ सर्व १२ मेनूमध्ये प्रमाण लागू करा व सेव्ह करा")
                    }
                }
            }
        }

        itemsIndexed(config.recipes) { _, rec ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "आठवडा ${rec.week} (${MarathiDateUtils.DAYS_MR.getOrElse(rec.dow) { "" }}): ${rec.name}",
                        fontWeight = FontWeight.Bold
                    )
                    val pMap = if (classGroup == "1to5") rec.p1 else rec.p2
                    val summaryStr = pMap.entries.filter { it.value > 0 }.joinToString(" | ") { (k, v) ->
                        val n = POSHAN_ITEMS.find { it.key == k }?.name ?: k
                        "$n: ${v}g"
                    }
                    Text(summaryStr, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PoshanReportsTab(
    profile: SchoolProfile,
    classGroup: String,
    year: Int,
    monthZero: Int,
    monthData: PoshanMonthData,
    summary: PoshanMonthSummary,
    config: PoshanConfig,
    onGeneratePoshanPdf: suspend (String, String) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onExportCsv: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var repType by remember { mutableStateOf("r1") }
    var orient by remember { mutableStateOf("landscape") }
    var busy by remember { mutableStateOf(false) }

    val repOptions = listOf(
        "r1" to "१. दैनंदिन खर्च नोंदवही भाग-१ (तांदूळ)",
        "r2" to "२. दैनंदिन खर्च नोंदवही भाग-२ (धान्यादी)",
        "r3" to "३. राष्ट्रीय मध्यान्ह भोजन प्रपत्र-ब",
        "r4" to "४. ऑनलाईन मासिक माहिती पत्रक"
    )
    val orientOptions = listOf(
        "portrait" to "उभे A4 (Portrait)",
        "landscape" to "आडवे A4 (Landscape)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SimpleDropdown(
                    label = "अहवाल प्रकार निवडा",
                    selected = repOptions.find { it.first == repType }?.second ?: "",
                    options = repOptions.map { it.second },
                    onSelect = { chosen -> repType = repOptions.find { it.second == chosen }?.first ?: "r1" }
                )
                SimpleDropdown(
                    label = "A4 कागद आकार",
                    selected = orientOptions.find { it.first == orient }?.second ?: "",
                    options = orientOptions.map { it.second },
                    onSelect = { chosen -> orient = orientOptions.find { it.second == chosen }?.first ?: "landscape" }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val f = onGeneratePoshanPdf(repType, orient)
                                busy = false
                                onOpenPdf(f)
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF पहा")
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val f = onGeneratePoshanPdf(repType, orient)
                                busy = false
                                onDownloadPdf(f)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("poshan_download_pdf_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("डाऊनलोड")
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val f = onGeneratePoshanPdf(repType, orient)
                                busy = false
                                onSharePdf(f)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("poshan_share_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("शेअर")
                    }
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("📊 Excel / CSV डाऊनलोड करा")
                }
            }
        }

        // Live Report Table Summary Preview
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = repOptions.find { it.first == repType }?.second.orEmpty(),
                    fontWeight = FontWeight.ExtraBold,
                    color = SchoolNavy
                )
                Text(
                    text = "${profile.schoolName} (${profile.udise}) | ${MarathiDateUtils.MONTHS_MR[monthZero]} $year",
                    fontSize = 12.sp
                )
                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.background(Color(0xFFE2E8F0))) {
                        listOf("वस्तूचे नाव", "मागील शिल्लक", "चालू प्राप्त", "एकूण", "वापर", "अखेर शिल्लक").forEach { h ->
                            Box(modifier = Modifier.width(88.dp).border(1.dp, Color.Black).padding(5.dp)) {
                                Text(h, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    POSHAN_ITEMS.forEach { it ->
                        val op = monthData.stock[it.key]?.opening ?: 0.0
                        val rec = monthData.stock[it.key]?.received ?: 0.0
                        val tot = op + rec
                        val u = summary.usedKg[it.key] ?: 0.0
                        val rem = tot - u
                        Row {
                            listOf(
                                it.name,
                                String.format(Locale.US, "%.2f", op),
                                String.format(Locale.US, "%.2f", rec),
                                String.format(Locale.US, "%.2f", tot),
                                String.format(Locale.US, "%.3f", u),
                                String.format(Locale.US, "%.3f", rem)
                            ).forEach { cell ->
                                Box(modifier = Modifier.width(88.dp).border(1.dp, Color.Gray).padding(5.dp)) {
                                    Text(cell, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
