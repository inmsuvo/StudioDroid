package com.studiodroid.ide.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiodroid.ide.BuildConfig
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GitHubSignInSheet(
    uiState: IdeUiState,
    savedClientId: String,
    onDismiss: () -> Unit,
    onStartDeviceFlow: (String) -> Unit,
    onCancelDeviceFlow: () -> Unit,
    onSignInWithToken: (String) -> Unit,
    onSignOut: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    var methodTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Device Flow, 1 = PAT
    var patInput by rememberSaveable { mutableStateOf("") }

    val effectiveClientId = savedClientId.ifBlank { BuildConfig.GITHUB_CLIENT_ID }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .fadingEdges(state = scrollState, orientation = Orientation.Vertical)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Text(
                text = if (uiState.user != null) "GitHub Account" else "Sign in to GitHub",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.user != null) {
                StudioListItemRow(
                    title = uiState.user.name ?: uiState.user.login,
                    subtitle = "@${uiState.user.login} • Encrypted in Android Keystore",
                    leadingIcon = Icons.Rounded.AccountCircle,
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                StudioPillButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = {
                        onSignOut()
                        onDismiss()
                    },
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioChoiceChip(
                    label = "Device Flow",
                    selected = methodTab == 0,
                    icon = Icons.AutoMirrored.Rounded.Login,
                    onClick = { methodTab = 0 },
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
                StudioChoiceChip(
                    label = "Access Token",
                    selected = methodTab == 1,
                    icon = Icons.Rounded.Key,
                    onClick = { methodTab = 1 },
                    modifier = Modifier.weight(1f),
                    outerMargin = PaddingValues(0.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (methodTab == 0) {
                val device = uiState.deviceCodeState
                if (effectiveClientId.isBlank()) {
                    Text(
                        text = "No OAuth Client ID configured yet. Add your GitHub OAuth App Client ID in Settings (with Device Flow enabled), or use a Personal Access Token.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    StudioPillButton(
                        text = "Configure in Settings",
                        icon = Icons.Rounded.Settings,
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                } else if (device != null) {
                    StudioTonalBox(
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Device Verification Code",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = device.userCode,
                                style = LocalCodeTextStyle.current.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp,
                                ),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioPillButton(
                            text = "Copy code",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("GitHub Code", device.userCode))
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                        StudioPillButton(
                            text = "Open GitHub",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(device.verificationUri)))
                            },
                            modifier = Modifier.weight(1f),
                            outerMargin = PaddingValues(0.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    StudioPillButton(
                        text = "Cancel",
                        onClick = onCancelDeviceFlow,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = "Requests repo and workflow scopes using OAuth Device Flow (no client secret stored).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StudioPillButton(
                        text = if (uiState.isPollingDeviceFlow) "Requesting code..." else "Get Device Code",
                        icon = Icons.AutoMirrored.Rounded.Login,
                        enabled = !uiState.isPollingDeviceFlow,
                        onClick = { onStartDeviceFlow(effectiveClientId) },
                        modifier = Modifier.fillMaxWidth(),
                        outerMargin = PaddingValues(vertical = 4.dp),
                    )
                }
            } else {
                Text(
                    text = "Paste a GitHub Personal Access Token with repo and workflow scopes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                StudioTextField(
                    value = patInput,
                    onValueChange = { patInput = it },
                    placeholder = "ghp_... or github_pat_...",
                    leadingIcon = Icons.Rounded.Key,
                    visualTransformation = PasswordVisualTransformation(),
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                StudioPillButton(
                    text = if (uiState.isCheckingAuth) "Validating..." else "Validate & Sign In",
                    icon = Icons.AutoMirrored.Rounded.Login,
                    enabled = !uiState.isCheckingAuth && patInput.isNotBlank(),
                    onClick = { onSignInWithToken(patInput) },
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(vertical = 4.dp),
                )
            }

            if (!uiState.authError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = uiState.authError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
