package com.github.tvbox.osc.mobile.ui.splash

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.github.tvbox.osc.mobile.ui.theme.SystemBarIconClaim
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sin

private const val DEFAULT_SPLASH_DURATION_SEC = 5.4f
private const val MAX_INTERACTIVE_DURATION_SEC = 7.2f
private val ExitCurtainEasing = CubicBezierEasing(0.22f, 0.0f, 0.12f, 1.0f)

/**
 * 元旦限定 · 电影实拍级港湾烟花大典开屏动画：
 *
 * 渲染管线（5 层合成）：
 * 1. Android 13+ AGSL GPU 实时体积云雾夜空 + 6 路动态礼花照亮 + 港湾水波纹倒影 + 变形镜头眩光
 * 2. 繁星天幕 + 物理扩散烟花烟幕（受邻近爆炸实时反光）
 * 3. 双通道摄影级 HDR Bloom 烟花层（底层 GPU 光学柔焦光晕 + 顶层 12 段细锐白炽彗尾与霹雳龙蛋星爆）+ 主爆镜头微震
 * 4. 现代大都市天际线剪影（含万家灯火、地标尖塔航空信标与礼花动态轮廓光）
 * 5. Koreplay 居中品牌盛典区（2026→2027 3D 翻页点燃 + 包豪斯 K 光圈徽章 + 元旦快乐 + 跳过胶囊）
 */
