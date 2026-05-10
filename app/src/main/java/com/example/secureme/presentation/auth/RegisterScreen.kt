package com.example.secureme.presentation.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel = hiltViewModel(),
    onNavigateToCreatePin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedDobMillis by remember { mutableStateOf<Long?>(null) }
    var selectedGender by remember { mutableStateOf("") }
    
    var showDatePicker by remember { mutableStateOf(false) }
    var expandedGenderMenu by remember { mutableStateOf(false) }
    
    val genders = listOf("Male", "Female", "Transgender")
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val uiState by viewModel.uiState.collectAsState()
    val currentUser = remember { FirebaseAuth.getInstance().currentUser }

    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collect { event ->
            when (event) {
                RegisterNavigation.ToCreatePin -> onNavigateToCreatePin()
            }
        }
    }

    if (showDatePicker) {
        val (maxDateMillis, maxYear) = remember {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.YEAR, -18)
            Pair(calendar.timeInMillis, calendar.get(Calendar.YEAR))
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDobMillis ?: maxDateMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= maxDateMillis
                }
                override fun isSelectableYear(year: Int): Boolean {
                    return year <= maxYear
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDobMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                    viewModel.clearError()
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Complete Registration",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Phone Number (Read-only)
        OutlinedTextField(
            value = currentUser?.phoneNumber ?: "",
            onValueChange = { },
            label = { Text("Phone Number") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            enabled = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { 
                name = it
                viewModel.clearError()
            },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Date of Birth Field
        OutlinedTextField(
            value = selectedDobMillis?.let { dateFormatter.format(Date(it)) } ?: "",
            onValueChange = { },
            label = { Text("Date of Birth") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Select DOB")
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Gender Selection
        ExposedDropdownMenuBox(
            expanded = expandedGenderMenu,
            onExpandedChange = { expandedGenderMenu = !expandedGenderMenu },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedGender,
                onValueChange = {},
                readOnly = true,
                label = { Text("Gender") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGenderMenu) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expandedGenderMenu,
                onDismissRequest = { expandedGenderMenu = false }
            ) {
                genders.forEach { gender ->
                    DropdownMenuItem(
                        text = { Text(gender) },
                        onClick = {
                            selectedGender = gender
                            expandedGenderMenu = false
                            viewModel.clearError()
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }

        if (uiState is RegisterUiState.Error) {
            Text(
                text = (uiState as RegisterUiState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Start).padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { viewModel.register(name, selectedDobMillis ?: 0L, selectedGender) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = uiState !is RegisterUiState.Loading
        ) {
            if (uiState is RegisterUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Continue", fontSize = 16.sp)
            }
        }
    }
}
