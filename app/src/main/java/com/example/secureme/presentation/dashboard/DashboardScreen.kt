package com.example.secureme.presentation.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.domain.model.User
import com.example.secureme.domain.model.LoginActivity
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

// --- Custom Colors ---
private val DeepBlue = Color(0xFF0F172A)
private val CyberGreen = Color(0xFF10B981)
private val DarkGray = Color(0xFF1E293B)
private val PurpleStart = Color(0xFF6366F1)
private val PurpleEnd = Color(0xFF8B5CF6)
private val LightPurple = Color(0xFFE0E7FF)
private val SurfaceDark = Color(0xFF1E1E2E)

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    locationViewModel: LocationViewModel = hiltViewModel(),
    onNavigateToProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isTrackingActive by locationViewModel.isTrackingActive.collectAsState()
    val lastSyncTime by locationViewModel.lastSyncTime.collectAsState()
    
    val context = androidx.compose.ui.platform.LocalContext.current
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            if (locationViewModel.isGpsEnabled()) {
                locationViewModel.toggleTracking()
            } else {
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        }
    }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Secure Logout") },
            text = { Text("Are you sure you want to end this secure session?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                        onLogout()
                    }
                ) {
                    Text("Logout", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        bottomBar = {
            SecureBottomNav(
                selectedTab = selectedTab,
                onTabSelected = { index -> 
                    selectedTab = index
                    if (index == 2) onNavigateToProfile()
                }
            )
        },
        containerColor = DeepBlue
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {
                is DashboardUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = CyberGreen)
                }
                is DashboardUiState.Error -> {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center))
                }
                is DashboardUiState.Success -> {
                    val user = state.user
                    val recentActivities = state.recentActivities
                    var showIpDialog by remember { mutableStateOf(false) }
                    var showActivityDialog by remember { mutableStateOf(false) }

                    if (showActivityDialog) {
                        ActivityDetailsDialog(
                            activities = recentActivities,
                            onDismiss = { showActivityDialog = false }
                        )
                    }

                    if (showIpDialog) {
                        AlertDialog(
                            onDismissRequest = { showIpDialog = false },
                            title = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Wifi, contentDescription = null, tint = CyberGreen)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Device IP Address")
                                }
                            },
                            text = { 
                                Column {
                                    Text("Your current local IP address recorded in our secure database is:")
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = user?.deviceIp ?: "Unknown",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = CyberGreen,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showIpDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                                ) {
                                    Text("Done", color = DeepBlue)
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            containerColor = DarkGray,
                            titleContentColor = Color.White,
                            textContentColor = Color.Gray
                        )
                    }

                    DashboardContent(
                        user = user,
                        onNavigateToProfile = onNavigateToProfile,
                        onLogoutClick = { showLogoutDialog = true },
                        onActionClick = { action ->
                            when (action) {
                                "IP Address" -> showIpDialog = true
                                "Activity" -> showActivityDialog = true
                                "Enable GPS" -> {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        },
                        recentActivities = recentActivities,
                        isTrackingActive = isTrackingActive,
                        lastSyncTime = lastSyncTime
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(
    user: User?,
    onNavigateToProfile: () -> Unit,
    onLogoutClick: () -> Unit,
    onActionClick: (String) -> Unit,
    recentActivities: List<LoginActivity>,
    isTrackingActive: Boolean,
    lastSyncTime: Long
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        TopProfileBar(user = user, onNavigateToProfile = onNavigateToProfile, onLogoutClick = onLogoutClick)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        HeroSecurityCard(user = user)
        
        Spacer(modifier = Modifier.height(32.dp))
        
        SectionTitle("Quick Actions")
        QuickActionsGrid(
            onActionClick = onActionClick,
            isTrackingActive = isTrackingActive,
            lastSyncTime = lastSyncTime
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        SectionTitle("Security Analytics")
        SecurityAnalyticsSection(user = user)
        
        Spacer(modifier = Modifier.height(32.dp))
        
        SectionTitle("Smart Insights")
        SmartInsightsList()
        
        Spacer(modifier = Modifier.height(32.dp))
        
        SectionTitle("Recent Activity")
        RecentActivityTimeline(activities = recentActivities)
        
        Spacer(modifier = Modifier.height(32.dp))
        
        FooterInfo()
    }
}

@Composable
private fun TopProfileBar(user: User?, onNavigateToProfile: () -> Unit, onLogoutClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(PurpleStart, PurpleEnd)))
                    .clickable { onNavigateToProfile() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user?.name?.take(1)?.uppercase() ?: "U",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Welcome Back,",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Text(
                    text = user?.name ?: "User",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        
        Row {
            IconButton(onClick = { /* Notifications */ }) {
                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color.White)
            }
            IconButton(onClick = onLogoutClick) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
            }
        }
    }
}

