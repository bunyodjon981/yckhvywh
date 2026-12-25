package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ControlMode
import com.example.model.PermissionStatus
import com.example.ui.components.StepProgressHeader
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.modeAccentColor
import com.example.util.PermissionHelper

@Composable
fun PermissionsScreen(
    mode: ControlMode,
    permissions: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    val accent = modeAccentColor(mode)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-refresh permissions whenever returning from Android System Settings!
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.96f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .height(54.dp)
                        .testTag("permissions_next_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Text(
                        text = "Keyingisi",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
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
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("permissions_back_button")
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
                            text = mode.titleUz,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Kerakli ruxsatlarni yoqing",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item {
                StepProgressHeader(
                    currentStep = 1,
                    totalSteps = 2,
                    labelUz = "RUXSATLAR",
                    accentColor = accent,
                )
            }

            // Offline Privacy Banner
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SignalEmerald.copy(alpha = 0.1f))
                        .border(1.dp, SignalEmerald.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "100% oflayn va xavfsiz",
                            style = MaterialTheme.typography.titleSmall,
                            color = SignalEmerald,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Kamera tasvirlari internetsiz, faqat telefoningiz ichida qayta ishlanadi va hech qayerga yuborilmaydi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // 1. Camera permission
            item {
                PermissionCard(
                    titleUz = "Kamera ruxsati",
                    descriptionUz = "Old kamera orqali qoʻl, koʻz qorachigʻi va bosh harakatlarini real vaqtda koʻrish uchun zarur.",
                    icon = Icons.Rounded.PhotoCamera,
                    isGranted = permissions.cameraGranted,
                    accentColor = accent,
                    requiredLabel = "Majburiy",
                    onActionClick = {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    },
                    testTag = "perm_camera_card",
                )
            }

            // 2. Draw Over Other Apps (Overlay)
            item {
                PermissionCard(
                    titleUz = "Ekran ustidan chizish (4×6 oyna)",
                    descriptionUz = "Old kamera ostida 4×6 mini oyna, sichqoncha koʻrsatkichi va qoʻllarni istalgan ilova ustida koʻrsatish uchun.",
                    icon = Icons.Rounded.Layers,
                    isGranted = permissions.overlayGranted,
                    accentColor = accent,
                    requiredLabel = "Majburiy",
                    onActionClick = {
                        context.startActivity(PermissionHelper.overlaySettingsIntent(context))
                    },
                    testTag = "perm_overlay_card",
                )
            }

            // 3. Accessibility Service
            item {
                PermissionCard(
                    titleUz = "Maxsus imkoniyatlar (Accessibility)",
                    descriptionUz = "Ilovalarni ochish, bosish, skroll qilish, Orqaga va Bosh ekran amallarini bajarish uchun. Roʻyxatdan «Ishora» ni yoqing.",
                    icon = Icons.Rounded.AccessibilityNew,
                    isGranted = permissions.accessibilityEnabled,
                    accentColor = accent,
                    requiredLabel = "Majburiy",
                    onActionClick = {
                        context.startActivity(PermissionHelper.accessibilitySettingsIntent())
                    },
                    testTag = "perm_accessibility_card",
                )
            }

            // 4. Notifications (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PermissionCard(
                        titleUz = "Bildirishnomalar",
                        descriptionUz = "Boshqaruv ishlayotganini bildiruvchi va tez toʻxtatish tugmasini koʻrsatuvchi qator uchun.",
                        icon = Icons.Rounded.NotificationsActive,
                        isGranted = permissions.notificationGranted,
                        accentColor = accent,
                        requiredLabel = "Tavsiya etiladi",
                        onActionClick = {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        testTag = "perm_notification_card",
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    titleUz: String,
    descriptionUz: String,
    icon: ImageVector,
    isGranted: Boolean,
    accentColor: Color,
    requiredLabel: String,
    onActionClick: () -> Unit,
    testTag: String,
) {
    val stateColor = if (isGranted) SignalEmerald else AmberBeacon

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SlateSurface)
            .border(
                width = 1.dp,
                color = if (isGranted) SignalEmerald.copy(alpha = 0.45f) else HairlineBorder,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(enabled = !isGranted, onClick = onActionClick)
            .padding(16.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isGranted) SignalEmerald.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isGranted) SignalEmerald else accentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleUz,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = requiredLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = stateColor,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(stateColor.copy(alpha = 0.16f))
                    .border(1.dp, stateColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (isGranted) "Faol" else "Berish",
                    style = MaterialTheme.typography.labelMedium,
                    color = stateColor,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = descriptionUz,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}
