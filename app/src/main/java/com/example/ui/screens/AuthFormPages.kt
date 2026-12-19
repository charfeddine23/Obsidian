package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CaveatHandwriting
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun AuthScriptBrandTitle(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    fontSizeSp: Float = 38f,
    suffix: String = ""
) {
    val accent = authAccentColor(palette, isDarkTheme)
    Text(
        text = stringResource(R.string.app_name) + suffix,
        style = TextStyle(
            fontFamily = CaveatHandwriting,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            shadow = Shadow(
                color = accent.copy(alpha = if (isDarkTheme) 0.48f else 0.20f),
                offset = Offset(0f, 0f),
                blurRadius = if (isDarkTheme) 22f else 8f
            )
        ),
        maxLines = 1
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WelcomeAuthContent(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    isSigningIn: Boolean,
    bannerMessage: String?,
    bannerTone: AuthBannerTone,
    onRegisterClick: () -> Unit,
    onHaveAccountClick: () -> Unit,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("auth_welcome_page"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(68.dp))

        Text(
            text = stringResource(R.string.auth_welcome_heading),
            fontSize = 30.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Normal,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.auth_welcome_to_prefix),
                fontSize = 28.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Normal,
                color = palette.inkPrimary
            )
            AuthScriptBrandTitle(
                palette = palette,
                isDarkTheme = isDarkTheme,
                fontSizeSp = 40f,
                suffix = " !"
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AuthFeatureChip(
                icon = Icons.Rounded.AutoAwesome,
                label = stringResource(R.string.auth_chip_cloud),
                palette = palette,
                isDarkTheme = isDarkTheme
            )
            AuthFeatureChip(
                icon = Icons.Rounded.Radar,
                label = stringResource(R.string.auth_chip_radar),
                palette = palette,
                isDarkTheme = isDarkTheme
            )
            AuthFeatureChip(
                icon = Icons.Rounded.Lock,
                label = stringResource(R.string.auth_chip_vault),
                palette = palette,
                isDarkTheme = isDarkTheme
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        AuthGlowPillButton(
            text = stringResource(R.string.auth_register_now_cta),
            onClick = onRegisterClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            height = 54.dp,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .widthIn(min = 210.dp),
            testTag = "auth_welcome_register_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        AuthGlowPillButton(
            text = stringResource(R.string.auth_have_account_cta),
            onClick = onHaveAccountClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            height = 54.dp,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .widthIn(min = 210.dp),
            testTag = "auth_welcome_login_button"
        )

        if (!bannerMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            AuthInlineBanner(
                message = bannerMessage,
                tone = bannerTone,
                palette = palette,
                isDarkTheme = isDarkTheme
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        AuthOutlinedPillButton(
            text = if (isSigningIn) {
                stringResource(R.string.google_signing_in)
            } else {
                stringResource(R.string.google_sign_in_cta)
            },
            onClick = onGoogleClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            isLoading = isSigningIn,
            leadingContent = { GoogleGLogoIcon(modifier = Modifier.size(20.dp)) },
            testTag = "google_sign_in_button"
        )

        Spacer(modifier = Modifier.height(12.dp))

        AuthOutlinedPillButton(
            text = stringResource(R.string.auth_guest_mode_cta),
            onClick = onGuestClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            accentBorder = true,
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = authAccentColor(palette, isDarkTheme),
                    modifier = Modifier.size(20.dp)
                )
            },
            testTag = "auth_welcome_guest_button"
        )
    }
}

@Composable
internal fun LoginAuthContent(
    email: String,
    password: String,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    isSigningIn: Boolean,
    bannerMessage: String?,
    bannerTone: AuthBannerTone,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onSignInSubmit: () -> Unit,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit
) {
    val accent = authAccentColor(palette, isDarkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("auth_login_page")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AuthScriptBrandTitle(
                palette = palette,
                isDarkTheme = isDarkTheme,
                fontSizeSp = 38f
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.auth_login_title),
            fontSize = 27.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.auth_login_subtitle),
            fontSize = 14.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        AuthPillTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.auth_email_hint),
            leadingIcon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_login_email_input"
        )

        Spacer(modifier = Modifier.height(14.dp))

        AuthPillTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.auth_password_hint),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = onSignInSubmit,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_login_password_input"
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = stringResource(R.string.auth_forgot_password),
                fontSize = 13.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Medium,
                color = palette.inkSecondary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable { onForgotPasswordClick() }
                    .padding(horizontal = 8.dp, vertical = 12.dp)
                    .testTag("auth_forgot_password_button")
            )
        }

        if (!bannerMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            AuthInlineBanner(
                message = bannerMessage,
                tone = bannerTone,
                palette = palette,
                isDarkTheme = isDarkTheme,
                actionLabel = if (bannerTone == AuthBannerTone.INFO) {
                    stringResource(R.string.google_sign_in_cta)
                } else null,
                onActionClick = if (bannerTone == AuthBannerTone.INFO) onGoogleClick else null
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onRegisterClick() }
                    .padding(horizontal = 10.dp)
                    .testTag("auth_login_to_register_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.auth_register_title),
                    fontSize = 15.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }

            AuthGlowPillButton(
                text = stringResource(R.string.auth_sign_in_btn),
                onClick = onSignInSubmit,
                palette = palette,
                isDarkTheme = isDarkTheme,
                height = 50.dp,
                horizontalPadding = 32.dp,
                testTag = "auth_login_submit_button"
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        AuthOutlinedPillButton(
            text = if (isSigningIn) {
                stringResource(R.string.google_signing_in)
            } else {
                stringResource(R.string.google_sign_in_cta)
            },
            onClick = onGoogleClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            isLoading = isSigningIn,
            leadingContent = { GoogleGLogoIcon(modifier = Modifier.size(20.dp)) },
            testTag = "google_sign_in_button"
        )

        Spacer(modifier = Modifier.height(12.dp))

        AuthOutlinedPillButton(
            text = stringResource(R.string.auth_guest_mode_cta),
            onClick = onGuestClick,
            palette = palette,
            isDarkTheme = isDarkTheme,
            accentBorder = true,
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            },
            testTag = "auth_login_guest_button"
        )
    }
}

