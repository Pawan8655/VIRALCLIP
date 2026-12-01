package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BatchExportProgress
import com.example.data.model.HighlightCategory
import com.example.data.model.UiState
import com.example.data.model.VideoProject
import com.example.data.model.ViralClip
import com.example.data.model.formatTimecode
import com.example.ui.components.CategoryPill
import com.example.ui.components.ExportStatusChip
import com.example.ui.components.VerticalShortPreviewStage
import com.example.ui.components.ViralScoreBadge
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ViralCrimson

@Composable
fun ClipsGalleryScreen(
    activeProject: VideoProject?,
    clipsState: UiState<List<ViralClip>>,
    exportProgress: BatchExportProgress,
    onGoToCreate: () -> Unit,
    onToggleSelect: (ViralClip) -> Unit,
    onSelectAll: (List<ViralClip>, Boolean) -> Unit,
    onEditClip: (ViralClip) -> Unit,
    onDownloadSingle: (ViralClip) -> Unit,
    onDownloadSelectedMp4s: (List<ViralClip>) -> Unit,
    onDownloadBulkZip: (List<ViralClip>) -> Unit,
    onRetryFailed: (List<ViralClip>) -> Unit,
    onShareLastExport: () -> Unit,
    onClearExportBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<HighlightCategory?>(null) }
    var sortByScore by remember { mutableStateOf(true) }
    var previewingClip by remember { mutableStateOf<ViralClip?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        if (activeProject == null) {
            EmptyClipsPlaceholder(onGoToCreate = onGoToCreate)
            return@Box
        }

        when (clipsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ViralCrimson)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = clipsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                val allClips = clipsState.data
                if (allClips.isEmpty()) {
                    EmptyClipsPlaceholder(onGoToCreate = onGoToCreate)
                } else {
                    val filteredClips = remember(allClips, selectedCategory, sortByScore) {
                        val base = if (selectedCategory == null) {
                            allClips
                        } else {
                            allClips.filter { it.parsedCategory == selectedCategory }
                        }
                        if (sortByScore) {
                            base.sortedByDescending { it.engagementScore }
                        } else {
                            base.sortedBy { it.clipNumber }
                        }
                    }

                    val selectedClips = remember(allClips) { allClips.filter { it.selected } }
                    val allSelected = selectedClips.size == allClips.size && allClips.isNotEmpty()

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = when {
                            maxWidth >= 960.dp -> 4
                            maxWidth >= 620.dp -> 3
                            else -> 2
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Header Banner + Bulk Action Controls
                            item(span = { GridItemSpan(columns) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ProjectSummaryBanner(
                                        project = activeProject,
                                        totalClips = allClips.size,
                                        selectedCount = selectedClips.size
                                    )

                                    // Engagement Potential Disclaimer
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = ObsidianElevated,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = CyanPulse,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.disclaimer_engagement_score),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Batch Export Progress Panel
                                    AnimatedVisibility(
                                        visible = exportProgress.active ||
                                            exportProgress.outputSummary != null ||
                                            exportProgress.errorMessage != null
                                    ) {
                                        BatchExportProgressBanner(
                                            progress = exportProgress,
                                            onRetryFailed = { onRetryFailed(allClips) },
                                            onShare = onShareLastExport,
                                            onDismiss = onClearExportBanner
                                        )
                                    }

                                    // Bulk Actions Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onDownloadBulkZip(selectedClips.ifEmpty { allClips }) },
                                            enabled = !exportProgress.active,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("bulk_download_zip_button"),
                                            shape = MaterialTheme.shapes.small,
                                            colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FolderZip,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "ZIP (${selectedClips.ifEmpty { allClips }.size})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onDownloadSelectedMp4s(selectedClips) },
                                            enabled = !exportProgress.active && selectedClips.isNotEmpty(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("bulk_download_mp4_button"),
                                            shape = MaterialTheme.shapes.small,
                                            border = BorderStroke(1.dp, ElectricViolet)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = null,
                                                tint = ElectricViolet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "MP4s (${selectedClips.size})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Selection & Sort Toolbar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onSelectAll(allClips, !allSelected) },
                                            modifier = Modifier.testTag("select_all_clips_button")
                                        ) {
                                            Icon(
                                                imageVector = if (allSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                                contentDescription = null,
                                                tint = NeonEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (allSelected) "Deselect All" else "Select All (${allClips.size})",
                                                color = NeonEmerald
                                            )
                                        }

                                        TextButton(onClick = { sortByScore = !sortByScore }) {
                                            Icon(
                                                imageVector = Icons.Filled.Sort,
                                                contentDescription = null,
                                                tint = CyanPulse,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (sortByScore) "Top Viral Score" else "Timeline Order",
                                                color = CyanPulse
                                            )
                                        }
                                    }

                                    // Category Filter Chips
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        item {
                                            FilterChip(
                                                selected = selectedCategory == null,
                                                onClick = { selectedCategory = null },
                                                label = { Text("All (${allClips.size})") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ViralCrimson,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                        items(HighlightCategory.entries) { cat ->
                                            val count = allClips.count { it.parsedCategory == cat }
                                            if (count > 0) {
                                                FilterChip(
                                                    selected = selectedCategory == cat,
                                                    onClick = {
                                                        selectedCategory = if (selectedCategory == cat) null else cat
                                                    },
                                                    label = { Text("${cat.label} ($count)") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = ElectricViolet,
                                                        selectedLabelColor = Color.White
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 20-30 Generated Viral Clips Grid
                            items(filteredClips, key = { it.id.ifBlank { "clip_${it.clipNumber}" } }) { clip ->
                                ViralClipGridCard(
                                    clip = clip,
                                    thumbnailUrl = activeProject.thumbnailUrl,
                                    exportBusy = exportProgress.active,
                                    onToggleSelect = { onToggleSelect(clip) },
                                    onPreview = { previewingClip = clip },
                                    onEdit = { onEditClip(clip) },
                                    onDownload = { onDownloadSingle(clip) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Live Vertical Clip Preview Modal
    val activePreview = previewingClip
    if (activePreview != null && activeProject != null) {
        ClipPreviewDialog(
            clip = activePreview,
            thumbnailUrl = activeProject.thumbnailUrl,
            onDismiss = { previewingClip = null },
            onEdit = {
                previewingClip = null
                onEditClip(activePreview)
            },
            onDownload = {
                previewingClip = null
                onDownloadSingle(activePreview)
            }
        )
    }
}

@Composable
private fun ProjectSummaryBanner(
    project: VideoProject,
    totalClips: Int,
    selectedCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (project.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = project.thumbnailUrl,
                    contentDescription = "Active project thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 76.dp, height = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.videoTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$totalClips Shorts • $selectedCount Selected • Avg Score ${project.avgEngagementScore}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonEmerald
                )
            }
        }
    }
}

@Composable
private fun ViralClipGridCard(
    clip: ViralClip,
    thumbnailUrl: String,
    exportBusy: Boolean,
    onToggleSelect: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clip_card_${clip.clipNumber}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(
            width = if (clip.selected) 1.5.dp else 1.dp,
            color = if (clip.selected) ViralCrimson.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column {
            // 9:16 Vertical Thumbnail Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 11f)
                    .clickable(onClick = onPreview)
            ) {
                if (thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = "Clip #${clip.clipNumber} preview thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(ObsidianElevated, ElectricViolet.copy(alpha = 0.4f))
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBase.copy(alpha = 0.65f),
                                    Color.Transparent,
                                    ObsidianBase.copy(alpha = 0.90f)
                                )
                            )
                        )
                )

                // Top Row: Clip # + Selection Checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBase.copy(alpha = 0.82f)
                    ) {
                        Text(
                            text = "#%02d".format(clip.clipNumber),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleSelect,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ObsidianBase.copy(alpha = 0.75f))
                            .testTag("clip_select_${clip.clipNumber}")
                    ) {
                        Icon(
                            imageVector = if (clip.selected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = if (clip.selected) "Deselect clip" else "Select clip",
                            tint = if (clip.selected) ViralCrimson else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Center Play Preview Button
                Surface(
                    shape = CircleShape,
                    color = ObsidianBase.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Preview clip #${clip.clipNumber}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Bottom Overlay: Timestamp + Duration + Score
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBase.copy(alpha = 0.84f)
                        ) {
                            Text(
                                text = "${formatTimecode(clip.startSeconds)}–${formatTimecode(clip.endSeconds)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        ViralScoreBadge(score = clip.engagementScore)
                    }
                }
            }

            // Card Details & Action Buttons
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(category = clip.parsedCategory)
                    Text(
                        text = "${clip.durationSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                }

                ExportStatusChip(status = clip.parsedExportStatus)

                Text(
                    text = clip.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianElevated)
                            .testTag("clip_preview_${clip.clipNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Preview clip",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianElevated)
                            .testTag("clip_edit_${clip.clipNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit clip",
                            tint = ElectricViolet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDownload,
                        enabled = !exportBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ViralCrimson.copy(alpha = 0.20f))
                            .testTag("clip_download_${clip.clipNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download MP4",
                            tint = ViralCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchExportProgressBanner(
    progress: BatchExportProgress,
    onRetryFailed: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
        border = BorderStroke(
            1.dp,
            when {
                progress.errorMessage != null -> MaterialTheme.colorScheme.error
                progress.active -> ElectricViolet
                else -> NeonEmerald
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = progress.modeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (!progress.active) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss export status",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (progress.active) {
                LinearProgressIndicator(
                    progress = { progress.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = NeonEmerald,
                    trackColor = ObsidianCard
                )
                Text(
                    text = "Rendering clip #${progress.currentClipNumber} • ${progress.completedCount}/${progress.totalClips} done",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPulse
                )
            }

            if (progress.outputSummary != null) {
                Text(
                    text = progress.outputSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonEmerald
                )
            }
            if (progress.errorMessage != null) {
                Text(
                    text = progress.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!progress.active) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (progress.lastExportedPath != null) {
                        Button(
                            onClick = onShare,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share File")
                        }
                    }
                    if (progress.failedClipIds.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onRetryFailed,
                            border = BorderStroke(1.dp, ViralCrimson),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = ViralCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry (${progress.failedClipIds.size})", color = ViralCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipPreviewDialog(
    clip: ViralClip,
    thumbnailUrl: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDownload: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clip #%02d • ${formatTimecode(clip.startSeconds)}–${formatTimecode(clip.endSeconds)}".format(clip.clipNumber),
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPulse
                        )
                        Text(
                            text = clip.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(370.dp)
                        .clickable { isPlaying = !isPlaying },
                    contentAlignment = Alignment.Center
                ) {
                    VerticalShortPreviewStage(
                        clip = clip,
                        thumbnailUrl = thumbnailUrl,
                        isPlaying = isPlaying,
                        modifier = Modifier.height(370.dp)
                    )
                    if (!isPlaying) {
                        Surface(
                            shape = CircleShape,
                            color = ObsidianBase.copy(alpha = 0.78f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Resume preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = clip.viralReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Clip")
                    }
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("MP4")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyClipsPlaceholder(onGoToCreate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = ViralCrimson.copy(alpha = 0.16f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = ViralCrimson,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "No Viral Clips Yet",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Paste an authorized YouTube URL in the Create studio to automatically generate 20–30 vertical Shorts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onGoToCreate,
            colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson),
            modifier = Modifier.height(48.dp)
        ) {
            Text("Create Your First Batch")
        }
    }
}
