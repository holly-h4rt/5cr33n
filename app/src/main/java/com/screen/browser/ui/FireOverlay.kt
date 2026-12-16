package com.screen.browser.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.screen.browser.ui.theme.Bone
import com.screen.browser.ui.theme.Flame
import com.screen.browser.ui.theme.Ink
import com.screen.browser.ui.theme.Smoke
import kotlin.math.sin

@Composable
fun FireOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(1_700, easing = LinearEasing))
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(360)),
    ) {
        val p by progress.asState()
        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Ink.copy(alpha = 0.97f))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseY = h * 0.9f

                for (i in 0 until 5) {
                    val cx = w * 0.5f + sin(p * 12f + i * 1.7f) * w * 0.04f
                    val radius = h * (0.17f + i * 0.035f) * (0.92f + sin(p * 22f + i) * 0.08f)
                    val center = Offset(cx, baseY)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Flame.copy(alpha = 0.42f),
                                Color(0xFFFFC36B).copy(alpha = 0.2f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }

                for (i in 0 until 70) {
                    val seed = (i * 0.6180339f) % 1f
                    val cycle = (p * 1.6f + seed) % 1f
                    val x = w * (0.5f + sin(seed * 31f) * 0.36f) +
                        sin(cycle * 14f + seed * 9f) * 14.dp.toPx()
                    val y = h * (0.94f - cycle * 0.86f)
                    val radius = (1f - cycle) * (2.5f + seed * 3.5f).dp.toPx()
                    drawCircle(
                        color = Flame.copy(alpha = (1f - cycle) * 0.75f),
                        radius = radius,
                        center = Offset(x, y),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Flame,
                    modifier = Modifier.size(66.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "BURNING DATA",
                    style = MaterialTheme.typography.labelMedium,
                    color = Bone,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "TABS · COOKIES · CACHE · HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Smoke,
                )
            }
        }
    }
}
