package com.example.purritify.ui.screens.device

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.purritify.ui.components.rememberSuccessToast
import kotlinx.coroutines.launch

@Composable
fun DevicesBottomSheet(
    onDismiss: () -> Unit,
    onDeviceSelected: (String) -> Unit,
    onAddBluetoothDevice: () -> Unit,
    viewModel: DeviceViewModel = viewModel()
) {
    val devices by viewModel.devices.collectAsState()
    val currentDevice by viewModel.currentDevice.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scope = rememberCoroutineScope()
    val showToast = rememberSuccessToast("Device switched")

    LaunchedEffect(Unit) {
        viewModel.scanForDevices()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(bottom = 24.dp)
    ) {
        // Handle
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(Color.Gray, RoundedCornerShape(2.dp))
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Connect",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )

        currentDevice?.let { active ->

            DeviceItem(
                device = active,
                isSelected = true,
                onClick = {} // no action on already connected
            )
        }

        Divider(
            color = Color.DarkGray,
            thickness = 1.dp,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        val maxListHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.5f)

        // Scrollable section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
            ) {
                items(devices.filter { it.id != currentDevice?.id }) { device ->
                    DeviceItem(
                        device = device,
                        isSelected = false,
                        onClick = {
                            scope.launch {
                                viewModel.connectToDevice(device.id)
                                onDeviceSelected(device.id)
                                showToast()
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Add Bluetooth devices button (always visible)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAddBluetoothDevice() }
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Bluetooth,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "Add Bluetooth devices",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
    }
}

@Composable
fun DeviceItem(
    device: DeviceViewModel.AudioDevice,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (isSelected) Color(0xFF1DB954) else Color(0xFF333333),
                    RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (device.type) {
                    DeviceViewModel.DeviceType.PHONE -> Icons.Default.Smartphone
                    DeviceViewModel.DeviceType.BLUETOOTH -> Icons.Default.Bluetooth
                    DeviceViewModel.DeviceType.SPEAKER -> Icons.Default.Speaker
                    DeviceViewModel.DeviceType.CAST -> Icons.Default.Cast
                },
                contentDescription = null,
                tint = if (isSelected) Color.Black else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = device.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )

        Spacer(modifier = Modifier.weight(1f))

        if (isSelected) {
            Text(
                text = "Connected",
                fontSize = 14.sp,
                color = Color(0xFF1DB954)
            )
        }
    }
}
