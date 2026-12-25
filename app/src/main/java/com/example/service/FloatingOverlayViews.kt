package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import com.example.model.ActiveInputSource
import com.example.model.ControlMode
import com.example.model.TrackedHandData
import com.example.model.TrackingTelemetry
import com.example.model.UserSettings
import kotlin.math.cos
import kotlin.math.sin

private val HAND_CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,
    0 to 5, 5 to 6, 6 to 7, 7 to 8,
    5 to 9, 9 to 10, 10 to 11, 11 to 12,
    9 to 13, 13 to 14, 14 to 15, 15 to 16,
    13 to 17, 17 to 18, 18 to 19, 19 to 20,
    0 to 17,
)

private fun sourceAccentColor(source: ActiveInputSource, fallbackMode: ControlMode): Int = when (source) {
    ActiveInputSource.HAND -> Color.parseColor("#00D4FF")
    ActiveInputSource.EYE -> Color.parseColor("#7C5CFF")
    ActiveInputSource.HEAD -> Color.parseColor("#10E5A0")
    ActiveInputSource.NONE -> when (fallbackMode) {
        ControlMode.HAND -> Color.parseColor("#00D4FF")
        ControlMode.EYE -> Color.parseColor("#7C5CFF")
        ControlMode.HEAD -> Color.parseColor("#10E5A0")
        ControlMode.AUTO -> Color.parseColor("#10E5A0")
    }
}

/**
 * Full-screen transparent click-through overlay rendering:
 * 1) Source-color-coded glowing mouse cursor (Cyan=Hand, Violet=Eye, Emerald=Head)
 * 2) Click/blink ripple + hold progress ring
 * 3) Live 1-hand / 2-hand skeleton (skipping face-overlapping noise hands in amber dashed)
 * 4) Brief action chip ("Bosildi", "Orqaga") & conflict guard status pill
 */
class FloatingCursorOverlayView(context: Context) : View(context) {

    private var telemetry: TrackingTelemetry = TrackingTelemetry()
    private var settings: UserSettings = UserSettings()

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    fun updateState(newTelemetry: TrackingTelemetry, newSettings: UserSettings) {
        telemetry = newTelemetry
        settings = newSettings
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!telemetry.isRunning) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val activeSource = telemetry.lockedSource
        val accentColor = sourceAccentColor(activeSource, telemetry.activeMode)

        // 1. Draw valid clean hands (skip overlapping face false-positives!)
        if (settings.showHandsOnScreen && telemetry.trackedHands.isNotEmpty() &&
            (telemetry.activeMode == ControlMode.HAND || (telemetry.activeMode == ControlMode.AUTO && activeSource == ActiveInputSource.HAND))
        ) {
            drawHandsOnScreen(canvas, telemetry.trackedHands, w, h, accentColor)
        }

        // 2. Cursor coordinates & size
        val cx = telemetry.cursorX.coerceIn(0.02f, 0.98f) * w
        val cy = telemetry.cursorY.coerceIn(0.02f, 0.98f) * h
        val baseRadius = dp(settings.cursorSizeDp * 0.48f)