@Composable
internal fun RegisterAuthContent(
    firstName: String,
    lastName: String,
    email: String,
    password: String,
    confirmPassword: String,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    bannerMessage: String?,
    bannerTone: AuthBannerTone,
    onFirstNameChange: (String) -> Unit,
    onLastNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onGoogleClick: () -> Unit,
    onRegisterSubmit: () -> Unit
) {
    val accent = authAccentColor(palette, isDarkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("auth_register_page")
    ) {
        Text(
            text = stringResource(R.string.auth_register_title),
            fontSize = 27.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )

        Spacer(modifier = Modifier.height(22.dp))

        AuthPillTextField(
            value = firstName,
            onValueChange = onFirstNameChange,
            placeholder = stringResource(R.string.auth_first_name_hint),
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_register_first_name_input"
        )
        Spacer(modifier = Modifier.height(13.dp))

        AuthPillTextField(
            value = lastName,
            onValueChange = onLastNameChange,
            placeholder = stringResource(R.string.auth_last_name_hint),
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_register_last_name_input"
        )
        Spacer(modifier = Modifier.height(13.dp))

        AuthPillTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.auth_email_short_hint),
            keyboardType = KeyboardType.Email,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_register_email_input"
        )
        Spacer(modifier = Modifier.height(13.dp))

        AuthPillTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.auth_password_hint),
            isPassword = true,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_register_password_input"
        )
        Spacer(modifier = Modifier.height(13.dp))

        AuthPillTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = stringResource(R.string.auth_confirm_password_hint),
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = onRegisterSubmit,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_register_confirm_password_input"
        )

        if (!bannerMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthInlineBanner(
                message = bannerMessage,
                tone = bannerTone,
                palette = palette,
                isDarkTheme = isDarkTheme,
                actionLabel = if (bannerTone == AuthBannerTone.INFO) {
                    stringResource(R.string.google_sign_in_cta)
                } else null,
                onActionClick = if (bannerTone == AuthBannerTone.INFO) onGoogleClick else null
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onLoginClick() }
                    .padding(horizontal = 10.dp)
                    .testTag("auth_register_to_login_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.auth_login_title),
                    fontSize = 15.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }

            AuthGlowPillButton(
                text = stringResource(R.string.auth_register_title),
                onClick = onRegisterSubmit,
                palette = palette,
                isDarkTheme = isDarkTheme,
                height = 50.dp,
                horizontalPadding = 32.dp,
                testTag = "auth_register_submit_button"
            )
        }
    }
}

@Composable
internal fun GuestModeAuthContent(
    username: String,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    bannerMessage: String?,
    bannerTone: AuthBannerTone,
    onUsernameChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onGoogleClick: () -> Unit,
    onConfirmSubmit: () -> Unit
) {
    val accent = authAccentColor(palette, isDarkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("auth_guest_page")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AuthScriptBrandTitle(
                palette = palette,
                isDarkTheme = isDarkTheme,
                fontSizeSp = 38f
            )

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                    .border(1.2.dp, accent.copy(alpha = 0.50f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.auth_guest_mode_cta),
            fontSize = 27.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.auth_guest_subtitle),
            fontSize = 14.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        AuthPillTextField(
            value = username,
            onValueChange = onUsernameChange,
            placeholder = stringResource(R.string.auth_username_hint),
            leadingIcon = Icons.Outlined.Person,
            imeAction = ImeAction.Done,
            onImeAction = onConfirmSubmit,
            palette = palette,
            isDarkTheme = isDarkTheme,
            testTag = "auth_guest_username_input"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = if (isDarkTheme) 0.10f else 0.06f))
                .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.auth_guest_info_notice),
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary
            )
        }

        if (!bannerMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthInlineBanner(
                message = bannerMessage,
                tone = bannerTone,
                palette = palette,
                isDarkTheme = isDarkTheme,
                actionLabel = if (bannerTone == AuthBannerTone.INFO) {
                    stringResource(R.string.google_sign_in_cta)
                } else null,
                onActionClick = if (bannerTone == AuthBannerTone.INFO) onGoogleClick else null
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onBackClick() }
                    .padding(horizontal = 10.dp)
                    .testTag("auth_guest_back_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.auth_back_btn),
                    fontSize = 15.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }

            AuthGlowPillButton(
                text = stringResource(R.string.auth_confirm_enter_btn),
                onClick = onConfirmSubmit,
                palette = palette,
                isDarkTheme = isDarkTheme,
                height = 50.dp,
                horizontalPadding = 24.dp,
                testTag = "auth_guest_confirm_button"
            )
        }
    }
}
