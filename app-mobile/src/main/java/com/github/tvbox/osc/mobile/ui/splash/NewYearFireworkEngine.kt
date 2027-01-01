package com.github.tvbox.osc.mobile.ui.splash

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Koreplay 2027 元旦真实现场级烟花色板：
 * 将品牌包豪斯三原色（钴蓝 #2F45FF / 朱红 #FF5B3A / 流金 #FFC21F）与真实金属焰色反应
 * （钠金、锶红、铜蓝、钛白、炭火余烬）融合，配合物理热冷却色移，告别廉价塑料荧光感。
 */
internal object BrandPyroPalette {
    val Cobalt = Color(0xFF2F45FF)
    val CobaltBright = Color(0xFF5E82FF)
    val CobaltIce = Color(0xFFB4CCFF)

    val Vermilion = Color(0xFFFF5B3A)
    val ImperialRed = Color(0xFFFF2E43)
    val CoralGlow = Color(0xFFFF8F66)

    val Gold = Color(0xFFFFC21F)
    val MoltenGold = Color(0xFFFFD86B)
    val Champagne = Color(0xFFFFECC2)
    val EmberOrange = Color(0xFFE0641A)
    val WarmWhite = Color(0xFFFFF8E6)
    val Incandescent = Color(0xFFFFFFFF)

    val TitaniumCyan = Color(0xFF9EEFFF)
    val VioletPulse = Color(0xFF9566FF)

    val SkyTop = Color(0xFF02030A)
    val SkyMid = Color(0xFF070C1E)
    val SkyHorizon = Color(0xFF131B36)
}

internal enum class ShellStyle {
    /** 锦冠金瀑（Kamuro）：超高密度流金垂柳 + 实时洒金尾尘 + 末端霹雳炸裂 */
    KAMURO_GOLD_CASCADE,
    /** 品牌三原色双蕊大牡丹：内蕊钴蓝 + 中环朱红 + 外冠流金 */
    BRAND_TRIAD_PEONY,
    /** 经典菊花礼花：立体 3D 球形长彗尾 + 炽白中心核 */
    CHRYSANTHEMUM,
    /** 爆裂龙蛋菊（Dragon Egg Crackle）：绽放后半程触发数十颗高光劈啪闪爆 */
    CRACKLE_CROWN,
    /** 二次裂变子母弹（Crossette）：重型主弹在空中二次爆裂成花簇 */
    CROSSETTE,
    /** 维港低空扇形流星彗星（Comet Fan）：粗壮金尾滑翔弧线 */
    WATERFRONT_COMET,
    /** 交互定制礼花 */
    TAP_MEGA_BURST,
}

internal data class StarPoint(
    val nx: Float,
    val ny: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val tint: Color,
)

internal data class CityBuilding(
    val nx: Float,
    val widthN: Float,
    val heightN: Float,
    val hasSpire: Boolean,
    val spireHeightN: Float,
    val hasBeacon: Boolean,
    val windowCols: Int,
    val windowRows: Int,
    val windowSeed: Int,
    val isHeroTower: Boolean = false,
)

internal class SmokePuff {
    var alive: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var startRadius: Float = 12f
    var endRadius: Float = 68f
    var age: Float = 0f
    var lifetime: Float = 2.6f
    var baseAlpha: Float = 0.14f
    var tint: Color = Color(0xFF9AA5C2)

    fun reset(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        startRadius: Float,
        endRadius: Float,
        lifetime: Float,
        baseAlpha: Float,
        tint: Color,
    ) {
        this.alive = true
        this.x = x
        this.y = y
        this.vx = vx
        this.vy = vy
        this.startRadius = startRadius
        this.endRadius = endRadius
        this.age = 0f
        this.lifetime = lifetime
        this.baseAlpha = baseAlpha
        this.tint = tint
    }
}

internal class RocketEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val targetY: Float,
    val style: ShellStyle,
    val primaryColor: Color,
    val secondaryColor: Color,
    val scale: Float,
    val wobblePhase: Float,
    val shakePower: Float,
    var age: Float = 0f,
    var alive: Boolean = true,
) {
    val trailX = FloatArray(ROCKET_TRAIL_POINTS)
    val trailY = FloatArray(ROCKET_TRAIL_POINTS)
    var trailCount: Int = 0

    fun recordTrail(px: Float, py: Float) {
        val count = min(trailCount, ROCKET_TRAIL_POINTS - 1)
        for (i in count downTo 1) {
            trailX[i] = trailX[i - 1]
            trailY[i] = trailY[i - 1]
        }
        trailX[0] = px
        trailY[0] = py
        if (trailCount < ROCKET_TRAIL_POINTS) trailCount++
    }

    companion object {
        const val ROCKET_TRAIL_POINTS = 14
    }
}

internal class SparkParticle {
    var alive: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var drag: Float = 0.962f
    var gravity: Float = 160f
    var age: Float = 0f
    var lifetime: Float = 1.6f
    var baseSize: Float = 3f
    var color: Color = BrandPyroPalette.Gold
    var coolColor: Color = BrandPyroPalette.EmberOrange
    var glitter: Boolean = false
    var glitterPhase: Float = 0f
    var shedProbability: Float = 0f
    var crackleAt: Float = -1f
    var hasCrackled: Boolean = false
    var splitAt: Float = -1f
    var hasSplit: Boolean = false
    var isMicroDust: Boolean = false
    var isCrackleFlash: Boolean = false

    // 12 段高密运动轨迹，呈现真实长曝光丝带感与垂柳曲线
    val trailX = FloatArray(TRAIL_CAPACITY)
    val trailY = FloatArray(TRAIL_CAPACITY)
    var trailCount: Int = 0

