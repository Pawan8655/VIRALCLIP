package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnalysisProgress
import com.example.data.model.ClipDurationMode
import com.example.data.model.SubtitleLanguage
import com.example.data.model.formatTimecode
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ViralCrimson
import com.example.ui.viewmodel.GeneratorFormState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    formState: GeneratorFormState,
    analysisProgress: AnalysisProgress,
    totalProjectsCount: Int,
    onUrlChange: (String) -> Unit,
    onFetchInfo: () -> Unit,
    onAttachLocalVideo: (Uri) -> Unit,
    onOwnershipToggle: (Boolean) -> Unit,
    onClipCountChange: (Int) -> Unit,
    onDurationModeChange: (ClipDurationMode) -> Unit,
    onCustomDurationChange: (Int) -> Unit,
    onAllowOverlapChange: (Boolean) -> Unit,
    onSubtitleLanguageChange: (SubtitleLanguage) -> Unit,
    onWatermarkChange: (String) -> Unit,
    onExtraNotesChange: (String) -> Unit,
    onGenerateClips: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachLocalVideo(uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Studio Hero Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1795893074910),
                        contentDescription = "ViralClip AI studio hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianBase.copy(alpha = 0.94f),
                                        ObsidianBase.copy(alpha = 0.70f),
                                        ObsidianBase.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ViralCrimson.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, ViralCrimson.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "9:16 • 1080×1920 • H.264",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (totalProjectsCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ElectricViolet.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = "$totalProjectsCount Projects",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Column {
                            Text(
                                text = "ViralClip AI Studio",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Generate 20–30 vertical Shorts with Hindi & English captions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Live AI Analysis Progress Banner
            AnimatedVisibility(visible = analysisProgress.active || analysisProgress.errorMessage != null) {
                AnalysisProgressCard(
                    progress = analysisProgress,
                    onRetry = onGenerateClips,
                    onDismiss = onDismissError
                )
            }

            // 1. YouTube Video Input Section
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
                    Text(
                        text = "1. Authorized Source Video",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = formState.youtubeUrl,
                        onValueChange = onUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("youtube_url_input"),
                        label = { Text(stringResource(R.string.label_youtube_url)) },
                        placeholder = { Text(stringResource(R.string.hint_youtube_url)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = "YouTube link icon",
                                tint = ViralCrimson
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ViralCrimson,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onFetchInfo,
                            enabled = !formState.isFetchingMetadata && !analysisProgress.active,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("fetch_video_button"),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                        ) {
                            if (formState.isFetchingMetadata) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_fetch_video))
                        }

                        OutlinedButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            enabled = !analysisProgress.active,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("attach_master_video_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoFile,
                                contentDescription = null,
                                tint = CyanPulse,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (formState.videoMetadata?.localVideoUri != null) "Master Attached" else "Attach MP4",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (formState.metadataError != null) {
                        Text(
                            text = formState.metadataError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Fetched Video Preview Card
                    val meta = formState.videoMetadata
                    if (meta != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (meta.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = meta.thumbnailUrl,
                                        contentDescription = "Fetched YouTube video thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 104.dp, height = 66.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 104.dp, height = 66.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianCard),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VideoFile,
                                            contentDescription = null,
                                            tint = CyanPulse
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = meta.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = meta.channelName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Schedule,
                                                contentDescription = null,
                                                tint = CyanPulse,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = formatTimecode(meta.durationSeconds),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanPulse
                                            )
                                        }
                                        if (meta.hasCaptions) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.ClosedCaption,
                                                    contentDescription = null,
                                                    tint = NeonEmerald,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Captions Ready",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Ownership & Copyright Permission Confirmation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = formState.ownershipConfirmed,
                            onCheckedChange = onOwnershipToggle,
                            modifier = Modifier.testTag("ownership_confirm_checkbox"),
                            colors = CheckboxDefaults.colors(
                                checkedColor = NeonEmerald,
                                checkmarkColor = ObsidianBase
                            )
                        )
                        Text(
                            text = stringResource(R.string.label_ownership_confirm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 2. Batch Clip Generation Configuration
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "2. AI Clip Batch Configuration",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Clip Count Slider (20-30 clips)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Auto-Generate Clip Count",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ViralCrimson.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${formState.targetClipCount} Clips",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ViralCrimson,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Slider(
                            value = formState.targetClipCount.toFloat(),
                            onValueChange = { onClipCountChange(it.roundToInt()) },
                            valueRange = 20f..30f,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = ViralCrimson,
                                activeTrackColor = ViralCrimson
                            )
                        )
                    }

                    // Duration Options (15s, 30s, 45s, 60s, Custom)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Clip Duration",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClipDurationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = formState.durationMode == mode,
                                    onClick = { onDurationModeChange(mode) },
                                    label = { Text(mode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ViralCrimson,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        AnimatedVisibility(visible = formState.durationMode == ClipDurationMode.CUSTOM) {
                            Column {
                                Text(
                                    text = "Custom Duration: ${formState.customDurationSeconds} seconds",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPulse
                                )
                                Slider(
                                    value = formState.customDurationSeconds.toFloat(),
                                    onValueChange = { onCustomDurationChange(it.roundToInt()) },
                                    valueRange = 10f..90f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CyanPulse,
                                        activeTrackColor = CyanPulse
                                    )
                                )
                            }
                        }
                    }

                    // Subtitle Language (English / Hindi / Bilingual)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Auto Subtitle Language",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SubtitleLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = formState.subtitleLanguage == lang,
                                    onClick = { onSubtitleLanguageChange(lang) },
                                    label = { Text(lang.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricViolet,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    // Avoid Overlap Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avoid Duplicate / Overlapping Clips",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Keep every generated clip strictly distinct along the timeline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !formState.allowOverlap,
                            onCheckedChange = { avoid -> onAllowOverlapChange(!avoid) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBase,
                                checkedTrackColor = NeonEmerald
                            )
                        )
                    }

                    // Custom Branding & Focus Notes
                    OutlinedTextField(
                        value = formState.watermarkText,
                        onValueChange = onWatermarkChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watermark_input"),
                        label = { Text("Custom Branding / Watermark") },
                        placeholder = { Text("@YourChannel") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        )
                    )

                    OutlinedTextField(
                        value = formState.extraNotes,
                        onValueChange = onExtraNotesChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("AI Highlight Focus (Optional)") },
                        placeholder = { Text("e.g., focus on funny banter, top tips, or emotional quotes") },
                        maxLines = 2,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated
                        )
                    )
                }
            }

            // Primary CTA Button
            Button(
                onClick = onGenerateClips,
                enabled = !analysisProgress.active,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("generate_viral_clips_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ViralCrimson,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${stringResource(R.string.action_generate_clips)} (${formState.targetClipCount})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AnalysisProgressCard(
    progress: AnalysisProgress,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val isError = progress.errorMessage != null
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else ObsidianElevated
        ),
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error else ElectricViolet
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isError) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "Analysis error",
                        tint = MaterialTheme.colorScheme.error
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = ViralCrimson,
                        strokeWidth = 2.5.dp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isError) "Analysis Interrupted" else progress.stageLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = progress.errorMessage ?: progress.detailLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isError) {
                    Text(
                        text = "${(progress.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonEmerald
                    )
                }
            }

            if (!isError) {
                LinearProgressIndicator(
                    progress = { progress.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = ViralCrimson,
                    trackColor = ObsidianCard
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Dismiss")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = ViralCrimson)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Analysis")
                    }
                }
            }
        }
    }
}
