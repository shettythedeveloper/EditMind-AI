package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_EDIT_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiAiRepository {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: com.google.firebase.ai.type.Content
    ): String {
        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    buffer.append(text)
                }
            }
            buffer.toString()
        }
    }

    private fun jsonPair(schema: Schema, maxTokens: Int = 4096): Pair<GenerativeModel, GenerativeModel> {
        fun build(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
        return build("gemini-4-hydrogen", ThinkingLevel.LOW) to
            build("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    // ---------------- 1. AI Photo Editing ----------------

    private val photoEditSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short punchy title for the edited look"),
            "filterPreset" to Schema.enumeration(
                values = FilterPreset.entries.map { it.displayName },
                description = "Closest matching built-in filter preset"
            ),
            "brightness" to Schema.double(description = "Normalized brightness shift between -0.25 and 0.25"),
            "contrast" to Schema.double(description = "Contrast multiplier between 0.85 and 1.45"),
            "saturation" to Schema.double(description = "Saturation multiplier between 0.6 and 1.45"),
            "warmth" to Schema.double(description = "Warmth shift between -0.3 and 0.35"),
            "vignette" to Schema.double(description = "Vignette intensity between 0.0 and 0.45"),
            "cropAdvice" to Schema.string(description = "Smart auto-crop framing advice"),
            "lightingNotes" to Schema.string(description = "Lighting, exposure, sharpness, and retouch adjustments"),
            "cutoutRecommendation" to Schema.string(description = "Background cleanup or subject cutout advice"),
            "styleMatchSummary" to Schema.string(description = "How the look was styled (or matched 1:1 to demo)")
        )
    )

    private val photoEditModels by lazy { jsonPair(photoEditSchema) }

    suspend fun analyzePhotoEdit(
        targetBitmap: Bitmap,
        demoBitmap: Bitmap?,
        goalHint: String
    ): AiPhotoEditPlan {
        val prompt = content {
            if (demoBitmap != null) {
                text("REFERENCE DEMO PHOTO (match its exact color grading, lighting, contrast, warmth, crop feel, and vibe 1:1):")
                image(demoBitmap)
                text("TARGET USER PHOTO TO RE-STYLE:")
                image(targetBitmap)
                text("Analyze both images and output a precise color-grading and retouch recipe that recreates the demo photo's look on the user photo. Extra hint: $goalHint")
            } else {
                text("TARGET USER PHOTO:")
                image(targetBitmap)
                text("Choose the best modern trending editorial photo editing style automatically. Recommend smart auto-crop, lighting/color correction, sharpness boost, retouching, and background cleanup. Hint: $goalHint")
            }
        }
        val raw = streamJson(photoEditModels.first, photoEditModels.second, prompt)
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty response.")
        val json = JSONObject(raw)
        return AiPhotoEditPlan(
            headline = json.optString("headline", "Editorial Glow"),
            filterPreset = json.optString("filterPreset", "Cinema Warm"),
            brightness = json.optDouble("brightness", 0.04).toFloat().coerceIn(-0.3f, 0.3f),
            contrast = json.optDouble("contrast", 1.15).toFloat().coerceIn(0.75f, 1.55f),
            saturation = json.optDouble("saturation", 1.12).toFloat().coerceIn(0.2f, 1.6f),
            warmth = json.optDouble("warmth", 0.1).toFloat().coerceIn(-0.4f, 0.4f),
            vignette = json.optDouble("vignette", 0.15).toFloat().coerceIn(0f, 0.5f),
            cropAdvice = json.optString("cropAdvice", "Center subject with rule-of-thirds headroom."),
            lightingNotes = json.optString("lightingNotes", "Balanced highlights and crisp micro-contrast."),
            cutoutRecommendation = json.optString("cutoutRecommendation", "Keep background with subtle depth blur."),
            styleMatchSummary = json.optString("styleMatchSummary", "Automatically graded for clean modern tone.")
        )
    }

    private val imageEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateRetouchedImage(
        targetBitmap: Bitmap,
        demoBitmap: Bitmap?,
        instruction: String
    ): Bitmap {
        val prompt = content {
            if (demoBitmap != null) {
                text("Reference style photo:")
                image(demoBitmap)
                text("Target photo to edit:")
                image(targetBitmap)
                text("Re-edit the target photo so its lighting, color grading, mood, and aesthetic closely match the reference style photo. Keep the target photo's subject identity intact. $instruction")
            } else {
                image(targetBitmap)
                text("Enhance this photo with professional color grading, balanced exposure, sharp clarity, clean background, and natural skin retouching. Keep the subject intact. $instruction")
            }
        }
        val response = withTimeout(IMAGE_EDIT_TIMEOUT_MS) {
            imageEditModel.generateContent(prompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image ?: throw IllegalStateException("No edited image was returned by the model.")
    }

    // ---------------- 2. AI Photo-to-Video Creator (Smart Music Sync) ----------------

    private val photoToVideoSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy montage title"),
            "selectedSongTitle" to Schema.enumeration(
                values = BuiltInMusicLibrary.tracks.map { it.title },
                description = "Best matching song from the built-in royalty-free library"
            ),
            "selectedMood" to Schema.string(description = "Detected mood such as Travel, Happy, Romantic, Party, Calm"),
            "bpm" to Schema.integer(description = "Beat-sync tempo BPM between 74 and 138"),
            "totalDurationSeconds" to Schema.integer(description = "Total video length between 12 and 60 seconds"),
            "transitionStyle" to Schema.enumeration(
                values = TransitionEffect.entries.map { it.label },
                description = "Primary transition style"
            ),
            "filterPreset" to Schema.enumeration(
                values = FilterPreset.entries.map { it.displayName },
                description = "Color grade preset"
            ),
            "motionDirections" to Schema.array(
                items = Schema.string(),
                description = "Ken Burns motion direction per photo (e.g., Slow Zoom In, Pan Left to Right)"
            ),
            "pacingNotes" to Schema.string(description = "How cuts align with the beat"),
            "styleMatchSummary" to Schema.string(description = "How style matches demo or auto-selected vibe")
        )
    )

    private val photoToVideoModels by lazy { jsonPair(photoToVideoSchema) }

    suspend fun planPhotoToVideo(
        photos: List<Bitmap>,
        demoFrame: Bitmap?,
        manualSong: String?
    ): AiPhotoToVideoPlan {
        val songDirective = if (manualSong.isNullOrBlank()) {
            "Automatically select the BEST matching song from: ${BuiltInMusicLibrary.tracks.joinToString { "${it.title} (${it.mood}, ${it.bpm} BPM)" }}."
        } else {
            "User manually chose the song '$manualSong'. Align BPM and beat pacing to it."
        }
        val prompt = content {
            if (demoFrame != null) {
                text("DEMO VIDEO REFERENCE FRAME (copy its exact color tone, pacing vibe, and framing):")
                image(demoFrame)
            }
            photos.take(6).forEachIndexed { i, bmp ->
                text("Photo ${i + 1}:")
                image(bmp)
            }
            text("Create a cohesive beat-synced Photo-to-Video montage plan for these ${photos.size} photos. $songDirective Return Ken Burns motion directions for each photo.")
        }
        val raw = streamJson(photoToVideoModels.first, photoToVideoModels.second, prompt)
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty montage plan.")
        val json = JSONObject(raw)
        val motionsArr = json.optJSONArray("motionDirections")
        val motions = if (motionsArr != null) {
            (0 until motionsArr.length()).map { motionsArr.optString(it, "Slow Zoom In") }
        } else listOf("Slow Zoom In", "Pan Right", "Zoom Out Pull")
        return AiPhotoToVideoPlan(
            title = json.optString("title", "Beat-Sync Montage"),
            selectedSongTitle = manualSong?.takeIf { it.isNotBlank() }
                ?: json.optString("selectedSongTitle", BuiltInMusicLibrary.tracks.first().title),
            selectedMood = json.optString("selectedMood", "Travel"),
            bpm = json.optInt("bpm", 118).coerceIn(74, 140),
            totalDurationSeconds = json.optInt("totalDurationSeconds", 18).coerceIn(8, 60),
            transitionStyle = json.optString("transitionStyle", TransitionEffect.ZOOM.label),
            filterPreset = json.optString("filterPreset", FilterPreset.CINEMATIC_WARM.displayName),
            motionDirections = motions,
            pacingNotes = json.optString("pacingNotes", "Cuts land squarely on downbeats."),
            styleMatchSummary = json.optString("styleMatchSummary", "Matched to detected scene mood.")
        )
    }

    // ---------------- 3. Guided Q&A AI Creator ----------------

    private val qaCreatorSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Ready-to-publish project title"),
            "mediaType" to Schema.enumeration(values = listOf("VIDEO", "PHOTO")),
            "aspectRatio" to Schema.enumeration(values = listOf("9:16", "16:9", "1:1")),
            "durationSeconds" to Schema.integer(description = "Recommended duration in seconds (0 for photo, 10..60 for video)"),
            "selectedSong" to Schema.enumeration(
                values = BuiltInMusicLibrary.tracks.map { it.title } + listOf("None"),
                description = "Auto-selected soundtrack"
            ),
            "filterPreset" to Schema.enumeration(
                values = FilterPreset.entries.map { it.displayName }
            ),
            "transitionStyle" to Schema.enumeration(
                values = TransitionEffect.entries.map { it.label }
            ),
            "scriptCaptions" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 short emotional/engaging on-screen captions in order"
            ),
            "editingDirection" to Schema.string(description = "Complete edit plan summarizing tone, pacing, color, and typography")
        )
    )

    private val qaCreatorModels by lazy { jsonPair(qaCreatorSchema) }

    suspend fun generateQaCreation(
        photos: List<Bitmap>,
        demoFrame: Bitmap?,
        targetType: String,
        purpose: String,
        audience: String,
        mood: String,
        durationChoice: String,
        aspectRatioChoice: String
    ): AiQaCreationPlan {
        val prompt = content {
            if (demoFrame != null) {
                text("DEMO REFERENCE STYLE (mirror its aesthetic and pacing):")
                image(demoFrame)
            }
            photos.take(4).forEachIndexed { idx, bmp ->
                text("Uploaded photo ${idx + 1}:")
                image(bmp)
            }
            text(
                """
                Zero-manual-selection creator request. Do NOT ask follow-up questions; deliver a complete ready-to-apply plan immediately.
                - Output type: $targetType
                - Purpose: $purpose
                - Audience: $audience
                - Mood / Message: $mood
                - Duration preference: $durationChoice
                - Aspect ratio preference: $aspectRatioChoice
                Pick the ideal song, filter preset, transitions, pacing, and on-screen script/captions automatically.
                """.trimIndent()
            )
        }
        val raw = streamJson(qaCreatorModels.first, qaCreatorModels.second, prompt)
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty Q&A creation plan.")
        val json = JSONObject(raw)
        val caps = json.optJSONArray("scriptCaptions")
        val captions = if (caps != null) {
            (0 until caps.length()).map { caps.optString(it) }.filter { it.isNotBlank() }
        } else listOf("Moments worth keeping", "Made just for you")
        return AiQaCreationPlan(
            projectTitle = json.optString("projectTitle", "$purpose Highlight"),
            mediaType = json.optString("mediaType", targetType),
            aspectRatio = json.optString("aspectRatio", if (aspectRatioChoice == "Let AI decide") "9:16" else aspectRatioChoice),
            durationSeconds = json.optInt("durationSeconds", if (targetType == "PHOTO") 0 else 18),
            selectedSong = json.optString("selectedSong", BuiltInMusicLibrary.tracks.first().title),
            filterPreset = json.optString("filterPreset", FilterPreset.GOLDEN_HOUR.displayName),
            transitionStyle = json.optString("transitionStyle", TransitionEffect.DISSOLVE.label),
            scriptCaptions = captions,
            editingDirection = json.optString("editingDirection", "Smooth emotional cuts with warm highlights.")
        )
    }

    // ---------------- 4. AI Edit Existing Video (Re-Edit & Upgrade) ----------------

    private val videoReEditSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Upgraded video cut headline"),
            "targetAspectRatio" to Schema.enumeration(values = listOf("9:16", "16:9", "1:1")),
            "trimSummary" to Schema.string(description = "Auto-trim silences and slow segments summary"),
            "reframeGuidance" to Schema.string(description = "Auto-reframe subject centering notes"),
            "colorGradeNotes" to Schema.string(description = "AI color grading recipe"),
            "noiseReductionNotes" to Schema.string(description = "Audio cleanup and vocal boost notes"),
            "highlightBeatCuts" to Schema.array(
                items = Schema.string(),
                description = "Timestamped beat-matched highlight cut suggestions"
            ),
            "autoCaptions" to Schema.array(
                items = Schema.string(),
                description = "Punchy timestamped subtitle lines"
            ),
            "filterPreset" to Schema.enumeration(
                values = FilterPreset.entries.map { it.displayName }
            ),
            "styleMatchSummary" to Schema.string(description = "Summary of upgrade or 1:1 demo match")
        )
    )

    private val videoReEditModels by lazy { jsonPair(videoReEditSchema) }

    suspend fun planVideoReEdit(
        videoFrame: Bitmap?,
        demoFrame: Bitmap?,
        selectedTools: List<String>,
        videoTitle: String,
        targetRatio: String
    ): AiVideoReEditPlan {
        val prompt = content {
            if (demoFrame != null) {
                text("DEMO VIDEO STYLE FRAME (match grading, pacing, and vibe):")
                image(demoFrame)
            }
            if (videoFrame != null) {
                text("KEYFRAME FROM USER'S EXISTING VIDEO:")
                image(videoFrame)
            }
            text(
                """
                Re-edit and upgrade the existing video "$videoTitle".
                Requested smart tools: ${selectedTools.joinToString(", ")}.
                Target aspect ratio: $targetRatio.
                Provide actionable auto-trim, auto-reframe, color grading, audio noise reduction, highlight beat cuts, and crisp timestamped captions.
                """.trimIndent()
            )
        }
        val raw = streamJson(videoReEditModels.first, videoReEditModels.second, prompt)
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty video re-edit plan.")
        val json = JSONObject(raw)
        val cutsArr = json.optJSONArray("highlightBeatCuts")
        val capsArr = json.optJSONArray("autoCaptions")
        return AiVideoReEditPlan(
            headline = json.optString("headline", "Pro Upgraded Cut"),
            targetAspectRatio = json.optString("targetAspectRatio", targetRatio),
            trimSummary = json.optString("trimSummary", "Tightened dead pauses and slow intro."),
            reframeGuidance = json.optString("reframeGuidance", "Centered primary subject for vertical crop."),
            colorGradeNotes = json.optString("colorGradeNotes", "Lifted midtones with cinematic contrast."),
            noiseReductionNotes = json.optString("noiseReductionNotes", "Reduced room hiss and boosted voice presence."),
            highlightBeatCuts = if (cutsArr != null) (0 until cutsArr.length()).map { cutsArr.optString(it) } else listOf("00:00 - Hook zoom", "00:04 - Peak action cut"),
            autoCaptions = if (capsArr != null) (0 until capsArr.length()).map { capsArr.optString(it) } else listOf("00:00 Let's jump right into it."),
            filterPreset = json.optString("filterPreset", FilterPreset.CRISP_HDR.displayName),
            styleMatchSummary = json.optString("styleMatchSummary", "Upgraded for sharp social retention.")
        )
    }

    // ---------------- Manual Studio: AI Auto-Captions ----------------

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 short rhythmic on-screen captions matching the scene"
            )
        )
    )

    private val captionModels by lazy { jsonPair(captionsSchema, maxTokens = 2048) }

    suspend fun generateAutoCaptions(projectTitle: String, clipLabels: List<String>, mood: String): List<String> {
        val prompt = content {
            text("Generate 4 short, engaging video subtitle captions (max 6 words each) for a video titled '$projectTitle' with clips: ${clipLabels.joinToString(", ")}. Mood: $mood.")
        }
        val raw = streamJson(captionModels.first, captionModels.second, prompt)
        if (raw.isBlank()) throw IllegalStateException("No captions returned.")
        val arr = JSONObject(raw).optJSONArray("captions") ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }
}
