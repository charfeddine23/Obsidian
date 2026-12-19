package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleAuthOutcome
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.CaveatHandwriting
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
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
    onToggleTheme: () -> Unit = {},
    onAuthenticated: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val coroutineScope = rememberCoroutineScope()
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var currentPageName by rememberSaveable { mutableStateOf(AuthPage.WELCOME.name) }
    var previousPageName by rememberSaveable { mutableStateOf(AuthPage.WELCOME.name) }
    val currentPage = remember(currentPageName) { AuthPage.valueOf(currentPageName) }
    val previousPage = remember(previousPageName) { AuthPage.valueOf(previousPageName) }

    var showResetPasswordSheet by rememberSaveable { mutableStateOf(false) }

    // Form inputs
    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var regFirstName by rememberSaveable { mutableStateOf("") }
    var regLastName by rememberSaveable { mutableStateOf("") }
    var regEmail by rememberSaveable { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var resetEmail by rememberSaveable { mutableStateOf("") }
    var guestUsername by rememberSaveable { mutableStateOf("") }

    // Auth status states
    var isSigningIn by remember { mutableStateOf(false) }
    var hasStartedManualSignIn by remember { mutableStateOf(false) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerTone by remember { mutableStateOf(AuthBannerTone.ERROR) }
    var resetNoticeMessage by remember { mutableStateOf<String?>(null) }
    var resetNoticeTone by remember { mutableStateOf(AuthBannerTone.INFO) }

    // Localized validation/notice messages
    val msgGoogleOnly = stringResource(R.string.auth_google_only_notice)
    val msgValidEmail = stringResource(R.string.auth_enter_valid_email)
    val msgFillFields = stringResource(R.string.auth_fill_required_fields)
    val msgPasswordsMismatch = stringResource(R.string.auth_passwords_mismatch)
    val msgEnterUsername = stringResource(R.string.auth_enter_username)

    fun clearBanner() {
        bannerMessage = null
    }

    fun navigateTo(target: AuthPage) {
        if (target == currentPage) return
        if (target == AuthPage.GUEST_MODE) {
            previousPageName = currentPage.name
        }
        clearBanner()
        currentPageName = target.name
    }

    fun navigateBack() {
        clearBanner()
        currentPageName = when (currentPage) {
            AuthPage.GUEST_MODE -> previousPage.name
            AuthPage.LOGIN, AuthPage.REGISTER -> AuthPage.WELCOME.name
            AuthPage.WELCOME -> AuthPage.WELCOME.name
        }
    }

    // Intercept system back button inside auth sub-pages / modal sheet
    BackHandler(enabled = showResetPasswordSheet || currentPage != AuthPage.WELCOME) {
        if (showResetPasswordSheet) {
            showResetPasswordSheet = false
            resetNoticeMessage = null
        } else {
            navigateBack()
        }
    }

    // Silent Credential Manager auto sign-in for returning users (suppressed right after sign-out)
    LaunchedEffect(activity, allowAutoSignIn) {
        if (allowAutoSignIn && activity != null && !isRobolectricRuntime() && !hasStartedManualSignIn) {
            when (val outcome = GoogleAuthManager.attemptAutoSignIn(activity, currentLang)) {
                is GoogleAuthOutcome.Success -> onAuthenticated(outcome.user)
                is GoogleAuthOutcome.Error -> if (!hasStartedManualSignIn) {
                    bannerTone = AuthBannerTone.ERROR
                    bannerMessage = outcome.message
                }
                is GoogleAuthOutcome.Cancelled, GoogleAuthOutcome.NoSavedCredential -> Unit
            }
        }
    }

    fun launchGoogleSignIn() {
        if (isSigningIn) return
        if (activity == null) {
            bannerTone = AuthBannerTone.ERROR
            bannerMessage = "Activity context unavailable."
            return
        }
        showResetPasswordSheet = false
        hasStartedManualSignIn = true
        bannerMessage = null
        isSigningIn = true
        coroutineScope.launch {
            try {
                when (val outcome = GoogleAuthManager.signInWithGoogle(activity, currentLang)) {
                    is GoogleAuthOutcome.Success -> onAuthenticated(outcome.user)
                    is GoogleAuthOutcome.Cancelled -> {
                        bannerTone = AuthBannerTone.ERROR
                        bannerMessage = GoogleAuthManager.cancelledBannerMessage(
                            lang = currentLang,
                            detail = outcome.detail
                        )
                    }
                    is GoogleAuthOutcome.NoSavedCredential -> {
                        bannerTone = AuthBannerTone.ERROR
                        bannerMessage = GoogleAuthManager.cancelledBannerMessage(
                            lang = currentLang,
                            detail = null
                        )
                    }
                    is GoogleAuthOutcome.Error -> {
                        bannerTone = AuthBannerTone.ERROR
                        bannerMessage = outcome.message
                    }
                }
            } finally {
                isSigningIn = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("obsidian_auth_screen")
    ) {
        // Full-screen dynamic animated background in Obsidian colors
        AuthDynamicAnimatedBackground(
            palette = palette,
            isDarkTheme = isDarkTheme
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Back (when on sub-page), Theme Toggle, Language Pill
            AuthTopBar(
                showBackButton = currentPage != AuthPage.WELCOME,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                palette = palette,
                onBack = ::navigateBack,
                onToggleTheme = onToggleTheme,
                onSelectLanguage = onSelectLanguage
            )

            // Main scrollable card container centered vertically
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Peeking glowing orb behind card edge (Login / Register / Guest)
                    AuthCardEdgeOrb(
                        page = currentPage,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.matchParentSize()
                    )

                    AuthGlassCard(
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxWidth(),
                        cornerContent = if (currentPage == AuthPage.WELCOME) {
                            {
                                WelcomeCornerCloudBlob(
                                    palette = palette,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier
                                        .size(width = 165.dp, height = 140.dp)
                                        .align(Alignment.TopStart)
                                )
                            }
                        } else null
                    ) {
                        AnimatedContent(
                            targetState = currentPage,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val dir = if (isRtl) -1 else 1
                                val offsetFactor = if (forward) dir else -dir
                                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) {
                                        (it * 0.14f * offsetFactor).toInt()
                                    } +
                                    scaleIn(tween(260), initialScale = 0.97f)) togetherWith
                                    (fadeOut(tween(170)) +
                                        slideOutHorizontally(tween(210)) {
                                            (-it * 0.10f * offsetFactor).toInt()
                                        })
                            },
                            label = "auth_page_transition"
                        ) { page ->
                            when (page) {
                                AuthPage.WELCOME -> WelcomeAuthContent(
                                    palette = palette,
                                    isDarkTheme = isDarkTheme,
                                    isSigningIn = isSigningIn,
                                    bannerMessage = bannerMessage,
                                    bannerTone = bannerTone,
                                    onRegisterClick = { navigateTo(AuthPage.REGISTER) },
                                    onHaveAccountClick = { navigateTo(AuthPage.LOGIN) },
                                    onGoogleClick = ::launchGoogleSignIn,
                                    onGuestClick = { navigateTo(AuthPage.GUEST_MODE) }
                                )

                                AuthPage.LOGIN -> LoginAuthContent(
                                    email = loginEmail,
                                    password = loginPassword,
                                    palette = palette,
                                    isDarkTheme = isDarkTheme,
                                    isSigningIn = isSigningIn,
                                    bannerMessage = bannerMessage,
                                    bannerTone = bannerTone,
                                    onEmailChange = { loginEmail = it; clearBanner() },
                                    onPasswordChange = { loginPassword = it; clearBanner() },
                                    onForgotPasswordClick = {
                                        resetEmail = loginEmail
                                        resetNoticeMessage = null
                                        showResetPasswordSheet = true
                                    },
                                    onRegisterClick = { navigateTo(AuthPage.REGISTER) },
                                    onSignInSubmit = {
                                        if (loginEmail.isBlank() || !loginEmail.contains("@")) {
                                            bannerTone = AuthBannerTone.ERROR
                                            bannerMessage = msgValidEmail
                                        } else if (loginPassword.isBlank()) {
                                            bannerTone = AuthBannerTone.ERROR
                                            bannerMessage = msgFillFields
                                        } else {
                                            bannerTone = AuthBannerTone.INFO
                                            bannerMessage = msgGoogleOnly
                                        }
                                    },
                                    onGoogleClick = ::launchGoogleSignIn,
                                    onGuestClick = { navigateTo(AuthPage.GUEST_MODE) }
                                )

                                AuthPage.REGISTER -> RegisterAuthContent(
                                    firstName = regFirstName,
                                    lastName = regLastName,
                                    email = regEmail,
                                    password = regPassword,
                                    confirmPassword = regConfirmPassword,
                                    palette = palette,
                                    isDarkTheme = isDarkTheme,
                                    bannerMessage = bannerMessage,
                                    bannerTone = bannerTone,
                                    onFirstNameChange = { regFirstName = it; clearBanner() },
                                    onLastNameChange = { regLastName = it; clearBanner() },
                                    onEmailChange = { regEmail = it; clearBanner() },
                                    onPasswordChange = { regPassword = it; clearBanner() },
                                    onConfirmPasswordChange = { regConfirmPassword = it; clearBanner() },
                                    onLoginClick = { navigateTo(AuthPage.LOGIN) },
                                    onGoogleClick = ::launchGoogleSignIn,
                                    onRegisterSubmit = {
                                        when {
                                            regFirstName.isBlank() || regEmail.isBlank() || regPassword.isBlank() -> {
                                                bannerTone = AuthBannerTone.ERROR
                                                bannerMessage = msgFillFields
                                            }
                                            !regEmail.contains("@") -> {
                                                bannerTone = AuthBannerTone.ERROR
                                                bannerMessage = msgValidEmail
                                            }
                                            regPassword != regConfirmPassword -> {
                                                bannerTone = AuthBannerTone.ERROR
                                                bannerMessage = msgPasswordsMismatch
                                            }
                                            else -> {
                                                bannerTone = AuthBannerTone.INFO
                                                bannerMessage = msgGoogleOnly
                                            }
                                        }
                                    }
                                )

                                AuthPage.GUEST_MODE -> GuestModeAuthContent(
                                    username = guestUsername,
                                    palette = palette,
                                    isDarkTheme = isDarkTheme,
                                    bannerMessage = bannerMessage,
                                    bannerTone = bannerTone,
                                    onUsernameChange = { guestUsername = it; clearBanner() },
                                    onBackClick = ::navigateBack,
                                    onGoogleClick = ::launchGoogleSignIn,
                                    onConfirmSubmit = {
                                        if (guestUsername.trim().isEmpty()) {
                                            bannerTone = AuthBannerTone.ERROR
                                            bannerMessage = msgEnterUsername
                                        } else {
                                            bannerTone = AuthBannerTone.INFO
                                            bannerMessage = msgGoogleOnly
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reset Password bottom sheet modal matching screenshot #1
        ResetPasswordSheetOverlay(
            visible = showResetPasswordSheet,
            email = resetEmail,
            noticeMessage = resetNoticeMessage,
            noticeTone = resetNoticeTone,
            palette = palette,
            isDarkTheme = isDarkTheme,
            onEmailChange = {
                resetEmail = it
                resetNoticeMessage = null
            },
            onDismiss = {
                showResetPasswordSheet = false
                resetNoticeMessage = null
            },
            onSubmit = {
                if (resetEmail.isBlank() || !resetEmail.contains("@")) {
                    resetNoticeTone = AuthBannerTone.ERROR
                    resetNoticeMessage = msgValidEmail
                } else {
                    resetNoticeTone = AuthBannerTone.INFO
                    resetNoticeMessage = msgGoogleOnly
                }
            },
            onContinueWithGoogle = ::launchGoogleSignIn
        )
    }
}

