package com.reminders.app.ui.glass

import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.RenderEffect

/**
 * Native Liquid Glass for Android — optical core.
 *
 * Technical source: web project "liquid-glass" 1.4.1 (Apache-2.0):
 *  - src/optics.js: edge profiles (squircle "soft"), surface slope, Snell's law refraction
 *    (`bendAt`: a = atan(slope), b = asin(sin(a)/ior), shift = (h*depth+gap)*tan(a-b));
 *  - src/shader.js: WebGL2 fragment shader (`through()`): backdrop sampling with refraction,
 *    chromatic dispersion along the rim (`part`), rim light.
 *
 * Here the same optics run as an AGSL RuntimeShader (Android 13+, app minSdk 34),
 * applied through Compose RenderEffect. The backdrop sampler receives the living
 * Aurora layer, so the glass genuinely bends what lies behind it.
 */
object LiquidGlassShaders {

    /** AGSL fragment shader. `coord` is in layer pixels; geometry uniforms in px. */
    const val SOURCE: String = """
        uniform sampler2D backdrop;
        uniform vec2 uCenter;      // panel center in layer coords, px
        uniform vec2 uPanelHalf;   // panel half size, px
        uniform vec2 uLayer;       // layer size, px
        uniform float uRadius;     // corner radius, px
        uniform float uBezel;      // lens edge width, px
        uniform float uDepth;      // refraction strength
        uniform float uGap;        // virtual air gap under the glass
        uniform float uIor;        // index of refraction
        uniform float uDisp;       // chromatic dispersion, px
        uniform vec4 uTint;        // glass body tint (rgba)
        uniform float uSpec;       // specular strength 0..1
        uniform float uDark;       // 1 = dark theme

        // Rounded-box signed distance (negative inside).
        float sdRound(vec2 p, vec2 h, float r) {
            vec2 q = abs(p) - h + vec2(r);
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        // Outward normal of the rounded box at p.
        vec2 rimNormal(vec2 p, vec2 h, float r) {
            vec2 q = abs(p) - h + vec2(r);
            vec2 e = max(q, 0.0);
            float l = length(e);
            if (l < 0.0001) return vec2(0.0, 1.0);
            vec2 n = e / l;
            return vec2(p.x >= 0.0 ? n.x : -n.x, p.y >= 0.0 ? n.y : -n.y);
        }

        // optics.js profile "soft": quarter squircle, melts into the flat top.
        float profileSoft(float t) {
            return pow(max(0.0, 1.0 - pow(1.0 - t, 4.0)), 0.25);
        }

        half4 main(float2 coord) {
            vec2 p = coord - uCenter;
            float sd = sdRound(p, uPanelHalf, uRadius);
            float depth = max(0.0, -sd);          // px from the rim, inward
            vec2 n = rimNormal(p, uPanelHalf, uRadius);

            // --- Snell refraction of the backdrop (optics.js bendAt) ---
            float t = clamp(depth / max(0.01, uBezel), 0.0, 0.999);
            float e = 0.001;
            float h0 = profileSoft(t);
            float slope = (profileSoft(min(1.0, t + e)) - profileSoft(max(0.0, t - e))) / (2.0 * e);
            slope *= uDepth / max(0.01, uBezel);
            float a = atan(slope);
            float b = asin(sin(a) / uIor);
            float shift = (h0 * uDepth + uGap) * tan(a - b);

            vec2 refr = coord + n * shift;
            vec2 disp = n * uDisp * (1.0 - t * t * (3.0 - 2.0 * t));

            // Chromatic dispersion: red looks further in, blue the other way (shader.js `part`).
            vec2 lo = vec2(0.0);
            vec2 hi = uLayer - 1.0;
            float rCh = sample(backdrop, clamp(refr + disp, lo, hi)).r;
            float gCh = sample(backdrop, clamp(refr, lo, hi)).g;
            float bCh = sample(backdrop, clamp(refr - disp, lo, hi)).b;
            float aCh = sample(backdrop, clamp(refr, lo, hi)).a;

            // --- Luminous bead: specular rim light + top sheen + bottom inner shadow ---
            float rim = 1.0 - smoothstep(0.0, max(1.0, uBezel), depth);
            vec3 spec = vec3(1.0) * (pow(rim, 2.2) * uSpec * (0.35 + 0.65 * max(0.0, -n.y)));
            float topSheen = pow(rim, 1.6) * max(0.0, -n.y);
            float bottomShade = pow(rim, 2.0) * max(0.0, n.y);

            vec3 body = vec3(rCh, gCh, bCh) * uTint.rgb;
            vec3 col = body + spec + vec3(topSheen) * (uDark > 0.5 ? 0.35 : 0.22)
                     - vec3(bottomShade) * (uDark > 0.5 ? 0.10 : 0.06);
            return half4(half3(max(col, 0.0)), uTint.a * max(0.35, aCh));
        }
    """

    /** Compile guard: a bad shader must never crash the app. */
    @Composable
    fun rememberShader(
        bezelPx: Float,
        depthPx: Float,
        gapPx: Float,
        ior: Float,
        dispPx: Float,
        tint: FloatArray,
        spec: Float,
        dark: Boolean
    ): RuntimeShader? {
        return remember(bezelPx, depthPx, gapPx, ior, dispPx, dark) {
            runCatching {
                RuntimeShader(SOURCE).apply {
                    setFloatUniform("uBezel", bezelPx)
                    setFloatUniform("uDepth", depthPx)
                    setFloatUniform("uGap", gapPx)
                    setFloatUniform("uIor", ior)
                    setFloatUniform("uDisp", dispPx)
                    setFloatUniform("uTint", tint)
                    setFloatUniform("uSpec", spec)
                    setFloatUniform("uDark", if (dark) 1f else 0f)
                }
            }.getOrNull()
        }
    }

    /**
     * Bridges the native shader effect into Compose. Compose's public factories only
     * expose blur/offset, while its Android wrapper class is `internal`, so we
     * reach it reflectively (the class is public in bytecode). On any failure the
     * caller falls back to layered translucency — the app never crashes.
     */
    fun renderEffectOf(shader: RuntimeShader): RenderEffect? {
        val native = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
        return runCatching {
            val cls = Class.forName("androidx.compose.ui.graphics.AndroidRenderEffect")
            val ctor = cls.getConstructor(android.graphics.RenderEffect::class.java)
            ctor.newInstance(native) as? RenderEffect
        }.getOrNull()
    }
}
