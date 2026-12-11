package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Asset status badge with subtle pulse animation and pointer hover scaling for
 * "Staged" and "Verified" asset states.
 */
@Composable
fun AnimatedAssetStatusBadge(
    label: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    forceStatusMotion: Boolean? = null,
) {
    val normalized = label.trim().uppercase(Locale.US)
    val isStaged = normalized.contains("STAGED")
    val isVerified = normalized.contains("VERIFIED") || normalized.contains("CONFIRMED") || normalized.contains("AVAILABLE") || normalized.contains("TRANSFER_READY") || normalized.contains("ACTIVE")
    val enableMotion = forceStatusMotion ?: (isStaged || isVerified)

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "asset_status_badge_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isStaged) 1400 else 1800,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "badge_pulse_progress",
    )

    // Secondary continuous expanding radar ring for verified indicators
    val radarProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2200,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "badge_radar_progress",
    )

    val dotAlpha = if (enableMotion) 0.50f + (pulseProgress * 0.50f) else 1f
    val dotScale = if (enableMotion) 0.90f + (pulseProgress * 0.20f) else 1f
    val pulseBadgeScale = if (enableMotion && !isHovered) {
        1.0f + (pulseProgress * 0.016f)
    } else {
        1.0f
    }
    val borderAlpha = if (enableMotion) {
        if (isHovered) 0.95f else (0.35f + (pulseProgress * 0.45f))
    } else {
        0.35f
    }

    val hoverScale by animateFloatAsState(
        targetValue = if (enableMotion && isHovered) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "badge_hover_scale",
    )

    val combinedScale = pulseBadgeScale * hoverScale

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(
            width = if (enableMotion && isHovered) 1.5.dp else 1.dp,
            color = accentColor.copy(alpha = borderAlpha),
        ),
        tonalElevation = if (enableMotion && isHovered) 4.dp else 0.dp,
        modifier = modifier
            .hoverable(interactionSource = interactionSource)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .semantics {
                if (enableMotion) {
                    stateDescription = if (isHovered) "Hovered $label" else label
                }
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (enableMotion) {
                Box(
                    modifier = Modifier.size(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Subtle expanding radar halo ring (transform-only to avoid per-frame layout invalidation)
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .graphicsLayer {
                                val s = 0.5f + (0.5f * radarProgress)
                                scaleX = s
                                scaleY = s
                                alpha = (1f - radarProgress) * 0.55f
                            }
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    // Core pulsing dot
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .alpha(dotAlpha)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Adds gentle spring hover scaling on pointer hover for status selector chips.
 */
@Composable
fun Modifier.hoverScaleOnPointer(
    enabled: Boolean = true,
    hoverScaleFactor: Float = 1.05f,
): Modifier {
    if (!enabled) return this
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isHovered) hoverScaleFactor else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pointer_hover_scale",
    )
    return this
        .hoverable(interactionSource = interactionSource)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
