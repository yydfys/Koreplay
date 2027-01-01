package com.github.tvbox.osc.mobile.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.tvbox.osc.mobile.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val BrandDisplayFont = FontFamily(
    Font(R.font.style2_inter_400, FontWeight.Normal),
    Font(R.font.style2_inter_600, FontWeight.SemiBold),
    Font(R.font.style2_inter_700, FontWeight.Bold),
    Font(R.font.style2_inter_800, FontWeight.ExtraBold),
)

private fun easeOutCubic(t: Float): Float {
    val x = 1f - t.coerceIn(0f, 1f)
    return 1f - x * x * x
}

private fun easeOutBack(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

private fun segmentProgress(elapsed: Float, start: Float, duration: Float): Float =
    ((elapsed - start) / duration).coerceIn(0f, 1f)

/**
 * Koreplay 包豪斯几何「K」品牌动态徽章（黑曜石高定棱镜底座 + 影院光圈扇叶展开 + 精密星轨 + 镜面扫光）。
 */
@Composable
internal fun KoreplayBrandEmblem(
    elapsedSec: Float,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    // 0.56s 紧随跨年零点主爆绽放，0.64s 钴蓝立柱定锚，0.76s 红金光圈扇叶同步展开
    val shellReveal = easeOutBack(segmentProgress(elapsedSec, 0.56f, 0.52f))
    val shellAlpha = easeOutCubic(segmentProgress(elapsedSec, 0.54f, 0.32f))
    val pillarReveal = easeOutBack(segmentProgress(elapsedSec, 0.64f, 0.44f))
    val bladesReveal = easeOutCubic(segmentProgress(elapsedSec, 0.76f, 0.50f))
    val sheenProgress = segmentProgress(elapsedSec, 1.30f, 0.70f)
    val ringFade = easeOutCubic(segmentProgress(elapsedSec, 0.64f, 0.60f))

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = shellAlpha
                val s = 0.70f + 0.30f * shellReveal
                scaleX = s
                scaleY = s
            },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minDim = minOf(w, h)
        if (minDim <= 1f) return@Canvas

        // 0. 品牌诞生瞬间的放射星芒光束
        val burstT = segmentProgress(elapsedSec, 0.62f, 0.90f)
        if (burstT in 0.01f..0.99f) {
            val rayAlpha = sin(burstT * PI.toFloat()) * 0.48f
            val rayLen = minDim * (0.38f + 0.36f * easeOutCubic(burstT))
            val rayCount = 14
            for (i in 0 until rayCount) {
                val deg = i * (360f / rayCount) + elapsedSec * 12f
                val rad = Math.toRadians(deg.toDouble())
                val endX = cx + cos(rad).toFloat() * rayLen
                val endY = cy + sin(rad).toFloat() * rayLen
                val rayColor = when (i % 3) {
                    0 -> BrandPyroPalette.MoltenGold
                    1 -> BrandPyroPalette.CobaltBright
                    else -> BrandPyroPalette.Vermilion
                }
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(rayColor.copy(alpha = rayAlpha), Color.Transparent),
                        start = Offset(cx, cy),
                        end = Offset(endX, endY),
                    ),
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = if (i % 2 == 0) 2.6f else 1.4f,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // 1. 底层多色体积光晕
        val breath = 0.88f + 0.12f * sin(elapsedSec * 2.8f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BrandPyroPalette.Cobalt.copy(alpha = 0.34f * breath),
                    BrandPyroPalette.VioletPulse.copy(alpha = 0.12f * breath),
                    Color.Transparent,
                ),
                center = Offset(cx - minDim * 0.08f, cy),
                radius = minDim * 0.62f,
            ),
            radius = minDim * 0.62f,
            center = Offset(cx - minDim * 0.08f, cy),
            blendMode = BlendMode.Plus,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BrandPyroPalette.MoltenGold.copy(alpha = 0.28f * breath),
                    BrandPyroPalette.Vermilion.copy(alpha = 0.14f * breath),
                    Color.Transparent,
                ),
                center = Offset(cx + minDim * 0.10f, cy - minDim * 0.04f),
                radius = minDim * 0.56f,
            ),
            radius = minDim * 0.56f,
            center = Offset(cx + minDim * 0.10f, cy - minDim * 0.04f),
            blendMode = BlendMode.Plus,
        )

        // 2. 双层反向旋转的精密星轨工程环
        if (ringFade > 0.01f) {
            drawOrbitalTelemetryRings(
                center = Offset(cx, cy),
                outerRadius = minDim * 0.485f,
                innerRadius = minDim * 0.425f,
                elapsedSec = elapsedSec,
                alpha = ringFade,
            )
        }

        // 3. 高定黑曜石棱镜方圆底座
        val badgeSize = minDim * 0.64f
        val badgeLeft = cx - badgeSize * 0.5f
        val badgeTop = cy - badgeSize * 0.5f
        val badgeCorner = badgeSize * 0.28f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xEE141A32),
                    Color(0xF6070B1A),
                    Color(0xEE12152A),
                ),
                start = Offset(badgeLeft, badgeTop),
                end = Offset(badgeLeft + badgeSize, badgeTop + badgeSize),
            ),
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(badgeCorner, badgeCorner),
        )

        // 固定方圆棱镜金属细边框（用随时间游走的线性高光渐变，不旋转方圆几何，边缘极致利落）
        val rimRad = Math.toRadians((elapsedSec * 68f).toDouble())
        val rimDx = cos(rimRad).toFloat() * badgeSize * 0.65f
        val rimDy = sin(rimRad).toFloat() * badgeSize * 0.65f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    BrandPyroPalette.MoltenGold.copy(alpha = 0.94f),
                    BrandPyroPalette.CobaltBright.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.32f),
                    BrandPyroPalette.Vermilion.copy(alpha = 0.86f),
                    BrandPyroPalette.MoltenGold.copy(alpha = 0.94f),
                ),
                start = Offset(cx - rimDx, cy - rimDy),
                end = Offset(cx + rimDx, cy + rimDy),
            ),
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(badgeCorner, badgeCorner),
            style = Stroke(width = minDim * 0.011f),
        )

        // 内部斜切镜面高光
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent,
                    BrandPyroPalette.Cobalt.copy(alpha = 0.09f),
                ),
                startY = badgeTop,
                endY = badgeTop + badgeSize,
            ),
            topLeft = Offset(badgeLeft + 1.5f, badgeTop + 1.5f),
            size = Size(badgeSize - 3f, badgeSize - 3f),
            cornerRadius = CornerRadius(badgeCorner, badgeCorner),
        )

        // 4. 精确还原 Koreplay 品牌三原色几何 "K"
        val glyphScale = badgeSize * 1.14f
        val gx0 = cx - glyphScale * 0.5f
        val gy0 = cy - glyphScale * 0.5f

        val badgeClip = Path().apply {
            addRoundRect(
                RoundRect(
                    left = badgeLeft,
                    top = badgeTop,
                    right = badgeLeft + badgeSize,
                    bottom = badgeTop + badgeSize,
                    cornerRadius = CornerRadius(badgeCorner, badgeCorner),
                ),
            )
        }

        clipPath(badgeClip) {
            // (a) 左侧包豪斯钴蓝胶囊立柱
            if (pillarReveal > 0.01f) {
                val pLeft = gx0 + glyphScale * 0.292f
                val pWidth = glyphScale * 0.118f
                val fullHeight = glyphScale * 0.502f
                val curHeight = fullHeight * pillarReveal.coerceIn(0f, 1.06f)
                val pTop = gy0 + glyphScale * 0.499f - curHeight * 0.5f
                val radius = pWidth * 0.5f

                drawRoundRect(
                    color = BrandPyroPalette.Cobalt.copy(alpha = 0.45f),
                    topLeft = Offset(pLeft - pWidth * 0.18f, pTop - pWidth * 0.12f),
                    size = Size(pWidth * 1.36f, curHeight + pWidth * 0.24f),
                    cornerRadius = CornerRadius(radius * 1.3f, radius * 1.3f),
                    blendMode = BlendMode.Plus,
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF5A72FF),
                            BrandPyroPalette.Cobalt,
                            Color(0xFF1D2FD0),
                        ),
                        start = Offset(pLeft, pTop),
                        end = Offset(pLeft + pWidth, pTop + curHeight),
                    ),
                    topLeft = Offset(pLeft, pTop),
                    size = Size(pWidth, curHeight),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }

            // (b) 右上朱红 + 右下流金 影院光圈扇叶同步展开
            if (bladesReveal > 0.01f) {
                val pivotX = gx0 + glyphScale * 0.449f
                val upperPivotY = gy0 + glyphScale * 0.496f
                val lowerPivotY = gy0 + glyphScale * 0.504f
                val sectorRadius = glyphScale * 0.258f * (0.85f + 0.15f * bladesReveal)
                val curSweep = 61f * bladesReveal

                val upperRect = Rect(
                    left = pivotX - sectorRadius,
                    top = upperPivotY - sectorRadius,
                    right = pivotX + sectorRadius,
                    bottom = upperPivotY + sectorRadius,
                )
                val upperPath = Path().apply {
                    moveTo(pivotX, upperPivotY)
                    arcTo(upperRect, -14f, -curSweep, false)
                    close()
                }
                drawPath(
                    path = upperPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFF8260),
                            BrandPyroPalette.Vermilion,
                            Color(0xFFE03519),
                        ),
                        start = Offset(pivotX, upperPivotY - sectorRadius),
                        end = Offset(pivotX + sectorRadius, upperPivotY),
                    ),
                )

                val lowerRect = Rect(
                    left = pivotX - sectorRadius,
                    top = lowerPivotY - sectorRadius,
                    right = pivotX + sectorRadius,
                    bottom = lowerPivotY + sectorRadius,
                )
                val lowerPath = Path().apply {
                    moveTo(pivotX, lowerPivotY)
                    arcTo(lowerRect, 14f, curSweep, false)
                    close()
                }
                drawPath(
                    path = lowerPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            BrandPyroPalette.Champagne,
                            BrandPyroPalette.Gold,
                            Color(0xFFE59B00),
                        ),
                        start = Offset(pivotX, lowerPivotY),
                        end = Offset(pivotX + sectorRadius, lowerPivotY + sectorRadius),
                    ),
                )
            }

            // (c) 对角高定晶钻扫光
            if (sheenProgress in 0.01f..0.99f) {
                val sweepX = badgeLeft - badgeSize * 0.6f + badgeSize * 2.2f * sheenProgress
                val sheenWidth = badgeSize * 0.34f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.48f * sin(sheenProgress * PI.toFloat())),
                            Color.Transparent,
                        ),
                        start = Offset(sweepX - sheenWidth, badgeTop),
                        end = Offset(sweepX + sheenWidth, badgeTop + badgeSize),
                    ),
                    topLeft = Offset(badgeLeft, badgeTop),
                    size = Size(badgeSize, badgeSize),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // 5. 右上角微呼吸十字星芒高光
        val glintFade = easeOutCubic(segmentProgress(elapsedSec, 1.18f, 0.45f))
        if (glintFade > 0.01f) {
            val glintPulse = (0.65f + 0.35f * sin(elapsedSec * 5.2f)) * glintFade
            val glintCenter = Offset(badgeLeft + badgeSize * 0.84f, badgeTop + badgeSize * 0.16f)
            drawStarFlare(
                center = glintCenter,
                radius = minDim * 0.072f * glintPulse,
                color = BrandPyroPalette.WarmWhite,
                alpha = 0.94f * glintPulse,
            )
        }
    }
}