        val now = SystemClock.uptimeMillis()
        val pulseElapsed = now - telemetry.clickPulseTimestampMs
        if (pulseElapsed in 0..420L) {
            val t = pulseElapsed / 420f
            ringPaint.color = Color.argb(((1f - t) * 230).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            ringPaint.strokeWidth = dp(4f * (1f - t) + 1.5f)
            canvas.drawCircle(cx, cy, baseRadius * (1.2f + t * 2.4f), ringPaint)
            postInvalidateOnAnimation()
        }

        fillPaint.color = Color.argb(if (telemetry.isPaused) 45 else 75, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawCircle(cx, cy, baseRadius * 1.45f, fillPaint)

        if (telemetry.holdProgress > 0.03f) {
            val arcRect = RectF(
                cx - baseRadius * 1.85f,
                cy - baseRadius * 1.85f,
                cx + baseRadius * 1.85f,
                cy + baseRadius * 1.85f,
            )
            ringPaint.color = Color.parseColor("#FFB547")
            ringPaint.strokeWidth = dp(4f)
            canvas.drawArc(arcRect, -90f, telemetry.holdProgress * 360f, false, ringPaint)
        }

        val ringColor = when {
            telemetry.isPaused -> Color.parseColor("#8FA3BD")
            telemetry.conflictGuardActive -> Color.parseColor("#FFB547")
            else -> accentColor
        }
        fillPaint.color = Color.argb(235, 11, 16, 24)
        canvas.drawCircle(cx, cy, baseRadius * 0.92f, fillPaint)

        ringPaint.color = ringColor
        ringPaint.strokeWidth = dp(2.8f)
        canvas.drawCircle(cx, cy, baseRadius * 0.92f, ringPaint)

        fillPaint.color = if (telemetry.isPaused || telemetry.conflictGuardActive) Color.parseColor("#FFB547") else Color.WHITE
        canvas.drawCircle(cx, cy, baseRadius * 0.34f, fillPaint)

        // Arrow tip for Eye / Head precision feel
        if (activeSource == ActiveInputSource.EYE || activeSource == ActiveInputSource.HEAD) {
            val arrowPath = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + baseRadius * 0.95f, cy + baseRadius * 1.25f)
                lineTo(cx + baseRadius * 0.35f, cy + baseRadius * 1.25f)
                lineTo(cx + baseRadius * 0.05f, cy + baseRadius * 1.65f)
                close()
            }
            fillPaint.color = Color.argb(215, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            canvas.drawPath(arrowPath, fillPaint)
            ringPaint.color = Color.WHITE
            ringPaint.strokeWidth = dp(1.2f)
            canvas.drawPath(arrowPath, ringPaint)
        }

        // Source micro badge beside cursor in AUTO mode so user always sees who owns control
        if (telemetry.activeMode == ControlMode.AUTO && activeSource != ActiveInputSource.NONE) {
            val tag = activeSource.badgeUz
            textPaint.textSize = dp(9f)
            textPaint.alpha = 235
            val tw = textPaint.measureText(tag)
            val px = dp(6f)
            val py = dp(3f)
            val rx = (cx + baseRadius * 1.3f).coerceAtMost(w - tw - px * 2 - dp(8f))
            val ry = (cy - baseRadius * 0.9f).coerceAtLeast(dp(12f))
            val rect = RectF(rx, ry, rx + tw + px * 2, ry + dp(10f) + py * 2)
            fillPaint.color = Color.argb(220, 11, 16, 24)
            canvas.drawRoundRect(rect, dp(7f), dp(7f), fillPaint)
            ringPaint.color = accentColor
            ringPaint.strokeWidth = dp(1.2f)
            canvas.drawRoundRect(rect, dp(7f), dp(7f), ringPaint)
            val baseline = ry + rect.height() * 0.5f - (textPaint.descent() + textPaint.ascent()) * 0.5f
            canvas.drawText(tag, rx + px, baseline, textPaint)
        }

        // Action feedback chip ("Bosildi", "Orqaga", etc.)
        val actionAge = now - telemetry.lastActionTimestampMs
        if (actionAge in 0..1350L && telemetry.lastAction.labelUz.isNotEmpty()) {
            val alpha = if (actionAge > 1000L) ((1350L - actionAge) / 350f) else 1f
            val label = telemetry.lastAction.labelUz
            textPaint.textSize = dp(13f)
            textPaint.alpha = (alpha * 255).toInt()
            val textW = textPaint.measureText(label)
            val padH = dp(12f)
            val padV = dp(7f)
            val chipW = textW + padH * 2
            val chipH = dp(16f) + padV * 2

            val chipX = (cx - chipW * 0.5f).coerceIn(dp(12f), w - chipW - dp(12f))
            val chipY = if (cy > h * 0.2f) cy - baseRadius * 2.2f - chipH else cy + baseRadius * 2.2f
            val rect = RectF(chipX, chipY, chipX + chipW, chipY + chipH)

            fillPaint.color = Color.argb((alpha * 225).toInt(), 11, 16, 24)
            canvas.drawRoundRect(rect, dp(14f), dp(14f), fillPaint)
            ringPaint.color = Color.argb((alpha * 220).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            ringPaint.strokeWidth = dp(1.6f)
            canvas.drawRoundRect(rect, dp(14f), dp(14f), ringPaint)

            val baseline = chipY + chipH * 0.5f - (textPaint.descent() + textPaint.ascent()) * 0.5f
            canvas.drawText(label, chipX + padH, baseline, textPaint)
            postInvalidateOnAnimation()
        }
    }

    private fun drawHandsOnScreen(
        canvas: Canvas,
        hands: List<TrackedHandData>,
        w: Float,
        h: Float,
        primaryColor: Int,
    ) {
        val secondaryColor = Color.parseColor("#10E5A0")
        hands.filter { !it.isOverlappingFace }.forEachIndexed { idx, hand ->
            val color = if (idx == 0) primaryColor else secondaryColor
            val pts = hand.landmarks
            if (pts.size < 21) return@forEachIndexed

            linePaint.color = Color.argb(125, Color.red(color), Color.green(color), Color.blue(color))
            linePaint.strokeWidth = dp(2.4f)
            HAND_CONNECTIONS.forEach { (a, b) ->
                canvas.drawLine(pts[a].x * w, pts[a].y * h, pts[b].x * w, pts[b].y * h, linePaint)
            }

            val tips = setOf(4, 8, 12, 16, 20)
            pts.forEachIndexed { i, p ->
                val isTip = i in tips
                fillPaint.color = Color.argb(if (isTip) 210 else 130, Color.red(color), Color.green(color), Color.blue(color))
                canvas.drawCircle(p.x * w, p.y * h, dp(if (isTip) 5.5f else 2.8f), fillPaint)
                if (isTip) {
                    fillPaint.color = Color.argb(230, 255, 255, 255)
                    canvas.drawCircle(p.x * w, p.y * h, dp(2.2f), fillPaint)
                }
            }
        }
    }
}

/**
 * Transparent live landmark canvas overlaid inside the 4x6 floating camera preview.
 * Draws SIMULTANEOUS face protection box + eye irises + head axes + hand skeletons
 * so the user can visually see that Hand, Eye, and Head are clearly distinguished!
 */
class MiniCameraLandmarkOverlay(context: Context) : View(context) {

