package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.example.model.ControlMode
import com.example.model.EyeHeadMetrics
import com.example.model.FaceBoundingBox
import com.example.model.NormalizedPoint
import com.example.model.TrackedHandData
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlin.math.asin
import kotlin.math.atan2

/**
 * Dual-model simultaneous offline MediaPipe tracker!
 * Loads BOTH hand_landmarker.task AND face_landmarker.task so the system always
 * distinguishes Hand vs Eye vs Head accurately without cross-interference.
 */
class OfflineVisionTracker(
    private val context: Context,
    private val classifier: GestureClassifier,
    private val onCombinedFrame: (List<TrackedHandData>, EyeHeadMetrics, Long) -> Unit,
    private val onError: (String) -> Unit,
) {
    private var handLandmarker: HandLandmarker? = null
    private var faceLandmarker: FaceLandmarker? = null
    private var frameCounter = 0L

    @Volatile
    private var latestHands: List<TrackedHandData> = emptyList()
    @Volatile
    private var latestHandsMs: Long = 0L

    @Volatile
    private var latestFace: EyeHeadMetrics = EyeHeadMetrics(faceDetected = false)
    @Volatile
    private var latestFaceMs: Long = 0L

    fun ensureModelsLoaded() {
        try {
            if (handLandmarker == null) {
                initHandLandmarker(Delegate.CPU)
            }
            if (faceLandmarker == null) {
                initFaceLandmarker(Delegate.CPU)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing dual offline models", e)
            onError("Oflayn modellarni yuklashda xatolik: ${e.localizedMessage ?: "nomaʼlum"}")
        }
    }

    private fun initHandLandmarker(delegate: Delegate) {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .setDelegate(delegate)
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(2)
            .setMinHandDetectionConfidence(0.55f)
            .setMinHandPresenceConfidence(0.52f)
            .setMinTrackingConfidence(0.50f)
            .setResultListener { result: HandLandmarkerResult, _ ->
                val now = SystemClock.uptimeMillis()
                latestHands = result.landmarks().mapIndexed { idx, landmarks ->
                    val points = landmarks.map { NormalizedPoint(it.x(), it.y(), it.z()) }
                    val category = result.handednesses().getOrNull(idx)?.firstOrNull()
                    val isLeft = category?.categoryName().equals("Left", ignoreCase = true)
                    val score = category?.score() ?: 1f
                    TrackedHandData(
                        landmarks = points,
                        isLeft = isLeft,
                        pose = classifier.classifySingleHandPose(points),
                        confidence = score,
                    )
                }
                latestHandsMs = now
                emitCombined(now)
            }
            .setErrorListener { error ->
                Log.e(TAG, "HandLandmarker error: ${error.message}")
            }
            .build()

        handLandmarker = HandLandmarker.createFromOptions(context, options)
    }

    private fun initFaceLandmarker(delegate: Delegate) {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("face_landmarker.task")
            .setDelegate(delegate)
            .build()

        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumFaces(1)
            .setMinFaceDetectionConfidence(0.50f)
            .setMinFacePresenceConfidence(0.50f)
            .setMinTrackingConfidence(0.50f)
            .setOutputFaceBlendshapes(true)
            .setOutputFacialTransformationMatrixes(true)
            .setResultListener { result: FaceLandmarkerResult, _ ->
                val now = SystemClock.uptimeMillis()
                latestFace = extractEyeHeadMetrics(result)
                latestFaceMs = now
                emitCombined(now)
            }
            .setErrorListener { error ->
                Log.e(TAG, "FaceLandmarker error: ${error.message}")
            }
            .build()

        faceLandmarker = FaceLandmarker.createFromOptions(context, options)
    }

    private fun emitCombined(nowMs: Long) {
        // Expire stale detections so removed hands/faces clear promptly
        val freshHands = if (nowMs - latestHandsMs <= 550L) latestHands else emptyList()
        val freshFace = if (nowMs - latestFaceMs <= 650L) latestFace else EyeHeadMetrics(faceDetected = false)
        onCombinedFrame(freshHands, freshFace, nowMs)
    }

    private fun extractEyeHeadMetrics(result: FaceLandmarkerResult): EyeHeadMetrics {
        val landmarks = result.faceLandmarks().firstOrNull() ?: return EyeHeadMetrics(faceDetected = false)
        if (landmarks.size < 478) return EyeHeadMetrics(faceDetected = false)

        // Compute tight face bounding box for hand-over-face exclusion shield!
        var minX = 1f
        var minY = 1f
        var maxX = 0f
        var maxY = 0f
        // Sample every 6th landmark for speed (covers contour/forehead/chin cleanly)
        for (i in 0 until 468 step 6) {
            val pt = landmarks[i]
            if (pt.x() < minX) minX = pt.x()
            if (pt.y() < minY) minY = pt.y()
            if (pt.x() > maxX) maxX = pt.x()
            if (pt.y() > maxY) maxY = pt.y()
        }
        val faceBox = FaceBoundingBox(minX, minY, maxX, maxY)

        val blendMap = mutableMapOf<String, Float>()
        result.faceBlendshapes().orElse(emptyList()).firstOrNull()?.forEach { cat ->
            blendMap[cat.categoryName()] = cat.score()
        }

        val leftBlink = blendMap["eyeBlinkLeft"] ?: 0f
        val rightBlink = blendMap["eyeBlinkRight"] ?: 0f

        val lOuter = landmarks[33]
        val lInner = landmarks[133]
        val lTop = landmarks[159]
        val lBottom = landmarks[145]
        val lIris = landmarks[468]

        val rInner = landmarks[362]
        val rOuter = landmarks[263]
        val rTop = landmarks[386]
        val rBottom = landmarks[374]
        val rIris = landmarks[473]

        val lNormX = normalize(lIris.x(), minOf(lOuter.x(), lInner.x()), maxOf(lOuter.x(), lInner.x()))
        val lNormY = normalize(lIris.y(), minOf(lTop.y(), lBottom.y()), maxOf(lTop.y(), lBottom.y()))

        val rNormX = normalize(rIris.x(), minOf(rInner.x(), rOuter.x()), maxOf(rInner.x(), rOuter.x()))
        val rNormY = normalize(rIris.y(), minOf(rTop.y(), rBottom.y()), maxOf(rTop.y(), rBottom.y()))

        val irisAvgX = (lNormX + rNormX) * 0.5f
        val irisAvgY = (lNormY + rNormY) * 0.5f

        val lookLeft = ((blendMap["eyeLookOutLeft"] ?: 0f) + (blendMap["eyeLookInRight"] ?: 0f)) * 0.5f
        val lookRight = ((blendMap["eyeLookInLeft"] ?: 0f) + (blendMap["eyeLookOutRight"] ?: 0f)) * 0.5f
        val lookUp = ((blendMap["eyeLookUpLeft"] ?: 0f) + (blendMap["eyeLookUpRight"] ?: 0f)) * 0.5f
        val lookDown = ((blendMap["eyeLookDownLeft"] ?: 0f) + (blendMap["eyeLookDownRight"] ?: 0f)) * 0.5f

        val bsX = 0.5f + (lookRight - lookLeft) * 0.5f
        val bsY = 0.5f + (lookDown - lookUp) * 0.5f

        val fusedGazeX = (irisAvgX * 0.6f + bsX * 0.4f).coerceIn(0f, 1f)
        val fusedGazeY = (irisAvgY * 0.6f + bsY * 0.4f).coerceIn(0f, 1f)

        var yawDeg = 0f
        var pitchDeg = 0f
        var rollDeg = 0f
        val matrices = result.facialTransformationMatrixes().orElse(emptyList())
        val mat = matrices.firstOrNull()
        if (mat != null && mat.size >= 16) {
            val r00 = mat[0].toDouble()
            val r01 = mat[4].toDouble()
            val r02 = mat[8].toDouble()
            val r12 = mat[9].toDouble()
            val r22 = mat[10].toDouble()

            yawDeg = Math.toDegrees(asin(r02.coerceIn(-1.0, 1.0))).toFloat()
            pitchDeg = Math.toDegrees(atan2(-r12, r22)).toFloat()
            rollDeg = Math.toDegrees(atan2(-r01, r00)).toFloat()
        } else {
            val nose = landmarks[1]
            val eyeMidX = (lOuter.x() + rOuter.x()) * 0.5f
            val eyeMidY = (lOuter.y() + rOuter.y()) * 0.5f
            yawDeg = (nose.x() - eyeMidX) * 140f
            pitchDeg = (nose.y() - eyeMidY - 0.08f) * 140f
            rollDeg = Math.toDegrees(atan2((rOuter.y() - lOuter.y()).toDouble(), (rOuter.x() - lOuter.x()).toDouble())).toFloat()
        }

        return EyeHeadMetrics(
            faceDetected = true,
            faceBox = faceBox,
            gazeX = fusedGazeX,
            gazeY = fusedGazeY,
            leftIrisX = lIris.x(),
            leftIrisY = lIris.y(),
            rightIrisX = rIris.x(),
            rightIrisY = rIris.y(),
            leftBlinkScore = leftBlink,
            rightBlinkScore = rightBlink,
            headYawDeg = yawDeg,
            headPitchDeg = pitchDeg,
            headRollDeg = rollDeg,
        )
    }

    /**
     * Runs BOTH Hand and Face inference cleanly with smart cadence scheduling:
     * - AUTO mode: alternates Hand & Face every frame (15Hz each = ultra responsive & smooth!)
     * - Specific mode: runs primary model 2 out of 3 frames and secondary guard model 1 out of 3 frames!
     */
    fun analyzeFrame(imageProxy: ImageProxy, mode: ControlMode) {
        try {
            val rawBitmap = imageProxy.toBitmap()
            val matrix = Matrix().apply {
                postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
                postScale(-1f, 1f, rawBitmap.width * 0.5f, rawBitmap.height * 0.5f)
            }
            val rotated = Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                matrix,
                true,
            )
            if (rotated !== rawBitmap) rawBitmap.recycle()

            val mpImage = BitmapImageBuilder(rotated).build()
            val timestampMs = SystemClock.uptimeMillis()
            val step = frameCounter++

            val runHand = when (mode) {
                ControlMode.AUTO -> (step % 2L == 0L)
                ControlMode.HAND -> (step % 3L != 2L)
                ControlMode.EYE, ControlMode.HEAD -> (step % 3L == 2L)
            }

            if (runHand) {
                handLandmarker?.detectAsync(mpImage, timestampMs)
            } else {
                faceLandmarker?.detectAsync(mpImage, timestampMs)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Frame analysis error", e)
        } finally {
            imageProxy.close()
        }
    }

    private fun normalize(value: Float, minVal: Float, maxVal: Float): Float {
        val range = (maxVal - minVal).coerceAtLeast(0.001f)
        return ((value - minVal) / range).coerceIn(0f, 1f)
    }

    fun closeModels() {
        try {
            handLandmarker?.close()
        } catch (_: Exception) {
        }
        try {
            faceLandmarker?.close()
        } catch (_: Exception) {
        }
        handLandmarker = null
        faceLandmarker = null
    }

    companion object {
        private const val TAG = "OfflineVisionTracker"
    }
}
