package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PoshanMonthSummary
import com.example.model.SchoolProfile
import com.example.model.UserRole
import com.example.ui.theme.SchoolMaroon
import com.example.ui.theme.SchoolNavy
import com.example.ui.theme.SchoolPurple
import com.example.ui.theme.SchoolRoyalBlue
import com.example.ui.theme.TileGoldEnd
import com.example.ui.theme.TileGoldStart
import com.example.ui.theme.TileGreenEnd
import com.example.ui.theme.TileGreenStart
import com.example.ui.theme.TileLavenderEnd
import com.example.ui.theme.TileLavenderStart
import com.example.ui.theme.TileOrangeEnd
import com.example.ui.theme.TileOrangeStart
import com.example.ui.theme.TilePeachEnd
import com.example.ui.theme.TilePeachStart
import com.example.ui.theme.TilePinkEnd
import com.example.ui.theme.TilePinkStart
import com.example.ui.theme.TileSkyEnd
import com.example.ui.theme.TileSkyStart
import com.example.ui.theme.TileTealEnd
import com.example.ui.theme.TileTealStart
import com.example.viewmodel.AppScreen

private data class DashboardTileItem(
    val title: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    profile: SchoolProfile,
    userRole: UserRole,
    totalStudents: Int,
    todayPresent: Int,
    poshanSummary: PoshanMonthSummary,
    customReportsCount: Int,
    onSwitchRole: (UserRole) -> Unit,
    onVerifyAdminPin: (String) -> Boolean,
    onNavigate: (AppScreen) -> Unit,
    onOpenQuickOcr: () -> Unit,
    onOpenQuickCertificate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdminPinDialog by remember { mutableStateOf(false) }

    if (showAdminPinDialog) {
        AdminPinDialog(
            onDismiss = { showAdminPinDialog = false },
            onVerify = onVerifyAdminPin
        )
    }

    val topPrimaryTiles = remember(onNavigate) {
        listOf(
            DashboardTileItem("शाळा व्यवस्थापन", Icons.Default.School, TileOrangeStart, TileOrangeEnd, "tile_school_mgmt") {
                onNavigate(AppScreen.SCHOOL_MANAGEMENT)
            },
            DashboardTileItem("शिक्षक विभाग", Icons.Default.Groups, TileSkyStart, TileSkyEnd, "tile_teacher_dept") {
                onNavigate(AppScreen.TEACHER_DEPT)
            },
            DashboardTileItem("विद्यार्थी विभाग", Icons.Default.Badge, TileGreenStart, TileGreenEnd, "tile_student_dept") {
                onNavigate(AppScreen.SCHOOL_MANAGEMENT)
            },
            DashboardTileItem("शालेय पोषण आहार", Icons.Default.Restaurant, TileGoldStart, TileGoldEnd, "tile_poshan") {
                onNavigate(AppScreen.POSHAN)
            },
            DashboardTileItem("दैनिक उपस्थिती", Icons.Default.EventAvailable, TilePinkStart, TilePinkEnd, "tile_attendance") {
                onNavigate(AppScreen.ATTENDANCE)
            },
            DashboardTileItem("विविध अर्ज\n(ऑनलाईन / AI)", Icons.Default.EditNote, TileLavenderStart, TileLavenderEnd, "tile_ai_applications") {
                onNavigate(AppScreen.AI_APPLICATIONS)
            }
        )
    }

    val secondaryTiles = remember(onNavigate, onOpenQuickOcr, onOpenQuickCertificate) {
        listOf(
            DashboardTileItem("उपस्थिती भत्ता\n(SC / VJNT)", Icons.Default.Payments, TileGoldStart, TileGoldEnd, "tile_bhatta") {
                onNavigate(AppScreen.BHATTA)
            },
            DashboardTileItem("जातवार पटसंख्या\nव अल्पसंख्याक", Icons.Default.TableChart, TileTealStart, TileTealEnd, "tile_jatvar") {
                onNavigate(AppScreen.JATVAR)
            },
            DashboardTileItem("जनरल रजिस्टर", Icons.Default.FolderCopy, TileGreenStart, TileGreenEnd, "tile_general_register") {
                onNavigate(AppScreen.SCHOOL_MANAGEMENT)
            },
            DashboardTileItem("अहवाल व सांख्यिकी", Icons.Default.Assessment, TileSkyStart, TileSkyEnd, "tile_reports_stats") {
                onNavigate(AppScreen.ADMIN_REPORTS)
            },
            DashboardTileItem("फोटो OCR\nव उपक्रम", Icons.Default.DocumentScanner, TilePeachStart, TilePeachEnd, "tile_photo_ocr") {
                onOpenQuickOcr()
            },
            DashboardTileItem("सूचना व\nदिनविशेष", Icons.Default.NotificationsActive, TileLavenderStart, TileLavenderEnd, "tile_notices") {
                onNavigate(AppScreen.NOTICES_INFO)
            },
            DashboardTileItem("प्रमाणपत्रे\n(ऑटो PDF)", Icons.Default.Description, TilePinkStart, TilePinkEnd, "tile_certificates") {
                onOpenQuickCertificate()
            },
            DashboardTileItem("डेटा बॅकअप\nव ऑटो सिंक", Icons.Default.Backup, TileSkyStart, TileSkyEnd, "tile_backup_sync") {
                onNavigate(AppScreen.BACKUP_SETTINGS)
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFDF2F8), Color(0xFFF1F5F9), Color(0xFFE0F2FE))
                )
            ),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top Header matching PNG
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.schoolName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SchoolMaroon,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UDISE : ${profile.udise} • ता. ${profile.taluka}, जि. ${profile.district}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SchoolNavy
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(2.dp, SchoolRoyalBlue),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "शाळा चिन्ह",
                                    tint = SchoolMaroon,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Illustrated School Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_school_hero_banner),
                            contentDescription = "शाळा चित्र",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = SchoolMaroon.copy(alpha = 0.92f)
                                ) {
                                    Text(
                                        text = "शाळा व्यवस्थापन व शैक्षणिक माहिती प्रणाली",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                CloudSyncPill(isConnected = true) {
                                    onNavigate(AppScreen.BACKUP_SETTINGS)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Admin Login / Teacher Login Toggle Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoleModeCard(
                    title = "अ‍ॅडमिन लॉगिन",
                    subtitle = "(Admin Login)",
                    icon = Icons.Default.AdminPanelSettings,
                    isActive = userRole == UserRole.ADMIN,
                    gradient = Brush.horizontalGradient(listOf(Color(0xFFA21CAF), SchoolPurple)),
                    testTag = "admin_login_mode_button",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (userRole != UserRole.ADMIN) {
                            showAdminPinDialog = true
                        }
                    }
                )
                RoleModeCard(
                    title = "शिक्षक लॉगिन",
                    subtitle = "(Teacher Login)",
                    icon = Icons.Default.Groups,
                    isActive = userRole == UserRole.TEACHER,
                    gradient = Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1E3A8A))),
                    testTag = "teacher_login_mode_button",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onSwitchRole(UserRole.TEACHER)
                    }
                )
            }
        }

        // 3. Live Intercommunication Strip
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniLiveStat("नोंदणी पट", "$totalStudents", Color(0xFF1D4ED8))
                    MiniLiveStat("आज हजर", "$todayPresent", Color(0xFF15803D))
                    MiniLiveStat("तांदूळ शिल्लक", "${String.format(java.util.Locale.US, "%.1f", poshanSummary.remRice)} kg", Color(0xFFB45309))
                    MiniLiveStat("कस्टम अहवाल", "$customReportsCount", Color(0xFF7E22CE))
                }
            }
        }

        // 4. Primary Colorful 3-Column Feature Grid (Matches PNG)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 600.dp) 6 else 3
                val rows = topPrimaryTiles.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { tile ->
                                GradientDashboardTile(
                                    item = tile,
                                    heightDp = 104,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 5. Secondary 4-Column Feature Grid (Matches PNG)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 600.dp) 4 else 4
                val rows = secondaryTiles.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tile ->
                                GradientDashboardTile(
                                    item = tile,
                                    heightDp = 92,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. AI Quick Banner (Voice & Report Builder)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SchoolNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(AppScreen.AI_APPLICATIONS) }
                    .testTag("ai_quick_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFACC15),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SchoolNavy)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "एआय (AI) स्मार्ट सहाय्यक व नवीन अहवाल",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "बोलून विद्यार्थी नोंदवा, फोटोवरून रजिस्टर स्कॅन करा, मराठी अर्ज व कस्टम अहवाल तयार करा.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    gradient: Brush,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = if (isActive) BorderStroke(2.5.dp, Color(0xFFFACC15)) else null,
        shadowElevation = if (isActive) 6.dp else 2.dp,
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(26.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "सक्रिय",
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradientDashboardTile(
    item: DashboardTileItem,
    heightDp: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(item.startColor.copy(alpha = 0.28f), item.endColor.copy(alpha = 0.92f))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(if (compact) 36.dp else 44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.endColor,
                            modifier = Modifier.size(if (compact) 20.dp else 25.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniLiveStat(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
