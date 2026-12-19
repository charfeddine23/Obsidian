package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class AuthPage {
    WELCOME,
    LOGIN,
    REGISTER,
    GUEST_MODE
}

internal enum class AuthBannerTone {
    ERROR,
    INFO
}

@Composable
internal fun authAccentColor(palette: EditorialProfilePalette, isDarkTheme: Boolean): Color =
    if (isDarkTheme) palette.sagePillText else Color(0xFF0D9488)

@Composable
internal fun authAccentSecondary(palette: EditorialProfilePalette, isDarkTheme: Boolean): Color =
    if (isDarkTheme) palette.verifiedEmerald else Color(0xFF0E9B75)

@Composable
internal fun authAccentContent(isDarkTheme: Boolean): Color =
    if (isDarkTheme) Color(0xFF041416) else Color.White

/**
 * Full-screen dynamic animated aurora background using Obsidian's own palette
 * (deep velvet obsidian / silk alabaster + drifting teal, emerald & champagne-gold orbs).
 */
@Composable
internal fun AuthDynamicAnimatedBackground(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "auth_dynamic_bg")
    val phaseA = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase_a"
    )
    val phaseB = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 21000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase_b"
    )
    val pulse = transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_pulse"
    )

    val baseTop = if (isDarkTheme) Color(0xFF040709) else Color(0xFFF3F7F7)
    val baseMid = if (isDarkTheme) Color(0xFF071014) else Color(0xFFE7F3F1)
    val baseBottom = if (isDarkTheme) Color(0xFF05080B) else Color(0xFFF5F7F8)
    val primary = authAccentColor(palette, isDarkTheme)
    val secondary = authAccentSecondary(palette, isDarkTheme)
    val gold = palette.amberAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(baseTop, baseMid, baseBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val a = phaseA.value
            val b = phaseB.value
            val p = pulse.value
            val w = size.width
            val h = size.height
            val minDim = size.minDimension

            // Drifting orb 1 (primary teal)
            val orb1Center = Offset(
                x = w * (0.22f + 0.14f * cos(a)),
                y = h * (0.24f + 0.10f * sin(a * 1.1f))
            )
            val orb1Radius = minDim * 0.78f * p
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDarkTheme) 0.24f else 0.18f),
                        primary.copy(alpha = if (isDarkTheme) 0.07f else 0.05f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = orb1Radius
                ),
                radius = orb1Radius,
                center = orb1Center
            )

            // Drifting orb 2 (verified emerald)
            val orb2Center = Offset(
                x = w * (0.80f + 0.13f * sin(b)),
                y = h * (0.68f + 0.12f * cos(b))
            )
            val orb2Radius = minDim * 0.85f * (2f - p)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = if (isDarkTheme) 0.22f else 0.16f),
                        secondary.copy(alpha = if (isDarkTheme) 0.06f else 0.04f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = orb2Radius
                ),
                radius = orb2Radius,
                center = orb2Center
            )

            // Drifting orb 3 (subtle champagne gold warmth)
            val orb3Center = Offset(
                x = w * (0.68f + 0.18f * cos(b * 0.8f + 1.4f)),
                y = h * (0.18f + 0.09f * sin(a * 0.9f + 2.1f))
            )
            val orb3Radius = minDim * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = if (isDarkTheme) 0.11f else 0.10f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = orb3Radius
                ),
                radius = orb3Radius,
                center = orb3Center
            )

            // Ambient lower horizon glow
            val orb4Center = Offset(
                x = w * (0.30f + 0.16f * sin(a + 2.6f)),
                y = h * (0.88f + 0.05f * cos(b))
            )
            val orb4Radius = minDim * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDarkTheme) 0.12f else 0.10f),
                        Color.Transparent
                    ),
                    center = orb4Center,
                    radius = orb4Radius
                ),
                radius = orb4Radius,
                center = orb4Center
            )

            // Subtle floating ambient dust motes for living depth
            val moteCount = 12
            for (i in 0 until moteCount) {
                val seed = i * 1.73f
                val mx = w * (((i * 0.19f + 0.09f) + 0.06f * sin(a + seed)) % 1f)
                val my = h * (((i * 0.13f + 0.07f) + 0.05f * cos(b + seed * 1.3f)) % 1f)
                val mr = (1.6f + (i % 3) * 1.1f).dp.toPx()
                val alphaBase = if (isDarkTheme) 0.24f else 0.20f
                val moteAlpha = alphaBase * (0.45f + 0.55f * ((sin(a * 2f + seed) + 1f) * 0.5f))
                val moteColor = when (i % 3) {
                    0 -> primary
                    1 -> secondary
                    else -> gold
                }
                drawCircle(
                    color = moteColor.copy(alpha = moteAlpha),
                    radius = mr,
                    center = Offset(mx, my)
                )
            }
        }
    }
}

/**
 * Floating top navigation bar: Back circle (sub-pages), Theme toggle circle, Language pill.
 */
