package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OfflineBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(SignalEmerald.copy(alpha = 0.14f))
            .border(1.dp, SignalEmerald.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(SignalEmerald),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "100% OFFLINE",
            style = MaterialTheme.typography.labelSmall,
            color = SignalEmerald,
        )
    }
}

@Composable
fun StepProgressHeader(
    currentStep: Int,
    totalSteps: Int,
    labelUz: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = labelUz,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
            )
            Text(
                text = "$currentStep / $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (step in 1..totalSteps) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (step <= currentStep) accentColor else HairlineBorder,
                        ),
                )
            }
        }
    }
}

@Composable
fun ModeBannerImage(
    resId: Int,
    contentDescription: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianBg),
    ) {
        AsyncImage(
            model = resId,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.72f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    1.dp,
                    accentColor.copy(alpha = 0.35f),
                    RoundedCornerShape(20.dp),
                ),
        )
    }
}

@Composable
fun GestureSymbolBadge(
    symbolKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (symbolKey) {
            "point", "dual_pointer" -> Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "pinch" -> Canvas(modifier = Modifier.size(28.dp)) {
                val c = accentColor
                drawCircle(color = c.copy(alpha = 0.25f), radius = size.minDimension * 0.42f)
                drawLine(c, Offset(4f, size.height - 6f), Offset(size.width * 0.5f, size.height * 0.32f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width - 4f, size.height - 6f), Offset(size.width * 0.5f, size.height * 0.32f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 5f, center = Offset(size.width * 0.5f, size.height * 0.32f))
            }
            "peace", "swipe_both" -> Icon(
                imageVector = Icons.Rounded.Swipe,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "fist" -> Canvas(modifier = Modifier.size(26.dp)) {
                drawCircle(
                    color = accentColor,
                    radius = size.minDimension * 0.34f,
                    style = Stroke(width = 5f),
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.16f,
                )
            }
            "palm", "two_palms", "clap" -> Icon(
                imageVector = Icons.Rounded.FrontHand,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "three", "thumb" -> Icon(
                imageVector = Icons.Rounded.BackHand,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "zoom" -> Icon(
                imageVector = Icons.Rounded.ZoomOutMap,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "eye_gaze", "blink_1", "wink_l", "wink_r" -> Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            "blink_2", "long_blink" -> Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
            else -> Icon(
                imageVector = Icons.Rounded.Face,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
fun SettingSliderRow(
    titleUz: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = titleUz,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = HairlineBorder,
            ),
        )
    }
}

@Composable
fun SettingToggleRow(
    titleUz: String,
    subtitleUz: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SlateSurfaceHigh.copy(alpha = 0.65f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleUz,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleUz,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SlateSurface,
                uncheckedBorderColor = HairlineBorder,
            ),
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            },
        )
    }
}
