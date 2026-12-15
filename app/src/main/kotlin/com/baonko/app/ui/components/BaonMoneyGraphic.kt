package com.baonko.app.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.baonko.app.R
import com.baonko.app.model.MoneyDisplayPlan
import com.baonko.app.model.PhpDenomination
import com.baonko.app.model.buildMoneyDisplayPlan
import com.baonko.app.model.calculatePhpBreakdown
import com.baonko.app.model.formatOverflowBadge
import com.baonko.app.model.normalizeAmount
import com.baonko.app.ui.theme.BaonKoTheme
import com.baonko.app.ui.theme.CoinEmblemBrown
import com.baonko.app.ui.theme.CoinGold
import com.baonko.app.ui.theme.CoinGoldDark
import com.baonko.app.ui.theme.CoinGoldLight
import com.baonko.app.ui.theme.LocalAnimationsEnabled
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Maps a positive balance to a generic coin-stack visual tier (0 to 5)
 * used as a fallback when a non-PHP currency is selected.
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

@DrawableRes
fun PhpDenomination.drawableRes(): Int = when (this) {
    PhpDenomination.BILL_1000 -> R.drawable.bill_php_1000
    PhpDenomination.BILL_500 -> R.drawable.bill_php_500
    PhpDenomination.BILL_200 -> R.drawable.bill_php_200
    PhpDenomination.BILL_100 -> R.drawable.bill_php_100
    PhpDenomination.BILL_50 -> R.drawable.bill_php_50
    PhpDenomination.BILL_20 -> R.drawable.bill_php_20
    PhpDenomination.COIN_20 -> R.drawable.coin_php_20
    PhpDenomination.COIN_10 -> R.drawable.coin_php_10
    PhpDenomination.COIN_5 -> R.drawable.coin_php_5
    PhpDenomination.COIN_1 -> R.drawable.coin_php_1
}

private sealed interface MoneyGraphicMode {
    data object EmptyFlies : MoneyGraphicMode
    data class PhpMoney(val plan: MoneyDisplayPlan) : MoneyGraphicMode
    data class GenericCoins(val level: Int, val symbol: String) : MoneyGraphicMode
}

/**
 * Dynamic balance graphic displaying sliced transparent Philippine Peso bills and coins
 * for PHP balances, a generic coin stack for other currencies, or a flat-style "flies"
 * illustration when the baon balance is zero or negative.
 */
@Composable
fun BaonMoneyGraphic(
    balance: Double,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = LocalAnimationsEnabled.current,
    currencySymbol: String = "₱",
    usePhpAssets: Boolean = true,
    preferTwentyCoin: Boolean = true
) {
    val normalized = normalizeAmount(balance)
    val mode = when {
        !balance.isFinite() || normalized <= 0.0 -> MoneyGraphicMode.EmptyFlies
        usePhpAssets -> {
            val breakdown = calculatePhpBreakdown(
                balance = normalized,
                preferTwentyCoin = preferTwentyCoin
            )
            val plan = buildMoneyDisplayPlan(breakdown)
            if (plan.isEmpty) MoneyGraphicMode.EmptyFlies else MoneyGraphicMode.PhpMoney(plan)
        }
        else -> MoneyGraphicMode.GenericCoins(
            level = coinStackLevel(normalized),
            symbol = currencySymbol
        )
    }

    val accessibilityLabel = when (mode) {
        MoneyGraphicMode.EmptyFlies -> "Empty baon illustration"
        is MoneyGraphicMode.PhpMoney -> {
            val totalBills = mode.plan.visibleBills.size + mode.plan.overflowBillCount
            val totalCoins = mode.plan.visibleCoins.size + mode.plan.overflowCoinCount
            "Philippine Peso balance visual: $totalBills bills and $totalCoins coins"
        }
        is MoneyGraphicMode.GenericCoins -> "Allowance coin stack visual"
    }

    val sizeModifier = if (animationsEnabled) {
        Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 116.dp)
            .then(sizeModifier)
            .semantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center
    ) {
        if (animationsEnabled) {
            AnimatedContent(
                targetState = mode,
                contentKey = { if (it is MoneyGraphicMode.GenericCoins) "GenericCoins" else it },
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 240)) +
                        scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )).togetherWith(
                        fadeOut(animationSpec = tween(durationMillis = 170)) +
                            scaleOut(targetScale = 0.92f)
                    )
                },
                label = "baonMoneyGraphic"
            ) { targetMode ->
                MoneyGraphicBody(
                    mode = targetMode,
                    animationsEnabled = true
                )
            }
        } else {
            MoneyGraphicBody(
                mode = mode,
                animationsEnabled = false
            )
        }
    }
}

