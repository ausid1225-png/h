package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.prefs.MotionMode
import com.example.ui.theme.LocalOsGlassColors

/**
 * Lightweight frosted glass surface without expensive real-time RenderEffect blur,
 * tuned for stable 60Hz/120Hz frame pacing on Huawei Pura 90s Pro Max / EMUI 16.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(26.dp),
    fillAlpha: Float? = null,
    borderWidth: Dp = 0.8.dp,
    strong: Boolean = false,
): Modifier {
    val glass = LocalOsGlassColors.current
    val base = if (strong) glass.glassFill else glass.glassSoft
    val fillColor = if (fillAlpha != null) base.copy(alpha = fillAlpha) else base
    val topHighlight = if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
    val bottomEdge = if (glass.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFF0E1525).copy(alpha = 0.06f)

    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    fillColor,
                    fillColor.copy(alpha = (fillColor.alpha * 0.90f).coerceIn(0f, 1f)),
                ),
            ),
        )
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge)),
            shape = shape,
        )
}

fun <T> motionSpring(mode: MotionMode) = when (mode) {
    MotionMode.FLUID -> spring<T>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    MotionMode.SNAPPY -> spring<T>(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
    MotionMode.REDUCED -> tween<T>(durationMillis = 90)
}