@Composable
private fun HeroSecurityCard(user: User?) {
    val infiniteTransition = rememberInfiniteTransition()
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = CyberGreen, spotColor = CyberGreen),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGray)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(DarkGray, DeepBlue)))
                .padding(28.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Shield Icon with pulsing glow
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(CyberGreen.copy(alpha = 0.1f), CircleShape)
                        .border(
                            width = 2.dp,
                            color = CyberGreen.copy(alpha = glowAlpha),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Security Shield",
                        tint = CyberGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Text(
                    text = "System Fully Secured",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Status Badges Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        icon = Icons.Default.Fingerprint,
                        text = "Biometric Active",
                        color = CyberGreen
                    )
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Divider(
                        modifier = Modifier.height(16.dp).width(1.dp),
                        color = Color.Gray.copy(alpha = 0.3f)
                    )
                    
                    Spacer(modifier = Modifier.width(12.dp))

                    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val lastLoginTime = user?.lastLogin?.let { sdf.format(Date(it)) } ?: "Now"
                    StatusBadge(
                        icon = Icons.Default.History,
                        text = "Login: $lastLoginTime",
                        color = LightPurple
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun QuickActionsGrid(
    onActionClick: (String) -> Unit,
    isTrackingActive: Boolean,
    lastSyncTime: Long
) {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val syncText = if (lastSyncTime > 0) sdf.format(Date(lastSyncTime)) else "Never"

    val actions = listOf(
        ActionItem("Lock App", Icons.Default.Lock, Color(0xFFEF4444)),
        ActionItem("Change PIN", Icons.Default.Password, Color(0xFFF59E0B)),
        ActionItem("File Encrypter", Icons.Default.Folder, Color(0xFF2196F3)),
        ActionItem(
            if (isTrackingActive) "Stop GPS" else "Enable GPS", 
            if (isTrackingActive) Icons.Default.LocationOff else Icons.Default.LocationOn, 
            if (isTrackingActive) CyberGreen else Color(0xFFFF9800),
            subtitle = if (isTrackingActive) "Live Tracking" else "Sync: $syncText",
            isLive = isTrackingActive
        ),
        ActionItem("Activity", Icons.Default.List, Color(0xFF10B981))
    )

    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        actions.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { item ->
                    ActionCard(
                        item = item, 
                        modifier = Modifier.weight(1f),
                        onClick = { onActionClick(if (item.title.contains("GPS")) "Enable GPS" else item.title) }
                    )
                }
                // Fill empty spaces if needed
                if (rowItems.size < 3) {
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

data class ActionItem(
    val title: String, 
    val icon: ImageVector, 
    val color: Color,
    val subtitle: String? = null,
    val isLive: Boolean = false
)

@Composable
private fun ActionCard(
    item: ActionItem, 
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    
    val infiniteTransition = rememberInfiniteTransition()
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val scale by animateFloatAsState(if (isPressed) 0.92f else 1f, label = "scale")

    Card(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .then(
                if (item.isLive) {
                    Modifier.border(1.dp, item.color.copy(alpha = glowAlpha), RoundedCornerShape(16.dp))
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGray)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (item.subtitle != null) 32.dp else 40.dp)
                    .clip(CircleShape)
                    .background(item.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon, 
                    contentDescription = null, 
                    tint = item.color, 
                    modifier = Modifier.size(if (item.subtitle != null) 18.dp else 20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (item.subtitle != null) {
                Text(
                    text = item.subtitle,
                    color = if (item.isLive) item.color else Color.Gray,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SecurityAnalyticsSection(user: User?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnalyticsCard(
            title = "Logins",
            value = user?.loginCount?.toString() ?: "0",
            subtitle = "Total logins",
            progress = (user?.loginCount?.toFloat() ?: 0f) / 100f,
            color = CyberGreen,
            modifier = Modifier.weight(1f)
        )
        AnalyticsCard(
            title = "Devices",
            value = "1",
            subtitle = "Active now",
            progress = 1.0f,
            color = PurpleStart,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AnalyticsCard(title: String, value: String, subtitle: String, progress: Float, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGray)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, color = Color.Gray, fontSize = 12.sp)
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(16.dp),
                    color = color,
                    strokeWidth = 2.dp,
                    trackColor = Color.DarkGray
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, color = color, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SmartInsightsList() {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        InsightCard(
            title = "Biometric security is active",
            description = "Your fingerprint is protecting your data.",
            icon = Icons.Default.CheckCircle,
            iconColor = CyberGreen
        )
        Spacer(modifier = Modifier.height(12.dp))
        InsightCard(
            title = "No suspicious activity detected",
            description = "Your account is currently secure.",
            icon = Icons.Default.Shield,
            iconColor = PurpleStart
        )
    }
}

@Composable
private fun InsightCard(title: String, description: String, icon: ImageVector, iconColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkGray)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = description, color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RecentActivityTimeline(activities: List<LoginActivity>) {
    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        if (activities.isEmpty()) {
            Text(text = "No recent activity found", color = Color.Gray, fontSize = 12.sp)
        } else {
            activities.take(3).forEachIndexed { index, activity ->
                TimelineItem(
                    title = "Successful Login",
                    subtitle = "${activity.deviceName} (${activity.deviceIp})",
                    time = sdf.format(Date(activity.timestamp)),
                    isLast = index == activities.size - 1 || index == 2
                )
            }
        }
    }
}

@Composable
private fun TimelineItem(title: String, subtitle: String, time: String, isLast: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(CyberGreen))
            if (!isLast) {
                Box(modifier = Modifier.width(2.dp).height(40.dp).background(Color.DarkGray))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(text = time, color = Color.Gray, fontSize = 12.sp)
            }
            Text(text = subtitle, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FooterInfo() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Security, contentDescription = null, tint = Color.DarkGray, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Protected by SecureMe", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text = "End-to-End Encrypted", color = Color.DarkGray, fontSize = 10.sp)
    }
}

@Composable
private fun SecureBottomNav(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val items = listOf(
        Pair("Home", Icons.Default.Home),
        Pair("Security", Icons.Default.Security),
        Pair("Profile", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = DeepBlue,
        tonalElevation = 8.dp,
        modifier = Modifier.shadow(16.dp)
    ) {
        items.forEachIndexed { index, pair ->
            val isSelected = selectedTab == index
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = pair.second,
                        contentDescription = pair.first,
                        tint = if (isSelected) CyberGreen else Color.Gray
                    )
                },
                label = {
                    Text(
                        text = pair.first,
                        color = if (isSelected) CyberGreen else Color.Gray,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                selected = isSelected,
                onClick = { onTabSelected(index) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = CyberGreen.copy(alpha = 0.1f)
                )
            )
        }
    }
}

@Composable
private fun ActivityDetailsDialog(
    activities: List<LoginActivity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = CyberGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Login Activity Logs")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (activities.isEmpty()) {
                    Text("No login activity recorded yet.", color = Color.Gray)
                } else {
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    activities.forEach { activity ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = activity.deviceName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = activity.deviceIp, color = CyberGreen, fontSize = 12.sp)
                                    Text(text = sdf.format(Date(activity.timestamp)), color = Color.Gray, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CyberGreen)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = DarkGray,
        titleContentColor = Color.White,
        textContentColor = Color.Gray
    )
}