@Composable
internal fun NewYearSplashOverlay(
    year: Int,
    onFinished: () -> Unit,
) {
    SystemBarIconClaim(lightIcons = true)

    val haptics = LocalHapticFeedback.current
    val engine = remember(year) { NewYearFireworkEngine(seed = year * 10000 + 101) }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var targetDurationSec by remember { mutableFloatStateOf(DEFAULT_SPLASH_DURATION_SEC) }
    var frameCounter by remember { mutableIntStateOf(0) }
    var dismissing by remember { mutableStateOf(false) }
    val exitProgress = remember { Animatable(0f) }

    val requestDismiss = remember {
        {
            if (!dismissing) dismissing = true
        }
    }

    BackHandler(enabled = !dismissing) {
        requestDismiss()
    }

    LaunchedEffect(engine) {
        var lastFrameNs = 0L
        var lastMajorBursts = 0
        while (true) {
            withFrameNanos { nowNs ->
                if (lastFrameNs != 0L) {
                    val dt = (nowNs - lastFrameNs) / 1_000_000_000f
                    engine.step(dt)
                    elapsedSec = engine.elapsedSec
                    frameCounter++

                    // 在零点 2026->2027 主爆（第 4 爆）及终章金瀑（第 15 爆）触发细腻重低音触感
                    if (engine.majorBurstCount > lastMajorBursts) {
                        lastMajorBursts = engine.majorBurstCount
                        if (lastMajorBursts == 4 || lastMajorBursts == 15) {
                            runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                        }
                    }

                    if (!dismissing && engine.elapsedSec >= targetDurationSec) {
                        dismissing = true
                    }
                }
                lastFrameNs = nowNs
            }
        }
    }

    LaunchedEffect(dismissing) {
        if (dismissing) {
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 540, easing = ExitCurtainEasing),
            )
            onFinished()
        }
    }

    val exitT = exitProgress.value
    val overlayAlpha = (1f - exitT).coerceIn(0f, 1f)
    val overlayScale = 1f + exitT * 0.065f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(999f)
            .graphicsLayer {
                alpha = overlayAlpha
                scaleX = overlayScale
                scaleY = overlayScale
            }
            .onSizeChanged { size ->
                engine.setViewport(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(engine) {
                detectTapGestures { offset ->
                    if (!dismissing) {
                        engine.triggerTapBurst(offset.x, offset.y)
                        runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                        if (targetDurationSec - engine.elapsedSec < 1.5f) {
                            targetDurationSec = (engine.elapsedSec + 1.5f)
                                .coerceAtMost(MAX_INTERACTIVE_DURATION_SEC)
                        }
                    }
                }
            },
    ) {
        val isCompactHeight = maxHeight < 560.dp
        val isLandscape = maxWidth > maxHeight

        // 舞台容器：承载物理镜头微震，营造真实重型礼花冲击力
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameCounter
                    translationX = engine.shakeOffsetX
                    translationY = engine.shakeOffsetY
                    scaleX = 1.018f // 预留边缘余量避免微震露黑边
                    scaleY = 1.018f
                },
        ) {
            // Layer 1 + 2: GPU 体积云雾夜空 + 港湾水波纹倒影 + 繁星 + 物理扩散烟幕
            AtmosphereAndSmokeCanvas(
                engine = engine,
                frameCounter = frameCounter,
                modifier = Modifier.fillMaxSize(),
            )

            // Layer 3A: 摄影级 HDR 光学泛光层（Android 12+ 启用真实 GPU 柔焦泛光，还原长曝光相机光晕）
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                FireworkParticlesCanvas(
                    engine = engine,
                    frameCounter = frameCounter,
                    bloomPass = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(radius = 12.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer { alpha = 0.72f },
                )
            }

            // Layer 3B: 锐利炽白粒子核心、12 段流金彗尾与霹雳龙蛋闪爆层
            FireworkParticlesCanvas(
                engine = engine,
                frameCounter = frameCounter,
                bloomPass = false,
                modifier = Modifier.fillMaxSize(),
            )

            // Layer 4: 现代大都市天际线剪影 + 万家灯火 + 礼花顶缘轮廓反光
            CitySkylineCanvas(
                engine = engine,
                frameCounter = frameCounter,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Layer 5: 居中品牌盛典区（轻柔暗夜护眼底晕确保高光烟花爆满屏时文案依然高级锐利）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x78040714),
                            0.36f to Color(0x42040714),
                            0.72f to Color.Transparent,
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isLandscape && isCompactHeight) {
                Row(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    KoreplayBrandEmblem(elapsedSec = elapsedSec, size = 128.dp)
                    KoreplayNewYearHeroTypography(year = year, elapsedSec = elapsedSec, compact = true)
                }
            } else {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .padding(bottom = if (isCompactHeight) 28.dp else 118.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KoreplayBrandEmblem(
                        elapsedSec = elapsedSec,
                        size = if (isCompactHeight) 124.dp else 156.dp,
                    )
                    Spacer(Modifier.height(if (isCompactHeight) 8.dp else 12.dp))
                    KoreplayNewYearHeroTypography(
                        year = year,
                        elapsedSec = elapsedSec,
                        compact = isCompactHeight,
                    )
                }
            }
        }

        // Layer 6: 右上角毛玻璃倒计时跳过胶囊
        val remainingSec = max(0f, targetDurationSec - elapsedSec)
        val countdown = ceil(remainingSec).toInt().coerceAtLeast(1)
        val progress = (elapsedSec / targetDurationSec).coerceIn(0f, 1f)
        SkipCountdownPill(
            countdown = countdown,
            progress = progress,
            onSkip = requestDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 14.dp, end = 18.dp),
        )

        // Layer 7: 底部港湾交互提示与品牌署名
        val hintAlpha = ((elapsedSec - 1.65f) / 0.60f).coerceIn(0f, 1f) *
            (0.68f + 0.32f * sin(elapsedSec * 3.0f))
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (isCompactHeight) 12.dp else 24.dp)
                .graphicsLayer { alpha = hintAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "轻触夜空 · 点燃专属礼花",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp,
                color = BrandPyroPalette.Champagne.copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CRAFTED BY KOREPLAY",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.6.sp,
                color = Color.White.copy(alpha = 0.42f),
            )
        }
    }
}

@Composable
private fun SkipCountdownPill(
    countdown: Int,
    progress: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0x7A080E20))
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onSkip)
            .padding(start = 10.dp, end = 13.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Canvas(Modifier.size(16.dp)) {
            val stroke = 2.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                style = Stroke(width = stroke),
            )
            drawArc(
                color = BrandPyroPalette.MoltenGold,
                startAngle = -90f,
                sweepAngle = 360f * (1f - progress),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "跳过 ${countdown}s",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = Color.White.copy(alpha = 0.94f),
        )
    }
}