@Composable
private fun MoneyGraphicBody(
    mode: MoneyGraphicMode,
    animationsEnabled: Boolean
) {
    when (mode) {
        MoneyGraphicMode.EmptyFlies -> EmptyBaonFliesGraphic(animationsEnabled = animationsEnabled)
        is MoneyGraphicMode.PhpMoney -> PhpMoneyStackGraphic(plan = mode.plan)
        is MoneyGraphicMode.GenericCoins -> GenericCoinsStackGraphic(
            level = mode.level,
            currencySymbol = mode.symbol,
            animationsEnabled = animationsEnabled
        )
    }
}

@Composable
private fun PhpMoneyStackGraphic(plan: MoneyDisplayPlan) {
    val hasBills = plan.visibleBills.isNotEmpty()
    val hasCoins = plan.visibleCoins.isNotEmpty()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (hasBills && hasCoins) 8.dp else 0.dp)
    ) {
        if (hasBills) {
            FannedBillsCluster(
                bills = plan.visibleBills,
                overflowCount = plan.overflowBillCount,
                billsOnly = !hasCoins
            )
        }
        if (hasCoins) {
            CoinsClusterRow(
                coins = plan.visibleCoins,
                overflowCount = plan.overflowCoinCount,
                coinsOnly = !hasBills
            )
        }
    }
}

