package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AudioPreviewHelper
import com.example.data.BuiltInMusicLibrary
import com.example.data.FilterPreset
import com.example.data.MaskShape
import com.example.data.MediaUtils
import com.example.data.TransitionEffect
import com.example.data.UiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class StudioToolTab(val label: String, val icon: ImageVector) {
    EDIT("Edit", Icons.Rounded.ContentCut),
    COLOR("Color", Icons.Rounded.Tune),
    TEXT("Text", Icons.Rounded.TextFields),
    AUDIO("Audio", Icons.Rounded.MusicNote),
    SMART("Smart", Icons.Rounded.AutoFixHigh),
    TRANSITION("FX", Icons.Rounded.SwapHoriz)
}

@Composable
fun ManualStudioScreen(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val title by viewModel.editorTitle.collectAsStateWithLifecycle()
    val aspectRatio by viewModel.aspectRatio.collectAsStateWithLifecycle()
    val resolution by viewModel.resolution.collectAsStateWithLifecycle()
    val clips by viewModel.clips.collectAsStateWithLifecycle()
    val selectedIdx by viewModel.selectedClipIndex.collectAsStateWithLifecycle()
    val overlays by viewModel.overlays.collectAsStateWithLifecycle()
    val stickers by viewModel.stickers.collectAsStateWithLifecycle()
    val audioClips by viewModel.audioClips.collectAsStateWithLifecycle()
    val adjustments by viewModel.adjustments.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playheadSec by viewModel.playheadSec.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val captionGenState by viewModel.captionGenState.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(StudioToolTab.EDIT) }
    var showExportSheet by remember { mutableStateOf(false) }
    var newOverlayText by remember { mutableStateOf("") }
    var newOverlayFont by remember { mutableStateOf("Display") }
    var newOverlayAnim by remember { mutableStateOf("Pop In") }

    val selectedClip = clips.getOrNull(selectedIdx) ?: clips.firstOrNull()
    val totalDuration = clips.sumOf { (it.durationSec / it.speed.coerceAtLeast(0.1f)).toDouble() }.toFloat().coerceAtLeast(1f)

    // Smooth playback ticker
    LaunchedEffect(isPlaying, totalDuration) {
        while (isPlaying) {
            delay(100L)
            val next = playheadSec + 0.1f
            viewModel.setPlayhead(if (next >= totalDuration) 0f else next)
        }
    }

    // Zero-permission Android Photo Picker
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addMediaClip(uri, "Media ${clips.size + 1}", thumbnailKey = "hero")
        }
    }

    // Runtime permission for voiceover microphone
    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.addAudioClip("Voiceover #${audioClips.count { it.isVoiceover } + 1}", isVoiceover = true, durationSec = 8f)
        } else {
            viewModel.showToast("Microphone permission denied for voiceover.")
        }
    }

    val canvasRatio = when (aspectRatio) {
        "16:9" -> 16f / 9f
        "1:1" -> 1f
        else -> 9f / 16f
    }

    val maskShape = when (adjustments.maskShape) {
        MaskShape.NONE -> RoundedCornerShape(16.dp)
        MaskShape.ROUNDED -> RoundedCornerShape(36.dp)
        MaskShape.CIRCLE -> CircleShape
        MaskShape.CINEMA_BARS -> RectangleShape
        MaskShape.DIAMOND -> GenericShape { size, _ ->
            moveTo(size.width / 2f, 0f)
            lineTo(size.width, size.height / 2f)
            lineTo(size.width / 2f, size.height)
            lineTo(0f, size.height / 2f)
            close()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
    ) {
        // Top Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$aspectRatio · $resolution · ${activeFilter.displayName}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
            }
            IconButton(onClick = viewModel::undo, enabled = canUndo, modifier = Modifier.testTag("studio_undo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.cd_undo))
            }
            IconButton(onClick = viewModel::redo, enabled = canRedo, modifier = Modifier.testTag("studio_redo_btn")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = stringResource(R.string.cd_redo))
            }
            IconButton(onClick = { viewModel.saveCurrentStudioProject() }, modifier = Modifier.testTag("studio_save_btn")) {
                Icon(Icons.Rounded.Save, contentDescription = "Save draft", tint = ElectricCyan)
            }
            Surface(
                onClick = { showExportSheet = true },
                shape = RoundedCornerShape(22.dp),
                color = ElectricCyan,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent))),
                modifier = Modifier.testTag("studio_export_btn")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), ElectricCyan)))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.cd_export), tint = Color(0xFF03191F), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Export", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF03191F))
                }
            }
        }

        // Responsive Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(canvasRatio, matchHeightConstraintsFirst = true)
                    .clip(maskShape)
                    .border(1.dp, StudioBorder, maskShape)
                    .background(Color.Black)
                    .graphicsLayer {
                        rotationZ = adjustments.rotationDeg
                        scaleX = (if (adjustments.flipHorizontal) -1f else 1f) * if (adjustments.keyframeZoom && isPlaying) 1.08f else 1f
                        scaleY = (if (adjustments.flipVertical) -1f else 1f) * if (adjustments.keyframeZoom && isPlaying) 1.08f else 1f
                    }
            ) {
                val colorFilter = adjustmentsToComposeColorFilter(adjustments)
                val blurMod = if (adjustments.effect == "Blur") Modifier.blur(6.dp) else Modifier
                if (selectedClip?.uriString != null) {
                    AsyncImage(
                        model = Uri.parse(selectedClip.uriString),
                        contentDescription = stringResource(R.string.cd_preview_canvas),
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                } else {
                    DrawableThumb(
                        key = selectedClip?.thumbnailKey ?: "hero",
                        contentDescription = stringResource(R.string.cd_preview_canvas),
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }

                // Effect Overlays
                if (adjustments.effect == "Glitch") {
                    Box(Modifier.fillMaxSize().background(Color(0x28FF006E)))
                }
                if (adjustments.effect == "Retro VHS") {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x2200F5D4), Color.Transparent, Color(0x33F59E0B)))))
                }
                if (adjustments.vignette > 0.02f) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = adjustments.vignette.coerceAtMost(0.75f)))
                                )
                            )
                    )
                }
                if (adjustments.maskShape == MaskShape.CINEMA_BARS) {
                    Box(Modifier.fillMaxWidth().height(20.dp).background(Color.Black).align(Alignment.TopCenter))
                    Box(Modifier.fillMaxWidth().height(20.dp).background(Color.Black).align(Alignment.BottomCenter))
                }
                if (adjustments.chromaKeyEnabled || adjustments.aiCutoutEnabled) {
                    GlassChipBadge(
                        text = if (adjustments.aiCutoutEnabled) "AI CUTOUT" else "CHROMA KEY",
                        accent = StudioEmerald,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    )
                }
                if (adjustments.pipEnabled) {
                    DrawableThumb(
                        key = "portrait",
                        contentDescription = "PiP overlay",
                        modifier = Modifier
                            .size(56.dp)
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, ElectricCyan, RoundedCornerShape(10.dp))
                    )
                }
                // Stickers
                if (stickers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        stickers.take(3).forEach { Text(it, style = MaterialTheme.typography.titleLarge) }
                    }
                }
                // Text / Caption Overlays
                val activeText = overlays.lastOrNull()
                if (activeText != null) {
                    Surface(
                        color = if (activeText.isCaption) Color(0xCC0B0D14) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp, start = 10.dp, end = 10.dp)
                    ) {
                        Text(
                            text = activeText.text,
                            style = if (activeText.isCaption) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Transport Controls + Timecode
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = String.format(Locale.US, "%02d:%04.1f / %02d:%04.1f", (playheadSec / 60).toInt(), playheadSec % 60f, (totalDuration / 60).toInt(), totalDuration % 60f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = { viewModel.setPlaying(!isPlaying) },
                modifier = Modifier.testTag("studio_play_pause_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(8.dp, CircleShape, ambientColor = ElectricCyan.copy(alpha = 0.55f), spotColor = ElectricCyan.copy(alpha = 0.65f))
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF67E8F9), ElectricCyan)))
                        .border(1.2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color(0xFF03191F),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = "${selectedClip?.speed ?: 1f}x · ${clips.size} clips",
                style = MaterialTheme.typography.labelSmall,
                color = IrisViolet
            )
        }

        // Multi-Track Timeline Deck
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Track 1: Video/Photo Clips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(clips, key = { _, c -> c.id }) { idx, clip ->
                        val selected = idx == selectedIdx
                        Surface(
                            onClick = { viewModel.selectClip(idx) },
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ElectricCyan else StudioBorder),
                            modifier = Modifier.width((clip.durationSec * 22f).coerceIn(72f, 150f).dp).height(44.dp)
                        ) {
                            Box {
                                if (clip.uriString != null) {
                                    AsyncImage(
                                        model = Uri.parse(clip.uriString),
                                        contentDescription = clip.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    DrawableThumb(clip.thumbnailKey, contentDescription = clip.label, modifier = Modifier.fillMaxSize())
                                }
                                Box(Modifier.fillMaxSize().background(Color(0x660B0D14)))
                                Text(
                                    text = "${clip.label} · ${String.format(Locale.US, "%.1fs", clip.durationSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = {
                                mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.width(52.dp).height(44.dp).testTag("timeline_add_media_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(R.string.cd_add_media), tint = ElectricCyan, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Track 2: Text & Overlay Strip
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = IrisViolet, modifier = Modifier.size(14.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(IrisViolet.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (overlays.isEmpty()) "No text overlays yet" else "${overlays.size} text/caption layers · ${stickers.joinToString("")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDDD6FE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Track 3: Audio & Voiceover Track
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(14.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioEmerald.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = audioClips.firstOrNull()?.let { "${it.title} (${(it.volume * 100).toInt()}%)" } ?: "Add music or voiceover",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Collapsible Tool Drawer Body
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Tool Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        StudioToolTab.EDIT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StudioIconDockButton(Icons.Rounded.ContentCut, "Split", viewModel::splitSelectedClip, testTag = "tool_split_btn")
                                StudioIconDockButton(Icons.Rounded.Remove, "Trim -", { viewModel.trimSelectedClip(-0.5f) })
                                StudioIconDockButton(Icons.Rounded.Add, "Trim +", { viewModel.trimSelectedClip(0.5f) })
                                StudioIconDockButton(Icons.Rounded.Pause, "Freeze", viewModel::freezeFrameSelectedClip, active = selectedClip?.frozen == true)
                                StudioIconDockButton(Icons.Rounded.Replay, "Reverse", {
                                    viewModel.updateSelectedClip { it.copy(reversed = !it.reversed) }
                                }, active = selectedClip?.reversed == true)
                                StudioIconDockButton(Icons.AutoMirrored.Rounded.RotateRight, "Rotate", {
                                    viewModel.updateAdjustments { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) }
                                })
                                StudioIconDockButton(Icons.Rounded.Flip, "Flip H", {
                                    viewModel.updateAdjustments { it.copy(flipHorizontal = !it.flipHorizontal) }
                                }, active = adjustments.flipHorizontal)
                                StudioIconDockButton(Icons.Rounded.Delete, "Delete", viewModel::removeSelectedClip, accent = SignalCoral)
                            }
                            Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                            val ratios = listOf("9:16", "16:9", "1:1")
                            StudioSegmentedControl(
                                options = listOf("9:16 Reels", "16:9 YT", "1:1 Square"),
                                selectedIndex = ratios.indexOf(aspectRatio).coerceAtLeast(0),
                                onSelect = { viewModel.setAspectRatio(ratios[it]) }
                            )
                            Text("Speed Control (${String.format(Locale.US, "%.1fx", selectedClip?.speed ?: 1f)})", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = selectedClip?.speed ?: 1f,
                                onValueChange = { sp -> viewModel.updateSelectedClip { it.copy(speed = sp) } },
                                valueRange = 0.1f..10.0f,
                                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Linear", "Montage", "Bullet", "Jump Cut").forEach { curve ->
                                    StudioOptionPill(curve, selectedClip?.speedCurve == curve, {
                                        viewModel.updateSelectedClip { it.copy(speedCurve = curve) }
                                    })
                                }
                            }
                        }

                        StudioToolTab.COLOR -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(FilterPreset.entries) { preset ->
                                    val selected = activeFilter == preset
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { viewModel.applyFilter(preset) }
                                    ) {
                                        DrawableThumb(
                                            key = selectedClip?.thumbnailKey ?: "sunset",
                                            contentDescription = preset.displayName,
                                            colorFilter = adjustmentsToComposeColorFilter(
                                                adjustments.copy(
                                                    brightness = preset.brightness,
                                                    contrast = preset.contrast,
                                                    saturation = preset.saturation,
                                                    warmth = preset.warmth
                                                )
                                            ),
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(if (selected) 2.dp else 1.dp, if (selected) ElectricCyan else StudioBorder, RoundedCornerShape(10.dp))
                                        )
                                        Text(preset.displayName, style = MaterialTheme.typography.labelSmall, color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            AdjustSlider("Brightness", adjustments.brightness, -0.4f..0.4f) { v -> viewModel.updateAdjustments { it.copy(brightness = v) } }
                            AdjustSlider("Contrast", adjustments.contrast, 0.5f..1.8f) { v -> viewModel.updateAdjustments { it.copy(contrast = v) } }
                            AdjustSlider("Saturation", adjustments.saturation, 0f..2f) { v -> viewModel.updateAdjustments { it.copy(saturation = v) } }
                            AdjustSlider("Exposure", adjustments.exposure, -0.3f..0.3f) { v -> viewModel.updateAdjustments { it.copy(exposure = v) } }
                            AdjustSlider("Warmth / HSL", adjustments.warmth, -0.4f..0.4f) { v -> viewModel.updateAdjustments { it.copy(warmth = v) } }
                            AdjustSlider("Sharpen", adjustments.sharpness, 0f..1f) { v -> viewModel.updateAdjustments { it.copy(sharpness = v) } }
                            AdjustSlider("Vignette", adjustments.vignette, 0f..0.6f) { v -> viewModel.updateAdjustments { it.copy(vignette = v) } }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("None", "Glitch", "Blur", "Retro VHS").forEach { fx ->
                                    StudioOptionPill(fx, adjustments.effect == fx, { viewModel.updateAdjustments { it.copy(effect = fx) } })
                                }
                            }
                        }

                        StudioToolTab.TEXT -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newOverlayText,
                                    onValueChange = { newOverlayText = it },
                                    placeholder = { Text("Add animated title or caption") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = {
                                        viewModel.addTextOverlay(newOverlayText, newOverlayFont, newOverlayAnim)
                                        newOverlayText = ""
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElectricCyan,
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), ElectricCyan)))
                                            .padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Add", color = Color(0xFF03191F), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Display", "Mono", "Minimal", "Bold").forEach { f ->
                                    StudioOptionPill(f, newOverlayFont == f, { newOverlayFont = f })
                                }
                            }
                            GradientActionButton(
                                text = "Generate AI Auto-Captions",
                                icon = Icons.Rounded.Subtitles,
                                loading = captionGenState is UiState.Loading,
                                onClick = { viewModel.generateStudioAutoCaptions() },
                                testTag = "studio_auto_captions_btn"
                            )
                            if (captionGenState is UiState.Error) {
                                Text((captionGenState as UiState.Error).message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Stickers", style = MaterialTheme.typography.titleSmall)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("✨", "🔥", "🎬", "💛", "🎵", "📸", "🚀", "🎉").forEach { emoji ->
                                    StudioOptionPill(emoji, emoji in stickers, { viewModel.toggleSticker(emoji) })
                                }
                            }
                            overlays.forEach { ov ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(StudioSurfaceHigh).padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ov.text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { viewModel.removeOverlay(ov.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_delete), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        StudioToolTab.AUDIO -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioSecondaryButton(
                                    text = "Record Voiceover",
                                    icon = Icons.Rounded.Mic,
                                    accent = SignalCoral,
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.addAudioClip("Voiceover #${audioClips.count { it.isVoiceover } + 1}", isVoiceover = true, durationSec = 8f)
                                        } else {
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                )
                                StudioOptionPill("SFX Whoosh", false, { viewModel.addAudioClip("SFX · Whoosh", durationSec = 2f) })
                                StudioOptionPill("SFX Pop", false, { viewModel.addAudioClip("SFX · Beat Pop", durationSec = 1f) })
                            }
                            Text("Royalty-Free Music Library", style = MaterialTheme.typography.titleSmall)
                            BuiltInMusicLibrary.tracks.take(6).forEach { track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(StudioSurfaceHigh).padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { scope.launch { AudioPreviewHelper.playBeatPreview(track) } }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${track.title}", tint = ElectricCyan)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${track.mood} · ${track.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StudioOptionPill("Use", false, { viewModel.addAudioClip(track.title, durationSec = track.durationSec.toFloat()) })
                                }
                            }
                            audioClips.firstOrNull()?.let { first ->
                                AdjustSlider("Track Volume (${(first.volume * 100).toInt()}%)", first.volume, 0f..1f) { v ->
                                    viewModel.updateAudioClip(first.id) { it.copy(volume = v) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Fade In", style = MaterialTheme.typography.labelLarge)
                                    Switch(checked = first.fadeIn, onCheckedChange = { f -> viewModel.updateAudioClip(first.id) { it.copy(fadeIn = f) } })
                                    Text("Fade Out", style = MaterialTheme.typography.labelLarge)
                                    Switch(checked = first.fadeOut, onCheckedChange = { f -> viewModel.updateAudioClip(first.id) { it.copy(fadeOut = f) } })
                                }
                            }
                        }

                        StudioToolTab.SMART -> {
                            ToggleRow("Chroma Key (Green Screen)", adjustments.chromaKeyEnabled) { v ->
                                viewModel.updateAdjustments { it.copy(chromaKeyEnabled = v) }
                            }
                            ToggleRow("AI Subject Cutout", adjustments.aiCutoutEnabled) { v ->
                                viewModel.updateAdjustments { it.copy(aiCutoutEnabled = v) }
                            }
                            ToggleRow("Picture-in-Picture (PiP)", adjustments.pipEnabled) { v ->
                                viewModel.updateAdjustments { it.copy(pipEnabled = v) }
                            }
                            ToggleRow("Keyframe Zoom Motion", adjustments.keyframeZoom) { v ->
                                viewModel.updateAdjustments { it.copy(keyframeZoom = v) }
                            }
                            Text("Mask Shape", style = MaterialTheme.typography.titleSmall)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MaskShape.entries.forEach { m ->
                                    StudioOptionPill(m.label, adjustments.maskShape == m, { viewModel.updateAdjustments { it.copy(maskShape = m) } })
                                }
                            }
                        }

                        StudioToolTab.TRANSITION -> {
                            Text("Clip Transition (${selectedClip?.label.orEmpty()})", style = MaterialTheme.typography.titleSmall)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransitionEffect.entries.forEach { tr ->
                                    StudioOptionPill(tr.label, selectedClip?.transition == tr, {
                                        viewModel.updateSelectedClip { it.copy(transition = tr) }
                                    })
                                }
                            }
                            Text("Transitions apply smoothly when scrubbing or exporting your timeline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Bottom Tool Tab Strip (CapCut-style raised icon dock)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E121D))
                        .border(1.dp, StudioBorder)
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StudioToolTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ElectricCyan.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("studio_tab_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 16.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(ElectricCyan)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportBottomSheet(
            projectTitle = title,
            isPhoto = false,
            initialResolution = resolution,
            initialAspectRatio = aspectRatio,
            onDismiss = { showExportSheet = false },
            onConfirmExport = { fmt, res, ratio ->
                showExportSheet = false
                scope.launch {
                    val bmp = MediaUtils.loadDrawableBitmap(context, MediaUtils.drawableForKey(selectedClip?.thumbnailKey ?: "hero"))
                    viewModel.exportPhotoOrSnapshot(context, title, fmt, res, ratio, bmp)
                }
            }
        )
    }
}

@Composable
private fun AdjustSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.2f", value), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