private fun DrawScope.drawOrbitalTelemetryRings(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    elapsedSec: Float,
    alpha: Float,
) {
    val outerAngle = elapsedSec * 16f
    rotate(degrees = outerAngle, pivot = center) {
        val outerRect = Size(outerRadius * 2f, outerRadius * 2f)
        val topLeft = Offset(center.x - outerRadius, center.y - outerRadius)
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    BrandPyroPalette.CobaltBright.copy(alpha = 0.60f * alpha),
                    BrandPyroPalette.MoltenGold.copy(alpha = 0.78f * alpha),
                    Color.Transparent,
                ),
                center = center,
            ),
            startAngle = 0f,
            sweepAngle = 128f,
            useCenter = false,
            topLeft = topLeft,
            size = outerRect,
            style = Stroke(width = 1.7f, cap = StrokeCap.Round),
            blendMode = BlendMode.Plus,
        )
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    BrandPyroPalette.Vermilion.copy(alpha = 0.66f * alpha),
                    BrandPyroPalette.Champagne.copy(alpha = 0.54f * alpha),
                    Color.Transparent,
                ),
                center = center,
            ),
            startAngle = 185f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = outerRect,
            style = Stroke(width = 1.5f, cap = StrokeCap.Round),
            blendMode = BlendMode.Plus,
        )
    }

    val innerAngle = -elapsedSec * 24f
    drawCircle(
        color = Color.White.copy(alpha = 0.12f * alpha),
        radius = innerRadius,
        center = center,
        style = Stroke(width = 1f),
    )

    val beaconAngles = floatArrayOf(innerAngle, innerAngle + 120f, innerAngle + 240f)
    val beaconColors = arrayOf(
        BrandPyroPalette.CobaltBright,
        BrandPyroPalette.Vermilion,
        BrandPyroPalette.MoltenGold,
    )
    for (i in beaconAngles.indices) {
        val rad = Math.toRadians(beaconAngles[i].toDouble())
        val bx = center.x + cos(rad).toFloat() * innerRadius
        val by = center.y + sin(rad).toFloat() * innerRadius
        drawCircle(
            color = beaconColors[i].copy(alpha = 0.50f * alpha),
            radius = 7.8f,
            center = Offset(bx, by),
            blendMode = BlendMode.Plus,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.96f * alpha),
            radius = 2.4f,
            center = Offset(bx, by),
            blendMode = BlendMode.Plus,
        )
    }
}