@Composable
private fun FannedBillsCluster(
    bills: List<PhpDenomination>,
    overflowCount: Int,
    billsOnly: Boolean
) {
    val count = bills.size
    val billWidth = if (billsOnly) 124.dp else 108.dp
    val billHeight = if (billsOnly) 61.dp else 53.dp
    val stepDp = when (count) {
        1 -> 0.dp
        2 -> 28.dp
        3 -> 24.dp
        else -> 20.dp
    }
    val containerWidth = billWidth + (stepDp * (count - 1).coerceAtLeast(0)) + 24.dp
    val containerHeight = billHeight + 14.dp

    Box(
        modifier = Modifier
            .widthIn(min = containerWidth)
            .size(width = containerWidth, height = containerHeight),
        contentAlignment = Alignment.Center
    ) {
        val centerIndex = (count - 1) / 2f
        bills.forEachIndexed { index, bill ->
            val offsetFromCenter = index - centerIndex
            val angleDeg = when (count) {
                1 -> 0f
                2 -> offsetFromCenter * 10f
                3 -> offsetFromCenter * 7f
                else -> offsetFromCenter * 5.2f
            }
            val shiftX = stepDp * offsetFromCenter
            val shiftY = (kotlin.math.abs(offsetFromCenter) * 2.2f).dp

            Image(
                painter = painterResource(bill.drawableRes()),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(x = shiftX, y = shiftY)
                    .graphicsLayer {
                        rotationZ = angleDeg
                    }
                    .size(width = billWidth, height = billHeight)
            )
        }

        if (overflowCount > 0) {
            OverflowPillBadge(
                text = formatOverflowBadge(overflowCount),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoinsClusterRow(
    coins: List<PhpDenomination>,
    overflowCount: Int,
    coinsOnly: Boolean
) {
    val totalItems = coins.size + if (overflowCount > 0) 1 else 0
    val scale = when {
        coinsOnly && totalItems >= 5 -> 1.1f
        coinsOnly -> 1.3f
        else -> 1f
    }
    val spacing = if (coinsOnly && totalItems < 5) 6.dp else 4.dp
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        coins.forEach { coin ->
            val coinSize = coinSizeDp(coin) * scale
            Image(
                painter = painterResource(coin.drawableRes()),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(coinSize)
            )
        }
        if (overflowCount > 0) {
            OverflowPillBadge(text = formatOverflowBadge(overflowCount))
        }
    }
}

private fun coinSizeDp(denomination: PhpDenomination): Dp = when (denomination) {
    PhpDenomination.COIN_20 -> 34.dp
    PhpDenomination.COIN_10 -> 31.dp
    PhpDenomination.COIN_5 -> 29.dp
    PhpDenomination.COIN_1 -> 26.dp
    else -> 30.dp
}

@Composable
private fun OverflowPillBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shadowElevation = 2.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Clean flat-style transparent-background illustration of flies circling an empty wallet dish
 * shown when the daily baon balance is zero or negative.
 */
@Composable
private fun EmptyBaonFliesGraphic(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    animationsEnabled: Boolean = true
) {
    val bobOffset = if (animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "emptyFliesBob")
        val animatedBob by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bobPhase"
        )
        animatedBob
    } else {
        0.5f
    }

    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val haloColor = onContainer.copy(alpha = 0.08f)
    val dishStrokeColor = onContainer.copy(alpha = 0.34f)
    val trailColor = onContainer.copy(alpha = 0.45f)
    val flyBodyColor = Color(0xFF2B3A42)
    val flyAccentColor = Color(0xFF455A64)
    val flyEdgeHighlight = Color.White.copy(alpha = 0.65f)
    val flyWingFill = Color(0xFFE3F2FD).copy(alpha = 0.90f)
    val flyWingStroke = Color(0xFF546E7A)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft transparent-friendly backdrop halo
        drawCircle(
            color = haloColor,
            radius = w * 0.43f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        // Subtle empty dish / wallet trough at the bottom
        val dishPath = Path().apply {
            moveTo(w * 0.25f, h * 0.72f)
            quadraticTo(w * 0.50f, h * 0.84f, w * 0.75f, h * 0.72f)
        }
        drawPath(
            path = dishPath,
            color = dishStrokeColor,
            style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
        )
        drawLine(
            color = dishStrokeColor.copy(alpha = 0.22f),
            start = Offset(w * 0.36f, h * 0.68f),
            end = Offset(w * 0.64f, h * 0.68f),
            strokeWidth = w * 0.022f,
            cap = StrokeCap.Round
        )

        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(w * 0.035f, w * 0.032f),
            phase = 0f
        )

        // Left looping flight trail
        val leftTrail = Path().apply {
            moveTo(w * 0.44f, h * 0.62f)
            cubicTo(
                w * 0.14f, h * 0.66f,
                w * 0.14f, h * 0.42f,
                w * 0.30f, h * 0.36f
            )
        }
        drawPath(
            path = leftTrail,
            color = trailColor,
            style = Stroke(width = w * 0.018f, cap = StrokeCap.Round, pathEffect = dashEffect)
        )

        // Right looping flight trail
        val rightTrail = Path().apply {
            moveTo(w * 0.56f, h * 0.62f)
            cubicTo(
                w * 0.86f, h * 0.64f,
                w * 0.84f, h * 0.36f,
                w * 0.68f, h * 0.29f
            )
        }
        drawPath(
            path = rightTrail,
            color = trailColor,
            style = Stroke(width = w * 0.018f, cap = StrokeCap.Round, pathEffect = dashEffect)
        )

        // Center upper gentle arc trail
        val topTrail = Path().apply {
            moveTo(w * 0.50f, h * 0.60f)
            quadraticTo(w * 0.45f, h * 0.48f, w * 0.52f, h * 0.40f)
        }
        drawPath(
            path = topTrail,
            color = trailColor.copy(alpha = 0.35f),
            style = Stroke(width = w * 0.016f, cap = StrokeCap.Round, pathEffect = dashEffect)
        )

        val bobPx = (bobOffset - 0.5f) * h * 0.032f

        // 3 flat-style flies matching the clean geometric bill illustration style
        drawCartoonFly(
            center = Offset(w * 0.32f, h * 0.34f + bobPx),
            flyRadius = w * 0.075f,
            angleDeg = -18f,
            bodyColor = flyBodyColor,
            accentColor = flyAccentColor,
            edgeHighlight = flyEdgeHighlight,
            wingFill = flyWingFill,
            wingStroke = flyWingStroke
        )
        drawCartoonFly(
            center = Offset(w * 0.69f, h * 0.28f - bobPx),
            flyRadius = w * 0.085f,
            angleDeg = 16f,
            bodyColor = flyBodyColor,
            accentColor = flyAccentColor,
            edgeHighlight = flyEdgeHighlight,
            wingFill = flyWingFill,
            wingStroke = flyWingStroke
        )
        drawCartoonFly(
            center = Offset(w * 0.53f, h * 0.38f + bobPx * 0.6f),
            flyRadius = w * 0.062f,
            angleDeg = -8f,
            bodyColor = flyBodyColor,
            accentColor = flyAccentColor,
            edgeHighlight = flyEdgeHighlight,
            wingFill = flyWingFill,
            wingStroke = flyWingStroke
        )
    }
}