@Composable
private fun AtmosphereAndSmokeCanvas(
    engine: NewYearFireworkEngine,
    frameCounter: Int,
    modifier: Modifier = Modifier,
) {
    val agslShader = remember {
        if (NewYearAtmosphereShader.isSupported()) NewYearAtmosphereShader.createOrNull() else null
    }
    val agslBrush = remember(agslShader) {
        if (agslShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ShaderBrush(agslShader)
        } else {
            null
        }
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameCounter
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val elapsed = engine.elapsedSec
        val horizonY = h * engine.horizonRatio

        // 1. GPU AGSL 体积云雾 + 动态烟花照亮 + 港湾水波纹倒影（Android 13+）；旧版优雅降级
        if (agslShader != null && agslBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            NewYearAtmosphereShader.updateUniforms(
                shader = agslShader,
                width = w,
                height = h,
                elapsedSec = elapsed,
                horizonRatio = engine.horizonRatio,
                engine = engine,
            )
            drawRect(brush = agslBrush)
        } else {
            drawFallbackAtmosphere(engine, w, h, horizonY)
        }

        // 2. 深空繁星（地平线以上）
        for (i in 0 until engine.stars.size) {
            val star = engine.stars[i]
            val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(elapsed * star.speed + star.phase))
            val sx = star.nx * w
            val sy = star.ny * h
            drawCircle(
                color = star.tint.copy(alpha = twinkle * 0.72f),
                radius = star.radius,
                center = Offset(sx, sy),
                blendMode = BlendMode.Plus,
            )
            if (star.radius > 2.0f && twinkle > 0.82f) {
                drawStarFlare(
                    center = Offset(sx, sy),
                    radius = star.radius * 4.2f,
                    color = star.tint,
                    alpha = (twinkle - 0.74f) * 2.0f,
                )
            }
        }

        // 3. 物理扩散烟花烟幕团（会被周围实时爆炸照亮，呈现真实黑火药烟雾质感）
        val puffs = engine.smokePuffs
        val flashes = engine.skyFlashes
        for (i in puffs.indices) {
            val s = puffs[i]
            if (!s.alive) continue
            val t = (s.age / s.lifetime).coerceIn(0f, 1f)
            val radius = s.startRadius + (s.endRadius - s.startRadius) * (1f - (1f - t) * (1f - t))
            if (radius <= 1f) continue
            val fade = sin(t * kotlin.math.PI.toFloat()).coerceIn(0f, 1f) * (1f - t * 0.45f)

            // 累加邻近礼花对该团烟幕的实时照亮色彩
            var litR = s.tint.red * 0.35f + 0.14f
            var litG = s.tint.green * 0.35f + 0.15f
            var litB = s.tint.blue * 0.35f + 0.22f
            var boost = 0f
            for (fIdx in 0 until flashes.size) {
                val f = flashes[fIdx]
                val dx = s.x - f.x
                val dy = s.y - f.y
                val distSq = dx * dx + dy * dy
                val reach = f.radius * 0.72f
                if (distSq < reach * reach) {
                    val weight = (1f - distSq / (reach * reach)) * f.alpha * 1.9f
                    litR += f.color.red * weight
                    litG += f.color.green * weight
                    litB += f.color.blue * weight
                    boost += weight
                }
            }
            val smokeColor = Color(
                red = litR.coerceIn(0f, 1f),
                green = litG.coerceIn(0f, 1f),
                blue = litB.coerceIn(0f, 1f),
                alpha = (s.baseAlpha * fade * (1f + boost * 1.6f)).coerceIn(0f, 0.34f),
            )
            if (smokeColor.alpha <= 0.005f) continue
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(smokeColor, Color.Transparent),
                    center = Offset(s.x, s.y),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(s.x, s.y),
            )
        }
    }
}

private fun DrawScope.drawFallbackAtmosphere(
    engine: NewYearFireworkEngine,
    w: Float,
    h: Float,
    horizonY: Float,
) {
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to BrandPyroPalette.SkyTop,
                0.55f to BrandPyroPalette.SkyMid,
                engine.horizonRatio to BrandPyroPalette.SkyHorizon,
                1.00f to Color(0xFF040610),
            ),
        ),
    )
    for (i in 0 until engine.skyFlashes.size) {
        val f = engine.skyFlashes[i]
        val a = f.alpha
        if (a <= 0.005f || f.radius <= 1f) continue
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(f.color.copy(alpha = a * 0.95f), Color.Transparent),
                center = Offset(f.x, f.y),
                radius = f.radius,
            ),
            radius = f.radius,
            center = Offset(f.x, f.y),
            blendMode = BlendMode.Plus,
        )
        // 水面倒影兜底
        val refW = f.radius * 0.75f
        val refH = (h - horizonY).coerceAtLeast(1f)
        if (refW > 1f) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(f.color.copy(alpha = a * 0.45f), Color.Transparent),
                    center = Offset(f.x, horizonY + refH * 0.35f),
                    radius = refW * 0.55f,
                ),
                topLeft = Offset(f.x - refW * 0.5f, horizonY),
                size = Size(refW, refH),
                blendMode = BlendMode.Plus,
            )
        }
    }
}

