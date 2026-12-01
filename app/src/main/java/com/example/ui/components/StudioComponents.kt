package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.BgMusicTrack
import com.example.data.model.ClipExportStatus
import com.example.data.model.HighlightCategory
import com.example.data.model.SubtitleLanguage
import com.example.data.model.ViralClip
import com.example.data.model.WatermarkPosition
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.ViralCrimson

@Composable
fun ViralScoreBadge(
    score: Long,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        score >= 90L -> NeonEmerald
        score >= 80L -> CyanPulse
        else -> SignalAmber
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = badgeColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Engagement potential score",
                tint = badgeColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "$score",
                style = MaterialTheme.typography.labelMedium,
                color = badgeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategoryPill(
    category: HighlightCategory,
    modifier: Modifier = Modifier
) {
    val tint = when (category) {
        HighlightCategory.STRONG_HOOK -> ViralCrimson
        HighlightCategory.FUNNY -> SignalAmber
        HighlightCategory.EMOTIONAL -> Color(0xFFFF6EC7)
        HighlightCategory.EDUCATIONAL, HighlightCategory.IMPORTANT_INFO -> CyanPulse
        HighlightCategory.HIGH_ENERGY, HighlightCategory.SURPRISING -> NeonEmerald
        else -> ElectricViolet
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.16f)
    ) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ExportStatusChip(
    status: ClipExportStatus,
    modifier: Modifier = Modifier
) {
    if (status == ClipExportStatus.IDLE) return
    val color = when (status) {
        ClipExportStatus.COMPLETED -> NeonEmerald
        ClipExportStatus.PROCESSING, ClipExportStatus.QUEUED -> ElectricViolet
        ClipExportStatus.FAILED -> MaterialTheme.colorScheme.error
        ClipExportStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun VerticalShortPreviewStage(
    clip: ViralClip,
    thumbnailUrl: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "short_preview")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clip_progress"
    )
    val effectiveProgress = if (isPlaying) progress else 0.18f
    val zoomScale = if (clip.autoZoom && isPlaying) 1.0f + (0.12f * effectiveProgress) else 1.0f

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianBase)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        // 1. Source Video Frame / Thumbnail with 9:16 Vertical Crop + Auto Zoom
        if (thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = "Vertical short preview frame for ${clip.title}",
                contentScale = if (clip.autoCropVertical) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ObsidianCard, ElectricViolet.copy(alpha = 0.35f), ObsidianBase)
                        )
                    )
            )
        }

        // 2. Dark studio vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBase.copy(alpha = 0.55f),
                            Color.Transparent,
                            ObsidianBase.copy(alpha = 0.45f),
                            ObsidianBase.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // 3. Face/Speaker Tracking Reticle Indicator
        if (clip.faceTracking) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 48.dp)
                    .size(width = 112.dp, height = 132.dp)
                    .border(
                        width = 1.5.dp,
                        color = NeonEmerald.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                    shape = RoundedCornerShape(50),
                    color = ObsidianBase.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FaceRetouchingNatural,
                            contentDescription = "Face tracking active",
                            tint = NeonEmerald,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "SPEAKER LOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonEmerald,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // 4. Watermark Overlay
        if (clip.watermarkText.isNotBlank()) {
            val wmAlignment = when (clip.parsedWatermarkPosition) {
                WatermarkPosition.TOP_LEFT -> Alignment.TopStart
                WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
                WatermarkPosition.BOTTOM -> Alignment.BottomCenter
            }
            Surface(
                modifier = Modifier
                    .align(wmAlignment)
                    .padding(
                        top = 12.dp,
                        start = 12.dp,
                        end = 12.dp,
                        bottom = if (clip.parsedWatermarkPosition == WatermarkPosition.BOTTOM) 10.dp else 12.dp
                    ),
                shape = RoundedCornerShape(50),
                color = ObsidianBase.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = clip.watermarkText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // 5. Opening Hook Banner
        if (clip.hookText.isNotBlank() && effectiveProgress < 0.45f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp, start = 14.dp, end = 14.dp),
                shape = RoundedCornerShape(10.dp),
                color = ViralCrimson
            ) {
                Text(
                    text = clip.hookText.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // 6. Highlighted Hindi/English Subtitles + Animated Waveform
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val captionDisplay = buildHighlightedCaption(clip)
            if (captionDisplay.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBase.copy(alpha = 0.76f)
                ) {
                    Text(
                        text = captionDisplay,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 19.sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Audio + Timeline Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (clip.keepOriginalAudio) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Original audio kept",
                        tint = NeonEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (clip.parsedBgMusic != BgMusicTrack.NONE) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Background music active",
                        tint = ElectricViolet,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                ) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        size = size,
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = ViralCrimson,
                        topLeft = Offset.Zero,
                        size = Size(size.width * effectiveProgress, size.height),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
        }
    }
}

private fun buildHighlightedCaption(clip: ViralClip) = buildAnnotatedString {
    val raw = when (clip.parsedLanguage) {
        SubtitleLanguage.ENGLISH -> clip.englishSubtitle.ifBlank { clip.hindiSubtitle }
        SubtitleLanguage.HINDI -> clip.hindiSubtitle.ifBlank { clip.englishSubtitle }
        SubtitleLanguage.BILINGUAL -> listOf(
            clip.englishSubtitle.lineSequence().firstOrNull().orEmpty(),
            clip.hindiSubtitle.lineSequence().firstOrNull().orEmpty()
        ).filter { it.isNotBlank() }.joinToString("\n")
    }
    if (raw.isBlank()) return@buildAnnotatedString

    append(raw)
    for (word in clip.highlightWords) {
        if (word.isBlank()) continue
        var startIdx = raw.indexOf(word, ignoreCase = true)
        while (startIdx >= 0) {
            addStyle(
                style = SpanStyle(
                    color = SignalAmber,
                    fontWeight = FontWeight.ExtraBold
                ),
                start = startIdx,
                end = (startIdx + word.length).coerceAtMost(raw.length)
            )
            startIdx = raw.indexOf(word, startIdx + word.length, ignoreCase = true)
        }
    }
}
