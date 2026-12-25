package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.UserSettings
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OpticalViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(containerColor = ObsidianBg) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("settings_back_button")
                            .clip(CircleShape)
                            .background(SlateSurfaceHigh),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Orqaga",
                            tint = TextPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Sozlamalar",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Oson kalibrlash va oyna oʻlchamlari",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Smart Auto-Separation & Conflict Protection
            item {
                SettingsSectionCard(
                    titleUz = "Aqlli ajratish va himoya",
                    icon = Icons.Rounded.Shield,
                    accentColor = SignalEmerald,
                ) {
                    SettingToggleRow(
                        titleUz = "Yuz yaqinidagi qoʻlni filtrlash",
                        subtitleUz = "Yuz, iyak yoki koʻzoynakka tekkanda tasodifiy bosishni bloklaydi",
                        checked = settings.ignoreHandOverFace,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(ignoreHandOverFace = c) } },
                        accentColor = SignalEmerald,
                    )
                    SettingToggleRow(
                        titleUz = "Bosh qimirlaganda koʻzni qulflash",
                        subtitleUz = "Bosh burilsa koʻz kursori sakrab ketmaydi",
                        checked = settings.lockEyeDuringHeadMove,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(lockEyeDuringHeadMove = c) } },
                        accentColor = SignalEmerald,
                    )
                    SettingToggleRow(
                        titleUz = "Qoʻl koʻringanda boshni qulflash",
                        subtitleUz = "Bosh rejimida qoʻl koʻrinsa xato buyruq bajarilmaydi",
                        checked = settings.suppressHeadWhenHandVisible,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(suppressHeadWhenHandVisible = c) } },
                        accentColor = SignalEmerald,
                    )
                    SettingSliderRow(
                        titleUz = "Sakrashga qarshi qadam chegarasi",
                        valueLabel = "${(settings.antiJumpMaxStep * 100).toInt()}%",
                        value = settings.antiJumpMaxStep,
                        valueRange = 0.04f..0.18f,
                        onValueChange = { v -> onUpdateSettings { it.copy(antiJumpMaxStep = v) } },
                        accentColor = SignalEmerald,
                    )
                }
            }

            // General & Hand
            item {
                SettingsSectionCard(
                    titleUz = "Qoʻl va 4×6 oyna sozlamalari",
                    icon = Icons.Rounded.PanTool,
                    accentColor = ElectricCyan,
                ) {
                    SettingSliderRow(
                        titleUz = "Kursor sezgirligi",
                        valueLabel = String.format("%.2fx", settings.cursorSensitivity),
                        value = settings.cursorSensitivity,
                        valueRange = 0.8f..2.5f,
                        onValueChange = { v -> onUpdateSettings { it.copy(cursorSensitivity = v) } },
                        accentColor = ElectricCyan,
                    )
                    SettingSliderRow(
                        titleUz = "Harakat silliqligi",
                        valueLabel = "${(settings.smoothingFactor * 100).toInt()}%",
                        value = settings.smoothingFactor,
                        valueRange = 0.10f..0.60f,
                        onValueChange = { v -> onUpdateSettings { it.copy(smoothingFactor = v) } },
                        accentColor = ElectricCyan,
                    )
                    SettingSliderRow(
                        titleUz = "4×6 kamera oynasi hajmi",
                        valueLabel = "${(settings.previewScale * 100).toInt()}%",
                        value = settings.previewScale,
                        valueRange = 0.80f..1.45f,
                        onValueChange = { v -> onUpdateSettings { it.copy(previewScale = v) } },
                        accentColor = ElectricCyan,
                    )
                    SettingSliderRow(
                        titleUz = "Sichqoncha oʻlchami",
                        valueLabel = "${settings.cursorSizeDp.toInt()} dp",
                        value = settings.cursorSizeDp,
                        valueRange = 18f..42f,
                        onValueChange = { v -> onUpdateSettings { it.copy(cursorSizeDp = v) } },
                        accentColor = ElectricCyan,
                    )
                    SettingToggleRow(
                        titleUz = "Ekranda qoʻllarni koʻrsatish",
                        subtitleUz = "1 yoki 2 qoʻl skeleti butun ekranda koʻrinadi",
                        checked = settings.showHandsOnScreen,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showHandsOnScreen = c) } },
                        accentColor = ElectricCyan,
                    )
                    SettingToggleRow(
                        titleUz = "Tebranish (Vibratsiya)",
                        subtitleUz = "Ishora bajarilganda yengil signal beradi",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(hapticFeedback = c) } },
                        accentColor = ElectricCyan,
                    )
                    SettingToggleRow(
                        titleUz = "«Tayyor» bosilganda avtomatik chiqish",
                        subtitleUz = "Bosh ekran ochilib, masofadan boshqarish boshlanadi",
                        checked = settings.autoMinimizeOnReady,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(autoMinimizeOnReady = c) } },
                        accentColor = ElectricCyan,
                    )
                }
            }

            // Eye gaze calibration
            item {
                SettingsSectionCard(
                    titleUz = "Koʻz nigohi va yumish",
                    icon = Icons.Rounded.Visibility,
                    accentColor = OpticalViolet,
                ) {
                    SettingSliderRow(
                        titleUz = "Yumib ochish sezgirligi",
                        valueLabel = "${(settings.blinkSensitivity * 100).toInt()}%",
                        value = settings.blinkSensitivity,
                        valueRange = 0.32f..0.72f,
                        onValueChange = { v -> onUpdateSettings { it.copy(blinkSensitivity = v) } },
                        accentColor = OpticalViolet,
                    )
                    SettingSliderRow(
                        titleUz = "2x yumish vaqt oraligʻi",
                        valueLabel = "${settings.doubleBlinkWindowMs} ms",
                        value = settings.doubleBlinkWindowMs.toFloat(),
                        valueRange = 350f..900f,
                        onValueChange = { v -> onUpdateSettings { it.copy(doubleBlinkWindowMs = v.toInt()) } },
                        accentColor = OpticalViolet,
                    )
                    SettingSliderRow(
                        titleUz = "Nigoh gorizontal kuchi (X)",
                        valueLabel = String.format("%.1fx", settings.eyeGainX),
                        value = settings.eyeGainX,
                        valueRange = 1.4f..4.5f,
                        onValueChange = { v -> onUpdateSettings { it.copy(eyeGainX = v) } },
                        accentColor = OpticalViolet,
                    )
                    SettingSliderRow(
                        titleUz = "Nigoh vertikal kuchi (Y)",
                        valueLabel = String.format("%.1fx", settings.eyeGainY),
                        value = settings.eyeGainY,
                        valueRange = 1.4f..4.5f,
                        onValueChange = { v -> onUpdateSettings { it.copy(eyeGainY = v) } },
                        accentColor = OpticalViolet,
                    )
                }
            }

            // Head pose calibration
            item {
                SettingsSectionCard(
                    titleUz = "Bosh ishoralari",
                    icon = Icons.Rounded.Face,
                    accentColor = SignalEmerald,
                ) {
                    SettingSliderRow(
                        titleUz = "Sokin zona (Dead Zone)",
                        valueLabel = "${settings.headDeadZoneDeg.toInt()}°",
                        value = settings.headDeadZoneDeg,
                        valueRange = 3f..16f,
                        onValueChange = { v -> onUpdateSettings { it.copy(headDeadZoneDeg = v) } },
                        accentColor = SignalEmerald,
                    )
                    SettingSliderRow(
                        titleUz = "Burish burchagi (Back / Recents)",
                        valueLabel = "${settings.headTurnTriggerDeg.toInt()}°",
                        value = settings.headTurnTriggerDeg,
                        valueRange = 14f..38f,
                        onValueChange = { v -> onUpdateSettings { it.copy(headTurnTriggerDeg = v) } },
                        accentColor = SignalEmerald,
                    )
                }
            }

            // Offline guarantee card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SignalEmerald.copy(alpha = 0.08f))
                        .border(1.dp, SignalEmerald.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ishora toʻliq oflayn MediaPipe neyron modellari bilan ishlaydi. Internet ruxsati ham talab qilinmaydi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            // Reset button
            item {
                OutlinedButton(
                    onClick = onResetDefaults,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reset_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Standart holatga qaytarish",
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    titleUz: String,
    icon: ImageVector,
    accentColor: Color,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SlateSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = titleUz,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        content()
    }
}