@Composable
internal fun AuthTopBar(
    showBackButton: Boolean,
    currentLang: String,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = authAccentColor(palette, isDarkTheme)
    val surfaceBg = if (isDarkTheme) Color(0xCC11171D) else Color(0xE8FFFFFF)
    val borderColor = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else palette.cardBorder
    var languageMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = showBackButton,
                enter = fadeIn() + slideInHorizontally { -it / 2 },
                exit = fadeOut() + slideOutHorizontally { -it / 2 }
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = surfaceBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .border(1.dp, borderColor, CircleShape)
                        .testTag("auth_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.auth_back_btn),
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onToggleTheme,
                shape = CircleShape,
                color = surfaceBg,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .border(1.dp, borderColor, CircleShape)
                    .testTag("auth_theme_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.auth_toggle_theme),
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Box {
            Surface(
                onClick = { languageMenuExpanded = true },
                shape = RoundedCornerShape(50),
                color = surfaceBg,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .border(1.dp, borderColor, RoundedCornerShape(50))
                    .testTag("auth_lang_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = stringResource(R.string.auth_select_language),
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = currentLang.uppercase(),
                        fontSize = 13.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                }
            }

            DropdownMenu(
                expanded = languageMenuExpanded,
                onDismissRequest = { languageMenuExpanded = false },
                modifier = Modifier
                    .background(if (isDarkTheme) Color(0xFF121A22) else Color.White)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            ) {
                listOf(
                    "en" to "English (EN)",
                    "ar" to "العربية (AR)",
                    "fr" to "Français (FR)"
                ).forEach { (code, label) ->
                    val selected = currentLang == code
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accent else palette.inkPrimary
                            )
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            languageMenuExpanded = false
                            onSelectLanguage(code)
                        },
                        modifier = Modifier.testTag("auth_lang_$code")
                    )
                }
            }
        }
    }
}

/**
 * Peeking organic glowing orb rendered behind the auth card edge on Login, Register, and Guest screens.
 */
@Composable
internal fun AuthCardEdgeOrb(
    page: AuthPage,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (page == AuthPage.WELCOME) return

    val transition = rememberInfiniteTransition(label = "auth_edge_orb")
    val drift = transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val primary = authAccentColor(palette, isDarkTheme)
    val secondary = authAccentSecondary(palette, isDarkTheme)
    val gold = palette.amberAccent

    Canvas(modifier = modifier) {
        val d = drift.value
        val w = size.width
        val h = size.height
        val mirror = if (isRtl) -1f else 1f

        when (page) {
            AuthPage.LOGIN -> {
                val center = Offset(
                    x = if (isRtl) w * 0.98f else w * 0.02f,
                    y = h * (0.40f + 0.03f * d)
                )
                val radius = (w * 0.36f).coerceAtLeast(110.dp.toPx())
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDarkTheme) 0.72f else 0.48f),
                            secondary.copy(alpha = if (isDarkTheme) 0.56f else 0.36f),
                            gold.copy(alpha = if (isDarkTheme) 0.25f else 0.20f)
                        ),
                        start = Offset(center.x - radius * mirror, center.y - radius),
                        end = Offset(center.x + radius * mirror, center.y + radius)
                    ),
                    radius = radius,
                    center = center
                )
            }
            AuthPage.REGISTER -> {
                val center = Offset(
                    x = if (isRtl) w * 0.08f else w * 0.92f,
                    y = h * (0.76f + 0.025f * d)
                )
                val radius = (w * 0.42f).coerceAtLeast(125.dp.toPx())
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDarkTheme) 0.68f else 0.45f),
                            secondary.copy(alpha = if (isDarkTheme) 0.58f else 0.38f),
                            gold.copy(alpha = if (isDarkTheme) 0.32f else 0.24f)
                        ),
                        start = Offset(center.x, center.y - radius),
                        end = Offset(center.x, center.y + radius)
                    ),
                    radius = radius,
                    center = center
                )
            }
            AuthPage.GUEST_MODE -> {
                val center = Offset(
                    x = w * (0.50f + 0.03f * d),
                    y = h * 0.07f
                )
                val radius = (w * 0.30f).coerceAtLeast(92.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDarkTheme) 0.74f else 0.46f),
                            secondary.copy(alpha = if (isDarkTheme) 0.45f else 0.28f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.25f
                    ),
                    radius = radius * 1.25f,
                    center = center
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDarkTheme) 0.85f else 0.55f),
                            secondary.copy(alpha = if (isDarkTheme) 0.70f else 0.42f)
                        ),
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y)
                    ),
                    radius = radius * 0.78f,
                    center = center
                )
            }
            AuthPage.WELCOME -> Unit
        }
    }
}

/**
 * Signature double-lobe organic cloud/orb tucked into the top-start corner inside the Welcome card.
 */
@Composable
internal fun WelcomeCornerCloudBlob(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "welcome_corner_blob")
    val breathe = transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob_breathe"
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val primary = authAccentColor(palette, isDarkTheme)
    val secondary = authAccentSecondary(palette, isDarkTheme)

    Canvas(modifier = modifier) {
        val br = breathe.value
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(
            colors = listOf(
                primary,
                secondary
            ),
            start = Offset(if (isRtl) w else 0f, 0f),
            end = Offset(if (isRtl) 0f else w, h)
        )
        val c1 = Offset(x = if (isRtl) w * 0.86f else w * 0.14f, y = h * 0.28f)
        val c2 = Offset(x = if (isRtl) w * 0.40f else w * 0.60f, y = h * 0.18f)
        drawCircle(
            brush = brush,
            radius = h * 0.74f * br,
            center = c1
        )
        drawCircle(
            brush = brush,
            radius = h * 0.54f * (2f - br),
            center = c2
        )
    }
}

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
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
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
    val sheetBg = if (isDarkTheme) Color(0xFF0E141A) else Color.White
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
