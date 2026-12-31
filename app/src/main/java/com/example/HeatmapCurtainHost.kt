package com.example

import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.screens.FirstStrikeHeatmapScreen
import com.example.ui.screens.HeatmapMapController
import com.example.ui.theme.DayCyan
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.IndividualViewModel
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun PersistentHeatmapMapLayer(
    heatmapMapController: HeatmapMapController?,
    showHeatmapOverlay: Boolean,
    heatmapCurtainProgress: Animatable<Float, AnimationVector1D>,
    fullHeightPx: Float,
    lifecycleOwner: LifecycleOwner
) {
    if (isRobolectricRuntime() || heatmapMapController == null) return
    val persistentMapView = remember(heatmapMapController) {
        heatmapMapController.getOrCreateMapView()
    }
    AndroidView(
        factory = {
            (persistentMapView.parent as? ViewGroup)?.removeView(persistentMapView)
            persistentMapView.visibility = if (showHeatmapOverlay) View.VISIBLE else View.INVISIBLE
            persistentMapView
        },
        update = { view ->
            val targetVisibility = if (showHeatmapOverlay) View.VISIBLE else View.INVISIBLE
            if (view.visibility != targetVisibility) {
                view.visibility = targetVisibility
            }
        },
        onRelease = { view ->
            runCatching { (view.parent as? ViewGroup)?.removeView(view) }
        },
        modifier = Modifier
            .fillMaxSize()
            .zIndex(-1f)
            .graphicsLayer {
                val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                val scale = 1.0f - (0.06f * p)
                scaleX = scale
                scaleY = scale
                translationY = -p * fullHeightPx * 0.10f
                alpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.82f)).coerceIn(0f, 1f)
            }
    )
    LaunchedEffect(showHeatmapOverlay) {
        if (showHeatmapOverlay) {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                heatmapMapController.onStart()
            }
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                heatmapMapController.onResume()
            }
        } else {
            heatmapMapController.pauseForHiddenCurtain()
        }
    }
    DisposableEffect(lifecycleOwner, heatmapMapController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> heatmapMapController.onStart()
                Lifecycle.Event.ON_RESUME -> if (showHeatmapOverlay) heatmapMapController.onResume()
                Lifecycle.Event.ON_PAUSE -> heatmapMapController.onPause()
                Lifecycle.Event.ON_STOP -> heatmapMapController.onStop()
                else -> Unit
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            heatmapMapController.onStart()
        }
        if (showHeatmapOverlay && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            heatmapMapController.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
internal fun HeatmapCurtainTransitionVeil(
    heatmapCurtainProgress: Animatable<Float, AnimationVector1D>,
    isDarkTheme: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(0.5f)
            .graphicsLayer {
                val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        (if (isDarkTheme) Color(0xFF040914) else Color(0xFFEFF6FF)).copy(alpha = 0.42f),
                        (if (isDarkTheme) NeonCyan else DayCyan).copy(alpha = 0.14f),
                        (if (isDarkTheme) Color(0xFF020611) else Color(0xFFF8FAFC)).copy(alpha = 0.48f)
                    )
                )
            )
    )
}

@Composable
internal fun HeatmapCurtainOverlayHost(
    viewModel: IndividualViewModel,
    currentLang: String,
    isDarkTheme: Boolean,
    heatmapMapController: HeatmapMapController?,
    heatmapCurtainProgress: Animatable<Float, AnimationVector1D>,
    fullHeightPx: Float,
    dragSpanPx: Float,
    isCurtainFullyOpen: Boolean,
    isTransitioning: Boolean,
    snackbarHostState: SnackbarHostState,
    onEnterApp: () -> Unit,
    onNavigateToPersonProfile: (Long) -> Unit,
    onCurtainDragDelta: (Float) -> Unit,
    onAnimateCurtainTo: (Float, Float) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(0f)
            .graphicsLayer {
                val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                val scale = 1.0f - (0.06f * p)
                scaleX = scale
                scaleY = scale
                translationY = -p * fullHeightPx * 0.10f
                alpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.82f)).coerceIn(0f, 1f)
            }
    ) {
        FirstStrikeHeatmapScreen(
            viewModel = viewModel,
            currentLang = currentLang,
            isAppDarkTheme = isDarkTheme,
            mapController = heatmapMapController,
            isCurtainFullyOpen = isCurtainFullyOpen,
            hostMapViewInternally = false,
            onEnterApp = onEnterApp,
            onNavigateToPersonProfile = onNavigateToPersonProfile,
            onCurtainDragDelta = onCurtainDragDelta,
            onCurtainDragEnd = { velRootY ->
                val velProgress = -velRootY / dragSpanPx
                if (heatmapCurtainProgress.value >= 0.22f || velRootY <= -420f) {
                    onAnimateCurtainTo(1f, velProgress)
                } else {
                    onAnimateCurtainTo(0f, velProgress)
                }
            }
        )

        if (isTransitioning) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .graphicsLayer {
                        val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                        alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                NeonCyan.copy(alpha = 0.85f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 124.dp)
        )
    }
}
