package com.example.ui.screens.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure white Opening Screen:
 * - NO text, NO title, NO badges, NO timer, NO buttons.
 * - Centered obsidian medallion with gold Coins vector logo.
 * - Smooth 6000ms Zoom-In (0.35x -> 1.38x) using cubic-bezier (0.16, 1, 0.3, 1).
 * - 3dp bottom hairline progress bar animated via draw-phase scaleX (no per-frame relayout).
 * - Fade out starting at 5600ms (400ms duration).
 */
@Composable
fun OpeningScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.35f) }
    val alphaIn = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }
    val fadeOut = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Allow the very first frame to commit cleanly before driving 60fps animations.
        withFrameNanos { }
        launch {
            alphaIn.animateTo(1f, animationSpec = tween(durationMillis = 900, easing = LinearEasing))
        }
        launch {
            scale.animateTo(
                targetValue = 1.38f,
                animationSpec = tween(
                    durationMillis = 6000,
                    easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                )
            )
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 6000, easing = LinearEasing)
            )
        }
        delay(5600L)
        fadeOut.animateTo(0f, animationSpec = tween(durationMillis = 400, easing = LinearEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .graphicsLayer { alpha = fadeOut.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle warm ambient radial glow behind medallion (brush cached once per size change)
        Box(
            modifier = Modifier
                .size(260.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = alphaIn.value
                }
                .drawWithCache {
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            AmberGold.copy(alpha = 0.22f),
                            AmberGold.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.55f
                    )
                    onDrawBehind {
                        drawCircle(brush = glowBrush)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .size(116.dp)
                    .border(1.5.dp, BorderObsidian, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                color = Obsidian,
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_coins_logo),
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        }

        // Minimalist 3dp hairline progress indicator pinned to very bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(MutedSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .graphicsLayer {
                        scaleX = progress.value.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(Obsidian)
            )
        }
    }
}
