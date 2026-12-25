package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ControlMode
import com.example.model.GestureGroup
import com.example.model.GestureGuideItem
import com.example.model.GestureGuides
import com.example.model.PermissionStatus
import com.example.model.UserSettings
import com.example.ui.components.GestureSymbolBadge
import com.example.ui.components.ModeBannerImage
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.StepProgressHeader
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.modeAccentColor
import kotlinx.coroutines.launch

@Composable
fun GuideScreen(
    mode: ControlMode,
    permissions: PermissionStatus,
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onBack: () -> Unit,
    onGoToPermissions: () -> Unit,
    onReadyLaunch: () -> Boolean,
) {
    val accent = modeAccentColor(mode)
    var selectedHandTab by remember { mutableIntStateOf(0) } // 0=All, 1=One Hand, 2=Two Hands
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val guideItems = remember(mode, selectedHandTab) {
        when (mode) {
            ControlMode.AUTO -> GestureGuides.itemsForMode(ControlMode.AUTO)
            ControlMode.HAND -> when (selectedHandTab) {
                1 -> GestureGuides.oneHandItems
                2 -> GestureGuides.twoHandItems
                else -> GestureGuides.oneHandItems + GestureGuides.twoHandItems
            }
            ControlMode.EYE -> GestureGuides.eyeItems
            ControlMode.HEAD -> GestureGuides.headItems
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.96f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!permissions.allCoreGranted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberBeacon.copy(alpha = 0.14f))
                            .clickable(onClick = onGoToPermissions)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberBeacon,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Boshlashdan oldin ruxsatlarni yoqing (bu yerni bosing)",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberBeacon,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = {
                        val started = onReadyLaunch()
                        if (!started) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Iltimos, avval Kamera, Oyna va Accessibility ruxsatlarini yoqing.",
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .height(54.dp)
                        .testTag("guide_ready_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tayyor — Boshlash",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("guide_back_button")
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
                            text = "${mode.titleUz} — Qoʻllanma",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "«Tayyor» bosilgach 4×6 kamera oynasi ochiladi",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item {
                StepProgressHeader(
                    currentStep = 2,
                    totalSteps = 2,
                    labelUz = "TOʻLIQ MAʼLUMOT",
                    accentColor = accent,
                )
            }

            item {
                ModeBannerImage(
                    resId = mode.bannerRes,
                    contentDescription = mode.titleUz,
                    accentColor = accent,
                )
            }

            // Key instruction callout tailored per mode
            item {
                val highlightText = when (mode) {
                    ControlMode.AUTO -> "Ilova Qoʻl, Koʻz va Boshni bir vaqtda taniydi va bir-biridan avtomatik ajratadi! Qoʻl koʻrinsa — faqat qoʻl ishlaydi; bosh qimirlasa — koʻz qulflanadi; yuzga qoʻl tegsa — xato bosmaydi."
                    ControlMode.HAND -> "«Tayyor» ni bosganingizda ilovadan avtomatik chiqib, old kamera ostida 4×6 oyna ochiladi. Yuzingizga tegib qolgan qoʻl xato deb filtrlanadi — toʻgʻri va aniq ishlaydi!"
                    ControlMode.EYE -> "Muhim: Boshni emas, faqat KOʻZLARINGIZNI harakatlantiring! Bosh qimirlasa koʻz kursori avtomatik qulflanadi, qoʻl koʻrinsa yumib ochish bloklanadi — xatosiz ishlaydi!"
                    ControlMode.HEAD -> "Boshingizni yengil chap/oʻng yoki yuqori/pastga burib sichqonchani yuriting. Qoʻlingiz kameraga kirib qolsa, bosh kursori avtomatik himoyalanadi."
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = highlightText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
            }

            // Hand mode 1-hand vs 2-hand filter tabs
            if (mode == ControlMode.HAND) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SlateSurface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf(
                            "Barchasi",
                            "Bir qoʻl (${GestureGuides.oneHandItems.size})",
                            "Ikkala qoʻl (${GestureGuides.twoHandItems.size})",
                        )
                        tabs.forEachIndexed { index, title ->
                            val selected = selectedHandTab == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) accent else Color.Transparent)
                                    .clickable { selectedHandTab = index }
                                    .padding(vertical = 10.dp)
                                    .testTag("hand_filter_tab_$index"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ObsidianBg else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Group cards
            items(guideItems, key = { it.id }) { item ->
                GestureGuideCard(
                    item = item,
                    accentColor = if (item.group == GestureGroup.TWO_HANDS) Color(0xFF10E5A0) else accent,
                )
            }

            // Quick easy inline calibration card
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SlateSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tez va oson sozlash",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }

                    when (mode) {
                        ControlMode.AUTO -> {
                            SettingToggleRow(
                                titleUz = "Yuz yaqinidagi qoʻlni filtrlash",
                                subtitleUz = "Yuz yoki koʻzoynakka tegish ishora deb qabul qilinmaydi",
                                checked = settings.ignoreHandOverFace,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(ignoreHandOverFace = c) } },
                                accentColor = accent,
                            )
                            SettingToggleRow(
                                titleUz = "Bosh qimirlaganda koʻzni qulflash",
                                subtitleUz = "Bosh burilganda koʻz kursori sakrab ketmaydi",
                                checked = settings.lockEyeDuringHeadMove,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(lockEyeDuringHeadMove = c) } },
                                accentColor = accent,
                            )
                            SettingSliderRow(
                                titleUz = "Yumib ochish sezgirligi",
                                valueLabel = "${(settings.blinkSensitivity * 100).toInt()}%",
                                value = settings.blinkSensitivity,
                                valueRange = 0.32f..0.70f,
                                onValueChange = { v -> onUpdateSettings { it.copy(blinkSensitivity = v) } },
                                accentColor = accent,
                            )
                        }
                        ControlMode.HAND -> {
                            SettingSliderRow(
                                titleUz = "Qoʻl sezgirligi",
                                valueLabel = String.format("%.1fx", settings.cursorSensitivity),
                                value = settings.cursorSensitivity,
                                valueRange = 0.8f..2.4f,
                                onValueChange = { v -> onUpdateSettings { it.copy(cursorSensitivity = v) } },
                                accentColor = accent,
                            )
                            SettingToggleRow(
                                titleUz = "Yuz yaqinidagi qoʻlni filtrlash",
                                subtitleUz = "Yuzga tekkanda xato bosilishini toʻxtatadi",
                                checked = settings.ignoreHandOverFace,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(ignoreHandOverFace = c) } },
                                accentColor = accent,
                            )
                            SettingToggleRow(
                                titleUz = "Ekranda qoʻllarni koʻrsatish",
                                subtitleUz = "Bir yoki ikkala qoʻl ishorasi jonli chiziladi",
                                checked = settings.showHandsOnScreen,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(showHandsOnScreen = c) } },
                                accentColor = accent,
                            )
                        }
                        ControlMode.EYE -> {
                            SettingToggleRow(
                                titleUz = "Bosh qimirlaganda koʻzni qulflash",
                                subtitleUz = "Faqat koʻz harakatiga aniq ergashadi",
                                checked = settings.lockEyeDuringHeadMove,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(lockEyeDuringHeadMove = c) } },
                                accentColor = accent,
                            )
                            SettingSliderRow(
                                titleUz = "Yumib ochish sezgirligi",
                                valueLabel = "${(settings.blinkSensitivity * 100).toInt()}%",
                                value = settings.blinkSensitivity,
                                valueRange = 0.32f..0.70f,
                                onValueChange = { v -> onUpdateSettings { it.copy(blinkSensitivity = v) } },
                                accentColor = accent,
                            )
                            SettingSliderRow(
                                titleUz = "Koʻz nigohi tezligi",
                                valueLabel = String.format("%.1fx", settings.eyeGainX),
                                value = settings.eyeGainX,
                                valueRange = 1.5f..4.2f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(eyeGainX = v, eyeGainY = v * 1.08f) }
                                },
                                accentColor = accent,
                            )
                        }
                        ControlMode.HEAD -> {
                            SettingToggleRow(
                                titleUz = "Qoʻl koʻringanda boshni qulflash",
                                subtitleUz = "Qoʻl kirib qolsa xato burilish boʻlmaydi",
                                checked = settings.suppressHeadWhenHandVisible,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(suppressHeadWhenHandVisible = c) } },
                                accentColor = accent,
                            )
                            SettingSliderRow(
                                titleUz = "Sichqoncha tezligi",
                                valueLabel = String.format("%.1fx", settings.cursorSensitivity),
                                value = settings.cursorSensitivity,
                                valueRange = 0.8f..2.4f,
                                onValueChange = { v -> onUpdateSettings { it.copy(cursorSensitivity = v) } },
                                accentColor = accent,
                            )
                            SettingSliderRow(
                                titleUz = "Burilish burchagi (Back/Recents)",
                                valueLabel = "${settings.headTurnTriggerDeg.toInt()}°",
                                value = settings.headTurnTriggerDeg,
                                valueRange = 14f..36f,
                                onValueChange = { v -> onUpdateSettings { it.copy(headTurnTriggerDeg = v) } },
                                accentColor = accent,
                            )
                        }
                    }

                    SettingToggleRow(
                        titleUz = "«Tayyor» bosilganda ilovadan chiqish",
                        subtitleUz = "4×6 oyna ochilib, darhol Bosh ekranga oʻtadi",
                        checked = settings.autoMinimizeOnReady,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(autoMinimizeOnReady = c) } },
                        accentColor = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureGuideCard(
    item: GestureGuideItem,
    accentColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GestureSymbolBadge(
            symbolKey = item.symbolKey,
            accentColor = accentColor,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.titleUz,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = item.badgeUz,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.gestureUz,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary.copy(alpha = 0.88f),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "→ ${item.resultUz}",
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
            )
        }
    }
}
