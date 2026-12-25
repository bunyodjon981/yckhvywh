package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class ControlMode(
    val id: String,
    val titleUz: String,
    val shortTitleUz: String,
    val subtitleUz: String,
    @DrawableRes val bannerRes: Int,
) {
    AUTO(
        id = "auto",
        titleUz = "Aqlli ajratish (Avto)",
        shortTitleUz = "Avto",
        subtitleUz = "Qoʻl, koʻz va boshni bir-biridan oʻzi ajratib xatosiz boshqaradi",
        bannerRes = R.drawable.img_hand_banner,
    ),
    HAND(
        id = "hand",
        titleUz = "Qoʻl ishoralari",
        shortTitleUz = "Qoʻl",
        subtitleUz = "Bir va ikkala qoʻl orqali ekranga tegmasdan boshqarish",
        bannerRes = R.drawable.img_hand_banner,
    ),
    EYE(
        id = "eye",
        titleUz = "Koʻz bilan boshqarish",
        shortTitleUz = "Koʻz",
        subtitleUz = "Faqat koʻz nigohi bilan sichqoncha, yumib ochish bilan bosish",
        bannerRes = R.drawable.img_eye_banner,
    ),
    HEAD(
        id = "head",
        titleUz = "Bosh ishoralari",
        shortTitleUz = "Bosh",
        subtitleUz = "Boshni burish va egish bilan tez navigatsiya va skroll",
        bannerRes = R.drawable.img_head_banner,
    );

    companion object {
        fun fromId(id: String?): ControlMode = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class ActiveInputSource(val labelUz: String, val badgeUz: String) {
    NONE("Kutilmoqda...", "KUTISH"),
    HAND("Qoʻl aniqlandi", "QOʻL"),
    EYE("Koʻz nigohi", "KOʻZ"),
    HEAD("Bosh harakati", "BOSH"),
}

enum class HandPoseType(val labelUz: String) {
    NONE("Qoʻl koʻrinmadi"),
    INDEX_POINT("Koʻrsatkich — Sichqoncha"),
    PINCH("Chimchilash — Bosish"),
    PEACE("Ikki barmoq — Skroll"),
    THREE_FINGERS("Uch barmoq — Oxirgi ilovalar"),
    FIST("Musht — Orqaga"),
    OPEN_PALM("Ochiq kaft — Bosh ekran"),
    THUMBS_UP("Bosh barmoq — Tasdiqlash"),
}

enum class ActiveGestureAction(val labelUz: String) {
    NONE(""),
    CLICK("Bosildi"),
    LONG_PRESS("Uzoq bosildi"),
    SCROLL_UP("Yuqoriga surildi"),
    SCROLL_DOWN("Pastga surildi"),
    BACK("Orqaga"),
    HOME("Bosh ekran"),
    RECENTS("Oxirgi ilovalar"),
    NOTIFICATIONS("Bildirishnomalar"),
    ZOOM_IN("Kattalashtirildi"),
    ZOOM_OUT("Kichraytirildi"),
    SCREENSHOT("Skrinshot"),
    PAUSE("Pauza"),
    RESUME("Davom ettirildi"),
    SWIPE_LEFT("Chapga surildi"),
    SWIPE_RIGHT("Oʻngga surildi"),
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
)

data class FaceBoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun expanded(padX: Float, padY: Float): FaceBoundingBox = FaceBoundingBox(
        left = (left - padX).coerceIn(0f, 1f),
        top = (top - padY).coerceIn(0f, 1f),
        right = (right + padX).coerceIn(0f, 1f),
        bottom = (bottom + padY).coerceIn(0f, 1f),
    )

    fun contains(x: Float, y: Float): Boolean = x in left..right && y in top..bottom

    fun overlaps(other: FaceBoundingBox): Boolean =
        left < other.right && right > other.left && top < other.bottom && bottom > other.top
}

data class TrackedHandData(
    val landmarks: List<NormalizedPoint>,
    val isLeft: Boolean,
    val pose: HandPoseType,
    val confidence: Float = 1f,
    val isOverlappingFace: Boolean = false,
)

data class EyeHeadMetrics(
    val faceDetected: Boolean = false,
    val faceBox: FaceBoundingBox? = null,
    val gazeX: Float = 0.5f,
    val gazeY: Float = 0.5f,
    val leftIrisX: Float = 0.5f,
    val leftIrisY: Float = 0.5f,
    val rightIrisX: Float = 0.5f,
    val rightIrisY: Float = 0.5f,
    val leftBlinkScore: Float = 0f,
    val rightBlinkScore: Float = 0f,
    val headYawDeg: Float = 0f,
    val headPitchDeg: Float = 0f,
    val headRollDeg: Float = 0f,
    val isHeadMovingFast: Boolean = false,
)

data class TrackingTelemetry(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val activeMode: ControlMode = ControlMode.AUTO,
    val lockedSource: ActiveInputSource = ActiveInputSource.NONE,
    val conflictGuardActive: Boolean = false,
    val conflictGuardLabelUz: String = "",
    val fps: Int = 0,
    val handsCount: Int = 0,
    val activePoseLabel: String = "Kutilmoqda...",
    val lastAction: ActiveGestureAction = ActiveGestureAction.NONE,
    val lastActionTimestampMs: Long = 0L,
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val clickPulseTimestampMs: Long = 0L,
    val holdProgress: Float = 0f,
    val trackedHands: List<TrackedHandData> = emptyList(),
    val eyeHead: EyeHeadMetrics = EyeHeadMetrics(),
    val statusErrorUz: String? = null,
)

data class PermissionStatus(
    val cameraGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationGranted: Boolean = true,
) {
    val allCoreGranted: Boolean
        get() = cameraGranted && overlayGranted && accessibilityEnabled
}

data class UserSettings(
    val cursorSensitivity: Float = 1.35f,
    val smoothingFactor: Float = 0.28f,
    val previewScale: Float = 1.0f,
    val cursorSizeDp: Float = 26f,
    val showHandsOnScreen: Boolean = true,
    val autoMinimizeOnReady: Boolean = true,
    val blinkSensitivity: Float = 0.48f,
    val doubleBlinkWindowMs: Int = 600,
    val eyeGainX: Float = 2.6f,
    val eyeGainY: Float = 2.8f,
    val eyeOffsetX: Float = 0f,
    val eyeOffsetY: Float = 0f,
    val headDeadZoneDeg: Float = 9f,
    val headTurnTriggerDeg: Float = 23f,
    val hapticFeedback: Boolean = true,
    // Anti-conflict & auto-separation protection toggles
    val ignoreHandOverFace: Boolean = true,
    val lockEyeDuringHeadMove: Boolean = true,
    val suppressHeadWhenHandVisible: Boolean = true,
    val antiJumpMaxStep: Float = 0.085f,
)

data class GestureGuideItem(
    val id: String,
    val titleUz: String,
    val gestureUz: String,
    val resultUz: String,
    val badgeUz: String,
    val group: GestureGroup,
    val symbolKey: String,
)

enum class GestureGroup(val titleUz: String) {
    SMART_AUTO("Aqlli ajratish (Avto himoya)"),
    ONE_HAND("Bir qoʻl ishoralari"),
    TWO_HANDS("Ikkala qoʻl ishoralari"),
    EYE_GAZE("Koʻz nigohi va yumib ochish"),
    HEAD_POSE("Bosh harakatlari"),
}

object GestureGuides {
    val autoSeparationItems = listOf(
        GestureGuideItem(
            id = "auto_hand_priority",
            titleUz = "Qoʻl koʻrinsa — faqat qoʻl ishlaydi",
            gestureUz = "Qoʻlingizni yuzdan tashqarida kameraga koʻrsating",
            resultUz = "Koʻz va bosh vaqtincha bloklanadi, xatosiz qoʻl boshqaruvi yoqiladi",
            badgeUz = "1-ustuvorlik",
            group = GestureGroup.SMART_AUTO,
            symbolKey = "point",
        ),
        GestureGuideItem(
            id = "auto_face_shield",
            titleUz = "Yuz zonasi himoyasi",
            gestureUz = "Qoʻlingiz yuz, koʻzoynak yoki iyagingizga tegib qolsa",
            resultUz = "Ilova buni ishora deb qabul qilmaydi — tasodifiy bosish boʻlmaydi",
            badgeUz = "Himoya",
            group = GestureGroup.SMART_AUTO,
            symbolKey = "palm",
        ),
        GestureGuideItem(
            id = "auto_head_lock",
            titleUz = "Bosh qimirlasa — koʻz qulflanadi",
            gestureUz = "Boshingizni burib yoki qimirlatib yuborsangiz",
            resultUz = "Koʻz kursori sakrab ketmaydi; bosh oʻz yoʻnalishida alohida boshqaradi",
            badgeUz = "2-ustuvorlik",
            group = GestureGroup.SMART_AUTO,
            symbolKey = "head_move",
        ),
        GestureGuideItem(
            id = "auto_eye_pure",
            titleUz = "Bosh tinch tursa — sof koʻz nigohi",
            gestureUz = "Qoʻl tushirilgan va bosh sokin turganida koʻz bilan qarang",
            resultUz = "Sichqoncha faqat koʻz qorachigʻiga ergashadi (1x yumish — bosish, 2x — orqaga)",
            badgeUz = "3-ustuvorlik",
            group = GestureGroup.SMART_AUTO,
            symbolKey = "eye_gaze",
        ),
    )

    val oneHandItems = listOf(
        GestureGuideItem(
            id = "h1_point",
            titleUz = "Sichqonchani yurish",
            gestureUz = "Koʻrsatkich barmoqni yuqoriga koʻtaring",
            resultUz = "Ekrandagi kursor barmogʻingiz bilan silliq harakatlanadi",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "point",
        ),
        GestureGuideItem(
            id = "h1_pinch",
            titleUz = "Bosish / Ilovani ochish",
            gestureUz = "Bosh va koʻrsatkich barmoq uchini birlashtiring (chimchilash)",
            resultUz = "Kursor turgan joyga bir marta bosadi, ilovalarni ochadi",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "pinch",
        ),
        GestureGuideItem(
            id = "h1_peace",
            titleUz = "Sahifani varaqlash (Skroll)",
            gestureUz = "Koʻrsatkich va oʻrta barmoqni (V) koʻrsatib yuqori/pastga suring",
            resultUz = "Ekranni yuqoriga yoki pastga ravon aylantiradi",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "peace",
        ),
        GestureGuideItem(
            id = "h1_fist",
            titleUz = "Orqaga qaytish",
            gestureUz = "Qoʻlingizni musht qilib 0.5 soniya ushlab turing",
            resultUz = "Bir qadam orqaga qaytadi (Back tugmasi)",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "fist",
        ),
        GestureGuideItem(
            id = "h1_three",
            titleUz = "Oxirgi ilovalar",
            gestureUz = "Uchta barmoqni (koʻrsatkich, oʻrta, nomsiz) koʻtaring",
            resultUz = "Ochib qoʻyilgan ilovalar roʻyxatini koʻrsatadi",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "three",
        ),
        GestureGuideItem(
            id = "h1_palm",
            titleUz = "Bosh ekranga chiqish",
            gestureUz = "Ochiq kaftni (5 barmoq) 0.9 soniya koʻrsating",
            resultUz = "Istalgan ilovadan Bosh ekranga chiqaradi (Home)",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "palm",
        ),
        GestureGuideItem(
            id = "h1_thumb",
            titleUz = "Tasdiqlash (OK)",
            gestureUz = "Bosh barmoqni yuqoriga koʻtaring",
            resultUz = "Kursor turgan tugmani tasdiqlab bosadi",
            badgeUz = "1 qoʻl",
            group = GestureGroup.ONE_HAND,
            symbolKey = "thumb",
        ),
    )

    val twoHandItems = listOf(
        GestureGuideItem(
            id = "h2_zoom",
            titleUz = "Kattalashtirish / Kichraytirish",
            gestureUz = "Ikkala qoʻlda chimchilab qoʻllarni uzoqlashtiring yoki yaqinlashtiring",
            resultUz = "Rasm, xarita va veb-sahifalarni haqiqiy zoom qiladi",
            badgeUz = "2 qoʻl",
            group = GestureGroup.TWO_HANDS,
            symbolKey = "zoom",
        ),
        GestureGuideItem(
            id = "h2_dual_pointer",
            titleUz = "Aniq ikki qoʻl rejimi",
            gestureUz = "Ikkala koʻrsatkich barmoqni kameraga koʻrsating",
            resultUz = "Ikkala qoʻlingiz ham telefon ekranida jonli koʻrinadi",
            badgeUz = "2 qoʻl",
            group = GestureGroup.TWO_HANDS,
            symbolKey = "dual_pointer",
        ),
        GestureGuideItem(
            id = "h2_swipe",
            titleUz = "Chap / Oʻngga surish",
            gestureUz = "Ikkala qoʻlni bir vaqtda chapga yoki oʻngga harakatlantiring",
            resultUz = "Ilovalar yoki suratlar orasida tez oʻtadi",
            badgeUz = "2 qoʻl",
            group = GestureGroup.TWO_HANDS,
            symbolKey = "swipe_both",
        ),
        GestureGuideItem(
            id = "h2_palms_pause",
            titleUz = "Pauza / Davom ettirish",
            gestureUz = "Ikkala kaftni ochib 1 soniya ushlab turing",
            resultUz = "Vaqtincha kuzatuvni toʻxtatadi yoki qayta yoqadi",
            badgeUz = "2 qoʻl",
            group = GestureGroup.TWO_HANDS,
            symbolKey = "two_palms",
        ),
        GestureGuideItem(
            id = "h2_notif",
            titleUz = "Bildirishnomalar paneli",
            gestureUz = "Ikkala kaftni kameraga yaqin birlashtiring",
            resultUz = "Yuqoridagi bildirishnomalar pardasini tortib ochadi",
            badgeUz = "2 qoʻl",
            group = GestureGroup.TWO_HANDS,
            symbolKey = "clap",
        ),
    )

    val eyeItems = listOf(
        GestureGuideItem(
            id = "e_gaze",
            titleUz = "Faqat koʻz bilan boshqarish",
            gestureUz = "Boshni qimirlatmasdan koʻzingiz bilan ekranning kerakli joyiga qarang",
            resultUz = "Sichqoncha koʻz qorachigʻingiz yoʻnalishiga qarab silliq yuradi",
            badgeUz = "Nigoh",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "eye_gaze",
        ),
        GestureGuideItem(
            id = "e_blink_1",
            titleUz = "Bosish / Ilovani ochish",
            gestureUz = "Kerakli ilova ustida koʻzni 1 marta yumib oching",
            resultUz = "Darhol oʻsha ilova yoki tugmani bosib ochadi",
            badgeUz = "1x yumish",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "blink_1",
        ),
        GestureGuideItem(
            id = "e_blink_2",
            titleUz = "Orqaga qaytish",
            gestureUz = "Koʻzni tez 2 marta yumib oching",
            resultUz = "Ilova ichida bitta orqaga qaytadi (Back)",
            badgeUz = "2x yumish",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "blink_2",
        ),
        GestureGuideItem(
            id = "e_long_blink",
            titleUz = "Bosh ekranga chiqish",
            gestureUz = "Koʻzingizni 0.9 soniya yumib turing",
            resultUz = "Bosh ekranga qaytadi (Home)",
            badgeUz = "Uzoq yumish",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "long_blink",
        ),
        GestureGuideItem(
            id = "e_wink_left",
            titleUz = "Pastga varaqlash",
            gestureUz = "Faqat chap koʻzni qisib oching",
            resultUz = "Ekranni pastga skroll qiladi",
            badgeUz = "Chap qisish",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "wink_l",
        ),
        GestureGuideItem(
            id = "e_wink_right",
            titleUz = "Yuqoriga varaqlash",
            gestureUz = "Faqat oʻng koʻzni qisib oching",
            resultUz = "Ekranni yuqoriga skroll qiladi",
            badgeUz = "Oʻng qisish",
            group = GestureGroup.EYE_GAZE,
            symbolKey = "wink_r",
        ),
    )

    val headItems = listOf(
        GestureGuideItem(
            id = "hd_cursor",
            titleUz = "Sichqonchani boshqarish",
            gestureUz = "Boshingizni yengil chap/oʻng va yuqori/pastga buring",
            resultUz = "Kursor bosh burchagingizga mos ravishda aniq harakatlanadi",
            badgeUz = "Bosh",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_move",
        ),
        GestureGuideItem(
            id = "hd_nod",
            titleUz = "Bosish / Ochish",
            gestureUz = "Boshingizni pastga tez bir marta egib koʻtaring (bosh irgʻash)",
            resultUz = "Kursor turgan elementni bosadi",
            badgeUz = "Irgʻash",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_nod",
        ),
        GestureGuideItem(
            id = "hd_turn_left",
            titleUz = "Orqaga qaytish",
            gestureUz = "Boshni chap tomonga keskin burib ushlab turing",
            resultUz = "Bir qadam orqaga qaytadi (Back)",
            badgeUz = "Chapga burish",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_left",
        ),
        GestureGuideItem(
            id = "hd_turn_right",
            titleUz = "Oxirgi ilovalar",
            gestureUz = "Boshni oʻng tomonga burib ushlab turing",
            resultUz = "Oxirgi ochilgan ilovalar oynasini chiqaradi",
            badgeUz = "Oʻngga burish",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_right",
        ),
        GestureGuideItem(
            id = "hd_tilt_left",
            titleUz = "Bosh ekran (Home)",
            gestureUz = "Boshni chap yelkaga yengil egib turing",
            resultUz = "Bosh ekranga chiqaradi",
            badgeUz = "Chap egish",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_tilt_l",
        ),
        GestureGuideItem(
            id = "hd_tilt_right",
            titleUz = "Pastga / Yuqoriga skroll",
            gestureUz = "Boshni oʻng yelkaga egib ushlab turing",
            resultUz = "Bildirishnomalarni ochadi yoki sahifani aylantiradi",
            badgeUz = "Oʻng egish",
            group = GestureGroup.HEAD_POSE,
            symbolKey = "head_tilt_r",
        ),
    )

    fun itemsForMode(mode: ControlMode): List<GestureGuideItem> = when (mode) {
        ControlMode.AUTO -> autoSeparationItems + oneHandItems.take(2) + eyeItems.take(3) + headItems.take(2)
        ControlMode.HAND -> oneHandItems + twoHandItems
        ControlMode.EYE -> eyeItems
        ControlMode.HEAD -> headItems
    }
}
