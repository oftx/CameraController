package github.oftx.cameracontroller.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import github.oftx.cameracontroller.data.dto.DeviceDto
import github.oftx.cameracontroller.data.dto.PhotoDto
import github.oftx.cameracontroller.data.remote.ConnectionStatus
import github.oftx.cameracontroller.util.TimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onNavigateToSettings: () -> Unit,
    onPhotoClick: (PhotoDto) -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.selectedDevice?.name ?: "Camera Controller") },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Photo Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = uiState.latestPhoto != null) {
                        uiState.latestPhoto?.let { onPhotoClick(it) }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (uiState.latestPhoto != null) {
                    AsyncImage(
                        model = uiState.latestPhoto?.url,
                        contentDescription = "Latest Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    if (uiState.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        Text(uiState.photoLoadingMessage, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Photo Info
            Text(
                text = "Photo Time: ${TimeFormatter.formatInstant(uiState.latestPhoto?.timestamp)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Status Labels
            StatusLabel(
                status = uiState.wsStatus,
                message = uiState.broadcastMessage
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Device Selector
            DeviceSelector(
                devices = uiState.devices,
                selectedDevice = uiState.selectedDevice,
                onDeviceSelected = { viewModel.selectDevice(it) }
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Refresh Button
            Button(
                onClick = { viewModel.refreshPhoto() },
                enabled = uiState.selectedDevice != null
            ) {
                Text("Refresh Photo")
            }
        }
    }
}

@Composable
fun StatusLabel(status: ConnectionStatus, message: String) {
    val statusColor = when (status) {
        ConnectionStatus.CONNECTED -> Color(0xFF4CAF50)
        ConnectionStatus.CONNECTING -> Color(0xFFFFC107)
        ConnectionStatus.DISCONNECTED -> Color(0xFFF44336)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(statusColor, shape = MaterialTheme.shapes.small)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Status: ${status.name}",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Broadcast: $message",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSelector(
    devices: List<DeviceDto>,
    selectedDevice: DeviceDto?,
    onDeviceSelected: (DeviceDto) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedDevice?.name ?: "Select a device",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            devices.forEach { device ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val onlineColor = if (device.isOnline) Color(0xFF4CAF50) else Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(onlineColor, shape = MaterialTheme.shapes.extraSmall)
                            )
                            Text(device.name)
                        }
                    },
                    onClick = {
                        onDeviceSelected(device)
                        expanded = false
                    }
                )
            }
        }
    }
}