package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MarathiDateUtils
import com.example.model.CookInfo
import com.example.model.SchoolNotice
import com.example.model.SchoolProfile
import com.example.model.UserRole
import com.example.pdf.FileExportHelper
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolSaffron
import com.example.ui.theme.SchoolTeal
import java.io.File

@Composable
fun BackupAndSettingsScreen(
    profile: SchoolProfile,
    userEmail: String,
    userRole: UserRole,
    syncError: String?,
    importLoading: Boolean = false,
    onBack: () -> Unit,
    onSaveProfile: (SchoolProfile) -> Unit,
    onExportFullBackup: () -> File,
    onRestoreBackupUri: (Uri) -> Unit,
    onImportFromUrlOrText: (String) -> Unit,
    onDownloadSampleSheet: () -> Unit,
    onExportStudentsCsv: () -> Unit,
    onExportPoshanCsv: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    var schoolName by remember(profile) { mutableStateOf(profile.schoolName) }
    var taluka by remember(profile) { mutableStateOf(profile.taluka) }
    var district by remember(profile) { mutableStateOf(profile.district) }
    var kendra by remember(profile) { mutableStateOf(profile.kendra) }
    var udise by remember(profile) { mutableStateOf(profile.udise) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var pat1to5 by remember(profile) { mutableStateOf(profile.pat1to5.toString()) }
    var pat6to8 by remember(profile) { mutableStateOf(profile.pat6to8.toString()) }
    var rate1to5 by remember(profile) { mutableStateOf(profile.rate1to5.toString()) }
    var rate6to8 by remember(profile) { mutableStateOf(profile.rate6to8.toString()) }
    var adminPin by remember(profile) { mutableStateOf(profile.adminPin) }
    val cooks = remember(profile) { mutableStateListOf(*profile.cooks.toTypedArray()) }
    var sheetUrlOrText by remember { mutableStateOf("") }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onRestoreBackupUri(uri)
        }
    }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "डेटा बॅकअप, ऑटो-सिंक व सेटिंग्ज",
                subtitle = userEmail.ifBlank { profile.schoolName },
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cloud Auto-Sync Status Card
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = SchoolEmerald)
                        Text("रिअल-टाइम मल्टी-डिव्हाइस ऑटो-सिंक सक्रिय", fontWeight = FontWeight.ExtraBold, color = SchoolEmerald)
                    }
                    Text(
                        text = "लॉगिन खाते: ${userEmail.ifBlank { "Google खाते" }}\nयाच Google खात्याने दुसऱ्या मोबाईलवर लॉगिन केल्यास विद्यार्थी रजिस्टर, उपस्थिती, पोषण आहार व कस्टम अहवाल आपोआप सिंक होतात.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!syncError.isNullOrBlank()) {
                        Text(syncError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google खात्यातून साइन आऊट करा")
                    }
                }
            }

            // Backup, Restore & Sheet Import Card
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("📥 माहिती भरलेली शीट व बॅकअप फाईल इम्पोर्ट", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                    Text(
                        text = "तुमच्याकडील Excel (.xlsx / .xls), CSV शीट, Google Sheet लिंक किंवा जुनी JSON बॅकअप फाईल (रजिस्टर / पोषण आहार HTML किंवा अ‍ॅप बॅकअप) थेट इम्पोर्ट करा.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                restoreLauncher.launch(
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
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("import_sheet_file_button")
                        ) {
                            if (importLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("वाचत आहे...", maxLines = 1)
                            } else {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("भरलेली शीट निवडा (Excel/CSV)", maxLines = 1)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        enabled = !importLoading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_backup_json_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON बॅकअप फाईलमधून डेटा रिस्टोअर करा")
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = sheetUrlOrText,
                        onValueChange = { sheetUrlOrText = it },
                        label = { Text("Google Sheet लिंक किंवा कॉपी केलेला CSV/JSON डेटा") },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("google_sheet_url_input")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onImportFromUrlOrText(sheetUrlOrText) },
                            enabled = !importLoading && sheetUrlOrText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("import_google_sheet_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("लिंक / डेटा आणा", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onDownloadSampleSheet,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("download_sample_sheet_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("नमुना शीट", maxLines = 1)
                        }
                    }

                    HorizontalDivider()
                    Text("💾 नवीन बॅकअप घ्या व Excel CSV डाऊनलोड", fontWeight = FontWeight.Bold, color = SchoolNavy, fontSize = 13.sp)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExportFullBackup() },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_json_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("बॅकअप सेव्ह", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val f = onExportFullBackup()
                                FileExportHelper.shareFile(context, f, "application/json", "बॅकअप फाईल शेअर करा")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("बॅकअप शेअर", maxLines = 1)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExportStudentsCsv, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("रजिस्टर CSV", maxLines = 1)
                        }
                        OutlinedButton(onClick = onExportPoshanCsv, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("पोषण आहार CSV", maxLines = 1)
                        }
                    }
                }
            }

            // School Profile & Cooks Editor
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏫 शाळा माहिती व पोषण आहार दर सेटिंग्ज", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                    OutlinedTextField(schoolName, { schoolName = it }, label = { Text("शाळेचे नाव") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(taluka, { taluka = it }, label = { Text("तालुका") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(district, { district = it }, label = { Text("जिल्हा") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(kendra, { kendra = it }, label = { Text("केंद्र") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(udise, { udise = it }, label = { Text("यु.डायस नं.") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, label = { Text("फोन नंबर") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(email, { email = it }, label = { Text("ई-मेल") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(pat1to5, { pat1to5 = it.filter { c -> c.isDigit() } }, label = { Text("पट १ ते ५") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(pat6to8, { pat6to8 = it.filter { c -> c.isDigit() } }, label = { Text("पट ६ ते ८") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(rate1to5, { rate1to5 = it }, label = { Text("दर १ ते ५ (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(rate6to8, { rate6to8 = it }, label = { Text("दर ६ ते ८ (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    if (userRole == UserRole.ADMIN) {
                        OutlinedTextField(adminPin, { adminPin = it }, label = { Text("अ‍ॅडमिन लॉगिन पिन") }, modifier = Modifier.fillMaxWidth())
                    }

                    Text("स्वयंपाकी / मदतनीस माहिती (प्रपत्र-ब व मासिक पत्रकासाठी)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SchoolSaffron)
                    cooks.forEachIndexed { idx, c ->
                        Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(c.name, { cooks[idx] = c.copy(name = it) }, label = { Text("स्वयंपाकी ${idx + 1} नाव") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(c.cat, { cooks[idx] = c.copy(cat = it) }, label = { Text("प्रवर्ग") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(c.bpl, { cooks[idx] = c.copy(bpl = it) }, label = { Text("BPL?") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(c.pay.toString(), { cooks[idx] = c.copy(pay = it.toLongOrNull() ?: 0L) }, label = { Text("मानधन") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                profile.copy(
                                    schoolName = schoolName,
                                    taluka = taluka,
                                    district = district,
                                    kendra = kendra,
                                    udise = udise,
                                    phone = phone,
                                    email = email,
                                    pat1to5 = pat1to5.toIntOrNull() ?: 113,
                                    pat6to8 = pat6to8.toIntOrNull() ?: 0,
                                    rate1to5 = rate1to5.toDoubleOrNull() ?: 2.36,
                                    rate6to8 = rate6to8.toDoubleOrNull() ?: 3.54,
                                    adminPin = adminPin.ifBlank { "1234" },
                                    cooks = cooks.toList()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_school_profile_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("शाळा माहिती सेव्ह व सिंक करा")
                    }
                }
            }
        }
    }
}

@Composable
fun NoticesInfoScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    notices: List<SchoolNotice>,
    onBack: () -> Unit,
    onSaveNotice: (SchoolNotice) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("सूचना") }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "सूचना, दिनविशेष व शाळा माहिती",
                subtitle = "${profile.schoolName} • UDISE: ${profile.udise}",
                userRole = userRole,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(profile.schoolName, fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        Text("ता. ${profile.taluka}, जि. ${profile.district} | केंद्र: ${profile.kendra}", fontSize = 12.5.sp)
                        Text("UDISE: ${profile.udise} | फोन: ${profile.phone} | ई-मेल: ${profile.email}", fontSize = 12.sp)
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("📢 नवीन सूचना किंवा दिनविशेष जोडा", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        SimpleDropdown(
                            label = "प्रकार",
                            selected = category,
                            options = listOf("सूचना", "दिनविशेष", "पालक संदेश", "परिपत्रक"),
                            onSelect = { category = it }
                        )
                        OutlinedTextField(title, { title = it }, label = { Text("शीर्षक") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(content, { content = it }, label = { Text("तपशील") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (title.isNotBlank() && content.isNotBlank()) {
                                    onSaveNotice(
                                        SchoolNotice(
                                            title = title.trim(),
                                            content = content.trim(),
                                            category = category,
                                            noticeDate = MarathiDateUtils.todayDDMMYYYY()
                                        )
                                    )
                                    title = ""
                                    content = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("सूचना प्रकाशित करा")
                        }
                    }
                }
            }

            items(notices, key = { it.id }) { n ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${n.category} • ${n.noticeDate}", fontSize = 11.5.sp, color = SchoolRoyalBlue, fontWeight = FontWeight.Bold)
                                Text(n.title, fontWeight = FontWeight.ExtraBold)
                            }
                            Row {
                                IconButton(
                                    onClick = { FileExportHelper.sharePlainText(context, n.title, "${n.title}\n${n.content}") },
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Default.Share, contentDescription = "शेअर", tint = SchoolTeal) }
                                IconButton(
                                    onClick = { onDeleteNotice(n.id) },
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Default.Delete, contentDescription = "हटवा", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                        Text(n.content, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
