package com.github.tvbox.osc.mobile.ui.splash

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Android 13+ (API 33+) 原生 AGSL GPU 片元着色器：
 * 1. 实时渲染 FBM 体积夜空云雾与缓慢漂移的烟花烟幕，并由最多 6 枚实时礼花爆炸光源动态照亮
 * 2. 在地平线以下（y > horizonRatio）渲染真实港湾水面波纹倒影，动态映射高空礼花光斑与闪烁碎金
 * 3. 在主爆点叠加电影级横向变形宽银幕眩光（Anamorphic Lens Flare）
 */
internal object NewYearAtmosphereShader {

    const val MAX_LIGHTS = 6

    private const val AGSL_SOURCE = """
        uniform float2 iResolution;
        uniform float  iTime;
        uniform float  iHorizon;
        uniform float3 iLight0; // x, y, intensity
        uniform float3 iColor0; // r, g, b
        uniform float3 iLight1;
        uniform float3 iColor1;
        uniform float3 iLight2;
        uniform float3 iColor2;
        uniform float3 iLight3;
        uniform float3 iColor3;
        uniform float3 iLight4;
        uniform float3 iColor4;
        uniform float3 iLight5;
        uniform float3 iColor5;

        float hash21(float2 p) {
            p = fract(p * float2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + float2(1.0, 0.0));
            float c = hash21(i + float2(0.0, 1.0));
            float d = hash21(i + float2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float fbm(float2 p) {
            float v = 0.0;
            float a = 0.52;
            for (int i = 0; i < 4; i++) {
                v += a * noise(p);
                p = p * 2.03 + float2(13.7, 9.2);
                a *= 0.50;
            }
            return v;
        }

        float3 evalLight(float2 uv, float aspect, float3 light, float3 col, float cloudDensity) {
            if (light.z <= 0.002) return float3(0.0);
            float2 d = uv - light.xy;
            d.x *= aspect;
            float distSq = dot(d, d);
            float dist = sqrt(distSq + 0.0001);

            // 局部真实体积烟雾散射 + 紧凑爆炸高光（保持深邃夜空高对比度，让烟花丝带更炸裂）
            float core = exp(-dist * 15.0) * 0.62;
            float scatter = (0.020 / (distSq + 0.055)) * (0.42 + 0.88 * cloudDensity);

            // 电影变形镜头横向拉丝眩光（细锐克制，不泛白）
            float anamorphic = exp(-abs(d.y) * 84.0) * exp(-abs(d.x) * 4.2) * 0.34 * smoothstep(0.32, 1.0, light.z);

            return col * light.z * (core + scatter + anamorphic);
        }

        float3 evalWaterLight(float2 uv, float aspect, float horizon, float3 light, float3 col, float waveShift) {
            if (light.z <= 0.002) return float3(0.0);
            // 将高空光源镜像到水面下方，并叠加水波横移扰动
            float mirrorY = horizon + (horizon - light.y) * 0.46;
            float dx = (uv.x - light.x + waveShift) * aspect;
            float dy = (uv.y - mirrorY) * 2.6;
            float depthFade = smoothstep(horizon, horizon + 0.025, uv.y) * (1.0 - smoothstep(horizon + 0.04, 1.02, uv.y) * 0.45);
            float columnGlow = exp(-abs(dx) * 8.5) * exp(-abs(dy) * 3.6);
            float shimmer = 0.60 + 0.40 * sin(uv.y * 260.0 - iTime * 7.5 + dx * 28.0);
            return col * light.z * columnGlow * shimmer * depthFade * 0.95;
        }

        half4 main(float2 fragCoord) {
            float2 res = max(iResolution, float2(1.0));
            float2 uv = fragCoord / res;
            float aspect = res.x / res.y;
            float horizon = iHorizon;

            if (uv.y <= horizon) {
                // ---- 夜空与体积烟云 ----
                float skyT = clamp(uv.y / max(horizon, 0.001), 0.0, 1.0);
                // 极深邃黑曜夜空 -> 港湾地平线微暖钴蓝辉光
                float3 topCol = float3(0.008, 0.012, 0.032);
                float3 midCol = float3(0.022, 0.035, 0.088);
                float3 horCol = float3(0.055, 0.068, 0.145);
                float3 sky = mix(topCol, midCol, smoothstep(0.0, 0.68, skyT));
                sky = mix(sky, horCol, smoothstep(0.62, 1.0, skyT));

                // 缓慢漂移的高空 FBM 烟雾云层（被礼花真实照亮）
                float2 cloudUv = float2(uv.x * aspect * 2.4 + iTime * 0.028, uv.y * 3.2 - iTime * 0.016);
                float cloud = fbm(cloudUv);
                float cloudMask = smoothstep(0.24, 0.85, cloud);
                sky += float3(0.024, 0.034, 0.072) * cloudMask * (0.35 + 0.65 * skyT);

                // 地平线都市微光晕（红金暖调微浸）
                float cityHaze = exp(-pow((1.0 - skyT) * 5.2, 2.0));
                sky += float3(0.11, 0.075, 0.055) * cityHaze * (0.55 + 0.45 * cloud);

                // 6 枚动态烟花光源对云雾与夜空的物理级照亮
                float3 lit = float3(0.0);
                lit += evalLight(uv, aspect, iLight0, iColor0, cloudMask);
                lit += evalLight(uv, aspect, iLight1, iColor1, cloudMask);
                lit += evalLight(uv, aspect, iLight2, iColor2, cloudMask);
                lit += evalLight(uv, aspect, iLight3, iColor3, cloudMask);
                lit += evalLight(uv, aspect, iLight4, iColor4, cloudMask);
                lit += evalLight(uv, aspect, iLight5, iColor5, cloudMask);

                float3 color = sky + lit;
                // 暗夜深邃基底与柔和电影暗角
                float2 vc = uv - float2(0.5, 0.42);
                float vignette = 1.0 - dot(vc, vc) * 0.46;
                color *= clamp(vignette, 0.52, 1.0);
                color = color / (1.0 + color * 0.62);
                return half4(half3(color), 1.0);
            } else {
                // ---- 港湾水面波纹倒影 ----
                float waterT = clamp((uv.y - horizon) / max(1.0 - horizon, 0.001), 0.0, 1.0);
                float rippleNoise = fbm(float2(uv.x * aspect * 9.0, waterT * 36.0 - iTime * 1.45));
                float waveShift = (rippleNoise - 0.5) * (0.018 + 0.032 * waterT);

                float3 waterBase = mix(float3(0.025, 0.034, 0.075), float3(0.006, 0.009, 0.022), waterT);
                // 都市天际线暖金色倒影碎波
                float cityBands = sin(uv.x * 46.0 + rippleNoise * 5.0) * 0.5 + 0.5;
                float cityReflect = exp(-waterT * 4.2) * (0.35 + 0.65 * cityBands);
                waterBase += float3(0.14, 0.095, 0.045) * cityReflect * (0.55 + 0.45 * rippleNoise);

                float3 waterLit = float3(0.0);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight0, iColor0, waveShift);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight1, iColor1, waveShift);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight2, iColor2, waveShift);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight3, iColor3, waveShift);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight4, iColor4, waveShift);
                waterLit += evalWaterLight(uv, aspect, horizon, iLight5, iColor5, waveShift);

                // 水面高光碎波线
                float sparkleLine = smoothstep(0.76, 0.96, rippleNoise) * exp(-waterT * 2.5) * 0.14;
                float3 color = waterBase + waterLit + float3(0.85, 0.78, 0.62) * sparkleLine;
                color = color / (1.0 + color * 0.45);
                return half4(half3(color), 1.0);
            }
        }
    """

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createOrNull(): RuntimeShader? = runCatching { RuntimeShader(AGSL_SOURCE) }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateUniforms(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        elapsedSec: Float,
        horizonRatio: Float,
        engine: NewYearFireworkEngine,
    ) {
        val safeW = width.coerceAtLeast(1f)
        val safeH = height.coerceAtLeast(1f)
        shader.setFloatUniform("iResolution", safeW, safeH)
        shader.setFloatUniform("iTime", elapsedSec)
        shader.setFloatUniform("iHorizon", horizonRatio)

        // 按亮度挑选最多 6 枚当前最亮的烟花闪光传给 GPU 着色器
        val flashes = engine.skyFlashes
        for (slot in 0 until MAX_LIGHTS) {
            if (slot < flashes.size) {
                val f = flashes[slot]
                shader.setFloatUniform(
                    "iLight$slot",
                    (f.x / safeW).coerceIn(0f, 1f),
                    (f.y / safeH).coerceIn(0f, 1f),
                    (f.alpha * 1.95f).coerceIn(0f, 1.15f),
                )
                shader.setFloatUniform(
                    "iColor$slot",
                    f.color.red,
                    f.color.green,
                    f.color.blue,
                )
            } else {
                shader.setFloatUniform("iLight$slot", 0.5f, 0.3f, 0f)
                shader.setFloatUniform("iColor$slot", 0f, 0f, 0f)
            }
        }
    }
}
