package com.example.data.service

import android.util.Log
import com.example.data.model.BgMusicTrack
import com.example.data.model.HighlightCategory
import com.example.data.model.SubtitleLanguage
import com.example.data.model.ViralClip
import com.example.data.model.WatermarkPosition
import com.example.data.model.YouTubeVideoMetadata
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ViralAiService"

data class ClipCreativeDraft(
    val title: String,
    val hookText: String,
    val category: HighlightCategory,
    val startSeconds: Long,
    val endSeconds: Long,
    val engagementScore: Long,
    val viralReason: String,
    val englishSubtitle: String,
    val hindiSubtitle: String,
    val highlightWords: List<String>
)

class ViralAiService {

    private val batchClipsSchema = Schema.obj(
        properties = mapOf(
            "clips" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Punchy viral YouTube Shorts title (max 80 chars)"),
                        "hookText" to Schema.string(description = "High-retention 2-second opening hook overlay (max 90 chars)"),
                        "category" to Schema.enumeration(
                            values = HighlightCategory.entries.map { it.name },
                            description = "Best matching highlight category"
                        ),
                        "startSeconds" to Schema.integer(description = "Clip start timestamp in seconds within the assigned window"),
                        "endSeconds" to Schema.integer(description = "Clip end timestamp in seconds, strictly greater than startSeconds"),
                        "engagementScore" to Schema.integer(description = "Estimated engagement-potential score from 65 to 99"),
                        "viralReason" to Schema.string(description = "One sentence explaining why this moment has strong engagement potential"),
                        "englishSubtitle" to Schema.string(description = "Natural punchy English subtitle lines for this clip (2-3 short lines)"),
                        "hindiSubtitle" to Schema.string(description = "Natural Devanagari Hindi subtitle lines for this clip (2-3 short lines)"),
                        "highlightWords" to Schema.array(
                            items = Schema.string(description = "Single impactful power word or short phrase"),
                            description = "3 to 5 important words to highlight in captions"
                        )
                    )
                ),
                description = "Ordered list of viral highlight clips in the requested window"
            )
        )
    )

    private val singleClipSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Punchy viral Shorts title"),
            "hookText" to Schema.string(description = "Attention-grabbing opening hook"),
            "viralReason" to Schema.string(description = "Why this hook maximizes retention"),
            "englishSubtitle" to Schema.string(description = "Refined punchy English subtitles"),
            "hindiSubtitle" to Schema.string(description = "Refined Devanagari Hindi subtitles"),
            "highlightWords" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 key highlight words"
            )
        )
    )

    private val batchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchClipsSchema
                temperature = 0.7f
            }
        )
    }

    private val singleClipModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = singleClipSchema
                temperature = 0.7f
            }
        )
    }

    /**
     * Generates 20-30 distinct viral short clips using Gemini 3.8 Flash via Firebase AI Logic.
     * Splits generation across two sequential timeline segments so every batch produces
     * 20-30 complete, high-detail clips with Hindi & English subtitles without truncation.
     */
    suspend fun generateViralClips(
        metadata: YouTubeVideoMetadata,
        userId: String,
        projectId: String,
        targetClipCount: Int,
        targetDurationSeconds: Int,
        allowOverlap: Boolean,
        subtitleLanguage: SubtitleLanguage,
        watermarkText: String,
        defaultBgMusic: BgMusicTrack,
        autoFaceTracking: Boolean,
        autoZoom: Boolean,
        autoRemoveSilence: Boolean,
        extraNotes: String,
        onStageProgress: (stage: String, detail: String, progress: Float) -> Unit
    ): List<ViralClip> {
        val safeTotal = targetClipCount.coerceIn(20, 30)
        val firstBatchCount = safeTotal / 2
        val secondBatchCount = safeTotal - firstBatchCount
        val safeDuration = metadata.durationSeconds.coerceAtLeast((safeTotal * 10L).coerceAtLeast(180L))
        val midpoint = (safeDuration / 2L).coerceAtLeast(60L)

        onStageProgress(
            "AI Highlight Detection (Pass 1 of 2)",
            "Scanning opening & first half for $firstBatchCount high-retention hooks...",
            0.28f
        )

        val firstDrafts = requestBatchSegment(
            metadata = metadata,
            windowStart = 0L,
            windowEnd = midpoint,
            clipCount = firstBatchCount,
            targetDurationSeconds = targetDurationSeconds,
            allowOverlap = allowOverlap,
            extraNotes = extraNotes,
            passLabel = "First Half"
        )

        onStageProgress(
            "AI Bilingual Subtitles & Scoring (Pass 2 of 2)",
            "Detecting $secondBatchCount climax, emotional & educational moments with Hindi + English captions...",
            0.62f
        )

        val secondDrafts = requestBatchSegment(
            metadata = metadata,
            windowStart = if (allowOverlap) (midpoint - targetDurationSeconds).coerceAtLeast(0L) else midpoint,
            windowEnd = safeDuration,
            clipCount = secondBatchCount,
            targetDurationSeconds = targetDurationSeconds,
            allowOverlap = allowOverlap,
            extraNotes = extraNotes,
            passLabel = "Second Half"
        )

        val combined = normalizeAndDeOverlap(
            drafts = firstDrafts + secondDrafts,
            totalDuration = safeDuration,
            targetDuration = targetDurationSeconds.toLong(),
            allowOverlap = allowOverlap
        )

        return combined.mapIndexed { index, draft ->
            ViralClip(
                userId = userId,
                projectId = projectId,
                clipNumber = (index + 1).toLong(),
                title = draft.title.take(160),
                hookText = draft.hookText.take(160),
                category = draft.category.name,
                startSeconds = draft.startSeconds,
                endSeconds = draft.endSeconds,
                engagementScore = draft.engagementScore.coerceIn(50L, 99L),
                viralReason = draft.viralReason.take(300),
                englishSubtitle = draft.englishSubtitle.take(800),
                hindiSubtitle = draft.hindiSubtitle.take(800),
                highlightWords = draft.highlightWords.take(8),
                subtitleLanguage = subtitleLanguage.name,
                autoCropVertical = true,
                faceTracking = autoFaceTracking,
                autoZoom = autoZoom,
                removeSilence = autoRemoveSilence,
                keepOriginalAudio = true,
                bgMusicTrack = defaultBgMusic.name,
                watermarkText = watermarkText.take(60),
                watermarkPosition = WatermarkPosition.TOP_RIGHT.name,
                selected = true,
                exportStatus = "IDLE"
            )
        }
    }

    private suspend fun requestBatchSegment(
        metadata: YouTubeVideoMetadata,
        windowStart: Long,
        windowEnd: Long,
        clipCount: Int,
        targetDurationSeconds: Int,
        allowOverlap: Boolean,
        extraNotes: String,
        passLabel: String
    ): List<ClipCreativeDraft> {
        val transcriptContext = if (metadata.transcriptExcerpt.isNotBlank()) {
            metadata.transcriptExcerpt.take(3200)
        } else {
            "No public transcript track was exposed; infer structured chapter flow, punchy dialogues, hooks, and educational beats based on the video title, channel style, and duration."
        }

        val overlapRule = if (allowOverlap) {
            "Slight timestamp overlap is allowed if a moment has multiple distinct angles."
        } else {
            "STRICT: Do NOT create duplicate or overlapping clips. Keep every clip's [startSeconds, endSeconds] non-overlapping and sorted chronologically."
        }

        val prompt = """
            You are ViralClip AI, an expert YouTube Shorts, Instagram Reels, and TikTok viral video editor.
            Analyze this video and identify exactly $clipCount distinct viral highlight clips for the $passLabel timeline segment.

            Video Title: ${metadata.title}
            Channel: ${metadata.channelName}
            Total Duration: ${metadata.durationSeconds} seconds
            Assigned Timeline Window: ${windowStart}s to ${windowEnd}s
            Target Clip Duration: approximately ${targetDurationSeconds}s (each clip between ${(targetDurationSeconds - 8).coerceAtLeast(10)}s and ${(targetDurationSeconds + 10).coerceAtMost(90)}s)
            Overlap Rule: $overlapRule
            ${if (extraNotes.isNotBlank()) "Creator Focus Notes: $extraNotes" else ""}

            Source Transcript / Metadata Context:
            $transcriptContext

            Requirements:
            1. Return exactly $clipCount clips spanning ${windowStart}s to ${windowEnd}s.
            2. Vary highlight categories across STRONG_HOOK, INTERESTING, FUNNY, EMOTIONAL, SURPRISING, IMPORTANT_INFO, POWERFUL_DIALOGUE, HIGH_ENERGY, EDUCATIONAL.
            3. Rank engagementScore (65-99) based strictly on content hook strength, emotional/educational value, and pacing. Never claim access to per-second YouTube like counts.
            4. Write crisp, punchy English subtitles AND accurate, natural Devanagari Hindi subtitles (हिन्दी) for every single clip.
            5. Include 3 to 5 important highlightWords (matching words in the subtitles) for each clip.
            6. Keep all timestamps strictly within [$windowStart, $windowEnd] with endSeconds > startSeconds.
        """.trimIndent()

        val response = try {
            withTimeout(60_000L) {
                batchModel.generateContent(prompt)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI highlight detection timed out on $passLabel", e)
            throw IllegalStateException("AI analysis timed out after 60 seconds. Please tap Retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed on $passLabel", e)
            throw IllegalStateException(e.localizedMessage ?: "AI highlight detection failed.")
        }

        val rawJson = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Gemini returned an empty response for $passLabel.")

        return parseBatchResponse(rawJson, windowStart, windowEnd, targetDurationSeconds.toLong())
    }

    private fun parseBatchResponse(
        jsonString: String,
        windowStart: Long,
        windowEnd: Long,
        targetDuration: Long
    ): List<ClipCreativeDraft> {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("clips") ?: return emptyList()
        val results = mutableListOf<ClipCreativeDraft>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val rawStart = item.optLong("startSeconds", windowStart).coerceIn(0L, (windowEnd - 5L).coerceAtLeast(0L))
            val rawEnd = item.optLong("endSeconds", rawStart + targetDuration)
                .coerceIn(rawStart + 5L, windowEnd.coerceAtLeast(rawStart + 10L))
            val wordsArr = item.optJSONArray("highlightWords")
            val words = mutableListOf<String>()
            if (wordsArr != null) {
                for (w in 0 until wordsArr.length()) {
                    val word = wordsArr.optString(w).trim()
                    if (word.isNotBlank()) words.add(word.take(40))
                }
            }
            results.add(
                ClipCreativeDraft(
                    title = item.optString("title", "Viral Moment #${i + 1}").trim().ifBlank { "Viral Moment #${i + 1}" },
                    hookText = item.optString("hookText", "Watch this till the end!").trim(),
                    category = HighlightCategory.fromRaw(item.optString("category")),
                    startSeconds = rawStart,
                    endSeconds = rawEnd,
                    engagementScore = item.optLong("engagementScore", 84L).coerceIn(50L, 99L),
                    viralReason = item.optString("viralReason", "High-retention opening hook and clear takeaway.").trim(),
                    englishSubtitle = item.optString("englishSubtitle", "").trim(),
                    hindiSubtitle = item.optString("hindiSubtitle", "").trim(),
                    highlightWords = words.take(8)
                )
            )
        }
        return results
    }

    private fun normalizeAndDeOverlap(
        drafts: List<ClipCreativeDraft>,
        totalDuration: Long,
        targetDuration: Long,
        allowOverlap: Boolean
    ): List<ClipCreativeDraft> {
        if (drafts.isEmpty()) return emptyList()
        val sorted = drafts.sortedBy { it.startSeconds }
        if (allowOverlap) return sorted.take(30)

        val cleaned = mutableListOf<ClipCreativeDraft>()
        var cursor = 0L
        val slotBudget = (totalDuration / sorted.size.coerceAtLeast(1)).coerceAtLeast(8L)

        for (draft in sorted.take(30)) {
            val desiredLen = (draft.endSeconds - draft.startSeconds).coerceIn(8L, targetDuration.coerceAtLeast(15L))
            val start = maxOf(draft.startSeconds, cursor)
            val maxAllowedEnd = (totalDuration - 1L).coerceAtLeast(start + 5L)
            val end = (start + minOf(desiredLen, slotBudget.coerceAtLeast(desiredLen))).coerceAtMost(maxAllowedEnd)
            val finalStart = if (end <= start) (end - 5L).coerceAtLeast(0L) else start
            val finalEnd = maxOf(end, finalStart + 5L)
            cleaned.add(draft.copy(startSeconds = finalStart, endSeconds = finalEnd))
            cursor = finalEnd
        }
        return cleaned
    }

    suspend fun regenerateSingleClipCreative(
        clip: ViralClip,
        videoTitle: String
    ): Result<ClipCreativeDraft> {
        return try {
            val prompt = """
                You are ViralClip AI, an elite YouTube Shorts script & subtitle optimizer.
                Upgrade the opening hook, viral title, English subtitles, Devanagari Hindi subtitles, and highlight power words for this clip.

                Source Video: $videoTitle
                Current Clip Title: ${clip.title}
                Category: ${clip.parsedCategory.label}
                Duration: ${clip.durationSeconds} seconds (${clip.startSeconds}s to ${clip.endSeconds}s)
                Current English Subtitle: ${clip.englishSubtitle}

                Make the opening hook punchier, maximize curiosity in the first 2 seconds, and return crisp English + natural Devanagari Hindi subtitles with 3-5 highlighted power words.
            """.trimIndent()

            val response = withTimeout(45_000L) {
                singleClipModel.generateContent(prompt)
            }
            val raw = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))

            val json = JSONObject(raw)
            val wordsArr = json.optJSONArray("highlightWords")
            val words = buildList {
                if (wordsArr != null) {
                    for (i in 0 until wordsArr.length()) {
                        val w = wordsArr.optString(i).trim()
                        if (w.isNotBlank()) add(w.take(40))
                    }
                }
            }
            Result.success(
                ClipCreativeDraft(
                    title = json.optString("title", clip.title).trim().ifBlank { clip.title },
                    hookText = json.optString("hookText", clip.hookText).trim(),
                    category = clip.parsedCategory,
                    startSeconds = clip.startSeconds,
                    endSeconds = clip.endSeconds,
                    engagementScore = (clip.engagementScore + 2L).coerceAtMost(99L),
                    viralReason = json.optString("viralReason", clip.viralReason).trim(),
                    englishSubtitle = json.optString("englishSubtitle", clip.englishSubtitle).trim(),
                    hindiSubtitle = json.optString("hindiSubtitle", clip.hindiSubtitle).trim(),
                    highlightWords = words.ifEmpty { clip.highlightWords }
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Single clip regeneration timed out", e)
            Result.failure(IllegalStateException("AI optimization timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Single clip regeneration failed", e)
            Result.failure(e)
        }
    }
}
