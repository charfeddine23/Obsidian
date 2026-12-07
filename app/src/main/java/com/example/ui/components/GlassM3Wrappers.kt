package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonCyan

private fun resolveGlassAccentFromColor(color: Color?, fallback: Color): Color {
    if (color == null || color == Color.Transparent || color == Color.Unspecified) return fallback
    // Avoid using near-black/near-white neutral surfaces as a glass accent tint
    val maxC = maxOf(color.red, color.green, color.blue)
    val minC = minOf(color.red, color.green, color.blue)
    return if ((maxC - minC) < 0.08f) fallback else color
}

/**
 * Drop-in Material 3 [Button] wrapper that transforms into genuine translucent Liquid Glass
 * (using the active AGSL optics settings) whenever Custom Liquid Glass Mode is enabled.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val isDarkTheme = LocalAppDarkTheme.current
    if (!glassConfig.customGlassEnabled) {
        Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }

    val accent = resolveGlassAccentFromColor(
        colors.containerColor,
        fallback = (border?.brush as? SolidColor)?.value
            ?.takeIf { it != Color.Transparent && it != Color.Unspecified }
            ?: if (isDarkTheme) NeonCyan else DayCyan
    )
    val effectiveCorner = (glassConfig.cornerRadiusDp * 0.70f).coerceIn(10f, 22f).dp
    val glassShape = if (shape === CircleShape) CircleShape else RoundedCornerShape(effectiveCorner)
    val glassContentColor = if (isDarkTheme) Color.White else DayTextPrimary
    val effectiveContentColor = if (enabled) glassContentColor else glassContentColor.copy(alpha = 0.45f)

    Button(
        onClick = onClick,
        modifier = modifier
            .then(if (!enabled) Modifier.alpha(0.52f) else Modifier)
            .liquidGlassSurface(
                shape = glassShape,
                accentColor = accent,
                isDarkTheme = isDarkTheme,
                isButton = true,
                cornerRadiusOverrideDp = if (glassShape === CircleShape) null else effectiveCorner
            ),
        enabled = enabled,
        shape = glassShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = effectiveContentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = glassContentColor.copy(alpha = 0.45f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        border = null,
        contentPadding = contentPadding,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * Drop-in Material 3 [OutlinedButton] wrapper that transforms into translucent Liquid Glass
 * whenever Custom Liquid Glass Mode is enabled.
 */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val isDarkTheme = LocalAppDarkTheme.current
    if (!glassConfig.customGlassEnabled) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content
        )
        return
    }

    val defaultAccent = if (isDarkTheme) NeonCyan else DayCyan
    val borderAccent = (border?.brush as? SolidColor)?.value
    val accent = resolveGlassAccentFromColor(
        borderAccent ?: colors.containerColor,
        fallback = defaultAccent
    )
    val effectiveCorner = (glassConfig.cornerRadiusDp * 0.70f).coerceIn(10f, 22f).dp
    val glassShape = if (shape === CircleShape) CircleShape else RoundedCornerShape(effectiveCorner)
    val glassContentColor = if (isDarkTheme) Color.White else DayTextPrimary
    val effectiveContentColor = if (enabled) glassContentColor else glassContentColor.copy(alpha = 0.45f)

    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .then(if (!enabled) Modifier.alpha(0.52f) else Modifier)
            .liquidGlassSurface(
                shape = glassShape,
                accentColor = accent,
                isDarkTheme = isDarkTheme,
                isButton = true,
                cornerRadiusOverrideDp = if (glassShape === CircleShape) null else effectiveCorner
            ),
        enabled = enabled,
        shape = glassShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = effectiveContentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = glassContentColor.copy(alpha = 0.45f)
        ),
        elevation = elevation,
        border = null,
        contentPadding = contentPadding,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * Drop-in Material 3 [Surface] wrapper that transforms containers into genuine Liquid Glass
 * whenever Custom Liquid Glass Mode is enabled.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val isDarkTheme = LocalAppDarkTheme.current
    if (!glassConfig.customGlassEnabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            border = border,
            content = content
        )
        return
    }

    val defaultAccent = if (isDarkTheme) NeonCyan else DayCyan
    val semanticAccent = resolveGlassAccentFromColor(
        (border?.brush as? SolidColor)?.value ?: color,
        fallback = defaultAccent
    )
    val glassShape = if (shape === CircleShape) CircleShape else RoundedCornerShape(glassConfig.cornerRadiusDp.dp)
    Surface(
        modifier = modifier.liquidGlassSurface(
            shape = glassShape,
            accentColor = semanticAccent,
            isDarkTheme = isDarkTheme,
            isButton = false
        ),
        shape = glassShape,
        color = Color.Transparent,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        content = content
    )
}

