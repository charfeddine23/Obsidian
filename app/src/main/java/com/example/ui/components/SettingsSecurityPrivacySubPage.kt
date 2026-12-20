package com.example.ui.components

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.BiometricAvailability
import com.example.util.CallNotificationHelper
import com.example.util.FingerprintAuthHelper
import com.example.util.rememberFragmentActivity

@Composable
internal fun SettingsCallDetectionSubPage(
    palette: SettingsPalette,
    customGlassEnabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionsToRequest = rememberCallPermissionsList()
    var callPermissionsGranted by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                callPermissionsGranted = permissionsToRequest.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        callPermissionsGranted = results.values.all { it }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneInTalk,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.call_detection_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.call_detection_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            if (callPermissionsGranted) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.call_permissions_active),
                        color = palette.activeTurquoise,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!callPermissionsGranted) {
                GlassButton(
                    onClick = {
                        callPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("grant_call_permissions_btn"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryActionTeal,
                        contentColor = palette.primaryActionContent
                    )
                ) {
                    Text(
                        text = stringResource(R.string.call_permissions_grant),
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryActionContent
                    )
                }
            }

            GlassOutlinedButton(
                onClick = {
                    CallNotificationHelper.showTestNotification(context)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("test_call_alert_btn"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Text(
                    text = stringResource(R.string.test_call_alert),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.titleColor
                )
            }
        }
    }
}

@Composable
internal fun SettingsSecurityPrivacySubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onDismiss: () -> Unit,
    onLockAppNow: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isFingerprintLockEnabled by viewModel.isFingerprintLockEnabled
    val isScreenshotBlockingEnabled by viewModel.isScreenshotBlockingEnabled
    val promptTitleStr = stringResource(R.string.fingerprint_prompt_title)
    val setupSubtitleStr = stringResource(R.string.fingerprint_setup_subtitle)
    val cancelLabelStr = stringResource(R.string.cancel)
    val notEnrolledMsgStr = stringResource(R.string.fingerprint_not_enrolled)
    val unavailableMsgStr = stringResource(R.string.fingerprint_unavailable)

    var biometricAvailability by remember(context, hostActivity) {
        mutableStateOf(FingerprintAuthHelper.checkAvailability(hostActivity ?: context))
    }
    DisposableEffect(lifecycleOwner, context, hostActivity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = FingerprintAuthHelper.checkAvailability(hostActivity ?: context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. Fingerprint Authentication Section
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.fingerprint_lock),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.fingerprint_lock_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isFingerprintLockEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setFingerprintLockEnabled(false)
                    } else {
                        val checkContext = hostActivity ?: context
                        val latestAvailability = FingerprintAuthHelper.checkAvailability(checkContext)
                        biometricAvailability = latestAvailability
                        when (latestAvailability) {
                            BiometricAvailability.AVAILABLE -> {
                                if (hostActivity != null) {
                                    FingerprintAuthHelper.showFingerprintPrompt(
                                        activity = hostActivity,
                                        title = promptTitleStr,
                                        subtitle = setupSubtitleStr,
                                        cancelButtonText = cancelLabelStr,
                                        onSuccess = {
                                            viewModel.setFingerprintLockEnabled(true)
                                        },
                                        onError = { err ->
                                            if (err.isNotBlank()) {
                                                viewModel.notifyMessage(err)
                                            }
                                        },
                                        onCancel = {
                                            // User dismissed prompt; keep fingerprint lock off cleanly
                                        }
                                    )
                                } else {
                                    viewModel.notifyMessage(unavailableMsgStr)
                                }
                            }
                            BiometricAvailability.NONE_ENROLLED -> {
                                viewModel.notifyMessage(notEnrolledMsgStr)
                            }
                            BiometricAvailability.UNAVAILABLE -> {
                                viewModel.notifyMessage(unavailableMsgStr)
                            }
                        }
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("fingerprint_lock_switch")
            )
        }

        if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassOutlinedButton(
                onClick = { FingerprintAuthHelper.openSecuritySettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fingerprint_settings_enroll_btn"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = palette.titleColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.fingerprint_open_settings),
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor
                )
            }
        }

        if (isFingerprintLockEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassButton(
                onClick = {
                    onDismiss()
                    onLockAppNow()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("lock_app_now_btn"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sensitiveRed,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.lock_now),
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    // 2. Non-Screenshot Protection Setting
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.screenshot_protection_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.screenshot_protection_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isScreenshotBlockingEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setScreenshotBlockingEnabled(enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("screenshot_blocking_switch")
            )
        }
    }
}