/**
 * 双通道烟花粒子渲染：
 * - `bloomPass = true`：绘制宽柔光晕与主轨迹，经由 GPU Blur 形成摄影级 HDR 光晕溢色
 * - `bloomPass = false`：绘制高对比度炽白细丝核心、12 段渐细彗尾、微尘频闪与霹雳龙蛋十字闪爆
 */
@Composable
private fun FireworkParticlesCanvas(
    engine: NewYearFireworkEngine,
    frameCounter: Int,
    bloomPass: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameCounter
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // 1. 冲击波光环（仅主通道绘制细锐环，Bloom 通道绘制柔光环）
        for (i in 0 until engine.shockwaves.size) {
            val ring = engine.shockwaves[i]
            val t = ring.progress
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            val radius = ring.maxRadius * eased
            val ringAlpha = (1f - t) * (1f - t) * (if (bloomPass) 0.55f else 0.42f)
            if (ringAlpha > 0.01f && radius > 1f) {
                drawCircle(
                    color = ring.color.copy(alpha = ringAlpha),
                    radius = radius,
                    center = Offset(ring.x, ring.y),
                    style = Stroke(width = if (bloomPass) 9f * (1f - t) + 2f else 2.8f * (1f - t) + 0.8f),
                    blendMode = BlendMode.Plus,
                )
            }
        }

        // 2. 升空火箭与尾焰
        for (i in 0 until engine.rockets.size) {
            val r = engine.rockets[i]
            if (r.trailCount >= 2) {
                val widthMul = if (bloomPass) 2.2f else 1.0f
                for (k in 0 until r.trailCount - 1) {
                    val ratio = 1f - k.toFloat() / r.trailCount
                    drawLine(
                        color = lerp(r.primaryColor, BrandPyroPalette.WarmWhite, ratio * 0.72f)
                            .copy(alpha = ratio * 0.88f),
                        start = Offset(r.trailX[k], r.trailY[k]),
                        end = Offset(r.trailX[k + 1], r.trailY[k + 1]),
                        strokeWidth = (3.4f * ratio + 0.7f) * widthMul,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Plus,
                    )
                }
            }
            val headR = if (bloomPass) 22f else 10f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandPyroPalette.Incandescent,
                        r.primaryColor.copy(alpha = 0.82f),
                        Color.Transparent,
                    ),
                    center = Offset(r.x, r.y),
                    radius = headR,
                ),
                radius = headR,
                center = Offset(r.x, r.y),
                blendMode = BlendMode.Plus,
            )
        }

        // 3. 1,650 颗高密物理烟花粒子
        val particles = engine.particles
        for (i in particles.indices) {
            val p = particles[i]
            if (!p.alive) continue
            // Bloom 通道跳过微小背景粉尘以保持极致 120fps 性能与干净光学层次
            if (bloomPass && p.isMicroDust) continue

            val lifeRatio = (p.age / p.lifetime).coerceIn(0f, 1f)
            val fade = (1f - lifeRatio) * (1f - lifeRatio * 0.30f)

            // 霹雳龙蛋瞬时强闪爆
            if (p.isCrackleFlash) {
                val pulse = sin(lifeRatio * kotlin.math.PI.toFloat()).coerceIn(0f, 1f)
                if (pulse > 0.05f) {
                    if (bloomPass) {
                        drawCircle(
                            color = BrandPyroPalette.Champagne.copy(alpha = pulse * 0.90f),
                            radius = p.baseSize * 2.6f,
                            center = Offset(p.x, p.y),
                            blendMode = BlendMode.Plus,
                        )
                    } else {
                        drawStarFlare(
                            center = Offset(p.x, p.y),
                            radius = p.baseSize * 2.9f * pulse,
                            color = BrandPyroPalette.Incandescent,
                            alpha = pulse,
                        )
                    }
                }
                continue
            }

            // 钻石高频频闪
            val strobe = if (p.glitter && lifeRatio > 0.28f) {
                val wave = sin(p.age * 38f + p.glitterPhase)
                if (wave > 0.12f) 1.0f else 0.18f
            } else {
                1.0f
            }
            val alpha = (fade * strobe).coerceIn(0f, 1f)
            if (alpha <= 0.015f) continue

            // 真实热冷却色移：初爆白炽 -> 金属焰色 -> 暗红橙炭火余烬
            val sparkColor = when {
                lifeRatio < 0.14f -> lerp(BrandPyroPalette.Incandescent, p.color, lifeRatio / 0.14f)
                lifeRatio < 0.68f -> p.color
                else -> lerp(p.color, p.coolColor, (lifeRatio - 0.68f) / 0.32f)
            }

            val count = p.trailCount
            if (count >= 2) {
                if (bloomPass) {
                    // Bloom 通道用更粗的 3 段简化折线渲染宽泛光，兼顾电影光晕与极速帧率
                    val step = max(1, (count - 1) / 3)
                    var k = 0
                    while (k < count - 1) {
                        val next = minOf(k + step, count - 1)
                        val segRatio = 1f - k.toFloat() / count
                        drawLine(
                            color = sparkColor.copy(alpha = alpha * segRatio * 0.72f),
                            start = Offset(p.trailX[k], p.trailY[k]),
                            end = Offset(p.trailX[next], p.trailY[next]),
                            strokeWidth = p.baseSize * (1.25f + 1.55f * segRatio),
                            cap = StrokeCap.Round,
                            blendMode = BlendMode.Plus,
                        )
                        k = next
                    }
                } else {
                    for (k in 0 until count - 1) {
                        val segRatio = 1f - k.toFloat() / count
                        val segAlpha = alpha * segRatio * segRatio * 0.84f
                        if (segAlpha <= 0.012f) continue
                        drawLine(
                            color = sparkColor.copy(alpha = segAlpha),
                            start = Offset(p.trailX[k], p.trailY[k]),
                            end = Offset(p.trailX[k + 1], p.trailY[k + 1]),
                            strokeWidth = p.baseSize * (0.24f + 0.82f * segRatio),
                            cap = StrokeCap.Round,
                            blendMode = BlendMode.Plus,
                        )
                    }
                }
            }

            val headR = p.baseSize * (0.44f + 0.46f * (1f - lifeRatio)) *
                (p.age / 0.08f).coerceIn(0.35f, 1f)
            if (bloomPass) {
                drawCircle(
                    color = sparkColor.copy(alpha = alpha * 0.56f),
                    radius = headR * 2.0f,
                    center = Offset(p.x, p.y),
                    blendMode = BlendMode.Plus,
                )
            } else {
                drawCircle(
                    color = sparkColor.copy(alpha = alpha * 0.28f),
                    radius = headR * 2.1f,
                    center = Offset(p.x, p.y),
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    color = lerp(sparkColor, BrandPyroPalette.Incandescent, 0.58f).copy(alpha = alpha),
                    radius = headR,
                    center = Offset(p.x, p.y),
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}

/**
 * 维港/陆家嘴感大都市天际线剪影：
 * 位于烟花层之上、水面倒影之上，使火箭从摩天楼后方冲天而起，
 * 并根据实时礼花闪光坐标动态点亮楼宇屋顶边缘轮廓光与万家暖金灯火。
 */
@Composable
private fun CitySkylineCanvas(
    engine: NewYearFireworkEngine,
    frameCounter: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameCounter
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val horizonY = h * engine.horizonRatio
        val elapsed = engine.elapsedSec
        val flashes = engine.skyFlashes

        // 1. 远景港湾微发光岸线
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    BrandPyroPalette.CobaltBright.copy(alpha = 0.25f),
                    BrandPyroPalette.MoltenGold.copy(alpha = 0.42f),
                    BrandPyroPalette.Vermilion.copy(alpha = 0.24f),
                    Color.Transparent,
                ),
            ),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 2.0f,
            blendMode = BlendMode.Plus,
        )

        // 2. 摩天楼群剪影 + 实时动态顶缘轮廓光 + 万家灯火
        for (i in 0 until engine.skyline.size) {
            val b = engine.skyline[i]
            val bx = b.nx * w
            val bw = b.widthN * w
            val bh = b.heightN * h
            val topY = horizonY - bh

            // 计算此刻上方礼花投射到该楼宇顶部的实时反光颜色
            var rimR = 0.16f
            var rimG = 0.22f
            var rimB = 0.42f
            var rimPower = 0.22f
            val centerX = bx + bw * 0.5f
            for (fIdx in 0 until flashes.size) {
                val f = flashes[fIdx]
                val dx = abs(centerX - f.x) / w
                val influence = (1f - dx * 2.1f).coerceIn(0f, 1f) * f.alpha * 2.4f
                if (influence > 0.01f) {
                    rimR += f.color.red * influence
                    rimG += f.color.green * influence
                    rimB += f.color.blue * influence
                    rimPower += influence
                }
            }
            val rimColor = Color(
                red = rimR.coerceIn(0f, 1f),
                green = rimG.coerceIn(0f, 1f),
                blue = rimB.coerceIn(0f, 1f),
                alpha = rimPower.coerceIn(0.18f, 0.92f),
            )

            // 楼宇剪影主体（深黑曜石渐变，底部融入岸线）
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F20), Color(0xFF050712)),
                    startY = topY,
                    endY = horizonY,
                ),
                topLeft = Offset(bx, topY),
                size = Size(bw, bh + 2f),
            )

            // 楼顶被高空烟花照亮的金属轮廓细线
            drawLine(
                color = rimColor,
                start = Offset(bx, topY),
                end = Offset(bx + bw, topY),
                strokeWidth = 1.6f,
                blendMode = BlendMode.Plus,
            )

            // 地标建筑尖塔 + 闪烁航空红色信标灯
            if (b.hasSpire) {
                val spireTopY = topY - b.spireHeightN * h
                drawLine(
                    color = Color(0xFF1A223D),
                    start = Offset(centerX, topY),
                    end = Offset(centerX, spireTopY),
                    strokeWidth = if (b.isHeroTower) 2.4f else 1.5f,
                )
                if (b.hasBeacon) {
                    val blink = 0.35f + 0.65f * (0.5f + 0.5f * sin(elapsed * 3.4f + b.windowSeed))
                    drawCircle(
                        color = BrandPyroPalette.ImperialRed.copy(alpha = blink * 0.55f),
                        radius = 5.5f,
                        center = Offset(centerX, spireTopY),
                        blendMode = BlendMode.Plus,
                    )
                    drawCircle(
                        color = Color(0xFFFFA8B0).copy(alpha = blink),
                        radius = 1.6f,
                        center = Offset(centerX, spireTopY),
                        blendMode = BlendMode.Plus,
                    )
                }
            }

            // 精致微缩暖金写字楼窗格灯火
            val padX = bw * 0.16f
            val padY = bh * 0.12f
            val usableW = (bw - padX * 2f).coerceAtLeast(1f)
            val usableH = (bh - padY * 1.6f).coerceAtLeast(1f)
            val stepX = usableW / b.windowCols
            val stepY = usableH / b.windowRows
            val winW = (stepX * 0.44f).coerceIn(1.2f, 3.2f)
            val winH = (stepY * 0.38f).coerceIn(1.2f, 2.8f)

            for (row in 0 until b.windowRows) {
                for (col in 0 until b.windowCols) {
                    val hash = ((b.windowSeed + row * 73 + col * 197) * 2654435761L) ushr 24
                    if ((hash % 10L) < 6L) continue // ~40% 亮灯率，自然真实
                    val isCool = (hash % 17L) == 0L
                    val winAlpha = 0.30f + ((hash % 5L) * 0.11f)
                    val wx = bx + padX + col * stepX
                    val wy = topY + padY + row * stepY
                    drawRect(
                        color = (if (isCool) BrandPyroPalette.CobaltIce else BrandPyroPalette.Champagne)
                            .copy(alpha = winAlpha),
                        topLeft = Offset(wx, wy),
                        size = Size(winW, winH),
                    )
                }
            }
        }
    }
}
