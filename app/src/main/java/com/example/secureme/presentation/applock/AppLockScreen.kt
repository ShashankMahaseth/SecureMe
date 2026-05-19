package com.example.secureme.presentation.applock

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.secureme.core.BiometricAuthenticator
import com.example.secureme.core.CulpritTracker
import com.example.secureme.domain.model.AppInfo
import com.example.secureme.presentation.components.PinIndicator
import com.example.secureme.presentation.components.PinKeypad
import com.example.secureme.ui.theme.*
import android.net.Uri
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockScreen(
    viewModel: AppLockViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateToResetPin: () -> Unit
) {
    val isAccessibilityEnabled by viewModel.isAccessibilityEnabled.collectAsState()
    val isUsageAccessEnabled by viewModel.isUsageAccessEnabled.collectAsState()
    val isOverlayEnabled by viewModel.isOverlayEnabled.collectAsState()
    val lockoutTimeRemaining by viewModel.lockoutTimeRemaining.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val culpritTracker = remember { CulpritTracker(context.applicationContext) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updatePermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    var showAuthDialog by remember { mutableStateOf<AuthRequest?>(null) }
    
    var showUsagePermissionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasUsageStatsPermission(context)) {
            showUsagePermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.captureSignal.collectLatest { userId ->
            culpritTracker.captureCulprit(lifecycleOwner, userId)
        }
    }

    if (showUsagePermissionDialog) {
        AlertDialog(
            onDismissRequest = { showUsagePermissionDialog = false },
            containerColor = CardBackground,
            title = {
                Text(
                    "Usage Access Required",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    "To detect when locked apps are opened and keep them secure, SecureMe needs Usage Access. Please grant this permission in the next screen.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUsagePermissionDialog = false
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                ) {
                    Text("Grant Permission", color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsagePermissionDialog = false }) {
                    Text("Not Now", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    LaunchedEffect(Unit) {
        viewModel.authRequest.collect { request ->
            showAuthDialog = request
        }
    }

    // Security Auth Dialog
    showAuthDialog?.let { request ->
        if (request is AuthRequest.SetupRequired) {
            AlertDialog(
                onDismissRequest = { showAuthDialog = null },
                containerColor = CardBackground,
                title = {
                    Text(
                        "Setup App Lock PIN",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        "To protect your apps, you need to create a dedicated App Lock PIN. This PIN is different from your main lock screen PIN. We will verify your phone number via SMS first.",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showAuthDialog = null
                            onNavigateToSetup()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                    ) {
                        Text("Set Up Now", color = DarkBackground, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAuthDialog = null }) {
                        Text("Not Now", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        } else {
            AppLockAuthDialog(
                request = request,
                onDismiss = { showAuthDialog = null },
                onSuccess = {
                    viewModel.onAuthSuccess()
                    showAuthDialog = null
                },
                verifyPin = { pin, onResult -> viewModel.verifyPin(pin, onResult) },
                lockoutTime = lockoutTimeRemaining,
                onNavigateToResetPin = onNavigateToResetPin
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Professional Header
        CenterAlignedTopAppBar(
            title = {
                Text(
                    "App Lock",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = DarkBackground
            )
        )

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = { Text("Search apps...", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyberGreen) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberGreen,
                unfocusedBorderColor = CardBackground,
                focusedContainerColor = CardBackground,
                unfocusedContainerColor = CardBackground,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )

        when (val state = uiState) {
            is AppLockUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyberGreen)
                }
            }
            is AppLockUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // sleel premium status card inside list
                    item {
                        TacticalEngineStatusCard(
                            isAccessibilityEnabled = isAccessibilityEnabled,
                            isUsageAccessEnabled = isUsageAccessEnabled,
                            isOverlayEnabled = isOverlayEnabled,
                            onSetupAccessibility = {
                                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            onSetupUsageAccess = {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            onSetupOverlay = {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    ).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        )
                    }

                    items(state.apps, key = { it.packageName }) { app ->
                        AppItem(
                            app = app,
                            onToggle = { viewModel.requestToggleLock(app) }
                        )
                    }
                }
            }
            is AppLockUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = Color.Red)
                }
            }
            else -> {}
        }
    }
}


@Composable
fun AppLockAuthDialog(
    request: AuthRequest,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    verifyPin: (String, (Boolean, String?) -> Unit) -> Unit,
    lockoutTime: Long,
    onNavigateToResetPin: () -> Unit
) {
    val context = LocalContext.current as FragmentActivity
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val biometricAuthenticator = remember { BiometricAuthenticator(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        title = {
            Text(
                if (request is AuthRequest.FullAuth) "App Lock Verification" else "App Unlock Verification",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (lockoutTime > 0) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "SYSTEM LOCKED",
                        color = Color.Red,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Try again in ${lockoutTime}s",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    val appName = when(request) {
                        is AuthRequest.FullAuth -> request.app.name
                        is AuthRequest.PinOnly -> request.app.name
                        else -> ""
                    }
                    
                    Text(
                        text = "Please enter your App Lock PIN to ${if (request is AuthRequest.FullAuth) "lock" else "unlock"} protection for:",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = appName,
                        color = CyberGreen,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PinIndicator(pinLength = pin.length, maxDigits = 4, isError = isError)

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    TextButton(
                        onClick = onNavigateToResetPin,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "Change PIN?",
                            color = CyberGreen,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    errorMessage?.let {
                        Text(
                            text = it,
                            color = Color.Red,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    PinKeypad(
                        onDigitClick = { digit ->
                            if (pin.length < 4) {
                                pin += digit
                                isError = false
                                errorMessage = null
                                if (pin.length == 4) {
                                    verifyPin(pin) { isValid, error ->
                                        if (isValid) {
                                            if (request is AuthRequest.FullAuth) {
                                                biometricAuthenticator.promptBiometric(
                                                    activity = context,
                                                    title = "Fingerprint Verification",
                                                    subtitle = "Scan your fingerprint to confirm",
                                                    onSuccess = { onSuccess() },
                                                    onError = { _, err -> 
                                                        isError = true
                                                        errorMessage = err.toString()
                                                        pin = ""
                                                    },
                                                    onFailed = { 
                                                        isError = true
                                                        errorMessage = "Biometric Match Failed"
                                                        pin = ""
                                                    }
                                                )
                                            } else {
                                                onSuccess()
                                            }
                                        } else {
                                            isError = true
                                            errorMessage = error
                                            pin = ""
                                        }
                                    }
                                }
                            }
                        },
                        onDeleteClick = { 
                            if (pin.isNotEmpty()) {
                                pin = pin.dropLast(1)
                                isError = false
                                errorMessage = null
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Red, fontWeight = FontWeight.Bold)
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun AppItem(
    app: AppInfo,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.DarkGray),
                contentAlignment = Alignment.Center
            ) {
                app.icon?.let {
                    Image(
                        bitmap = it.toBitmap().asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    maxLines = 1
                )
            }

            // Lock Toggle Switch
            Switch(
                checked = app.isLocked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = DarkBackground,
                    checkedTrackColor = CyberGreen,
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = CardBackground,
                    checkedBorderColor = CyberGreen,
                    uncheckedBorderColor = Color.Gray.copy(alpha = 0.3f)
                )
            )
        }
    }
}

fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    } else {
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

@Composable
fun TacticalEngineStatusCard(
    isAccessibilityEnabled: Boolean,
    isUsageAccessEnabled: Boolean,
    isOverlayEnabled: Boolean,
    onSetupAccessibility: () -> Unit,
    onSetupUsageAccess: () -> Unit,
    onSetupOverlay: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(
                    CyberGreen.copy(alpha = 0.4f),
                    Color.Transparent
                )
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header with cyber security active symbol
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isAccessibilityEnabled) CyberGreen else CyberOrange)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "TACTICAL PROTECTION STATUS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isAccessibilityEnabled) CyberGreen else CyberOrange,
                    letterSpacing = 1.5.sp
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = if (isAccessibilityEnabled) 
                    "Engine: HIGH ACCURACY (Accessibility active). Intercepting locked targets immediately."
                else 
                    "Engine: DEGRADED. Enable Accessibility Shield for zero-latency, real-time protection.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Status row 1: Accessibility
            PermissionStatusRow(
                title = "Accessibility Shield (Primary Engine)",
                statusText = if (isAccessibilityEnabled) "ACTIVE (SECURE)" else "DORMANT (TAP TO SETUP)",
                isEnabled = isAccessibilityEnabled,
                onClick = onSetupAccessibility
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Status row 2: Usage Stats
            PermissionStatusRow(
                title = "Usage Diagnostics (Fallback Engine)",
                statusText = if (isUsageAccessEnabled) "GRANTED" else "REQUIRED (TAP TO SETUP)",
                isEnabled = isUsageAccessEnabled,
                onClick = onSetupUsageAccess
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Status row 3: Draw Over Apps
            PermissionStatusRow(
                title = "System Intercept Overlay (Fallback Overlay)",
                statusText = if (isOverlayEnabled) "AUTHORIZED" else "REQUIRED (TAP TO SETUP)",
                isEnabled = isOverlayEnabled,
                onClick = onSetupOverlay
            )
        }
    }
}

@Composable
fun PermissionStatusRow(
    title: String,
    statusText: String,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isEnabled) CyberGreen else CyberOrange
            )
        }
        Icon(
            imageVector = if (isEnabled) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (isEnabled) CyberGreen else CyberOrange,
            modifier = Modifier.size(20.dp)
        )
    }
}
