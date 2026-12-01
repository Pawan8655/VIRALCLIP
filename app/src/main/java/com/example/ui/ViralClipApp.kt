package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.UiState
import com.example.data.model.ViralClip
import com.example.data.repository.StudioRepository
import com.example.firebase.authStateFlow
import com.example.firebase.resolveFirebaseAuthOrNull
import com.example.firebase.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClipEditorScreen
import com.example.ui.screens.ClipsGalleryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ViralCrimson
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

private enum class StudioTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CREATE("create", R.string.nav_create, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    CLIPS("clips", R.string.nav_clips, Icons.Filled.GridView, Icons.Outlined.GridView),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun ViralClipApp(auth: FirebaseAuth? = null) {
    val context = LocalContext.current
    val resolvedAuth = remember(auth, context) {
        auth ?: resolveFirebaseAuthOrNull(context)
    }

    if (resolvedAuth == null) {
        AuthScreen(
            onAuthSuccess = {},
            isFirebaseConfigured = false
        )
        return
    }

    val currentUser by resolvedAuth.authStateFlow().collectAsStateWithLifecycle(initialValue = resolvedAuth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                currentUserId = user.uid,
                userName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    currentUserId: String,
    userName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    repository = StudioRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
    val activeClipsState by viewModel.activeClipsState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val analysisProgress by viewModel.analysisProgress.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isOptimizingClip by viewModel.isOptimizingClip.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(StudioTab.CREATE) }
    var editingClip by remember { mutableStateOf<ViralClip?>(null) }

    val projectsList = (projectsState as? UiState.Success)?.data.orEmpty()
    val activeProject = remember(projectsList, activeProjectId) {
        projectsList.firstOrNull { it.id == activeProjectId } ?: projectsList.firstOrNull()
    }

    LaunchedEffect(projectsList) {
        viewModel.ensureActiveProjectSelected(projectsList)
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val activeEditorClip = editingClip
    if (activeEditorClip != null && activeProject != null) {
        Scaffold(
            containerColor = ObsidianBase,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                ClipEditorScreen(
                    project = activeProject,
                    initialClip = activeEditorClip,
                    isOptimizing = isOptimizingClip,
                    onBack = { editingClip = null },
                    onSave = { updatedClip ->
                        viewModel.saveClipEdit(updatedClip) {
                            editingClip = null
                        }
                    },
                    onExportMp4 = { updatedClip ->
                        viewModel.saveClipEdit(updatedClip) {
                            editingClip = null
                            viewModel.exportSingleClip(context, activeProject, updatedClip)
                        }
                    },
                    onAiOptimize = { clip, onDone ->
                        viewModel.optimizeClipWithAi(clip, activeProject.videoTitle, onDone)
                    }
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBase,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianCard,
                        tonalElevation = 0.dp
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ViralCrimson,
                                    indicatorColor = ViralCrimson,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianCard,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ViralCrimson,
                                    indicatorColor = ViralCrimson,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        StudioTab.CREATE -> DashboardScreen(
                            formState = formState,
                            analysisProgress = analysisProgress,
                            totalProjectsCount = projectsList.size,
                            onUrlChange = viewModel::updateYoutubeUrl,
                            onFetchInfo = viewModel::fetchYouTubeInfo,
                            onAttachLocalVideo = { uri -> viewModel.attachLocalMasterVideo(context, uri) },
                            onOwnershipToggle = viewModel::updateOwnershipConfirmed,
                            onClipCountChange = viewModel::updateTargetClipCount,
                            onDurationModeChange = viewModel::updateDurationMode,
                            onCustomDurationChange = viewModel::updateCustomDurationSeconds,
                            onAllowOverlapChange = viewModel::updateAllowOverlap,
                            onSubtitleLanguageChange = viewModel::updateSubtitleLanguage,
                            onWatermarkChange = viewModel::updateWatermark,
                            onExtraNotesChange = viewModel::updateExtraNotes,
                            onGenerateClips = {
                                viewModel.generateViralClips {
                                    currentTab = StudioTab.CLIPS
                                }
                            },
                            onDismissError = viewModel::dismissAnalysisError
                        )

                        StudioTab.CLIPS -> ClipsGalleryScreen(
                            activeProject = activeProject,
                            clipsState = activeClipsState,
                            exportProgress = exportProgress,
                            onGoToCreate = { currentTab = StudioTab.CREATE },
                            onToggleSelect = { clip ->
                                activeProject?.let { viewModel.toggleClipSelected(it.id, clip) }
                            },
                            onSelectAll = { clips, select ->
                                activeProject?.let { viewModel.setAllSelected(it.id, clips, select) }
                            },
                            onEditClip = { clip -> editingClip = clip },
                            onDownloadSingle = { clip ->
                                activeProject?.let { viewModel.exportSingleClip(context, it, clip) }
                            },
                            onDownloadSelectedMp4s = { selected ->
                                activeProject?.let {
                                    viewModel.exportBatchClips(context, it, selected, packageAsZip = false)
                                }
                            },
                            onDownloadBulkZip = { targets ->
                                activeProject?.let {
                                    viewModel.exportBatchClips(context, it, targets, packageAsZip = true)
                                }
                            },
                            onRetryFailed = { allClips ->
                                activeProject?.let { viewModel.retryFailedExports(context, it, allClips) }
                            },
                            onShareLastExport = { viewModel.shareLastExportedFile(context) },
                            onClearExportBanner = viewModel::clearExportBanner
                        )

                        StudioTab.HISTORY -> HistoryScreen(
                            projectsState = projectsState,
                            activeProjectId = activeProject?.id,
                            onOpenProject = { project ->
                                viewModel.selectProject(project.id)
                                currentTab = StudioTab.CLIPS
                            },
                            onDeleteProject = { project -> viewModel.deleteProject(project.id) },
                            onGoToCreate = { currentTab = StudioTab.CREATE }
                        )

                        StudioTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            userEmail = userEmail,
                            userName = userName,
                            onSaveSettings = viewModel::updateSettings,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
