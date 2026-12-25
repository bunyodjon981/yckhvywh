package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.model.ActiveGestureAction

class IshoraAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No window content reading required — strictly gesture dispatch for user privacy
    }

    override fun onInterrupt() {
        // Gracefully handle system interruption
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun getScreenBounds(): Pair<Int, Int> {
        val wm = getSystemService(WindowManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    fun dispatchAction(
        action: ActiveGestureAction,
        normX: Float,
        normY: Float,
        hapticEnabled: Boolean,
    ): Boolean {
        val (w, h) = getScreenBounds()
        val px = (normX.coerceIn(0.02f, 0.98f) * w)
        val py = (normY.coerceIn(0.02f, 0.98f) * h)

        val result = when (action) {
            ActiveGestureAction.CLICK -> tapAt(px, py)
            ActiveGestureAction.LONG_PRESS -> longPressAt(px, py)
            ActiveGestureAction.SCROLL_UP -> scrollVertical(up = true, w = w, h = h)
            ActiveGestureAction.SCROLL_DOWN -> scrollVertical(up = false, w = w, h = h)
            ActiveGestureAction.SWIPE_LEFT -> swipeHorizontal(toRight = false, w = w, h = h)
            ActiveGestureAction.SWIPE_RIGHT -> swipeHorizontal(toRight = true, w = w, h = h)
            ActiveGestureAction.ZOOM_IN -> pinchZoom(zoomIn = true, cx = w * 0.5f, cy = h * 0.5f, size = minOf(w, h) * 0.35f)
            ActiveGestureAction.ZOOM_OUT -> pinchZoom(zoomIn = false, cx = w * 0.5f, cy = h * 0.5f, size = minOf(w, h) * 0.35f)
            ActiveGestureAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            ActiveGestureAction.HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            ActiveGestureAction.RECENTS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            ActiveGestureAction.NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            ActiveGestureAction.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
                } else {
                    false
                }
            }
            ActiveGestureAction.PAUSE,
            ActiveGestureAction.RESUME,
            ActiveGestureAction.NONE,
            -> false
        }

        if (result && hapticEnabled) {
            triggerSubtleHaptic()
        }
        return result
    }

    private fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 55L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun longPressAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 620L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun scrollVertical(up: Boolean, w: Int, h: Int): Boolean {
        val cx = w * 0.5f
        val startY = if (up) h * 0.36f else h * 0.68f
        val endY = if (up) h * 0.72f else h * 0.30f
        val path = Path().apply {
            moveTo(cx, startY)
            lineTo(cx, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 280L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun swipeHorizontal(toRight: Boolean, w: Int, h: Int): Boolean {
        val cy = h * 0.5f
        val startX = if (toRight) w * 0.22f else w * 0.78f
        val endX = if (toRight) w * 0.80f else w * 0.20f
        val path = Path().apply {
            moveTo(startX, cy)
            lineTo(endX, cy)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 260L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun pinchZoom(zoomIn: Boolean, cx: Float, cy: Float, size: Float): Boolean {
        val startOffset = if (zoomIn) size * 0.25f else size * 0.9f
        val endOffset = if (zoomIn) size * 0.95f else size * 0.2f

        val leftPath = Path().apply {
            moveTo(cx - startOffset, cy)
            lineTo(cx - endOffset, cy)
        }
        val rightPath = Path().apply {
            moveTo(cx + startOffset, cy)
            lineTo(cx + endOffset, cy)
        }
        val stroke1 = GestureDescription.StrokeDescription(leftPath, 0L, 280L)
        val stroke2 = GestureDescription.StrokeDescription(rightPath, 0L, 280L)
        return dispatchGesture(
            GestureDescription.Builder().addStroke(stroke1).addStroke(stroke2).build(),
            null,
            null,
        )
    }

    private fun triggerSubtleHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(22L)
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        @Volatile
        var instance: IshoraAccessibilityService? = null
    }
}
