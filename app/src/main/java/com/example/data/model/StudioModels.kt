package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HighlightCategory(val label: String) {
    STRONG_HOOK("Strong Hook"),
    INTERESTING("Interesting"),
    FUNNY("Funny"),
    EMOTIONAL("Emotional"),
    SURPRISING("Surprising"),
    IMPORTANT_INFO("Important Info"),
    POWERFUL_DIALOGUE("Dialogue"),
    HIGH_ENERGY("High Energy"),
    EDUCATIONAL("Educational");

    companion object {
        fun fromRaw(raw: String?): HighlightCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INTERESTING
    }
}

enum class SubtitleLanguage(val label: String) {
    ENGLISH("English"),
    HINDI("Hindi (हिन्दी)"),
    BILINGUAL("Hindi + English");

    companion object {
        fun fromRaw(raw: String?): SubtitleLanguage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BILINGUAL
    }
}

enum class BgMusicTrack(val label: String) {
    NONE("None (Original Audio)"),
    LOFI_PULSE("Lo-Fi Pulse"),
    EPIC_CINEMATIC("Epic Cinematic"),
    UPBEAT_VIRAL("Upbeat Viral"),
    TRAP_HYPE("Trap Hype");

    companion object {
        fun fromRaw(raw: String?): BgMusicTrack =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class WatermarkPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM("Bottom Center");

    companion object {
        fun fromRaw(raw: String?): WatermarkPosition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TOP_RIGHT
    }
}

enum class ClipExportStatus(val label: String) {
    IDLE("Ready"),
    QUEUED("Queued"),
    PROCESSING("Rendering"),
    COMPLETED("Exported"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String?): ClipExportStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IDLE
    }
}

enum class ClipDurationMode(val code: String, val label: String, val defaultSeconds: Int) {
    SEC_15("15", "15s", 15),
    SEC_30("30", "30s", 30),
    SEC_45("45", "45s", 45),
    SEC_60("60", "60s", 60),
    CUSTOM("CUSTOM", "Custom", 35);

    companion object {
        fun fromCode(code: String?): ClipDurationMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SEC_30
    }
}