    private var telemetry: TrackingTelemetry = TrackingTelemetry()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        color = Color.WHITE
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    fun updateTelemetry(newTelemetry: TrackingTelemetry) {
        telemetry = newTelemetry
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val m = telemetry.eyeHead
        val hasOverlap = telemetry.trackedHands.any { it.isOverlappingFace }

        // 1. Always draw subtle Face Guard Bounding Box when face detected
        if (m.faceDetected && m.faceBox != null) {
            val box = m.faceBox
            val rect = RectF(box.left * w, box.top * h, box.right * w, box.bottom * h)
            dashedPaint.strokeWidth = dp(if (hasOverlap) 1.6f else 1.0f)
            dashedPaint.color = when {
                hasOverlap -> Color.parseColor("#FFB547")
                telemetry.lockedSource == ActiveInputSource.HEAD -> Color.parseColor("#10E5A0")
                telemetry.lockedSource == ActiveInputSource.EYE -> Color.parseColor("#7C5CFF")
                else -> Color.argb(100, 143, 163, 189)
            }
            canvas.drawRoundRect(rect, dp(8f), dp(8f), dashedPaint)
        }

        // 2. Always draw eye iris reticle when face is detected
        if (m.faceDetected) {
            drawEyeReticle(canvas, w, h, active = telemetry.lockedSource == ActiveInputSource.EYE)
        }

        // 3. Draw Head orientation indicator when Head active or in HEAD mode
        if (m.faceDetected && (telemetry.activeMode == ControlMode.HEAD || telemetry.lockedSource == ActiveInputSource.HEAD)) {
            drawHeadAxes(canvas, w, h)
        }

        // 4. Always draw detected hands (Cyan=clean active, Amber=filtered face overlap!)
        if (telemetry.trackedHands.isNotEmpty()) {
            drawHandSkeletons(canvas, w, h)
        }

        // 5. Conflict guard micro label near bottom bar
        if (telemetry.conflictGuardActive) {
            textPaint.textSize = dp(8f)
            textPaint.color = Color.parseColor("#FFB547")
            canvas.drawText("HIMOYA FAOL", dp(6f), h - dp(35f), textPaint)
        }
    }

