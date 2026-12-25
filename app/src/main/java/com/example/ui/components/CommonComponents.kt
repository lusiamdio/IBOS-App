package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.SyncStatus
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderObsidian
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.Rose
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseBorder
import com.example.ui.theme.RoseDarkText
import com.example.ui.theme.SurfaceWhite
import com.example.util.QrCodeGenerator

/**
 * Adds crisp tactile spring press scaling with ripple feedback.
 */
fun Modifier.pressableCard(
    onClick: () -> Unit,
    cornerRadius: Dp = 16.dp,
    pressedScale: Float = 0.975f
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(RoundedCornerShape(cornerRadius))
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = onClick
        )
}

@Composable
fun CoinsLogoBadge(
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 10.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .drawWithCache {
                val bg = Brush.linearGradient(
                    colors = listOf(ObsidianElevated, ObsidianDeep),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height)
                )
                onDrawBehind { drawRect(bg) }
            }
            .border(1.dp, BorderObsidian, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_coins_logo),
            contentDescription = "IBOS Logo",
            tint = AmberGold,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun IbosCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = SurfaceWhite,
    borderColor: Color = BorderHairline,
    elevation: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun IbosHeroCard(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Obsidian,
        border = BorderStroke(1.dp, BorderObsidian),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val baseGradient = Brush.linearGradient(
                        colors = listOf(ObsidianElevated, Obsidian, ObsidianDeep),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val cornerGlow = Brush.radialGradient(
                        colors = listOf(
                            AmberGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.maxDimension * 0.65f
                    )
                    onDrawBehind {
                        drawRect(brush = baseGradient)
                        drawRect(brush = cornerGlow)
                    }
                }
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MutedText
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = JetBlack
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MutedText
            )
        }
    }
}

/**
 * Smooth animated numeric text that slides/fades crisply whenever a formatted figure updates.
 */
@Composable
fun AnimatedMetricText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(180)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 4 })
        },
        label = "metric_text",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Subtle horizontal cashflow health bar showing Inflow vs Outflow ratio on dark cards.
 */
@Composable
fun CashflowRatioBar(
    inflow: Double,
    outflow: Double,
    modifier: Modifier = Modifier
) {
    val total = (inflow + outflow).coerceAtLeast(1.0)
    val targetRatio = (inflow / total).toFloat().coerceIn(0.05f, 0.95f)
    val animatedRatio by animateFloatAsState(
        targetValue = if (inflow == 0.0 && outflow == 0.0) 0.5f else targetRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "cashflow_ratio"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(RoseDarkText.copy(alpha = 0.72f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = animatedRatio
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(RoundedCornerShape(999.dp))
                .background(EmeraldDarkText)
        )
    }
}

@Composable
fun StatusTag(
    text: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmeraldTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Emerald.copy(alpha = 0.18f) else EmeraldBg,
        textColor = if (darkSurface) EmeraldDarkText else Emerald,
        borderColor = if (darkSurface) EmeraldDarkText.copy(alpha = 0.35f) else EmeraldBorder
    )
}

@Composable
fun AmberTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Amber.copy(alpha = 0.20f) else AmberBg,
        textColor = if (darkSurface) AmberGold else Amber,
        borderColor = if (darkSurface) AmberGold.copy(alpha = 0.40f) else AmberBorder
    )
}

@Composable
fun RoseTag(text: String, darkSurface: Boolean = false) {
    StatusTag(
        text = text,
        bgColor = if (darkSurface) Rose.copy(alpha = 0.18f) else RoseBg,
        textColor = if (darkSurface) RoseDarkText else Rose,
        borderColor = if (darkSurface) RoseDarkText.copy(alpha = 0.38f) else RoseBorder
    )
}

@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val count = options.size.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, count - 1)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MutedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * clampedIndex,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segmented_indicator"
        )

        // Sliding elevated white pill indicator
        Surface(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(40.dp),
            shape = RoundedCornerShape(9.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderHairline),
            shadowElevation = 2.dp
        ) {}

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == clampedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) JetBlack else MutedText,
                    animationSpec = tween(180),
                    label = "segment_label_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectivityPill(status: SyncStatus) {
    val (targetDotColor, label) = when (status) {
        SyncStatus.CONNECTED -> Emerald to "Live"
        SyncStatus.OFFLINE -> Rose to "Offline"
        SyncStatus.SYNCING -> AmberGold to "Syncing"
        SyncStatus.DONE -> Emerald to "Synced"
    }
    val dotColor by animateColorAsState(
        targetValue = targetDotColor,
        animationSpec = tween(250),
        label = "connectivity_dot"
    )
    val pulseAlpha = if (status == SyncStatus.SYNCING) {
        val transition = rememberInfiniteTransition(label = "sync_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sync_pulse_alpha"
        )
        anim
    } else {
        1f
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MutedSurface)
            .border(1.dp, BorderHairline, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { contentDescription = "Connection status: $label" }
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = pulseAlpha }
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = JetBlack
        )
    }
}

@Composable
fun QrCodeImage(
    payload: String,
    sizeDp: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(
        initialValue = QrCodeGenerator.getCached(payload, 256),
        key1 = payload
    ) {
        if (value == null) {
            value = withContext(Dispatchers.Default) {
                QrCodeGenerator.generate(payload, 256)
            }
        }
    }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceWhite)
            .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "QR code for $payload",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text("QR", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
    }
}
