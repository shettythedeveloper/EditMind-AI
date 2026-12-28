package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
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
fun DemoReferenceSlot(
    label: String,
    demoUri: Uri?,
    onPickDemo: () -> Unit,
    onClearDemo: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, if (demoUri != null) IrisViolet else StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (demoUri != null) {
                AsyncImage(
                    model = demoUri,
                    contentDescription = "Demo reference",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IrisViolet.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Style, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (demoUri != null) "Demo style linked ✓" else "$label (Optional)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (demoUri != null) "Gemini will mirror its grading, pacing & vibe 1:1." else "Leave empty for AI auto-style selection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (demoUri != null) {
                IconButton(onClick = onClearDemo) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
                }
            } else {
                StudioSecondaryButton(
                    text = "Upload",
                    onClick = onPickDemo,
                    accent = Color(0xFFDDD6FE),
                    modifier = Modifier.height(42.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedQaWorkflow(
    viewModel: StudioViewModel,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.aiQaState.collectAsStateWithLifecycle()

    var targetType by remember { mutableStateOf("VIDEO") }
    var purpose by remember { mutableStateOf("Birthday") }
    var audience by remember { mutableStateOf("Best Friend") }
    var mood by remember { mutableStateOf("Emotional") }
    var durationChoice by remember { mutableStateOf("Let AI decide") }
    var ratioChoice by remember { mutableStateOf("Let AI decide") }
    var demoUri by remember { mutableStateOf<Uri?>(null) }
    var pickedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val photosPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris -> if (uris.isNotEmpty()) pickedPhotos = uris }

    val demoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) demoUri = uri }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Zero-manual-selection creator: just upload photos and answer 4 quick prompts. Gemini decides filters, song, transitions, and captions automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val targetOptions = listOf("VIDEO" to "Photo-to-Video", "PHOTO" to "AI Photo Edit")
        StudioSegmentedControl(
            options = targetOptions.map { it.second },
            selectedIndex = targetOptions.indexOfFirst { it.first == targetType }.coerceAtLeast(0),
            onSelect = { targetType = targetOptions[it].first },
            activeColor = SignalCoral
        )

        StudioSecondaryButton(
            text = if (pickedPhotos.isEmpty()) "Upload Photos (or use sample studio set)"
            else "${pickedPhotos.size} photos selected — tap to replace",
            onClick = { photosPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        )

        DemoReferenceSlot(
            label = "Upload Demo Photo/Video",
            demoUri = demoUri,
            onPickDemo = { demoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
            onClearDemo = { demoUri = null }
        )

        // Single friendly Q&A form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("1. What is the purpose?", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Birthday", "Wedding", "Reel", "Promotion", "Memory").forEach { opt ->
                        StudioOptionPill(opt, purpose == opt, { purpose = opt })
                    }
                }
                Text("2. Who is it for?", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Best Friend", "Parents", "Partner", "Clients", "Followers").forEach { opt ->
                        StudioOptionPill(opt, audience == opt, { audience = opt })
                    }
                }
                Text("3. What mood or message?", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Emotional", "Energetic", "Funny", "Professional", "Nostalgic").forEach { opt ->
                        StudioOptionPill(opt, mood == opt, { mood = opt })
                    }
                }
                Text("4. Duration & Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Let AI decide", "15s", "30s", "60s").forEach { opt ->
                        StudioOptionPill(opt, durationChoice == opt, { durationChoice = opt })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Let AI decide", "9:16", "16:9", "1:1").forEach { opt ->
                        StudioOptionPill(opt, ratioChoice == opt, { ratioChoice = opt })
                    }
                }
            }
        }

        GradientActionButton(
            text = "Generate Complete Edit Instantly",
            loading = state is UiState.Loading,
            onClick = {
                scope.launch {
                    val bitmaps = if (pickedPhotos.isNotEmpty()) {
                        pickedPhotos.take(4).mapNotNull { MediaUtils.loadScaledBitmap(context, it, 640) }
                    } else {
                        listOf(
                            MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("portrait"), 640),
                            MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("sunset"), 640)
                        )
                    }
                    val demoBmp = demoUri?.let { MediaUtils.loadScaledBitmap(context, it, 640) ?: MediaUtils.extractVideoFrame(context, it, 640) }
                    viewModel.runGuidedQaCreator(
                        photos = bitmaps,
                        demo = demoBmp,
                        targetType = targetType,
                        purpose = purpose,
                        audience = audience,
                        mood = mood,
                        durationChoice = durationChoice,
                        aspectRatioChoice = ratioChoice,
                        thumbnailKey = "portrait"
                    )
                }
            },
            testTag = "qa_generate_button"
        )

        when (val s = state) {
            is UiState.Error -> ErrorCard(s.message)
            is UiState.Success -> {
                val plan = s.data
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            GlassChipBadge("${plan.mediaType} · ${plan.aspectRatio}", StudioEmerald)
                            GlassChipBadge(plan.filterPreset, ElectricCyan)
                        }
                        Text(plan.projectTitle, style = MaterialTheme.typography.titleLarge)
                        Text("Music: ${plan.selectedSong} · Transition: ${plan.transitionStyle} · ${plan.durationSeconds}s", style = MaterialTheme.typography.labelSmall, color = IrisViolet)
                        Text(plan.editingDirection, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Auto-Generated Captions:", style = MaterialTheme.typography.titleSmall)
                        plan.scriptCaptions.forEachIndexed { idx, line ->
                            Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        Spacer(Modifier.height(4.dp))
                        GradientActionButton(
                            text = "Open in Studio & Export",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                viewModel.applyQaPlanToStudio(plan, "portrait")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoReEditWorkflow(
    viewModel: StudioViewModel,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.aiVideoReEditState.collectAsStateWithLifecycle()

    var videoTitle by remember { mutableStateOf("Weekend Vlog Cut") }
    var targetRatio by remember { mutableStateOf("9:16") }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var demoUri by remember { mutableStateOf<Uri?>(null) }
    val selectedTools = remember {
        mutableStateListOf("Auto-Trim Silences", "Auto-Reframe 16:9→9:16", "Auto-Captions", "AI Color Grade")
    }
    val allTools = listOf(
        "Auto-Trim Silences",
        "Auto-Reframe 16:9→9:16",
        "Auto-Captions",
        "AI Color Grade",
        "Noise Reduction",
        "Beat Highlight Reel"
    )

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) videoUri = uri }

    val demoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) demoUri = uri }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Upload an already recorded or edited video. Gemini creates a smart upgrade plan: trimming silences, reframing subjects, auto-captions, noise reduction & beat highlight cuts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        StudioSecondaryButton(
            text = if (videoUri == null) "Select Existing Video (or sample frame)" else "Video selected ✓ — tap to change",
            icon = Icons.Rounded.VideoLibrary,
            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
            modifier = Modifier.fillMaxWidth()
        )

        DemoReferenceSlot(
            label = "Upload Demo Video Style",
            demoUri = demoUri,
            onPickDemo = { demoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
            onClearDemo = { demoUri = null }
        )

        OutlinedTextField(
            value = videoTitle,
            onValueChange = { videoTitle = it },
            label = { Text("Video Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Target Output Ratio", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("9:16", "16:9", "1:1").forEach { r ->
                StudioOptionPill(r, targetRatio == r, { targetRatio = r })
            }
        }

        Text("Smart Upgrade Tools", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allTools.forEach { tool ->
                val active = tool in selectedTools
                StudioOptionPill(
                    label = tool,
                    selected = active,
                    onClick = { if (active) selectedTools.remove(tool) else selectedTools.add(tool) }
                )
            }
        }

        GradientActionButton(
            text = "Analyze & Upgrade Video",
            loading = state is UiState.Loading,
            onClick = {
                scope.launch {
                    val frame = videoUri?.let { MediaUtils.extractVideoFrame(context, it, 640) }
                        ?: MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey("hero"), 640)
                    val demo = demoUri?.let { MediaUtils.extractVideoFrame(context, it, 640) ?: MediaUtils.loadScaledBitmap(context, it, 640) }
                    viewModel.runAiVideoReEdit(frame, demo, selectedTools.toList(), videoTitle, targetRatio)
                }
            },
            testTag = "reedit_analyze_button"
        )

        when (val s = state) {
            is UiState.Error -> ErrorCard(s.message)
            is UiState.Success -> {
                val plan = s.data
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            GlassChipBadge(plan.targetAspectRatio, ElectricCyan)
                            GlassChipBadge(plan.filterPreset, StudioEmerald)
                        }
                        Text(plan.headline, style = MaterialTheme.typography.titleLarge)
                        Text("Auto-Trim: ${plan.trimSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("Auto-Reframe: ${plan.reframeGuidance}", style = MaterialTheme.typography.bodySmall)
                        Text("Color Grade: ${plan.colorGradeNotes}", style = MaterialTheme.typography.bodySmall)
                        Text("Audio Cleanup: ${plan.noiseReductionNotes}", style = MaterialTheme.typography.bodySmall)
                        Text("Highlight Cuts:", style = MaterialTheme.typography.titleSmall)
                        plan.highlightBeatCuts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = ElectricCyan) }
                        Text("Auto-Captions:", style = MaterialTheme.typography.titleSmall)
                        plan.autoCaptions.forEach { Text("“$it”", style = MaterialTheme.typography.bodySmall, color = Color.White) }
                        Spacer(Modifier.height(4.dp))
                        GradientActionButton(
                            text = "Apply Upgraded Cut in Studio",
                            onClick = {
                                viewModel.setEditorTitle(plan.headline)
                                viewModel.setAspectRatio(plan.targetAspectRatio)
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

@Composable
fun ErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(14.dp)
        )
    }
}
