package com.example.ui.components

import android.view.SoundEffectConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.BiometricAvailability
import com.example.util.FingerprintAuthHelper
import com.example.util.HapticHelper
import com.example.util.rememberFragmentActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer

private enum class BiometricUiStatus {
    IDLE,
    SUCCESS,
    ERROR
}

/**
 * Fullscreen Fingerprint / Biometric Lock Screen styled in the Editorial Studio aesthetic.
 * Automatically triggers system BiometricPrompt upon entry and supports manual retry.
 */
@Composable
fun FullscreenFingerprintUnlockScreen(
    onUnlockSuccess: () -> Unit,
    isHapticEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = LocalAppDarkTheme.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    var uiStatus by remember { mutableStateOf(BiometricUiStatus.IDLE) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var availability by remember(context, hostActivity) {
        mutableStateOf(FingerprintAuthHelper.checkAvailability(hostActivity ?: context))
    }

    val promptTitle = stringResource(R.string.fingerprint_prompt_title)
    val promptSubtitle = stringResource(R.string.fingerprint_prompt_subtitle)
    val cancelLabel = stringResource(R.string.cancel)
    val authFailedMsg = stringResource(R.string.fingerprint_auth_failed)
    val notEnrolledMsg = stringResource(R.string.fingerprint_not_enrolled)
    val unavailableMsg = stringResource(R.string.fingerprint_unavailable)

    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var hasAutoPrompted by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context, hostActivity) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (event == Lifecycle.Event.ON_RESUME) {
                availability = FingerprintAuthHelper.checkAvailability(hostActivity ?: context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun launchBiometricPrompt() {
        val checkContext = hostActivity ?: context
        val currentAvailability = FingerprintAuthHelper.checkAvailability(checkContext)
        availability = currentAvailability
        if (currentAvailability == BiometricAvailability.NONE_ENROLLED) {
            uiStatus = BiometricUiStatus.ERROR
            statusMessage = notEnrolledMsg
            return
        }
        if (hostActivity == null) {
            uiStatus = BiometricUiStatus.ERROR
            statusMessage = unavailableMsg
            return
        }
        uiStatus = BiometricUiStatus.IDLE
        statusMessage = null
        FingerprintAuthHelper.showFingerprintPrompt(
            activity = hostActivity,
            title = promptTitle,
            subtitle = promptSubtitle,
            cancelButtonText = cancelLabel,
            onSuccess = {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                uiStatus = BiometricUiStatus.SUCCESS
                statusMessage = null
                scope.launch {
                    delay(220)
                    onUnlockSuccess()
                }
            },
            onError = { errMsg ->
                uiStatus = BiometricUiStatus.ERROR
                statusMessage = errMsg.ifBlank { authFailedMsg }
            },
            onCancel = {
                uiStatus = BiometricUiStatus.IDLE
                statusMessage = null
            }
        )
    }

    LaunchedEffect(isLifecycleStarted, availability) {
        if (!isLifecycleStarted) return@LaunchedEffect
        if (availability == BiometricAvailability.AVAILABLE && !hasAutoPrompted) {
            hasAutoPrompted = true
            delay(120)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                launchBiometricPrompt()
            }
        } else if (availability == BiometricAvailability.NONE_ENROLLED) {
            statusMessage = notEnrolledMsg
        } else if (availability == BiometricAvailability.UNAVAILABLE) {
            statusMessage = unavailableMsg
        }
    }

    val activeAccent = when (uiStatus) {
        BiometricUiStatus.SUCCESS -> palette.verifiedEmerald
        BiometricUiStatus.ERROR -> palette.crimsonAccent
        BiometricUiStatus.IDLE -> palette.inkPrimary
    }

    val infiniteTransition = rememberInfiniteTransition(label = "fp_pulse")
    val ringScaleState = infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fp_ring_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(24.dp)
            .testTag("fingerprint_unlock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top Lock Badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.app_name),
                fontSize = 30.sp,
                fontFamily = PlayfairDisplay,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = statusMessage ?: stringResource(R.string.fingerprint_unlock_prompt),
                fontSize = if (statusMessage != null) 14.sp else 16.sp,
                fontFamily = if (statusMessage != null) PlusJakartaSans else PlayfairDisplay,
                fontStyle = if (statusMessage != null) FontStyle.Normal else FontStyle.Italic,
                color = if (statusMessage != null) palette.crimsonAccent else palette.inkSecondary,
                textAlign = TextAlign.Center,
                fontWeight = if (statusMessage != null) FontWeight.SemiBold else FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(34.dp))

            // Interactive Concentric Editorial Scanner Orb
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        launchBiometricPrompt()
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = ringScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                    if (size.minDimension >= 12f && outerRadius > 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.sageHeroTop.copy(alpha = 0.55f),
                                    palette.sageHeroBottom.copy(alpha = 0.2f),
                                    Color.Transparent
                                ),
                                radius = outerRadius
                            ),
                            radius = outerRadius
                        )
                        val midRadius = (outerRadius - 6.dp.toPx()).coerceAtLeast(1f)
                        drawCircle(
                            color = activeAccent.copy(alpha = 0.16f),
                            radius = midRadius,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = activeAccent.copy(alpha = 0.34f),
                            radius = (outerRadius * 0.78f).coerceAtLeast(1f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(98.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x14000000),
                            spotColor = Color(0x18000000)
                        )
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(
                            width = if (uiStatus == BiometricUiStatus.IDLE) 1.4.dp else 2.dp,
                            color = if (uiStatus == BiometricUiStatus.IDLE) palette.cardBorder else activeAccent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (uiStatus == BiometricUiStatus.SUCCESS) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.Fingerprint
                        },
                        contentDescription = stringResource(R.string.fingerprint_unlock_btn),
                        tint = activeAccent,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    launchBiometricPrompt()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ctaBackground,
                    contentColor = palette.ctaContent
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .height(52.dp)
                    .testTag("fingerprint_unlock_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.fingerprint_unlock_btn),
                    fontSize = 15.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold
                )
            }

            if (availability == BiometricAvailability.NONE_ENROLLED) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { FingerprintAuthHelper.openSecuritySettings(context) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.softSurface,
                        contentColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .testTag("fingerprint_open_settings_btn")
                ) {
                    Text(
                        text = stringResource(R.string.fingerprint_open_settings),
                        fontSize = 13.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkPrimary
                    )
                }
            } else if (availability == BiometricAvailability.UNAVAILABLE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onUnlockSuccess()
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.softSurface,
                        contentColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .testTag("fingerprint_unavailable_bypass_btn")
                ) {
                    Text(
                        text = stringResource(R.string.fingerprint_unavailable_continue),
                        fontSize = 13.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.fingerprint_lock_desc),
                fontSize = 11.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
