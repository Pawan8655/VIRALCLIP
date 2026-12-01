package com.example.data.service

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.data.model.YouTubeVideoMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "YouTubeMetadataService"

class YouTubeMetadataService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    fun extractVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val patterns = listOf(
            Regex("""(?:youtube\.com/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"""),
            Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/shorts/)([A-Za-z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/embed/)([A-Za-z0-9_-]{11})""")
        )
        for (regex in patterns) {
            val match = regex.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    suspend fun fetchYouTubeMetadata(rawUrl: String): Result<YouTubeVideoMetadata> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = rawUrl.trim()
            val videoId = extractVideoId(cleanUrl)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Please enter a valid YouTube video URL (youtube.com/watch?v=... or youtu.be/...).")
                )

            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val encodedUrl = URLEncoder.encode(canonicalUrl, "UTF-8")

            // 1. Fetch official YouTube oEmbed metadata (title, channel, thumbnail)
            var title = ""
            var author = ""
            var thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

            val oEmbedRequest = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encodedUrl&format=json")
                .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) ViralClipAI/1.0")
                .build()

            httpClient.newCall(oEmbedRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not fetch video info (HTTP ${response.code}). Verify the video is public and permitted.")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isNotBlank()) {
                    val json = JSONObject(body)
                    title = json.optString("title", "").trim()
                    author = json.optString("author_name", "").trim()
                    val oEmbedThumb = json.optString("thumbnail_url", "").trim()
                    if (oEmbedThumb.isNotBlank()) thumbnailUrl = oEmbedThumb
                }
            }

            if (title.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Unable to read video title from YouTube. Ensure the URL points to a public video.")
                )
            }

            // 2. Fetch public watch page for duration, description, and public caption tracks (where permitted)
            var durationSeconds = 900L // default fallback 15m if YouTube restricts lengthSeconds
            var transcriptExcerpt = ""
            var hasCaptions = false

            try {
                val pageReq = Request.Builder()
                    .url(canonicalUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Accept-Language", "en-US,en;q=0.9,hi;q=0.8")
                    .build()

                httpClient.newCall(pageReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty()

                        // Extract lengthSeconds
                        val lengthMatch = Regex(""""lengthSeconds"\s*:\s*"(\d+)"""").find(html)
                        lengthMatch?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { len ->
                            if (len in 15L..43200L) durationSeconds = len
                        }

                        // Extract shortDescription
                        val descMatch = Regex(""""shortDescription"\s*:\s*"((?:\\.|[^"\\]){0,2000})"""").find(html)
                        val shortDesc = descMatch?.groupValues?.getOrNull(1)
                            ?.replace("\\n", "\n")
                            ?.replace("\\\"", "\"")
                            ?.take(1200)
                            .orEmpty()

                        // Attempt to fetch public timedtext captions track if available
                        val captionUrlMatch = Regex(""""baseUrl"\s*:\s*"(https://www\.youtube\.com/api/timedtext[^"]+)"""").find(html)
                        val rawCaptionUrl = captionUrlMatch?.groupValues?.getOrNull(1)
                            ?.replace("\\u0026", "&")
                            ?.replace("\\/", "/")

                        if (!rawCaptionUrl.isNullOrBlank()) {
                            val captionText = fetchCaptionXmlText(rawCaptionUrl)
                            if (captionText.isNotBlank()) {
                                transcriptExcerpt = captionText.take(6000)
                                hasCaptions = true
                            }
                        }

                        if (transcriptExcerpt.isBlank() && shortDesc.isNotBlank()) {
                            transcriptExcerpt = "Video Description & Chapters:\n$shortDesc"
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Optional watch-page metadata extraction skipped: ${e.message}")
            }

            Result.success(
                YouTubeVideoMetadata(
                    url = canonicalUrl,
                    videoId = videoId,
                    title = title,
                    channelName = author.ifBlank { "YouTube Creator" },
                    thumbnailUrl = thumbnailUrl,
                    durationSeconds = durationSeconds,
                    transcriptExcerpt = transcriptExcerpt,
                    hasCaptions = hasCaptions
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch YouTube metadata", e)
            Result.failure(e)
        }
    }

    private fun fetchCaptionXmlText(captionUrl: String): String {
        return try {
            val req = Request.Builder()
                .url(captionUrl)
                .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) ViralClipAI/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val xml = resp.body?.string().orEmpty()
                val regex = Regex("""<text\s+start="([0-9.]+)"[^>]*>(.*?)</text>""", RegexOption.DOT_MATCHES_ALL)
                val sb = StringBuilder()
                regex.findAll(xml).take(220).forEach { m ->
                    val startSec = m.groupValues[1].toDoubleOrNull()?.toLong() ?: 0L
                    val text = m.groupValues[2]
                        .replace("&#39;", "'")
                        .replace("&quot;", "\"")
                        .replace("&amp;", "&")
                        .replace(Regex("<[^>]+>"), "")
                        .replace("\n", " ")
                        .trim()
                    if (text.isNotBlank()) {
                        sb.append("[").append(startSec).append("s] ").append(text).append("\n")
                    }
                }
                sb.toString().trim()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Caption fetch unavailable: ${e.message}")
            ""
        }
    }

    suspend fun inspectLocalVideoDuration(context: Context, uri: Uri): Long? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            ms?.let { (it / 1000L).coerceAtLeast(15L) }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read local video duration: ${e.message}")
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}
