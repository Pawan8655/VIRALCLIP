package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BgMusicTrack
import com.example.data.model.SubtitleLanguage
import com.example.data.model.VideoProject
import com.example.data.model.ViralClip
import com.example.data.model.WatermarkPosition
import com.example.data.model.formatTimecode
import com.example.ui.components.VerticalShortPreviewStage
import com.example.ui.components.ViralScoreBadge
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ViralCrimson
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClipEditorScreen(
    project: VideoProject,
    initialClip: ViralClip,
    isOptimizing: Boolean,
    onBack: () -> Unit,
    onSave: (ViralClip) -> Unit,
    onExportMp4: (ViralClip) -> Unit,
    onAiOptimize: (ViralClip, (ViralClip) -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    var draft by remember(initialClip.id) { mutableStateOf(initialClip) }
    var highlightWordsCsv by remember(initialClip.id) {
        mutableStateOf(initialClip.highlightWords.joinToString(", "))
    }
    var isPlaying by remember { mutableStateOf(true) }

    val maxVideoDuration = project.durationSeconds.coerceAtLeast(draft.endSeconds + 10L).coerceAtLeast(60L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Edit Clip #%02d".format(draft.clipNumber),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    ViralScoreBadge(score = draft.engagementScore)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Clips",
                        tint = Color.White
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("editor_play_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = NeonEmerald
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianCard)
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Live 9:16 Vertical Preview Stage
                VerticalShortPreviewStage(
                    clip = draft,
                    thumbnailUrl = project.thumbnailUrl,
                    isPlaying = isPlaying,
                    modifier = Modifier.height(330.dp)
                )

                // Trim Timeline Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Trim Timestamps",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${formatTimecode(draft.startSeconds)} – ${formatTimecode(draft.endSeconds)} (${draft.durationSeconds}s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPulse
                            )
                        }

                        val rangeMin = (draft.startSeconds - 45L).coerceAtLeast(0L).toFloat()
                        val rangeMax = (draft.endSeconds + 45L).coerceAtMost(maxVideoDuration).toFloat().coerceAtLeast(rangeMin + 10f)

                        RangeSlider(
                            value = draft.startSeconds.toFloat().coerceIn(rangeMin, rangeMax - 5f)..draft.endSeconds.toFloat().coerceIn(rangeMin + 5f, rangeMax),
                            onValueChange = { range ->
                                val s = range.start.roundToLong().coerceAtLeast(0L)
                                val e = range.endInclusive.roundToLong().coerceAtLeast(s + 5L)
                                draft = draft.copy(startSeconds = s, endSeconds = e)
                            },
                            valueRange = rangeMin..rangeMax,
                            colors = SliderDefaults.colors(
                                thumbColor = ViralCrimson,
                                activeTrackColor = ViralCrimson
                            )
                        )
                    }
                }

                // AI Captions, Subtitles & Highlighted Words
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Subtitles & Viral Hook",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            OutlinedButton(
                                onClick = {
                                    onAiOptimize(draft) { updated ->
                                        draft = updated
                                        highlightWordsCsv = updated.highlightWords.joinToString(", ")
                                    }
                                },
                                enabled = !isOptimizing,
                                border = BorderStroke(1.dp, ElectricViolet),
                                modifier = Modifier.testTag("editor_ai_optimize_button")
                            ) {
                                if (isOptimizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = ElectricViolet,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricViolet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Rewrite", color = ElectricViolet)
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubtitleLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = draft.parsedLanguage == lang,
                                    onClick = { draft = draft.copy(subtitleLanguage = lang.name) },
                                    label = { Text(lang.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricViolet,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        EditorTextField(
                            value = draft.title,
                            onValueChange = { draft = draft.copy(title = it.take(160)) },
                            label = "Clip Title"
                        )
                        EditorTextField(
                            value = draft.hookText,
                            onValueChange = { draft = draft.copy(hookText = it.take(160)) },
                            label = "Opening 2s Hook Overlay"
                        )
                        EditorTextField(
                            value = draft.englishSubtitle,
                            onValueChange = { draft = draft.copy(englishSubtitle = it.take(800)) },
                            label = "English Subtitles",
                            maxLines = 4
                        )
                        EditorTextField(
                            value = draft.hindiSubtitle,
                            onValueChange = { draft = draft.copy(hindiSubtitle = it.take(800)) },
                            label = "Hindi Subtitles (हिन्दी)",
                            maxLines = 4
                        )
                        EditorTextField(
                            value = highlightWordsCsv,
                            onValueChange = { csv ->
                                highlightWordsCsv = csv
                                val parsed = csv.split(",")
                                    .map { it.trim().take(40) }
                                    .filter { it.isNotBlank() }
                                    .take(12)
                                draft = draft.copy(highlightWords = parsed)
                            },
                            label = "Highlighted Power Words (comma separated)"
                        )
                    }
                }

                // Professional Video Editing Controls
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Pro Shorts Editing Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )

                        EditorToggleRow(
                            title = "Auto 9:16 Vertical Crop",
                            subtitle = "Frame widescreen footage cleanly for Shorts & Reels",
                            checked = draft.autoCropVertical,
                            onCheckedChange = { draft = draft.copy(autoCropVertical = it) }
                        )
                        EditorToggleRow(
                            title = "Face & Speaker Tracking",
                            subtitle = "Keep the active speaker centered during cuts",
                            checked = draft.faceTracking,
                            onCheckedChange = { draft = draft.copy(faceTracking = it) }
                        )
                        EditorToggleRow(
                            title = "Auto Dynamic Zoom Effects",
                            subtitle = "Subtle punch-in motion for high viewer retention",
                            checked = draft.autoZoom,
                            onCheckedChange = { draft = draft.copy(autoZoom = it) }
                        )
                        EditorToggleRow(
                            title = "Remove Unnecessary Silence",
                            subtitle = "Tighten pauses between spoken phrases",
                            checked = draft.removeSilence,
                            onCheckedChange = { draft = draft.copy(removeSilence = it) }
                        )
                        EditorToggleRow(
                            title = "Keep Original Audio",
                            subtitle = "Preserve original voice track in MP4 export",
                            checked = draft.keepOriginalAudio,
                            onCheckedChange = { draft = draft.copy(keepOriginalAudio = it) }
                        )

                        Text(
                            text = "Optional Background Music",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BgMusicTrack.entries.forEach { track ->
                                FilterChip(
                                    selected = draft.parsedBgMusic == track,
                                    onClick = { draft = draft.copy(bgMusicTrack = track.name) },
                                    label = { Text(track.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ViralCrimson,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        EditorTextField(
                            value = draft.watermarkText,
                            onValueChange = { draft = draft.copy(watermarkText = it.take(60)) },
                            label = "Custom Branding / Watermark"
                        )

                        Text(
                            text = "Watermark Placement",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WatermarkPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = draft.parsedWatermarkPosition == pos,
                                    onClick = { draft = draft.copy(watermarkPosition = pos.name) },
                                    label = { Text(pos.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricViolet,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Action Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportMp4(draft) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("editor_export_mp4_button"),
                        border = BorderStroke(1.dp, CyanPulse)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = CyanPulse,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export MP4", color = CyanPulse)
                    }

                    Button(
                        onClick = { onSave(draft) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("editor_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save_changes), fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        maxLines = maxLines,
        singleLine = maxLines == 1,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = ObsidianElevated,
            unfocusedContainerColor = ObsidianElevated
        )
    )
}

@Composable
private fun EditorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBase,
                checkedTrackColor = NeonEmerald
            )
        )
    }
}
