package com.baonko.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.baonko.app.model.normalizeAmount
import com.baonko.app.ui.theme.BaonKoTheme
import com.baonko.app.ui.theme.CoinEmblemBrown
import com.baonko.app.ui.theme.CoinGold
import com.baonko.app.ui.theme.CoinGoldDark
import com.baonko.app.ui.theme.CoinGoldLight
import kotlin.math.roundToInt

/**
 * Maps the current daily baon balance to a visual coin tier (0 to 5):
 * - 0: <= 0       (empty coin slot)
 * - 1: < 100      (1 solo coin)
 * - 2: 100..249   (small stack of 2 + front coin)
 * - 3: 250..449   (medium stack of 3 + front coin)
 * - 4: 450..749   (tall stack of 4 + front coin + sparkle)
 * - 5: >= 750     (full 5-coin stack + side mini-stack + front coin + sparkles)
 */
fun coinStackLevel(balance: Double): Int {
    if (!balance.isFinite()) return 0
    val normalized = normalizeAmount(balance)
    return when {
        normalized <= 0.0 -> 0
        normalized < 100.0 -> 1
        normalized < 250.0 -> 2
        normalized < 450.0 -> 3
        normalized < 750.0 -> 4
        else -> 5
    }
}

/**
 * Dynamic Compose Canvas illustration whose coin stacks grow and shrink
 * based on the user's current daily baon balance.
 */
@Composable
fun CoinsGraphic(
    balance: Double,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₱",
    size: Dp = 104.dp
) {
    val level = coinStackLevel(balance)

    // Smoothly animate the visual level when baon increases or decreases
    val animatedLevel by animateFloatAsState(
        targetValue = level.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "coinStackLevel"
    )
    val emblemOffsetXFraction by animateFloatAsState(
        targetValue = if (level >= 2) 0.08f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "emblemOffsetX"
    )
    val emblemOffsetYFraction by animateFloatAsState(
        targetValue = if (level >= 2) 0.06f else 0.02f,
        animationSpec = tween(durationMillis = 250),
        label = "emblemOffsetY"
    )

    val haloColor = if (level == 0) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    val emptyOutlineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            // Soft circular background halo
            drawCircle(
                color = haloColor,
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f)
            )

            if (level == 0) {
                // Empty dashed coin outline when baon is 0 or negative
                drawCircle(
                    color = emptyOutlineColor,
                    radius = w * 0.27f,
                    center = Offset(w * 0.5f, h * 0.52f),
                    style = Stroke(
                        width = w * 0.03f,
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(w * 0.06f, w * 0.05f),
                            phase = 0f
                        )
                    )
                )
                return@Canvas
            }

            // 1. Back-right mini-stack (appears at level 5)
            val rightStackAlpha = ((animatedLevel - 4f).coerceIn(0f, 1f))
            if (rightStackAlpha > 0.01f) {
                val rightLeft = w * 0.55f
                val rightWidth = w * 0.32f
                val rightOvalHeight = h * 0.12f
                listOf(h * 0.67f, h * 0.59f).forEach { topY ->
                    drawFlatCoin(
                        left = rightLeft,
                        topY = topY,
                        width = rightWidth,
                        ovalHeight = rightOvalHeight,
                        depth = h * 0.038f,
                        alpha = rightStackAlpha
                    )
                }
            }

            // 2. Back-left stack (grows from 2 coins at level 2 up to 5 coins at level 5)
            val leftStackCount = if (level >= 2) level else 0
            if (leftStackCount > 0) {
                val stackLeft = w * 0.13f
                val stackWidth = w * 0.42f
                val ovalHeight = h * 0.14f
                val baseBottomY = h * 0.68f
                val stepY = h * 0.082f

                for (i in 0 until leftStackCount) {
                    val coinAlpha = if (i < 2) {
                        (animatedLevel - 1f).coerceIn(0f, 1f)
                    } else {
                        (animatedLevel - i.toFloat()).coerceIn(0f, 1f)
                    }
                    if (coinAlpha > 0.01f) {
                        val topY = baseBottomY - (i * stepY)
                        drawFlatCoin(
                            left = stackLeft,
                            topY = topY,
                            width = stackWidth,
                            ovalHeight = ovalHeight,
                            depth = h * 0.042f,
                            alpha = coinAlpha
                        )
                    }
                }
            }

            // 3. Front upright coin (scales slightly up with higher baon)
            val mainCenter = Offset(
                x = w * (0.5f + emblemOffsetXFraction),
                y = h * (0.5f + emblemOffsetYFraction)
            )
            val radiusScale = 0.92f + (animatedLevel.coerceIn(1f, 5f) * 0.02f)
            val mainRadius = w * 0.25f * radiusScale

            // Drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.14f),
                radius = mainRadius,
                center = Offset(mainCenter.x + w * 0.02f, mainCenter.y + h * 0.03f)
            )
            // Outer rim
            drawCircle(
                color = CoinGoldDark,
                radius = mainRadius,
                center = mainCenter
            )
            // Inner gold face
            drawCircle(
                color = CoinGold,
                radius = mainRadius * 0.88f,
                center = mainCenter
            )
            // Inner bright ring
            drawCircle(
                color = CoinGoldLight,
                radius = mainRadius * 0.74f,
                center = mainCenter,
                style = Stroke(width = w * 0.02f)
            )

            // 4. Sparkles for high baon tiers (levels 4 & 5)
            val firstSparkleAlpha = (animatedLevel - 3f).coerceIn(0f, 1f)
            if (firstSparkleAlpha > 0.01f) {
                drawSparkle(
                    center = Offset(w * 0.76f, h * 0.24f),
                    armLength = w * 0.065f,
                    color = CoinGold.copy(alpha = firstSparkleAlpha)
                )
            }
            val extraSparkleAlpha = (animatedLevel - 4f).coerceIn(0f, 1f)
            if (extraSparkleAlpha > 0.01f) {
                drawSparkle(
                    center = Offset(w * 0.22f, h * 0.21f),
                    armLength = w * 0.055f,
                    color = CoinGold.copy(alpha = extraSparkleAlpha)
                )
                drawSparkle(
                    center = Offset(w * 0.85f, h * 0.38f),
                    armLength = w * 0.04f,
                    color = CoinGoldLight.copy(alpha = extraSparkleAlpha)
                )
            }
        }

        // Currency symbol centered on the front coin (or dimmed inside empty slot)
        val emblemFontSize = with(LocalDensity.current) { (size * 0.25f).toSp() }
        Text(
            text = currencySymbol,
            color = if (level == 0) emptyOutlineColor else CoinEmblemBrown,
            fontSize = emblemFontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.offset {
                IntOffset(
                    x = (size.toPx() * emblemOffsetXFraction).roundToInt(),
                    y = (size.toPx() * emblemOffsetYFraction).roundToInt()
                )
            }
        )
    }
}

