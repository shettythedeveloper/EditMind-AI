package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.StudioTemplate
import com.example.data.TemplateCatalog
import com.example.data.TemplateSourceType
import com.example.data.UiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    viewModel: StudioViewModel,
    onApplyTemplate: () -> Unit
) {
    val context = LocalContext.current
    val customTemplatesState by viewModel.customTemplatesState.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showImportSheet by remember { mutableStateOf(false) }

    val customTemplates = remember(customTemplatesState) {
        (customTemplatesState as? UiState.Success)?.data.orEmpty().map { ct ->
            StudioTemplate(
                id = ct.id,
                name = ct.name,
                category = ct.category,
                aspectRatio = ct.aspectRatio,
                durationSeconds = ct.durationSeconds.toInt(),
                filterPreset = ct.filterPreset,
                transitionStyle = ct.transitionStyle,
                musicMood = ct.musicMood,
                thumbnailKey = "hero",
                clipCount = 4,
                isCustom = true
            )
        }
    }

    val filteredTemplates by remember(searchQuery, selectedCategory, customTemplates) {
        derivedStateOf {
            val pool = when (selectedCategory) {
                "My Imports" -> customTemplates
                "All" -> customTemplates + TemplateCatalog.allTemplates
                else -> (customTemplates + TemplateCatalog.allTemplates).filter { it.category == selectedCategory }
            }
            if (searchQuery.isBlank()) pool
            else pool.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.filterPreset.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val categories = remember { listOf("All", "My Imports") + TemplateCatalog.categories.filter { it != "All" } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Templates Library",
                    subtitle = "${TemplateCatalog.allTemplates.size} free presets · ${customTemplates.size} imported",
                    trailing = {
                        Surface(
                            onClick = { showImportSheet = true },
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), ElectricCyan.copy(alpha = 0.6f)))),
                            modifier = Modifier.testTag("import_outside_template_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Brush.horizontalGradient(listOf(ElectricCyan, IrisViolet)))
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Import", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search 110+ templates, filters, moods...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("template_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (cat == "My Imports") IrisViolet.copy(alpha = 0.28f) else ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = if (cat == "My Imports") Color(0xFFDDD6FE) else ElectricCyan
                            )
                        )
                    }
                }
            }
        }

        if (filteredTemplates.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (selectedCategory == "My Imports") "No imported templates yet" else "No templates match '$searchQuery'",
                            style = MaterialTheme.typography.titleMedium
                        )
                        StudioSecondaryButton(
                            text = "Import Outside Template",
                            icon = Icons.Rounded.FileUpload,
                            accent = ElectricCyan,
                            onClick = { showImportSheet = true }
                        )
                    }
                }
            }
        } else {
            items(filteredTemplates, key = { it.id }) { tpl ->
                Surface(
                    onClick = {
                        viewModel.applyTemplateToStudio(tpl)
                        onApplyTemplate()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, if (tpl.isCustom) IrisViolet.copy(alpha = 0.5f) else StudioBorder),
                    modifier = Modifier.fillMaxWidth().testTag("template_card_${tpl.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        ) {
                            DrawableThumb(tpl.thumbnailKey, contentDescription = tpl.name, modifier = Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0B0D14))))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                GlassChipBadge(tpl.aspectRatio, if (tpl.isCustom) IrisViolet else ElectricCyan)
                                if (tpl.isCustom) {
                                    IconButton(
                                        onClick = { viewModel.deleteCustomTemplate(tpl.id) }
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = SignalCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(
                                text = "${tpl.durationSeconds}s · ${tpl.clipCount} clips",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                            )
                        }
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tpl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tpl.category} · ${tpl.filterPreset}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showImportSheet) {
        var sourceType by remember { mutableStateOf(TemplateSourceType.JSON) }
        var nameInput by remember { mutableStateOf("") }
        var categoryInput by remember { mutableStateOf("Reels") }
        var payloadInput by remember { mutableStateOf("") }

        val docPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri != null) {
                try {
                    val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    payloadInput = content.take(2000)
                    if (nameInput.isBlank()) nameInput = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Imported File"
                } catch (_: Exception) {
                    viewModel.showToast("Could not read selected file.")
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            containerColor = StudioSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Import Outside Template", style = MaterialTheme.typography.headlineMedium)
                Text("Upload a JSON/XML preset file or paste a shareable template link to save it into your personal cloud library.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                val sourceOptions = listOf(TemplateSourceType.JSON, TemplateSourceType.XML, TemplateSourceType.LINK)
                StudioSegmentedControl(
                    options = sourceOptions.map { it.name },
                    selectedIndex = sourceOptions.indexOf(sourceType).coerceAtLeast(0),
                    onSelect = { sourceType = sourceOptions[it] }
                )

                StudioSecondaryButton(
                    text = "Pick JSON / XML Template File",
                    icon = Icons.Rounded.UploadFile,
                    onClick = { docPicker.launch(arrayOf("application/json", "text/xml", "application/xml", "text/plain")) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Template Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = categoryInput,
                    onValueChange = { categoryInput = it },
                    label = { Text("Category (e.g., Reels, Travel, Cinematic)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = { payloadInput = it },
                    label = { Text(if (sourceType == TemplateSourceType.LINK) "Shareable URL" else "Paste ${sourceType.name} Preset") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                GradientActionButton(
                    text = "Save to My Templates",
                    icon = Icons.Rounded.FileUpload,
                    onClick = {
                        viewModel.importExternalTemplate(
                            name = nameInput,
                            category = categoryInput,
                            sourceType = sourceType,
                            rawContent = payloadInput,
                            reference = if (sourceType == TemplateSourceType.LINK) payloadInput else "${nameInput.ifBlank { "preset" }}.${sourceType.name.lowercase()}"
                        )
                        showImportSheet = false
                    },
                    testTag = "save_imported_template_btn"
                )
            }
        }
    }
}
