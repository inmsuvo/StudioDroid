package com.studiodroid.ide.github

import com.studiodroid.ide.build.WorkflowRunStatus
import com.studiodroid.ide.build.WorkflowRunSummary
import com.studiodroid.ide.git.BranchSummary
import com.studiodroid.ide.git.CommitSummary
import com.studiodroid.ide.util.AppFailure
import com.studiodroid.ide.util.AppResult
import com.studiodroid.ide.util.DispatcherProvider
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException

@Serializable
data class GitHubRepoDto(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("full_name") val fullName: String = "",
    val owner: GitHubOwnerDto = GitHubOwnerDto(),
    val description: String? = null,
    val private: Boolean = false,
    @SerialName("default_branch") val defaultBranch: String = "main",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class GitHubOwnerDto(
    val login: String = "",
)

@Serializable
private data class GitHubUserDto(
    val login: String = "",
    val name: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
private data class CreateRepoRequest(
    val name: String,
    val description: String,
    val private: Boolean,
    @SerialName("auto_init") val autoInit: Boolean = true,
)

@Serializable
data class GitRefDto(
    val ref: String = "",
    @SerialName("object") val obj: GitObjectDto = GitObjectDto(),
)

@Serializable
data class GitObjectDto(
    val sha: String = "",
    val type: String = "",
)

@Serializable
data class GitCommitDto(
    val sha: String = "",
    val tree: GitObjectDto = GitObjectDto(),
    val message: String = "",
)

@Serializable
data class GitTreeResponseDto(
    val sha: String = "",
    val tree: List<GitTreeEntryDto> = emptyList(),
    val truncated: Boolean = false,
)

@Serializable
data class GitTreeEntryDto(
    val path: String = "",
    val mode: String = "100644",
    val type: String = "blob",
    val sha: String? = null,
)

@Serializable
private data class CreateBlobRequest(
    val content: String,
    val encoding: String = "base64",
)

@Serializable
private data class CreateBlobResponse(
    val sha: String = "",
)

@Serializable
private data class CreateTreeRequest(
    @SerialName("base_tree") val baseTree: String,
    val tree: List<GitTreeEntryDto>,
)

@Serializable
private data class CreateCommitRequest(
    val message: String,
    val tree: String,
    val parents: List<String>,
)

@Serializable
private data class UpdateRefRequest(
    val sha: String,
    val force: Boolean = false,
)

@Serializable
private data class CreateRefRequest(
    val ref: String,
    val sha: String,
)

@Serializable
private data class BranchDto(
    val name: String = "",
    val commit: GitObjectDto = GitObjectDto(),
)

@Serializable
private data class RepoCommitItemDto(
    val sha: String = "",
    val commit: RepoCommitInnerDto = RepoCommitInnerDto(),
)

@Serializable
private data class RepoCommitInnerDto(
    val message: String = "",
    val author: RepoCommitAuthorDto = RepoCommitAuthorDto(),
)

@Serializable
private data class RepoCommitAuthorDto(
    val name: String = "",
    val date: String = "",
)

@Serializable
private data class WorkflowDispatchRequest(
    val ref: String,
)

@Serializable
private data class WorkflowRunsResponseDto(
    @SerialName("workflow_runs") val workflowRuns: List<WorkflowRunDto> = emptyList(),
)

@Serializable
private data class WorkflowRunDto(
    val id: Long = 0L,
    @SerialName("run_number") val runNumber: Int = 0,
    @SerialName("head_branch") val headBranch: String = "main",
    @SerialName("head_sha") val headSha: String = "",
    val status: String = "queued",
    val conclusion: String? = null,
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class WorkflowJobsResponseDto(
    val jobs: List<WorkflowJobDto> = emptyList(),
)

@Serializable
data class WorkflowJobDto(
    val id: Long = 0L,
    val name: String = "",
    val status: String = "",
    val conclusion: String? = null,
    val steps: List<WorkflowStepDto> = emptyList(),
)

@Serializable
data class WorkflowStepDto(
    val name: String = "",
    val status: String = "",
    val conclusion: String? = null,
    val number: Int = 0,
)

@Serializable
private data class ArtifactsResponseDto(
    val artifacts: List<ArtifactDto> = emptyList(),
)

@Serializable
data class ArtifactDto(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("size_in_bytes") val sizeInBytes: Long = 0L,
    val expired: Boolean = false,
)

class GitHubApiClient(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val tokenStore: TokenStore,
    private val dispatchers: DispatcherProvider,
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun requireToken(): String? = tokenStore.readToken()?.takeIf { it.isNotBlank() }

    private fun requestBuilder(url: String, token: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("Authorization", "Bearer $token")
            .header("X-GitHub-Api-Version", "2022-11-28")

    private inline fun <reified T> executeJson(request: Request): AppResult<T> {
        return try {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return mapHttpError(response.code, response.header("X-RateLimit-Reset"), raw)
                }
                AppResult.Success(json.decodeFromString<T>(raw))
            }
        } catch (e: IOException) {
            AppResult.Error(AppFailure.NoInternet("No internet connection."))
        } catch (e: Exception) {
            AppResult.Error(AppFailure.Unknown(e.message ?: "Unexpected GitHub API error.", e))
        }
    }

    private fun executeUnit(request: Request): AppResult<Unit> {
        return try {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return mapHttpError(response.code, response.header("X-RateLimit-Reset"), raw)
                }
                AppResult.Success(Unit)
            }
        } catch (e: IOException) {
            AppResult.Error(AppFailure.NoInternet("No internet connection."))
        } catch (e: Exception) {
            AppResult.Error(AppFailure.Unknown(e.message ?: "Unexpected GitHub API error.", e))
        }
    }

    private fun mapHttpError(code: Int, resetHeader: String?, body: String): AppResult.Error {
        val failure = when (code) {
            401 -> AppFailure.Unauthorized()
            403, 429 -> {
                if (body.contains("rate limit", ignoreCase = true) || code == 429) {
                    AppFailure.RateLimited(resetEpochSeconds = resetHeader?.toLongOrNull())
                } else {
                    AppFailure.Unauthorized("Permission denied (HTTP $code). Ensure token has 'repo' and 'workflow' scopes.")
                }
            }
            404 -> AppFailure.NotFound("Not found on GitHub (HTTP 404).")
            409, 422 -> AppFailure.Conflict("GitHub rejected update (HTTP $code): ${body.take(180)}")
            else -> AppFailure.Unknown("GitHub API error HTTP $code: ${body.take(180)}")
        }
        return AppResult.Error(failure)
    }

    suspend fun getCurrentUser(explicitToken: String? = null): AppResult<GitHubUser> =
        withContext(dispatchers.io) {
            val token = explicitToken ?: requireToken()
                ?: return@withContext AppResult.Error(AppFailure.Unauthorized("Not signed in."))
            val req = requestBuilder("https://api.github.com/user", token).get().build()
            when (val res = executeJson<GitHubUserDto>(req)) {
                is AppResult.Success -> AppResult.Success(
                    GitHubUser(
                        login = res.data.login,
                        name = res.data.name,
                        avatarUrl = res.data.avatarUrl,
                    ),
                )
                is AppResult.Error -> res
            }
        }

    suspend fun listUserRepos(): AppResult<List<GitHubRepoDto>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/user/repos?sort=updated&per_page=50&affiliation=owner,collaborator",
            token,
        ).get().build()
        executeJson(req)
    }

    suspend fun createRepo(
        name: String,
        description: String,
        isPrivate: Boolean,
    ): AppResult<GitHubRepoDto> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(CreateRepoRequest(name, description, isPrivate, autoInit = true))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder("https://api.github.com/user/repos", token).post(body).build()
        executeJson(req)
    }

    suspend fun downloadRepoZipball(
        owner: String,
        repo: String,
        ref: String,
        destFile: File,
    ): AppResult<File> = downloadBinary(
        url = "https://api.github.com/repos/$owner/$repo/zipball/$ref",
        destFile = destFile,
    )

    suspend fun getBranchRef(owner: String, repo: String, branch: String): AppResult<GitRefDto> =
        withContext(dispatchers.io) {
            val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
            val req = requestBuilder(
                "https://api.github.com/repos/$owner/$repo/git/ref/heads/$branch",
                token,
            ).get().build()
            executeJson(req)
        }

    suspend fun listBranches(
        owner: String,
        repo: String,
        currentBranch: String,
    ): AppResult<List<BranchSummary>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/branches?per_page=50",
            token,
        ).get().build()
        when (val res = executeJson<List<BranchDto>>(req)) {
            is AppResult.Success -> AppResult.Success(
                res.data.map {
                    BranchSummary(
                        name = it.name,
                        commitSha = it.commit.sha,
                        isCurrent = it.name == currentBranch,
                    )
                },
            )
            is AppResult.Error -> res
        }
    }

    suspend fun createBranch(
        owner: String,
        repo: String,
        newBranchName: String,
        fromSha: String,
    ): AppResult<GitRefDto> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(
            CreateRefRequest(ref = "refs/heads/$newBranchName", sha = fromSha),
        ).toRequestBody(jsonMediaType)
        val req = requestBuilder("https://api.github.com/repos/$owner/$repo/git/refs", token)
            .post(body)
            .build()
        executeJson(req)
    }

    suspend fun getCommit(owner: String, repo: String, sha: String): AppResult<GitCommitDto> =
        withContext(dispatchers.io) {
            val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
            val req = requestBuilder(
                "https://api.github.com/repos/$owner/$repo/git/commits/$sha",
                token,
            ).get().build()
            executeJson(req)
        }

    suspend fun listCommits(
        owner: String,
        repo: String,
        branch: String,
    ): AppResult<List<CommitSummary>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/commits?sha=$branch&per_page=30",
            token,
        ).get().build()
        when (val res = executeJson<List<RepoCommitItemDto>>(req)) {
            is AppResult.Success -> AppResult.Success(
                res.data.map {
                    CommitSummary(
                        sha = it.sha,
                        message = it.commit.message.lineSequence().firstOrNull().orEmpty(),
                        author = it.commit.author.name,
                        timestampIso = it.commit.author.date,
                    )
                },
            )
            is AppResult.Error -> res
        }
    }

    suspend fun getRecursiveTree(
        owner: String,
        repo: String,
        treeSha: String,
    ): AppResult<GitTreeResponseDto> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/git/trees/$treeSha?recursive=1",
            token,
        ).get().build()
        executeJson(req)
    }

    suspend fun createBlob(
        owner: String,
        repo: String,
        contentBase64: String,
    ): AppResult<String> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(CreateBlobRequest(contentBase64, "base64"))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder("https://api.github.com/repos/$owner/$repo/git/blobs", token)
            .post(body)
            .build()
        when (val res = executeJson<CreateBlobResponse>(req)) {
            is AppResult.Success -> AppResult.Success(res.data.sha)
            is AppResult.Error -> res
        }
    }

    suspend fun createTree(
        owner: String,
        repo: String,
        baseTreeSha: String,
        entries: List<GitTreeEntryDto>,
    ): AppResult<String> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(CreateTreeRequest(baseTreeSha, entries))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder("https://api.github.com/repos/$owner/$repo/git/trees", token)
            .post(body)
            .build()
        when (val res = executeJson<GitTreeResponseDto>(req)) {
            is AppResult.Success -> AppResult.Success(res.data.sha)
            is AppResult.Error -> res
        }
    }

    suspend fun createCommit(
        owner: String,
        repo: String,
        message: String,
        treeSha: String,
        parentSha: String,
    ): AppResult<String> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(CreateCommitRequest(message, treeSha, listOf(parentSha)))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder("https://api.github.com/repos/$owner/$repo/git/commits", token)
            .post(body)
            .build()
        when (val res = executeJson<GitCommitDto>(req)) {
            is AppResult.Success -> AppResult.Success(res.data.sha)
            is AppResult.Error -> res
        }
    }

    suspend fun updateBranchRef(
        owner: String,
        repo: String,
        branch: String,
        commitSha: String,
    ): AppResult<GitRefDto> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(UpdateRefRequest(sha = commitSha, force = false))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/git/refs/heads/$branch",
            token,
        ).patch(body).build()
        executeJson(req)
    }

    suspend fun triggerWorkflowDispatch(
        owner: String,
        repo: String,
        workflowFile: String = "build.yml",
        branch: String,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val body = json.encodeToString(WorkflowDispatchRequest(ref = branch))
            .toRequestBody(jsonMediaType)
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/actions/workflows/$workflowFile/dispatches",
            token,
        ).post(body).build()
        executeUnit(req)
    }

    suspend fun listWorkflowRuns(
        owner: String,
        repo: String,
    ): AppResult<List<WorkflowRunSummary>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/actions/runs?per_page=20",
            token,
        ).get().build()
        when (val res = executeJson<WorkflowRunsResponseDto>(req)) {
            is AppResult.Success -> AppResult.Success(
                res.data.workflowRuns.map { dto ->
                    val status = when {
                        dto.status == "queued" || dto.status == "waiting" -> WorkflowRunStatus.QUEUED
                        dto.status == "in_progress" -> WorkflowRunStatus.IN_PROGRESS
                        dto.conclusion == "success" -> WorkflowRunStatus.SUCCESS
                        dto.conclusion == "cancelled" -> WorkflowRunStatus.CANCELLED
                        else -> WorkflowRunStatus.FAILED
                    }
                    WorkflowRunSummary(
                        id = dto.id,
                        runNumber = dto.runNumber,
                        branch = dto.headBranch,
                        commitSha = dto.headSha.take(7),
                        status = status,
                        updatedAtIso = dto.updatedAt,
                    )
                },
            )
            is AppResult.Error -> res
        }
    }

    suspend fun listRunJobs(
        owner: String,
        repo: String,
        runId: Long,
    ): AppResult<List<WorkflowJobDto>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/actions/runs/$runId/jobs",
            token,
        ).get().build()
        when (val res = executeJson<WorkflowJobsResponseDto>(req)) {
            is AppResult.Success -> AppResult.Success(res.data.jobs)
            is AppResult.Error -> res
        }
    }

    suspend fun cancelWorkflowRun(owner: String, repo: String, runId: Long): AppResult<Unit> =
        withContext(dispatchers.io) {
            val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
            val req = requestBuilder(
                "https://api.github.com/repos/$owner/$repo/actions/runs/$runId/cancel",
                token,
            ).post("".toRequestBody(jsonMediaType)).build()
            executeUnit(req)
        }

    suspend fun rerunWorkflowRun(owner: String, repo: String, runId: Long): AppResult<Unit> =
        withContext(dispatchers.io) {
            val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
            val req = requestBuilder(
                "https://api.github.com/repos/$owner/$repo/actions/runs/$runId/rerun",
                token,
            ).post("".toRequestBody(jsonMediaType)).build()
            executeUnit(req)
        }

    suspend fun downloadRunLogsZip(
        owner: String,
        repo: String,
        runId: Long,
        destFile: File,
    ): AppResult<File> = downloadBinary(
        url = "https://api.github.com/repos/$owner/$repo/actions/runs/$runId/logs",
        destFile = destFile,
    )

    suspend fun listRunArtifacts(
        owner: String,
        repo: String,
        runId: Long,
    ): AppResult<List<ArtifactDto>> = withContext(dispatchers.io) {
        val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
        val req = requestBuilder(
            "https://api.github.com/repos/$owner/$repo/actions/runs/$runId/artifacts",
            token,
        ).get().build()
        when (val res = executeJson<ArtifactsResponseDto>(req)) {
            is AppResult.Success -> AppResult.Success(res.data.artifacts.filterNot { it.expired })
            is AppResult.Error -> res
        }
    }

    suspend fun downloadArtifactZip(
        owner: String,
        repo: String,
        artifactId: Long,
        destFile: File,
    ): AppResult<File> = downloadBinary(
        url = "https://api.github.com/repos/$owner/$repo/actions/artifacts/$artifactId/zip",
        destFile = destFile,
    )

    private suspend fun downloadBinary(url: String, destFile: File): AppResult<File> =
        withContext(dispatchers.io) {
            val token = requireToken() ?: return@withContext AppResult.Error(AppFailure.Unauthorized())
            val req = requestBuilder(url, token).get().build()
            try {
                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        val raw = response.body?.string().orEmpty()
                        return@withContext mapHttpError(response.code, response.header("X-RateLimit-Reset"), raw)
                    }
                    destFile.parentFile?.mkdirs()
                    response.body?.byteStream()?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@withContext AppResult.Error(AppFailure.Unknown("Empty download stream."))
                    AppResult.Success(destFile)
                }
            } catch (e: IOException) {
                AppResult.Error(AppFailure.NoInternet("Download interrupted. Check your internet connection."))
            } catch (e: Exception) {
                AppResult.Error(AppFailure.Unknown(e.message ?: "Download failed.", e))
            }
        }
}
