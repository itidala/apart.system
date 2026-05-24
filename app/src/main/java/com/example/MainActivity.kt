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
import com.example.data.Dues
import com.example.data.Proposal
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UserRole
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val viewModel: MainViewModel = viewModel()
    val context = LocalContext.current

    // Observe State Flows from ViewModel
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val duesList by viewModel.duesList.collectAsStateWithLifecycle()
    val proposalsList by viewModel.proposalsList.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) } // 0: Aidat, 1: Oylamalar, 2: Yönetici/İlanlar

    // Dialog & Sheet States
    var showRoleSelector by remember { mutableStateOf(false) }
    var showAddDuesDialog by remember { mutableStateOf(false) }
    var showBulkAddDuesDialog by remember { mutableStateOf(false) }
    var showCreateProposalDialog by remember { mutableStateOf(false) }
    var paymentDuesTarget by remember { mutableStateOf<Dues?>(null) } // For simulated credit card payment sheet

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Business,
                            contentDescription = "App Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                "PAPATYA SİTESİ",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp,
                                fontSize = 10.sp
                            )
                            Text(
                                "Hoş Geldin, ${currentRole.name}",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                actions = {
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
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.shadow(8.dp)
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Filled.Receipt else Icons.Outlined.Receipt,
                            contentDescription = "Aidatlar"
                        )
                    },
                    label = { Text("Aidatlar", fontWeight = FontWeight.Medium, fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_dues")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Filled.HowToVote else Icons.Outlined.HowToVote,
                            contentDescription = "Oylamalar"
                        )
                    },
                    label = { Text("Kararlar", fontWeight = FontWeight.Medium, fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_proposals")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Filled.Poll else Icons.Outlined.Poll,
                            contentDescription = "Yönetici & Duyurular"
                        )
                    },
                    label = { Text("Yönetim", fontWeight = FontWeight.Medium, fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_admin")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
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

            // Role Selector Dialog
            if (showRoleSelector) {
                RoleSelectionDialog(
                    roles = viewModel.roles,
                    selectedRole = currentRole,
                    onRoleSelected = {
                        viewModel.selectRole(it)
                        showRoleSelector = false
                        Toast.makeText(context, "${it.name} rolüne geçildi", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showRoleSelector = false }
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
                    onConfirm = { title, desc ->
                        viewModel.createProposal(title, desc)
                        showCreateProposalDialog = false
                        Toast.makeText(context, "Oylama yayına alındı", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showCreateProposalDialog = false }
                )
            }

            // Payment Process Bottom Card Sheet
            if (paymentDuesTarget != null) {
                PaymentBottomSheet(
                    dues = paymentDuesTarget!!,
                    onPaymentComplete = {
                        viewModel.togglePaymentStatus(paymentDuesTarget!!)
                        paymentDuesTarget = null
                        Toast.makeText(context, "Aidat ödemesi başarıyla gerçekleştirildi!", Toast.LENGTH_LONG).show()
                    },
                    onDismiss = { paymentDuesTarget = null }
                )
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
    // Separate list based on role
    // Sakin sees only their own flat, managers see all
    val filteredDues = if (currentRole.isManager) {
        duesList
    } else {
        duesList.filter { it.flatNo == currentRole.flatNo }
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_item_action")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ekle", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aidat Ekle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onOpenBulkAddDues,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("bulk_add_action")
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = "Toplu Ekle", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Toplu Aidat Tanımla", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                Text(
                    "${filteredDues.size} Kayıt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPasteOff,
                        contentDescription = "Boş",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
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
    onStatusToggle: () -> Unit,
    onDelete: () -> Unit,
    onPayClicked: () -> Unit
) {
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
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            dues.flatNo.replace("Daire ", ""),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = dues.tenantName,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dues.flatNo,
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
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    "${proposals.size} Karar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // List representation
        if (proposals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassEmpty,
                        contentDescription = "Boş",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        "Hiç teklif veya oylama yok.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(proposals, key = { it.id }) { proposal ->
                // Collect internal user vote reactively if exist
                val userVoteState by viewModel.getVoteForProposal(proposal.id, currentRole.flatNo)
                    .collectAsStateWithLifecycle(initialValue = null)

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
    // Generate building announcements log
    val announcements = listOf(
        Pair("Ortak Asansör Revizyonu ve Bakımı", "Salı günü sabah 09:00 ile 17:00 saatleri arasında ana kule asansörü teknik ekip tarafından test edilecektir. Lütfen merdivenleri tercih edin."),
        Pair("Bahçe İlaçlaması", "Sıcakların artması sebebiyle haşerelere karşı tüm yeşil alanlarda ilaçlama yapılacaktır. Evcil dostlarımızın 24 saat çim alanlara basmaması önerilir."),
        Pair("Huzur ve Gürültü Kuralları", "Hafta içi saat 22:00, hafta sonu 23:30 sonrasında sakinlerin gürültü, müzik veya tadilat işlemlerinden kaçınması yasal yönetim tüzüğü tüzüğünce rica olunur.")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
    ) {
        // Finansal Grafikler Canvas
        item {
            var selectedPeriodForChart by remember { mutableStateOf("Mayıs 2026") }

            Text(
                text = "Finansal Gelişim Grafiği (Bina Geneli)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .shadow(1.dp, shape = RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tahsilat Dağılımı",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Short selector row for charts
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Mayıs 2026", "Nisan 2026").forEach { p ->
                                SuggestionChip(
                                    onClick = { selectedPeriodForChart = p },
                                    label = { Text(p, fontSize = 10.sp) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = if (selectedPeriodForChart == p) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                    )
                                )
                            }
                        }
                    }

                    // Query dues based on period
                    val duesForSelected = duesList.filter { it.period == selectedPeriodForChart }
                    val totalPaidAmount = duesForSelected.filter { it.isPaid }.sumOf { it.amount }
                    val totalUnpaidAmount = duesForSelected.filter { !it.isPaid }.sumOf { it.amount }
                    val maxValue = if (totalPaidAmount + totalUnpaidAmount == 0.0) 1.0f else (totalPaidAmount + totalUnpaidAmount).toFloat()

                    // Canvas Bar Charts Drawing
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            val barWidth = 70.dp.toPx()
                            val spacing = 30.dp.toPx()

                            val maxBarHeight = h - 25.dp.toPx()

                            // Bar 1 : Paid
                            val paidRatio = totalPaidAmount.toFloat() / maxValue
                            val bar1Height = maxBarHeight * paidRatio
                            val x1 = w / 2 - barWidth - spacing / 2
                            val y1 = h - 20.dp.toPx() - bar1Height

                            drawRoundRect(
                                color = Color(0xFF2E7D32),
                                topLeft = Offset(x1, y1),
                                size = Size(barWidth, bar1Height),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )

                            // Bar 2 : Unpaid
                            val unpaidRatio = totalUnpaidAmount.toFloat() / maxValue
                            val bar2Height = maxBarHeight * unpaidRatio
                            val x2 = w / 2 + spacing / 2
                            val y2 = h - 20.dp.toPx() - bar2Height

                            drawRoundRect(
                                color = Color(0xFFC62828),
                                topLeft = Offset(x2, y2),
                                size = Size(barWidth, bar2Height),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }

                    // Legends info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(Color(0xFF2E7D32), CircleShape))
                            Text("Tahsil Edilen: %,.0f TL".format(totalPaidAmount), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(Color(0xFFC62828), CircleShape))
                            Text("Bekleyen: %,.0f TL".format(totalUnpaidAmount), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Announcements Log
        item {
            Text(
                text = "Resmi Duyuru & İlan Paneli",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(announcements) { announce ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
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
                            imageVector = Icons.AutoMirrored.Filled.Announcement,
                            contentDescription = "Announcement Flag",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = announce.first,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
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

// ==========================================
// CUSTOM UI MODALS & DIALOGS
// ==========================================

@Composable
fun RoleSelectionDialog(
    roles: List<UserRole>,
    selectedRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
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
                    modifier = Modifier.heightIn(max = 280.dp)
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
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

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
                        // Simulate delay
                        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
                        mainHandler.postDelayed({
                            isProcessing = false
                            onPaymentComplete()
                        }, 2000)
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
