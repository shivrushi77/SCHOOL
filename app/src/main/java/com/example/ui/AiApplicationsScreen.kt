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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MarathiDateUtils
import com.example.model.SavedApplication
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.UserRole
import com.example.pdf.FileExportHelper
import com.example.ui.theme.SchoolEmerald
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.SchoolTeal
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AiApplicationsScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    students: List<StudentRecord>,
    savedApplications: List<SavedApplication>,
    aiDraft: String,
    aiLoading: Boolean,
    onBack: () -> Unit,
    onGenerateAiApp: (String, String, Boolean) -> Unit,
    onUpdateDraft: (String) -> Unit,
    onSaveApplication: (String, String, String, String, String) -> Unit,
    onDeleteApplication: (String) -> Unit,
    onGenerateAppPdf: suspend (SavedApplication) -> File,
    onOpenPdf: (File) -> Unit,
    onDownloadPdf: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf("अर्ज") }
    var promptText by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("गट शिक्षणाधिकारी, पंचायत समिती ${profile.taluka}") }
    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var selectedStudentName by remember { mutableStateOf("कोणी नाही (सामान्य)") }
    var includeLiveContext by remember { mutableStateOf(true) }
    var busyPdf by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    val voiceLauncher = rememberMarathiVoiceLauncher(
        onResult = { spoken ->
            promptText = spoken
            if (subject.isBlank()) subject = spoken.take(60)
            if (title.isBlank()) title = spoken.take(40)
            onGenerateAiApp(spoken, selectedCategory, includeLiveContext)
        },
        onUnavailable = { onShowToast("व्हॉईस उपलब्ध नाही; खाली आपली विनंती लिहा.") }
    )

    val quickTemplates = listOf(
        "अर्ज" to "पोषण आहार तांदूळ व धान्यादी मालाची पुढील महिन्याची मागणी करणेबाबत अर्ज लिहा.",
        "रजा अर्ज" to "आजच्या दिनांकाची एक दिवसाची नैमित्तिक रजा मंजूर करणेबाबत मुख्याध्यापकांना/गटशिक्षणाधिकाऱ्यांना अर्ज लिहा.",
        "शिष्यवृत्ती" to "शाळेतील पात्र विद्यार्थिनींना सावित्रीबाई फुले शिष्यवृत्ती मंजूर करणेबाबत प्रस्ताव तयार करा.",
        "दुरुस्ती निधी" to "शाळेच्या वर्गखोल्यांची दुरुस्ती व पिण्याच्या पाण्याची सोय करणेबाबत निधी मागणी अर्ज लिहा.",
        "पालक आमंत्रण" to "मासिक पालक-शिक्षक सभा व मुलींच्या उपस्थितीबाबत पालकांना आमंत्रण पत्र तयार करा."
    )

    fun currentDraftAsApp(): SavedApplication = SavedApplication(
        title = title.ifBlank { subject.ifBlank { selectedCategory } },
        recipient = recipient,
        subject = subject.ifBlank { title.ifBlank { selectedCategory } },
        bodyText = aiDraft,
        category = selectedCategory,
        relatedStudentName = if (selectedStudentName.startsWith("कोणी")) "" else selectedStudentName,
        issueDate = MarathiDateUtils.todayDDMMYYYY()
    )

    Scaffold(
        topBar = {
            SchoolModuleTopBar(
                title = "विविध अर्ज व AI सहाय्यक",
                subtitle = "बोलून किंवा लिहून अचूक मराठी अर्ज तयार करा",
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
            // Voice & Quick Templates Card
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "🎙️ बोलून किंवा माहिती देऊन मराठी अर्ज तयार करा",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolNavy
                        )

                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickTemplates.forEach { (cat, tplPrompt) ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = cat
                                        promptText = tplPrompt
                                        title = cat
                                        subject = tplPrompt.take(55)
                                    },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        val stuNames = listOf("कोणी नाही (सामान्य)") + students.map { "${it.studentName} (इ. ${it.currentClass})" }
                        SimpleDropdown(
                            label = "विद्यार्थ्याचा संदर्भ (ऐच्छिक)",
                            selected = selectedStudentName,
                            options = stuNames,
                            onSelect = { selectedStudentName = it }
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includeLiveContext, onCheckedChange = { includeLiveContext = it })
                            Text(
                                text = "शाळा, उपस्थिती व पोषण माहिती AI मध्ये स्वयंचलित जोडा",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("अर्जाचा विषय किंवा बोललेला मजकूर") },
                            placeholder = { Text("उदा. वर्ग ४ थी च्या मुलींच्या सहलीसाठी परवानगी मागणारा अर्ज लिहा...") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("ai_application_prompt_input")
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = voiceLauncher,
                                enabled = !aiLoading,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("ai_app_voice_button")
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "बोलून तयार करा")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("बोला (Voice)")
                            }
                            Button(
                                onClick = {
                                    if (promptText.isBlank()) {
                                        onShowToast("कृपया अर्जाचा विषय बोला किंवा लिहा.")
                                    } else {
                                        val fullPrompt = if (!selectedStudentName.startsWith("कोणी")) {
                                            "संबंधित विद्यार्थिनी: $selectedStudentName.\n$promptText"
                                        } else promptText
                                        onGenerateAiApp(fullPrompt, selectedCategory, includeLiveContext)
                                    }
                                },
                                enabled = !aiLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolPurple),
                                modifier = Modifier.weight(1.2f).height(50.dp).testTag("ai_app_generate_button")
                            ) {
                                if (aiLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI अर्ज तयार करा")
                                }
                            }
                        }
                    }
                }
            }

            // Editable Output & Export Card
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("✍️ तयार अर्ज (येथे एडिट व PDF करा)", fontWeight = FontWeight.ExtraBold, color = SchoolNavy)
                        OutlinedTextField(recipient, { recipient = it }, label = { Text("प्रति (प्राप्तकर्ता)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(subject, { subject = it }, label = { Text("विषय") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = aiDraft,
                            onValueChange = onUpdateDraft,
                            label = { Text("अर्जाचा संपूर्ण मजकूर") },
                            minLines = 8,
                            modifier = Modifier.fillMaxWidth().testTag("ai_app_body_editor")
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSaveApplication(title.ifBlank { selectedCategory }, recipient, subject, selectedCategory, selectedStudentName)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolRoyalBlue),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_ai_app_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("सेव्ह करा")
                            }
                            OutlinedButton(
                                enabled = aiDraft.isNotBlank() && !busyPdf,
                                onClick = {
                                    scope.launch {
                                        busyPdf = true
                                        val f = onGenerateAppPdf(currentDraftAsApp())
                                        busyPdf = false
                                        onOpenPdf(f)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF पहा")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = aiDraft.isNotBlank() && !busyPdf,
                                onClick = {
                                    scope.launch {
                                        busyPdf = true
                                        val f = onGenerateAppPdf(currentDraftAsApp())
                                        busyPdf = false
                                        onDownloadPdf(f)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolEmerald),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("डाऊनलोड")
                            }
                            Button(
                                enabled = aiDraft.isNotBlank() && !busyPdf,
                                onClick = {
                                    scope.launch {
                                        busyPdf = true
                                        val f = onGenerateAppPdf(currentDraftAsApp())
                                        busyPdf = false
                                        onSharePdf(f)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolTeal),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF शेअर")
                            }
                            OutlinedButton(
                                enabled = aiDraft.isNotBlank(),
                                onClick = {
                                    FileExportHelper.sharePlainText(context, subject.ifBlank { "अर्ज" }, aiDraft)
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("मजकूर शेअर", fontSize = 11.5.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Saved History
            if (savedApplications.isNotEmpty()) {
                item {
                    Text(
                        text = "📁 जतन केलेले अर्ज व पत्रे (${savedApplications.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                items(savedApplications, key = { it.id }) { app ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${app.category} • ${app.title}", fontWeight = FontWeight.Bold)
                                Text("${app.subject} (${app.issueDate})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    title = app.title
                                    recipient = app.recipient
                                    subject = app.subject
                                    selectedCategory = app.category
                                    onUpdateDraft(app.bodyText)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = "उघडा", tint = SchoolRoyalBlue)
                            }
                            IconButton(
                                onClick = { onDeleteApplication(app.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "काढून टाका", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
