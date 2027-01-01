package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Drop-in Material 3 [Button] wrapper aligned with the Striker Dossier Editorial Studio identity.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        disabledElevation = 0.dp
    ),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(LocalAppDarkTheme.current)
    val resolvedColors = colors ?: ButtonDefaults.buttonColors(
        containerColor = palette.ctaBackground,
        contentColor = palette.ctaContent,
        disabledContainerColor = palette.ctaBackground.copy(alpha = 0.42f),
        disabledContentColor = palette.ctaContent.copy(alpha = 0.65f)
    )
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = resolvedColors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Drop-in Material 3 [OutlinedButton] wrapper aligned with the Striker Dossier Editorial Studio identity.
 */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(LocalAppDarkTheme.current)
    val resolvedColors = colors ?: ButtonDefaults.outlinedButtonColors(
        containerColor = palette.softSurface,
        contentColor = palette.inkPrimary,
        disabledContainerColor = palette.softSurface.copy(alpha = 0.5f),
        disabledContentColor = palette.inkMuted
    )
    val resolvedBorder = border ?: BorderStroke(1.dp, palette.cardBorder)
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = resolvedColors,
        elevation = elevation,
        border = resolvedBorder,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Drop-in Material 3 [Surface] wrapper aligned with the Striker Dossier Editorial Studio identity.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color? = null,
    contentColor: Color? = null,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val palette = rememberEditorialProfilePalette(LocalAppDarkTheme.current)
    Surface(
        modifier = modifier,
        shape = shape,
        color = color ?: palette.cardBackground,
        contentColor = contentColor ?: palette.inkPrimary,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border ?: BorderStroke(1.dp, palette.cardBorder),
        content = content
    )
}

