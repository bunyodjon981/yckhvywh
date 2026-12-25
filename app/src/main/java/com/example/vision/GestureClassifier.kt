package com.example.vision

import com.example.model.ActiveGestureAction
import com.example.model.ActiveInputSource
import com.example.model.ControlMode
import com.example.model.EyeHeadMetrics
import com.example.model.FaceBoundingBox
import com.example.model.HandPoseType
import com.example.model.NormalizedPoint
import com.example.model.TrackedHandData
import com.example.model.UserSettings
import kotlin.math.abs
import kotlin.math.hypot

data class GestureEngineOutput(
    val cursorX: Float,
    val cursorY: Float,
    val lockedSource: ActiveInputSource = ActiveInputSource.NONE,
    val conflictGuardActive: Boolean = false,
    val conflictGuardLabelUz: String = "",
    val triggeredAction: ActiveGestureAction = ActiveGestureAction.NONE,
    val poseLabel: String = "Kutilmoqda...",
    val holdProgress: Float = 0f,
    val triggerClickPulse: Boolean = false,
    val filteredHands: List<TrackedHandData> = emptyList(),
)

/**
 * Pure offline mathematical classifier & conflict-free arbiter that separates
 * HAND vs EYE vs HEAD signals cleanly so they never confuse or fight each other.
 */
class GestureClassifier {

    private var smoothCursorX = 0.5f
    private var smoothCursorY = 0.5f

    // Source arbitration & hysteresis lock (prevents flickering & jumping)
    private var lockedSource: ActiveInputSource = ActiveInputSource.NONE
    private var candidateSource: ActiveInputSource = ActiveInputSource.NONE
    private var candidateSinceMs = 0L
    private var handLastValidMs = 0L
    private var lastHeadMoveMs = 0L
    private var handAnchorX: Float? = null
    private var handAnchorY: Float? = null
    private var eyeAnchorX: Float? = null
    private var eyeAnchorY: Float? = null

    // Hand gesture state
    private var lastPinchActive = false
    private var lastPinchActionMs = 0L
    private var lastPose: HandPoseType = HandPoseType.NONE
    private var poseStartMs = 0L
    private var holdFiredForCurrentPose = false
    private var lastScrollY: Float? = null
    private var lastScrollActionMs = 0L
    private var lastTwoHandPinchDist: Float? = null
    private var lastTwoHandCenterX: Float? = null
    private var lastDiscreteActionMs = 0L
    private var lastThumbUpFiredMs = 0L
    private var lastThreeFiredMs = 0L

    // Eye gaze & blink state machine
    private var eyesClosedStartMs = 0L
    private var areBothClosed = false
    private var longBlinkFired = false
    private var pendingSingleBlink = false
    private var firstBlinkUpMs = 0L
    private var lastEyeActionMs = 0L
    private var leftWinkStartMs = 0L
    private var rightWinkStartMs = 0L
    private var leftWinkFired = false
    private var rightWinkFired = false
    private var baselineGazeX = 0.5f
    private var baselineGazeY = 0.5f

    // Head pose state
    private var baselineYaw = 0f
    private var baselinePitch = 0f
    private var prevYaw = 0f
    private var prevPitch = 0f
    private var hasPrevHead = false
    private var headNodStartMs = 0L
    private var headNodFired = false
    private var headTurnStartMs = 0L
    private var headTurnDir = 0
    private var headTurnFired = false
    private var headTiltStartMs = 0L
    private var headTiltDir = 0
    private var headTiltFired = false
    private var lastHeadScrollMs = 0L

    fun calibrateCenter(metrics: EyeHeadMetrics?) {
        if (metrics != null && metrics.faceDetected) {
            baselineGazeX = metrics.gazeX
            baselineGazeY = metrics.gazeY
            baselineYaw = metrics.headYawDeg
            baselinePitch = metrics.headPitchDeg
        }
        smoothCursorX = 0.5f
        smoothCursorY = 0.5f
        handAnchorX = null
        handAnchorY = null
        eyeAnchorX = null
        eyeAnchorY = null
    }

    fun reset() {
        lockedSource = ActiveInputSource.NONE
        candidateSource = ActiveInputSource.NONE
        candidateSinceMs = 0L
        handLastValidMs = 0L
        lastHeadMoveMs = 0L
        handAnchorX = null
        handAnchorY = null
        eyeAnchorX = null
        eyeAnchorY = null
        hasPrevHead = false
        lastPinchActive = false
        lastPose = HandPoseType.NONE
        poseStartMs = 0L
        holdFiredForCurrentPose = false
        lastScrollY = null
        lastTwoHandPinchDist = null
        lastTwoHandCenterX = null
        areBothClosed = false
        pendingSingleBlink = false
        longBlinkFired = false
        leftWinkFired = false
        rightWinkFired = false
        headNodFired = false
        headTurnFired = false
        headTiltFired = false
    }

