package com.studiodroid.ide.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.studiodroid.ide.build.ApkInstaller
import com.studiodroid.ide.build.BuildLogParser
import com.studiodroid.ide.build.ParsedLogLine
import com.studiodroid.ide.build.WorkflowRunSummary
import com.studiodroid.ide.data.AppContainer
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.local.entity.RecentFileEntity
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import com.studiodroid.ide.git.BranchSummary
import com.studiodroid.ide.git.CommitSummary
import com.studiodroid.ide.git.DiffLine
import com.studiodroid.ide.git.FileTreeNode
import com.studiodroid.ide.git.LocalFileChange
import com.studiodroid.ide.git.ProjectTemplate
import com.studiodroid.ide.git.ProjectTemplates
import com.studiodroid.ide.github.DeviceCodeState
import com.studiodroid.ide.github.GitHubRepoDto
import com.studiodroid.ide.github.GitHubUser
import com.studiodroid.ide.github.WorkflowJobDto
import com.studiodroid.ide.ui.navigation.WorkspaceToolTab
import com.studiodroid.ide.util.AppFailure
import com.studiodroid.ide.util.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class OpenFileTab(
    val relativePath: String,
    val content: String,
    val isDirty: Boolean = false,
)

@Immutable
data class CursorPosition(
    val line: Int = 1,
    val column: Int = 1,
)

@Immutable
data class IdeUiState(
    val user: GitHubUser? = null,
    val isCheckingAuth: Boolean = true,
    val deviceCodeState: DeviceCodeState? = null,
    val isPollingDeviceFlow: Boolean = false,
    val authError: String? = null,
    val remoteRepos: List<GitHubRepoDto> = emptyList(),
    val isBusy: Boolean = false,
    val busyMessage: String? = null,
    val bannerMessage: String? = null,
    val fileTree: List<FileTreeNode> = emptyList(),
    val openTabs: List<OpenFileTab> = emptyList(),
    val activeTabPath: String? = null,
    val activeToolTab: WorkspaceToolTab = WorkspaceToolTab.PROBLEMS,
    val isToolPanelExpanded: Boolean = false,
    val localChanges: List<LocalFileChange> = emptyList(),
    val selectedDiffPath: String? = null,
    val selectedDiffLines: List<DiffLine> = emptyList(),
    val branches: List<BranchSummary> = emptyList(),
    val commits: List<CommitSummary> = emptyList(),
    val remoteMovedConflict: Boolean = false,
    val workflowRuns: List<WorkflowRunSummary> = emptyList(),
    val selectedRunJobs: List<WorkflowJobDto> = emptyList(),
    val logLines: List<ParsedLogLine> = emptyList(),
    val diagnostics: List<DiagnosticEntity> = emptyList(),
    val downloadedApkPath: String? = null,
    val pendingJumpLine: Int? = null,
)

class MainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdeUiState())
    val uiState: StateFlow<IdeUiState> = _uiState.asStateFlow()

    // Isolated flow so cursor moves / text selection never recompose the editor or workspace tree
    private val _cursorPosition = MutableStateFlow(CursorPosition())
    val cursorPosition: StateFlow<CursorPosition> = _cursorPosition.asStateFlow()

    // Live text buffers kept off Compose state to avoid full-screen recomposition on every keystroke
    private val draftBuffers = ConcurrentHashMap<String, String>()

    val settings: StateFlow<UserSettings> = container.preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSettings(),
        )

    val projects: StateFlow<List<ProjectEntity>> = container.database.projectDao()
        .observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    private var deviceFlowJob: Job? = null
    private var autosaveJob: Job? = null
    private var liveXmlDiagJob: Job? = null
    private var diagnosticsObserverJob: Job? = null

    init {
        refreshAuthSession()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun clearPendingJump() {
        _uiState.update { it.copy(pendingJumpLine = null) }
    }

    fun updateCursorPosition(line: Int, column: Int) {
        val safeLine = line.coerceAtLeast(1)
        val safeCol = column.coerceAtLeast(1)
        val current = _cursorPosition.value
        if (current.line != safeLine || current.column != safeCol) {
            _cursorPosition.value = CursorPosition(safeLine, safeCol)
        }
    }

    fun selectToolTab(tab: WorkspaceToolTab, expand: Boolean = true) {
        _uiState.update { state ->
            val shouldExpand = if (expand) true else state.isToolPanelExpanded
            state.copy(activeToolTab = tab, isToolPanelExpanded = shouldExpand)
        }
    }

    fun setToolPanelExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isToolPanelExpanded = expanded) }
    }

    // --- Settings ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setDynamicColor(enabled)
        }
    }

    fun setEditorFontSizeSp(sizeSp: Int) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setEditorFontSizeSp(sizeSp)
        }
    }

    fun setWordWrap(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setWordWrap(enabled)
        }
    }

    fun setAutosaveEnabled(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setAutosaveEnabled(enabled)
        }
    }

    fun saveGithubClientId(clientId: String) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setGithubClientId(clientId)
        }
        _uiState.update { it.copy(bannerMessage = "Saved GitHub OAuth Client ID.") }
    }

    // --- GitHub Auth ---

    fun refreshAuthSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAuth = true, authError = null) }
            val token = container.tokenStore.readToken()
            if (token.isNullOrBlank()) {
                _uiState.update { it.copy(user = null, isCheckingAuth = false) }
                return@launch
            }
            when (val res = container.githubApi.getCurrentUser(token)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(user = res.data, isCheckingAuth = false, authError = null) }
                    loadRemoteRepos()
                }
                is AppResult.Error -> {
                    if (res.failure is AppFailure.Unauthorized) {
                        container.tokenStore.clearToken()
                    }
                    _uiState.update {
                        it.copy(
                            user = null,
                            isCheckingAuth = false,
                            authError = res.failure.message,
                        )
                    }
                }
            }
        }
    }

    fun startDeviceFlow(clientId: String) {
        deviceFlowJob?.cancel()
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setGithubClientId(clientId)
        }
        deviceFlowJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authError = null,
                    deviceCodeState = null,
                    isPollingDeviceFlow = true,
                )
            }
            when (val codeRes = container.githubAuthService.requestDeviceCode(clientId)) {
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isPollingDeviceFlow = false,
                            authError = codeRes.failure.message,
                        )
                    }
                }
                is AppResult.Success -> {
                    val activeFlow = codeRes.data
                    _uiState.update { it.copy(deviceCodeState = activeFlow.uiState) }
                    when (val tokenRes = container.githubAuthService.pollForAccessToken(clientId, activeFlow)) {
                        is AppResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isPollingDeviceFlow = false,
                                    deviceCodeState = null,
                                    authError = tokenRes.failure.message,
                                )
                            }
                        }
                        is AppResult.Success -> {
                            container.tokenStore.saveToken(tokenRes.data)
                            _uiState.update {
                                it.copy(
                                    isPollingDeviceFlow = false,
                                    deviceCodeState = null,
                                    bannerMessage = "Signed in to GitHub.",
                                )
                            }
                            refreshAuthSession()
                        }
                    }
                }
            }
        }
    }

    fun cancelDeviceFlow() {
        deviceFlowJob?.cancel()
        _uiState.update { it.copy(isPollingDeviceFlow = false, deviceCodeState = null) }
    }

    fun signInWithPersonalToken(pat: String) {
        val clean = pat.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(authError = "Enter a GitHub Personal Access Token.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAuth = true, authError = null) }
            when (val res = container.githubApi.getCurrentUser(clean)) {
                is AppResult.Success -> {
                    container.tokenStore.saveToken(clean)
                    _uiState.update {
                        it.copy(
                            user = res.data,
                            isCheckingAuth = false,
                            authError = null,
                            bannerMessage = "Signed in as @${res.data.login}",
                        )
                    }
                    loadRemoteRepos()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingAuth = false,
                            authError = res.failure.message,
                        )
                    }
                }
            }
        }
    }

    fun signOut() {
        deviceFlowJob?.cancel()
        container.tokenStore.clearToken()
        _uiState.update {
            it.copy(
                user = null,
                remoteRepos = emptyList(),
                deviceCodeState = null,
                isPollingDeviceFlow = false,
                bannerMessage = "Signed out of GitHub.",
            )
        }
    }

    // --- Projects ---

    fun loadRemoteRepos() {
        viewModelScope.launch {
            when (val res = container.githubApi.listUserRepos()) {
                is AppResult.Success -> _uiState.update { it.copy(remoteRepos = res.data) }
                is AppResult.Error -> _uiState.update { it.copy(bannerMessage = res.failure.message) }
            }
        }
    }

    fun createNewProject(
        repoName: String,
        packageName: String,
        template: ProjectTemplate,
        isPrivate: Boolean,
        onOpened: () -> Unit,
    ) {
        val cleanRepo = repoName.trim().replace(" ", "-")
        val cleanPkg = packageName.trim().ifBlank { "com.example.myapp" }
        if (cleanRepo.isBlank()) {
            _uiState.update { it.copy(bannerMessage = "Repository name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Creating repository $cleanRepo...") }
            val created = when (val res = container.githubApi.createRepo(cleanRepo, "Android project created in StudioDroid", isPrivate)) {
                is AppResult.Success -> res.data
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                    return@launch
                }
            }

            _uiState.update { it.copy(busyMessage = "Pushing Android template files...") }
            val files = ProjectTemplates.generateFiles(cleanRepo, cleanPkg, template)
            val seeded = when (val res = container.gitManager.seedTemplateAndPushInitialCommit(
                owner = created.owner.login,
                repo = created.name,
                branch = created.defaultBranch,
                files = files,
            )) {
                is AppResult.Success -> res.data
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                    return@launch
                }
            }

            val entity = ProjectEntity(
                name = created.name,
                owner = created.owner.login,
                repoName = created.name,
                defaultBranch = created.defaultBranch,
                currentBranch = created.defaultBranch,
                baseCommitSha = seeded.second,
                localPath = seeded.first.absolutePath,
                templateType = template.id,
            )
            val id = container.database.projectDao().upsert(entity)
            _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = "Project '$cleanRepo' created.") }
            openProject(entity.copy(id = id))
            loadRemoteRepos()
            onOpened()
        }
    }

    fun cloneRemoteRepo(repo: GitHubRepoDto, onOpened: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Cloning ${repo.fullName}...") }
            val cloned = when (val res = container.gitManager.cloneRepository(repo.owner.login, repo.name, repo.defaultBranch)) {
                is AppResult.Success -> res.data
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                    return@launch
                }
            }
            val entity = ProjectEntity(
                name = repo.name,
                owner = repo.owner.login,
                repoName = repo.name,
                defaultBranch = repo.defaultBranch,
                currentBranch = repo.defaultBranch,
                baseCommitSha = cloned.second,
                localPath = cloned.first.absolutePath,
                templateType = "imported",
            )
            val id = container.database.projectDao().upsert(entity)
            _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = "Cloned ${repo.name}.") }
            openProject(entity.copy(id = id))
            onOpened()
        }
    }

    fun deleteLocalProject(project: ProjectEntity) {
        viewModelScope.launch {
            container.gitManager.deleteLocalProject(File(project.localPath))
            container.database.projectDao().delete(project)
            if (settings.value.activeProjectId == project.id) {
                closeActiveProject()
            }
            _uiState.update { it.copy(bannerMessage = "Deleted local copy of ${project.name}.") }
        }
    }

    fun openProject(project: ProjectEntity) {
        viewModelScope.launch {
            draftBuffers.clear()
            _cursorPosition.value = CursorPosition(1, 1)
            container.preferences.setActiveProjectId(project.id)
            container.database.projectDao().update(project.copy(lastOpenedAt = System.currentTimeMillis()))
            val dir = File(project.localPath)
            val tree = container.gitManager.listFileTree(dir)
            val changes = container.gitManager.computeLocalChanges(dir)

            diagnosticsObserverJob?.cancel()
            diagnosticsObserverJob = viewModelScope.launch {
                container.database.diagnosticDao().observeForProject(project.id).collect { list ->
                    _uiState.update { it.copy(diagnostics = list) }
                }
            }

            _uiState.update {
                it.copy(
                    fileTree = tree,
                    openTabs = emptyList(),
                    activeTabPath = null,
                    localChanges = changes,
                    selectedDiffPath = null,
                    selectedDiffLines = emptyList(),
                    remoteMovedConflict = false,
                    workflowRuns = emptyList(),
                    selectedRunJobs = emptyList(),
                    logLines = emptyList(),
                )
            }

            val defaultFile = tree.firstOrNull { !it.isDirectory && (it.name == "MainActivity.kt" || it.name == "MainActivity.java") }
                ?: tree.firstOrNull { !it.isDirectory && it.name == "build.gradle.kts" }
                ?: tree.firstOrNull { !it.isDirectory }
            if (defaultFile != null) {
                openFile(project, defaultFile.relativePath)
            }

            if (_uiState.value.user != null) {
                refreshGitPanel(project)
                refreshWorkflowRuns(project)
            }
        }
    }

    fun closeActiveProject() {
        autosaveJob?.cancel()
        liveXmlDiagJob?.cancel()
        diagnosticsObserverJob?.cancel()
        draftBuffers.clear()
        _cursorPosition.value = CursorPosition(1, 1)
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setActiveProjectId(null)
        }
        _uiState.update {
            it.copy(
                fileTree = emptyList(),
                openTabs = emptyList(),
                activeTabPath = null,
                isToolPanelExpanded = false,
                localChanges = emptyList(),
                selectedDiffPath = null,
                selectedDiffLines = emptyList(),
                remoteMovedConflict = false,
            )
        }
    }

    // --- Editor & File Tree ---

    fun openFile(project: ProjectEntity, relativePath: String, jumpToLine: Int? = null) {
        viewModelScope.launch {
            val existing = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath }
            if (existing != null) {
                val latestText = draftBuffers[relativePath] ?: existing.content
                _uiState.update { state ->
                    state.copy(
                        openTabs = state.openTabs.map {
                            if (it.relativePath == relativePath) it.copy(content = latestText) else it
                        },
                        activeTabPath = relativePath,
                        pendingJumpLine = jumpToLine,
                    )
                }
                return@launch
            }
            val text = container.gitManager.readFileText(File(project.localPath), relativePath)
            draftBuffers[relativePath] = text
            val newTab = OpenFileTab(relativePath = relativePath, content = text, isDirty = false)
            _cursorPosition.value = CursorPosition(jumpToLine ?: 1, 1)
            _uiState.update {
                it.copy(
                    openTabs = it.openTabs + newTab,
                    activeTabPath = relativePath,
                    pendingJumpLine = jumpToLine,
                )
            }
            container.database.recentFileDao().upsert(
                RecentFileEntity(projectId = project.id, relativePath = relativePath),
            )
        }
    }

    fun selectTab(relativePath: String) {
        val latestText = draftBuffers[relativePath]
        _cursorPosition.value = CursorPosition(1, 1)
        _uiState.update { state ->
            val syncedTabs = if (latestText != null) {
                state.openTabs.map {
                    if (it.relativePath == relativePath) it.copy(content = latestText) else it
                }
            } else {
                state.openTabs
            }
            state.copy(openTabs = syncedTabs, activeTabPath = relativePath)
        }
    }

    fun closeTab(relativePath: String) {
        draftBuffers.remove(relativePath)
        _uiState.update { state ->
            val remaining = state.openTabs.filterNot { it.relativePath == relativePath }
            val nextActive = if (state.activeTabPath == relativePath) {
                remaining.lastOrNull()?.relativePath
            } else {
                state.activeTabPath
            }
            state.copy(openTabs = remaining, activeTabPath = nextActive)
        }
    }

    fun onEditorTextChanged(project: ProjectEntity?, relativePath: String, newText: String) {
        draftBuffers[relativePath] = newText

        // Only emit Compose state update when dirty flag flips false -> true (zero lag while typing)
        val currentTab = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath }
        if (currentTab != null && !currentTab.isDirty) {
            _uiState.update { state ->
                state.copy(
                    openTabs = state.openTabs.map { tab ->
                        if (tab.relativePath == relativePath) tab.copy(isDirty = true) else tab
                    },
                )
            }
        }

        if (project != null) {
            if (settings.value.autosaveEnabled) {
                autosaveJob?.cancel()
                autosaveJob = viewModelScope.launch {
                    delay(900L)
                    saveFile(project, relativePath, showToast = false)
                }
            }
            if (relativePath.endsWith(".xml", ignoreCase = true)) {
                liveXmlDiagJob?.cancel()
                liveXmlDiagJob = viewModelScope.launch(container.dispatchers.default) {
                    delay(400L)
                    analyzeXmlSyntax(project.id, relativePath, newText)
                }
            }
        }
    }

    private suspend fun analyzeXmlSyntax(projectId: Long, relativePath: String, xmlText: String) {
        val dao = container.database.diagnosticDao()
        dao.clearForFileBySource(projectId, relativePath, "SYNTAX")
        try {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xmlText))
            var event = parser.eventType
            while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                event = parser.next()
            }
        } catch (e: org.xmlpull.v1.XmlPullParserException) {
            dao.insertAll(
                listOf(
                    DiagnosticEntity(
                        projectId = projectId,
                        relativePath = relativePath,
                        line = e.lineNumber.coerceAtLeast(1),
                        column = e.columnNumber.coerceAtLeast(1),
                        severity = "ERROR",
                        source = "SYNTAX",
                        message = e.message?.lineSequence()?.firstOrNull() ?: "XML syntax error",
                    ),
                ),
            )
        } catch (_: Exception) {
            // Ignore transient read exceptions
        }
    }

    fun saveActiveFile(project: ProjectEntity?) {
        val active = _uiState.value.activeTabPath ?: return
        if (project == null) return
        viewModelScope.launch {
            saveFile(project, active, showToast = true)
        }
    }

    private suspend fun saveFile(project: ProjectEntity, relativePath: String, showToast: Boolean) {
        val tab = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath } ?: return
        val contentToWrite = draftBuffers[relativePath] ?: tab.content
        val dir = File(project.localPath)
        container.gitManager.writeFileText(dir, relativePath, contentToWrite)
        container.database.diagnosticDao().clearForFileBySource(project.id, relativePath, "BUILD_LOG")
        val changes = container.gitManager.computeLocalChanges(dir)
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map {
                    if (it.relativePath == relativePath) it.copy(content = contentToWrite, isDirty = false) else it
                },
                localChanges = changes,
                bannerMessage = if (showToast) "Saved ${File(relativePath).name}" else state.bannerMessage,
            )
        }
    }

    fun createNewFile(project: ProjectEntity, relativePath: String) {
        viewModelScope.launch {
            val dir = File(project.localPath)
            if (container.gitManager.createFile(dir, relativePath)) {
                val tree = container.gitManager.listFileTree(dir)
                val changes = container.gitManager.computeLocalChanges(dir)
                _uiState.update { it.copy(fileTree = tree, localChanges = changes) }
                openFile(project, relativePath.trimStart('/'))
            } else {
                _uiState.update { it.copy(bannerMessage = "File already exists or invalid name.") }
            }
        }
    }

    fun createNewFolder(project: ProjectEntity, relativePath: String) {
        viewModelScope.launch {
            val dir = File(project.localPath)
            container.gitManager.createFolder(dir, relativePath)
            _uiState.update { it.copy(fileTree = container.gitManager.listFileTree(dir)) }
        }
    }

    fun renameFileNode(project: ProjectEntity, relativePath: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val dir = File(project.localPath)
            if (container.gitManager.renameNode(dir, relativePath, trimmed)) {
                val parentPrefix = relativePath.substringBeforeLast('/', "")
                val newRelPath = if (parentPrefix.isEmpty()) trimmed else "$parentPrefix/$trimmed"
                draftBuffers.remove(relativePath)?.let { draftBuffers[newRelPath] = it }
                _uiState.update { state ->
                    val updatedTabs = state.openTabs.map { tab ->
                        if (tab.relativePath == relativePath) tab.copy(relativePath = newRelPath) else tab
                    }
                    val updatedActive = if (state.activeTabPath == relativePath) newRelPath else state.activeTabPath
                    state.copy(
                        openTabs = updatedTabs,
                        activeTabPath = updatedActive,
                        fileTree = container.gitManager.listFileTree(dir),
                        localChanges = container.gitManager.computeLocalChanges(dir),
                        bannerMessage = "Renamed to $trimmed",
                    )
                }
            } else {
                _uiState.update { it.copy(bannerMessage = "Could not rename '$relativePath'.") }
            }
        }
    }

    fun duplicateFileNode(project: ProjectEntity, relativePath: String) {
        viewModelScope.launch {
            val dir = File(project.localPath)
            val duplicatedPath = container.gitManager.duplicateNode(dir, relativePath)
            if (duplicatedPath != null) {
                _uiState.update {
                    it.copy(
                        fileTree = container.gitManager.listFileTree(dir),
                        localChanges = container.gitManager.computeLocalChanges(dir),
                        bannerMessage = "Duplicated to ${File(duplicatedPath).name}",
                    )
                }
                openFile(project, duplicatedPath)
            } else {
                _uiState.update { it.copy(bannerMessage = "Only files can be duplicated.") }
            }
        }
    }

    fun deleteFileNode(project: ProjectEntity, relativePath: String) {
        viewModelScope.launch {
            val dir = File(project.localPath)
            container.gitManager.deleteNode(dir, relativePath)
            closeTab(relativePath)
            _uiState.update {
                it.copy(
                    fileTree = container.gitManager.listFileTree(dir),
                    localChanges = container.gitManager.computeLocalChanges(dir),
                    bannerMessage = "Deleted ${File(relativePath).name}",
                )
            }
        }
    }

    // --- Git ---

    fun refreshGitPanel(project: ProjectEntity) {
        viewModelScope.launch {
            val dir = File(project.localPath)
            val changes = container.gitManager.computeLocalChanges(dir)
            _uiState.update { it.copy(localChanges = changes) }

            when (val branchesRes = container.githubApi.listBranches(project.owner, project.repoName, project.currentBranch)) {
                is AppResult.Success -> _uiState.update { it.copy(branches = branchesRes.data) }
                is AppResult.Error -> Unit
            }
            when (val commitsRes = container.githubApi.listCommits(project.owner, project.repoName, project.currentBranch)) {
                is AppResult.Success -> _uiState.update { it.copy(commits = commitsRes.data) }
                is AppResult.Error -> Unit
            }
        }
    }

    fun previewDiff(project: ProjectEntity, change: LocalFileChange) {
        viewModelScope.launch {
            val text = container.gitManager.readFileText(File(project.localPath), change.relativePath)
            val diff = container.gitManager.buildSimplePreviewDiff(text, change.status)
            _uiState.update { it.copy(selectedDiffPath = change.relativePath, selectedDiffLines = diff) }
        }
    }

    fun pushChanges(project: ProjectEntity, commitMessage: String, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            val dirtyTabs = _uiState.value.openTabs.filter { it.isDirty }
            for (tab in dirtyTabs) {
                saveFile(project, tab.relativePath, showToast = false)
            }

            _uiState.update { it.copy(isBusy = true, busyMessage = "Pushing commit to ${project.currentBranch}...", remoteMovedConflict = false) }
            when (val res = container.gitManager.pushChanges(project, commitMessage)) {
                is AppResult.Success -> {
                    container.database.projectDao().update(project.copy(baseCommitSha = res.data))
                    val changes = container.gitManager.computeLocalChanges(File(project.localPath))
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            localChanges = changes,
                            bannerMessage = "Pushed ${res.data.take(7)} to ${project.currentBranch}.",
                        )
                    }
                    refreshGitPanel(project)
                    onSuccess?.invoke()
                }
                is AppResult.Error -> {
                    val isConflict = res.failure is AppFailure.Conflict
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            remoteMovedConflict = isConflict,
                            bannerMessage = res.failure.message,
                        )
                    }
                }
            }
        }
    }

    fun pullLatest(project: ProjectEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Pulling ${project.currentBranch}...") }
            when (val res = container.gitManager.pullLatest(project)) {
                is AppResult.Success -> {
                    val (newSha, conflicts) = res.data
                    container.database.projectDao().update(project.copy(baseCommitSha = newSha))
                    val dir = File(project.localPath)
                    val msg = if (conflicts.isEmpty()) {
                        "Pulled latest (${newSha.take(7)})."
                    } else {
                        "Pulled with ${conflicts.size} local conflict(s): ${conflicts.joinToString(", ")}"
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            remoteMovedConflict = false,
                            fileTree = container.gitManager.listFileTree(dir),
                            localChanges = container.gitManager.computeLocalChanges(dir),
                            bannerMessage = msg,
                        )
                    }
                    refreshGitPanel(project)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                }
            }
        }
    }

    fun switchBranch(project: ProjectEntity, branchName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Switching to $branchName...") }
            when (val res = container.gitManager.cloneRepository(project.owner, project.repoName, branchName)) {
                is AppResult.Success -> {
                    val updated = project.copy(currentBranch = branchName, baseCommitSha = res.data.second)
                    container.database.projectDao().update(updated)
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = "Switched to $branchName.") }
                    openProject(updated)
                    refreshGitPanel(updated)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                }
            }
        }
    }

    // --- GitHub Actions Build ---

    fun refreshWorkflowRuns(project: ProjectEntity) {
        viewModelScope.launch {
            when (val res = container.githubApi.listWorkflowRuns(project.owner, project.repoName)) {
                is AppResult.Success -> _uiState.update { it.copy(workflowRuns = res.data) }
                is AppResult.Error -> _uiState.update { it.copy(bannerMessage = res.failure.message) }
            }
        }
    }

    fun triggerBuild(project: ProjectEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Triggering GitHub Actions build...") }
            when (val res = container.githubApi.triggerWorkflowDispatch(
                owner = project.owner,
                repo = project.repoName,
                workflowFile = "build.yml",
                branch = project.currentBranch,
            )) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            activeToolTab = WorkspaceToolTab.BUILD,
                            isToolPanelExpanded = true,
                            bannerMessage = "Build triggered on ${project.currentBranch}. Polling runs...",
                        )
                    }
                    delay(2_500L)
                    refreshWorkflowRuns(project)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                }
            }
        }
    }

    fun inspectRunLogsAndJobs(project: ProjectEntity, runId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Downloading build logs...") }
            when (val jobsRes = container.githubApi.listRunJobs(project.owner, project.repoName, runId)) {
                is AppResult.Success -> _uiState.update { it.copy(selectedRunJobs = jobsRes.data) }
                is AppResult.Error -> Unit
            }
            val tmpZip = File(container.appContext.cacheDir, "logs_$runId.zip")
            when (val logsRes = container.githubApi.downloadRunLogsZip(project.owner, project.repoName, runId, tmpZip)) {
                is AppResult.Success -> {
                    val parsed = BuildLogParser.parseLogsZip(project.id, logsRes.data)
                    tmpZip.delete()
                    val dao = container.database.diagnosticDao()
                    dao.clearBySource(project.id, "BUILD_LOG")
                    if (parsed.diagnostics.isNotEmpty()) {
                        dao.insertAll(parsed.diagnostics)
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            logLines = parsed.lines,
                            activeToolTab = WorkspaceToolTab.LOGS,
                            isToolPanelExpanded = true,
                            bannerMessage = "Loaded ${parsed.lines.size} log lines (${parsed.diagnostics.size} diagnostics).",
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = logsRes.failure.message) }
                }
            }
        }
    }

    fun cancelRun(project: ProjectEntity, runId: Long) {
        viewModelScope.launch {
            when (val res = container.githubApi.cancelWorkflowRun(project.owner, project.repoName, runId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(bannerMessage = "Cancel requested.") }
                    refreshWorkflowRuns(project)
                }
                is AppResult.Error -> _uiState.update { it.copy(bannerMessage = res.failure.message) }
            }
        }
    }

    fun rerunBuild(project: ProjectEntity, runId: Long) {
        viewModelScope.launch {
            when (val res = container.githubApi.rerunWorkflowRun(project.owner, project.repoName, runId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(bannerMessage = "Re-run triggered.") }
                    delay(2_000L)
                    refreshWorkflowRuns(project)
                }
                is AppResult.Error -> _uiState.update { it.copy(bannerMessage = res.failure.message) }
            }
        }
    }

    fun downloadAndInstallApk(project: ProjectEntity, runId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Fetching APK artifact...") }
            val artifacts = when (val res = container.githubApi.listRunArtifacts(project.owner, project.repoName, runId)) {
                is AppResult.Success -> res.data
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = res.failure.message) }
                    return@launch
                }
            }
            val apkArtifact = artifacts.firstOrNull { it.name.contains("apk", ignoreCase = true) } ?: artifacts.firstOrNull()
            if (apkArtifact == null) {
                _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = "No APK artifact found for this run.") }
                return@launch
            }
            val zipFile = File(container.appContext.cacheDir, "artifact_${apkArtifact.id}.zip")
            when (val dlRes = container.githubApi.downloadArtifactZip(project.owner, project.repoName, apkArtifact.id, zipFile)) {
                is AppResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = dlRes.failure.message) }
                    return@launch
                }
                is AppResult.Success -> {
                    val apk = ApkInstaller.extractApkFromArtifactZip(container.appContext, dlRes.data)
                    zipFile.delete()
                    if (apk == null) {
                        _uiState.update { it.copy(isBusy = false, busyMessage = null, bannerMessage = "Artifact zip contained no .apk file.") }
                        return@launch
                    }
                    val launched = ApkInstaller.launchInstall(container.appContext, apk)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = null,
                            downloadedApkPath = apk.absolutePath,
                            bannerMessage = if (launched) "Launching installer for ${apk.name}" else "Enable 'Install unknown apps' for StudioDroid, then tap Install again.",
                        )
                    }
                }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(container) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
