package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AnalysisProgress
import com.example.data.model.BatchExportProgress
import com.example.data.model.BgMusicTrack
import com.example.data.model.ClipDurationMode
import com.example.data.model.ClipExportStatus
import com.example.data.model.StudioSettings
import com.example.data.model.SubtitleLanguage
import com.example.data.model.UiState
import com.example.data.model.VideoProject
import com.example.data.model.ViralClip
import com.example.data.model.YouTubeVideoMetadata
import com.example.data.repository.StudioRepository
import com.example.data.service.ClipVideoExporter
import com.example.data.service.ViralAiService
import com.example.data.service.YouTubeMetadataService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "StudioViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

data class GeneratorFormState(
    val youtubeUrl: String = "",
    val isFetchingMetadata: Boolean = false,
    val metadataError: String? = null,
    val videoMetadata: YouTubeVideoMetadata? = null,
    val ownershipConfirmed: Boolean = false,
    val targetClipCount: Int = 24,
    val durationMode: ClipDurationMode = ClipDurationMode.SEC_30,
    val customDurationSeconds: Int = 30,
    val allowOverlap: Boolean = false,
    val subtitleLanguage: SubtitleLanguage = SubtitleLanguage.BILINGUAL,
    val watermarkText: String = "@ViralClipAI",
    val extraNotes: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String,
    private val youtubeService: YouTubeMetadataService = YouTubeMetadataService(),
    private val aiService: ViralAiService = ViralAiService(),
    private val videoExporter: ClipVideoExporter = ClipVideoExporter()
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<VideoProject>>> = repository.observeProjects(currentUserId)
        .map<List<VideoProject>, UiState<List<VideoProject>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing projects", root)
            emit(UiState.Error(root.message ?: "Failed to load project history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val settingsState: StateFlow<StudioSettings> = repository.observeSettings(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", fsErr ?: error)
            emit(StudioSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StudioSettings(userId = currentUserId)
        )

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    val activeClipsState: StateFlow<UiState<List<ViralClip>>> = _activeProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClips(currentUserId, projectId)
                    .map<List<ViralClip>, UiState<List<ViralClip>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        val root = fsErr ?: error
                        Log.w(TAG, "Error observing clips", root)
                        emit(UiState.Error(root.message ?: "Failed to load clips."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    private val _formState = MutableStateFlow(GeneratorFormState())
    val formState: StateFlow<GeneratorFormState> = _formState.asStateFlow()

    private val _analysisProgress = MutableStateFlow(AnalysisProgress())
    val analysisProgress: StateFlow<AnalysisProgress> = _analysisProgress.asStateFlow()

    private val _exportProgress = MutableStateFlow(BatchExportProgress())
    val exportProgress: StateFlow<BatchExportProgress> = _exportProgress.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isOptimizingClip = MutableStateFlow(false)
    val isOptimizingClip: StateFlow<Boolean> = _isOptimizingClip.asStateFlow()

    private var lastExportedFile: File? = null
    private var lastExportedMime: String = "video/mp4"
    private var lastFailedModeZip: Boolean = false

    init {
        viewModelScope.launch {
            settingsState.collect { prefs ->
                _formState.update { current ->
                    if (current.videoMetadata == null && current.youtubeUrl.isBlank()) {
                        current.copy(
                            targetClipCount = prefs.defaultClipCount.toInt().coerceIn(20, 30),
                            customDurationSeconds = prefs.defaultClipDurationSeconds.toInt().coerceIn(10, 90),
                            subtitleLanguage = SubtitleLanguage.fromRaw(prefs.defaultSubtitleLanguage),
                            watermarkText = prefs.defaultWatermark.ifBlank { "@ViralClipAI" }
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun selectProject(projectId: String) {
        _activeProjectId.value = projectId
    }

    fun ensureActiveProjectSelected(projects: List<VideoProject>) {
        if (_activeProjectId.value == null && projects.isNotEmpty()) {
            _activeProjectId.value = projects.first().id
        }
    }

    fun updateYoutubeUrl(url: String) {
        _formState.update { it.copy(youtubeUrl = url, metadataError = null) }
    }

    fun updateOwnershipConfirmed(confirmed: Boolean) {
        _formState.update { it.copy(ownershipConfirmed = confirmed) }
    }

    fun updateTargetClipCount(count: Int) {
        _formState.update { it.copy(targetClipCount = count.coerceIn(20, 30)) }
    }

    fun updateDurationMode(mode: ClipDurationMode) {
        _formState.update {
            it.copy(
                durationMode = mode,
                customDurationSeconds = if (mode == ClipDurationMode.CUSTOM) it.customDurationSeconds else mode.defaultSeconds
            )
        }
    }

    fun updateCustomDurationSeconds(seconds: Int) {
        _formState.update {
            it.copy(
                durationMode = ClipDurationMode.CUSTOM,
                customDurationSeconds = seconds.coerceIn(10, 90)
            )
        }
    }

    fun updateAllowOverlap(allow: Boolean) {
        _formState.update { it.copy(allowOverlap = allow) }
    }

    fun updateSubtitleLanguage(language: SubtitleLanguage) {
        _formState.update { it.copy(subtitleLanguage = language) }
    }

    fun updateWatermark(watermark: String) {
        _formState.update { it.copy(watermarkText = watermark.take(60)) }
    }

    fun updateExtraNotes(notes: String) {
        _formState.update { it.copy(extraNotes = notes.take(300)) }
    }

    fun fetchYouTubeInfo() {
        val url = _formState.value.youtubeUrl.trim()
        if (url.isBlank()) {
            _formState.update { it.copy(metadataError = "Paste a YouTube URL first.") }
            return
        }
        viewModelScope.launch {
            _formState.update { it.copy(isFetchingMetadata = true, metadataError = null) }
            val result = youtubeService.fetchYouTubeMetadata(url)
            result.fold(
                onSuccess = { meta ->
                    val existingLocal = _formState.value.videoMetadata?.localVideoUri
                    _formState.update {
                        it.copy(
                            isFetchingMetadata = false,
                            videoMetadata = meta.copy(localVideoUri = existingLocal),
                            metadataError = null
                        )
                    }
                },
                onFailure = { err ->
                    _formState.update {
                        it.copy(
                            isFetchingMetadata = false,
                            metadataError = err.localizedMessage ?: "Failed to fetch YouTube video details."
                        )
                    }
                }
            )
        }
    }

    fun attachLocalMasterVideo(context: Context, uri: Uri) {
        viewModelScope.launch {
            val localDuration = youtubeService.inspectLocalVideoDuration(context, uri)
            _formState.update { state ->
                val existing = state.videoMetadata
                val updatedMeta = if (existing != null) {
                    existing.copy(
                        localVideoUri = uri.toString(),
                        durationSeconds = localDuration ?: existing.durationSeconds
                    )
                } else {
                    YouTubeVideoMetadata(
                        url = state.youtubeUrl.ifBlank { "local://authorized-video" },
                        videoId = "local_${System.currentTimeMillis() % 100000}",
                        title = "Authorized Local Master Video",
                        channelName = "Creator Upload",
                        thumbnailUrl = "",
                        durationSeconds = localDuration ?: 600L,
                        localVideoUri = uri.toString()
                    )
                }
                state.copy(videoMetadata = updatedMeta, metadataError = null)
            }
            _toastMessage.value = "Master video attached for full 9:16 MP4 export."
        }
    }

    fun generateViralClips(onCompletedNavigateToClips: () -> Unit) {
        val form = _formState.value
        if (!form.ownershipConfirmed) {
            _toastMessage.value = "Please confirm you own or have permission to process this video."
            return
        }
        if (form.youtubeUrl.isBlank() && form.videoMetadata == null) {
            _formState.update { it.copy(metadataError = "Enter a YouTube URL or attach an authorized video.") }
            return
        }

        viewModelScope.launch {
            _analysisProgress.value = AnalysisProgress(
                active = true,
                stageLabel = "Fetching Video Metadata",
                detailLabel = "Reading title, thumbnail, duration, and available captions...",
                progress = 0.12f
            )

            val metadata = form.videoMetadata ?: run {
                val fetched = youtubeService.fetchYouTubeMetadata(form.youtubeUrl)
                fetched.getOrElse { err ->
                    _analysisProgress.value = AnalysisProgress(
                        active = false,
                        errorMessage = err.localizedMessage ?: "Could not fetch video metadata."
                    )
                    return@launch
                }.also { meta ->
                    _formState.update { it.copy(videoMetadata = meta) }
                }
            }

            val prefs = settingsState.value
            val targetSec = if (form.durationMode == ClipDurationMode.CUSTOM) {
                form.customDurationSeconds
            } else {
                form.durationMode.defaultSeconds
            }

            try {
                val clips = aiService.generateViralClips(
                    metadata = metadata,
                    userId = currentUserId,
                    projectId = "pending",
                    targetClipCount = form.targetClipCount,
                    targetDurationSeconds = targetSec,
                    allowOverlap = form.allowOverlap,
                    subtitleLanguage = form.subtitleLanguage,
                    watermarkText = form.watermarkText,
                    defaultBgMusic = BgMusicTrack.fromRaw(prefs.defaultBgMusic),
                    autoFaceTracking = prefs.autoFaceTracking,
                    autoZoom = prefs.autoZoom,
                    autoRemoveSilence = prefs.autoRemoveSilence,
                    extraNotes = form.extraNotes,
                    onStageProgress = { stage, detail, prog ->
                        _analysisProgress.value = AnalysisProgress(
                            active = true,
                            stageLabel = stage,
                            detailLabel = detail,
                            progress = prog
                        )
                    }
                )

                if (clips.isEmpty()) {
                    _analysisProgress.value = AnalysisProgress(
                        active = false,
                        errorMessage = "AI did not return clips. Please retry."
                    )
                    return@launch
                }

                _analysisProgress.value = AnalysisProgress(
                    active = true,
                    stageLabel = "Saving ${clips.size} Viral Clips",
                    detailLabel = "Syncing highlights, Hindi/English captions & scores to your studio...",
                    progress = 0.90f
                )

                val project = VideoProject(
                    userId = currentUserId,
                    youtubeUrl = metadata.url,
                    youtubeVideoId = metadata.videoId,
                    videoTitle = metadata.title,
                    channelName = metadata.channelName,
                    thumbnailUrl = metadata.thumbnailUrl,
                    durationSeconds = metadata.durationSeconds,
                    targetClipCount = form.targetClipCount.toLong(),
                    clipDurationMode = form.durationMode.code,
                    customDurationSeconds = targetSec.toLong(),
                    allowOverlap = form.allowOverlap,
                    defaultLanguage = form.subtitleLanguage.name,
                    brandWatermark = form.watermarkText,
                    status = "READY",
                    clipCount = clips.size.toLong(),
                    avgEngagementScore = clips.map { it.engagementScore }.average().toLong(),
                    localVideoUri = metadata.localVideoUri
                )

                val saveResult = repository.saveProjectWithClips(project, clips)
                saveResult.fold(
                    onSuccess = { projectId ->
                        _activeProjectId.value = projectId
                        _analysisProgress.value = AnalysisProgress(active = false)
                        _toastMessage.value = "Generated ${clips.size} viral Shorts ready to edit & export!"
                        onCompletedNavigateToClips()
                    },
                    onFailure = { err ->
                        _analysisProgress.value = AnalysisProgress(
                            active = false,
                            errorMessage = err.localizedMessage ?: "Failed to save project to cloud."
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Viral clip generation failed", e)
                _analysisProgress.value = AnalysisProgress(
                    active = false,
                    errorMessage = e.localizedMessage ?: "AI analysis failed. Tap Retry."
                )
            }
        }
    }

    fun dismissAnalysisError() {
        _analysisProgress.value = AnalysisProgress()
    }

    fun toggleClipSelected(projectId: String, clip: ViralClip) {
        viewModelScope.launch {
            repository.toggleClipSelection(projectId, clip.id, !clip.selected).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to update selection."
            }
        }
    }

    fun setAllSelected(projectId: String, clips: List<ViralClip>, selected: Boolean) {
        if (clips.isEmpty()) return
        viewModelScope.launch {
            repository.setAllClipsSelected(projectId, clips.map { it.id }, selected).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to update selections."
            }
        }
    }

    fun saveClipEdit(clip: ViralClip, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.updateClipEdit(clip).fold(
                onSuccess = {
                    _toastMessage.value = "Clip #${clip.clipNumber} saved."
                    onSaved()
                },
                onFailure = { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to save clip edits."
                }
            )
        }
    }

    fun optimizeClipWithAi(
        clip: ViralClip,
        videoTitle: String,
        onOptimized: (ViralClip) -> Unit
    ) {
        viewModelScope.launch {
            _isOptimizingClip.value = true
            val result = aiService.regenerateSingleClipCreative(clip, videoTitle)
            _isOptimizingClip.value = false
            result.fold(
                onSuccess = { draft ->
                    val updated = clip.copy(
                        title = draft.title,
                        hookText = draft.hookText,
                        viralReason = draft.viralReason,
                        englishSubtitle = draft.englishSubtitle,
                        hindiSubtitle = draft.hindiSubtitle,
                        highlightWords = draft.highlightWords,
                        engagementScore = draft.engagementScore
                    )
                    onOptimized(updated)
                    _toastMessage.value = "AI refreshed viral hook & Hindi/English captions!"
                },
                onFailure = { err ->
                    _toastMessage.value = err.localizedMessage ?: "AI optimization failed."
                }
            )
        }
    }

    fun exportSingleClip(context: Context, project: VideoProject, clip: ViralClip) {
        if (_exportProgress.value.active) {
            _toastMessage.value = "Another export is currently running."
            return
        }
        viewModelScope.launch {
            lastFailedModeZip = false
            _exportProgress.value = BatchExportProgress(
                active = true,
                modeLabel = "Rendering Clip #${clip.clipNumber} (MP4 • 9:16 H.264)",
                currentClipNumber = clip.clipNumber.toInt(),
                totalClips = 1,
                completedCount = 0,
                progress = 0.25f
            )
            repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.PROCESSING)

            val result = videoExporter.exportSingleClipMp4(
                context = context,
                project = project,
                clip = clip,
                settings = settingsState.value,
                saveToDeviceGallery = true
            )

            result.fold(
                onSuccess = { exported ->
                    repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.COMPLETED)
                    lastExportedFile = exported.file
                    lastExportedMime = exported.mimeType
                    val kb = (exported.sizeBytes / 1024L).coerceAtLeast(1L)
                    _exportProgress.value = BatchExportProgress(
                        active = false,
                        modeLabel = "Export Complete",
                        totalClips = 1,
                        completedCount = 1,
                        progress = 1f,
                        outputSummary = "Saved MP4 (${kb} KB) to ${exported.displayPath}",
                        lastExportedPath = exported.displayPath,
                        lastExportedMime = exported.mimeType
                    )
                    _toastMessage.value = "Clip #${clip.clipNumber} exported to ${exported.displayPath}"
                },
                onFailure = { err ->
                    repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.FAILED)
                    _exportProgress.value = BatchExportProgress(
                        active = false,
                        modeLabel = "Export Failed",
                        totalClips = 1,
                        completedCount = 0,
                        failedClipIds = listOf(clip.id),
                        progress = 0f,
                        errorMessage = err.localizedMessage ?: "MP4 encoding failed."
                    )
                }
            )
        }
    }

    fun exportBatchClips(
        context: Context,
        project: VideoProject,
        clips: List<ViralClip>,
        packageAsZip: Boolean
    ) {
        if (_exportProgress.value.active) {
            _toastMessage.value = "Batch export already in progress."
            return
        }
        if (clips.isEmpty()) {
            _toastMessage.value = "Select at least one clip to export."
            return
        }
        viewModelScope.launch {
            lastFailedModeZip = packageAsZip
            val total = clips.size
            val renderedFiles = mutableListOf<File>()
            val failedIds = mutableListOf<String>()
            var completed = 0
            val settings = settingsState.value

            _exportProgress.value = BatchExportProgress(
                active = true,
                modeLabel = if (packageAsZip) "Batch Rendering $total Clips for ZIP" else "Exporting $total Selected MP4s",
                currentClipNumber = clips.first().clipNumber.toInt(),
                totalClips = total,
                completedCount = 0,
                progress = 0.04f
            )

            for ((index, clip) in clips.withIndex()) {
                repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.PROCESSING)
                _exportProgress.update {
                    it.copy(
                        currentClipNumber = clip.clipNumber.toInt(),
                        progress = ((index.toFloat() + 0.25f) / (total + if (packageAsZip) 1 else 0).toFloat()).coerceIn(0.05f, 0.95f)
                    )
                }

                val res = videoExporter.exportSingleClipMp4(
                    context = context,
                    project = project,
                    clip = clip,
                    settings = settings,
                    saveToDeviceGallery = !packageAsZip
                )

                res.fold(
                    onSuccess = { exported ->
                        completed++
                        renderedFiles.add(exported.file)
                        lastExportedFile = exported.file
                        lastExportedMime = exported.mimeType
                        repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.COMPLETED)
                    },
                    onFailure = {
                        failedIds.add(clip.id)
                        repository.updateClipExportStatus(project.id, clip.id, ClipExportStatus.FAILED)
                    }
                )

                _exportProgress.update {
                    it.copy(
                        completedCount = completed,
                        failedClipIds = failedIds.toList(),
                        progress = ((index + 1).toFloat() / (total + if (packageAsZip) 1 else 0).toFloat()).coerceIn(0.05f, 0.95f)
                    )
                }
            }

            if (packageAsZip && renderedFiles.isNotEmpty()) {
                _exportProgress.update {
                    it.copy(
                        modeLabel = "Packaging ${renderedFiles.size} MP4s into ZIP...",
                        progress = 0.96f
                    )
                }
                val zipRes = videoExporter.packageClipsIntoZip(context, project, renderedFiles)
                zipRes.fold(
                    onSuccess = { zipExported ->
                        lastExportedFile = zipExported.file
                        lastExportedMime = zipExported.mimeType
                        val mb = String.format(java.util.Locale.US, "%.2f MB", zipExported.sizeBytes / (1024.0 * 1024.0))
                        _exportProgress.value = BatchExportProgress(
                            active = false,
                            modeLabel = "ZIP Export Ready",
                            totalClips = total,
                            completedCount = completed,
                            failedClipIds = failedIds,
                            progress = 1f,
                            outputSummary = "Saved ${renderedFiles.size} clips ($mb) to ${zipExported.displayPath}",
                            lastExportedPath = zipExported.displayPath,
                            lastExportedMime = zipExported.mimeType
                        )
                        _toastMessage.value = "ZIP saved to ${zipExported.displayPath}"
                    },
                    onFailure = { err ->
                        _exportProgress.value = BatchExportProgress(
                            active = false,
                            modeLabel = "ZIP Creation Failed",
                            totalClips = total,
                            completedCount = completed,
                            failedClipIds = failedIds,
                            progress = 0f,
                            errorMessage = err.localizedMessage ?: "Failed to build ZIP archive."
                        )
                    }
                )
            } else {
                _exportProgress.value = BatchExportProgress(
                    active = false,
                    modeLabel = if (failedIds.isEmpty()) "Batch MP4 Export Complete" else "Completed with ${failedIds.size} Failed",
                    totalClips = total,
                    completedCount = completed,
                    failedClipIds = failedIds,
                    progress = 1f,
                    outputSummary = if (completed > 0) "Exported $completed MP4 clips to Movies/ViralClipAI/" else null,
                    errorMessage = if (failedIds.isNotEmpty()) "${failedIds.size} clip(s) failed. Tap Retry Failed." else null
                )
                if (completed > 0) {
                    _toastMessage.value = "Exported $completed MP4 clips to Movies/ViralClipAI/"
                }
            }
        }
    }

    fun retryFailedExports(context: Context, project: VideoProject, allClips: List<ViralClip>) {
        val failedIds = _exportProgress.value.failedClipIds.toSet()
        val failedClips = allClips.filter { it.id in failedIds || it.parsedExportStatus == ClipExportStatus.FAILED }
        if (failedClips.isEmpty()) {
            _toastMessage.value = "No failed clips to retry."
            return
        }
        exportBatchClips(context, project, failedClips, packageAsZip = lastFailedModeZip)
    }

    fun shareLastExportedFile(context: Context) {
        val file = lastExportedFile
        if (file == null || !file.exists()) {
            _toastMessage.value = "No exported file ready to share yet."
            return
        }
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = lastExportedMime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ViralClip Export"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share exported file", e)
            _toastMessage.value = "Unable to open share sheet: ${e.localizedMessage}"
        }
    }

    fun clearExportBanner() {
        _exportProgress.value = BatchExportProgress()
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId).fold(
                onSuccess = {
                    if (_activeProjectId.value == projectId) {
                        _activeProjectId.value = null
                    }
                    _toastMessage.value = "Project removed from history."
                },
                onFailure = { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to delete project."
                }
            )
        }
    }

    fun updateSettings(settings: StudioSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings).fold(
                onSuccess = {
                    _toastMessage.value = "Export & studio settings saved."
                },
                onFailure = { err ->
                    _toastMessage.value = err.localizedMessage ?: "Failed to save settings."
                }
            )
        }
    }
}
