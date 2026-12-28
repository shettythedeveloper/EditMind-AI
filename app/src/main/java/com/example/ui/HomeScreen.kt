package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.EditProject
import com.example.data.TemplateCatalog
import com.example.data.UiState
import com.example.data.safeProjectMode
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userEmail: String,
    viewModel: StudioViewModel,
    onOpenManualStudio: () -> Unit,
    onOpenAiHub: (initialWorkflow: Int) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenProjects: () -> Unit,
    onSignOut: () -> Unit
) {
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val customTemplatesState by viewModel.customTemplatesState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferencesState.collectAsStateWithLifecycle()
    var showAccountSheet by remember { mutableStateOf(false) }

    val recentProjects = (projectsState as? UiState.Success)?.data.orEmpty()
    val customCount = (customTemplatesState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "EditFlow",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(6.dp))
                        GlassChipBadge("AI STUDIO", ElectricCyan)
                    }
                    Text(
                        text = "Mobile-first video & photo studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showAccountSheet = true },
                    modifier = Modifier.testTag("account_settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricCyan, IrisViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userEmail.firstOrNull()?.uppercase() ?: "E",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF03191F)
                        )
                    }
                }
            }
        }

        // Atmospheric Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenManualStudio)
            ) {
                DrawableThumb(
                    key = "hero",
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF00B0D14),
                                    Color(0xB80B0D14),
                                    Color(0x330B0D14)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChipBadge("4K WATERMARK-FREE", StudioEmerald)
                        GlassChipBadge("${TemplateCatalog.allTemplates.size + customCount} TEMPLATES", IrisViolet)
                    }
                    Column {
                        Text(
                            text = "Create cinema edits\nin seconds.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${recentProjects.size} cloud projects synced to your account",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }

        // Two Prominent Primary Mode Cards
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "Choose Your Workflow",
                    subtitle = "Manual precision or Gemini-powered automation"
                )
                PrimaryModeCard(
                    badge = "MODE 1",
                    title = "Manual Editing Studio",
                    description = "Multi-track timeline, split, trim, speed curves, HSL color grading, chroma key, captions, voiceover & 110+ templates.",
                    accent = ElectricCyan,
                    icon = Icons.Rounded.Layers,
                    ctaText = "Open Studio",
                    onClick = onOpenManualStudio,
                    testTag = "open_manual_studio_card"
                )
                PrimaryModeCard(
                    badge = "MODE 2",
                    title = "AI-Based Editing",
                    description = "Optional demo style matching plus 4 smart Gemini workflows: Photo Edit, Beat-Sync Video, Guided Q&A & Re-Edit.",
                    accent = IrisViolet,
                    icon = Icons.Rounded.AutoAwesome,
                    ctaText = "Launch AI Hub",
                    onClick = { onOpenAiHub(0) },
                    testTag = "open_ai_hub_card"
                )
            }
        }

        // Quick-Launch Strip for the 4 Exact AI Workflows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(title = "4 AI Workflows", subtitle = "Tap to launch directly with demo matching")
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val items = listOf(
                        Triple(0, "AI Photo\nEditing", Icons.Rounded.AutoFixHigh to ElectricCyan),
                        Triple(1, "Photo-to-Video\nBeat Sync", Icons.Rounded.MovieCreation to IrisViolet),
                        Triple(2, "Guided Q&A\nCreator", Icons.Rounded.QuestionAnswer to SignalCoral),
                        Triple(3, "Re-Edit\nExisting Video", Icons.Rounded.VideoSettings to StudioEmerald)
                    )
                    items(items) { (index, label, iconPair) ->
                        Surface(
                            onClick = { onOpenAiHub(index) },
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .width(142.dp)
                                .testTag("ai_quick_card_$index")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(iconPair.second.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(iconPair.first, contentDescription = null, tint = iconPair.second, modifier = Modifier.size(20.dp))
                                }
                                Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // Featured Template Strip Shortcut
        item {
            Surface(
                onClick = onOpenTemplates,
                shape = RoundedCornerShape(18.dp),
                color = StudioSurfaceHigh,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        DrawableThumb("sunset", contentDescription = null, modifier = Modifier.fillMaxSize())
                        Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("110+ Free Templates & Import", style = MaterialTheme.typography.titleSmall)
                        Text("Reels, Travel, Birthday, Beatsync + JSON/XML/Link import", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                }
            }
        }

        // My Projects / History preview
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    title = "My Projects / History",
                    subtitle = "Saved videos, photos, drafts & Q&A inputs",
                    trailing = {
                        StudioSecondaryButton(
                            text = "See All",
                            onClick = onOpenProjects,
                            accent = ElectricCyan,
                            modifier = Modifier.height(40.dp)
                        )
                    }
                )
            }
        }

        if (recentProjects.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Collections, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                        Text("No saved projects yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Start a manual edit or run any Gemini AI workflow to save directly to your cloud history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentProjects.take(4), key = { it.id }) { proj ->
                RecentProjectRow(
                    project = proj,
                    onClick = {
                        viewModel.loadProjectIntoStudio(proj)
                        onOpenManualStudio()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    if (showAccountSheet) {
        var defaultRatio by remember(prefs) { mutableStateOf(prefs?.defaultAspectRatio ?: "9:16") }
        var defaultRes by remember(prefs) { mutableStateOf(prefs?.defaultResolution ?: "1080p") }
        var autoCap by remember(prefs) { mutableStateOf(prefs?.autoCaptionsEnabled ?: true) }
        val ratios = listOf("9:16", "16:9", "1:1")
        val resolutions = listOf("720p", "1080p", "4K")

        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false },
            containerColor = StudioSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Studio Preferences", style = MaterialTheme.typography.titleLarge)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Default Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                    StudioSegmentedControl(
                        options = ratios,
                        selectedIndex = ratios.indexOf(defaultRatio).coerceAtLeast(0),
                        onSelect = { defaultRatio = ratios[it] }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Default Export Resolution", style = MaterialTheme.typography.titleSmall)
                    StudioSegmentedControl(
                        options = resolutions,
                        selectedIndex = resolutions.indexOf(defaultRes).coerceAtLeast(1),
                        onSelect = { defaultRes = resolutions[it] }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Auto-captions default", style = MaterialTheme.typography.titleSmall)
                        Text("Synced across devices via Firestore", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoCap, onCheckedChange = { autoCap = it })
                }

                GradientActionButton(
                    text = "Save Preferences",
                    icon = Icons.Rounded.Settings,
                    onClick = {
                        viewModel.savePreferences(defaultRatio, defaultRes, autoCap)
                        showAccountSheet = false
                    }
                )

                StudioSecondaryButton(
                    text = stringResource(R.string.sign_out),
                    icon = Icons.Rounded.Logout,
                    accent = SignalCoral,
                    onClick = {
                        showAccountSheet = false
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "sign_out_button"
                )
            }
        }
    }
}

@Composable
private fun PrimaryModeCard(
    badge: String,
    title: String,
    description: String,
    accent: Color,
    icon: ImageVector,
    ctaText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = StudioSurface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.18f), Color(0xFF141824), Color(0xFF101420))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChipBadge(badge, accent)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.14f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            // Realistic glossy pill CTA button inside the card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = accent,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ctaText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (accent == ElectricCyan) Color(0xFF03191F) else Color.White
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = if (accent == ElectricCyan) Color(0xFF03191F) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RecentProjectRow(
    project: EditProject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrawableThumb(
                key = project.thumbnailKey,
                contentDescription = project.title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${safeProjectMode(project.mode).label} · ${project.aspectRatio} · ${project.resolution}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GlassChipBadge(
                text = project.status,
                accent = if (project.status == "EXPORTED") StudioEmerald else ElectricCyan
            )
        }
    }
}