    private fun drawHandSkeletons(canvas: Canvas, w: Float, h: Float) {
        telemetry.trackedHands.forEachIndexed { idx, hand ->
            val pts = hand.landmarks
            if (pts.size < 21) return@forEachIndexed
            val color = when {
                hand.isOverlappingFace -> Color.parseColor("#FFB547") // Filtered amber!
                idx == 0 -> Color.parseColor("#00D4FF")
                else -> Color.parseColor("#10E5A0")
            }
            linePaint.color = if (hand.isOverlappingFace) {
                Color.argb(140, 255, 181, 71)
            } else {
                color
            }
            linePaint.strokeWidth = dp(if (hand.isOverlappingFace) 1.2f else 1.8f)
            HAND_CONNECTIONS.forEach { (a, b) ->
                canvas.drawLine(pts[a].x * w, pts[a].y * h, pts[b].x * w, pts[b].y * h, linePaint)
            }
            pts.forEachIndexed { i, p ->
                val isTip = i == 4 || i == 8 || i == 12 || i == 16 || i == 20
                dotPaint.color = if (isTip && !hand.isOverlappingFace) Color.WHITE else color
                canvas.drawCircle(p.x * w, p.y * h, dp(if (isTip) 2.5f else 1.5f), dotPaint)
            }
        }
    }

    private fun drawEyeReticle(canvas: Canvas, w: Float, h: Float, active: Boolean) {
        val m = telemetry.eyeHead
        val alpha = if (active) 255 else 110
        val violet = Color.argb(alpha, 124, 92, 255)
        val cyan = Color.argb(alpha, 0, 212, 255)
        val lx = m.leftIrisX * w
        val ly = m.leftIrisY * h
        val rx = m.rightIrisX * w
        val ry = m.rightIrisY * h

        linePaint.strokeWidth = dp(if (active) 1.5f else 1.0f)
        linePaint.color = if (m.leftBlinkScore > 0.45f) Color.parseColor("#FFB547") else cyan
        canvas.drawCircle(lx, ly, dp(5.5f), linePaint)
        dotPaint.color = Color.argb(alpha, 255, 255, 255)
        canvas.drawCircle(lx, ly, dp(1.6f), dotPaint)

        linePaint.color = if (m.rightBlinkScore > 0.45f) Color.parseColor("#FFB547") else cyan
        canvas.drawCircle(rx, ry, dp(5.5f), linePaint)
        canvas.drawCircle(rx, ry, dp(1.6f), dotPaint)

        if (active) {
            val gx = m.gazeX * w
            val gy = m.gazeY * h
            linePaint.color = violet
            linePaint.strokeWidth = dp(1.4f)
            canvas.drawCircle(gx, gy, dp(4.5f), linePaint)
            dotPaint.color = violet
            canvas.drawCircle(gx, gy, dp(2f), dotPaint)
        }
    }

