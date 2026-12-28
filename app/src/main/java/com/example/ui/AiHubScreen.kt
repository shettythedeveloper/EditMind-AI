package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AudioPreviewHelper
import com.example.data.BuiltInMusicLibrary
import com.example.data.ColorAdjustments
import com.example.data.MediaUtils
import com.example.data.UiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import kotlinx.coroutines.launch

@Composable
fun AiHubScreen(
    initialWorkflow: Int,
    viewModel: StudioViewModel,
    onOpenStudio: () -> Unit
) {
    var selectedTab by remember(initialWorkflow) { mutableIntStateOf(initialWorkflow.coerceIn(0, 3)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Editing Hub",
                subtitle = "Powered by Gemini via Firebase AI Logic"
            )
        }

        // 4 Exact Workflow Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    Triple(0, "AI Photo", Icons.Rounded.AutoFixHigh),
                    Triple(1, "Photo-to-Video", Icons.Rounded.MovieCreation),
                    Triple(2, "Guided Q&A", Icons.Rounded.QuestionAnswer),
                    Triple(3, "Re-Edit Video", Icons.Rounded.VideoSettings)
                )
                tabs.forEach { (idx, label, icon) ->
                    val active = selectedTab == idx
                    FilterChip(
                        selected = active,
                        onClick = { selectedTab = idx },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IrisViolet.copy(alpha = 0.28f),
                            selectedLabelColor = Color(0xFFDDD6FE),
                            selectedLeadingIconColor = ElectricCyan
                        ),
                        modifier = Modifier.testTag("ai_workflow_tab_$idx")
                    )
                }
            }
        }

        item {
            when (selectedTab) {
                0 -> AiPhotoWorkflow(viewModel = viewModel, onOpenStudio = onOpenStudio)
                1 -> AiPhotoToVideoWorkflow(viewModel = viewModel, onOpenStudio = onOpenStudio)
                2 -> GuidedQaWorkflow(viewModel = viewModel, onOpenStudio = onOpenStudio)
                else -> VideoReEditWorkflow(viewModel = viewModel, onOpenStudio = onOpenStudio)
            }
        }
    }
}

