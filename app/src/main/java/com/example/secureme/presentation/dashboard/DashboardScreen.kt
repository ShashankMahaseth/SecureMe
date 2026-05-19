package com.example.secureme.presentation.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.domain.model.User
import com.example.secureme.presentation.components.SecurityVerificationDialog
import com.example.secureme.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToProfile: () -> Unit,
    onNavigateToChangePin: () -> Unit,
    onNavigateToAppLock: () -> Unit
) {
    val user by viewModel.user.collectAsState()
    val activities by viewModel.activities.collectAsState()
    val isTrackingEnabled by viewModel.isTrackingEnabled.collectAsState(initial = false)
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val context = LocalContext.current
    
    var showGpsDialog by remember { mutableStateOf(false) }
    var showAllActivities by remember { mutableStateOf(false) }
    var showSecurityVerifyDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        
        if (fineLocationGranted || coarseLocationGranted) {
            viewModel.toggleTracking()
        }
    }

    // Professional GPS Activation Dialog
    if (showGpsDialog) {
        AlertDialog(
            onDismissRequest = { showGpsDialog = false },
            icon = { 
                Icon(
                    imageVector = Icons.Default.GpsFixed, 
                    contentDescription = null, 
                    tint = CyberGreen,
                    modifier = Modifier.size(32.dp)
                ) 
            },
            title = {
                Text(
                    text = "Enable Device Tracking?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = "Enabling location tracking will help you locate your device if it goes missing or is stolen. This is a secure and helpful feature to keep your device safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            },
            containerColor = CardBackground,
            shape = RoundedCornerShape(28.dp),
            confirmButton = {
                Button(
                    onClick = {
                        showGpsDialog = false
                        val permissions = mutableListOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        
                        val hasFineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val hasCoarseLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        
                        if (hasFineLocation || hasCoarseLocation) {
                            viewModel.toggleTracking()
                        } else {
                            permissionLauncher.launch(permissions.toTypedArray())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "Enable Tracking", 
                        color = DarkBackground, 
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGpsDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Cancel", 
                        color = Color.Gray,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }

    if (showSecurityVerifyDialog) {
        SecurityVerificationDialog(
            title = "Security Verification",
            subtitle = "Enter your security PIN to modify device tracking status.",
            userId = viewModel.getUserId(),
            verifyPin = { pin -> viewModel.verifyPin(pin) },
            onSuccess = {
                showSecurityVerifyDialog = false
                if (!isTrackingEnabled) {
                    showGpsDialog = true
                } else {
                    viewModel.toggleTracking()
                }
            },
            onDismiss = {
                showSecurityVerifyDialog = false
            }
        )
    }

    if (user == null) {
        com.example.secureme.presentation.components.DashboardSkeleton()
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
            ) {
                item {
                    HeaderSection(user, onNavigateToProfile)
                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    SecurityStatusCard(user, isTrackingEnabled)
                    Spacer(modifier = Modifier.height(24.dp))
                }

                item {
                    Text(
                        text = "Security Controls",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ActionCard(
                                modifier = Modifier.weight(1f),
                                title = "Device Tracking",
                                subtitle = if (isTrackingEnabled) "Tracking is On" else "Tracking is Off",
                                icon = Icons.Default.GpsFixed,
                                color = CyberGreen,
                                isEnabled = isTrackingEnabled,
                                onToggle = {
                                    showSecurityVerifyDialog = true
                                }
                            )
                            ActionCard(
                                modifier = Modifier.weight(1f),
                                title = "Lock Apps",
                                subtitle = "Protect your apps",
                                icon = Icons.Default.Lock,
                                color = LightPurple,
                                onAction = onNavigateToAppLock
                            )
                        }
                        ActionCard(
                            modifier = Modifier.fillMaxWidth(),
                            title = "Update PIN",
                            subtitle = "Change your security PIN",
                            icon = Icons.Default.Password,
                            color = CyberBlue,
                            onAction = onNavigateToChangePin
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        if (activities.size > 3) {
                            TextButton(onClick = { showAllActivities = !showAllActivities }) {
                                Text(
                                    text = if (showAllActivities) "Show Less" else "View All",
                                    color = CyberGreen,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (activities.isEmpty()) {
                    item {
                        EmptyActivityView()
                    }
                } else {
                    val displayActivities = if (showAllActivities) activities else activities.take(3)
                    items(displayActivities) { activity ->
                        ActivityItem(activity)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderSection(user: User?, onProfileClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Welcome back,",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
            Text(
                text = user?.name ?: "Authorized User",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        IconButton(
            onClick = onProfileClick,
            modifier = Modifier
                .size(48.dp)
                .background(CardBackground, CircleShape)
        ) {
            if (user?.profileImg?.isNotEmpty() == true) {
                AsyncImage(
                    model = user.profileImg,
                    contentDescription = "Profile",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = CyberGreen
                )
            }
        }
    }
}

@Composable
private fun SecurityStatusCard(user: User?, isTrackingEnabled: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(24.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(CyberGreen.copy(alpha = 0.5f), Color.Transparent)))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(CyberGreen.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTrackingEnabled) Icons.Default.GpsFixed else Icons.Default.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = CyberGreen
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isTrackingEnabled) "Tracking Active" else "Device Secured",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isTrackingEnabled) "Your device location is being securely tracked" else "Your device and apps are securely protected",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Status Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    icon = Icons.Default.Fingerprint,
                    text = "Fingerprint Ready",
                    color = CyberGreen
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                VerticalDivider(
                    modifier = Modifier.height(16.dp),
                    color = Color.Gray.copy(alpha = 0.3f)
                )
                
                Spacer(modifier = Modifier.width(12.dp))

                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                val lastLoginTime = user?.lastLogin?.let { sdf.format(it) } ?: "Now"
                StatusBadge(
                    icon = Icons.Default.History,
                    text = "Last Log: $lastLoginTime",
                    color = LightPurple
                )
            }
        }
    }
}

@Composable
private fun ActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    isEnabled: Boolean = false,
    onToggle: (() -> Unit)? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = onAction != null) { onAction?.invoke() },
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(color.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                if (onToggle != null) {
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = color,
                            checkedTrackColor = color.copy(alpha = 0.3f),
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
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
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun ActivityItem(activity: LoginActivity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(LightPurple.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Devices,
                contentDescription = null,
                tint = LightPurple,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.deviceName,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = activity.deviceIp,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        val timeStr = activity.timestamp?.let { sdf.format(it) } ?: "Just now"
        Text(
            text = timeStr,
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
    }
}

@Composable
private fun EmptyActivityView() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = Color.Gray.copy(alpha = 0.3f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No recent activity found",
            color = Color.Gray,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
