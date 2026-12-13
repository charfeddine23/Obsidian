package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleAuthOutcome
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Composable
fun ObsidianAuthScreen(
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    allowAutoSignIn: Boolean = true,
    onSelectLanguage: (String) -> Unit,
    onAuthenticated: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val coroutineScope = rememberCoroutineScope()
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    var isSigningIn by remember { mutableStateOf(false) }
    var hasStartedManualSignIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Attempt silent Credential Manager auto sign-in for returning users (suppressed right after explicit sign-out)
    LaunchedEffect(activity, allowAutoSignIn) {
        if (allowAutoSignIn && activity != null && !isRobolectricRuntime() && !hasStartedManualSignIn) {
            when (val outcome = GoogleAuthManager.attemptAutoSignIn(activity, currentLang)) {
                is GoogleAuthOutcome.Success -> onAuthenticated(outcome.user)
                is GoogleAuthOutcome.Error -> if (!hasStartedManualSignIn) authError = outcome.message
                is GoogleAuthOutcome.Cancelled, GoogleAuthOutcome.NoSavedCredential -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("obsidian_auth_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Language Selector Capsule Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("ar" to "العربية", "fr" to "FR", "en" to "EN").forEach { (code, label) ->
                    val selected = currentLang == code
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) palette.ctaBackground else palette.cardBackground)
                            .border(
                                width = 1.dp,
                                color = if (selected) palette.ctaBackground else palette.cardBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onSelectLanguage(code) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("auth_lang_$code"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.ctaContent else palette.inkSecondary
                        )
                    }
                }
            }

            // Editorial Sage Emblem Medallion
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.sageHeroTop, palette.sageHeroBottom)
                        )
                    )
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = stringResource(R.string.app_name),
                    tint = palette.sagePillText,
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary
                )
                Text(
                    text = stringResource(R.string.auth_welcome_title),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.auth_welcome_subtitle),
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            }

            // Editorial Highlights Card
            EditorialSectionCard(
                palette = palette,
                cornerRadius = 24.dp,
                contentPadding = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AuthHighlightRow(
                        icon = Icons.Default.CloudSync,
                        text = stringResource(R.string.auth_cloud_sync_feature),
                        palette = palette,
                        iconTint = palette.sagePillText
                    )
                    AuthHighlightRow(
                        icon = Icons.Default.VerifiedUser,
                        text = stringResource(R.string.auth_privacy_feature),
                        palette = palette,
                        iconTint = palette.verifiedEmerald
                    )
                }
            }

            // Error Banner if any
            if (!authError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.crimsonAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.08f))
                        .border(1.dp, palette.crimsonAccent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                        .testTag("auth_error_banner")
                ) {
                    Text(
                        text = authError.orEmpty(),
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.crimsonAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Primary Google Sign-In Capsule CTA
            Button(
                onClick = {
                    if (isSigningIn) return@Button
                    if (activity == null) {
                        authError = "Activity context unavailable."
                        return@Button
                    }
                    hasStartedManualSignIn = true
                    authError = null
                    isSigningIn = true
                    coroutineScope.launch {
                        try {
                            when (val outcome = GoogleAuthManager.signInWithGoogle(activity, currentLang)) {
                                is GoogleAuthOutcome.Success -> {
                                    onAuthenticated(outcome.user)
                                }
                                is GoogleAuthOutcome.Cancelled -> {
                                    authError = GoogleAuthManager.cancelledBannerMessage(
                                        lang = currentLang,
                                        detail = outcome.detail
                                    )
                                }
                                is GoogleAuthOutcome.NoSavedCredential -> {
                                    authError = GoogleAuthManager.cancelledBannerMessage(
                                        lang = currentLang,
                                        detail = null
                                    )
                                }
                                is GoogleAuthOutcome.Error -> {
                                    authError = outcome.message
                                }
                            }
                        } finally {
                            isSigningIn = false
                        }
                    }
                },
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ctaBackground,
                    contentColor = palette.ctaContent,
                    disabledContainerColor = palette.ctaBackground.copy(alpha = 0.6f),
                    disabledContentColor = palette.ctaContent
                )
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.2.dp,
                        color = palette.ctaContent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.google_signing_in),
                        fontSize = 14.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    GoogleGLogoIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.google_sign_in_cta),
                        fontSize = 15.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.auth_footer_note),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted
                )
            }
        }
    }
}

@Composable
private fun AuthHighlightRow(
    icon: ImageVector,
    text: String,
    palette: EditorialProfilePalette,
    iconTint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.sagePillBg)
                .border(1.dp, palette.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            fontSize = 13.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            tint = palette.verifiedEmerald,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun GoogleGLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.18f
        val inset = stroke / 2f
        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width - inset, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
