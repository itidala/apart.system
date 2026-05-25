package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Announcement
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UserRole
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
            MyApplicationTheme(themeStyle = themeStyle) {
                MainAppScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val context = LocalContext.current

    // Observe State Flows from ViewModel
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val duesList by viewModel.duesList.collectAsStateWithLifecycle()
    val proposalsList by viewModel.proposalsList.collectAsStateWithLifecycle()
    val syncStatus by viewModel.firebaseSyncStatus.collectAsStateWithLifecycle()
    
    val aiResponse by viewModel.aiResponse.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
    var showThemeSelector by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableStateOf(0) } // 0: Aidat, 1: Oylamalar, 2: Yönetici/İlanlar

    // Dialog & Sheet States
    var showRoleSelector by remember { mutableStateOf(false) }
    var showSyncDetailsDialog by remember { mutableStateOf(false) }
    var showAiAssistantDialog by remember { mutableStateOf(false) }
    var showAddDuesDialog by remember { mutableStateOf(false) }
    var showBulkAddDuesDialog by remember { mutableStateOf(false) }
    var showCreateProposalDialog by remember { mutableStateOf(false) }
    var paymentDuesTarget by remember { mutableStateOf<Dues?>(null) } // For simulated credit card payment sheet

    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()

    if (!isLoggedIn) {
        AuthPortalScreen(viewModel)
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DaisyIllustration(
                                size = 34.dp,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                            Column {
                                Text(
                                    "İTİDAL SYSTEM",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp
                                )
                                Text(
                                    currentRole.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    actions = {
                        // Cloud Sync Status Action Button
                        val isSyncError = syncStatus.contains("Hata") || syncStatus.contains("Başarısız")
                        val isSyncSuccess = syncStatus.contains("Tamamlandı") || syncStatus.contains("Aktif")
                        val syncIcon = if (isSyncError) Icons.Default.CloudOff
                                       else if (syncStatus.contains("Eşitleniyor") || syncStatus.contains("kontrol")) Icons.Default.Sync
                                       else Icons.Default.Cloud
                        val syncColor = if (isSyncError) MaterialTheme.colorScheme.error
                                        else if (isSyncSuccess) Color(0xFF4CAF50)
                                        else MaterialTheme.colorScheme.outline

                        IconButton(
                            onClick = { showSyncDetailsDialog = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("cloud_sync_status_button")
                        ) {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = "Eşitleme Durumu",
                                tint = syncColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Profile Switcher Box displaying active status with design-accurate initials avatar
                        val initials = currentRole.name.split(" ")
                            .filter { it.isNotEmpty() }
                            .map { it.first().uppercase() }
                            .joinToString("")
                            .take(2)

                        Surface(
                            onClick = { showRoleSelector = true },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("role_switcher_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        currentRole.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        currentRole.flatNo,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .shadow(8.dp)
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.Receipt else Icons.Outlined.Receipt,
                                contentDescription = "Aidatlar",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Aidat", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.testTag("nav_dues")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Filled.HowToVote else Icons.Outlined.HowToVote,
                                contentDescription = "Oylamalar",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Karar", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.testTag("nav_proposals")
                    )

                    // CENTRAL GEMINI AI FLOATING ACTION BUTTON (SLIGHTLY LARGER & SHADOWED)
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .align(Alignment.CenterVertically),
                        contentAlignment = Alignment.Center
                    ) {
                        FilledIconButton(
                            onClick = {
                                viewModel.resetAiState()
                                showAiAssistantDialog = true
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .size(58.dp)
                                .shadow(8.dp, CircleShape)
                                .testTag("gemini_ai_central_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Yapay Zeka Asistanı",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.Poll else Icons.Outlined.Poll,
                                contentDescription = "Yönetici & Duyurular",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Yönetim", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.testTag("nav_admin")
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = { showThemeSelector = true },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Tema Değiştir",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Tema", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.testTag("nav_theme")
                    )
                }
            }
    ) { innerPadding ->
        val backgroundBrush = when (themeStyle) {
            com.example.ui.theme.AppThemeStyle.LIGHT_OCEAN -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFFEBF3FC), Color(0xFFCBE3FB))
            )
            com.example.ui.theme.AppThemeStyle.DARK_TWILIGHT -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFF0A192F), Color(0xFF0F3057))
            )
            com.example.ui.theme.AppThemeStyle.PREMIUM_SUNSET -> androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFFFFF8E1), Color(0xFFF3E5F5))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding)
        ) {
            // Screen Transitions
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(150))
                },
                label = "ScreenTransition"
            ) { targetTab ->
                when (targetTab) {
                    0 -> DuesScreen(
                        viewModel = viewModel,
                        currentRole = currentRole,
                        duesList = duesList,
                        onInitiatePayment = { paymentDuesTarget = it },
                        onOpenAddDues = { showAddDuesDialog = true },
                        onOpenBulkAddDues = { showBulkAddDuesDialog = true }
                    )
                    1 -> VotingScreen(
                        viewModel = viewModel,
                        currentRole = currentRole,
                        proposals = proposalsList,
                        onCreateProposal = { showCreateProposalDialog = true }
                    )
                    2 -> ManagementScreen(
                        viewModel = viewModel,
                        currentRole = currentRole,
                        duesList = duesList,
                        proposals = proposalsList
                    )
                }
            }

            // Theme Selector Dialog
            if (showThemeSelector) {
                AlertDialog(
                    onDismissRequest = { showThemeSelector = false },
                    title = {
                        Text(
                            text = "Tema & Görünüm Seçimi",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "Uygulamanın temasını dilediğiniz gibi değiştirerek İtidal System deneyimini zenginleştirin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Theme Selection Options
                            // Option 1: Light Ocean
                            Card(
                                onClick = {
                                    viewModel.setThemeStyle(com.example.ui.theme.AppThemeStyle.LIGHT_OCEAN)
                                    showThemeSelector = false
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (themeStyle == com.example.ui.theme.AppThemeStyle.LIGHT_OCEAN)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (themeStyle == com.example.ui.theme.AppThemeStyle.LIGHT_OCEAN) 2.dp else 1.dp,
                                    color = if (themeStyle == com.example.ui.theme.AppThemeStyle.LIGHT_OCEAN)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0288D1))
                                    )
                                    Column {
                                        Text(
                                            text = "🌊 Okyanus Esintisi",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Göz alıcı mavi tonları ve duru tasarımlar.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Option 2: Twilight Dark
                            Card(
                                onClick = {
                                    viewModel.setThemeStyle(com.example.ui.theme.AppThemeStyle.DARK_TWILIGHT)
                                    showThemeSelector = false
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (themeStyle == com.example.ui.theme.AppThemeStyle.DARK_TWILIGHT)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (themeStyle == com.example.ui.theme.AppThemeStyle.DARK_TWILIGHT) 2.dp else 1.dp,
                                    color = if (themeStyle == com.example.ui.theme.AppThemeStyle.DARK_TWILIGHT)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0A192F))
                                    )
                                    Column {
                                        Text(
                                            text = "🌌 Derin Gece",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Göz yormayan ve yüksek performanslı siyah-lacivert mod.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Option 3: Premium Sunset
                            Card(
                                onClick = {
                                    viewModel.setThemeStyle(com.example.ui.theme.AppThemeStyle.PREMIUM_SUNSET)
                                    showThemeSelector = false
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (themeStyle == com.example.ui.theme.AppThemeStyle.PREMIUM_SUNSET)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (themeStyle == com.example.ui.theme.AppThemeStyle.PREMIUM_SUNSET) 2.dp else 1.dp,
                                    color = if (themeStyle == com.example.ui.theme.AppThemeStyle.PREMIUM_SUNSET)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF6E40))
                                    )
                                    Column {
                                        Text(
                                            text = "🌅 Günbatımı Esintisi",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Sıcak turuncu ve lavanta tonlarıyla cam görünümlü lüks esinti.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showThemeSelector = false }) {
                            Text("Kapat")
                        }
                    }
                )
            }

            // Role Selector Dialog
            if (showRoleSelector) {
                RoleSelectionDialog(
                    roles = if (currentRole.siteCode == "PAPATYA123") viewModel.roles else listOf(currentRole),
                    selectedRole = currentRole,
                    onRoleSelected = {
                        viewModel.selectRole(it)
                        showRoleSelector = false
                        Toast.makeText(context, "${it.name} rolüne geçildi", Toast.LENGTH_SHORT).show()
                    },
                    onLogout = {
                        viewModel.logout()
                        showRoleSelector = false
                        Toast.makeText(context, "Oturum Kapatıldı", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showRoleSelector = false }
                )
            }

            // Cloud Sync Status Details Dialog
            if (showSyncDetailsDialog) {
                val isError = syncStatus.contains("Hata") || syncStatus.contains("Başarısız")
                val isSuccess = syncStatus.contains("Tamamlandı") || syncStatus.contains("Aktif")
                AlertDialog(
                    onDismissRequest = { showSyncDetailsDialog = false },
                    icon = {
                        Icon(
                            imageVector = if (isError) Icons.Default.CloudOff else Icons.Default.Cloud,
                            contentDescription = null,
                            tint = if (isError) MaterialTheme.colorScheme.error
                                   else if (isSuccess) Color(0xFF4CAF50)
                                   else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(40.dp)
                        )
                    },
                    title = { Text("Bulut Eşitleme Durumu", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mevcut Durum:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isError) MaterialTheme.colorScheme.errorContainer
                                                         else if (isSuccess) Color(0xFFE8F5E9)
                                                         else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = syncStatus,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isError) MaterialTheme.colorScheme.onErrorContainer
                                                else if (isSuccess) Color(0xFF2E7D32)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            
                            Text(
                                text = "Verileri Firestore'da Göremiyorum?",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Text(
                                text = "Eğer Firebase Firestore panelinizde henüz girilen kayıtları göremiyorsanız, büyük olasılıkla yeni oluşturduğunuz veritabanının Güvenlik Kuralları (Security Rules) varsayılan olarak yazma/okuma işlemlerini engelliyordur.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Text(
                                text = "Çözüm Adımları:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            
                            Text(
                                text = "1. Firebase Console > Firestore Database > Kurallar (Rules) sekmesine gidin.\n\n" +
                                       "2. Kurallarınızı geçici olarak aşağıdaki şekilde değiştirip 'Yayınla' (Publish) butonuna tıklayın:\n\n" +
                                       "rules_version = '2';\n" +
                                       "service cloud.firestore {\n" +
                                       "  match /databases/{database}/documents {\n" +
                                       "    match /{document=**} {\n" +
                                       "      allow read, write: if true;\n" +
                                       "    }\n" +
                                       "  }\n" +
                                       "}\n\n" +
                                       "3. Uygulamada yeni bir kayıt (örneğin yeni aidat, gider veya karar) oluşturduğunuzda, arka tarafta tüm veriler anında buluta senkronize edilecek ve Firestore panelinizde 'registered_residents', 'registered_sites' veya 'dues' vb. koleksiyonları otomatik olarak oluşarak verileriniz görünecektir.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showSyncDetailsDialog = false }) {
                            Text("Anladım")
                        }
                    }
                )
            }

            // Gemini Apartment AI Assistant Dialog
            if (showAiAssistantDialog) {
                var aiQuestion by remember { mutableStateOf("") }
                
                AlertDialog(
                    onDismissRequest = { showAiAssistantDialog = false },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Gemini AI Asistanı",
                            tint = Color(0xFF673AB7),
                            modifier = Modifier.size(36.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Site Yapay Zeka Asistanı",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 480.dp)
                        ) {
                            Text(
                                text = "İtidal System'in güncel aidat, bütçe, altın günleri, ilanlar ve oylama verilerini tarayarak sorularınızı yanıtlayan yapay zekalı asistan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Suggestion micro-chips
                            Text(
                                text = "Hızlı Sorular:",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            
                            val suggestions = listOf(
                                "Mali durum özeti çıkarır mısın?",
                                "Ödenmeyen aidat durumları neler?",
                                "Oylamalarda son durum nedir?",
                                "Kumbarada ne kadar birikti?"
                            )
                            
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(suggestions) { query ->
                                    Surface(
                                        onClick = {
                                            aiQuestion = query
                                            viewModel.askGemini(query)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = query,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Chat output block
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(12.dp)
                            ) {
                                when {
                                    aiLoading -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = Color(0xFF673AB7),
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Veriler analiz ediliyor...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    aiError != null -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Warning,
                                                contentDescription = "Hata",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = aiError ?: "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )
                                        }
                                    }
                                    aiResponse != null -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            Text(
                                                text = aiResponse ?: "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 20.sp
                                            )
                                        }
                                    }
                                    else -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ChatBubbleOutline,
                                                contentDescription = "Sohbet",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Sorunuzu yazıp gönderin veya hızlı sorulardan birine dokunun.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Input block
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = aiQuestion,
                                    onValueChange = { aiQuestion = it },
                                    placeholder = { Text("Asistana bir soru sorun...", fontSize = 13.sp) },
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ai_question_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                
                                Button(
                                    onClick = {
                                        if (aiQuestion.isNotBlank()) {
                                            viewModel.askGemini(aiQuestion)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF673AB7)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = aiQuestion.isNotBlank() && !aiLoading,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ai_send_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Send,
                                        contentDescription = "Gönder",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(
                            onClick = { showAiAssistantDialog = false },
                            modifier = Modifier.testTag("ai_close_button")
                        ) {
                            Text("Kapat")
                        }
                    }
                )
            }



            // Add Single Dues Dialog (Managers only)
            if (showAddDuesDialog) {
                AddDuesDialog(
                    flatRoles = viewModel.roles.filter { !it.isManager },
                    onConfirm = { flatNo, tenantName, period, amount ->
                        viewModel.addDues(flatNo, tenantName, period, amount)
                        showAddDuesDialog = false
                        Toast.makeText(context, "$flatNo borcu tanımlandı", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showAddDuesDialog = false }
                )
            }

            // Bulk Add Dues Dialog (Managers only)
            if (showBulkAddDuesDialog) {
                BulkAddDuesDialog(
                    onConfirm = { period, amount ->
                        viewModel.bulkAddDuesForPeriod(period, amount)
                        showBulkAddDuesDialog = false
                        Toast.makeText(context, "Tüm dairelere $period aidatı tanımlandı", Toast.LENGTH_LONG).show()
                    },
                    onDismiss = { showBulkAddDuesDialog = false }
                )
            }

            // Create Proposal Dialog
            if (showCreateProposalDialog) {
                CreateProposalDialog(
                    viewModel = viewModel,
                    onConfirm = { title, desc ->
                        viewModel.createProposal(title, desc)
                        showCreateProposalDialog = false
                        Toast.makeText(context, "Oylama yayına alındı", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showCreateProposalDialog = false }
                )
            }

            // Payment Process Bottom Card Sheet
            val duesTarget = paymentDuesTarget
            if (duesTarget != null) {
                PaymentBottomSheet(
                    dues = duesTarget,
                    onPaymentComplete = {
                        viewModel.togglePaymentStatus(duesTarget)
                        if (paymentDuesTarget == duesTarget) {
                            paymentDuesTarget = null
                        }
                        Toast.makeText(context, "Aidat ödemesi başarıyla gerçekleştirildi!", Toast.LENGTH_LONG).show()
                    },
                    onDismiss = { paymentDuesTarget = null }
                )
            }
        }
    }
    }
}

// ==========================================
// SCREEN 1: ADIATLAR (DUES TRACKER)
// ==========================================
@Composable
fun DuesScreen(
    viewModel: MainViewModel,
    currentRole: UserRole,
    duesList: List<Dues>,
    onInitiatePayment: (Dues) -> Unit,
    onOpenAddDues: () -> Unit,
    onOpenBulkAddDues: () -> Unit
) {
    var sortOrderNewest by remember { mutableStateOf(true) }

    // Separate list based on role
    // Sakin sees only their own flat, managers see all
    val filteredDues = remember(duesList, currentRole, sortOrderNewest) {
        val baseList = if (currentRole.isManager) {
            duesList
        } else {
            duesList.filter { it.flatNo == currentRole.flatNo }
        }
        if (sortOrderNewest) {
            baseList.sortedByDescending { it.id }
        } else {
            baseList.sortedBy { it.id }
        }
    }

    // Calculating Statistics
    val unpaidCount = filteredDues.count { !it.isPaid }
    val paidSum = duesList.filter { it.isPaid }.sumOf { it.amount }
    val unpaidSum = duesList.filter { !it.isPaid }.sumOf { it.amount }
    val collectionRate = if (duesList.isEmpty()) 0f else (duesList.count { it.isPaid }.toFloat() / duesList.size) * 100

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
    ) {
        // Stats Cards Block
        item {
            Text(
                text = "Finansal Özet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total Paid / Cash Pool Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .weight(1f)
                        .height(116.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                "Toplanan Bütçe",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                            Text(
                                String.format(Locale("tr", "TR"), "%,.0f TL", paidSum),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 17.sp
                            )
                        }
                    }
                }

                // Collection rate Progress circle/percent Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .weight(1f)
                        .height(116.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Percent,
                            contentDescription = "Rate",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                "Tahsilat Oranı",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    String.format(Locale("tr", "TR"), "%.1f%%", collectionRate),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 17.sp
                                )
                                LinearProgressIndicator(
                                    progress = { collectionRate / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Manager Actions (Quick generation buttons)
        if (currentRole.isManager) {
            item {
                Text(
                    text = "Yönetici İşlemleri",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenAddDues,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_item_action")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ekle", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aidat Ekle", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = onOpenBulkAddDues,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("bulk_add_action")
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = "Toplu Ekle", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Toplu Tanımla", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Active resident prompt
        if (!currentRole.isManager) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (unpaidCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (unpaidCount > 0) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                            contentDescription = "Alert",
                            tint = if (unpaidCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (unpaidCount > 0) "Bekleyen Ödemeniz Var!" else "Tüm Aidatlarınız Ödendi!",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (unpaidCount > 0) "Bu aya ait $unpaidCount adet ödenmemiş aidat bordunuz bulunuyor."
                                else "Huzurlu ve düzenli bir bina içi yaşam için katkılarınızdan dolayı teşekkür ederiz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Dues list section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentRole.isManager) "Tüm Dairelerin Borç Listesi" else "Borç Geçmişim",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clickable { sortOrderNewest = !sortOrderNewest }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (sortOrderNewest) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = "Sırala",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (sortOrderNewest) "En Yeni" else "En Eski",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Empty State Check
        if (filteredDues.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DaisyIllustration(size = 72.dp)
                    Text(
                        "Hiç borç kaydı bulunamadı.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Yönetici olarak yeni aidat veya toplu borç ekleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            // Render actual dues
            items(filteredDues, key = { it.id }) { dues ->
                DuesCardItem(
                    dues = dues,
                    isManager = currentRole.isManager,
                    currentFlatNo = currentRole.flatNo,
                    onStatusToggle = { viewModel.togglePaymentStatus(dues) },
                    onDelete = { viewModel.deleteDues(dues) },
                    onPayClicked = { onInitiatePayment(dues) }
                )
            }
        }
    }
}

@Composable
fun DuesCardItem(
    dues: Dues,
    isManager: Boolean,
    currentFlatNo: String = "",
    onStatusToggle: () -> Unit,
    onDelete: () -> Unit,
    onPayClicked: () -> Unit
) {
    // Anonim gösterim: Ödendi ise, yönetici değilse, kendi dairesi değilse gizle
    val isAnonymous = dues.isPaid && !isManager && dues.flatNo != currentFlatNo
    val displayName = if (isAnonymous) "Anonim Sakin" else dues.tenantName
    val displayFlatNo = if (isAnonymous) "Daire **" else dues.flatNo
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, shape = RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Upper row: Period & Flat Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAnonymous) MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAnonymous) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Gizli",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                displayFlatNo.replace("Daire ", ""),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isAnonymous) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = displayFlatNo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Period Badge
                SuggestionChip(
                    onClick = { },
                    label = { Text(dues.period, fontSize = 11.sp) },
                    shape = RoundedCornerShape(8.dp),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                )
            }

            // Middle row: Price & Status Indicator
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Price
                Column {
                    Text(
                        "Tutar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        String.format(Locale("tr", "TR"), "%,.0f TL", dues.amount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Interactive Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (dues.isPaid) {
                        // Paid Indicator and metadata
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE8F5E9),
                                contentColor = Color(0xFF2E7D32)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "OK", modifier = Modifier.size(14.dp))
                                    Text("ÖDENDİ", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                            if (dues.paymentDate != null) {
                                val sdf = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR"))
                                Text(
                                    text = sdf.format(Date(dues.paymentDate)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    } else {
                        // Unpaid badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFEBEE),
                            contentColor = Color(0xFFC62828)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.PriorityHigh, contentDescription = "Unpaid", modifier = Modifier.size(12.dp))
                                Text("GECİKTİ", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        // Pay Action button if user
                        if (!isManager) {
                            Button(
                                onClick = onPayClicked,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("pay_dues_button_${dues.id}")
                            ) {
                                Text("ÖDE", fontWeight = FontWeight.Black, fontSize = 11.sp)
                            }
                        }
                    }

                    // Manager Administrative buttons
                    if (isManager) {
                        // Toggle Payment status
                        IconButton(
                            onClick = onStatusToggle,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (dues.isPaid) Icons.Filled.Close else Icons.Filled.Check,
                                contentDescription = "Ödeme Güncelle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Delete
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Borç Sil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 2: KARARLAR VE OYLAMA (VOTING PLATFORM)
// ==========================================
@Composable
fun VotingScreen(
    viewModel: MainViewModel,
    currentRole: UserRole,
    proposals: List<Proposal>,
    onCreateProposal: () -> Unit
) {
    val approvedProposals = remember(proposals) { proposals.filter { it.isApproved } }
    val pendingProposals = remember(proposals) { proposals.filter { !it.isApproved } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
    ) {
        // Hero Header & Action Button
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HowToVote,
                            contentDescription = "Vote Header",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "KARAR #104",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Kararlarda Sizin de Sesiniz Olsun!",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            "Apartmanımızla ilgili her türlü oylamaya katılarak fikirlerinizi özgürce sunun veya yeni bir talep/öneri oluşturun.",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 16.sp
                        )
                    }

                    Button(
                        onClick = onCreateProposal,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_proposal_btn")
                    ) {
                        Icon(Icons.Filled.RateReview, contentDescription = "Add Proposal", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yeni Talep & Oylama Başlat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Active count and list header

        // 1. Pending Approvals Queue (Yalnızca Yönetici Görür)
        if (currentRole.isManager && pendingProposals.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Yönetici Onayı Bekleyenler",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.error
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${pendingProposals.size} İstek",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            items(pendingProposals, key = { "pending_${it.id}" }) { proposal ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = proposal.title,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    "Onay Bekliyor",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = proposal.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Gönderen: ${proposal.creatorName} (${proposal.creatorFlatNo})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.approveProposal(proposal) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "Yayınla", modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Yayınla", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { viewModel.deleteProposal(proposal) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Reddet/Sil", modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reddet", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Main Approved Board
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktif ve Geçmiş Kararlar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "${approvedProposals.size} Karar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // List representation
        if (approvedProposals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DaisyIllustration(size = 72.dp)
                    Text(
                        "Yayınlanmış oylama bulunamadı.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(approvedProposals, key = { it.id }) { proposal ->
                // Collect internal user vote reactively if exist
                val userVoteFlow = remember(proposal.id, currentRole.flatNo) {
                    viewModel.getVoteForProposal(proposal.id, currentRole.flatNo)
                }
                val userVoteState by userVoteFlow.collectAsStateWithLifecycle(initialValue = null)

                ProposalCardItem(
                    proposal = proposal,
                    currentRole = currentRole,
                    votedLog = userVoteState,
                    onVote = { isYes -> viewModel.submitVote(proposal.id, isYes) },
                    onToggleCompletion = { viewModel.toggleProposalCompletion(proposal) },
                    onDelete = { viewModel.deleteProposal(proposal) }
                )
            }
        }
    }
}

@Composable
fun ProposalCardItem(
    proposal: Proposal,
    currentRole: UserRole,
    votedLog: com.example.data.UserVote?,
    onVote: (Boolean) -> Unit,
    onToggleCompletion: () -> Unit,
    onDelete: () -> Unit
) {
    val totalVotes = proposal.yesVotes + proposal.noVotes
    val yesPercentage = if (totalVotes == 0) 0f else (proposal.yesVotes.toFloat() / totalVotes) * 100
    val noPercentage = if (totalVotes == 0) 0f else (proposal.noVotes.toFloat() / totalVotes) * 100

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, shape = RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proposal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Teklif Sahibi: ${proposal.creatorName} (${proposal.creatorFlatNo})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Completion Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (proposal.isCompleted) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (proposal.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = if (proposal.isCompleted) "KAPANDI" else "AKTİF",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Description
            Text(
                text = proposal.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )

            // Results Graph Tally
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Kabul (Evet): ${proposal.yesVotes} Oy (${String.format(Locale("tr", "TR"), "%.0f%%", yesPercentage)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (proposal.yesVotes >= proposal.noVotes) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Red (Hayır): ${proposal.noVotes} Oy (${String.format(Locale("tr", "TR"), "%.0f%%", noPercentage)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (proposal.noVotes > proposal.yesVotes) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Custom Graphic voting meter row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (totalVotes > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(yesPercentage + 0.1f)
                                .background(Color(0xFF52DDA0))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(noPercentage + 0.1f)
                                .background(Color(0xFFFF7B7B))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            }

            // Interactive Actions Block
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: user's personal vote flag or empty
                Box {
                    if (proposal.isCompleted) {
                        val winner = if (proposal.yesVotes >= proposal.noVotes) "KABUL EDİLDİ" else "REDDEDİLDİ"
                        val winColor = if (proposal.yesVotes >= proposal.noVotes) Color(0xFF2E7D32) else Color(0xFFC62828)
                        Text(
                            text = "Sonuç: $winner",
                            color = winColor,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.labelSmall
                        )
                    } else if (votedLog != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("voted_message_${proposal.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Voted Icon",
                                tint = if (votedLog.isYes) Color(0xFF2E7D32) else Color(0xFFC62828),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Oyunuz: " + (if (votedLog.isYes) "EVET" else "HAYIR"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    } else {
                        // Prompt to vote
                        Text(
                            "Oyunuzu belirtin:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Right: Vote click actions OR Manager tools
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Voting actions
                    if (!proposal.isCompleted && votedLog == null) {
                        // YES button
                        Button(
                            onClick = { onVote(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F5E9), contentColor = Color(0xFF2E7D32)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("vote_yes_${proposal.id}")
                        ) {
                            Icon(Icons.Filled.ThumbUp, contentDescription = "Yes", modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Evet", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        // NO button
                        Button(
                            onClick = { onVote(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE), contentColor = Color(0xFFC62828)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("vote_no_${proposal.id}")
                        ) {
                            Icon(Icons.Filled.ThumbDown, contentDescription = "No", modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hayır", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    // Administrative Controls
                    if (currentRole.isManager) {
                        // Auto close toggle
                        IconButton(
                            onClick = onToggleCompletion,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (proposal.isCompleted) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                contentDescription = "Oylamayı Kapat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Delete button
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Oylamayı Sil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: YONETICI VE GENEL PANELI (ADMIN / FINANCE GRAPH & LAN LOG)
// ==========================================
@Composable
fun ManagementScreen(
    viewModel: MainViewModel,
    currentRole: UserRole,
    duesList: List<Dues>,
    proposals: List<Proposal>
) {
    val context = LocalContext.current
    val settingsList by viewModel.settingsList.collectAsStateWithLifecycle()
    val kumbaraTransactions by viewModel.kumbaraTransactions.collectAsStateWithLifecycle()
    val sharedItems by viewModel.sharedItems.collectAsStateWithLifecycle()
    val goldDays by viewModel.goldDays.collectAsStateWithLifecycle()
    val expensesList by viewModel.expensesList.collectAsStateWithLifecycle()
    val isProposalApprovalRequired by viewModel.isProposalApprovalRequired.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf(0) }
    // 0: Duyurular & Ayarlar
    // 1: Gelir-Gider & PDF Rapor
    // 2: Yardımlaşma Kumbarası
    // 3: Eşya Paylaşım Köşesi
    // 4: Komşu Altın Günü

    // Dialog flags
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showDonateKumbaraDialog by remember { mutableStateOf(false) }
    var showAddSharedItemDialog by remember { mutableStateOf(false) }
    var showCreateGoldDayDialog by remember { mutableStateOf(false) }
    var selectedItemForContact by remember { mutableStateOf<SharedItem?>(null) }
    var selectedGoldDayDetails by remember { mutableStateOf<GoldDay?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Aesthetic High Density Tab Row
        ScrollableTabRow(
            selectedTabIndex = activeSubTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            val tabs = listOf(
                Pair("Duyurular & Ayar", Icons.Filled.Campaign),
                Pair("Bütçe & Rapor", Icons.Filled.AccountBalance),
                Pair("Kumbaramız", Icons.Filled.CardGiftcard),
                Pair("Eşya Paylaşım", Icons.Filled.ShoppingBag),
                Pair("Altın Günü", Icons.Filled.Groups)
            )
            tabs.forEachIndexed { index, (label, icon) ->
                Tab(
                    selected = activeSubTab == index,
                    onClick = { activeSubTab = index },
                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp)) },
                    text = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            when (activeSubTab) {
                0 -> AnnouncementsAndSettingsSection(
                    currentRole = currentRole,
                    isProposalApprovalRequired = isProposalApprovalRequired,
                    onToggleSetting = { viewModel.updateProposalApprovalSetting(!isProposalApprovalRequired) }
                )
                1 -> BudgetAndReportSection(
                    viewModel = viewModel,
                    currentRole = currentRole,
                    duesList = duesList,
                    expensesList = expensesList,
                    proposals = proposals,
                    onAddExpenseClick = { showAddExpenseDialog = true }
                )
                2 -> KumbaraSection(
                    viewModel = viewModel,
                    currentRole = currentRole,
                    duesList = duesList,
                    kumbaraTransactions = kumbaraTransactions,
                    onDonateClick = { showDonateKumbaraDialog = true }
                )
                3 -> SharedItemsSection(
                    currentRole = currentRole,
                    sharedItems = sharedItems,
                    onAddItemClick = { showAddSharedItemDialog = true },
                    onContactClick = { selectedItemForContact = it },
                    onDeleteClick = { viewModel.deleteSharedItem(it) }
                )
                4 -> GoldDaySection(
                    viewModel = viewModel,
                    currentRole = currentRole,
                    goldDays = goldDays,
                    onCreateGoldDayClick = { showCreateGoldDayDialog = true },
                    onViewDetailsClick = { selectedGoldDayDetails = it }
                )
            }
        }
    }

    // --- DIALOGS FOR NEW FEATURES ---

    // 1. ADD EXPENSE DIALOG
    if (showAddExpenseDialog) {
        var desc by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Bakım Onarım") }
        val categories = listOf("Bakım Onarım", "Temizlik", "Peyzaj", "Fatura", "Diğer")

        AlertDialog(
            onDismissRequest = { showAddExpenseDialog = false },
            title = { Text("Yeni Harcama Kaydı Ekle", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Harcama Açıklaması") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Tutar (TL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Kategori Seçimi:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (desc.isNotEmpty() && amt > 0.0) {
                            viewModel.addExpense(desc, amt, category)
                            showAddExpenseDialog = false
                            Toast.makeText(context, "Harcama başarıyla kaydedildi.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Lütfen geçerli alanlar giriniz.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExpenseDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // 2. DONATE KUMBARA DIALOG
    if (showDonateKumbaraDialog) {
        var donationAmtText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDonateKumbaraDialog = false },
            title = { Text("Yardım Kumbarasına Bağış Yap", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Dairenizin sadaka, fitre veya komşu yardımlaşma katkısı doğrudan havuzda birikecektir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = donationAmtText,
                        onValueChange = { donationAmtText = it },
                        label = { Text("Bağış Tutarı (TL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valDouble = donationAmtText.toDoubleOrNull() ?: 0.0
                        if (valDouble > 0.0) {
                            viewModel.donateToKumbara(valDouble)
                            showDonateKumbaraDialog = false
                            Toast.makeText(context, "Kumbaramıza yardımınız ulaştırıldı. Teşekkür ederiz!", Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text("Destek Ol")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDonateKumbaraDialog = false }) {
                    Text("Kapat")
                }
            }
        )
    }

    // 3. ADD SHARED ITEM DIALOG
    if (showAddSharedItemDialog) {
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Ücretsiz") }
        var priceText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddSharedItemDialog = false },
            title = { Text("Eşya İlanı Ver", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Eşya Başlığı (Örn: Gardırop)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Detaylı Açıklama (Örn: Hasarsız sıfır gibi)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Ücretsiz", "Satılık", "Ödünç").forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t, fontSize = 10.sp) }
                            )
                        }
                    }
                    if (type == "Satılık") {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("Fiyat Teklifi (Örn: 400 TL)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotEmpty() && description.isNotEmpty()) {
                            viewModel.addSharedItem(
                                title,
                                description,
                                type,
                                if (type == "Satılık") priceText else if (type == "Ödünç") "Emanet" else "Hediye"
                            )
                            showAddSharedItemDialog = false
                            Toast.makeText(context, "Eşya paylaşım köşesinde yayınlandı!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Yayınla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSharedItemDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    // 4. SHARED ITEM CONTACT DETAILS DIALOG
    val contactVal = selectedItemForContact
    if (contactVal != null) {
        AlertDialog(
            onDismissRequest = { selectedItemForContact = null },
            title = { Text("Komşu İletişim Kartı", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("İlan Sahibi:", fontWeight = FontWeight.Bold)
                    Text("${contactVal.ownerName} (${contactVal.ownerFlatNo})", style = MaterialTheme.typography.bodyLarge)
                    Text("İrtibat Telefon Numarası:", fontWeight = FontWeight.Bold)
                    Text(contactVal.ownerContact, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Bina İçi Güvenli Hat:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            Text(
                                "Komşunuza arayarak veya SMS yazarak 'Paylaşım köşesindeki ${contactVal.title} ürünüyle ilgileniyorum' şeklinde bilgi verebilir, ortak alanda elden teslim alabilirsiniz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedItemForContact = null
                        Toast.makeText(context, "Numara panoya kopyalandı veya SMS yönlendirildi.", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Tamam")
                }
            }
        )
    }

    // 5. CREATE GOLD DAY DIALOG (Yönetici)
    if (showCreateGoldDayDialog) {
        var dayName by remember { mutableStateOf("") }
        var amtRoundText by remember { mutableStateOf("") }
        var totalRoundText by remember { mutableStateOf("8") }
        var commissionPctText by remember { mutableStateOf("2.0") }
        val flatsList = listOf("Daire 1", "Daire 2", "Daire 3", "Daire 4", "Daire 5", "Daire 6", "Daire 7", "Daire 8")
        val selectedFlats = remember { mutableStateListOf(*flatsList.toTypedArray()) }

        AlertDialog(
            onDismissRequest = { showCreateGoldDayDialog = false },
            title = { Text("Yeni Altın Günü Grubu Kur", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = dayName,
                        onValueChange = { dayName = it },
                        label = { Text("Altın Günü Adı") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amtRoundText,
                        onValueChange = { amtRoundText = it },
                        label = { Text("Tur Başına Pay (TL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commissionPctText,
                        onValueChange = { commissionPctText = it },
                        label = { Text("Yönetici Komisyon Yüzdesi (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Katılımcı Seçimleri (%d seçildi):".format(selectedFlats.size), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        flatsList.forEach { f ->
                            val isChosen = selectedFlats.contains(f)
                            FilterChip(
                                selected = isChosen,
                                onClick = {
                                    if (isChosen) selectedFlats.remove(f) else selectedFlats.add(f)
                                },
                                label = { Text(f, fontSize = 9.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = amtRoundText.toDoubleOrNull() ?: 0.0
                        val com = commissionPctText.toDoubleOrNull() ?: 0.0
                        if (dayName.isNotEmpty() && amount > 0.0 && selectedFlats.isNotEmpty()) {
                            viewModel.startNewGoldDay(dayName, amount, selectedFlats.size, com, selectedFlats.toList())
                            showCreateGoldDayDialog = false
                            Toast.makeText(context, "Altın Günü grubu kuruldu!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Grubu Kur")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGoldDayDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    // 6. GOLD DAY DETAILS AND COMPANIONS INDEX SELECTOR
    val gdSelected = selectedGoldDayDetails
    if (gdSelected != null) {
        val participantFlow = remember(gdSelected) { viewModel.getGoldDayMembersFlow(gdSelected.id) }
        val activeMembers by participantFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        AlertDialog(
            onDismissRequest = { selectedGoldDayDetails = null },
            title = {
                Column {
                    Text(gdSelected.name, fontWeight = FontWeight.Bold)
                    Text("Katılımcı Raporu & Ödeme Tablosu", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Aşağıdaki listedeki her üyenin bu ayki katılım payını ödeyip ödemediğini listeleyebilir veya yönetici olarak onaylayabilirsiniz.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        items(activeMembers) { member ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(member.residentName, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(member.flatNo, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Sıra: %d".format(member.turnOrder), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (member.isPaidForCurrentRound) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE8F5E9)) {
                                                Text("✓ Ödedi", fontSize = 9.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        } else {
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFFEBEE)) {
                                                Text("Bekliyor", fontSize = 9.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }

                                        // Sakin kendi ödenmemiş kaydını görebilir ve ödeyebilir
                                        if (!currentRole.isManager && gdSelected.isActive &&
                                            member.flatNo == currentRole.flatNo && !member.isPaidForCurrentRound) {
                                            Button(
                                                onClick = { viewModel.toggleMemberGoldPayment(member) },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Text("Öde", fontSize = 9.sp, fontWeight = FontWeight.Black)
                                            }
                                        }

                                        if (currentRole.isManager && gdSelected.isActive) {
                                            Checkbox(
                                                checked = member.isPaidForCurrentRound,
                                                onCheckedChange = { viewModel.toggleMemberGoldPayment(member) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedGoldDayDetails = null }) {
                    Text("Tamam")
                }
            }
        )
    }
}


// ==========================================
// CUSTOM UI MODALS & DIALOGS
// ==========================================

@Composable
fun RoleSelectionDialog(
    roles: List<UserRole>,
    selectedRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daire / Rol Değiştir", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Sitedeki farklı sakinlerin veya yöneticinin bakış açısını test etmek için aşağıdaki rollerden birini seçebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 240.dp)
                ) {
                    items(roles) { r ->
                        val isSelected = r.flatNo == selectedRole.flatNo
                        Surface(
                            onClick = { onRoleSelected(r) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (r.isManager) Icons.Filled.AdminPanelSettings else Icons.Filled.Home,
                                        contentDescription = "Role Mode",
                                        tint = if (r.isManager) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(r.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(r.flatNo, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "seçili",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Oturumu Kapat",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Oturumu Kapat / Çıkış Yap", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}

@Composable
fun AddDuesDialog(
    flatRoles: List<UserRole>,
    onConfirm: (String, String, String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFlatIndex by remember { mutableStateOf(0) }
    var period by remember { mutableStateOf("Mayıs 2026") }
    var amountText by remember { mutableStateOf("1500") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Aidat Borcu Ekle", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Flat Selector Header
                Text("Daire Seçiniz:", fontWeight = FontWeight.Bold, fontSize = 12.sp)

                // Select Flat trigger Dropdown / List picker
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 120.dp)
                            .padding(6.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(flatRoles) { index, r ->
                                val active = index == selectedFlatIndex
                                Surface(
                                    onClick = { selectedFlatIndex = index },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "${r.flatNo} - ${r.name}",
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it },
                    label = { Text("Dönem / Ay") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Tutar (TL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 1500.0
                    val flatRole = flatRoles[selectedFlatIndex]
                    onConfirm(flatRole.flatNo, flatRole.name, period, amt)
                }
            ) {
                Text("Borçlandır")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
fun BulkAddDuesDialog(
    onConfirm: (String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var period by remember { mutableStateOf("Haziran 2026") }
    var amountText by remember { mutableStateOf("1500") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Toplu Aidat Tanımla", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Bu işlem sitedeki kayıtlı tüm dairelere otomatik olarak belirlediğiniz tutarda yeni aidat borcu yansıtacaktır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it },
                    label = { Text("Dönem / Ay (Örn: Haziran 2026)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Aidat Tutarı (TL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 1500.0
                    onConfirm(period, amt)
                }
            ) {
                Text("Tümünü Borçlandır")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
fun CreateProposalDialog(
    viewModel: MainViewModel,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var isAiGenerating by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Oylama / Karar Teklifi", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Teklif & Karar Başlığı") },
                    placeholder = { Text("Örn: Bisiklet Park Alanı") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Teklif Detayları") },
                    placeholder = { Text("Teklifin bütçe ve uygulama ayrıntılarını yazınız...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Gemini AI drafting assistance trigger
                Button(
                    onClick = {
                        if (title.isNotBlank() && desc.isNotBlank()) {
                            isAiGenerating = true
                            viewModel.generateRefinedProposal(title, desc) { refined ->
                                desc = refined
                                isAiGenerating = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF673AB7),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    enabled = title.isNotBlank() && desc.isNotBlank() && !isAiGenerating,
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    if (isAiGenerating) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Yapay Zeka Metin Yazıyor...", fontSize = 12.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Geliştir",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yapay Zeka ile Resmi Açıklama Üret", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && desc.isNotBlank()) {
                        onConfirm(title, desc)
                    }
                },
                enabled = title.isNotBlank() && desc.isNotBlank()
            ) {
                Text("Başlat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentBottomSheet(
    dues: Dues,
    onPaymentComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var cardNumber by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var cardName by remember { mutableStateOf(dues.tenantName) }

    var isProcessing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                "Hızlı Güvenli Ödeme",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )

            // Simulated Apartment Card visuals
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF003258),
                                Color(0xFF0061A4)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SİTE ÖDEME KARTI",
                            color = Color.White.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Icon(
                            imageVector = Icons.Filled.CreditCard,
                            contentDescription = "Card Chip",
                            tint = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    Text(
                        if (cardNumber.isEmpty()) "**** **** **** ****" else cardNumber,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Sakin Adı", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp)
                            Text(cardName.uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("S. Tarih", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp)
                            Text(if (expiry.isEmpty()) "AA/YY" else expiry, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Input fields
            OutlinedTextField(
                value = cardName,
                onValueChange = { cardName = it },
                label = { Text("Kart Üzerindeki İsim") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cardNumber,
                onValueChange = { if (it.length <= 16) cardNumber = it },
                label = { Text("Kart Numarası") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("1234123412341234") }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = expiry,
                    onValueChange = { if (it.length <= 5) expiry = it },
                    label = { Text("S. Kullanma (AA/YY)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1.2f),
                    placeholder = { Text("12/28") }
                )

                OutlinedTextField(
                    value = cvv,
                    onValueChange = { if (it.length <= 3) cvv = it },
                    label = { Text("CVV") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("123") }
                )
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Ödeme doğrulanıyor, lütfen bekleyiniz...", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Button(
                    onClick = {
                        isProcessing = true
                        scope.launch {
                            delay(2000)
                            isProcessing = false
                            onPaymentComplete()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_payment_action"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "%,.0f TL Ödemeyi Tamamla".format(dues.amount),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}


// ==========================================
// OUTSTANDING TAB WORKCOMPANIONS FOR MANAGEMENT TAB
// ==========================================

@Composable
fun AnnouncementsAndSettingsSection(
    currentRole: UserRole,
    isProposalApprovalRequired: Boolean,
    onToggleSetting: () -> Unit
) {
    val announcements = remember {
        listOf(
            Pair("Ortak Asansör Revizyonu ve Bakımı", "Salı günü sabah 09:00 ile 17:00 saatleri arasında ana kule asansörü teknik ekip tarafından test edilecektir. Lütfen merdivenleri tercih edin."),
            Pair("Bahçe İlaçlaması", "Sıcakların artması sebebiyle haşerelere karşı tüm yeşil alanlarda ilaçlama yapılacaktır. Evcil dostlarımızın 24 saat çim alanlara basmaması önerilir."),
            Pair("Huzur ve Gürültü Kuralları", "Hafta içi saat 22:00, hafta sonu 23:30 sonrasında sakinlerin gürültü, müzik veya tadilat işlemlerinden kaçınması yasal yönetim tüzüğü tüzüğünce rica olunur.")
        )
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentRole.isManager) {
            item {
                Text(
                    "Sistem ve İzin Ayarları (Yönetici)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sakin Talepleri Onay Gerektirsin", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Aktif edilirse sakinlerin başlattığı oylamalar doğrudan yayınlanmaz; önce yönetici onayı gerekir.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isProposalApprovalRequired,
                            onCheckedChange = { onToggleSetting() }
                        )
                    }
                }
            }
        }

        item {
            Text("Resmi İlan & Duyuru Paneli", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        }

        items(announcements) { announce ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = "Announcement",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = announce.first,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = announce.second,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetAndReportSection(
    viewModel: MainViewModel,
    currentRole: UserRole,
    duesList: List<Dues>,
    expensesList: List<com.example.data.Expense>,
    proposals: List<Proposal>,
    onAddExpenseClick: () -> Unit
) {
    val context = LocalContext.current
    var reportInterval by remember { mutableStateOf("Yıllık") }
    val now = System.currentTimeMillis()

    // Filter expenses based on interval
    val filteredExpenses = remember(expensesList, reportInterval) {
        val days = when (reportInterval) {
            "Aylık" -> 30
            "3 Aylık" -> 90
            "6 Aylık" -> 180
            else -> 365
        }
        val minTime = now - days * 24L * 3600L * 1000L
        expensesList.filter { it.date >= minTime }
    }

    // Calculating totals
    val totalIncome = duesList.filter { it.isPaid }.sumOf { it.amount }
    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val netBalance = totalIncome - expensesList.sumOf { it.amount } // absolute bank balance

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Stats Overview cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Gelir Havuzu", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale("tr", "TR"), "%,.0f TL", totalIncome), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Harcamalar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale("tr", "TR"), "%,.0f TL", totalExpenses), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Interval selectors
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rapor Periyodu", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Aylık", "3 Aylık", "6 Aylık", "Yıllık").forEach { interval ->
                        SuggestionChip(
                            onClick = { reportInterval = interval },
                            label = { Text(interval, fontSize = 10.sp) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (reportInterval == interval) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }
            }
        }

        // Action Buttons Row (PDF and add expense)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        exportFinancialReportToPdf(
                            context = context,
                            periodFilter = reportInterval,
                            totalIncome = totalIncome,
                            totalExpenses = totalExpenses,
                            netBalance = netBalance,
                            expenses = filteredExpenses,
                            decisions = proposals
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "PDF", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Rapor Al", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                if (currentRole.isManager) {
                    Button(
                        onClick = onAddExpenseClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ekle", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Harcama Ekle", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Expense Category visual breakdown
        item {
            Text("Harcanan Kalem Detayları (Kategori)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val categories = listOf("Bakım Onarım", "Temizlik", "Peyzaj", "Fatura", "Diğer")
                    categories.forEach { cat ->
                        val amount = filteredExpenses.filter { it.category == cat }.sumOf { it.amount }
                        val ratio = if (totalExpenses == 0.0) 0f else (amount / totalExpenses).toFloat()
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(String.format(Locale("tr", "TR"), "%,.0f TL (%.1f%%)", amount, ratio * 100), fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.error,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Ledger list
        item {
            Text("Gider Defteri (Harcama Geçmişi)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        }

        if (filteredExpenses.isEmpty()) {
            item {
                Text("Bu periyoda ait harcama girilmemiştir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(filteredExpenses, key = { it.id }) { exp ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(exp.description, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(exp.category, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(
                                    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(exp.date)),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(String.format(Locale("tr", "TR"), "-%,.0f TL", exp.amount), fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                            if (currentRole.isManager) {
                                IconButton(
                                    onClick = { viewModel.deleteExpense(exp) },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), CircleShape)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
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
fun KumbaraSection(
    viewModel: MainViewModel,
    currentRole: UserRole,
    duesList: List<Dues>,
    kumbaraTransactions: List<com.example.data.KumbaraTransaction>,
    onDonateClick: () -> Unit
) {
    val balance = kumbaraTransactions.sumOf { if (it.isDonation) it.amount else -it.amount }
    val unpaidDues = duesList.filter { !it.isPaid }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Balance Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = "Kumbara", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Bina Sakinleri Yardımlaşma Kumbarası", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        Text(String.format(Locale("tr", "TR"), "%,.2f TL", balance), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }

                    Text(
                        "Kumbara sisteminde toplanan sadaka, fitre ve yardımlar; asgari geçim şartlarında zorlanan veya aidat ödemesinde sıkıntı yaşayan dairelerimizin borçlarını kapatmakta doğrudan kullanılır. Komşuluk paylaştıkça güzeldir.",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        lineHeight = 14.sp
                    )

                    Button(
                        onClick = onDonateClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Kalp", modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kumbaraya Yardım Gönder (Sadaka / Bağış)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Residents in need of aid section (Sadece yönetici görebilir)
        if (currentRole.isManager) {
            item {
                Text("Mali Durumu Takip Edilen Daireler (Borç Kapatma)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
            }

            if (unpaidDues.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DaisyIllustration(size = 56.dp)
                        Text(
                            "Borcu bulunan daire bulunmamaktadır. Harika!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(unpaidDues, key = { "unpaid_${it.id}" }) { duesItem ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(duesItem.tenantName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("${duesItem.flatNo} - ${duesItem.period}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(Locale("tr", "TR"), "Borç Tutarı: %,.0f TL", duesItem.amount), fontSize = 12.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
                            }

                            Button(
                                onClick = { viewModel.payUnpaidDuesWithKumbara(duesItem) },
                                enabled = balance >= duesItem.amount,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32), disabledContainerColor = Color.LightGray),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = "Kapa", modifier = Modifier.size(13.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Kumbarayla Öde", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Transactions History
        item {
            Text("Kumbaranın Son Hareketleri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
        }

        if (kumbaraTransactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DaisyIllustration(size = 64.dp)
                    Text(
                        "Henüz hareket kaydı bulunmamaktadır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(kumbaraTransactions, key = { "trans_${it.id}" }) { tx ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val msg = if (tx.isDonation) "Bağış Alındı: ${tx.donorName}" else if (currentRole.isManager) "Borç Kapatıldı: ${tx.usedForFlatNo}" else "Borç Kapatıldı: Daire **"
                            Text(msg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(tx.timestamp)),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val styleColor = if (tx.isDonation) Color(0xFF2E7D32) else Color(0xFFC62828)
                        val sign = if (tx.isDonation) "+" else "-"
                        Text(
                            String.format(Locale("tr", "TR"), "%s%,.0f TL", sign, tx.amount),
                            fontWeight = FontWeight.Black,
                            color = styleColor,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SharedItemsSection(
    currentRole: UserRole,
    sharedItems: List<com.example.data.SharedItem>,
    onAddItemClick: () -> Unit,
    onContactClick: (com.example.data.SharedItem) -> Unit,
    onDeleteClick: (com.example.data.SharedItem) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Header Button
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sakinler Arası Eşya Paylaşım ve Geri Dönüşüm Köşesi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                    Text("Evlerimizde fazla olan, kullanmadığımız eşyaları burada yayınlayarak ihtiyacı olan komşularımızla ücretsiz, satılık veya ödünç yoluyla paylaşabiliriz. Komşuluk ilişkilerini güçlendirelim!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Button(
                        onClick = onAddItemClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ekle", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dairemden Eşya İlanı Ekle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Aktif Sakin İlanları", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                Text("${sharedItems.size} Ürün", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (sharedItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DaisyIllustration(size = 72.dp)
                    Text(
                        "Yayınlanmış ilan bulunmamaktadır. Dairenizden ilk ilanı ekleyebilirsiniz!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(sharedItems, key = { "item_${it.id}" }) { itemVal ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val typeColor = when (itemVal.type) {
                                    "Ücretsiz" -> Color(0xFF2E7D32)
                                    "Ödünç" -> Color(0xFF1565C0)
                                    else -> Color(0xFFE65100)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = typeColor.copy(alpha = 0.12f)) {
                                    Text(
                                        itemVal.type,
                                        color = typeColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                if (itemVal.priceText.isNotEmpty()) {
                                    Text(itemVal.priceText, fontWeight = FontWeight.Black, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            if (currentRole.isManager || currentRole.flatNo == itemVal.ownerFlatNo) {
                                IconButton(
                                    onClick = { onDeleteClick(itemVal) },
                                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), CircleShape)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        Text(itemVal.title, fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyLarge)
                        Text(itemVal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sakin: ${itemVal.ownerName} (${itemVal.ownerFlatNo})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { onContactClick(itemVal) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Filled.Phone, contentDescription = "Ara", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("İletişime Geç", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoldDaySection(
    viewModel: MainViewModel,
    currentRole: UserRole,
    goldDays: List<com.example.data.GoldDay>,
    onCreateGoldDayClick: () -> Unit,
    onViewDetailsClick: (com.example.data.GoldDay) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sakinler Arası Altın Günü Kulübü", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Apartman içi dayanışmayı birikimle pekiştirmek için komşularınızla Altın Günü organize edebilirsiniz. Her ay sıra bir daireye geçer, toplanan birikim o daireye verilir. Yönetici komisyon kesintisi belirleyebilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    if (currentRole.isManager) {
                        Button(
                            onClick = onCreateGoldDayClick,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Ekle", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeni Altın Günü Grubu Başlat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text("Komşu Altın Günleri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
        }

        if (goldDays.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DaisyIllustration(size = 64.dp)
                    Text(
                        "Henüz başlamış bir altın günü grubu bulunmamaktadır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(goldDays, key = { "gd_${it.id}" }) { gd ->
                val membersFlow = remember(gd) { viewModel.getGoldDayMembersFlow(gd.id) }
                val members by membersFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                val currentRoundRecipient = members.find { it.turnOrder == gd.currentRound }
                val currentRoundPaymentsCount = members.count { it.isPaidForCurrentRound }
                val potAmount = gd.amountPerRound * members.size
                val commissionAmount = potAmount * (gd.managerCommissionPercent / 100f)
                val netPayout = potAmount - commissionAmount

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (gd.isActive) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(gd.name, fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyLarge)
                            Surface(shape = RoundedCornerShape(6.dp), color = if (gd.isActive) Color(0xFFE8F5E9) else Color.LightGray) {
                                Text(
                                    if (gd.isActive) "AKTİF GÜN" else "TAMAMLANDI",
                                    color = if (gd.isActive) Color(0xFF2E7D32) else Color.DarkGray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tur (Round): ${gd.currentRound} / ${gd.totalRounds}", style = MaterialTheme.typography.bodySmall)
                            Text("Aylık Pay: ${String.format(Locale("tr"), "%,.0f TL", gd.amountPerRound)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }

                        if (gd.isActive && currentRoundRecipient != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = "Star", tint = Color(0xFFFFB300), modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Bu Ay Havuz Sahipliği (Alıcı Sakin)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("${currentRoundRecipient.residentName} (${currentRoundRecipient.flatNo})", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                        Text(String.format(Locale("tr"), "Net Alacak: %,.0f TL (%s Komisyon Kesildi)", netPayout, "${gd.managerCommissionPercent}%"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            // Payments Progress
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Bu Ay Ödeyen Komşular", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("$currentRoundPaymentsCount / ${members.size} Ödeme", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                                LinearProgressIndicator(
                                    progress = { if (members.isEmpty()) 0f else currentRoundPaymentsCount.toFloat() / members.size },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onViewDetailsClick(gd) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Filled.People, contentDescription = "Üyeler", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Ödeme Tablosu", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                            }

                            if (currentRole.isManager && gd.isActive) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { viewModel.advanceGoldDay(gd) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Sonraki Tur", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteGoldDay(gd) },
                                        modifier = Modifier.size(30.dp).background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), CircleShape)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Kapat", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun exportFinancialReportToPdf(
    context: android.content.Context,
    periodFilter: String,
    totalIncome: Double,
    totalExpenses: Double,
    netBalance: Double,
    expenses: List<com.example.data.Expense>,
    decisions: List<com.example.data.Proposal>
) {
    try {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val paint = android.graphics.Paint()
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }
        val headerPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val titlePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
        }

        var y = 50f
        canvas.drawText("APARTMAN / SITE YONETIMI MALI RAPORU", 50f, y, headerPaint)
        y += 40f

        canvas.drawText("Rapor Periyodu: $periodFilter", 50f, y, titlePaint)
        y += 25f
        canvas.drawText("Tarih: " + java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date()), 50f, y, textPaint)
        y += 40f

        canvas.drawText("Ozet Mali Tablo:", 50f, y, titlePaint)
        y += 20f
        canvas.drawText("Toplam Aidat Geliri: %,.2f TL".format(totalIncome), 70f, y, textPaint)
        y += 20f
        canvas.drawText("Periyodik Giderler: -%,.2f TL".format(totalExpenses), 70f, y, textPaint)
        y += 20f
        canvas.drawText("Kasa Net Bakiye: %,.2f TL".format(netBalance), 70f, y, textPaint)
        y += 40f

        canvas.drawText("Yapilan Harcamalar (Gider Defteri):", 50f, y, titlePaint)
        y += 25f
        if (expenses.isEmpty()) {
            canvas.drawText("- Bu donemde harcama yapilmamistir.", 70f, y, textPaint)
            y += 20f
        } else {
            for (exp in expenses.take(15)) {
                if (y > 750f) break
                canvas.drawText("* ${exp.description} (${exp.category}): -%,.0f TL".format(exp.amount), 70f, y, textPaint)
                y += 20f
            }
        }
        y += 30f

        canvas.drawText("Alinan Son Kararlar ve Oylamalar:", 50f, y, titlePaint)
        y += 25f
        val approvedDecisions = decisions.filter { it.isApproved }
        if (approvedDecisions.isEmpty()) {
            canvas.drawText("- Karar kaydi bulunmamaktadir.", 70f, y, textPaint)
            y += 20f
        } else {
            for (p in approvedDecisions.take(8)) {
                if (y > 800f) break
                val status = if (p.isCompleted) "Kapandi" else "Aktif Oylamada"
                canvas.drawText("* ${p.title} [$status] - Kabul: ${p.yesVotes} / Ret: ${p.noVotes}", 70f, y, textPaint)
                y += 20f
            }
        }

        pdfDocument.finishPage(page)

        // Write PDF file
        val cacheFile = java.io.File(context.cacheDir, "Mali_Rapor_$periodFilter.pdf")
        val outputStream = java.io.FileOutputStream(cacheFile)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.close()

        // Share PDF
        val authority = "${context.packageName}.fileprovider"
        val fileUri = androidx.core.content.FileProvider.getUriForFile(context, authority, cacheFile)

        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(android.content.Intent.EXTRA_STREAM, fileUri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, "Apartman Yonetimi Mali Raporu - $periodFilter")
            putExtra(android.content.Intent.EXTRA_TEXT, "Yonetim tarafindan olusturulan $periodFilter mali raporu ve alinan kararlar ekteki PDF belgesindedir.")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Raporu Paylas"))
    } catch (e: Exception) {
        e.printStackTrace()
        android.widget.Toast.makeText(context, "PDF Raporu olusturulurken bir hata olustu: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
    }
}

@Composable
fun DaisyIllustration(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 80.dp) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2, this.size.height / 2)
        val outerRadius = this.size.width * 0.4f
        val petalWidth = this.size.width * 0.12f
        val petalHeight = this.size.height * 0.28f
        
        val petalColor = Color(0xFFFFFDF8)
        val petalBorderColor = Color(0xFFE5D5C5)
        
        // Draw 10 smooth petals around the yellow disc
        for (i in 0 until 10) {
            val deg = i * 36f
            rotate(degrees = deg, pivot = center) {
                drawOval(
                    color = petalColor,
                    topLeft = Offset(center.x - petalWidth, center.y - outerRadius * 0.9f),
                    size = Size(petalWidth * 2, petalHeight)
                )
                drawOval(
                    color = petalBorderColor,
                    topLeft = Offset(center.x - petalWidth, center.y - outerRadius * 0.9f),
                    size = Size(petalWidth * 2, petalHeight),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            }
        }
        
        // Center disc (daisy center)
        drawCircle(
            color = Color(0xFFFFCA28), // sunshine yellow
            radius = outerRadius * 0.45f,
            center = center
        )
        drawCircle(
            color = Color(0xFFF57F17), // amber border
            radius = outerRadius * 0.45f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )
        // Two smiley eyes
        val eyeRadius = 1.5.dp.toPx()
        val eyeOffset = 3.5.dp.toPx()
        drawCircle(
            color = Color(0xFF3E2723),
            radius = eyeRadius,
            center = Offset(center.x - eyeOffset, center.y - 1.5.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF3E2723),
            radius = eyeRadius,
            center = Offset(center.x + eyeOffset, center.y - 1.5.dp.toPx())
        )
        // Cute smiling mouth
        val mouthPath = androidx.compose.ui.graphics.Path().apply {
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    left = center.x - 3.5.dp.toPx(),
                    top = center.y - 1.dp.toPx(),
                    right = center.x + 3.5.dp.toPx(),
                    bottom = center.y + 4.dp.toPx()
                ),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
        }
        drawPath(
            path = mouthPath,
            color = Color(0xFF3E2723),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
    }
}

val ColumnDarkCardColor = Color(0xFF1E293B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthPortalScreen(
    viewModel: MainViewModel
) {
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    var isRegisterMode by remember { mutableStateOf(false) }
    var selectedRoleIsManager by remember { mutableStateOf(false) }

    // Login fields
    var siteCodeInput by remember { mutableStateOf("PAPATYA123") }
    var phoneInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    // Register fields (Manager)
    var regSiteName by remember { mutableStateOf("") }
    var regSiteCode by remember { mutableStateOf("") }
    var regManagerName by remember { mutableStateOf("") }
    var regManagerPhone by remember { mutableStateOf("") }
    var regManagerPassword by remember { mutableStateOf("") }
    var regFlatCount by remember { mutableStateOf("12") }
    var regPricingSelected by remember { mutableStateOf("premium_monthly") }

    // Register fields (Resident)
    var regResSiteCode by remember { mutableStateOf("") }
    var regResName by remember { mutableStateOf("") }
    var regResPhone by remember { mutableStateOf("") }
    var regResFlatNo by remember { mutableStateOf("Daire 1") }
    var regResPassword by remember { mutableStateOf("") }

    val context = LocalContext.current

    val backgroundBrush = androidx.compose.ui.graphics.Brush.linearGradient(
        colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Apartment,
                    contentDescription = "itidal logo",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                )
            }

            Text(
                "İTİDAL SYSTEM",
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                letterSpacing = 2.sp,
                color = Color.White
            )

            Text(
                "Modern Apartman & Site Yönetim Portalı",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.LightGray.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (loginError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Hata",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = loginError ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    Button(
                        onClick = { isRegisterMode = false; viewModel.clearLoginError() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isRegisterMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (!isRegisterMode) MaterialTheme.colorScheme.onPrimary else Color.White
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Giriş Yap", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { isRegisterMode = true; viewModel.clearLoginError() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegisterMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (isRegisterMode) MaterialTheme.colorScheme.onPrimary else Color.White
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Kayıt Ol", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!isRegisterMode) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ColumnDarkCardColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Kullanıcı Girişi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = { selectedRoleIsManager = false },
                                shape = RoundedCornerShape(10.dp),
                                color = if (!selectedRoleIsManager) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Sakin Girişi",
                                        fontWeight = FontWeight.Bold,
                                        color = if (!selectedRoleIsManager) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Surface(
                                onClick = { selectedRoleIsManager = true },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedRoleIsManager) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Yönetici Girişi",
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedRoleIsManager) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = siteCodeInput,
                            onValueChange = { siteCodeInput = it },
                            label = { Text("Site / Bina Kodu") },
                            placeholder = { Text("Örn: PAPATYA123") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            leadingIcon = {
                                Icon(Icons.Default.VpnKey, contentDescription = null, tint = Color.LightGray)
                            }
                        )

                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Telefon Numarası") },
                            placeholder = { Text("0555 XXXXXXX") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color.LightGray)
                            }
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Giriş Şifresi / Pin") },
                            placeholder = { Text("Yöneticiden alınan şifre") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.LightGray)
                            }
                        )

                        Button(
                            onClick = {
                                if (siteCodeInput.isBlank() || phoneInput.isBlank() || (selectedRoleIsManager && passwordInput.isBlank())) {
                                    Toast.makeText(context, "Lütfen tüm alanları doldurun!", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.loginUser(
                                        siteCode = siteCodeInput,
                                        phone = phoneInput,
                                        passwordCode = passwordInput,
                                        isManager = selectedRoleIsManager
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Giriş Yap", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "🚀 Pratik Demo Girişleri ( PAPATYA123 )",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Hesap yazmaya gerek kalmadan aşağıdaki butonlara basarak anında Papatya Sitesi demosunu açabilirsiniz:",
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    viewModel.loginUser("PAPATYA123", "05551111111", "", false)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Daire 1 Giriş", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    viewModel.loginUser("PAPATYA123", "05551234567", "", true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Yönetici Giriş", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ColumnDarkCardColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Hızlı Kayıt Paneli",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = { selectedRoleIsManager = false },
                                shape = RoundedCornerShape(10.dp),
                                color = if (!selectedRoleIsManager) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Sakin Kaydı",
                                        fontWeight = FontWeight.Bold,
                                        color = if (!selectedRoleIsManager) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Surface(
                                onClick = { selectedRoleIsManager = true },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedRoleIsManager) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Yönetici Kaydı (SaaS)",
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedRoleIsManager) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        if (!selectedRoleIsManager) {
                            OutlinedTextField(
                                value = regResSiteCode,
                                onValueChange = { regResSiteCode = it },
                                label = { Text("Bina / Site Kodu (Yöneticinizden Alın)") },
                                placeholder = { Text("Örn: YEŞİLKENT") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regResName,
                                onValueChange = { regResName = it },
                                label = { Text("Adınız Soyadınız") },
                                placeholder = { Text("Can Şahin") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regResPhone,
                                onValueChange = { regResPhone = it },
                                label = { Text("Telefon Numaranız") },
                                placeholder = { Text("0555XXXXXXX") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regResFlatNo,
                                onValueChange = { regResFlatNo = it },
                                label = { Text("Daire / Kapı No") },
                                placeholder = { Text("Daire 10") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regResPassword,
                                onValueChange = { regResPassword = it },
                                label = { Text("İstediğiniz Giriş Şifresi") },
                                placeholder = { Text("Şifrenizi Girin") },
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )

                            Button(
                                onClick = {
                                    if (regResSiteCode.isBlank() || regResName.isBlank() || regResPhone.isBlank() || regResPassword.isBlank()) {
                                        Toast.makeText(context, "Lütfen tüm alanları doldurun!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.registerResident(
                                            siteCode = regResSiteCode,
                                            name = regResName,
                                            phone = regResPhone,
                                            flatNo = regResFlatNo,
                                            passwordCode = regResPassword,
                                            onSuccess = {
                                                Toast.makeText(context, "Sakin Kaydınız Başarıyla Oluşturuldu!", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Sakin Olarak Kaydol ve Giriş Yap", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                "Faturalandırma Planı Seçin:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Card(
                                    onClick = { regPricingSelected = "premium_monthly" },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (regPricingSelected == "premium_monthly") MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("SaaS Planı", fontWeight = FontWeight.Black, fontSize = 11.sp, color = if(regPricingSelected == "premium_monthly") MaterialTheme.colorScheme.onPrimaryContainer else Color.White)
                                        Text("299 TL / Ay\nİlk Ay Ücretsiz!", fontSize = 10.sp, color = if(regPricingSelected == "premium_monthly") MaterialTheme.colorScheme.onPrimaryContainer else Color.LightGray)
                                    }
                                }
                                Card(
                                    onClick = { regPricingSelected = "flat_monthly" },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (regPricingSelected == "flat_monthly") MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.05f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Daire Bazlı", fontWeight = FontWeight.Black, fontSize = 11.sp, color = if(regPricingSelected == "flat_monthly") MaterialTheme.colorScheme.onPrimaryContainer else Color.White)
                                        Text("5 TL / Daire-Ay\nAidattan Pay Al!", fontSize = 10.sp, color = if(regPricingSelected == "flat_monthly") MaterialTheme.colorScheme.onPrimaryContainer else Color.LightGray)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = regSiteName,
                                onValueChange = { regSiteName = it },
                                label = { Text("Site / Apartman İsmi") },
                                placeholder = { Text("Yeşilkent Sitesi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regSiteCode,
                                onValueChange = { regSiteCode = it },
                                label = { Text("İstediğiniz Site Kodu (Girişler İçin)") },
                                placeholder = { Text("Örn: YESILKENT") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regManagerName,
                                onValueChange = { regManagerName = it },
                                label = { Text("Yönetici Ad Soyad") },
                                placeholder = { Text("Hasan Koç") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regManagerPhone,
                                onValueChange = { regManagerPhone = it },
                                label = { Text("Yönetici Telefon Numarası") },
                                placeholder = { Text("0555XXXXXXX") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regManagerPassword,
                                onValueChange = { regManagerPassword = it },
                                label = { Text("Yönetici Giriş Şifresi") },
                                placeholder = { Text("Güvenli bir şifre girin") },
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )
                            OutlinedTextField(
                                value = regFlatCount,
                                onValueChange = { regFlatCount = it },
                                label = { Text("Binadaki Toplam Daire Sayısı") },
                                placeholder = { Text("12") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                )
                            )

                            Button(
                                onClick = {
                                    val countVal = regFlatCount.toIntOrNull() ?: 12
                                    if (regSiteName.isBlank() || regSiteCode.isBlank() || regManagerName.isBlank() || regManagerPhone.isBlank() || regManagerPassword.isBlank()) {
                                        Toast.makeText(context, "Lütfen tüm yönetici ve site alanlarını doldurun!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.registerSite(
                                            siteName = regSiteName,
                                            siteCode = regSiteCode,
                                            managerName = regManagerName,
                                            managerPhone = regManagerPhone,
                                            managerPassword = regManagerPassword,
                                            flatCount = countVal,
                                            pricingPlan = regPricingSelected,
                                            onSuccess = {
                                                Toast.makeText(context, "Site ve Yönetici Kaydı Oluşturuldu!", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Kampanyalı Başlat (Yönetici Girişi)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}


