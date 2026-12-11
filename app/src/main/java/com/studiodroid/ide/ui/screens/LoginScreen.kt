package com.studiodroid.ide.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiodroid.ide.ui.IdeUiState
import com.studiodroid.ide.ui.components.StudioChoiceChip
import com.studiodroid.ide.ui.components.StudioListItemRow
import com.studiodroid.ide.ui.components.StudioPillButton
import com.studiodroid.ide.ui.components.StudioSectionHeader
import com.studiodroid.ide.ui.components.StudioTextField
import com.studiodroid.ide.ui.components.StudioTonalBox
import com.studiodroid.ide.ui.components.fadingEdges
import com.studiodroid.ide.ui.theme.LocalCodeTextStyle

@Composable
fun LoginScreen(
    uiState: IdeUiState,
    savedClientId: String,
    onStartDeviceFlow: (String) -> Unit,
    onCancelDeviceFlow: () -> Unit,
    onSignInWithToken: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var authTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Device Flow, 1 = Personal Token
    var clientId by rememberSaveable(savedClientId) { mutableStateOf(savedClientId) }
    var patInput by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .fadingEdges(state = scrollState, orientation = Orientation.Vertical)
            .verticalScroll(scrollState),
    ) {
        if (uiState.user != null) {
            StudioSectionHeader(title = "Connected Account")
            StudioListItemRow(
                title = uiState.user.name ?: uiState.user.login,
                subtitle = "@${uiState.user.login} • Token encrypted in Android Keystore",
                leadingIcon = Icons.Rounded.AccountCircle,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            StudioPillButton(
                text = "Sign Out",
                icon = Icons.Rounded.Logout,
                onClick = onSignOut,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth(),
                outerMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            )
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StudioChoiceChip(
                label = "Device Flow",
                selected = authTab == 0,
                icon = Icons.Rounded.Login,
                onClick = { authTab = 0 },
                modifier = Modifier.weight(1f),
                outerMargin = PaddingValues(0.dp),
            )
            StudioChoiceChip(
                label = "Access Token",
                selected = authTab == 1,
                icon = Icons.Rounded.Key,
                onClick = { authTab = 1 },
                modifier = Modifier.weight(1f),
                outerMargin = PaddingValues(0.dp),
            )
        }

        if (authTab == 0) {
            StudioSectionHeader(title = "GitHub OAuth Device Flow")
            StudioTextField(
                value = clientId,
                onValueChange = { clientId = it },
                placeholder = "GitHub OAuth App Client ID (e.g. Ov23li...)",
                leadingIcon = Icons.Rounded.VpnKey,
            )

            val device = uiState.deviceCodeState
            if (device != null) {
                StudioTonalBox(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Enter this code on GitHub",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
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

                StudioPillButton(
                    text = "Copy Code & Open GitHub",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("GitHub Device Code", device.userCode))
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(device.verificationUri))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                )

                StudioPillButton(
                    text = "Cancel Polling",
                    onClick = onCancelDeviceFlow,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                )
            } else {
                StudioPillButton(
                    text = if (uiState.isPollingDeviceFlow) "Requesting code..." else "Start Device Flow",
                    icon = Icons.Rounded.Login,
                    enabled = !uiState.isPollingDeviceFlow,
                    onClick = { onStartDeviceFlow(clientId) },
                    modifier = Modifier.fillMaxWidth(),
                    outerMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        } else {
            StudioSectionHeader(title = "Personal Access Token (repo + workflow)")
            StudioTextField(
                value = patInput,
                onValueChange = { patInput = it },
                placeholder = "Paste ghp_... or github_pat_...",
                leadingIcon = Icons.Rounded.Key,
                visualTransformation = PasswordVisualTransformation(),
            )
            StudioPillButton(
                text = if (uiState.isCheckingAuth) "Verifying token..." else "Connect GitHub",
                icon = Icons.Rounded.Login,
                enabled = !uiState.isCheckingAuth,
                onClick = { onSignInWithToken(patInput) },
                modifier = Modifier.fillMaxWidth(),
                outerMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (!uiState.authError.isNullOrBlank()) {
            StudioTonalBox(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Text(
                    text = uiState.authError,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
