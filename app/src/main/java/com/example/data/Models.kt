package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- Firestore Models (1:1 parity with firestore.rules) ----------------

enum class ProjectMode(val label: String) {
    MANUAL("Manual Studio"),
    AI_PHOTO("AI Photo"),
    AI_PHOTO_TO_VIDEO("AI Photo-to-Video"),
    AI_QA_CREATOR("Guided Q&A"),
    AI_VIDEO_REEDIT("AI Video Re-Edit")
}

enum class MediaType { PHOTO, VIDEO }
enum class ProjectStatus { DRAFT, READY, EXPORTED }
enum class TemplateSourceType { JSON, XML, LINK, CUSTOM }

@Keep
@IgnoreExtraProperties
data class EditProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Edit",
    val mode: String = ProjectMode.MANUAL.name,
    val mediaType: String = MediaType.VIDEO.name,
    val aspectRatio: String = "9:16",
    val resolution: String = "1080p",
    val durationSeconds: Long = 15L,
    val filterPreset: String = "Original",
    val status: String = ProjectStatus.DRAFT.name,
    val summary: String = "",
    val aiPlanText: String = "",
    val musicTrack: String = "",
    val demoUsed: Boolean = false,
    val qaPurpose: String = "",
    val qaAudience: String = "",
    val qaMood: String = "",
    val mediaCount: Long = 1L,
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val thumbnailKey: String = "hero",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Reels",
    val sourceType: String = TemplateSourceType.JSON.name,
    val aspectRatio: String = "9:16",
    val durationSeconds: Long = 15L,
    val filterPreset: String = "Cinematic Warm",
    val transitionStyle: String = "Smooth Dissolve",
    val musicMood: String = "Upbeat",
    val sourceReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreference(
    @DocumentId val id: String = "",
    val userId: String = "",
    val defaultAspectRatio: String = "9:16",
    val defaultResolution: String = "1080p",
    val autoCaptionsEnabled: Boolean = true,
    val watermarkFree: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectTitle: String = "",
    val format: String = "MP4",
    val resolution: String = "1080p",
    val aspectRatio: String = "9:16",
    val savedUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// ---------------- Safe Enum Helpers ----------------

fun safeProjectMode(raw: String): ProjectMode =
    enumValues<ProjectMode>().firstOrNull { it.name == raw } ?: ProjectMode.MANUAL

fun safeProjectStatus(raw: String): ProjectStatus =
    enumValues<ProjectStatus>().firstOrNull { it.name == raw } ?: ProjectStatus.DRAFT

// ---------------- UI / Editor State Models ----------------

data class StudioTemplate(
    val id: String,
    val name: String,
    val category: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val filterPreset: String,
    val transitionStyle: String,
    val musicMood: String,
    val thumbnailKey: String,
    val clipCount: Int,
    val isCustom: Boolean = false
)

enum class FilterPreset(
    val displayName: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val vignette: Float
) {
    ORIGINAL("Original", 0f, 1.0f, 1.0f, 0f, 0f),
    CINEMATIC_WARM("Cinema Warm", 0.04f, 1.16f, 1.18f, 0.25f, 0.25f),
    TEAL_ORANGE("Teal & Amber", 0.02f, 1.22f, 1.25f, 0.18f, 0.30f),
    CYBER_NEON("Cyber Neon", -0.02f, 1.30f, 1.42f, -0.22f, 0.28f),
    VINTAGE_FILM("Vintage 90s", 0.06f, 0.96f, 0.80f, 0.22f, 0.38f),
    MOODY_NOIR("Moody Noir", -0.05f, 1.38f, 0.05f, 0f, 0.42f),
    SOFT_PASTEL("Soft Pastel", 0.10f, 0.92f, 0.86f, 0.08f, 0.08f),
    CRISP_HDR("Crisp HDR", 0.05f, 1.26f, 1.22f, 0.0f, 0.12f),
    GOLDEN_HOUR("Golden Hour", 0.07f, 1.10f, 1.28f, 0.35f, 0.18f),
    RETRO_VHS("Retro VHS", 0.03f, 1.08f, 1.15f, -0.10f, 0.45f)
}

enum class MaskShape(val label: String) {
    NONE("None"),
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    CINEMA_BARS("2.39:1"),
    DIAMOND("Diamond")
}

enum class TransitionEffect(val label: String) {
    CUT("Hard Cut"),
    DISSOLVE("Dissolve"),
    ZOOM("Zoom Pull"),
    FLASH("Beat Flash"),
    SLIDE("Whip Slide"),
    GLITCH("Glitch"),
    BLUR("Blur Fade")
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val mood: String,
    val bpm: Int,
    val durationSec: Int,
    val baseFreqHz: Double
)

object BuiltInMusicLibrary {
    val tracks = listOf(
        MusicTrack("m1", "Sunset Horizon", "EditFlow Beats", "Travel", 112, 30, 261.63),
        MusicTrack("m2", "Neon Pulse", "EditFlow Beats", "Energetic", 128, 25, 293.66),
        MusicTrack("m3", "Velvet Memory", "Lofi Atelier", "Emotional", 82, 40, 220.0),
        MusicTrack("m4", "Birthday Spark", "Pop Wave", "Happy", 120, 20, 329.63),
        MusicTrack("m5", "Golden Romance", "Strings Lab", "Romantic", 90, 35, 246.94),
        MusicTrack("m6", "Launch Day", "Corp Studio", "Professional", 108, 30, 277.18),
        MusicTrack("m7", "Midnight Rush", "Trapline", "Party", 138, 20, 196.0),
        MusicTrack("m8", "Quiet Morning", "Ambient Co", "Calm", 74, 45, 207.65),
        MusicTrack("m9", "Giggle Bounce", "Funky Toybox", "Funny", 118, 22, 349.23),
        MusicTrack("m10", "Polaroid Days", "Tape Deck", "Nostalgic", 86, 32, 233.08)
    )
}

data class TimelineClip(
    val id: String,
    val label: String,
    val thumbnailKey: String,
    val uriString: String? = null,
    val durationSec: Float = 4f,
    val speed: Float = 1.0f,
    val speedCurve: String = "Linear",
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val transition: TransitionEffect = TransitionEffect.DISSOLVE
)

data class TextOverlay(
    val id: String,
    val text: String,
    val fontStyle: String = "Bold",
    val animation: String = "Pop In",
    val positionY: Float = 0.78f,
    val startSec: Float = 0f,
    val endSec: Float = 4f,
    val isCaption: Boolean = false
)

data class AudioClip(
    val id: String,
    val title: String,
    val isVoiceover: Boolean = false,
    val volume: Float = 0.85f,
    val fadeIn: Boolean = true,
    val fadeOut: Boolean = true,
    val durationSec: Float = 15f
)

data class ColorAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 1.0f,
    val saturation: Float = 1.0f,
    val exposure: Float = 0f,
    val sharpness: Float = 0f,
    val vignette: Float = 0f,
    val hueShift: Float = 0f,
    val warmth: Float = 0f,
    val effect: String = "None",
    val rotationDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val chromaKeyEnabled: Boolean = false,
    val aiCutoutEnabled: Boolean = false,
    val pipEnabled: Boolean = false,
    val keyframeZoom: Boolean = false,
    val maskShape: MaskShape = MaskShape.NONE
)

