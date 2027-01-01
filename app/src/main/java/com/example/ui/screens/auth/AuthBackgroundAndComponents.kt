package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassBg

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
    if (isDarkTheme) palette.sagePillText else DayCyan

@Composable
internal fun authAccentSecondary(palette: EditorialProfilePalette, isDarkTheme: Boolean): Color =
    if (isDarkTheme) palette.verifiedEmerald else DayEmerald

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
    val baseBottom = if (isDarkTheme) Color(0xFF05080B) else DayGlassBg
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