@Composable
private fun AiPhotoWorkflow(
    viewModel: StudioViewModel,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.aiPhotoState.collectAsStateWithLifecycle()
    val retouchState by viewModel.aiRetouchedBitmap.collectAsStateWithLifecycle()

    var targetUri by remember { mutableStateOf<Uri?>(null) }
    var demoUri by remember { mutableStateOf<Uri?>(null) }
    var sampleKey by remember { mutableStateOf("sunset") }
    var goalHint by remember { mutableStateOf("Crisp editorial lighting & rich color depth") }
    var compareSlider by remember { mutableFloatStateOf(0.55f) }
    var showExport by remember { mutableStateOf(false) }

    val targetPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            targetUri = uri
            viewModel.clearAiRetouch()
        }
    }
    val demoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) demoUri = uri
    }

    val plan = (state as? UiState.Success)?.data
    val gradedAdjustments = if (plan != null) {
        ColorAdjustments(
            brightness = plan.brightness,
            contrast = plan.contrast,
            saturation = plan.saturation,
            warmth = plan.warmth,
            vignette = plan.vignette
        )
    } else ColorAdjustments()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Sample / Upload row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioSecondaryButton(
                text = if (targetUri == null) "Upload Photo" else "Change Photo",
                onClick = { targetPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            )
            listOf("sunset", "portrait", "neon").forEach { key ->
                StudioOptionPill(
                    label = key.replaceFirstChar { it.uppercase() },
                    selected = targetUri == null && sampleKey == key,
                    onClick = {
                        targetUri = null
                        sampleKey = key
                        viewModel.clearAiRetouch()
                    }
                )
            }
        }

        DemoReferenceSlot(
            label = "Upload Demo Photo",
            demoUri = demoUri,
            onPickDemo = { demoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onClearDemo = { demoUri = null }
        )

        // Live Before / After Comparison Slider Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
        ) {
            val retouchedBmp = (retouchState as? UiState.Success)?.data
            // AFTER Layer (full width)
            if (retouchedBmp != null) {
                Image(
                    bitmap = retouchedBmp.asImageBitmap(),
                    contentDescription = "AI edited photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (targetUri != null) {
                AsyncImage(
                    model = targetUri,
                    contentDescription = "After preview",
                    contentScale = ContentScale.Crop,
                    colorFilter = adjustmentsToComposeColorFilter(gradedAdjustments),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                DrawableThumb(
                    key = sampleKey,
                    contentDescription = "After preview",
                    colorFilter = adjustmentsToComposeColorFilter(gradedAdjustments),
                    modifier = Modifier.fillMaxSize()
                )
            }

            // BEFORE Layer (clipped by slider)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * (1f - compareSlider)) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                if (targetUri != null) {
                    AsyncImage(model = targetUri, contentDescription = "Before preview", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    DrawableThumb(key = sampleKey, contentDescription = "Before preview", modifier = Modifier.fillMaxSize())
                }
            }

            GlassChipBadge("BEFORE", Color.White, Modifier.align(Alignment.TopStart).padding(10.dp))
            GlassChipBadge(if (retouchedBmp != null) "AI PIXEL EDIT" else "AFTER", ElectricCyan, Modifier.align(Alignment.TopEnd).padding(10.dp))
        }

        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Before / After Slider", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(compareSlider * 100).toInt()}% After", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
            }
            Slider(
                value = compareSlider,
                onValueChange = { compareSlider = it },
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )
        }

        OutlinedTextField(
            value = goalHint,
            onValueChange = { goalHint = it },
            label = { Text("Style Direction (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        GradientActionButton(
            text = if (demoUri != null) "Match Demo Style 1:1" else "Auto-Edit Photo with Gemini",
            loading = state is UiState.Loading,
            onClick = {
                scope.launch {
                    val targetBmp = targetUri?.let { MediaUtils.loadScaledBitmap(context, it, 768) }
                        ?: MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey(sampleKey), 768)
                    val demoBmp = demoUri?.let { MediaUtils.loadScaledBitmap(context, it, 768) }
                    viewModel.runAiPhotoEdit(targetBmp, demoBmp, goalHint, sampleKey)
                }
            },
            testTag = "ai_photo_run_btn"
        )

        StudioSecondaryButton(
            text = if (retouchState is UiState.Loading) "Retouching pixels (30-60s)..." else "Deep AI Pixel Retouch (Nano Banana)",
            accent = ElectricCyan,
            enabled = retouchState !is UiState.Loading,
            onClick = {
                scope.launch {
                    val targetBmp = targetUri?.let { MediaUtils.loadScaledBitmap(context, it, 768) }
                        ?: MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey(sampleKey), 768)
                    val demoBmp = demoUri?.let { MediaUtils.loadScaledBitmap(context, it, 768) }
                    viewModel.runGeminiRetouchImage(targetBmp, demoBmp, goalHint)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (state is UiState.Error) ErrorCard((state as UiState.Error).message)
        if (retouchState is UiState.Error) ErrorCard((retouchState as UiState.Error).message)

        if (plan != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(plan.headline, style = MaterialTheme.typography.titleLarge)
                        GlassChipBadge(plan.filterPreset, ElectricCyan)
                    }
                    Text(plan.styleMatchSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Crop: ${plan.cropAdvice}", style = MaterialTheme.typography.bodySmall)
                    Text("Lighting: ${plan.lightingNotes}", style = MaterialTheme.typography.bodySmall)
                    Text("Cutout: ${plan.cutoutRecommendation}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioSecondaryButton(
                            text = "Fine-Tune",
                            onClick = {
                                viewModel.applyAiPhotoPlanToStudio(plan, sampleKey)
                                onOpenStudio()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GradientActionButton(
                            text = "Download",
                            icon = Icons.Rounded.Download,
                            onClick = { showExport = true },
                            modifier = Modifier.weight(1f).height(50.dp)
                        )
                    }
                }
            }
        }
    }

    if (showExport && plan != null) {
        ExportBottomSheet(
            projectTitle = plan.headline,
            isPhoto = true,
            initialResolution = "1080p",
            initialAspectRatio = "4:3",
            onDismiss = { showExport = false },
            onConfirmExport = { fmt, res, ratio ->
                showExport = false
                scope.launch {
                    val bmp = (retouchState as? UiState.Success)?.data
                        ?: targetUri?.let { MediaUtils.loadScaledBitmap(context, it, 1280) }
                        ?: MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey(sampleKey), 1280)
                    viewModel.exportPhotoOrSnapshot(context, plan.headline, fmt, res, ratio, bmp)
                }
            }
        )
    }
}

