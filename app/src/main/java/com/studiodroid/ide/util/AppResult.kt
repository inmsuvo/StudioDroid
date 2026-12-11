package com.studiodroid.ide.util

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val failure: AppFailure) : AppResult<Nothing>
}

sealed interface AppFailure {
    val message: String

    data class NoInternet(override val message: String = "No internet connection.") : AppFailure
    data class Unauthorized(override val message: String = "GitHub session expired. Please sign in again.") : AppFailure
    data class RateLimited(
        val resetEpochSeconds: Long? = null,
        override val message: String = "GitHub API rate limit reached. Try again later.",
    ) : AppFailure
    data class Conflict(override val message: String = "Remote branch has newer commits. Pull first.") : AppFailure
    data class NotFound(override val message: String = "Requested resource was not found.") : AppFailure
    data class Validation(override val message: String) : AppFailure
    data class Unknown(
        override val message: String,
        val cause: Throwable? = null,
    ) : AppFailure
}