data class EditorSnapshot(
    val clips: List<TimelineClip>,
    val overlays: List<TextOverlay>,
    val stickers: List<String>,
    val adjustments: ColorAdjustments,
    val filterPreset: FilterPreset
)

// ---------------- Structured AI Output Models ----------------

data class AiPhotoEditPlan(
    val headline: String,
    val filterPreset: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val vignette: Float,
    val cropAdvice: String,
    val lightingNotes: String,
    val cutoutRecommendation: String,
    val styleMatchSummary: String
)

data class AiPhotoToVideoPlan(
    val title: String,
    val selectedSongTitle: String,
    val selectedMood: String,
    val bpm: Int,
    val totalDurationSeconds: Int,
    val transitionStyle: String,
    val filterPreset: String,
    val motionDirections: List<String>,
    val pacingNotes: String,
    val styleMatchSummary: String
)

data class AiQaCreationPlan(
    val projectTitle: String,
    val mediaType: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val selectedSong: String,
    val filterPreset: String,
    val transitionStyle: String,
    val scriptCaptions: List<String>,
    val editingDirection: String
)

data class AiVideoReEditPlan(
    val headline: String,
    val targetAspectRatio: String,
    val trimSummary: String,
    val reframeGuidance: String,
    val colorGradeNotes: String,
    val noiseReductionNotes: String,
    val highlightBeatCuts: List<String>,
    val autoCaptions: List<String>,
    val filterPreset: String,
    val styleMatchSummary: String
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
