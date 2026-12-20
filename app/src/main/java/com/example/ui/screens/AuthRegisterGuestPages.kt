package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans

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
