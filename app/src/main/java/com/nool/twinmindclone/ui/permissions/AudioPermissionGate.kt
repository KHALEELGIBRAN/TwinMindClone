package com.nool.twinmindclone.ui.permissions

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun AudioPermissionGate(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    // Permission granted state
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Microphone / audio input availability
    val hasInputDevice by remember {
        mutableStateOf(hasAudioInputDevice(context))
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    // 🚀 Ask permission once when we come here and don't have it
    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    when {
        !hasInputDevice -> {
            // No microphone / no input device
            NoAudioDeviceScreen()
        }

        !hasPermission -> {
            // Permission denied
            AudioPermissionRationale(
                onRetry = {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                }
            )
        }

        else -> {
            // ✅ Everything OK → show the real app
            content()
        }
    }
}

private fun hasAudioInputDevice(context: android.content.Context): Boolean {
    val audioManager = context.getSystemService(AudioManager::class.java) ?: return false
    val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
    return inputs.any { device ->
        when (device.type) {
            AudioDeviceInfo.TYPE_BUILTIN_MIC,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> false
        }
    }
}

@Composable
private fun AudioPermissionRationale(
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Microphone permission needed",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "TwinMind needs access to your microphone to record and transcribe your meetings.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(24.dp))

        Button(onClick = onRetry) {
            Text("Allow Microphone")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(onClick = onOpenSettings) {
            Text("Open App Settings")
        }
    }
}

@Composable
private fun NoAudioDeviceScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "No audio input found",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your device doesn’t seem to have a working microphone or audio input. " +
                    "Please connect a headset or check your hardware.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