private fun DrawScope.drawFlatCoin(
    left: Float,
    topY: Float,
    width: Float,
    ovalHeight: Float,
    depth: Float,
    alpha: Float
) {
    val w = size.width
    val h = size.height
    drawOval(
        color = CoinGoldDark.copy(alpha = alpha),
        topLeft = Offset(left, topY + depth),
        size = Size(width, ovalHeight)
    )
    drawOval(
        color = CoinGold.copy(alpha = alpha),
        topLeft = Offset(left, topY),
        size = Size(width, ovalHeight)
    )
    drawOval(
        color = CoinGoldLight.copy(alpha = alpha),
        topLeft = Offset(left + w * 0.025f, topY + h * 0.012f),
        size = Size(width - w * 0.05f, ovalHeight - h * 0.024f),
        style = Stroke(width = w * 0.014f)
    )
}

private fun DrawScope.drawSparkle(
    center: Offset,
    armLength: Float,
    color: Color
) {
    val strokeWidth = armLength * 0.34f
    drawLine(
        color = color,
        start = Offset(center.x, center.y - armLength),
        end = Offset(center.x, center.y + armLength),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x - armLength, center.y),
        end = Offset(center.x + armLength, center.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

@Preview(name = "Coin Levels", showBackground = true)
@Composable
fun CoinsGraphicLevelsPreview() {
    BaonKoTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoinTierPreviewItem(balance = 0.0, label = "0 Pesos")
                    CoinTierPreviewItem(balance = 50.0, label = "50 Pesos")
                    CoinTierPreviewItem(balance = 150.0, label = "150 Pesos")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoinTierPreviewItem(balance = 400.0, label = "400 Pesos")
                    CoinTierPreviewItem(balance = 600.0, label = "600 Pesos")
                    CoinTierPreviewItem(balance = 1000.0, label = "1,000 Pesos")
                }
            }
        }
    }
}

@Composable
private fun CoinTierPreviewItem(balance: Double, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CoinsGraphic(balance = balance, size = 96.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
