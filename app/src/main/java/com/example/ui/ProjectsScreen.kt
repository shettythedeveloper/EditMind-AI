package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UiState
import com.example.data.safeProjectMode
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface

@Composable
fun ProjectsScreen(
    viewModel: StudioViewModel,
    onOpenProjectInStudio: () -> Unit
) {
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportHistoryState.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) } // 0 = Projects, 1 = Exports

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "My Projects / History",
                subtitle = "Private cloud library synced with your Google account"
            )
        }
        item {
            StudioSegmentedControl(
                options = listOf("Saved Projects", "Export History"),
                selectedIndex = tab,
                onSelect = { tab = it },
                activeColor = if (tab == 0) ElectricCyan else StudioEmerald
            )
        }

        if (tab == 0) {
            when (val s = projectsState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
                is UiState.Error -> item { ErrorCard(s.message) }
                is UiState.Success -> {
                    if (s.data.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                title = "No projects yet",
                                body = "Save a manual edit or run any AI workflow to see your drafts, videos, photos, and Q&A inputs here."
                            )
                        }
                    } else {
                        items(s.data, key = { it.id }) { proj ->
                            Surface(
                                onClick = {
                                    viewModel.loadProjectIntoStudio(proj)
                                    onOpenProjectInStudio()
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DrawableThumb(
                                        key = proj.thumbnailKey,
                                        contentDescription = proj.title,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(proj.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${safeProjectMode(proj.mode).label} · ${proj.aspectRatio} · ${proj.resolution}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                        if (proj.qaPurpose.isNotBlank()) {
                                            Text("Q&A: ${proj.qaPurpose} · ${proj.qaAudience} · ${proj.qaMood}", style = MaterialTheme.typography.bodySmall, color = IrisViolet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        } else if (proj.summary.isNotBlank()) {
                                            Text(proj.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteProject(proj.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = SignalCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        } else {
            when (val s = exportState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = StudioEmerald) }
                is UiState.Error -> item { ErrorCard(s.message) }
                is UiState.Success -> {
                    if (s.data.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                title = "No exports yet",
                                body = "Export a watermark-free photo or video from the Studio or AI Photo editor to track it here."
                            )
                        }
                    } else {
                        items(s.data, key = { it.id }) { exp ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(26.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(exp.projectTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${exp.format} · ${exp.resolution} · ${exp.aspectRatio} · Watermark-free", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    GlassChipBadge("DONE", StudioEmerald)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
        }
    }
}
