package com.tide.app.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PillShape
import com.tide.app.core.designsystem.PixelCardShape
import com.tide.app.core.designsystem.PixelDialog
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.designsystem.pixelHardShadow
import androidx.compose.foundation.border
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun signInWithGoogle(activityContext: Context) {
        _errorMessage.value = null
        viewModelScope.launch {
            authRepository.signInWithGoogle(activityContext)
                .onFailure { _errorMessage.value = it.message ?: "Sign-in failed. Please try again." }
        }
    }

    fun updateDisplayName(name: String, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            authRepository.updateDisplayName(name)
                .onSuccess { onMessage("Profile updated.") }
                .onFailure { onMessage("Saved locally. Will sync when online.") }
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onDone()
        }
    }

    fun deleteAccount(onMessage: (String) -> Unit) {
        viewModelScope.launch {
            authRepository.deleteAccount()
                .onSuccess { onMessage("Cloud account deleted. Local data remains on this device.") }
                .onFailure { onMessage(it.message ?: "Could not delete account.") }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.topBarHeight)
                .padding(horizontal = TideSpacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TideBackIcon(onClick = onBack)
            Text(
                text = "Account",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(start = TideSpacing.s8),
            )
        }
        HorizontalDivider(color = colors.hairline)

        when (val state = authState) {
            is AuthState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
                }
            }

            is AuthState.SignedOut -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = TideSpacing.s32, vertical = TideSpacing.s32),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GoogleContinuePill(
                        onClick = { viewModel.signInWithGoogle(context.findActivityOrSelf()) },
                    )
                    Spacer(modifier = Modifier.height(TideSpacing.s16))
                    Text(
                        text = "Your data stays on this device unless you choose to sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(TideSpacing.s16))
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                            textAlign = TextAlign.Center,
                        )
                        TideTextAction("Retry", onClick = { viewModel.signInWithGoogle(context.findActivityOrSelf()) })
                    }
                }
            }

            is AuthState.SignedIn -> {
                val user = state.user
                var editingName by remember(user.displayName) { mutableStateOf(user.displayName) }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Notched square pixel avatar frame (Google photo or monogram)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = TideSpacing.s24),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (!user.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = user.avatarUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(88.dp)
                                    .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                                    .clip(PixelCardShape)
                                    .background(colors.surface)
                                    .border(TideSpacing.borderWidth, colors.ink, PixelCardShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                                    .clip(PixelCardShape)
                                    .background(colors.surface)
                                    .border(TideSpacing.borderWidth, colors.ink, PixelCardShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = user.displayName.firstOrNull()?.uppercase() ?: "T",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = colors.ink,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.hairline)

                    // Editable display name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TideSpacing.minRowHeight)
                            .background(colors.surface)
                            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                    ) {
                        Text("Display name", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        BasicTextField(
                            value = editingName,
                            onValueChange = { editingName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.weight(1f),
                        )
                        if (editingName.trim() != user.displayName && editingName.isNotBlank()) {
                            TideTextAction("Save", onClick = {
                                viewModel.updateDisplayName(editingName, onShowMessage)
                            })
                        }
                    }
                    HorizontalDivider(color = colors.hairline)

                    ProfileInfoRow("Email", user.email)
                    HorizontalDivider(color = colors.hairline)
                    ProfileInfoRow("Sign-in method", user.provider)
                    HorizontalDivider(color = colors.hairline)

                    Spacer(modifier = Modifier.height(TideSpacing.s24))
                    HorizontalDivider(color = colors.hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TideSpacing.minRowHeight)
                            .background(colors.surface)
                            .clickable {
                                viewModel.signOut {
                                    onShowMessage("Signed out. All local data stays on this device.")
                                }
                            }
                            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Sign out", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    }
                    HorizontalDivider(color = colors.hairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TideSpacing.minRowHeight)
                            .background(colors.surface)
                            .clickable { showDeleteConfirm = true }
                            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Delete account",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.danger,
                        )
                    }
                    HorizontalDivider(color = colors.hairline)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        PixelDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Delete account?",
            body = {
                Text(
                    "Your cloud profile and sign-in account will be permanently deleted. All reminders and notes stored locally on this device will stay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
            },
            actions = {
                TideSecondaryButton(
                    text = "Cancel",
                    onClick = { showDeleteConfirm = false },
                )
                TidePrimaryButton(
                    text = "Delete",
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount(onShowMessage)
                    },
                )
            },
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TideSpacing.minRowHeight)
            .background(colors.surface)
            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
    }
}

/**
 * Standard white pill "Continue with Google" button per Google branding guidelines.
 */
@Composable
private fun GoogleContinuePill(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(PillShape)
            .clickable(onClick = onClick),
        shape = PillShape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFDADCE0)),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            GoogleGMark(modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Continue with Google",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFF1F1F1F),
            )
        }
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.19f
        drawArc(Color(0xFF4285F4), -45f, 90f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawArc(Color(0xFF34A853), 45f, 100f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawArc(Color(0xFFFBBC05), 145f, 80f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawArc(Color(0xFFEA4335), 225f, 90f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawLine(
            Color(0xFF4285F4),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.5f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = stroke,
        )
    }
}

private tailrec fun Context.findActivityOrSelf(): Context = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrSelf()
    else -> this
}