private fun DrawScope.drawCartoonFly(
    center: Offset,
    flyRadius: Float,
    angleDeg: Float,
    bodyColor: Color,
    accentColor: Color,
    edgeHighlight: Color,
    wingFill: Color,
    wingStroke: Color
) {
    rotate(degrees = angleDeg, pivot = center) {
        val wingW = flyRadius * 1.15f
        val wingH = flyRadius * 1.55f

        // Left & right translucent wings
        rotate(degrees = -34f, pivot = Offset(center.x - flyRadius * 0.35f, center.y - flyRadius * 0.1f)) {
            drawOval(
                color = wingFill,
                topLeft = Offset(center.x - flyRadius * 1.15f, center.y - wingH * 0.95f),
                size = Size(wingW, wingH)
            )
            drawOval(
                color = wingStroke,
                topLeft = Offset(center.x - flyRadius * 1.15f, center.y - wingH * 0.95f),
                size = Size(wingW, wingH),
                style = Stroke(width = flyRadius * 0.14f)
            )
        }
        rotate(degrees = 34f, pivot = Offset(center.x + flyRadius * 0.35f, center.y - flyRadius * 0.1f)) {
            drawOval(
                color = wingFill,
                topLeft = Offset(center.x, center.y - wingH * 0.95f),
                size = Size(wingW, wingH)
            )
            drawOval(
                color = wingStroke,
                topLeft = Offset(center.x, center.y - wingH * 0.95f),
                size = Size(wingW, wingH),
                style = Stroke(width = flyRadius * 0.14f)
            )
        }

        // Subtle pale outer rim so dark fly silhouette stays sharp on dark cards
        drawOval(
            color = edgeHighlight,
            topLeft = Offset(center.x - flyRadius * 0.85f, center.y - flyRadius * 0.72f),
            size = Size(flyRadius * 1.7f, flyRadius * 1.55f),
            style = Stroke(width = flyRadius * 0.16f)
        )

        // Rounded fly body
        drawOval(
            color = bodyColor,
            topLeft = Offset(center.x - flyRadius * 0.80f, center.y - flyRadius * 0.66f),
            size = Size(flyRadius * 1.6f, flyRadius * 1.44f)
        )
        // Upper thorax accent
        drawOval(
            color = accentColor,
            topLeft = Offset(center.x - flyRadius * 0.56f, center.y - flyRadius * 0.50f),
            size = Size(flyRadius * 1.12f, flyRadius * 0.65f)
        )

        // Cute white cartoon eyes + dark pupils
        val eyeRadius = flyRadius * 0.28f
        val eyeY = center.y + flyRadius * 0.12f
        val leftEye = Offset(center.x - flyRadius * 0.32f, eyeY)
        val rightEye = Offset(center.x + flyRadius * 0.32f, eyeY)

        drawCircle(color = Color.White, radius = eyeRadius, center = leftEye)
        drawCircle(color = Color.White, radius = eyeRadius, center = rightEye)
        drawCircle(
            color = bodyColor,
            radius = eyeRadius * 0.48f,
            center = Offset(leftEye.x, leftEye.y + eyeRadius * 0.1f)
        )
        drawCircle(
            color = bodyColor,
            radius = eyeRadius * 0.48f,
            center = Offset(rightEye.x, rightEye.y + eyeRadius * 0.1f)
        )

        // Tiny curved antennae
        val antennaStroke = Stroke(
            width = flyRadius * 0.13f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawLine(
            color = bodyColor,
            start = Offset(center.x - flyRadius * 0.25f, center.y - flyRadius * 0.58f),
            end = Offset(center.x - flyRadius * 0.48f, center.y - flyRadius * 0.96f),
            strokeWidth = antennaStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = bodyColor,
            start = Offset(center.x + flyRadius * 0.25f, center.y - flyRadius * 0.58f),
            end = Offset(center.x + flyRadius * 0.48f, center.y - flyRadius * 0.96f),
            strokeWidth = antennaStroke.width,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Fallback dynamic gold coin-stack illustration used when the user selects a non-PHP currency.
 */
@Composable
private fun GenericCoinsStackGraphic(
    level: Int,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    animationsEnabled: Boolean = true
) {
    val targetLevel = level.toFloat()
    val targetOffsetX = if (level >= 2) 0.08f else 0f
    val targetOffsetY = if (level >= 2) 0.06f else 0.02f

    val animatedLevel: Float
    val emblemOffsetXFraction: Float
    val emblemOffsetYFraction: Float
    if (animationsEnabled) {
        val stateLevel by animateFloatAsState(
            targetValue = targetLevel,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "coinStackLevel"
        )
        val stateOffsetX by animateFloatAsState(
            targetValue = targetOffsetX,
            animationSpec = tween(durationMillis = 250),
            label = "emblemOffsetX"
        )
        val stateOffsetY by animateFloatAsState(
            targetValue = targetOffsetY,
            animationSpec = tween(durationMillis = 250),
            label = "emblemOffsetY"
        )
        animatedLevel = stateLevel
        emblemOffsetXFraction = stateOffsetX
        emblemOffsetYFraction = stateOffsetY
    } else {
        animatedLevel = targetLevel
        emblemOffsetXFraction = targetOffsetX
        emblemOffsetYFraction = targetOffsetY
    }
    val haloColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            drawCircle(
                color = haloColor,
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f)
            )

            val rightStackAlpha = (animatedLevel - 4f).coerceIn(0f, 1f)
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

            val leftStackCount = if (animatedLevel > 1.01f) {
                ceil(animatedLevel).toInt().coerceIn(2, 5)
            } else {
                0
            }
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
                        drawFlatCoin(
                            left = stackLeft,
                            topY = baseBottomY - (i * stepY),
                            width = stackWidth,
                            ovalHeight = ovalHeight,
                            depth = h * 0.042f,
                            alpha = coinAlpha
                        )
                    }
                }
            }

            val mainCenter = Offset(
                x = w * (0.5f + emblemOffsetXFraction),
                y = h * (0.5f + emblemOffsetYFraction)
            )
            val radiusScale = 0.92f + (animatedLevel.coerceIn(1f, 5f) * 0.02f)
            val mainRadius = w * 0.25f * radiusScale

            drawCircle(
                color = Color.Black.copy(alpha = 0.14f),
                radius = mainRadius,
                center = Offset(mainCenter.x + w * 0.02f, mainCenter.y + h * 0.03f)
            )
            drawCircle(color = CoinGoldDark, radius = mainRadius, center = mainCenter)
            drawCircle(color = CoinGold, radius = mainRadius * 0.88f, center = mainCenter)
            drawCircle(
                color = CoinGoldLight,
                radius = mainRadius * 0.74f,
                center = mainCenter,
                style = Stroke(width = w * 0.02f)
            )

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

        val emblemFontSize = with(LocalDensity.current) { (size * 0.25f).toSp() }
        Text(
            text = currencySymbol,
            color = CoinEmblemBrown,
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

@Preview(name = "Money Graphic Light", showBackground = true)
@Composable
fun BaonMoneyGraphicLightPreview() {
    BaonKoTheme(darkTheme = false) {
        BaonMoneyGraphicPreviewGallery()
    }
}

@Preview(
    name = "Money Graphic Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun BaonMoneyGraphicDarkPreview() {
    BaonKoTheme(darkTheme = true) {
        BaonMoneyGraphicPreviewGallery()
    }
}

@Composable
private fun BaonMoneyGraphicPreviewGallery() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewBalanceTile(
                    label = "₱0 (Flies)",
                    balance = 0.0,
                    modifier = Modifier.weight(1f)
                )
                PreviewBalanceTile(
                    label = "₱35 (Coins)",
                    balance = 35.0,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewBalanceTile(
                    label = "₱175 (Mixed)",
                    balance = 175.0,
                    modifier = Modifier.weight(1f)
                )
                PreviewBalanceTile(
                    label = "₱400 (2×200)",
                    balance = 400.0,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewBalanceTile(
                    label = "₱15,525 (+12)",
                    balance = 15525.0,
                    modifier = Modifier.weight(1f)
                )
                PreviewBalanceTile(
                    label = "$150 (USD)",
                    balance = 150.0,
                    currencySymbol = "$",
                    usePhpAssets = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PreviewBalanceTile(
    label: String,
    balance: Double,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₱",
    usePhpAssets: Boolean = true
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BaonMoneyGraphic(
                balance = balance,
                currencySymbol = currencySymbol,
                usePhpAssets = usePhpAssets
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