@Keep
@IgnoreExtraProperties
data class VideoProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val youtubeUrl: String = "",
    val youtubeVideoId: String = "",
    val videoTitle: String = "",
    val channelName: String = "",
    val thumbnailUrl: String = "",
    val durationSeconds: Long = 600L,
    val targetClipCount: Long = 24L,
    val clipDurationMode: String = "30",
    val customDurationSeconds: Long = 30L,
    val allowOverlap: Boolean = false,
    val defaultLanguage: String = SubtitleLanguage.BILINGUAL.name,
    val brandWatermark: String = "@ViralClipAI",
    val status: String = "READY",
    val clipCount: Long = 0L,
    val avgEngagementScore: Long = 0L,
    val localVideoUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "youtubeUrl" to youtubeUrl.take(500),
            "youtubeVideoId" to youtubeVideoId.take(32).ifBlank { "local_video" },
            "videoTitle" to videoTitle.take(200).ifBlank { "Untitled Video" },
            "channelName" to channelName.take(120),
            "thumbnailUrl" to thumbnailUrl.take(500),
            "durationSeconds" to durationSeconds.coerceIn(1L, 43200L),
            "targetClipCount" to targetClipCount.coerceIn(1L, 30L),
            "clipDurationMode" to ClipDurationMode.fromCode(clipDurationMode).code,
            "customDurationSeconds" to customDurationSeconds.coerceIn(5L, 180L),
            "allowOverlap" to allowOverlap,
            "defaultLanguage" to SubtitleLanguage.fromRaw(defaultLanguage).name,
            "brandWatermark" to brandWatermark.take(60),
            "status" to status,
            "clipCount" to clipCount.coerceIn(0L, 30L),
            "avgEngagementScore" to avgEngagementScore.coerceIn(0L, 100L),
            "localVideoUri" to localVideoUri?.take(500)?.ifBlank { null },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class ViralClip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val clipNumber: Long = 1L,
    val title: String = "",
    val hookText: String = "",
    val category: String = HighlightCategory.STRONG_HOOK.name,
    val startSeconds: Long = 0L,
    val endSeconds: Long = 30L,
    val engagementScore: Long = 85L,
    val viralReason: String = "",
    val englishSubtitle: String = "",
    val hindiSubtitle: String = "",
    val highlightWords: List<String> = emptyList(),
    val subtitleLanguage: String = SubtitleLanguage.BILINGUAL.name,
    val autoCropVertical: Boolean = true,
    val faceTracking: Boolean = true,
    val autoZoom: Boolean = true,
    val removeSilence: Boolean = true,
    val keepOriginalAudio: Boolean = true,
    val bgMusicTrack: String = BgMusicTrack.NONE.name,
    val watermarkText: String = "@ViralClipAI",
    val watermarkPosition: String = WatermarkPosition.TOP_RIGHT.name,
    val selected: Boolean = true,
    val exportStatus: String = ClipExportStatus.IDLE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val durationSeconds: Long
        get() = (endSeconds - startSeconds).coerceAtLeast(1L)

    val parsedCategory: HighlightCategory
        get() = HighlightCategory.fromRaw(category)

    val parsedLanguage: SubtitleLanguage
        get() = SubtitleLanguage.fromRaw(subtitleLanguage)

    val parsedBgMusic: BgMusicTrack
        get() = BgMusicTrack.fromRaw(bgMusicTrack)

    val parsedWatermarkPosition: WatermarkPosition
        get() = WatermarkPosition.fromRaw(watermarkPosition)

    val parsedExportStatus: ClipExportStatus
        get() = ClipExportStatus.fromRaw(exportStatus)

    fun toCreateMap(): Map<String, Any> {
        val safeStart = startSeconds.coerceIn(0L, 43199L)
        val safeEnd = endSeconds.coerceIn(safeStart + 1L, 43200L)
        val cleanWords = highlightWords
            .map { it.trim().take(40) }
            .filter { it.isNotBlank() }
            .take(12)
        return mapOf(
            "userId" to userId,
            "projectId" to projectId,
            "clipNumber" to clipNumber.coerceIn(1L, 30L),
            "title" to title.trim().take(160).ifBlank { "Viral Highlight #$clipNumber" },
            "hookText" to hookText.trim().take(160),
            "category" to HighlightCategory.fromRaw(category).name,
            "startSeconds" to safeStart,
            "endSeconds" to safeEnd,
            "engagementScore" to engagementScore.coerceIn(0L, 100L),
            "viralReason" to viralReason.trim().take(300),
            "englishSubtitle" to englishSubtitle.trim().take(800),
            "hindiSubtitle" to hindiSubtitle.trim().take(800),
            "highlightWords" to cleanWords,
            "subtitleLanguage" to SubtitleLanguage.fromRaw(subtitleLanguage).name,
            "autoCropVertical" to autoCropVertical,
            "faceTracking" to faceTracking,
            "autoZoom" to autoZoom,
            "removeSilence" to removeSilence,
            "keepOriginalAudio" to keepOriginalAudio,
            "bgMusicTrack" to BgMusicTrack.fromRaw(bgMusicTrack).name,
            "watermarkText" to watermarkText.trim().take(60),
            "watermarkPosition" to WatermarkPosition.fromRaw(watermarkPosition).name,
            "selected" to selected,
            "exportStatus" to ClipExportStatus.fromRaw(exportStatus).name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toEditUpdateMap(): Map<String, Any> {
        val safeStart = startSeconds.coerceIn(0L, 43199L)
        val safeEnd = endSeconds.coerceIn(safeStart + 1L, 43200L)
        val cleanWords = highlightWords
            .map { it.trim().take(40) }
            .filter { it.isNotBlank() }
            .take(12)
        return mapOf(
            "title" to title.trim().take(160).ifBlank { "Viral Highlight #$clipNumber" },
            "hookText" to hookText.trim().take(160),
            "category" to HighlightCategory.fromRaw(category).name,
            "startSeconds" to safeStart,
            "endSeconds" to safeEnd,
            "engagementScore" to engagementScore.coerceIn(0L, 100L),
            "viralReason" to viralReason.trim().take(300),
            "englishSubtitle" to englishSubtitle.trim().take(800),
            "hindiSubtitle" to hindiSubtitle.trim().take(800),
            "highlightWords" to cleanWords,
            "subtitleLanguage" to SubtitleLanguage.fromRaw(subtitleLanguage).name,
            "autoCropVertical" to autoCropVertical,
            "faceTracking" to faceTracking,
            "autoZoom" to autoZoom,
            "removeSilence" to removeSilence,
            "keepOriginalAudio" to keepOriginalAudio,
            "bgMusicTrack" to BgMusicTrack.fromRaw(bgMusicTrack).name,
            "watermarkText" to watermarkText.trim().take(60),
            "watermarkPosition" to WatermarkPosition.fromRaw(watermarkPosition).name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class StudioSettings(
    @DocumentId val id: String = "preferences",
    val userId: String = "",
    val exportFormat: String = "MP4",
    val resolution: String = "1080x1920",
    val aspectRatio: String = "9:16",
    val videoCodec: String = "H.264",
    val audioCodec: String = "AAC",
    val fps: Long = 30L,
    val defaultClipCount: Long = 24L,
    val defaultClipDurationSeconds: Long = 30L,
    val defaultSubtitleLanguage: String = SubtitleLanguage.BILINGUAL.name,
    val defaultWatermark: String = "@ViralClipAI",
    val defaultBgMusic: String = BgMusicTrack.NONE.name,
    val autoFaceTracking: Boolean = true,
    val autoRemoveSilence: Boolean = true,
    val autoZoom: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "exportFormat" to "MP4",
        "resolution" to if (resolution == "720x1280") "720x1280" else "1080x1920",
        "aspectRatio" to "9:16",
        "videoCodec" to "H.264",
        "audioCodec" to "AAC",
        "fps" to if (fps == 60L) 60L else 30L,
        "defaultClipCount" to defaultClipCount.coerceIn(20L, 30L),
        "defaultClipDurationSeconds" to defaultClipDurationSeconds.coerceIn(10L, 90L),
        "defaultSubtitleLanguage" to SubtitleLanguage.fromRaw(defaultSubtitleLanguage).name,
        "defaultWatermark" to defaultWatermark.trim().take(60),
        "defaultBgMusic" to BgMusicTrack.fromRaw(defaultBgMusic).name,
        "autoFaceTracking" to autoFaceTracking,
        "autoRemoveSilence" to autoRemoveSilence,
        "autoZoom" to autoZoom,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "resolution" to if (resolution == "720x1280") "720x1280" else "1080x1920",
        "fps" to if (fps == 60L) 60L else 30L,
        "defaultClipCount" to defaultClipCount.coerceIn(20L, 30L),
        "defaultClipDurationSeconds" to defaultClipDurationSeconds.coerceIn(10L, 90L),
        "defaultSubtitleLanguage" to SubtitleLanguage.fromRaw(defaultSubtitleLanguage).name,
        "defaultWatermark" to defaultWatermark.trim().take(60),
        "defaultBgMusic" to BgMusicTrack.fromRaw(defaultBgMusic).name,
        "autoFaceTracking" to autoFaceTracking,
        "autoRemoveSilence" to autoRemoveSilence,
        "autoZoom" to autoZoom,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class YouTubeVideoMetadata(
    val url: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val transcriptExcerpt: String = "",
    val hasCaptions: Boolean = false,
    val localVideoUri: String? = null
)

data class AnalysisProgress(
    val active: Boolean = false,
    val stageLabel: String = "",
    val detailLabel: String = "",
    val progress: Float = 0f,
    val errorMessage: String? = null
)

data class BatchExportProgress(
    val active: Boolean = false,
    val modeLabel: String = "",
    val currentClipNumber: Int = 0,
    val totalClips: Int = 0,
    val completedCount: Int = 0,
    val failedClipIds: List<String> = emptyList(),
    val progress: Float = 0f,
    val outputSummary: String? = null,
    val lastExportedPath: String? = null,
    val lastExportedMime: String? = null,
    val errorMessage: String? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatTimecode(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