@Composable
private fun AiPhotoToVideoWorkflow(
    viewModel: StudioViewModel,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.aiPhotoToVideoState.collectAsStateWithLifecycle()

    var pickedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var demoUri by remember { mutableStateOf<Uri?>(null) }
    var manualSong by remember { mutableStateOf<String?>(null) }

    val photosPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris -> if (uris.isNotEmpty()) pickedPhotos = uris }

    val demoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) demoUri = uri }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Upload multiple photos. Gemini arranges crops, Ken Burns motion, and transitions synced cleanly to the beat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        StudioSecondaryButton(
            text = if (pickedPhotos.isEmpty()) "Select Multiple Photos (or use sample 3-photo set)"
            else "${pickedPhotos.size} photos ready — tap to update",
            onClick = { photosPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        )

        DemoReferenceSlot(
            label = "Upload Demo Video",
            demoUri = demoUri,
            onPickDemo = { demoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
            onClearDemo = { demoUri = null }
        )

        // Music Selection: Manual OR One-Click AI Auto-Select Song
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Music Selection", style = MaterialTheme.typography.titleSmall)
                    GlassChipBadge(if (manualSong == null) "AI AUTO-SELECT" else "MANUAL", ElectricCyan)
                }
                StudioOptionPill(
                    label = "AI Auto-Select Best Song for Photo Mood",
                    selected = manualSong == null,
                    onClick = { manualSong = null },
                    modifier = Modifier.fillMaxWidth()
                )
                BuiltInMusicLibrary.tracks.take(5).forEach { track ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(StudioSurfaceHigh).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { scope.launch { AudioPreviewHelper.playBeatPreview(track) } }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${track.title}", tint = ElectricCyan)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall)
                            Text("${track.mood} · ${track.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StudioOptionPill(if (manualSong == track.title) "Picked" else "Pick", manualSong == track.title, { manualSong = track.title })
                    }
                }
            }
        }

        GradientActionButton(
            text = if (manualSong == null) "AI Auto-Sync Photos & Music" else "Create Video with '$manualSong'",
            icon = Icons.Rounded.MusicNote,
            loading = state is UiState.Loading,
            onClick = {
                scope.launch {
                    val bitmaps = if (pickedPhotos.isNotEmpty()) {
                        pickedPhotos.take(6).mapNotNull { MediaUtils.loadScaledBitmap(context, it, 640) }
                    } else {
                        listOf(
                            MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("sunset"), 640),
                            MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("neon"), 640),
                            MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("portrait"), 640)
                        )
                    }
                    val demo = demoUri?.let { MediaUtils.extractVideoFrame(context, it, 640) ?: MediaUtils.loadScaledBitmap(context, it, 640) }
                    viewModel.runAiPhotoToVideo(bitmaps, demo, manualSong, "sunset")
                }
            },
            testTag = "photo_to_video_run_btn"
        )

        when (val s = state) {
            is UiState.Error -> ErrorCard(s.message)
            is UiState.Success -> {
                val plan = s.data
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, IrisViolet.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GlassChipBadge("${plan.bpm} BPM · ${plan.totalDurationSeconds}s", StudioEmerald)
                            GlassChipBadge(plan.selectedMood, IrisViolet)
                        }
                        Text(plan.title, style = MaterialTheme.typography.titleLarge)
                        Text("Selected Song: ${plan.selectedSongTitle}", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        Text("Transition: ${plan.transitionStyle} · Filter: ${plan.filterPreset}", style = MaterialTheme.typography.bodySmall)
                        Text(plan.pacingNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Ken Burns Motions:", style = MaterialTheme.typography.titleSmall)
                        plan.motionDirections.forEachIndexed { idx, dir ->
                            Text("Clip ${idx + 1}: $dir", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        GradientActionButton(
                            text = "Open Sequence in Studio",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                viewModel.applyAiPhotoToVideoToStudio(plan, "sunset")
                                onOpenStudio()
                            }
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}
