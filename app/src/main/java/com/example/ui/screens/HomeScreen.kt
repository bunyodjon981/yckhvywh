package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ControlMode
import com.example.model.PermissionStatus
import com.example.model.TrackingTelemetry
import com.example.ui.components.ModeBannerImage
import com.example.ui.components.OfflineBadge
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OpticalViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.modeAccentColor

@Composable
fun HomeScreen(
    telemetry: TrackingTelemetry,
    permissions: PermissionStatus,
    onSelectMode: (ControlMode) -> Unit,
    onStopActive: () -> Unit,
    onCalibrate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1724),
                        ObsidianBg,
                        Color(0xFF080C12),
                    ),
                ),
            ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ishora",
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            OfflineBadge()
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Telefonga tegmasdan aqlli boshqaruv",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .testTag("open_settings_button")
                            .clip(CircleShape)
                            .background(SlateSurfaceHigh),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Sozlamalar",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Active live control banner (if tracking is running in background)
            item {
                AnimatedVisibility(
                    visible = telemetry.isRunning,
                    enter = fadeIn() + slideInVertically(),
                ) {
                    ActiveControlBanner(
                        telemetry = telemetry,
                        onCalibrate = onCalibrate,
                        onStop = onStopActive,
                    )
                }
            }

            // Quick permission readiness strip
            item {
                PermissionReadinessStrip(
                    status = permissions,
                    onClick = onOpenPermissions,
                )
            }

            // Smart Auto-Separation Hero Card
            item {
                AutoSmartCard(
                    isActive = telemetry.isRunning && telemetry.activeMode == ControlMode.AUTO,
                    onClick = { onSelectMode(ControlMode.AUTO) },
                    onToggle = { enabled ->
                        if (enabled) onSelectMode(ControlMode.AUTO) else onStopActive()
                    },
                )
            }

            // Section title
            item {
                Text(
                    text = "Yoki alohida rejimni tanlang",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // Mode 1: Hand Gestures
            item {
                ModeSelectionCard(
                    mode = ControlMode.HAND,
                    icon = Icons.Rounded.PanTool,
                    chips = listOf("1 & 2 qoʻl", "4×6 oyna", "Zoom / Skroll"),
                    isActive = telemetry.isRunning && telemetry.activeMode == ControlMode.HAND,
                    onClick = { onSelectMode(ControlMode.HAND) },
                    onToggle = { enabled ->
                        if (enabled) onSelectMode(ControlMode.HAND) else onStopActive()
                    },
                    testTag = "mode_card_hand",
                )
            }

            // Mode 2: Eye Gaze Control
            item {
                ModeSelectionCard(
                    mode = ControlMode.EYE,
                    icon = Icons.Rounded.Visibility,
                    chips = listOf("Faqat koʻz nigohi", "1x = Ochish", "2x = Orqaga"),
                    isActive = telemetry.isRunning && telemetry.activeMode == ControlMode.EYE,
                    onClick = { onSelectMode(ControlMode.EYE) },
                    onToggle = { enabled ->
                        if (enabled) onSelectMode(ControlMode.EYE) else onStopActive()
                    },
                    testTag = "mode_card_eye",
                )
            }

            // Mode 3: Head Gesture Control
            item {
                ModeSelectionCard(
                    mode = ControlMode.HEAD,
                    icon = Icons.Rounded.Face,
                    chips = listOf("Irgʻash = Bosish", "Burish = Back", "Egish = Home"),
                    isActive = telemetry.isRunning && telemetry.activeMode == ControlMode.HEAD,
                    onClick = { onSelectMode(ControlMode.HEAD) },
                    onToggle = { enabled ->
                        if (enabled) onSelectMode(ControlMode.HEAD) else onStopActive()
                    },
                    testTag = "mode_card_head",
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ActiveControlBanner(
    telemetry: TrackingTelemetry,
    onCalibrate: () -> Unit,
    onStop: () -> Unit,
) {
    val accent = modeAccentColor(telemetry.activeMode)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SlateSurface)
            .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isPaused) AmberBeacon else accent),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (telemetry.isPaused) {
                        "${telemetry.activeMode.titleUz} • PAUZA"
                    } else {
                        "${telemetry.activeMode.titleUz} FAOL"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                )
            }
            Text(
                text = "${telemetry.fps} FPS",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = telemetry.activePoseLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
        )
        if (telemetry.conflictGuardActive && telemetry.conflictGuardLabelUz.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = AmberBeacon,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = telemetry.conflictGuardLabelUz,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberBeacon,
                )
            }
        }
        telemetry.statusErrorUz?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = CoralStop,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onCalibrate,
                modifier = Modifier
                    .weight(1f)
                    .testTag("active_calibrate_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Markazlash")
            }
            Button(
                onClick = onStop,
                modifier = Modifier
                    .weight(1f)
                    .testTag("active_stop_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralStop,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Toʻxtatish")
            }
        }
    }
}

@Composable
private fun AutoSmartCard(
    isActive: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E2933),
                        Color(0xFF191D38),
                        Color(0xFF0E2924),
                    ),
                ),
            )
            .border(
                width = if (isActive) 2.dp else 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(ElectricCyan, OpticalViolet, SignalEmerald),
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("mode_card_auto"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SignalEmerald.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(25.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Aqlli ajratish",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SignalEmerald.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "TAVSIYA",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalEmerald,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Qoʻl, koʻz va boshni bir-biridan oʻzi ajratadi — xato bosmaydi",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = isActive,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("mode_card_auto_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = SignalEmerald,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SlateSurfaceHigh,
                    uncheckedBorderColor = HairlineBorder,
                ),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SourceMiniPill("1. Qoʻl", ElectricCyan, Modifier.weight(1f))
            SourceMiniPill("2. Bosh", SignalEmerald, Modifier.weight(1f))
            SourceMiniPill("3. Koʻz", OpticalViolet, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SourceMiniPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBg.copy(alpha = 0.55f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun PermissionReadinessStrip(
    status: PermissionStatus,
    onClick: () -> Unit,
) {
    val allReady = status.allCoreGranted
    val borderColor = if (allReady) SignalEmerald.copy(alpha = 0.4f) else AmberBeacon.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("permissions_status_strip"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (allReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (allReady) SignalEmerald else AmberBeacon,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (allReady) "Barcha ruxsatlar tayyor" else "Ruxsatlarni yoqish kerak",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Ruxsatlar oynasini ochish",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PermissionChip("Kamera", Icons.Rounded.PhotoCamera, status.cameraGranted, Modifier.weight(1f))
            PermissionChip("Oyna", Icons.Rounded.Layers, status.overlayGranted, Modifier.weight(1f))
            PermissionChip("Boshqaruv", Icons.Rounded.AccessibilityNew, status.accessibilityEnabled, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PermissionChip(
    label: String,
    icon: ImageVector,
    granted: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = if (granted) SignalEmerald else AmberBeacon
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun ModeSelectionCard(
    mode: ControlMode,
    icon: ImageVector,
    chips: List<String>,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    testTag: String,
) {
    val accent = modeAccentColor(mode)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SlateSurface)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) accent else HairlineBorder,
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
    ) {
        Box {
            ModeBannerImage(
                resId = mode.bannerRes,
                contentDescription = mode.titleUz,
                accentColor = accent,
            )
            // Mode icon pill top-left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBg.copy(alpha = 0.82f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isActive) "FAOL" else mode.shortTitleUz.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.titleUz,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = mode.subtitleUz,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = isActive,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("${testTag}_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SlateSurfaceHigh,
                    uncheckedBorderColor = HairlineBorder,
                ),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { text ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateSurfaceHigh)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