    fun reset(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        drag: Float,
        gravity: Float,
        lifetime: Float,
        baseSize: Float,
        color: Color,
        coolColor: Color,
        glitter: Boolean,
        glitterPhase: Float,
        shedProbability: Float = 0f,
        crackleAt: Float = -1f,
        splitAt: Float = -1f,
        isMicroDust: Boolean = false,
        isCrackleFlash: Boolean = false,
    ) {
        this.alive = true
        this.x = x
        this.y = y
        this.vx = vx
        this.vy = vy
        this.drag = drag
        this.gravity = gravity
        this.age = 0f
        this.lifetime = lifetime
        this.baseSize = baseSize
        this.color = color
        this.coolColor = coolColor
        this.glitter = glitter
        this.glitterPhase = glitterPhase
        this.shedProbability = shedProbability
        this.crackleAt = crackleAt
        this.hasCrackled = false
        this.splitAt = splitAt
        this.hasSplit = false
        this.isMicroDust = isMicroDust
        this.isCrackleFlash = isCrackleFlash
        this.trailX[0] = x
        this.trailY[0] = y
        this.trailCount = 1
    }

    fun pushTrail(px: Float, py: Float) {
        val last = min(trailCount, TRAIL_CAPACITY - 1)
        for (i in last downTo 1) {
            trailX[i] = trailX[i - 1]
            trailY[i] = trailY[i - 1]
        }
        trailX[0] = px
        trailY[0] = py
        if (trailCount < TRAIL_CAPACITY) trailCount++
    }

    companion object {
        const val TRAIL_CAPACITY = 12
    }
}

internal class ShockwaveRing(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val color: Color,
    val duration: Float = 0.62f,
    var age: Float = 0f,
) {
    val progress: Float get() = (age / duration).coerceIn(0f, 1f)
    val alive: Boolean get() = age < duration
}

internal class SkyFlash(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val peakAlpha: Float,
    val duration: Float = 0.85f,
    var age: Float = 0f,
) {
    val alpha: Float
        get() {
            val t = (age / duration).coerceIn(0f, 1f)
            return peakAlpha * exp(-t * 3.1f) * (1f - t)
        }
    val alive: Boolean get() = age < duration
}

private data class ScheduledCue(
    val timeSec: Float,
    val launchNx: Float,
    val targetNx: Float,
    val targetNy: Float,
    val style: ShellStyle,
    val primaryColor: Color,
    val secondaryColor: Color,
    val scale: Float,
    val shakePower: Float = 0.35f,
    val instantBurst: Boolean = false,
)

/**
 * 电影实拍级元旦烟花物理与舞台引擎（60~120fps 零 GC 逐帧模拟）：
 * - 1,650 颗预分配粒子池 + 140 团真实体积烟雾云团
 * - 实时洒金尾尘（Spark Shedding）、末端霹雳龙蛋闪爆（Dragon Egg Crackle）、二次裂变子母弹
 * - 维港级低空扇形流星齐射（Comet Fan）与主爆物理冲击震屏（Camera Shake）
 * - 程序化现代大都市天际线建筑群（含地标尖塔与航空信标灯），与水面倒影共同确立宏大空间尺度
 */
