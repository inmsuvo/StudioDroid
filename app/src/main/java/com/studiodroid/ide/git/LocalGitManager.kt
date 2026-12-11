package com.studiodroid.ide.git

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.Immutable
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.github.GitHubApiClient
import com.studiodroid.ide.github.GitTreeEntryDto
import com.studiodroid.ide.util.AppFailure
import com.studiodroid.ide.util.AppResult
import com.studiodroid.ide.util.DispatcherProvider
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipInputStream

@Serializable
data class RepoBaseState(
    val baseCommitSha: String = "",
    val baseTreeSha: String = "",
    val blobShas: Map<String, String> = emptyMap(),
)

@Immutable
data class FileTreeNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val depth: Int,
)

@Immutable
data class DiffLine(
    val prefix: Char, // ' ', '+', '-'
    val text: String,
)

class LocalGitManager(
    context: Context,
    private val api: GitHubApiClient,
    private val json: Json,
    private val dispatchers: DispatcherProvider,
) {
    private val projectsRoot = File(context.applicationContext.filesDir, "projects").apply { mkdirs() }
    private val metaRoot = File(context.applicationContext.filesDir, "project_meta").apply { mkdirs() }
    private val cacheRoot = File(context.applicationContext.cacheDir, "zip_tmp").apply { mkdirs() }

    fun projectDirFor(owner: String, repo: String): File {
        val safeName = "${owner}_${repo}".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(projectsRoot, safeName)
    }

    private fun metaFileFor(projectDir: File): File = File(metaRoot, "${projectDir.name}.json")

    suspend fun loadBaseState(projectDir: File): RepoBaseState = withContext(dispatchers.io) {
        val file = metaFileFor(projectDir)
        if (!file.exists()) return@withContext RepoBaseState()
        runCatching { json.decodeFromString<RepoBaseState>(file.readText()) }.getOrDefault(RepoBaseState())
    }

    private fun saveBaseState(projectDir: File, state: RepoBaseState) {
        metaRoot.mkdirs()
        metaFileFor(projectDir).writeText(json.encodeToString(state))
    }

    fun computeGitBlobSha(bytes: ByteArray): String {
        val header = "blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update(header)
        digest.update(bytes)
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun cloneRepository(
        owner: String,
        repo: String,
        branch: String,
    ): AppResult<Pair<File, String>> = withContext(dispatchers.io) {
        val refRes = api.getBranchRef(owner, repo, branch)
        val headSha = when (refRes) {
            is AppResult.Success -> refRes.data.obj.sha
            is AppResult.Error -> return@withContext refRes
        }

        val commitRes = api.getCommit(owner, repo, headSha)
        val treeSha = when (commitRes) {
            is AppResult.Success -> commitRes.data.tree.sha
            is AppResult.Error -> return@withContext commitRes
        }

        val treeRes = api.getRecursiveTree(owner, repo, treeSha)
        val blobMap = when (treeRes) {
            is AppResult.Success -> treeRes.data.tree
                .filter { it.type == "blob" && !it.sha.isNullOrBlank() }
                .associate { it.path to it.sha!! }
            is AppResult.Error -> return@withContext treeRes
        }

        val zipFile = File(cacheRoot, "${owner}_${repo}_$branch.zip")
        when (val dlRes = api.downloadRepoZipball(owner, repo, branch, zipFile)) {
            is AppResult.Error -> return@withContext dlRes
            is AppResult.Success -> Unit
        }

        val targetDir = projectDirFor(owner, repo)
        if (targetDir.exists()) targetDir.deleteRecursively()
        targetDir.mkdirs()

        extractZipballSafely(zipFile, targetDir)
        zipFile.delete()

        saveBaseState(
            targetDir,
            RepoBaseState(
                baseCommitSha = headSha,
                baseTreeSha = treeSha,
                blobShas = blobMap,
            ),
        )
        AppResult.Success(targetDir to headSha)
    }

    suspend fun seedTemplateAndPushInitialCommit(
        owner: String,
        repo: String,
        branch: String,
        files: Map<String, String>,
    ): AppResult<Pair<File, String>> = withContext(dispatchers.io) {
        val refRes = api.getBranchRef(owner, repo, branch)
        val parentSha = when (refRes) {
            is AppResult.Success -> refRes.data.obj.sha
            is AppResult.Error -> return@withContext refRes
        }

        val commitRes = api.getCommit(owner, repo, parentSha)
        val baseTreeSha = when (commitRes) {
            is AppResult.Success -> commitRes.data.tree.sha
            is AppResult.Error -> return@withContext commitRes
        }

        val targetDir = projectDirFor(owner, repo)
        if (targetDir.exists()) targetDir.deleteRecursively()
        targetDir.mkdirs()

        val entries = mutableListOf<GitTreeEntryDto>()
        val newBlobMap = mutableMapOf<String, String>()

        for ((relPath, content) in files) {
            val outFile = File(targetDir, relPath)
            outFile.parentFile?.mkdirs()
            val bytes = content.toByteArray(Charsets.UTF_8)
            outFile.writeBytes(bytes)

            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val blobRes = api.createBlob(owner, repo, b64)
            val blobSha = when (blobRes) {
                is AppResult.Success -> blobRes.data
                is AppResult.Error -> return@withContext blobRes
            }
            entries += GitTreeEntryDto(path = relPath, mode = "100644", type = "blob", sha = blobSha)
            newBlobMap[relPath] = blobSha
        }

        val newTreeRes = api.createTree(owner, repo, baseTreeSha, entries)
        val newTreeSha = when (newTreeRes) {
            is AppResult.Success -> newTreeRes.data
            is AppResult.Error -> return@withContext newTreeRes
        }

        val newCommitRes = api.createCommit(
            owner = owner,
            repo = repo,
            message = "Initialize Android project template from StudioDroid",
            treeSha = newTreeSha,
            parentSha = parentSha,
        )
        val newCommitSha = when (newCommitRes) {
            is AppResult.Success -> newCommitRes.data
            is AppResult.Error -> return@withContext newCommitRes
        }

        when (val updateRes = api.updateBranchRef(owner, repo, branch, newCommitSha)) {
            is AppResult.Error -> return@withContext updateRes
            is AppResult.Success -> Unit
        }

        // Also capture any auto-init README blob in base map
        val fullTree = api.getRecursiveTree(owner, repo, newTreeSha)
        val mergedBlobs = if (fullTree is AppResult.Success) {
            fullTree.data.tree
                .filter { it.type == "blob" && !it.sha.isNullOrBlank() }
                .associate { it.path to it.sha!! }
        } else {
            newBlobMap
        }

        saveBaseState(
            targetDir,
            RepoBaseState(
                baseCommitSha = newCommitSha,
                baseTreeSha = newTreeSha,
                blobShas = mergedBlobs,
            ),
        )
        AppResult.Success(targetDir to newCommitSha)
    }

    suspend fun computeLocalChanges(projectDir: File): List<LocalFileChange> =
        withContext(dispatchers.io) {
            if (!projectDir.exists()) return@withContext emptyList()
            val base = loadBaseState(projectDir)
            val localFiles = scanAllRelativeFiles(projectDir)
            val changes = mutableListOf<LocalFileChange>()

            for ((relPath, file) in localFiles) {
                val baseSha = base.blobShas[relPath]
                if (baseSha == null) {
                    changes += LocalFileChange(relPath, FileChangeStatus.ADDED)
                } else {
                    val currentSha = computeGitBlobSha(file.readBytes())
                    if (currentSha != baseSha) {
                        changes += LocalFileChange(relPath, FileChangeStatus.MODIFIED)
                    }
                }
            }

            for (basePath in base.blobShas.keys) {
                if (!localFiles.containsKey(basePath)) {
                    changes += LocalFileChange(basePath, FileChangeStatus.DELETED)
                }
            }

            changes.sortedBy { it.relativePath }
        }

    suspend fun pushChanges(
        project: ProjectEntity,
        commitMessage: String,
    ): AppResult<String> = withContext(dispatchers.io) {
        val message = commitMessage.trim()
        if (message.isBlank()) {
            return@withContext AppResult.Error(AppFailure.Validation("Commit message is required."))
        }

        val projectDir = File(project.localPath)
        val base = loadBaseState(projectDir)
        val changes = computeLocalChanges(projectDir)
        if (changes.isEmpty()) {
            return@withContext AppResult.Error(AppFailure.Validation("No local changes to push."))
        }

        val refRes = api.getBranchRef(project.owner, project.repoName, project.currentBranch)
        val remoteHeadSha = when (refRes) {
            is AppResult.Success -> refRes.data.obj.sha
            is AppResult.Error -> return@withContext refRes
        }

        if (base.baseCommitSha.isNotBlank() && remoteHeadSha != base.baseCommitSha) {
            return@withContext AppResult.Error(
                AppFailure.Conflict("Remote branch '${project.currentBranch}' has newer commits. Pull first before pushing."),
            )
        }

        val baseTreeSha = if (base.baseTreeSha.isNotBlank()) {
            base.baseTreeSha
        } else {
            when (val commitRes = api.getCommit(project.owner, project.repoName, remoteHeadSha)) {
                is AppResult.Success -> commitRes.data.tree.sha
                is AppResult.Error -> return@withContext commitRes
            }
        }

        val treeEntries = mutableListOf<GitTreeEntryDto>()
        val updatedBlobMap = base.blobShas.toMutableMap()

        for (change in changes) {
            when (change.status) {
                FileChangeStatus.ADDED, FileChangeStatus.MODIFIED -> {
                    val file = File(projectDir, change.relativePath)
                    val bytes = file.readBytes()
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val blobRes = api.createBlob(project.owner, project.repoName, b64)
                    val blobSha = when (blobRes) {
                        is AppResult.Success -> blobRes.data
                        is AppResult.Error -> return@withContext blobRes
                    }
                    treeEntries += GitTreeEntryDto(
                        path = change.relativePath,
                        mode = "100644",
                        type = "blob",
                        sha = blobSha,
                    )
                    updatedBlobMap[change.relativePath] = blobSha
                }
                FileChangeStatus.DELETED -> {
                    treeEntries += GitTreeEntryDto(
                        path = change.relativePath,
                        mode = "100644",
                        type = "blob",
                        sha = null,
                    )
                    updatedBlobMap.remove(change.relativePath)
                }
            }
        }

        val newTreeRes = api.createTree(project.owner, project.repoName, baseTreeSha, treeEntries)
        val newTreeSha = when (newTreeRes) {
            is AppResult.Success -> newTreeRes.data
            is AppResult.Error -> return@withContext newTreeRes
        }

        val newCommitRes = api.createCommit(
            owner = project.owner,
            repo = project.repoName,
            message = message,
            treeSha = newTreeSha,
            parentSha = remoteHeadSha,
        )
        val newCommitSha = when (newCommitRes) {
            is AppResult.Success -> newCommitRes.data
            is AppResult.Error -> return@withContext newCommitRes
        }

        when (val updateRes = api.updateBranchRef(project.owner, project.repoName, project.currentBranch, newCommitSha)) {
            is AppResult.Error -> return@withContext updateRes
            is AppResult.Success -> Unit
        }

        saveBaseState(
            projectDir,
            RepoBaseState(
                baseCommitSha = newCommitSha,
                baseTreeSha = newTreeSha,
                blobShas = updatedBlobMap,
            ),
        )
        AppResult.Success(newCommitSha)
    }

    suspend fun pullLatest(project: ProjectEntity): AppResult<Pair<String, List<String>>> =
        withContext(dispatchers.io) {
            val projectDir = File(project.localPath)
            val localChanges = computeLocalChanges(projectDir).associateBy { it.relativePath }

            val refRes = api.getBranchRef(project.owner, project.repoName, project.currentBranch)
            val remoteHeadSha = when (refRes) {
                is AppResult.Success -> refRes.data.obj.sha
                is AppResult.Error -> return@withContext refRes
            }
            val commitRes = api.getCommit(project.owner, project.repoName, remoteHeadSha)
            val remoteTreeSha = when (commitRes) {
                is AppResult.Success -> commitRes.data.tree.sha
                is AppResult.Error -> return@withContext commitRes
            }
            val treeRes = api.getRecursiveTree(project.owner, project.repoName, remoteTreeSha)
            val remoteBlobs = when (treeRes) {
                is AppResult.Success -> treeRes.data.tree
                    .filter { it.type == "blob" && !it.sha.isNullOrBlank() }
                    .associate { it.path to it.sha!! }
                is AppResult.Error -> return@withContext treeRes
            }

            val tmpZip = File(cacheRoot, "pull_${project.id}.zip")
            when (val dlRes = api.downloadRepoZipball(project.owner, project.repoName, project.currentBranch, tmpZip)) {
                is AppResult.Error -> return@withContext dlRes
                is AppResult.Success -> Unit
            }

            val stagingDir = File(cacheRoot, "pull_stage_${project.id}")
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()
            extractZipballSafely(tmpZip, stagingDir)
            tmpZip.delete()

            val conflicts = mutableListOf<String>()
            val remoteFiles = scanAllRelativeFiles(stagingDir)
            for ((relPath, remoteFile) in remoteFiles) {
                val destFile = File(projectDir, relPath)
                if (localChanges.containsKey(relPath)) {
                    val localBytes = if (destFile.exists()) destFile.readBytes() else ByteArray(0)
                    val remoteBytes = remoteFile.readBytes()
                    if (!localBytes.contentEquals(remoteBytes)) {
                        conflicts += relPath
                    }
                } else {
                    destFile.parentFile?.mkdirs()
                    remoteFile.copyTo(destFile, overwrite = true)
                }
            }
            stagingDir.deleteRecursively()

            saveBaseState(
                projectDir,
                RepoBaseState(
                    baseCommitSha = remoteHeadSha,
                    baseTreeSha = remoteTreeSha,
                    blobShas = remoteBlobs,
                ),
            )
            AppResult.Success(remoteHeadSha to conflicts)
        }

    suspend fun listFileTree(projectDir: File): List<FileTreeNode> = withContext(dispatchers.io) {
        if (!projectDir.exists()) return@withContext emptyList()
        val result = mutableListOf<FileTreeNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()
                ?.filter { !it.name.startsWith(".git") || it.name == ".github" || it.name == ".gitignore" }
                ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                ?: return
            for (child in children) {
                val rel = child.relativeTo(projectDir).invariantSeparatorsPath
                result += FileTreeNode(
                    relativePath = rel,
                    name = child.name,
                    isDirectory = child.isDirectory,
                    depth = depth,
                )
                if (child.isDirectory) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(projectDir, 0)
        result
    }

    suspend fun readFileText(projectDir: File, relativePath: String): String = withContext(dispatchers.io) {
        val file = File(projectDir, relativePath)
        if (!file.exists() || !file.isFile) return@withContext ""
        if (file.length() > 2 * 1024 * 1024) {
            return@withContext "// File exceeds 2 MB preview limit (${file.length() / 1024} KB)."
        }
        file.readText(Charsets.UTF_8)
    }

    suspend fun writeFileText(projectDir: File, relativePath: String, content: String) =
        withContext(dispatchers.io) {
            val file = File(projectDir, relativePath)
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
        }

    suspend fun createFile(projectDir: File, relativePath: String): Boolean = withContext(dispatchers.io) {
        val file = File(projectDir, relativePath.trimStart('/'))
        if (file.exists()) return@withContext false
        file.parentFile?.mkdirs()
        file.createNewFile()
    }

    suspend fun createFolder(projectDir: File, relativePath: String): Boolean = withContext(dispatchers.io) {
        val dir = File(projectDir, relativePath.trimStart('/'))
        dir.mkdirs()
    }

    suspend fun deleteNode(projectDir: File, relativePath: String): Boolean = withContext(dispatchers.io) {
        File(projectDir, relativePath).deleteRecursively()
    }

    suspend fun duplicateNode(projectDir: File, relativePath: String): String? =
        withContext(dispatchers.io) {
            val src = File(projectDir, relativePath)
            if (!src.exists() || !src.isFile) return@withContext null
            val baseName = src.nameWithoutExtension
            val ext = src.extension.let { if (it.isNotEmpty()) ".$it" else "" }
            var idx = 1
            var dst = File(src.parentFile ?: projectDir, "${baseName}_copy$ext")
            while (dst.exists()) {
                idx++
                dst = File(src.parentFile ?: projectDir, "${baseName}_copy$idx$ext")
            }
            src.copyTo(dst, overwrite = false)
            dst.relativeTo(projectDir).invariantSeparatorsPath
        }

    suspend fun renameNode(projectDir: File, relativePath: String, newName: String): Boolean =
        withContext(dispatchers.io) {
            val src = File(projectDir, relativePath)
            val dst = File(src.parentFile ?: projectDir, newName.trim())
            if (!src.exists() || dst.exists()) return@withContext false
            src.renameTo(dst)
        }

    suspend fun deleteLocalProject(projectDir: File) = withContext(dispatchers.io) {
        projectDir.deleteRecursively()
        metaFileFor(projectDir).delete()
    }

    fun buildSimplePreviewDiff(localText: String, status: FileChangeStatus): List<DiffLine> {
        val prefix = when (status) {
            FileChangeStatus.ADDED -> '+'
            FileChangeStatus.DELETED -> '-'
            FileChangeStatus.MODIFIED -> ' '
        }
        return localText.lines().take(200).map { DiffLine(prefix, it) }
    }

    private fun scanAllRelativeFiles(root: File): Map<String, File> {
        val map = linkedMapOf<String, File>()
        root.walkTopDown()
            .onEnter { dir -> dir == root || dir.name != ".git" }
            .filter { it.isFile }
            .forEach { file ->
                val rel = file.relativeTo(root).invariantSeparatorsPath
                map[rel] = file
            }
        return map
    }

    private fun extractZipballSafely(zipFile: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val rawName = entry.name
                val slashIdx = rawName.indexOf('/')
                val stripped = if (slashIdx >= 0) rawName.substring(slashIdx + 1) else rawName
                if (stripped.isNotBlank()) {
                    val outFile = File(targetDir, stripped)
                    val canonicalOut = outFile.canonicalPath
                    if (canonicalOut.startsWith(canonicalTarget + File.separator)) {
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            outFile.outputStream().use { out -> zis.copyTo(out) }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
