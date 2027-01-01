package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.CosmicDarkSheet

/**
 * Floating translucent rounded card matching the Fluffy screenshots, styled in Obsidian glass.
 */
@Composable
internal fun AuthGlassCard(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    cornerContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(30.dp)
    val accent = authAccentColor(palette, isDarkTheme)
    val fillBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xEB0D1318),
                Color(0xE60B1015),
                Color(0xEA0C1217)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF6FFFFFF),
                Color(0xF0F9FCFC)
            )
        )
    }
    val rimBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.16f),
            0.35f to palette.cardBorder.copy(alpha = 0.9f),
            1f to Color.White.copy(alpha = 0.06f)
        )
    } else {
        Brush.verticalGradient(
            0f to Color.White,
            0.5f to palette.cardBorder,
            1f to palette.cardBorder.copy(alpha = 0.85f)
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDarkTheme) 22.dp else 18.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                spotColor = accent.copy(alpha = if (isDarkTheme) 0.22f else 0.12f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, rimBrush, shape)
    ) {
        cornerContent?.invoke()
        content()
    }
}

@Composable
internal fun AuthFeatureChip(
    icon: ImageVector,
    label: String,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = authAccentColor(palette, isDarkTheme)
    val bg = if (isDarkTheme) accent.copy(alpha = 0.10f) else accent.copy(alpha = 0.08f)
    val border = accent.copy(alpha = if (isDarkTheme) 0.34f else 0.28f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AuthGlowPillButton(
    text: String,
    onClick: () -> Unit,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = 52.dp,
    horizontalPadding: Dp = 26.dp,
    testTag: String? = null
) {
    val accent = authAccentColor(palette, isDarkTheme)
    val contentColor = authAccentContent(isDarkTheme)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
        label = "glow_btn_scale"
    )
    val shape = RoundedCornerShape(50)

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = contentColor,
            disabledContainerColor = accent.copy(alpha = 0.42f),
            disabledContentColor = contentColor.copy(alpha = 0.7f)
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 0.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) 16.dp else 0.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.50f),
                spotColor = accent.copy(alpha = 0.65f)
            )
            .heightIn(min = height)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 15.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AuthOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentBorder: Boolean = false,
    leadingContent: @Composable (() -> Unit)? = null,
    testTag: String? = null
) {
    val accent = authAccentColor(palette, isDarkTheme)
    val borderColor = when {
        accentBorder -> accent.copy(alpha = if (isDarkTheme) 0.45f else 0.36f)
        isDarkTheme -> Color.White.copy(alpha = 0.14f)
        else -> palette.cardBorder
    }
    val containerColor = when {
        accentBorder -> accent.copy(alpha = if (isDarkTheme) 0.08f else 0.05f)
        isDarkTheme -> Color(0xCC121920)
        else -> Color(0xF5FFFFFF)
    }
    val textColor = if (accentBorder) accent else palette.inkPrimary

    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = textColor,
            disabledContainerColor = containerColor.copy(alpha = 0.55f),
            disabledContentColor = textColor.copy(alpha = 0.55f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = textColor
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (leadingContent != null) {
            leadingContent()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AuthPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    testTag: String? = null
) {
    val accent = authAccentColor(palette, isDarkTheme)
    var passwordVisible by remember { mutableStateOf(false) }

    val containerColor = if (isDarkTheme) Color(0xCC131B22) else Color(0xFFF3F7F7)
    val unfocusedBorder = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFD5E0E0)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                fontFamily = PlusJakartaSans,
                fontSize = 14.sp,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = if (leadingIcon != null) {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null,
        trailingIcon = if (isPassword) {
            {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.testTag("${testTag ?: "password"}_toggle_visibility")
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(R.string.auth_toggle_password_visibility),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onSend = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() }
        ),
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.inkPrimary,
            unfocusedTextColor = palette.inkPrimary,
            cursorColor = accent,
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedBorderColor = accent,
            unfocusedBorderColor = unfocusedBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}

@Composable
internal fun AuthInlineBanner(
    message: String?,
    tone: AuthBannerTone,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    testTag: String = "auth_error_banner"
) {
    if (message.isNullOrBlank()) return
    val accent = if (tone == AuthBannerTone.ERROR) palette.crimsonAccent else authAccentColor(palette, isDarkTheme)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = if (isDarkTheme) 0.13f else 0.08f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (tone == AuthBannerTone.ERROR) Icons.Rounded.ErrorOutline else Icons.Rounded.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = message,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Medium,
                color = if (tone == AuthBannerTone.ERROR) accent else palette.inkPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = authAccentColor(palette, isDarkTheme),
                modifier = Modifier
                    .align(Alignment.End)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable { onActionClick() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Reset Password bottom sheet matching Fluffy screenshot #1 with Obsidian palette.
 */
@Composable
internal fun ResetPasswordSheetOverlay(
    visible: Boolean,
    email: String,
    noticeMessage: String?,
    noticeTone: AuthBannerTone,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    onEmailChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onContinueWithGoogle: () -> Unit
) {
    val accent = authAccentColor(palette, isDarkTheme)
    val sheetBg = if (isDarkTheme) CosmicDarkSheet else Color.White
    val sheetBorder = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else palette.cardBorder

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkTheme) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("reset_password_scrim"),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it },
                        exit = slideOutVertically(tween(200)) { it }
                    )
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(sheetBg)
                    .border(
                        width = 1.dp,
                        color = sheetBorder,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
                    .testTag("reset_password_sheet"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.auth_reset_password_title),
                        fontSize = 20.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                }

                Text(
                    text = stringResource(R.string.auth_reset_password_desc),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )

                AuthPillTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = stringResource(R.string.auth_email_short_hint),
                    leadingIcon = Icons.Outlined.Email,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Send,
                    onImeAction = onSubmit,
                    palette = palette,
                    isDarkTheme = isDarkTheme,
                    testTag = "reset_email_input"
                )

                if (!noticeMessage.isNullOrBlank()) {
                    AuthInlineBanner(
                        message = noticeMessage,
                        tone = noticeTone,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        actionLabel = if (noticeTone == AuthBannerTone.INFO) {
                            stringResource(R.string.google_sign_in_cta)
                        } else null,
                        onActionClick = if (noticeTone == AuthBannerTone.INFO) {
                            onContinueWithGoogle
                        } else null,
                        testTag = "reset_password_notice"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.auth_cancel_btn),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    AuthGlowPillButton(
                        text = stringResource(R.string.auth_send_link_btn),
                        onClick = onSubmit,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        height = 48.dp,
                        horizontalPadding = 24.dp,
                        testTag = "reset_send_link_button"
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleGLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.18f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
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