internal class NewYearFireworkEngine(
    seed: Int = 20270101,
) {
    private val rng = Random(seed)

    val horizonRatio: Float = 0.815f

    val stars: List<StarPoint> = List(92) {
        val pick = rng.nextFloat()
        val tint = when {
            pick < 0.56f -> Color.White
            pick < 0.78f -> BrandPyroPalette.CobaltIce
            pick < 0.92f -> BrandPyroPalette.Champagne
            else -> BrandPyroPalette.CoralGlow
        }
        StarPoint(
            nx = rng.nextFloat(),
            ny = rng.nextFloat() * 0.68f,
            radius = 0.7f + rng.nextFloat() * 1.7f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            speed = 1.0f + rng.nextFloat() * 2.8f,
            tint = tint,
        )
    }

    /** 维港/陆家嘴感现代天际线轮廓，锚定宏大尺度感 */
    val skyline: List<CityBuilding> = buildSkyline(Random(seed xor 0x5A3C))

    val rockets = ArrayList<RocketEntity>(24)
    val shockwaves = ArrayList<ShockwaveRing>(20)
    val skyFlashes = ArrayList<SkyFlash>(20)
    val particles = Array(MAX_PARTICLES) { SparkParticle() }
    val smokePuffs = Array(MAX_SMOKE_PUFFS) { SmokePuff() }

    private var particleCursor = 0
    private var smokeCursor = 0
    private var viewportW = 1080f
    private var viewportH = 2400f
    private var nextCueIndex = 0
    private var tapColorCycle = 0

    var elapsedSec: Float = 0f
        private set

    var majorBurstCount: Int = 0
        private set

    /** 主爆冲击引起的指数衰减物理镜头微震（px） */
    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set
    private var shakeEnergy: Float = 0f
    private var shakePhase: Float = 0f

    // 5.8 秒跨年大典级多幕烟花交响乐
    private val choreography: List<ScheduledCue> = listOf(
        // Act I (0.02s ~ 0.58s): 跨年启幕 —— 港湾两侧斜向弧线升空 + 中轴主炮冲天，引爆 2026 -> 2027 翻转
        ScheduledCue(
            timeSec = 0.02f,
            launchNx = 0.34f,
            targetNx = 0.19f,
            targetNy = 0.22f,
            style = ShellStyle.CHRYSANTHEMUM,
            primaryColor = BrandPyroPalette.CobaltBright,
            secondaryColor = BrandPyroPalette.TitaniumCyan,
            scale = 1.08f,
            shakePower = 0.35f,
        ),
        ScheduledCue(
            timeSec = 0.04f,
            launchNx = 0.66f,
            targetNx = 0.81f,
            targetNy = 0.20f,
            style = ShellStyle.CHRYSANTHEMUM,
            primaryColor = BrandPyroPalette.ImperialRed,
            secondaryColor = BrandPyroPalette.MoltenGold,
            scale = 1.10f,
            shakePower = 0.35f,
        ),
        ScheduledCue(
            timeSec = 0.06f,
            launchNx = 0.50f,
            targetNx = 0.50f,
            targetNy = 0.15f,
            style = ShellStyle.KAMURO_GOLD_CASCADE,
            primaryColor = BrandPyroPalette.MoltenGold,
            secondaryColor = BrandPyroPalette.WarmWhite,
            scale = 1.34f,
            shakePower = 0.85f,
        ),

        // Act II (0.64s): 2026 -> 2027 零点翻页主爆！品牌三原色巨型双蕊大牡丹 + 强冲击震屏
        ScheduledCue(
            timeSec = 0.64f,
            launchNx = 0.50f,
            targetNx = 0.50f,
            targetNy = 0.37f,
            style = ShellStyle.BRAND_TRIAD_PEONY,
            primaryColor = BrandPyroPalette.Gold,
            secondaryColor = BrandPyroPalette.CobaltBright,
            scale = 1.28f,
            shakePower = 1.0f,
            instantBurst = true,
        ),

        // Act III (1.08s ~ 2.05s): 左右天际线锦冠金瀑 + 爆裂龙蛋 + 二次裂变子母弹
        ScheduledCue(
            timeSec = 1.08f,
            launchNx = 0.16f,
            targetNx = 0.17f,
            targetNy = 0.26f,
            style = ShellStyle.KAMURO_GOLD_CASCADE,
            primaryColor = BrandPyroPalette.MoltenGold,
            secondaryColor = BrandPyroPalette.Champagne,
            scale = 1.16f,
            shakePower = 0.45f,
        ),
        ScheduledCue(
            timeSec = 1.34f,
            launchNx = 0.84f,
            targetNx = 0.83f,
            targetNy = 0.25f,
            style = ShellStyle.CROSSETTE,
            primaryColor = BrandPyroPalette.Vermilion,
            secondaryColor = BrandPyroPalette.Gold,
            scale = 1.12f,
            shakePower = 0.45f,
        ),
        ScheduledCue(
            timeSec = 1.72f,
            launchNx = 0.33f,
            targetNx = 0.32f,
            targetNy = 0.18f,
            style = ShellStyle.CRACKLE_CROWN,
            primaryColor = BrandPyroPalette.CobaltBright,
            secondaryColor = BrandPyroPalette.TitaniumCyan,
            scale = 1.15f,
            shakePower = 0.50f,
        ),
        ScheduledCue(
            timeSec = 1.96f,
            launchNx = 0.68f,
            targetNx = 0.69f,
            targetNy = 0.19f,
            style = ShellStyle.KAMURO_GOLD_CASCADE,
            primaryColor = BrandPyroPalette.Gold,
            secondaryColor = BrandPyroPalette.Vermilion,
            scale = 1.20f,
            shakePower = 0.55f,
        ),

        // Act IV (2.32s ~ 2.60s): 维港级低空 5 连发金色扇形流星排射（从左到右扫过天际线）
        ScheduledCue(2.32f, 0.24f, 0.14f, 0.50f, ShellStyle.WATERFRONT_COMET, BrandPyroPalette.MoltenGold, BrandPyroPalette.Champagne, 0.78f, 0.12f),
        ScheduledCue(2.39f, 0.37f, 0.31f, 0.44f, ShellStyle.WATERFRONT_COMET, BrandPyroPalette.Vermilion, BrandPyroPalette.MoltenGold, 0.82f, 0.12f),
        ScheduledCue(2.46f, 0.50f, 0.50f, 0.40f, ShellStyle.WATERFRONT_COMET, BrandPyroPalette.Gold, BrandPyroPalette.WarmWhite, 0.86f, 0.18f),
        ScheduledCue(2.53f, 0.63f, 0.69f, 0.44f, ShellStyle.WATERFRONT_COMET, BrandPyroPalette.CobaltBright, BrandPyroPalette.TitaniumCyan, 0.82f, 0.12f),
        ScheduledCue(2.60f, 0.76f, 0.86f, 0.50f, ShellStyle.WATERFRONT_COMET, BrandPyroPalette.MoltenGold, BrandPyroPalette.Champagne, 0.78f, 0.12f),

        // Act V (2.92s ~ 3.90s): 终章万象盛典（漫天金瀑 + 品牌三原色巨弹 + 霹雳星雨）
        ScheduledCue(
            timeSec = 2.92f,
            launchNx = 0.22f,
            targetNx = 0.21f,
            targetNy = 0.21f,
            style = ShellStyle.CRACKLE_CROWN,
            primaryColor = BrandPyroPalette.ImperialRed,
            secondaryColor = BrandPyroPalette.MoltenGold,
            scale = 1.22f,
            shakePower = 0.60f,
        ),
        ScheduledCue(
            timeSec = 3.04f,
            launchNx = 0.78f,
            targetNx = 0.79f,
            targetNy = 0.21f,
            style = ShellStyle.BRAND_TRIAD_PEONY,
            primaryColor = BrandPyroPalette.CobaltBright,
            secondaryColor = BrandPyroPalette.Vermilion,
            scale = 1.22f,
            shakePower = 0.60f,
        ),
        ScheduledCue(
            timeSec = 3.22f,
            launchNx = 0.50f,
            targetNx = 0.50f,
            targetNy = 0.15f,
            style = ShellStyle.KAMURO_GOLD_CASCADE,
            primaryColor = BrandPyroPalette.MoltenGold,
            secondaryColor = BrandPyroPalette.Incandescent,
            scale = 1.46f,
            shakePower = 0.95f,
        ),
        ScheduledCue(
            timeSec = 3.68f,
            launchNx = 0.36f,
            targetNx = 0.35f,
            targetNy = 0.26f,
            style = ShellStyle.CROSSETTE,
            primaryColor = BrandPyroPalette.CobaltBright,
            secondaryColor = BrandPyroPalette.Gold,
            scale = 1.08f,
            shakePower = 0.40f,
        ),
        ScheduledCue(
            timeSec = 3.80f,
            launchNx = 0.64f,
            targetNx = 0.66f,
            targetNy = 0.27f,
            style = ShellStyle.CRACKLE_CROWN,
            primaryColor = BrandPyroPalette.Gold,
            secondaryColor = BrandPyroPalette.Vermilion,
            scale = 1.10f,
            shakePower = 0.40f,
        ),
    )

    fun setViewport(width: Float, height: Float) {
        if (width > 1f && height > 1f) {
            viewportW = width
            viewportH = height
        }
    }

    /** 用户轻触夜空：在指尖即时爆放一朵超高密度品牌定制礼花（带烟幕、水面倒影与震屏）。 */
    fun triggerTapBurst(x: Float, y: Float) {
        val clampedX = x.coerceIn(viewportW * 0.06f, viewportW * 0.94f)
        val clampedY = y.coerceIn(viewportH * 0.07f, viewportH * (horizonRatio - 0.06f))
        val pick = tapColorCycle++ % 4
        val (style, primary, secondary) = when (pick) {
            0 -> Triple(ShellStyle.KAMURO_GOLD_CASCADE, BrandPyroPalette.MoltenGold, BrandPyroPalette.WarmWhite)
            1 -> Triple(ShellStyle.BRAND_TRIAD_PEONY, BrandPyroPalette.CobaltBright, BrandPyroPalette.Vermilion)
            2 -> Triple(ShellStyle.CRACKLE_CROWN, BrandPyroPalette.ImperialRed, BrandPyroPalette.Gold)
            else -> Triple(ShellStyle.TAP_MEGA_BURST, BrandPyroPalette.TitaniumCyan, BrandPyroPalette.CobaltBright)
        }
        detonate(
            x = clampedX,
            y = clampedY,
            style = style,
            primaryColor = primary,
            secondaryColor = secondary,
            scale = 1.05f,
            shakePower = 0.48f,
        )
    }

    fun step(rawDeltaSec: Float) {
        val dt = rawDeltaSec.coerceIn(0.001f, 0.040f)
        elapsedSec += dt

        // 1. 推进编排时间轴
        while (nextCueIndex < choreography.size && choreography[nextCueIndex].timeSec <= elapsedSec) {
            val cue = choreography[nextCueIndex++]
            if (cue.instantBurst) {
                detonate(
                    x = cue.targetNx * viewportW,
                    y = cue.targetNy * viewportH,
                    style = cue.style,
                    primaryColor = cue.primaryColor,
                    secondaryColor = cue.secondaryColor,
                    scale = cue.scale,
                    shakePower = cue.shakePower,
                )
            } else {
                launchRocket(cue)
            }
        }

        // 2. 更新物理镜头微震
        if (shakeEnergy > 0.005f) {
            shakeEnergy *= exp(-dt * 7.8f)
            shakePhase += dt * 62f
            val amp = shakeEnergy * min(viewportW, viewportH) * 0.0085f
            shakeOffsetX = sin(shakePhase * 1.13f) * amp
            shakeOffsetY = cos(shakePhase * 0.91f) * amp * 0.85f
        } else {
            shakeEnergy = 0f
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }

        // 3. 更新升空火箭（从天际线后方港湾升空，带真实烟迹与尾焰火星）
        val rocketGravity = viewportH * 0.28f
        var rIdx = rockets.size - 1
        while (rIdx >= 0) {
            val r = rockets[rIdx]
            r.age += dt
            val wobble = sin(r.age * 18f + r.wobblePhase) * viewportW * 0.015f
            r.x += (r.vx + wobble) * dt
            r.y += r.vy * dt
            r.vy += rocketGravity * dt
            r.recordTrail(r.x, r.y)

            // 升空烟雾团
            if (rng.nextFloat() < 0.48f) {
                spawnSmoke(
                    x = r.x + (rng.nextFloat() - 0.5f) * 6f,
                    y = r.y + 6f,
                    vx = (rng.nextFloat() - 0.5f) * 14f + 6f,
                    vy = -8f + rng.nextFloat() * 14f,
                    startRadius = 5f,
                    endRadius = 26f + rng.nextFloat() * 14f,
                    lifetime = 1.4f + rng.nextFloat() * 0.8f,
                    baseAlpha = 0.09f,
                    tint = Color(0xFFA8B4CC),
                )
            }
            // 升空炽热炭火尾尘
            if (rng.nextFloat() < 0.85f) {
                spawnParticle(
                    x = r.x + (rng.nextFloat() - 0.5f) * 4f,
                    y = r.y + 5f,
                    vx = (rng.nextFloat() - 0.5f) * 40f,
                    vy = 55f + rng.nextFloat() * 95f,
                    drag = 0.91f,
                    gravity = 130f,
                    lifetime = 0.24f + rng.nextFloat() * 0.18f,
                    baseSize = 1.7f + rng.nextFloat() * 1.4f,
                    color = BrandPyroPalette.Champagne,
                    coolColor = BrandPyroPalette.EmberOrange,
                    glitter = true,
                    isMicroDust = true,
                )
            }

            if (r.y <= r.targetY || r.vy >= -20f || r.age > 1.15f) {
                detonate(r.x, r.y, r.style, r.primaryColor, r.secondaryColor, r.scale, r.shakePower)
                rockets.removeAt(rIdx)
            }
            rIdx--
        }

        // 4. 更新烟花粒子（空气阻力、微风飘移、重力下垂、洒金尾尘、子母裂变、霹雳龙蛋闪爆）
        val dragStep = dt * 60f
        val windX = viewportW * 0.008f
        for (i in particles.indices) {
            val p = particles[i]
            if (!p.alive) continue
            p.age += dt
            if (p.age >= p.lifetime) {
                p.alive = false
                continue
            }

            // 二次裂变子母弹
            if (!p.hasSplit && p.splitAt > 0f && p.age >= p.splitAt) {
                p.hasSplit = true
                spawnCrossetteMiniBurst(p.x, p.y, p.color, p.coolColor)
                p.alive = false
                continue
            }

            // 霹雳龙蛋末端闪爆（短促刺眼的白色星爆）
            if (!p.hasCrackled && p.crackleAt > 0f && p.age >= p.crackleAt) {
                p.hasCrackled = true
                spawnCracklePop(p.x, p.y)
            }

            val dragFactor = exp(ln(p.drag.toDouble()) * dragStep).toFloat()
            p.vx = p.vx * dragFactor + windX * dt
            p.vy = p.vy * dragFactor + p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.pushTrail(p.x, p.y)

            // 锦冠/垂柳主星在飞行中持续洒出细腻金粉尾尘
            if (p.shedProbability > 0f && p.age < p.lifetime * 0.72f && rng.nextFloat() < p.shedProbability * dragStep) {
                spawnParticle(
                    x = p.x + (rng.nextFloat() - 0.5f) * 3f,
                    y = p.y + (rng.nextFloat() - 0.5f) * 3f,
                    vx = p.vx * 0.14f + (rng.nextFloat() - 0.5f) * 26f,
                    vy = p.vy * 0.14f + (rng.nextFloat() - 0.5f) * 22f,
                    drag = 0.90f,
                    gravity = p.gravity * 0.55f,
                    lifetime = 0.24f + rng.nextFloat() * 0.28f,
                    baseSize = 1.25f + rng.nextFloat() * 0.95f,
                    color = BrandPyroPalette.Champagne,
                    coolColor = BrandPyroPalette.EmberOrange,
                    glitter = true,
                    isMicroDust = true,
                )
            }
        }

        // 5. 更新体积烟雾团（受微风缓慢扩散漂浮）
        for (i in smokePuffs.indices) {
            val s = smokePuffs[i]
            if (!s.alive) continue
            s.age += dt
            if (s.age >= s.lifetime) {
                s.alive = false
                continue
            }
            s.x += (s.vx + windX * 0.65f) * dt
            s.y += s.vy * dt
            s.vx *= 0.985f
            s.vy *= 0.985f
        }

        // 6. 更新冲击波与天幕光照
        var wIdx = shockwaves.size - 1
        while (wIdx >= 0) {
            val w = shockwaves[wIdx]
            w.age += dt
            if (!w.alive) shockwaves.removeAt(wIdx)
            wIdx--
        }
        var fIdx = skyFlashes.size - 1
        while (fIdx >= 0) {
            val f = skyFlashes[fIdx]
            f.age += dt
            if (!f.alive) skyFlashes.removeAt(fIdx)
            fIdx--
        }
    }

    private fun launchRocket(cue: ScheduledCue) {
        val startX = cue.launchNx * viewportW
        val startY = viewportH * (horizonRatio + 0.01f)
        val targetX = cue.targetNx * viewportW
        val targetY = cue.targetNy * viewportH
        val flightTime = if (cue.style == ShellStyle.WATERFRONT_COMET) 0.36f else 0.44f + rng.nextFloat() * 0.08f
        val rocketGravity = viewportH * 0.28f
        val vx = (targetX - startX) / flightTime
        val vy = (targetY - startY - 0.5f * rocketGravity * flightTime * flightTime) / flightTime
        val rocket = RocketEntity(
            x = startX,
            y = startY,
            vx = vx,
            vy = vy,
            targetY = targetY,
            style = cue.style,
            primaryColor = cue.primaryColor,
            secondaryColor = cue.secondaryColor,
            scale = cue.scale,
            wobblePhase = rng.nextFloat() * 6.28f,
            shakePower = cue.shakePower,
        )
        rocket.recordTrail(startX, startY)
        rockets.add(rocket)
    }

    private fun detonate(
        x: Float,
        y: Float,
        style: ShellStyle,
        primaryColor: Color,
        secondaryColor: Color,
        scale: Float,
        shakePower: Float,
    ) {
        majorBurstCount++
        val unit = min(viewportW, viewportH) * 0.36f * scale

        // 物理冲击微震
        if (shakePower > 0.05f) {
            shakeEnergy = max(shakeEnergy, shakePower)
        }

        // 爆炸中心多团扩散烟幕（后续附近礼花会照亮这片烟幕）
        val smokeCount = if (style == ShellStyle.WATERFRONT_COMET) 3 else 7
        for (k in 0 until smokeCount) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = unit * (0.04f + rng.nextFloat() * 0.09f)
            spawnSmoke(
                x = x + cos(angle) * unit * 0.08f,
                y = y + sin(angle) * unit * 0.08f,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd - 12f,
                startRadius = unit * 0.14f,
                endRadius = unit * (0.62f + rng.nextFloat() * 0.35f),
                lifetime = 2.4f + rng.nextFloat() * 1.4f,
                baseAlpha = if (style == ShellStyle.WATERFRONT_COMET) 0.07f else 0.12f,
                tint = primaryColor,
            )
        }

        // 强光照闪光（直接驱动 AGSL GPU 云雾照亮 + 港湾水面波纹倒影 + 变形镜头眩光）
        if (skyFlashes.size >= 14) skyFlashes.removeAt(0)
        skyFlashes.add(
            SkyFlash(
                x = x,
                y = y,
                radius = unit * 2.65f,
                color = primaryColor,
                peakAlpha = when (style) {
                    ShellStyle.BRAND_TRIAD_PEONY, ShellStyle.KAMURO_GOLD_CASCADE -> 0.52f
                    ShellStyle.WATERFRONT_COMET -> 0.24f
                    else -> 0.38f
                },
                duration = if (style == ShellStyle.KAMURO_GOLD_CASCADE) 1.10f else 0.82f,
            ),
        )

        if (style != ShellStyle.WATERFRONT_COMET) {
            if (shockwaves.size >= 14) shockwaves.removeAt(0)
            shockwaves.add(
                ShockwaveRing(
                    x = x,
                    y = y,
                    maxRadius = unit * (if (style == ShellStyle.BRAND_TRIAD_PEONY) 1.55f else 1.08f),
                    color = primaryColor,
                    duration = if (style == ShellStyle.BRAND_TRIAD_PEONY) 0.78f else 0.54f,
                ),
            )
        }

        when (style) {
            ShellStyle.KAMURO_GOLD_CASCADE -> emitKamuroGoldCascade(x, y, unit, primaryColor, secondaryColor)
            ShellStyle.BRAND_TRIAD_PEONY -> emitBrandTriadPeony(x, y, unit)
            ShellStyle.CHRYSANTHEMUM -> emitChrysanthemum(x, y, unit, primaryColor, secondaryColor)
            ShellStyle.CRACKLE_CROWN -> emitCrackleCrown(x, y, unit, primaryColor, secondaryColor)
            ShellStyle.CROSSETTE -> emitCrossette(x, y, unit, primaryColor, secondaryColor)
            ShellStyle.WATERFRONT_COMET -> emitWaterfrontComet(x, y, unit, primaryColor, secondaryColor)
            ShellStyle.TAP_MEGA_BURST -> emitTapMegaBurst(x, y, unit, primaryColor, secondaryColor)
        }
    }

    /** 日本花火顶级「锦冠金瀑（Kamuro）」：超高密度垂丝 + 持续洒金尾尘 + 末端微裂 */
    private fun emitKamuroGoldCascade(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val count = 112
        for (i in 0 until count) {
            val theta = (2.0 * PI * i / count).toFloat() + (rng.nextFloat() - 0.5f) * 0.08f
            val u = rng.nextFloat() * 2f - 1f
            val r3d = sqrt(max(0f, 1f - u * u))
            val speed = unit * (0.42f + 0.96f * r3d) * (0.90f + rng.nextFloat() * 0.24f)
            val life = 1.85f + rng.nextFloat() * 0.72f
            val startOffset = 8f + rng.nextFloat() * 14f
            spawnParticle(
                x = x + cos(theta) * startOffset,
                y = y + sin(theta) * startOffset,
                vx = cos(theta) * speed,
                vy = sin(theta) * speed * 0.92f - unit * 0.08f,
                drag = 0.965f,
                gravity = unit * 0.86f, // 优雅垂瀑弧线
                lifetime = life,
                baseSize = 2.0f + rng.nextFloat() * 1.4f,
                color = if (i % 5 == 0) secondary else primary,
                coolColor = BrandPyroPalette.EmberOrange,
                glitter = true,
                shedProbability = if (i % 2 == 0) 0.24f else 0.0f,
                crackleAt = if (i % 7 == 0) life * (0.62f + rng.nextFloat() * 0.18f) else -1f,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.42f, 22, BrandPyroPalette.WarmWhite)
    }

    /** Koreplay 专属三层品牌双蕊大牡丹（内蕊钴蓝 + 中环朱红 + 外冠流金） */
    private fun emitBrandTriadPeony(x: Float, y: Float, unit: Float) {
        // 外冠：流金 52 颗
        val outer = 52
        for (i in 0 until outer) {
            val angle = (2.0 * PI * i / outer).toFloat() + (rng.nextFloat() - 0.5f) * 0.04f
            val speed = unit * (1.28f + (rng.nextFloat() - 0.5f) * 0.12f)
            val life = 1.55f + rng.nextFloat() * 0.42f
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.958f,
                gravity = unit * 0.54f,
                lifetime = life,
                baseSize = 3.1f + rng.nextFloat() * 1.1f,
                color = BrandPyroPalette.MoltenGold,
                coolColor = BrandPyroPalette.EmberOrange,
                glitter = i % 2 == 0,
                shedProbability = if (i % 3 == 0) 0.18f else 0f,
                crackleAt = if (i % 6 == 0) life * 0.68f else -1f,
            )
        }
        // 中环：朱红 38 颗
        val mid = 38
        for (i in 0 until mid) {
            val angle = (2.0 * PI * i / mid).toFloat() + 0.09f
            val speed = unit * (0.88f + (rng.nextFloat() - 0.5f) * 0.10f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.954f,
                gravity = unit * 0.46f,
                lifetime = 1.32f + rng.nextFloat() * 0.34f,
                baseSize = 2.9f + rng.nextFloat() * 1.0f,
                color = BrandPyroPalette.Vermilion,
                coolColor = BrandPyroPalette.ImperialRed,
                glitter = true,
            )
        }
        // 内蕊：包豪斯钴蓝 28 颗
        val inner = 28
        for (i in 0 until inner) {
            val angle = (2.0 * PI * i / inner).toFloat()
            val speed = unit * (0.52f + (rng.nextFloat() - 0.5f) * 0.10f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.948f,
                gravity = unit * 0.34f,
                lifetime = 1.12f + rng.nextFloat() * 0.28f,
                baseSize = 2.8f + rng.nextFloat() * 0.9f,
                color = BrandPyroPalette.CobaltBright,
                coolColor = BrandPyroPalette.Cobalt,
                glitter = true,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.36f, 20, BrandPyroPalette.Incandescent)
    }

    private fun emitChrysanthemum(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val count = 94
        for (i in 0 until count) {
            val theta = rng.nextFloat() * 2f * PI.toFloat()
            val u = rng.nextFloat() * 2f - 1f
            val r3d = sqrt(max(0f, 1f - u * u))
            val speed = unit * (0.38f + 0.92f * r3d) * (0.92f + rng.nextFloat() * 0.22f)
            val tint = if (rng.nextFloat() < 0.72f) primary else secondary
            spawnParticle(
                x = x,
                y = y,
                vx = cos(theta) * speed,
                vy = sin(theta) * speed,
                drag = 0.958f,
                gravity = unit * 0.52f,
                lifetime = 1.30f + rng.nextFloat() * 0.48f,
                baseSize = (2.1f + rng.nextFloat() * 1.7f) * (0.7f + 0.45f * r3d),
                color = tint,
                coolColor = BrandPyroPalette.EmberOrange,
                glitter = rng.nextFloat() < 0.34f,
                shedProbability = if (i % 5 == 0) 0.14f else 0f,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.38f, 18, BrandPyroPalette.WarmWhite)
    }

    /** 爆裂龙蛋菊：外圈粒子在尾段集中劈啪炸出数十朵微型白炽星爆 */
    private fun emitCrackleCrown(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val count = 78
        for (i in 0 until count) {
            val theta = (2.0 * PI * i / count).toFloat() + (rng.nextFloat() - 0.5f) * 0.08f
            val speed = unit * (0.58f + rng.nextFloat() * 0.68f)
            val life = 1.35f + rng.nextFloat() * 0.42f
            spawnParticle(
                x = x,
                y = y,
                vx = cos(theta) * speed,
                vy = sin(theta) * speed,
                drag = 0.956f,
                gravity = unit * 0.56f,
                lifetime = life,
                baseSize = 2.6f + rng.nextFloat() * 1.3f,
                color = if (i % 3 == 0) secondary else primary,
                coolColor = BrandPyroPalette.Champagne,
                glitter = true,
                crackleAt = if (i % 3 == 0) life * (0.56f + rng.nextFloat() * 0.24f) else -1f,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.40f, 18, BrandPyroPalette.Incandescent)
    }

    private fun emitCrossette(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val parents = 12
        for (i in 0 until parents) {
            val angle = (2.0 * PI * i / parents).toFloat() + (rng.nextFloat() - 0.5f) * 0.12f
            val speed = unit * (0.94f + rng.nextFloat() * 0.24f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.966f,
                gravity = unit * 0.36f,
                lifetime = 0.95f,
                baseSize = 4.2f,
                color = primary,
                coolColor = secondary,
                glitter = false,
                shedProbability = 0.30f,
                splitAt = 0.32f + rng.nextFloat() * 0.10f,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.52f, 22, secondary)
    }

    private fun spawnCrossetteMiniBurst(x: Float, y: Float, primary: Color, secondary: Color) {
        val unit = min(viewportW, viewportH) * 0.13f
        val miniCount = 11
        for (i in 0 until miniCount) {
            val angle = (2.0 * PI * i / miniCount).toFloat() + rng.nextFloat() * 0.22f
            val speed = unit * (0.78f + rng.nextFloat() * 0.58f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.946f,
                gravity = unit * 1.45f,
                lifetime = 0.72f + rng.nextFloat() * 0.34f,
                baseSize = 2.1f + rng.nextFloat() * 1.0f,
                color = if (i % 2 == 0) secondary else primary,
                coolColor = BrandPyroPalette.EmberOrange,
                glitter = true,
            )
        }
    }

    /** 维港扇形低空流星彗星：精致密集的小金冠 */
    private fun emitWaterfrontComet(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val count = 34
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count).toFloat() + (rng.nextFloat() - 0.5f) * 0.14f
            val speed = unit * (0.55f + rng.nextFloat() * 0.58f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - unit * 0.12f,
                drag = 0.952f,
                gravity = unit * 0.72f,
                lifetime = 0.92f + rng.nextFloat() * 0.38f,
                baseSize = 2.3f + rng.nextFloat() * 1.2f,
                color = if (i % 3 == 0) secondary else primary,
                coolColor = BrandPyroPalette.EmberOrange,
                glitter = true,
                shedProbability = if (i % 4 == 0) 0.16f else 0f,
            )
        }
    }

    private fun emitTapMegaBurst(x: Float, y: Float, unit: Float, primary: Color, secondary: Color) {
        val count = 88
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count).toFloat() + (rng.nextFloat() - 0.5f) * 0.08f
            val layer = if (i % 2 == 0) 1.12f else 0.68f
            val speed = unit * layer * (0.88f + rng.nextFloat() * 0.24f)
            val life = 1.28f + rng.nextFloat() * 0.42f
            spawnParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.956f,
                gravity = unit * 0.56f,
                lifetime = life,
                baseSize = 2.5f + rng.nextFloat() * 1.4f,
                color = if (i % 3 == 0) secondary else primary,
                coolColor = BrandPyroPalette.Champagne,
                glitter = true,
                shedProbability = if (i % 4 == 0) 0.18f else 0f,
                crackleAt = if (i % 6 == 0) life * 0.65f else -1f,
            )
        }
        emitIncandescentFlashCore(x, y, unit * 0.38f, 16, BrandPyroPalette.Incandescent)
    }

    private fun spawnCracklePop(x: Float, y: Float) {
        // 一颗刺眼的毫秒级白金闪爆核 + 4 颗微小飞溅星屑
        spawnParticle(
            x = x,
            y = y,
            vx = 0f,
            vy = 0f,
            drag = 0.90f,
            gravity = 0f,
            lifetime = 0.14f,
            baseSize = 5.4f,
            color = BrandPyroPalette.Incandescent,
            coolColor = BrandPyroPalette.Champagne,
            glitter = false,
            isCrackleFlash = true,
        )
        val spd = min(viewportW, viewportH) * 0.06f
        for (k in 0 until 4) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val v = spd * (0.6f + rng.nextFloat() * 0.8f)
            spawnParticle(
                x = x,
                y = y,
                vx = cos(a) * v,
                vy = sin(a) * v,
                drag = 0.88f,
                gravity = spd * 1.5f,
                lifetime = 0.20f + rng.nextFloat() * 0.12f,
                baseSize = 1.6f,
                color = BrandPyroPalette.WarmWhite,
                coolColor = BrandPyroPalette.Gold,
                glitter = true,
                isMicroDust = true,
            )
        }
    }

    private fun emitIncandescentFlashCore(x: Float, y: Float, speedMax: Float, count: Int, tint: Color) {
        for (i in 0 until count) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val speed = speedMax * (0.35f + rng.nextFloat() * 0.65f)
            val startR = 6f + rng.nextFloat() * 10f
            spawnParticle(
                x = x + cos(angle) * startR,
                y = y + sin(angle) * startR,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                drag = 0.91f,
                gravity = speedMax * 0.28f,
                lifetime = 0.30f + rng.nextFloat() * 0.24f,
                baseSize = 1.6f + rng.nextFloat() * 0.9f,
                color = tint,
                coolColor = BrandPyroPalette.Gold,
                glitter = true,
                isMicroDust = true,
            )
        }
    }

    private fun spawnSmoke(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        startRadius: Float,
        endRadius: Float,
        lifetime: Float,
        baseAlpha: Float,
        tint: Color,
    ) {
        val puff = smokePuffs[smokeCursor]
        smokeCursor = (smokeCursor + 1) % MAX_SMOKE_PUFFS
        puff.reset(x, y, vx, vy, startRadius, endRadius, lifetime, baseAlpha, tint)
    }

    private fun spawnParticle(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        drag: Float,
        gravity: Float,
        lifetime: Float,
        baseSize: Float,
        color: Color,
        coolColor: Color,
        glitter: Boolean,
        shedProbability: Float = 0f,
        crackleAt: Float = -1f,
        splitAt: Float = -1f,
        isMicroDust: Boolean = false,
        isCrackleFlash: Boolean = false,
    ) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % MAX_PARTICLES
        p.reset(
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            drag = drag,
            gravity = gravity,
            lifetime = lifetime,
            baseSize = baseSize,
            color = color,
            coolColor = coolColor,
            glitter = glitter,
            glitterPhase = rng.nextFloat() * 24f,
            shedProbability = shedProbability,
            crackleAt = crackleAt,
            splitAt = splitAt,
            isMicroDust = isMicroDust,
            isCrackleFlash = isCrackleFlash,
        )
    }

    fun activeParticleCount(): Int {
        var count = 0
        for (p in particles) if (p.alive) count++
        return count
    }

    fun activeSmokeCount(): Int {
        var count = 0
        for (s in smokePuffs) if (s.alive) count++
        return count
    }

    private fun buildSkyline(r: Random): List<CityBuilding> {
        // 精心设计的对称平衡大都市天际线（两侧摩天楼群 + 标志性尖塔，中间留出港湾开阔视野托举品牌）
        val list = ArrayList<CityBuilding>(26)
        var cursor = -0.02f
        var idx = 0
        while (cursor < 1.02f) {
            val w = 0.030f + r.nextFloat() * 0.032f
            val distFromCenter = kotlin.math.abs((cursor + w * 0.5f) - 0.5f)
            // 两侧摩天楼高耸，中央略微舒缓避免遮挡底部文案
            val baseH = if (distFromCenter > 0.22f) {
                0.055f + r.nextFloat() * 0.085f
            } else {
                0.036f + r.nextFloat() * 0.048f
            }
            val isHero = idx == 4 || idx == 19 || idx == 11
            val h = if (isHero) baseH + 0.045f else baseH
            list.add(
                CityBuilding(
                    nx = cursor,
                    widthN = w,
                    heightN = h,
                    hasSpire = isHero || r.nextFloat() < 0.22f,
                    spireHeightN = if (isHero) 0.042f else 0.018f + r.nextFloat() * 0.018f,
                    hasBeacon = isHero || r.nextFloat() < 0.26f,
                    windowCols = (3 + (w * 90f).toInt()).coerceIn(3, 6),
                    windowRows = (4 + (h * 90f).toInt()).coerceIn(4, 14),
                    windowSeed = r.nextInt(10000),
                    isHeroTower = isHero,
                ),
            )
            cursor += w * (0.78f + r.nextFloat() * 0.26f)
            idx++
        }
        return list
    }

    companion object {
        const val MAX_PARTICLES = 1650
        const val MAX_SMOKE_PUFFS = 140
    }
}