    /**
     * Unified conflict-free frame arbiter.
     * Receives BOTH simultaneously tracked hands AND face/eye/head metrics!
     */
    fun processCombined(
        mode: ControlMode,
        rawHands: List<TrackedHandData>,
        rawFace: EyeHeadMetrics,
        settings: UserSettings,
        nowMs: Long,
    ): GestureEngineOutput {
        // 1. Update head motion speed tracker
        val headDeltaFast = if (rawFace.faceDetected) {
            val fast = if (hasPrevHead) {
                abs(rawFace.headYawDeg - prevYaw) > 2.4f || abs(rawFace.headPitchDeg - prevPitch) > 2.1f
            } else {
                false
            }
            prevYaw = rawFace.headYawDeg
            prevPitch = rawFace.headPitchDeg
            hasPrevHead = true
            if (fast) lastHeadMoveMs = nowMs
            fast || (nowMs - lastHeadMoveMs) < 260L
        } else {
            hasPrevHead = false
            false
        }
        val metrics = rawFace.copy(isHeadMovingFast = headDeltaFast)

        // 2. Tag hands that overlap the user's face/chin/glasses zone (anti-false-positive!)
        val faceGuardBox = metrics.faceBox?.expanded(padX = 0.045f, padY = 0.05f)
        val taggedHands = rawHands.map { hand ->
            val overlap = if (settings.ignoreHandOverFace && faceGuardBox != null && hand.landmarks.size >= 21) {
                isHandInsideFace(hand.landmarks, faceGuardBox)
            } else {
                false
            }
            hand.copy(isOverlappingFace = overlap)
        }
        val validHands = taggedHands.filter { !it.isOverlappingFace }
        val handOverlapDetected = taggedHands.any { it.isOverlappingFace }

        if (validHands.isNotEmpty()) {
            handLastValidMs = nowMs
        }
        val hasRecentValidHand = validHands.isNotEmpty() || (nowMs - handLastValidMs < 180L)

        // 3. Dedicated strict modes with cross-interference protection
        return when (mode) {
            ControlMode.HAND -> {
                if (validHands.isEmpty() && handOverlapDetected) {
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = ActiveInputSource.HAND,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Yuz zonasi himoyasi — qoʻlni uzoqroq tuting",
                        poseLabel = "Yuz ustida qoʻl filtrlandi",
                        filteredHands = taggedHands,
                    )
                }
                processHands(
                    hands = validHands,
                    settings = settings,
                    nowMs = nowMs,
                    relativeAnchor = false,
                ).copy(
                    lockedSource = if (validHands.isNotEmpty()) ActiveInputSource.HAND else ActiveInputSource.NONE,
                    filteredHands = taggedHands,
                )
            }

            ControlMode.EYE -> {
                // Guard 1: If hand touches/crosses near face (rubbing eyes / glasses), freeze blinks!
                if (settings.ignoreHandOverFace && (handOverlapDetected || (validHands.isNotEmpty() && taggedHands.isNotEmpty()))) {
                    pendingSingleBlink = false
                    areBothClosed = false
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = ActiveInputSource.EYE,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Qoʻl koʻrindi — koʻz bosish vaqtincha bloklandi",
                        poseLabel = "Himoya: Qoʻl chetlatilmoqda...",
                        filteredHands = taggedHands,
                    )
                }
                // Guard 2: If head turns fast while in PURE EYE mode, freeze cursor so head never shoots it!
                if (settings.lockEyeDuringHeadMove && metrics.isHeadMovingFast) {
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = ActiveInputSource.EYE,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Bosh qimirladi — koʻz kursori qulflandi",
                        poseLabel = "Bosh barqarorlashishi kutilmoqda...",
                        filteredHands = taggedHands,
                    )
                }
                processEyeGaze(
                    metrics = metrics,
                    settings = settings,
                    nowMs = nowMs,
                ).copy(
                    lockedSource = if (metrics.faceDetected) ActiveInputSource.EYE else ActiveInputSource.NONE,
                    filteredHands = taggedHands,
                )
            }

            ControlMode.HEAD -> {
                // Guard: Suppress accidental head jumps while a clear hand is raised in frame
                if (settings.suppressHeadWhenHandVisible && validHands.isNotEmpty()) {
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = ActiveInputSource.HEAD,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Qoʻl koʻrindi — bosh kursori qulflandi",
                        poseLabel = "Himoya: Qoʻl faol emas",
                        filteredHands = taggedHands,
                    )
                }
                processHeadPose(
                    metrics = metrics,
                    settings = settings,
                    nowMs = nowMs,
                ).copy(
                    lockedSource = if (metrics.faceDetected) ActiveInputSource.HEAD else ActiveInputSource.NONE,
                    filteredHands = taggedHands,
                )
            }

            ControlMode.AUTO -> {
                // Smart automatic separation with hysteresis lock & anti-jump anchor blending!
                val yaw = if (metrics.faceDetected) metrics.headYawDeg - baselineYaw else 0f
                val pitch = if (metrics.faceDetected) metrics.headPitchDeg - baselinePitch else 0f
                val headIntentStrong = metrics.faceDetected && (
                    abs(yaw) > settings.headDeadZoneDeg * 1.1f ||
                        abs(pitch) > settings.headDeadZoneDeg * 1.1f ||
                        abs(metrics.headRollDeg) > 16f
                    )

                val desiredSource = when {
                    hasRecentValidHand -> ActiveInputSource.HAND
                    headIntentStrong -> ActiveInputSource.HEAD
                    metrics.faceDetected -> ActiveInputSource.EYE
                    else -> ActiveInputSource.NONE
                }

                // Require steady hold before switching source (eliminates jitter & cross-talk!)
                val switchDelayMs = when {
                    desiredSource == ActiveInputSource.HAND -> 160L
                    desiredSource == ActiveInputSource.HEAD -> 240L
                    desiredSource == ActiveInputSource.EYE && lockedSource == ActiveInputSource.HAND -> 380L
                    desiredSource == ActiveInputSource.EYE -> 220L
                    else -> 250L
                }

                if (desiredSource != lockedSource) {
                    if (candidateSource != desiredSource) {
                        candidateSource = desiredSource
                        candidateSinceMs = nowMs
                    } else if (nowMs - candidateSinceMs >= switchDelayMs) {
                        val previous = lockedSource
                        lockedSource = desiredSource
                        // Reset transient blink/hold states on switch so old triggers never leak!
                        pendingSingleBlink = false
                        areBothClosed = false
                        poseStartMs = nowMs
                        holdFiredForCurrentPose = false
                        lastPinchActive = false
                        if (desiredSource == ActiveInputSource.HAND && validHands.isNotEmpty()) {
                            handAnchorX = validHands.first().landmarks[8].x
                            handAnchorY = validHands.first().landmarks[8].y
                        }
                        if (desiredSource == ActiveInputSource.EYE && metrics.faceDetected) {
                            eyeAnchorX = metrics.gazeX
                            eyeAnchorY = metrics.gazeY
                        }
                        if (previous != ActiveInputSource.NONE) {
                            lastScrollY = null
                            lastTwoHandPinchDist = null
                        }
                    }
                } else {
                    candidateSource = lockedSource
                    candidateSinceMs = nowMs
                }

                // Hand overlapping face during Eye/Head mode -> guard cleanly
                if (handOverlapDetected && validHands.isEmpty() && lockedSource != ActiveInputSource.HAND) {
                    pendingSingleBlink = false
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = lockedSource,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Yuz yaqinida qoʻl — xato bosish bloklandi",
                        poseLabel = "Yuz himoyasi faol",
                        filteredHands = taggedHands,
                    )
                }

                when (lockedSource) {
                    ActiveInputSource.HAND -> processHands(
                        hands = validHands,
                        settings = settings,
                        nowMs = nowMs,
                        relativeAnchor = true,
                    ).copy(
                        lockedSource = ActiveInputSource.HAND,
                        conflictGuardActive = metrics.isHeadMovingFast,
                        conflictGuardLabelUz = if (metrics.isHeadMovingFast) "Qoʻl ustuvor • Bosh bloklangan" else "",
                        filteredHands = taggedHands,
                    )

                    ActiveInputSource.HEAD -> processHeadPose(
                        metrics = metrics,
                        settings = settings,
                        nowMs = nowMs,
                    ).copy(
                        lockedSource = ActiveInputSource.HEAD,
                        conflictGuardActive = true,
                        conflictGuardLabelUz = "Bosh ustuvor • Koʻz qulflangan",
                        filteredHands = taggedHands,
                    )

                    ActiveInputSource.EYE -> {
                        if (settings.lockEyeDuringHeadMove && metrics.isHeadMovingFast) {
                            GestureEngineOutput(
                                cursorX = smoothCursorX,
                                cursorY = smoothCursorY,
                                lockedSource = ActiveInputSource.EYE,
                                conflictGuardActive = true,
                                conflictGuardLabelUz = "Bosh harakati — koʻz barqarorlashtirildi",
                                poseLabel = "Koʻz kutilmoqda...",
                                filteredHands = taggedHands,
                            )
                        } else {
                            processEyeGaze(
                                metrics = metrics,
                                settings = settings,
                                nowMs = nowMs,
                            ).copy(
                                lockedSource = ActiveInputSource.EYE,
                                filteredHands = taggedHands,
                            )
                        }
                    }

                    ActiveInputSource.NONE -> GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        lockedSource = ActiveInputSource.NONE,
                        poseLabel = "Qoʻl, koʻz yoki bosh koʻrsating...",
                        filteredHands = taggedHands,
                    )
                }
            }
        }
    }

    private fun isHandInsideFace(landmarks: List<NormalizedPoint>, faceBox: FaceBoundingBox): Boolean {
        val wrist = landmarks[0]
        val palmCenter = landmarks[9]
        val indexTip = landmarks[8]
        val thumbTip = landmarks[4]
        val hits = listOf(wrist, palmCenter, indexTip, thumbTip).count { faceBox.contains(it.x, it.y) }
        return hits >= 2
    }

    fun classifySingleHandPose(landmarks: List<NormalizedPoint>): HandPoseType {
        if (landmarks.size < 21) return HandPoseType.NONE

        val wrist = landmarks[0]
        val thumbTip = landmarks[4]
        val thumbMcp = landmarks[2]
        val indexTip = landmarks[8]
        val indexPip = landmarks[6]
        val indexMcp = landmarks[5]
        val middleTip = landmarks[12]
        val middlePip = landmarks[10]
        val ringTip = landmarks[16]
        val ringPip = landmarks[14]
        val pinkyTip = landmarks[20]
        val pinkyPip = landmarks[18]

        val palmScale = dist(wrist, landmarks[9]).coerceAtLeast(0.05f)

        val indexUp = dist(wrist, indexTip) > dist(wrist, indexPip) * 1.12f
        val middleUp = dist(wrist, middleTip) > dist(wrist, middlePip) * 1.12f
        val ringUp = dist(wrist, ringTip) > dist(wrist, ringPip) * 1.12f
        val pinkyUp = dist(wrist, pinkyTip) > dist(wrist, pinkyPip) * 1.12f
        val thumbUp = dist(thumbTip, indexMcp) > palmScale * 0.65f &&
            thumbTip.y < thumbMcp.y + 0.04f

        val pinchDist = dist(thumbTip, indexTip) / palmScale
        if (pinchDist < 0.36f && (middleUp || ringUp || !indexUp)) {
            return HandPoseType.PINCH
        }

        if (indexUp && middleUp && ringUp && pinkyUp) return HandPoseType.OPEN_PALM
        if (indexUp && middleUp && ringUp && !pinkyUp) return HandPoseType.THREE_FINGERS
        if (indexUp && middleUp && !ringUp && !pinkyUp) return HandPoseType.PEACE
        if (indexUp && !middleUp && !ringUp && !pinkyUp) return HandPoseType.INDEX_POINT
        if (!indexUp && !middleUp && !ringUp && !pinkyUp) {
            val thumbPointsHigh = (landmarks[2].y - thumbTip.y) > palmScale * 0.45f
            return if (thumbPointsHigh && thumbUp) HandPoseType.THUMBS_UP else HandPoseType.FIST
        }
        return HandPoseType.INDEX_POINT
    }

    private fun processHands(
        hands: List<TrackedHandData>,
        settings: UserSettings,
        nowMs: Long,
        relativeAnchor: Boolean,
    ): GestureEngineOutput {
        if (hands.isEmpty()) {
            lastPinchActive = false
            lastScrollY = null
            lastTwoHandPinchDist = null
            lastTwoHandCenterX = null
            lastPose = HandPoseType.NONE
            handAnchorX = null
            handAnchorY = null
            return GestureEngineOutput(
                cursorX = smoothCursorX,
                cursorY = smoothCursorY,
                poseLabel = "Qoʻl koʻrsating...",
            )
        }

        // --- TWO HANDS GESTURES ---
        if (hands.size >= 2) {
            val h1 = hands[0]
            val h2 = hands[1]
            val p1 = h1.landmarks[9]
            val p2 = h2.landmarks[9]
            val handDist = dist(p1, p2)
            val centerX = (p1.x + p2.x) * 0.5f

            if (h1.pose == HandPoseType.OPEN_PALM && h2.pose == HandPoseType.OPEN_PALM) {
                if (lastPose != HandPoseType.OPEN_PALM || poseStartMs == 0L) {
                    lastPose = HandPoseType.OPEN_PALM
                    poseStartMs = nowMs
                    holdFiredForCurrentPose = false
                }
                val progress = ((nowMs - poseStartMs) / 950f).coerceIn(0f, 1f)
                if (progress >= 1f && !holdFiredForCurrentPose && nowMs - lastDiscreteActionMs > 1200L) {
                    holdFiredForCurrentPose = true
                    lastDiscreteActionMs = nowMs
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        triggeredAction = ActiveGestureAction.PAUSE,
                        poseLabel = "2 qoʻl: Pauza",
                        holdProgress = 1f,
                    )
                }
                if (handDist < 0.14f && nowMs - lastDiscreteActionMs > 1100L) {
                    lastDiscreteActionMs = nowMs
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        triggeredAction = ActiveGestureAction.NOTIFICATIONS,
                        poseLabel = "2 qoʻl: Bildirishnomalar",
                    )
                }
                return GestureEngineOutput(
                    cursorX = smoothCursorX,
                    cursorY = smoothCursorY,
                    poseLabel = "2 qoʻl: Ochiq kaft",
                    holdProgress = progress,
                )
            }

            if (h1.pose == HandPoseType.PINCH && h2.pose == HandPoseType.PINCH) {
                val prevDist = lastTwoHandPinchDist
                lastTwoHandPinchDist = handDist
                if (prevDist != null && nowMs - lastDiscreteActionMs > 420L) {
                    val delta = handDist - prevDist
                    if (delta > 0.06f) {
                        lastDiscreteActionMs = nowMs
                        return GestureEngineOutput(
                            cursorX = smoothCursorX,
                            cursorY = smoothCursorY,
                            triggeredAction = ActiveGestureAction.ZOOM_IN,
                            poseLabel = "2 qoʻl: Kattalashtirish",
                        )
                    } else if (delta < -0.06f) {
                        lastDiscreteActionMs = nowMs
                        return GestureEngineOutput(
                            cursorX = smoothCursorX,
                            cursorY = smoothCursorY,
                            triggeredAction = ActiveGestureAction.ZOOM_OUT,
                            poseLabel = "2 qoʻl: Kichraytirish",
                        )
                    }
                }
                return GestureEngineOutput(
                    cursorX = smoothCursorX,
                    cursorY = smoothCursorY,
                    poseLabel = "2 qoʻl: Zoom rejimi",
                )
            }

            lastTwoHandPinchDist = null
            val prevCx = lastTwoHandCenterX
            lastTwoHandCenterX = centerX
            if (prevCx != null && nowMs - lastDiscreteActionMs > 700L) {
                val dx = centerX - prevCx
                if (dx > 0.09f) {
                    lastDiscreteActionMs = nowMs
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        triggeredAction = ActiveGestureAction.SWIPE_RIGHT,
                        poseLabel = "2 qoʻl: Oʻngga surish",
                    )
                } else if (dx < -0.09f) {
                    lastDiscreteActionMs = nowMs
                    return GestureEngineOutput(
                        cursorX = smoothCursorX,
                        cursorY = smoothCursorY,
                        triggeredAction = ActiveGestureAction.SWIPE_LEFT,
                        poseLabel = "2 qoʻl: Chapga surish",
                    )
                }
            }

            val primaryTip = h1.landmarks[8]
            moveHandCursor(primaryTip.x, primaryTip.y, settings, relativeAnchor)
            return GestureEngineOutput(
                cursorX = smoothCursorX,
                cursorY = smoothCursorY,
                poseLabel = "2 qoʻl aniq boshqaruv",
            )
        }

        // --- SINGLE HAND GESTURES ---
        lastTwoHandPinchDist = null
        lastTwoHandCenterX = null
        val hand = hands.first()
        val pose = hand.pose
        val indexTip = hand.landmarks[8]

        if (pose != lastPose) {
            lastPose = pose
            poseStartMs = nowMs
            holdFiredForCurrentPose = false
            if (pose != HandPoseType.PEACE) lastScrollY = null
        }

        if (pose == HandPoseType.INDEX_POINT || pose == HandPoseType.PINCH) {
            moveHandCursor(indexTip.x, indexTip.y, settings, relativeAnchor)
        }

        var action = ActiveGestureAction.NONE
        var pulse = false
        var holdProgress = 0f

        when (pose) {
            HandPoseType.PINCH -> {
                if (!lastPinchActive && nowMs - lastPinchActionMs > 420L) {
                    action = ActiveGestureAction.CLICK
                    pulse = true
                    lastPinchActionMs = nowMs
                }
                lastPinchActive = true
            }
            HandPoseType.INDEX_POINT -> lastPinchActive = false
            HandPoseType.PEACE -> {
                lastPinchActive = false
                val currentY = indexTip.y
                val prevY = lastScrollY
                lastScrollY = currentY
                if (prevY != null && nowMs - lastScrollActionMs > 300L) {
                    val dy = currentY - prevY
                    if (dy > 0.032f) {
                        action = ActiveGestureAction.SCROLL_UP
                        lastScrollActionMs = nowMs
                    } else if (dy < -0.032f) {
                        action = ActiveGestureAction.SCROLL_DOWN
                        lastScrollActionMs = nowMs
                    }
                }
            }
            HandPoseType.FIST -> {
                lastPinchActive = false
                holdProgress = ((nowMs - poseStartMs) / 550f).coerceIn(0f, 1f)
                if (holdProgress >= 1f && !holdFiredForCurrentPose && nowMs - lastDiscreteActionMs > 900L) {
                    holdFiredForCurrentPose = true
                    lastDiscreteActionMs = nowMs
                    action = ActiveGestureAction.BACK
                }
            }
            HandPoseType.OPEN_PALM -> {
                lastPinchActive = false
                holdProgress = ((nowMs - poseStartMs) / 900f).coerceIn(0f, 1f)
                if (holdProgress >= 1f && !holdFiredForCurrentPose && nowMs - lastDiscreteActionMs > 1200L) {
                    holdFiredForCurrentPose = true
                    lastDiscreteActionMs = nowMs
                    action = ActiveGestureAction.HOME
                }
            }
            HandPoseType.THREE_FINGERS -> {
                lastPinchActive = false
                holdProgress = ((nowMs - poseStartMs) / 550f).coerceIn(0f, 1f)
                if (holdProgress >= 1f && nowMs - lastThreeFiredMs > 1200L) {
                    lastThreeFiredMs = nowMs
                    action = ActiveGestureAction.RECENTS
                }
            }
            HandPoseType.THUMBS_UP -> {
                lastPinchActive = false
                if (nowMs - lastThumbUpFiredMs > 900L && nowMs - poseStartMs > 250L) {
                    lastThumbUpFiredMs = nowMs
                    action = ActiveGestureAction.CLICK
                    pulse = true
                }
            }
            HandPoseType.NONE -> lastPinchActive = false
        }

        return GestureEngineOutput(
            cursorX = smoothCursorX,
            cursorY = smoothCursorY,
            triggeredAction = action,
            poseLabel = pose.labelUz,
            holdProgress = holdProgress,
            triggerClickPulse = pulse,
        )
    }

    private fun processEyeGaze(
        metrics: EyeHeadMetrics,
        settings: UserSettings,
        nowMs: Long,
    ): GestureEngineOutput {
        if (!metrics.faceDetected) {
            return GestureEngineOutput(
                cursorX = smoothCursorX,
                cursorY = smoothCursorY,
                poseLabel = "Yuzingizni kameraga qarating...",
            )
        }

        val threshold = settings.blinkSensitivity.coerceIn(0.32f, 0.72f)
        val leftClosed = metrics.leftBlinkScore >= threshold
        val rightClosed = metrics.rightBlinkScore >= threshold
        val bothClosed = leftClosed && rightClosed

        var action = ActiveGestureAction.NONE
        var pulse = false
        var label = "Koʻz nigohi kuzatilmoqda"
        var holdProgress = 0f

        if (!leftClosed && !rightClosed) {
            val ax = eyeAnchorX
            val ay = eyeAnchorY
            val rawRelX = if (ax != null) {
                (metrics.gazeX - ax) * settings.eyeGainX + (smoothCursorX - 0.5f)
            } else {
                (metrics.gazeX - baselineGazeX) * settings.eyeGainX + settings.eyeOffsetX
            }
            val rawRelY = if (ay != null) {
                (metrics.gazeY - ay) * settings.eyeGainY + (smoothCursorY - 0.5f)
            } else {
                (metrics.gazeY - baselineGazeY) * settings.eyeGainY + settings.eyeOffsetY
            }
            // Clear relative anchor after first frame blend so absolute gaze stays responsive
            if (ax != null || ay != null) {
                eyeAnchorX = null
                eyeAnchorY = null
            }

            val targetX = (0.5f + rawRelX).coerceIn(0.02f, 0.98f)
            val targetY = (0.5f + rawRelY).coerceIn(0.02f, 0.98f)
            val alpha = settings.smoothingFactor.coerceIn(0.08f, 0.55f)
            val dx = targetX - smoothCursorX
            val dy = targetY - smoothCursorY
            if (hypot(dx, dy) > 0.012f) {
                applyClampedStep(dx * alpha, dy * alpha, settings.antiJumpMaxStep)
            }
        }

        if (bothClosed) {
            if (!areBothClosed) {
                areBothClosed = true
                eyesClosedStartMs = nowMs
                longBlinkFired = false
            } else {
                val closedDur = nowMs - eyesClosedStartMs
                if (closedDur > 260L) holdProgress = ((closedDur - 260L) / 680f).coerceIn(0f, 1f)
                if (closedDur >= 940L && !longBlinkFired && nowMs - lastEyeActionMs > 1000L) {
                    longBlinkFired = true
                    pendingSingleBlink = false
                    lastEyeActionMs = nowMs
                    action = ActiveGestureAction.HOME
                    label = "Uzoq yumish — Bosh ekran"
                } else {
                    label = "Koʻz yumildi..."
                }
            }
        } else {
            if (areBothClosed) {
                val closedDur = nowMs - eyesClosedStartMs
                areBothClosed = false
                if (!longBlinkFired && closedDur in 60L..650L) {
                    if (pendingSingleBlink && nowMs - firstBlinkUpMs <= settings.doubleBlinkWindowMs) {
                        pendingSingleBlink = false
                        lastEyeActionMs = nowMs
                        action = ActiveGestureAction.BACK
                        label = "2x yumib ochish — Orqaga!"
                    } else {
                        pendingSingleBlink = true
                        firstBlinkUpMs = nowMs
                        label = "1x yumildi..."
                    }
                }
            } else if (pendingSingleBlink && nowMs - firstBlinkUpMs > settings.doubleBlinkWindowMs) {
                pendingSingleBlink = false
                if (nowMs - lastEyeActionMs > 280L) {
                    lastEyeActionMs = nowMs
                    action = ActiveGestureAction.CLICK
                    pulse = true
                    label = "1x yumib ochish — Bosildi!"
                }
            }
        }

        if (!bothClosed && action == ActiveGestureAction.NONE) {
            if (leftClosed && !rightClosed) {
                if (leftWinkStartMs == 0L) leftWinkStartMs = nowMs
                if (nowMs - leftWinkStartMs > 380L && !leftWinkFired && nowMs - lastEyeActionMs > 450L) {
                    leftWinkFired = true
                    lastEyeActionMs = nowMs
                    action = ActiveGestureAction.SCROLL_DOWN
                    label = "Chap koʻz — Pastga"
                }
            } else {
                leftWinkStartMs = 0L
                leftWinkFired = false
            }

            if (rightClosed && !leftClosed) {
                if (rightWinkStartMs == 0L) rightWinkStartMs = nowMs
                if (nowMs - rightWinkStartMs > 380L && !rightWinkFired && nowMs - lastEyeActionMs > 450L) {
                    rightWinkFired = true
                    lastEyeActionMs = nowMs
                    action = ActiveGestureAction.SCROLL_UP
                    label = "Oʻng koʻz — Yuqoriga"
                }
            } else {
                rightWinkStartMs = 0L
                rightWinkFired = false
            }
        }

        return GestureEngineOutput(
            cursorX = smoothCursorX,
            cursorY = smoothCursorY,
            triggeredAction = action,
            poseLabel = label,
            holdProgress = holdProgress,
            triggerClickPulse = pulse,
        )
    }

    private fun processHeadPose(
        metrics: EyeHeadMetrics,
        settings: UserSettings,
        nowMs: Long,
    ): GestureEngineOutput {
        if (!metrics.faceDetected) {
            return GestureEngineOutput(
                cursorX = smoothCursorX,
                cursorY = smoothCursorY,
                poseLabel = "Bosh koʻrinmadi...",
            )
        }

        val yaw = metrics.headYawDeg - baselineYaw
        val pitch = metrics.headPitchDeg - baselinePitch
        val roll = metrics.headRollDeg

        val dead = settings.headDeadZoneDeg.coerceIn(3f, 16f)
        val triggerYaw = settings.headTurnTriggerDeg.coerceIn(14f, 38f)

        val vx = if (abs(yaw) > dead * 0.5f) {
            ((yaw - kotlin.math.sign(yaw) * dead * 0.5f) / 28f) * 0.032f * settings.cursorSensitivity
        } else 0f
        val vy = if (abs(pitch) > dead * 0.5f) {
            ((pitch - kotlin.math.sign(pitch) * dead * 0.5f) / 24f) * 0.032f * settings.cursorSensitivity
        } else 0f

        applyClampedStep(vx, vy, settings.antiJumpMaxStep)

        var action = ActiveGestureAction.NONE
        var pulse = false
        var label = "Bosh: ${yaw.toInt()}° / ${pitch.toInt()}°"
        var holdProgress = 0f

        val currentTurnDir = when {
            yaw <= -triggerYaw -> -1
            yaw >= triggerYaw -> 1
            else -> 0
        }
        if (currentTurnDir != 0) {
            if (headTurnDir != currentTurnDir) {
                headTurnDir = currentTurnDir
                headTurnStartMs = nowMs
                headTurnFired = false
            }
            holdProgress = ((nowMs - headTurnStartMs) / 550f).coerceIn(0f, 1f)
            if (holdProgress >= 1f && !headTurnFired && nowMs - lastDiscreteActionMs > 1000L) {
                headTurnFired = true
                lastDiscreteActionMs = nowMs
                action = if (currentTurnDir < 0) ActiveGestureAction.BACK else ActiveGestureAction.RECENTS
                label = if (currentTurnDir < 0) "Chapga burish — Orqaga" else "Oʻngga burish — Oxirgi ilovalar"
            }
        } else {
            headTurnDir = 0
            headTurnFired = false
        }

        if (action == ActiveGestureAction.NONE) {
            if (pitch > 16f && abs(yaw) < triggerYaw * 0.8f) {
                if (headNodStartMs == 0L) headNodStartMs = nowMs
                val prog = ((nowMs - headNodStartMs) / 480f).coerceIn(0f, 1f)
                holdProgress = maxOf(holdProgress, prog)
                if (prog >= 1f && !headNodFired && nowMs - lastDiscreteActionMs > 850L) {
                    headNodFired = true
                    lastDiscreteActionMs = nowMs
                    action = ActiveGestureAction.CLICK
                    pulse = true
                    label = "Bosh irgʻash — Bosildi!"
                }
            } else {
                headNodStartMs = 0L
                headNodFired = false
            }
        }

        val currentTiltDir = when {
            roll <= -19f -> -1
            roll >= 19f -> 1
            else -> 0
        }
        if (action == ActiveGestureAction.NONE && currentTiltDir != 0) {
            if (headTiltDir != currentTiltDir) {
                headTiltDir = currentTiltDir
                headTiltStartMs = nowMs
                headTiltFired = false
            }
            val prog = ((nowMs - headTiltStartMs) / 680f).coerceIn(0f, 1f)
            holdProgress = maxOf(holdProgress, prog)
            if (prog >= 1f && !headTiltFired && nowMs - lastDiscreteActionMs > 1200L) {
                headTiltFired = true
                lastDiscreteActionMs = nowMs
                action = if (currentTiltDir < 0) ActiveGestureAction.HOME else ActiveGestureAction.NOTIFICATIONS
                label = if (currentTiltDir < 0) "Bosh egish — Bosh ekran" else "Bosh egish — Bildirishnomalar"
            }
        } else {
            headTiltDir = 0
            headTiltFired = false
        }

        if (action == ActiveGestureAction.NONE && pitch < -20f && nowMs - lastHeadScrollMs > 450L) {
            lastHeadScrollMs = nowMs
            action = ActiveGestureAction.SCROLL_UP
            label = "Yuqoriga qarash — Skroll"
        }

        return GestureEngineOutput(
            cursorX = smoothCursorX,
            cursorY = smoothCursorY,
            triggeredAction = action,
            poseLabel = label,
            holdProgress = holdProgress,
            triggerClickPulse = pulse,
        )
    }

    private fun moveHandCursor(rawX: Float, rawY: Float, settings: UserSettings, relativeAnchor: Boolean) {
        val gain = settings.cursorSensitivity.coerceIn(0.8f, 2.5f)
        val alpha = settings.smoothingFactor.coerceIn(0.10f, 0.65f)
        if (relativeAnchor) {
            val ax = handAnchorX
            val ay = handAnchorY
            if (ax != null && ay != null) {
                val dx = (rawX - ax) * gain
                val dy = (rawY - ay) * gain
                applyClampedStep(dx * alpha * 1.4f, dy * alpha * 1.4f, settings.antiJumpMaxStep)
            }
            handAnchorX = rawX
            handAnchorY = rawY
        } else {
            val mappedX = (0.5f + (rawX - 0.5f) * gain).coerceIn(0.02f, 0.98f)
            val mappedY = (0.5f + (rawY - 0.5f) * gain).coerceIn(0.02f, 0.98f)
            applyClampedStep((mappedX - smoothCursorX) * alpha, (mappedY - smoothCursorY) * alpha, settings.antiJumpMaxStep)
        }
    }

    private fun applyClampedStep(dx: Float, dy: Float, maxStep: Float) {
        val clampedDx = dx.coerceIn(-maxStep, maxStep)
        val clampedDy = dy.coerceIn(-maxStep, maxStep)
        smoothCursorX = (smoothCursorX + clampedDx).coerceIn(0.02f, 0.98f)
        smoothCursorY = (smoothCursorY + clampedDy).coerceIn(0.02f, 0.98f)
    }

    private fun dist(a: NormalizedPoint, b: NormalizedPoint): Float =
        hypot(a.x - b.x, a.y - b.y)
}
