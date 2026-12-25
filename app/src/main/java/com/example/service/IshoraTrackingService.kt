package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.util.Size
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.IshoraApplication
import com.example.MainActivity
import com.example.R
import com.example.model.ActiveGestureAction
import com.example.model.ControlMode
import com.example.model.EyeHeadMetrics
import com.example.model.TrackedHandData
import com.example.model.TrackingTelemetry
import com.example.model.UserSettings
import com.example.vision.GestureClassifier
import com.example.vision.OfflineVisionTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs

class IshoraTrackingService : LifecycleService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val classifier = GestureClassifier()
    private lateinit var visionTracker: OfflineVisionTracker
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var windowManager: WindowManager

    private var previewContainer: FloatingPreviewContainer? = null
    private var previewLayoutParams: WindowManager.LayoutParams? = null
    private var cursorOverlayView: FloatingCursorOverlayView? = null
    private var cameraProvider: ProcessCameraProvider? = null

    private var currentSettings: UserSettings = UserSettings()
    private var activeMode: ControlMode = ControlMode.AUTO
    private var isPaused = false
    private var frameCount = 0
    private var lastFpsWindowMs = SystemClock.uptimeMillis()
    private var currentFps = 0
    private var lastMetrics: EyeHeadMetrics? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        cameraExecutor = Executors.newSingleThreadExecutor()

        visionTracker = OfflineVisionTracker(
            context = this,
            classifier = classifier,
            onCombinedFrame = { hands, face, ts -> handleCombinedFrame(hands, face, ts) },
            onError = { err ->
                _telemetry.update { it.copy(statusErrorUz = err) }
            },
        )

        val app = application as IshoraApplication
        lifecycleScope.launch {
            app.settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                mainHandler.post { updatePreviewScale(settings.previewScale) }
            }
        }
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingAndSelf()
                return START_NOT_STICKY
            }
            ACTION_CALIBRATE -> {
                classifier.calibrateCenter(lastMetrics)
                return START_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                _telemetry.update { it.copy(isPaused = isPaused) }
                refreshOverlays()
                return START_STICKY
            }
        }

        val modeId = intent?.getStringExtra(EXTRA_MODE) ?: activeMode.id
        activeMode = ControlMode.fromId(modeId)
        isPaused = false
        classifier.reset()

        startAsForeground()
        _telemetry.update {
            TrackingTelemetry(
                isRunning = true,
                isPaused = false,
                activeMode = activeMode,
                activePoseLabel = "Qoʻl, koʻz va bosh modellari yuklanmoqda...",
            )
        }

        ensureOverlaysAttached()
        visionTracker.ensureModelsLoaded()
        bindFrontCamera()
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = buildNotification(activeMode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                } else {
                    0
                },
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureOverlaysAttached() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            _telemetry.update { it.copy(statusErrorUz = "Ekranga ustidan chizish ruxsati berilmagan") }
            return
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        if (cursorOverlayView == null) {
            val cursorView = FloatingCursorOverlayView(this)
            val cursorParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            )
            try {
                windowManager.addView(cursorView, cursorParams)
                cursorOverlayView = cursorView
            } catch (e: Exception) {
                Log.e(TAG, "Failed adding cursor overlay", e)
            }
        }

        if (previewContainer == null) {
            val previewView = PreviewView(this)
            val landmarkView = MiniCameraLandmarkOverlay(this)
            val container = FloatingPreviewContainer(
                context = this,
                previewView = previewView,
                landmarkOverlay = landmarkView,
                onPauseToggle = {
                    isPaused = !isPaused
                    val action = if (isPaused) ActiveGestureAction.PAUSE else ActiveGestureAction.RESUME
                    _telemetry.update {
                        it.copy(
                            isPaused = isPaused,
                            lastAction = action,
                            lastActionTimestampMs = SystemClock.uptimeMillis(),
                        )
                    }
                    refreshOverlays()
                },
                onCalibrate = {
                    classifier.calibrateCenter(lastMetrics)
                    _telemetry.update {
                        it.copy(
                            activePoseLabel = "Markaz sozlandi!",
                            cursorX = 0.5f,
                            cursorY = 0.5f,
                        )
                    }
                    refreshOverlays()
                },
                onOpenApp = {
                    val launch = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(launch)
                },
                onStop = {
                    stopTrackingAndSelf()
                },
            )

            val baseWidthDp = 112f * currentSettings.previewScale.coerceIn(0.8f, 1.45f)
            val baseHeightDp = baseWidthDp * 1.5f

            val params = WindowManager.LayoutParams(
                dp(baseWidthDp),
                dp(baseHeightDp),
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = 0
                y = dp(38f)
            }

            var initialX = 0
            var initialY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            var isDragging = false

            container.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        isDragging = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - touchStartX
                        val dy = event.rawY - touchStartY
                        if (abs(dx) > 8f || abs(dy) > 8f) {
                            isDragging = true
                            params.x = initialX + dx.toInt()
                            params.y = (initialY + dy.toInt()).coerceAtLeast(dp(16f))
                            try {
                                windowManager.updateViewLayout(container, params)
                            } catch (_: Exception) {
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> isDragging
                    else -> false
                }
            }

            try {
                windowManager.addView(container, params)
                previewContainer = container
                previewLayoutParams = params
            } catch (e: Exception) {
                Log.e(TAG, "Failed adding 4x6 camera preview overlay", e)
            }
        }
    }

    private fun updatePreviewScale(scale: Float) {
        val container = previewContainer ?: return
        val params = previewLayoutParams ?: return
        val wDp = 112f * scale.coerceIn(0.8f, 1.45f)
        val hDp = wDp * 1.5f
        params.width = dp(wDp)
        params.height = dp(hDp)
        try {
            windowManager.updateViewLayout(container, params)
        } catch (_: Exception) {
        }
    }

    private fun bindFrontCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()

                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val preview = Preview.Builder().build().also { p ->
                    previewContainer?.previewView?.let { pv ->
                        p.surfaceProvider = pv.surfaceProvider
                    }
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(480, 640),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        ),
                    )
                    .build()

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                analysis.setAnalyzer(cameraExecutor) { proxy ->
                    if (!isPaused) {
                        visionTracker.analyzeFrame(proxy, activeMode)
                    } else {
                        proxy.close()
                    }
                }

                provider.bindToLifecycle(this, selector, preview, analysis)
            } catch (e: Exception) {
                Log.e(TAG, "CameraX bind failed", e)
                _telemetry.update {
                    it.copy(statusErrorUz = "Old kamera ishga tushmadi: ${e.localizedMessage ?: "xato"}")
                }
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun handleCombinedFrame(
        hands: List<TrackedHandData>,
        face: EyeHeadMetrics,
        nowMs: Long,
    ) {
        if (face.faceDetected) lastMetrics = face
        tickFps(nowMs)

        val output = classifier.processCombined(
            mode = activeMode,
            rawHands = hands,
            rawFace = face,
            settings = currentSettings,
            nowMs = nowMs,
        )

        var lastAction = _telemetry.value.lastAction
        var lastActionTs = _telemetry.value.lastActionTimestampMs
        var pulseTs = _telemetry.value.clickPulseTimestampMs

        if (!isPaused && !output.conflictGuardActive && output.triggeredAction != ActiveGestureAction.NONE) {
            if (output.triggeredAction == ActiveGestureAction.PAUSE) {
                isPaused = true
                lastAction = ActiveGestureAction.PAUSE
                lastActionTs = nowMs
            } else {
                val dispatched = IshoraAccessibilityService.instance?.dispatchAction(
                    action = output.triggeredAction,
                    normX = output.cursorX,
                    normY = output.cursorY,
                    hapticEnabled = currentSettings.hapticFeedback,
                ) ?: false
                if (dispatched || output.triggerClickPulse) {
                    lastAction = output.triggeredAction
                    lastActionTs = nowMs
                }
            }
        }
        if (output.triggerClickPulse && !output.conflictGuardActive) {
            pulseTs = nowMs
        }

        _telemetry.update {
            it.copy(
                isRunning = true,
                isPaused = isPaused,
                activeMode = activeMode,
                lockedSource = output.lockedSource,
                conflictGuardActive = output.conflictGuardActive,
                conflictGuardLabelUz = output.conflictGuardLabelUz,
                fps = currentFps,
                handsCount = output.filteredHands.count { h -> !h.isOverlappingFace },
                trackedHands = output.filteredHands,
                eyeHead = face,
                activePoseLabel = output.poseLabel,
                cursorX = output.cursorX,
                cursorY = output.cursorY,
                holdProgress = output.holdProgress,
                lastAction = lastAction,
                lastActionTimestampMs = lastActionTs,
                clickPulseTimestampMs = pulseTs,
                statusErrorUz = null,
            )
        }
        refreshOverlays()
    }

    private fun tickFps(nowMs: Long) {
        frameCount++
        val elapsed = nowMs - lastFpsWindowMs
        if (elapsed >= 1000L) {
            currentFps = ((frameCount * 1000L) / elapsed).toInt()
            frameCount = 0
            lastFpsWindowMs = nowMs
        }
    }

    private fun refreshOverlays() {
        val snap = _telemetry.value
        val s = currentSettings
        mainHandler.post {
            previewContainer?.updateTelemetry(snap)
            cursorOverlayView?.updateState(snap, s)
        }
    }

    private fun removeOverlays() {
        previewContainer?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        previewContainer = null
        previewLayoutParams = null

        cursorOverlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        cursorOverlayView = null
    }

    private fun stopTrackingAndSelf() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
        }
        visionTracker.closeModels()
        removeOverlays()
        _telemetry.update { TrackingTelemetry(isRunning = false, activeMode = activeMode) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
        }
        visionTracker.closeModels()
        removeOverlays()
        cameraExecutor.shutdown()
        _telemetry.update { TrackingTelemetry(isRunning = false, activeMode = activeMode) }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(mode: ControlMode): Notification {
        val titleRes = when (mode) {
            ControlMode.AUTO -> R.string.notification_title_auto
            ControlMode.HAND -> R.string.notification_title_hand
            ControlMode.EYE -> R.string.notification_title_eye
            ControlMode.HEAD -> R.string.notification_title_head
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IshoraTrackingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(titleRes))
            .setContentText(getString(R.string.notification_body))
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    companion object {
        private const val TAG = "IshoraTrackingService"
        private const val CHANNEL_ID = "ishora_tracking_channel"
        private const val NOTIFICATION_ID = 7071
        const val EXTRA_MODE = "extra_mode"
        const val ACTION_START = "com.example.action.START"
        const val ACTION_STOP = "com.example.action.STOP"
        const val ACTION_CALIBRATE = "com.example.action.CALIBRATE"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"

        private val _telemetry = MutableStateFlow(TrackingTelemetry())
        val telemetry: StateFlow<TrackingTelemetry> = _telemetry.asStateFlow()

        fun start(context: Context, mode: ControlMode) {
            val intent = Intent(context, IshoraTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODE, mode.id)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, IshoraTrackingService::class.java).setAction(ACTION_STOP),
            )
        }

        fun calibrate(context: Context) {
            context.startService(
                Intent(context, IshoraTrackingService::class.java).setAction(ACTION_CALIBRATE),
            )
        }
    }
}
