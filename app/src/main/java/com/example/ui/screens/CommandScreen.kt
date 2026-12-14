package com.example.ui.screens

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.CommandAiState
import com.example.ui.CorePilotViewModel
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingBar
import com.example.ui.components.CockpitSectionHeader
import com.example.ui.components.TelemetryPill
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandScreen(
    viewModel: CorePilotViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val commandPrompt by viewModel.commandPrompt.collectAsStateWithLifecycle()
    val commandAiState by viewModel.commandAiState.collectAsStateWithLifecycle()
    val windowBrightness by viewModel.windowBrightness.collectAsStateWithLifecycle()

    val quickPrompts = remember {
        listOf(
            "Turn on flashlight",
            "Open Wi-Fi panel",
            "Set media volume to 40%",
            "Draft SMS to Mom I'm on my way",
            "YouTube Kotlin Coroutines guide",
            "Voltage divider 5V to 3.3V"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Telemetry Banner
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.cockpit_banner_1797222485114),
                            contentDescription = "CorePilot engineering cockpit artwork",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x550B0F17),
                                            Color(0xEE0B0F17)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = telemetry.deviceName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${telemetry.androidVersion} • ${telemetry.hardwareArch}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.refreshTelemetry() },
                                    modifier = Modifier
                                        .testTag("refresh_telemetry_button")
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh device telemetry",
                                        tint = Color.White
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TelemetryPill(
                                    label = if (telemetry.isCharging) "CHG" else "BAT",
                                    value = "${telemetry.batteryPercent}% • ${
                                        String.format(Locale.US, "%.1f", telemetry.batteryTempC)
                                    }°C",
                                    accentColor = if (telemetry.batteryPercent > 20) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                TelemetryPill(
                                    label = "RAM",
                                    value = "${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB",
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                TelemetryPill(
                                    label = "DISK",
                                    value = "${
                                        String.format(Locale.US, "%.1f", telemetry.storageFreeGb)
                                    } GB free",
                                    accentColor = MaterialTheme.colorScheme.secondary
                                )
                                TelemetryPill(
                                    label = "NET",
                                    value = telemetry.networkTransport,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Gemini Natural-Language Command Bar
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gemini Command Router",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commandPrompt,
                                onValueChange = viewModel::updateCommandPrompt,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("command_prompt_input"),
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.command_prompt_hint),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = { viewModel.runGeminiCommand(context) }
                                )
                            )
                            FilledIconButton(
                                onClick = { viewModel.runGeminiCommand(context) },
                                enabled = commandPrompt.isNotBlank() && commandAiState !is CommandAiState.Loading,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("send_command_button"),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Execute Gemini command"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPrompts.forEachIndexed { idx, prompt ->
                                AssistChip(
                                    onClick = { viewModel.runGeminiCommand(context, prompt) },
                                    label = { Text(prompt) },
                                    modifier = Modifier.testTag("quick_command_chip_$idx")
                                )
                            }
                        }

                        AnimatedVisibility(visible = commandAiState !is CommandAiState.Idle) {
                            when (val state = commandAiState) {
                                CommandAiState.Idle -> Unit
                                CommandAiState.Loading -> AiLoadingBar("Routing command via Gemini…")
                                is CommandAiState.Error -> AiErrorCard(state.message)
                                is CommandAiState.Executed -> {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = state.actionType.name.replace('_', ' '),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = state.summary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Hardware Quick Controls Grid
            item {
                CockpitSectionHeader(
                    title = "Hardware & System Controls",
                    subtitle = "Direct Android 11 controls & Settings panels"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HardwareControlTile(
                            title = if (telemetry.isTorchOn) "Flashlight ON" else "Flashlight OFF",
                            subtitle = if (telemetry.hasTorch) "Camera2 Torch" else "No Flash Unit",
                            icon = if (telemetry.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            active = telemetry.isTorchOn,
                            accent = MaterialTheme.colorScheme.secondary,
                            testTag = "tile_flashlight",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.toggleTorch() }
                        )
                        HardwareControlTile(
                            title = "Wi-Fi Panel",
                            subtitle = telemetry.networkTransport,
                            icon = Icons.Rounded.Wifi,
                            active = telemetry.networkTransport == "Wi-Fi",
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "tile_wifi",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openWifiPanel(context) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val btStatus = when (telemetry.isBluetoothEnabled) {
                            true -> "Enabled"
                            false -> "Off"
                            null -> "Open Settings"
                        }
                        HardwareControlTile(
                            title = "Bluetooth",
                            subtitle = btStatus,
                            icon = Icons.Rounded.Bluetooth,
                            active = telemetry.isBluetoothEnabled == true,
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "tile_bluetooth",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openBluetoothSettings(context) }
                        )
                        HardwareControlTile(
                            title = "Internet / Data",
                            subtitle = "Connectivity Sheet",
                            icon = Icons.Rounded.SignalCellularAlt,
                            active = telemetry.networkTransport == "Mobile Data",
                            accent = MaterialTheme.colorScheme.tertiary,
                            testTag = "tile_internet",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openInternetPanel(context) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HardwareControlTile(
                            title = "Display",
                            subtitle = "Brightness & Timeout",
                            icon = Icons.Rounded.Brightness6,
                            active = false,
                            accent = MaterialTheme.colorScheme.secondary,
                            testTag = "tile_display",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openDisplaySettings(context) }
                        )
                        HardwareControlTile(
                            title = "Battery",
                            subtitle = "${telemetry.batteryPercent}% Power",
                            icon = Icons.Rounded.BatteryChargingFull,
                            active = telemetry.isCharging,
                            accent = MaterialTheme.colorScheme.tertiary,
                            testTag = "tile_battery",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openBatterySettings(context) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HardwareControlTile(
                            title = "Volume Panel",
                            subtitle = "System Streams",
                            icon = Icons.Rounded.Tune,
                            active = false,
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "tile_volume_panel",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openVolumePanel(context) }
                        )
                        HardwareControlTile(
                            title = "Developer Opts",
                            subtitle = "ADB & Debugging",
                            icon = Icons.Rounded.DeveloperMode,
                            active = false,
                            accent = MaterialTheme.colorScheme.secondary,
                            testTag = "tile_developer_options",
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openDeveloperOptions(context) }
                        )
                    }
                }
            }

            // 4. Audio & Window Brightness Fine Tuning
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Audio & Cockpit Brightness",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Media Volume Slider
                        var mediaSlider by remember(telemetry.mediaVolumePercent) {
                            mutableFloatStateOf(telemetry.mediaVolumePercent.toFloat())
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Media Volume", style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "${mediaSlider.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = mediaSlider,
                                onValueChange = {
                                    mediaSlider = it
                                    viewModel.setMediaVolume(it.roundToInt())
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.testTag("media_volume_slider")
                            )
                        }

                        // Ring Volume Slider
                        var ringSlider by remember(telemetry.ringVolumePercent) {
                            mutableFloatStateOf(telemetry.ringVolumePercent.toFloat())
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Ring Volume", style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "${ringSlider.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Slider(
                                value = ringSlider,
                                onValueChange = {
                                    ringSlider = it
                                    viewModel.setRingVolume(it.roundToInt())
                                },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("ring_volume_slider")
                            )
                        }

                        // Ringer Mode Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = telemetry.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                                onClick = { viewModel.setRingerMode(context, AudioManager.RINGER_MODE_NORMAL) },
                                label = { Text("Ring") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ringer_normal_chip")
                            )
                            FilterChip(
                                selected = telemetry.ringerMode == AudioManager.RINGER_MODE_VIBRATE,
                                onClick = { viewModel.setRingerMode(context, AudioManager.RINGER_MODE_VIBRATE) },
                                label = { Text("Vibrate") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ringer_vibrate_chip")
                            )
                            FilterChip(
                                selected = telemetry.ringerMode == AudioManager.RINGER_MODE_SILENT,
                                onClick = { viewModel.setRingerMode(context, AudioManager.RINGER_MODE_SILENT) },
                                label = { Text("Silent") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ringer_silent_chip")
                            )
                        }

                        // Cockpit Screen Brightness Override
                        Column {
                            val displayPct = if (windowBrightness < 0f) "Auto" else "${(windowBrightness * 100).roundToInt()}%"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Brightness6,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("App Brightness", style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = displayPct,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Slider(
                                value = if (windowBrightness < 0f) 0.65f else windowBrightness,
                                onValueChange = { viewModel.updateWindowBrightness(it.coerceIn(0.08f, 1f)) },
                                valueRange = 0.08f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.tertiary,
                                    activeTrackColor = MaterialTheme.colorScheme.tertiary
                                ),
                                modifier = Modifier.testTag("app_brightness_slider")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareControlTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = if (active) 0.25f else 0.12f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
