package com.studiodroid.ide.github

import androidx.compose.runtime.Immutable

@Immutable
data class GitHubUser(
    val login: String,
    val name: String?,
    val avatarUrl: String?,
)

@Immutable
data class DeviceCodeState(
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Int,
    val intervalSeconds: Int,
)