internal fun DrawScope.drawStarFlare(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float,
) {
    if (radius <= 0.5f || alpha <= 0.01f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha * 0.78f), Color.Transparent),
            center = center,
            radius = radius * 1.18f,
        ),
        radius = radius * 1.18f,
        center = center,
        blendMode = BlendMode.Plus,
    )
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, color.copy(alpha = alpha), Color.Transparent),
            startX = center.x - radius,
            endX = center.x + radius,
        ),
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round,
        blendMode = BlendMode.Plus,
    )
    drawLine(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, color.copy(alpha = alpha), Color.Transparent),
            startY = center.y - radius,
            endY = center.y + radius,
        ),
        start = Offset(center.x, center.y - radius),
        end = Offset(center.x, center.y + radius),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round,
        blendMode = BlendMode.Plus,
    )
}

/**
 * 跨年大典级主视觉文案区：
 * - 0.10s~0.64s 先浮现冷银「2026」，0.64s 随零点主爆与震屏 3D 翻页点亮为立体流金「2027」
 * - 配有星芒点燃高光、高定「元 旦 快 乐」金饰匾额排版与「K O R E P L A Y」品牌权威落版
 */
@Composable
internal fun KoreplayNewYearHeroTypography(
    year: Int,
    elapsedSec: Float,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val yearEnter = easeOutCubic(segmentProgress(elapsedSec, 0.08f, 0.38f))
    // 0.56s ~ 1.04s 完成 2026 -> 2027 3D 翻转点燃！
    val flipRaw = segmentProgress(elapsedSec, 0.56f, 0.48f)
    val flipIgnite = easeOutCubic(segmentProgress(elapsedSec, 0.64f, 0.45f))
    val pillProgress = easeOutCubic(segmentProgress(elapsedSec, 0.94f, 0.46f))
    val wishProgress = easeOutCubic(segmentProgress(elapsedSec, 1.08f, 0.52f))
    val brandProgress = easeOutCubic(segmentProgress(elapsedSec, 1.32f, 0.56f))

    val currStr = year.toString()
    val prevStr = (year - 1).toString()
    val canFlipLastDigit = currStr.length == prevStr.length &&
        currStr.dropLast(1) == prevStr.dropLast(1)
    val staticPrefix = if (canFlipLastDigit) currStr.dropLast(1) else ""
    val oldTail = if (canFlipLastDigit) prevStr.last().toString() else prevStr
    val newTail = if (canFlipLastDigit) currStr.last().toString() else currStr

    // 24K 香槟金拉丝金属高光渐变（剔除发暗橙斑，呈现高定雕塑流金质感）
    val shimmerShift = (maxOf(0f, elapsedSec - 0.65f) * 0.38f) % 1.6f
    val goldBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFD66B),
            Color(0xFFFFF4CC),
            Color(0xFFFFFFFF),
            Color(0xFFFFE082),
            Color(0xFFFFC130),
        ),
        start = Offset(shimmerShift * 420f - 180f, 0f),
        end = Offset(shimmerShift * 420f + 220f, 180f),
    )
    val silverToGoldBrush = if (flipIgnite > 0.35f) {
        goldBrush
    } else {
        Brush.verticalGradient(
            listOf(
                lerp(Color(0xFFB8C6E8), Color(0xFFFFF8DC), flipIgnite * 2.5f),
                lerp(Color(0xFF6B7BA6), BrandPyroPalette.MoltenGold, flipIgnite * 2.5f),
            ),
        )
    }

    val yearFontSize = if (compact) 56.sp else 78.sp
    val yearStyle = TextStyle(
        fontFamily = BrandDisplayFont,
        fontSize = yearFontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 4.sp,
        brush = silverToGoldBrush,
        shadow = Shadow(
            color = lerp(BrandPyroPalette.CobaltBright, BrandPyroPalette.Gold, flipIgnite)
                .copy(alpha = 0.56f),
            offset = Offset(0f, 6f),
            blurRadius = 36f,
        ),
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1. 元旦限定时间胶囊
        Row(
            modifier = Modifier
                .graphicsLayer {
                    alpha = pillProgress
                    translationY = (1f - pillProgress) * 14f
                }
                .clip(CircleShape)
                .background(Color(0x8A0A1026))
                .border(
                    width = 0.9.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            BrandPyroPalette.CobaltBright.copy(alpha = 0.62f),
                            BrandPyroPalette.MoltenGold.copy(alpha = 0.82f),
                            BrandPyroPalette.Vermilion.copy(alpha = 0.62f),
                        ),
                    ),
                    shape = CircleShape,
                )
                .padding(horizontal = 15.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            val dotPulse = 0.62f + 0.38f * sin(elapsedSec * 5.2f)
            Box(
                Modifier
                    .size(6.dp)
                    .graphicsLayer { alpha = dotPulse }
                    .clip(CircleShape)
                    .background(BrandPyroPalette.MoltenGold),
            )
            Text(
                text = "$year · 01 · 01  元旦盛典",
                fontFamily = BrandDisplayFont,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.0.sp,
                color = BrandPyroPalette.Champagne,
            )
        }

        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))

        // 2. 跨年零点 2026 -> 2027 3D 立体翻页点亮数字
        Box(contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    alpha = yearEnter
                    val impact = if (flipRaw in 0.45f..1.0f) {
                        val pop = easeOutBack(((flipRaw - 0.45f) / 0.55f).coerceIn(0f, 1f))
                        0.96f + 0.04f * pop
                    } else {
                        0.94f + 0.02f * yearEnter
                    }
                    scaleX = impact
                    scaleY = impact
                },
            ) {
                if (staticPrefix.isNotEmpty()) {
                    Text(
                        text = staticPrefix,
                        style = yearStyle,
                    )
                }

                // 3D 翻转尾数位（6 -> 7）
                Box(contentAlignment = Alignment.Center) {
                    val showOld = flipRaw < 0.46f
                    if (showOld) {
                        val tOut = (flipRaw / 0.46f).coerceIn(0f, 1f)
                        Text(
                            text = oldTail,
                            style = yearStyle,
                            modifier = Modifier.graphicsLayer {
                                cameraDistance = 14f * density
                                rotationX = -92f * tOut * tOut
                                translationY = -18f * tOut
                                alpha = (1f - tOut).coerceIn(0f, 1f)
                            },
                        )
                    } else {
                        val tIn = ((flipRaw - 0.46f) / 0.54f).coerceIn(0f, 1f)
                        val bounce = easeOutBack(tIn)
                        Text(
                            text = newTail,
                            style = yearStyle.copy(brush = goldBrush),
                            modifier = Modifier.graphicsLayer {
                                cameraDistance = 14f * density
                                rotationX = 88f * (1f - bounce).coerceAtLeast(-12f)
                                val popScale = 1f + sin(tIn * PI.toFloat()) * 0.16f
                                scaleX = popScale
                                scaleY = popScale
                                alpha = (tIn * 2.2f).coerceIn(0f, 1f)
                            },
                        )
                    }

                    // 7 落地瞬间的白金点燃十字星芒闪光
                    val flashT = segmentProgress(elapsedSec, 0.76f, 0.52f)
                    if (flashT in 0.01f..0.99f) {
                        Canvas(Modifier.size(if (compact) 72.dp else 96.dp)) {
                            val pulse = sin(flashT * PI.toFloat())
                            drawStarFlare(
                                center = Offset(size.width * 0.5f, size.height * 0.46f),
                                radius = size.minDimension * 0.52f * pulse,
                                color = BrandPyroPalette.WarmWhite,
                                alpha = pulse * 0.95f,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))

        // 3. 高定流金「元 旦 快 乐」配菱形金饰线
        Row(
            modifier = Modifier.graphicsLayer {
                alpha = wishProgress
                translationY = (1f - wishProgress) * 18f
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .width(if (compact) 26.dp else 42.dp)
                    .height(1.2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, BrandPyroPalette.MoltenGold.copy(alpha = 0.90f)),
                        ),
                    ),
            )
            Text(
                text = " ◆ ",
                fontSize = 8.sp,
                color = BrandPyroPalette.MoltenGold.copy(alpha = 0.85f),
            )
            Text(
                text = "元 旦 快 乐",
                style = TextStyle(
                    fontSize = if (compact) 23.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (compact) 5.5.sp else 7.5.sp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White, BrandPyroPalette.Champagne, BrandPyroPalette.MoltenGold),
                    ),
                    shadow = Shadow(
                        color = BrandPyroPalette.ImperialRed.copy(alpha = 0.55f),
                        offset = Offset(0f, 3f),
                        blurRadius = 22f,
                    ),
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                text = " ◆ ",
                fontSize = 8.sp,
                color = BrandPyroPalette.MoltenGold.copy(alpha = 0.85f),
            )
            Box(
                Modifier
                    .width(if (compact) 26.dp else 42.dp)
                    .height(1.2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(BrandPyroPalette.MoltenGold.copy(alpha = 0.90f), Color.Transparent),
                        ),
                    ),
            )
        }

        Spacer(Modifier.height(if (compact) 12.dp else 20.dp))

        // 4. KOREPLAY 权威品牌字标 + 三原色徽记点 + 品牌宣言
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = brandProgress
                translationY = (1f - brandProgress) * 16f
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrandTriadDots()
                Text(
                    text = "KOREPLAY",
                    fontFamily = BrandDisplayFont,
                    fontSize = if (compact) 15.sp else 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (compact) 5.5.sp else 7.2.sp,
                    color = Color.White.copy(alpha = 0.98f),
                    style = TextStyle(
                        shadow = Shadow(
                            color = BrandPyroPalette.Cobalt.copy(alpha = 0.65f),
                            offset = Offset(0f, 2f),
                            blurRadius = 16f,
                        ),
                    ),
                )
                BrandTriadDots(reversed = true)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "致敬光影 · 万象新生",
                fontSize = if (compact) 12.sp else 13.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.6.sp,
                color = Color(0xFFD6E0FA).copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun BrandTriadDots(reversed: Boolean = false) {
    val dots = if (reversed) {
        listOf(BrandPyroPalette.MoltenGold, BrandPyroPalette.Vermilion, BrandPyroPalette.CobaltBright)
    } else {
        listOf(BrandPyroPalette.CobaltBright, BrandPyroPalette.Vermilion, BrandPyroPalette.MoltenGold)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        dots.forEach { color ->
            Box(
                Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
