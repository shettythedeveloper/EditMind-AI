package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiPhotoEditPlan
import com.example.data.AiPhotoToVideoPlan
import com.example.data.AiQaCreationPlan
import com.example.data.AiVideoReEditPlan
import com.example.data.AudioClip
import com.example.data.BuiltInMusicLibrary
import com.example.data.ColorAdjustments
import com.example.data.CustomTemplate
import com.example.data.EditProject
import com.example.data.EditorSnapshot
import com.example.data.ExportRecord
import com.example.data.FilterPreset
import com.example.data.FirestoreRepository
import com.example.data.GeminiAiRepository
import com.example.data.MediaType
import com.example.data.MediaUtils
import com.example.data.ProjectMode
import com.example.data.ProjectStatus
import com.example.data.StudioTemplate
import com.example.data.TemplateSourceType
import com.example.data.TextOverlay
import com.example.data.TimelineClip
import com.example.data.TransitionEffect
import com.example.data.UiState
import com.example.data.UserPreference
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private const val TAG = "StudioViewModel"

class StudioViewModel(
    private val repo: FirestoreRepository,
    private val aiRepo: GeminiAiRepository
) : ViewModel() {

    // ---------------- Firestore Observed State (Two-tier CancellationException unwrap) ----------------

    val projectsState: StateFlow<UiState<List<EditProject>>> = repo.observeProjects()
        .map<List<EditProject>, UiState<List<EditProject>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load projects."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customTemplatesState: StateFlow<UiState<List<CustomTemplate>>> = repo.observeCustomTemplates()
        .map<List<CustomTemplate>, UiState<List<CustomTemplate>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load custom templates."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val preferencesState: StateFlow<UserPreference?> = repo.observePreferences()
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val exportHistoryState: StateFlow<UiState<List<ExportRecord>>> = repo.observeExportHistory()
        .map<List<ExportRecord>, UiState<List<ExportRecord>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load export history."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // ---------------- Global Feedback Banner ----------------

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // ---------------- Manual Studio State ----------------

    private val _editorProjectId = MutableStateFlow("")
    val editorProjectId: StateFlow<String> = _editorProjectId.asStateFlow()

    private val _editorTitle = MutableStateFlow("Sunset Coastal Cut")
    val editorTitle: StateFlow<String> = _editorTitle.asStateFlow()

    private val _aspectRatio = MutableStateFlow("9:16")
    val aspectRatio: StateFlow<String> = _aspectRatio.asStateFlow()

    private val _resolution = MutableStateFlow("1080p")
    val resolution: StateFlow<String> = _resolution.asStateFlow()

    private val _clips = MutableStateFlow(
        listOf(
            TimelineClip("c1", "Clip 1 · Cliffs", "sunset", durationSec = 4.5f),
            TimelineClip("c2", "Clip 2 · Night", "neon", durationSec = 3.5f, transition = TransitionEffect.FLASH),
            TimelineClip("c3", "Clip 3 · Rooftop", "portrait", durationSec = 4.0f, transition = TransitionEffect.ZOOM)
        )
    )
    val clips: StateFlow<List<TimelineClip>> = _clips.asStateFlow()

    private val _selectedClipIndex = MutableStateFlow(0)
    val selectedClipIndex: StateFlow<Int> = _selectedClipIndex.asStateFlow()

    private val _overlays = MutableStateFlow(
        listOf(
            TextOverlay("t1", "Golden Hour", fontStyle = "Display", animation = "Pop In", startSec = 0f, endSec = 4f)
        )
    )
    val overlays: StateFlow<List<TextOverlay>> = _overlays.asStateFlow()

    private val _stickers = MutableStateFlow(listOf("✨", "🎬"))
    val stickers: StateFlow<List<String>> = _stickers.asStateFlow()

    private val _audioClips = MutableStateFlow(
        listOf(
            AudioClip("a1", BuiltInMusicLibrary.tracks.first().title, isVoiceover = false, volume = 0.85f, durationSec = 12f)
        )
    )
    val audioClips: StateFlow<List<AudioClip>> = _audioClips.asStateFlow()

    private val _adjustments = MutableStateFlow(ColorAdjustments())
    val adjustments: StateFlow<ColorAdjustments> = _adjustments.asStateFlow()

    private val _activeFilter = MutableStateFlow(FilterPreset.ORIGINAL)
    val activeFilter: StateFlow<FilterPreset> = _activeFilter.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadSec = MutableStateFlow(0f)
    val playheadSec: StateFlow<Float> = _playheadSec.asStateFlow()

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _captionGenState = MutableStateFlow<UiState<List<String>>>(UiState.Idle)
    val captionGenState: StateFlow<UiState<List<String>>> = _captionGenState.asStateFlow()

    private fun pushUndoSnapshot() {
        undoStack.addLast(
            EditorSnapshot(
                clips = _clips.value,
                overlays = _overlays.value,
                stickers = _stickers.value,
                adjustments = _adjustments.value,
                filterPreset = _activeFilter.value
            )
        )
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
    }

    fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(
            EditorSnapshot(_clips.value, _overlays.value, _stickers.value, _adjustments.value, _activeFilter.value)
        )
        _clips.value = snap.clips
        _overlays.value = snap.overlays
        _stickers.value = snap.stickers
        _adjustments.value = snap.adjustments
        _activeFilter.value = snap.filterPreset
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun redo() {
        val snap = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(
            EditorSnapshot(_clips.value, _overlays.value, _stickers.value, _adjustments.value, _activeFilter.value)
        )
        _clips.value = snap.clips
        _overlays.value = snap.overlays
        _stickers.value = snap.stickers
        _adjustments.value = snap.adjustments
        _activeFilter.value = snap.filterPreset
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun setEditorTitle(title: String) {
        _editorTitle.value = title.take(120)
    }

    fun setAspectRatio(ratio: String) {
        _aspectRatio.value = ratio
    }

    fun setResolution(res: String) {
        _resolution.value = res
    }

    fun selectClip(index: Int) {
        _selectedClipIndex.value = index.coerceIn(0, (_clips.value.size - 1).coerceAtLeast(0))
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun setPlayhead(sec: Float) {
        val total = _clips.value.sumOf { (it.durationSec / it.speed.coerceAtLeast(0.1f)).toDouble() }.toFloat().coerceAtLeast(1f)
        _playheadSec.value = sec.coerceIn(0f, total)
    }

    fun addMediaClip(uri: Uri?, label: String, thumbnailKey: String = "hero") {
        pushUndoSnapshot()
        val newClip = TimelineClip(
            id = UUID.randomUUID().toString().take(8),
            label = label.take(24),
            thumbnailKey = thumbnailKey,
            uriString = uri?.toString(),
            durationSec = 4.0f
        )
        _clips.value = _clips.value + newClip
        _selectedClipIndex.value = _clips.value.lastIndex
        showToast("Added clip to timeline")
    }

    fun splitSelectedClip() {
        val list = _clips.value.toMutableList()
        val idx = _selectedClipIndex.value
        if (idx !in list.indices) return
        pushUndoSnapshot()
        val clip = list[idx]
        val half = (clip.durationSec / 2f).coerceAtLeast(0.5f)
        list[idx] = clip.copy(durationSec = half, label = "${clip.label.take(16)} A")
        list.add(idx + 1, clip.copy(id = UUID.randomUUID().toString().take(8), durationSec = half, label = "${clip.label.take(16)} B"))
        _clips.value = list
        showToast("Split clip into two segments")
    }

    fun trimSelectedClip(deltaSec: Float) {
        val list = _clips.value.toMutableList()
        val idx = _selectedClipIndex.value
        if (idx !in list.indices) return
        pushUndoSnapshot()
        val clip = list[idx]
        list[idx] = clip.copy(durationSec = (clip.durationSec + deltaSec).coerceIn(0.5f, 60f))
        _clips.value = list
    }

    fun updateSelectedClip(transform: (TimelineClip) -> TimelineClip) {
        val list = _clips.value.toMutableList()
        val idx = _selectedClipIndex.value
        if (idx !in list.indices) return
        pushUndoSnapshot()
        list[idx] = transform(list[idx])
        _clips.value = list
    }

    fun freezeFrameSelectedClip() {
        val list = _clips.value.toMutableList()
        val idx = _selectedClipIndex.value
        if (idx !in list.indices) return
        pushUndoSnapshot()
        val clip = list[idx]
        list.add(
            idx + 1,
            clip.copy(
                id = UUID.randomUUID().toString().take(8),
                label = "Freeze Frame",
                durationSec = 2.0f,
                speed = 1.0f,
                frozen = true
            )
        )
        _clips.value = list
        showToast("Inserted 2s freeze frame")
    }

    fun removeSelectedClip() {
        val list = _clips.value.toMutableList()
        val idx = _selectedClipIndex.value
        if (list.size <= 1 || idx !in list.indices) {
            showToast("Keep at least one clip on timeline")
            return
        }
        pushUndoSnapshot()
        list.removeAt(idx)
        _clips.value = list
        _selectedClipIndex.value = (idx - 1).coerceAtLeast(0)
    }

    fun applyFilter(preset: FilterPreset) {
        pushUndoSnapshot()
        _activeFilter.value = preset
        _adjustments.value = _adjustments.value.copy(
            brightness = preset.brightness,
            contrast = preset.contrast,
            saturation = preset.saturation,
            warmth = preset.warmth,
            vignette = preset.vignette
        )
    }

    fun updateAdjustments(transform: (ColorAdjustments) -> ColorAdjustments) {
        _adjustments.value = transform(_adjustments.value)
    }

    fun addTextOverlay(text: String, fontStyle: String, animation: String, isCaption: Boolean = false) {
        if (text.isBlank()) return
        pushUndoSnapshot()
        val overlay = TextOverlay(
            id = UUID.randomUUID().toString().take(8),
            text = text.trim().take(80),
            fontStyle = fontStyle,
            animation = animation,
            startSec = _playheadSec.value,
            endSec = _playheadSec.value + 3.5f,
            isCaption = isCaption
        )
        _overlays.value = _overlays.value + overlay
        showToast(if (isCaption) "Caption added" else "Text overlay added")
    }

    fun removeOverlay(id: String) {
        pushUndoSnapshot()
        _overlays.value = _overlays.value.filterNot { it.id == id }
    }

    fun toggleSticker(emoji: String) {
        pushUndoSnapshot()
        _stickers.value = if (emoji in _stickers.value) {
            _stickers.value - emoji
        } else {
            (_stickers.value + emoji).takeLast(6)
        }
    }

    fun addAudioClip(title: String, isVoiceover: Boolean = false, durationSec: Float = 12f) {
        val clip = AudioClip(
            id = UUID.randomUUID().toString().take(8),
            title = title,
            isVoiceover = isVoiceover,
            volume = if (isVoiceover) 1.0f else 0.78f,
            durationSec = durationSec
        )
        _audioClips.value = _audioClips.value + clip
        showToast(if (isVoiceover) "Voiceover clip added to audio track" else "Added '$title' to timeline")
    }

    fun updateAudioClip(id: String, transform: (AudioClip) -> AudioClip) {
        _audioClips.value = _audioClips.value.map { if (it.id == id) transform(it) else it }
    }

    fun removeAudioClip(id: String) {
        _audioClips.value = _audioClips.value.filterNot { it.id == id }
    }

    fun generateStudioAutoCaptions(mood: String = "Energetic") {
        viewModelScope.launch {
            _captionGenState.value = UiState.Loading
            try {
                val captions = aiRepo.generateAutoCaptions(
                    projectTitle = _editorTitle.value,
                    clipLabels = _clips.value.map { it.label },
                    mood = mood
                )
                _captionGenState.value = UiState.Success(captions)
                captions.forEachIndexed { i, line ->
                    val ov = TextOverlay(
                        id = UUID.randomUUID().toString().take(8),
                        text = line,
                        fontStyle = "Caption",
                        animation = "Fade",
                        startSec = i * 3f,
                        endSec = (i + 1) * 3f,
                        isCaption = true
                    )
                    _overlays.value = _overlays.value + ov
                }
                showToast("Added ${captions.size} AI auto-captions")
            } catch (e: TimeoutCancellationException) {
                _captionGenState.value = UiState.Error("Auto-captions timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto-captions failed", e)
                _captionGenState.value = UiState.Error(e.localizedMessage ?: "Auto-captions failed.")
            }
        }
    }

    fun applyTemplateToStudio(template: StudioTemplate) {
        pushUndoSnapshot()
        _editorProjectId.value = ""
        _editorTitle.value = "${template.name} Edit"
        _aspectRatio.value = template.aspectRatio
        val matchingFilter = FilterPreset.entries.firstOrNull {
            it.displayName.equals(template.filterPreset, ignoreCase = true)
        } ?: FilterPreset.CINEMATIC_WARM
        val matchingTrans = TransitionEffect.entries.firstOrNull {
            it.label.equals(template.transitionStyle, ignoreCase = true)
        } ?: TransitionEffect.DISSOLVE
        applyFilter(matchingFilter)
        val perClip = (template.durationSeconds.toFloat() / template.clipCount.coerceAtLeast(1)).coerceAtLeast(2f)
        _clips.value = (1..template.clipCount.coerceAtMost(5)).map { idx ->
            TimelineClip(
                id = UUID.randomUUID().toString().take(8),
                label = "Slot $idx · ${template.category}",
                thumbnailKey = template.thumbnailKey,
                durationSec = perClip,
                transition = matchingTrans
            )
        }
        _selectedClipIndex.value = 0
        showToast("Applied '${template.name}' template")
    }

    fun loadProjectIntoStudio(project: EditProject) {
        pushUndoSnapshot()
        _editorProjectId.value = project.id
        _editorTitle.value = project.title
        _aspectRatio.value = project.aspectRatio
        _resolution.value = project.resolution
        val matchingFilter = FilterPreset.entries.firstOrNull {
            it.displayName.equals(project.filterPreset, ignoreCase = true)
        } ?: FilterPreset.ORIGINAL
        _activeFilter.value = matchingFilter
        _adjustments.value = _adjustments.value.copy(
            brightness = project.brightness.toFloat(),
            contrast = project.contrast.toFloat(),
            saturation = project.saturation.toFloat()
        )
        _clips.value = listOf(
            TimelineClip(
                id = UUID.randomUUID().toString().take(8),
                label = project.title.take(18),
                thumbnailKey = project.thumbnailKey,
                durationSec = project.durationSeconds.coerceAtLeast(3L).toFloat()
            )
        )
        _selectedClipIndex.value = 0
        showToast("Loaded '${project.title}'")
    }

    fun saveCurrentStudioProject(status: ProjectStatus = ProjectStatus.DRAFT) {
        viewModelScope.launch {
            val totalDuration = _clips.value.sumOf { (it.durationSec / it.speed.coerceAtLeast(0.1f)).toDouble() }.toLong()
            val project = EditProject(
                id = _editorProjectId.value,
                title = _editorTitle.value,
                mode = ProjectMode.MANUAL.name,
                mediaType = MediaType.VIDEO.name,
                aspectRatio = _aspectRatio.value,
                resolution = _resolution.value,
                durationSeconds = totalDuration,
                filterPreset = _activeFilter.value.displayName,
                status = status.name,
                summary = "${_clips.value.size} clips · ${_overlays.value.size} text layers · ${_audioClips.value.size} audio",
                musicTrack = _audioClips.value.firstOrNull()?.title.orEmpty(),
                mediaCount = _clips.value.size.toLong(),
                brightness = _adjustments.value.brightness.toDouble(),
                contrast = _adjustments.value.contrast.toDouble(),
                saturation = _adjustments.value.saturation.toDouble(),
                thumbnailKey = _clips.value.firstOrNull()?.thumbnailKey ?: "hero"
            )
            repo.saveProject(project)
                .onSuccess { id ->
                    _editorProjectId.value = id
                    showToast("Saved '${project.title}' to cloud")
                }
                .onFailure { showToast("Save failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    // ---------------- External Template Import ----------------

    fun importExternalTemplate(
        name: String,
        category: String,
        sourceType: TemplateSourceType,
        rawContent: String,
        reference: String
    ) {
        viewModelScope.launch {
            var parsedName = name.trim()
            var parsedCategory = category.trim().ifBlank { "Reels" }
            var parsedRatio = "9:16"
            var parsedDuration = 15L
            var parsedFilter = "Cinema Warm"
            var parsedTransition = "Dissolve"
            var parsedMood = "Upbeat"

            if (sourceType == TemplateSourceType.JSON && rawContent.trim().startsWith("{")) {
                try {
                    val json = JSONObject(rawContent)
                    if (parsedName.isBlank()) parsedName = json.optString("name", json.optString("title", "Imported Preset"))
                    parsedCategory = json.optString("category", parsedCategory)
                    parsedRatio = json.optString("aspectRatio", parsedRatio)
                    parsedDuration = json.optLong("durationSeconds", parsedDuration).coerceIn(1L, 600L)
                    parsedFilter = json.optString("filterPreset", parsedFilter)
                    parsedTransition = json.optString("transitionStyle", parsedTransition)
                    parsedMood = json.optString("musicMood", parsedMood)
                } catch (_: Exception) {
                    // Use provided defaults if JSON snippet is partial
                }
            } else if (sourceType == TemplateSourceType.XML && rawContent.contains("<")) {
                Regex("name=\"([^\"]+)\"").find(rawContent)?.groupValues?.getOrNull(1)?.let {
                    if (parsedName.isBlank()) parsedName = it
                }
                Regex("aspectRatio=\"([^\"]+)\"").find(rawContent)?.groupValues?.getOrNull(1)?.let {
                    if (it in setOf("9:16", "16:9", "1:1")) parsedRatio = it
                }
                Regex("filter=\"([^\"]+)\"").find(rawContent)?.groupValues?.getOrNull(1)?.let {
                    parsedFilter = it
                }
            }

            if (parsedName.isBlank()) parsedName = "Imported ${sourceType.name} Template"
            val template = CustomTemplate(
                name = parsedName,
                category = parsedCategory,
                sourceType = sourceType.name,
                aspectRatio = if (parsedRatio in setOf("9:16", "16:9", "1:1")) parsedRatio else "9:16",
                durationSeconds = parsedDuration,
                filterPreset = parsedFilter,
                transitionStyle = parsedTransition,
                musicMood = parsedMood,
                sourceReference = reference.ifBlank { rawContent.take(120) }
            )
            repo.saveCustomTemplate(template)
                .onSuccess { showToast("Imported '$parsedName' to My Templates") }
                .onFailure { showToast("Import failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    fun deleteCustomTemplate(id: String) {
        viewModelScope.launch {
            repo.deleteCustomTemplate(id)
                .onSuccess { showToast("Removed custom template") }
                .onFailure { showToast("Delete failed") }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repo.deleteProject(id)
                .onSuccess { showToast("Deleted project") }
                .onFailure { showToast("Delete failed") }
        }
    }

    fun savePreferences(aspectRatio: String, resolution: String, autoCaptions: Boolean) {
        viewModelScope.launch {
            repo.savePreferences(aspectRatio, resolution, autoCaptions, watermarkFree = true)
                .onSuccess {
                    _aspectRatio.value = aspectRatio
                    _resolution.value = resolution
                    showToast("Preferences synced to account")
                }
                .onFailure { showToast("Failed to save preferences") }
        }
    }

    // ---------------- Export ----------------

    fun exportPhotoOrSnapshot(
        context: Context,
        title: String,
        format: String,
        resolution: String,
        ratio: String,
        bitmap: Bitmap?
    ) {
        viewModelScope.launch {
            var savedLabel = "Pictures/EditFlowAI/${title.take(24)}.${format.lowercase()}"
            if (bitmap != null && format in setOf("PNG", "JPG")) {
                val filtered = MediaUtils.renderFilteredBitmap(bitmap, _adjustments.value)
                MediaUtils.saveBitmapToGallery(context, filtered, title, format)
                    .onSuccess { uri -> savedLabel = uri }
                    .onFailure { err ->
                        showToast("Export warning: ${err.localizedMessage ?: "could not write gallery"}")
                        return@launch
                    }
            }
            repo.recordExport(title, format, resolution, ratio, savedLabel)
                .onSuccess {
                    showToast("Exported $resolution $format (watermark-free)")
                }
                .onFailure {
                    showToast("Export logged locally; cloud history failed")
                }
        }
    }

    // ---------------- Mode 2: AI Workflows ----------------

    private val _aiPhotoState = MutableStateFlow<UiState<AiPhotoEditPlan>>(UiState.Idle)
    val aiPhotoState: StateFlow<UiState<AiPhotoEditPlan>> = _aiPhotoState.asStateFlow()

    private val _aiRetouchedBitmap = MutableStateFlow<UiState<Bitmap>>(UiState.Idle)
    val aiRetouchedBitmap: StateFlow<UiState<Bitmap>> = _aiRetouchedBitmap.asStateFlow()

    private val _aiPhotoToVideoState = MutableStateFlow<UiState<AiPhotoToVideoPlan>>(UiState.Idle)
    val aiPhotoToVideoState: StateFlow<UiState<AiPhotoToVideoPlan>> = _aiPhotoToVideoState.asStateFlow()

    private val _aiQaState = MutableStateFlow<UiState<AiQaCreationPlan>>(UiState.Idle)
    val aiQaState: StateFlow<UiState<AiQaCreationPlan>> = _aiQaState.asStateFlow()

    private val _aiVideoReEditState = MutableStateFlow<UiState<AiVideoReEditPlan>>(UiState.Idle)
    val aiVideoReEditState: StateFlow<UiState<AiVideoReEditPlan>> = _aiVideoReEditState.asStateFlow()

    fun runAiPhotoEdit(target: Bitmap, demo: Bitmap?, hint: String, thumbnailKey: String) {
        viewModelScope.launch {
            _aiPhotoState.value = UiState.Loading
            try {
                val plan = aiRepo.analyzePhotoEdit(target, demo, hint)
                _aiPhotoState.value = UiState.Success(plan)
                repo.saveProject(
                    EditProject(
                        title = plan.headline,
                        mode = ProjectMode.AI_PHOTO.name,
                        mediaType = MediaType.PHOTO.name,
                        aspectRatio = _aspectRatio.value,
                        resolution = _resolution.value,
                        durationSeconds = 0L,
                        filterPreset = plan.filterPreset,
                        status = ProjectStatus.READY.name,
                        summary = plan.styleMatchSummary,
                        aiPlanText = "${plan.cropAdvice}\n${plan.lightingNotes}\n${plan.cutoutRecommendation}",
                        demoUsed = demo != null,
                        brightness = plan.brightness.toDouble(),
                        contrast = plan.contrast.toDouble(),
                        saturation = plan.saturation.toDouble(),
                        thumbnailKey = thumbnailKey
                    )
                )
            } catch (e: TimeoutCancellationException) {
                _aiPhotoState.value = UiState.Error("AI photo analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Photo edit failed", e)
                _aiPhotoState.value = UiState.Error(e.localizedMessage ?: "AI Photo edit failed.")
            }
        }
    }

    fun runGeminiRetouchImage(target: Bitmap, demo: Bitmap?, instruction: String) {
        viewModelScope.launch {
            _aiRetouchedBitmap.value = UiState.Loading
            try {
                val edited = aiRepo.generateRetouchedImage(target, demo, instruction)
                _aiRetouchedBitmap.value = UiState.Success(edited)
                showToast("AI Retouched image ready")
            } catch (e: TimeoutCancellationException) {
                _aiRetouchedBitmap.value = UiState.Error("Image retouching timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nano Banana image retouch failed", e)
                _aiRetouchedBitmap.value = UiState.Error(
                    e.localizedMessage ?: "AI pixel retouch failed. Blaze billing may be required for Nano Banana image generation."
                )
            }
        }
    }

    fun clearAiRetouch() {
        _aiRetouchedBitmap.value = UiState.Idle
    }

    fun runAiPhotoToVideo(photos: List<Bitmap>, demo: Bitmap?, manualSong: String?, thumbnailKey: String) {
        viewModelScope.launch {
            _aiPhotoToVideoState.value = UiState.Loading
            try {
                val plan = aiRepo.planPhotoToVideo(photos, demo, manualSong)
                _aiPhotoToVideoState.value = UiState.Success(plan)
                repo.saveProject(
                    EditProject(
                        title = plan.title,
                        mode = ProjectMode.AI_PHOTO_TO_VIDEO.name,
                        mediaType = MediaType.VIDEO.name,
                        aspectRatio = _aspectRatio.value,
                        resolution = _resolution.value,
                        durationSeconds = plan.totalDurationSeconds.toLong(),
                        filterPreset = plan.filterPreset,
                        status = ProjectStatus.READY.name,
                        summary = "${plan.selectedMood} · ${plan.bpm} BPM · ${plan.transitionStyle}",
                        aiPlanText = "${plan.pacingNotes}\n${plan.styleMatchSummary}\nMotions: ${plan.motionDirections.joinToString(", ")}",
                        musicTrack = plan.selectedSongTitle,
                        demoUsed = demo != null,
                        mediaCount = photos.size.toLong(),
                        thumbnailKey = thumbnailKey
                    )
                )
            } catch (e: TimeoutCancellationException) {
                _aiPhotoToVideoState.value = UiState.Error("Photo-to-Video planning timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Photo-to-Video failed", e)
                _aiPhotoToVideoState.value = UiState.Error(e.localizedMessage ?: "AI Photo-to-Video failed.")
            }
        }
    }

    fun runGuidedQaCreator(
        photos: List<Bitmap>,
        demo: Bitmap?,
        targetType: String,
        purpose: String,
        audience: String,
        mood: String,
        durationChoice: String,
        aspectRatioChoice: String,
        thumbnailKey: String
    ) {
        viewModelScope.launch {
            _aiQaState.value = UiState.Loading
            try {
                val plan = aiRepo.generateQaCreation(
                    photos, demo, targetType, purpose, audience, mood, durationChoice, aspectRatioChoice
                )
                _aiQaState.value = UiState.Success(plan)
                repo.saveProject(
                    EditProject(
                        title = plan.projectTitle,
                        mode = ProjectMode.AI_QA_CREATOR.name,
                        mediaType = if (plan.mediaType == "PHOTO") MediaType.PHOTO.name else MediaType.VIDEO.name,
                        aspectRatio = plan.aspectRatio,
                        resolution = _resolution.value,
                        durationSeconds = plan.durationSeconds.toLong(),
                        filterPreset = plan.filterPreset,
                        status = ProjectStatus.READY.name,
                        summary = plan.editingDirection,
                        aiPlanText = plan.scriptCaptions.joinToString("\n"),
                        musicTrack = plan.selectedSong,
                        demoUsed = demo != null,
                        qaPurpose = purpose,
                        qaAudience = audience,
                        qaMood = mood,
                        mediaCount = photos.size.toLong(),
                        thumbnailKey = thumbnailKey
                    )
                )
            } catch (e: TimeoutCancellationException) {
                _aiQaState.value = UiState.Error("Guided AI creation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Guided Q&A failed", e)
                _aiQaState.value = UiState.Error(e.localizedMessage ?: "Guided Q&A creation failed.")
            }
        }
    }

    fun runAiVideoReEdit(
        videoFrame: Bitmap?,
        demoFrame: Bitmap?,
        selectedTools: List<String>,
        videoTitle: String,
        targetRatio: String
    ) {
        viewModelScope.launch {
            _aiVideoReEditState.value = UiState.Loading
            try {
                val plan = aiRepo.planVideoReEdit(videoFrame, demoFrame, selectedTools, videoTitle, targetRatio)
                _aiVideoReEditState.value = UiState.Success(plan)
                repo.saveProject(
                    EditProject(
                        title = plan.headline,
                        mode = ProjectMode.AI_VIDEO_REEDIT.name,
                        mediaType = MediaType.VIDEO.name,
                        aspectRatio = plan.targetAspectRatio,
                        resolution = _resolution.value,
                        durationSeconds = 20L,
                        filterPreset = plan.filterPreset,
                        status = ProjectStatus.READY.name,
                        summary = plan.trimSummary,
                        aiPlanText = "Reframe: ${plan.reframeGuidance}\nGrade: ${plan.colorGradeNotes}\nAudio: ${plan.noiseReductionNotes}\nCuts:\n${plan.highlightBeatCuts.joinToString("\n")}\nCaptions:\n${plan.autoCaptions.joinToString("\n")}",
                        demoUsed = demoFrame != null,
                        thumbnailKey = "hero"
                    )
                )
            } catch (e: TimeoutCancellationException) {
                _aiVideoReEditState.value = UiState.Error("Video re-edit analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video re-edit failed", e)
                _aiVideoReEditState.value = UiState.Error(e.localizedMessage ?: "Video re-edit failed.")
            }
        }
    }

    fun applyAiPhotoPlanToStudio(plan: AiPhotoEditPlan, thumbnailKey: String) {
        pushUndoSnapshot()
        _editorTitle.value = plan.headline
        val preset = FilterPreset.entries.firstOrNull {
            it.displayName.equals(plan.filterPreset, ignoreCase = true)
        } ?: FilterPreset.CINEMATIC_WARM
        _activeFilter.value = preset
        _adjustments.value = _adjustments.value.copy(
            brightness = plan.brightness,
            contrast = plan.contrast,
            saturation = plan.saturation,
            warmth = plan.warmth,
            vignette = plan.vignette
        )
        _clips.value = listOf(TimelineClip(UUID.randomUUID().toString().take(8), plan.headline.take(18), thumbnailKey, durationSec = 5f))
        showToast("Applied AI photo recipe to Studio")
    }

    fun applyAiPhotoToVideoToStudio(plan: AiPhotoToVideoPlan, thumbnailKey: String) {
        pushUndoSnapshot()
        _editorTitle.value = plan.title
        val preset = FilterPreset.entries.firstOrNull {
            it.displayName.equals(plan.filterPreset, ignoreCase = true)
        } ?: FilterPreset.CINEMATIC_WARM
        val trans = TransitionEffect.entries.firstOrNull {
            it.label.equals(plan.transitionStyle, ignoreCase = true)
        } ?: TransitionEffect.ZOOM
        _activeFilter.value = preset
        val count = plan.motionDirections.size.coerceIn(2, 6)
        val perClip = (plan.totalDurationSeconds.toFloat() / count).coerceAtLeast(2f)
        _clips.value = plan.motionDirections.take(count).mapIndexed { i, dir ->
            TimelineClip(
                id = UUID.randomUUID().toString().take(8),
                label = "${i + 1} · ${dir.take(12)}",
                thumbnailKey = thumbnailKey,
                durationSec = perClip,
                transition = trans
            )
        }
        _audioClips.value = listOf(
            AudioClip(UUID.randomUUID().toString().take(8), plan.selectedSongTitle, durationSec = plan.totalDurationSeconds.toFloat())
        )
        showToast("Loaded beat-sync sequence into Studio")
    }

    fun applyQaPlanToStudio(plan: AiQaCreationPlan, thumbnailKey: String) {
        pushUndoSnapshot()
        _editorTitle.value = plan.projectTitle
        _aspectRatio.value = plan.aspectRatio
        val preset = FilterPreset.entries.firstOrNull {
            it.displayName.equals(plan.filterPreset, ignoreCase = true)
        } ?: FilterPreset.GOLDEN_HOUR
        _activeFilter.value = preset
        _overlays.value = plan.scriptCaptions.mapIndexed { idx, line ->
            TextOverlay(
                id = UUID.randomUUID().toString().take(8),
                text = line,
                fontStyle = "Display",
                animation = "Fade",
                startSec = idx * 3.5f,
                endSec = (idx + 1) * 3.5f,
                isCaption = true
            )
        }
        _clips.value = listOf(
            TimelineClip(
                id = UUID.randomUUID().toString().take(8),
                label = plan.projectTitle.take(18),
                thumbnailKey = thumbnailKey,
                durationSec = plan.durationSeconds.coerceAtLeast(5).toFloat()
            )
        )
        if (plan.selectedSong != "None") {
            _audioClips.value = listOf(
                AudioClip(UUID.randomUUID().toString().take(8), plan.selectedSong, durationSec = plan.durationSeconds.coerceAtLeast(10).toFloat())
            )
        }
        showToast("Loaded Guided Q&A edit into Studio")
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StudioViewModel(
                    repo = FirestoreRepository(context.applicationContext),
                    aiRepo = GeminiAiRepository()
                )
            }
        }
    }
}