    private fun drawHeadAxes(canvas: Canvas, w: Float, h: Float) {
        val m = telemetry.eyeHead
        val emerald = Color.parseColor("#10E5A0")
        val cx = w * 0.5f
        val cy = h * 0.46f
        val r = minOf(w, h) * 0.25f

        linePaint.color = Color.argb(150, 16, 229, 160)
        linePaint.strokeWidth = dp(1.3f)
        canvas.drawCircle(cx, cy, r, linePaint)

        val dx = (m.headYawDeg / 35f).coerceIn(-1f, 1f) * r
        val dy = (m.headPitchDeg / 35f).coerceIn(-1f, 1f) * r
        linePaint.color = Color.parseColor("#00D4FF")
        linePaint.strokeWidth = dp(2.2f)
        canvas.drawLine(cx, cy, cx + dx, cy + dy, linePaint)
        dotPaint.color = emerald
        canvas.drawCircle(cx + dx, cy + dy, dp(3.2f), dotPaint)

        val rad = Math.toRadians(m.headRollDeg.toDouble())
        val tx = (cos(rad) * r).toFloat()
        val ty = (sin(rad) * r).toFloat()
        linePaint.color = Color.parseColor("#FFB547")
        linePaint.strokeWidth = dp(1.4f)
        canvas.drawLine(cx - tx, cy - ty, cx + tx, cy + ty, linePaint)
    }
}

/**
 * Sleek 4x6 portrait-ratio floating camera preview HUD positioned below the front camera notch.
 */
@SuppressLint("ViewConstructor")
class FloatingPreviewContainer(
    context: Context,
    val previewView: PreviewView,
    val landmarkOverlay: MiniCameraLandmarkOverlay,
    private val onPauseToggle: () -> Unit,
    private val onCalibrate: () -> Unit,
    private val onOpenApp: () -> Unit,
    private val onStop: () -> Unit,
) : FrameLayout(context) {

    private val statusLabel: TextView
    private val modeDot: View
    private val pauseButton: TextView

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    init {
        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#E60B1018"))
            cornerRadius = dp(16f).toFloat()
            setStroke(dp(1.5f), Color.parseColor("#10E5A0"))
        }
        background = bg
        clipToOutline = true
        elevation = dp(12f).toFloat()

        previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
        previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        addView(previewView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        addView(landmarkOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6f), dp(4f), dp(6f), dp(4f))
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 11, 16, 24))
                cornerRadius = dp(10f).toFloat()
            }
        }
        modeDot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#10E5A0"))
            }
        }
        topBar.addView(modeDot, LinearLayout.LayoutParams(dp(7f), dp(7f)).apply { rightMargin = dp(4f) })

        statusLabel = TextView(context).apply {
            text = "AVTO"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            maxLines = 1
        }
        topBar.addView(statusLabel)
        addView(
            topBar,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                topMargin = dp(5f)
            },
        )

        val bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(3f), dp(3f), dp(3f), dp(3f))
            background = GradientDrawable().apply {
                setColor(Color.argb(200, 11, 16, 24))
            }
        }

        pauseButton = makeActionChip("⏸", "#00D4FF") { onPauseToggle() }
        val calibrateBtn = makeActionChip("◎", "#7C5CFF") { onCalibrate() }
        val openBtn = makeActionChip("↗", "#10E5A0") { onOpenApp() }
        val closeBtn = makeActionChip("×", "#FF5C72") { onStop() }

        bottomBar.addView(pauseButton, LinearLayout.LayoutParams(0, dp(26f), 1f))
        bottomBar.addView(calibrateBtn, LinearLayout.LayoutParams(0, dp(26f), 1f))
        bottomBar.addView(openBtn, LinearLayout.LayoutParams(0, dp(26f), 1f))
        bottomBar.addView(closeBtn, LinearLayout.LayoutParams(0, dp(26f), 1f))

        addView(
            bottomBar,
            LayoutParams(LayoutParams.MATCH_PARENT, dp(30f), Gravity.BOTTOM),
        )
    }

    private fun makeActionChip(symbol: String, colorHex: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = symbol
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(colorHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            isClickable = true
            isFocusable = true
            contentDescription = when (symbol) {
                "⏸", "▶" -> "Pauza yoki davom ettirish"
                "◎" -> "Markazni sozlash"
                "↗" -> "Ishora ilovasini ochish"
                else -> "Toʻxtatish"
            }
            setOnClickListener { onClick() }
        }
    }

    fun updateTelemetry(telemetry: TrackingTelemetry) {
        val activeColor = sourceAccentColor(telemetry.lockedSource, telemetry.activeMode)
        val borderColor = when {
            telemetry.isPaused || telemetry.conflictGuardActive -> Color.parseColor("#FFB547")
            else -> activeColor
        }
        (background as? GradientDrawable)?.setStroke(dp(1.5f), borderColor)
        (modeDot.background as? GradientDrawable)?.setColor(borderColor)

        statusLabel.text = when {
            telemetry.isPaused -> "PAUZA"
            telemetry.conflictGuardActive -> "HIMOYA"
            telemetry.lockedSource == ActiveInputSource.HAND ->
                "QOʻL ${telemetry.trackedHands.count { !it.isOverlappingFace }} • ${telemetry.fps}"
            telemetry.lockedSource == ActiveInputSource.EYE ->
                "KOʻZ • ${telemetry.fps}FPS"
            telemetry.lockedSource == ActiveInputSource.HEAD ->
                "BOSH • ${telemetry.fps}FPS"
            else -> "${telemetry.activeMode.shortTitleUz.uppercase()} • ${telemetry.fps}"
        }
        pauseButton.text = if (telemetry.isPaused) "▶" else "⏸"
        landmarkOverlay.updateTelemetry(telemetry)
    }
}
