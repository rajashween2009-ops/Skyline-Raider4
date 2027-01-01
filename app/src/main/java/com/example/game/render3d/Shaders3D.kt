package com.example.game.render3d

import android.opengl.GLES20

/**
 * Hardware-accelerated GLSL ES shaders delivering PBR-inspired directional sunlight,
 * GGX-style specular highlights, Fresnel rim reflections, hemisphere sky/ground bounce,
 * dynamic exponential atmospheric fog, procedural building window facades, rich terrain,
 * dynamic day/night sky dome, drifting cloud layers, and glowing combat FX.
 */
object Shaders3D {

    private const val PBR_VERTEX = """
        uniform mat4 uMvp;
        uniform mat4 uModel;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;
        void main() {
            vec4 wp = uModel * vec4(aPosition, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aTexCoord;
            gl_Position = uMvp * vec4(aPosition, 1.0);
        }
    """

    private const val PBR_FRAGMENT = """
        precision mediump float;
        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyAmbient;
        uniform vec3 uGroundAmbient;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uBaseColor;
        uniform vec3 uAccentColor;
        uniform float uMetallic;
        uniform float uRoughness;
        uniform float uEmissive;
        uniform float uHitFlash;
        uniform float uAlpha;
        uniform float uTime;
        uniform float uScrollZ;
        uniform int uSurfaceMode; // 0=solid/metallic, 1=building windows, 2=desert/neon/snow/road/space terrain, 3=rotor blur disc, 4=shadow blob
        uniform int uWorldId;     // 0=desert, 1=neon, 2=snow, 3=roadways, 4=space
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec2 vUv;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        void main() {
            if (uSurfaceMode == 4) {
                float d = length(vUv - vec2(0.5)) * 2.0;
                float a = clamp(1.0 - d * d, 0.0, 1.0) * uAlpha;
                gl_FragColor = vec4(0.03, 0.02, 0.02, a);
                return;
            }
            if (uSurfaceMode == 3) {
                float d = length(vUv - vec2(0.5)) * 2.0;
                if (d > 1.0) discard;
                float ring = smoothstep(0.18, 0.45, d) * (1.0 - smoothstep(0.84, 1.0, d));
                float streak = 0.55 + 0.45 * sin(atan(vUv.y - 0.5, vUv.x - 0.5) * 2.0 + uTime * 42.0);
                float rimLine = smoothstep(0.86, 0.94, d) * (1.0 - smoothstep(0.95, 1.0, d));
                vec3 col = mix(uBaseColor, uAccentColor, rimLine * 0.85);
                gl_FragColor = vec4(col, (ring * 0.24 * streak + rimLine * 0.45) * uAlpha);
                return;
            }

            vec3 albedo = uBaseColor;
            vec3 emissiveTerm = uBaseColor * uEmissive;
            float metallic = uMetallic;
            float roughness = clamp(uRoughness, 0.08, 0.98);
            vec3 N = normalize(vNormal);

            // Procedural skyscraper illuminated windows
            if (uSurfaceMode == 1 && abs(N.y) < 0.55) {
                vec2 grid = vec2(6.0, 12.0);
                vec2 cellUv = fract(vUv * grid);
                vec2 cellId = floor(vUv * grid);
                float litRand = hash21(cellId + floor(uBaseColor.rb * 19.0));
                float winMask = step(0.18, cellUv.x) * step(cellUv.x, 0.82) * step(0.24, cellUv.y) * step(cellUv.y, 0.78);
                if (uWorldId == 1) {
                    // Neon city glowing glass panes
                    float lit = step(0.32, litRand);
                    albedo = mix(albedo * 0.75, uAccentColor, winMask * lit * 0.35);
                    emissiveTerm += uAccentColor * (winMask * lit * 0.95);
                    metallic = mix(metallic, 0.85, winMask);
                    roughness = mix(roughness, 0.14, winMask);
                } else if (uWorldId == 3) {
                    // Sky roadways modern towers
                    float lit = step(0.45, litRand);
                    vec3 pane = vec3(0.75, 0.92, 1.0);
                    albedo = mix(albedo, pane * 0.45, winMask * 0.7);
                    emissiveTerm += vec3(1.0, 0.88, 0.62) * (winMask * lit * 0.55);
                } else if (uWorldId == 0) {
                    // Desert adobe / sandstone horizontal strata bands
                    float band = 0.5 + 0.5 * sin(vUv.y * 22.0 + litRand * 1.5);
                    albedo *= mix(0.84, 1.12, band);
                } else if (uWorldId == 2) {
                    // Glacial ice facet highlights
                    float facet = 0.5 + 0.5 * sin(vUv.x * 10.0 + vUv.y * 14.0);
                    albedo = mix(albedo, vec3(0.88, 0.96, 1.0), facet * 0.38);
                    roughness = 0.24;
                }
            }

            // Procedural rich scrolling terrain surface
            if (uSurfaceMode == 2) {
                float wz = vWorldPos.z + uScrollZ;
                float wx = vWorldPos.x;
                if (uWorldId == 0) {
                    // Desert canyon rippled sandstone + flight corridor guide tracks
                    float ripple = sin(wz * 0.35 + sin(wx * 0.22) * 1.4) * 0.5 + 0.5;
                    float canyonTrack = smoothstep(8.2, 6.2, abs(wx));
                    float centerLine = smoothstep(0.32, 0.08, abs(wx)) * step(0.5, fract(wz * 0.08));
                    albedo = mix(uBaseColor * 0.82, uBaseColor * 1.18, ripple);
                    albedo = mix(albedo, uAccentColor * 0.72, canyonTrack * 0.28);
                    emissiveTerm += vec3(1.0, 0.80, 0.45) * centerLine * 0.22;
                } else if (uWorldId == 1) {
                    // Rain-slick neon city grid & lane glows
                    float gx = abs(fract(wx * 0.125) - 0.5);
                    float gz = abs(fract(wz * 0.08) - 0.5);
                    float gridLine = smoothstep(0.035, 0.008, min(gx, gz));
                    float laneGlow = smoothstep(0.24, 0.04, abs(abs(wx) - 8.2));
                    albedo = uBaseColor * (0.88 + 0.12 * sin(wx * 0.25 + wz * 0.06));
                    emissiveTerm += uAccentColor * (gridLine * 0.65 + laneGlow * 0.95);
                    metallic = 0.78;
                    roughness = 0.16;
                } else if (uWorldId == 2) {
                    // Snow drift waves with sparkling frost specular
                    float drift = sin(wz * 0.22 + wx * 0.18) * 0.5 + 0.5;
                    float sparkle = step(0.985, hash21(floor(vec2(wx * 3.0, wz * 1.5))));
                    albedo = mix(uBaseColor * 0.88, vec3(0.96, 0.99, 1.0), drift * 0.55);
                    emissiveTerm += vec3(0.95, 0.99, 1.0) * sparkle * 0.65;
                    roughness = 0.30;
                } else if (uWorldId == 3) {
                    // Elevated sky highway asphalt, shoulder stripes & dashed gold center lines
                    float roadMask = smoothstep(11.5, 10.6, abs(wx));
                    float shoulder = smoothstep(0.32, 0.10, abs(abs(wx) - 9.8));
                    float dashed = smoothstep(0.24, 0.06, abs(abs(wx) - 3.6)) * step(0.42, fract(wz * 0.10));
                    albedo = mix(vec3(0.18, 0.34, 0.22), uBaseColor, roadMask);
                    albedo = mix(albedo, vec3(1.0, 0.85, 0.28), shoulder + dashed * 0.9);
                    emissiveTerm += vec3(1.0, 0.86, 0.35) * (shoulder * 0.25 + dashed * 0.45);
                    roughness = mix(0.85, 0.42, roadMask);
                } else {
                    // Orbital space deck grid + soft nebula sheen
                    float gx = abs(fract(wx * 0.1) - 0.5);
                    float gz = abs(fract(wz * 0.06) - 0.5);
                    float line = smoothstep(0.03, 0.006, min(gx, gz));
                    float nebula = 0.5 + 0.5 * sin(wx * 0.08 + wz * 0.04);
                    albedo = mix(uBaseColor * 0.72, uAccentColor * 0.26, nebula);
                    emissiveTerm += uAccentColor * line * 0.55;
                    metallic = 0.55;
                    roughness = 0.25;
                }
            }

            // PBR-inspired lighting: Hemisphere ambient + wrapped diffuse + Blinn-GGX specular + Fresnel rim
            vec3 L = normalize(uSunDir);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 H = normalize(L + V);

            float ndl = max(dot(N, L), 0.0);
            float ndv = max(dot(N, V), 0.001);
            float ndh = max(dot(N, H), 0.0);

            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi) * albedo;
            vec3 diffuse = albedo * uSunColor * ndl * (1.0 - metallic * 0.48);

            // Specular lobe tightened by roughness
            float specPow = mix(128.0, 8.0, roughness * roughness);
            float specScale = mix(0.06, 1.35, metallic) * (1.0 - roughness * 0.55);
            vec3 specColor = mix(vec3(1.0), albedo, metallic * 0.7);
            vec3 specular = specColor * uSunColor * pow(ndh, specPow) * specScale * ndl;

            // Fresnel rim reflection catching sky bounce
            float fresnel = pow(1.0 - ndv, 3.6);
            vec3 rim = mix(uSkyAmbient, uAccentColor, 0.32) * fresnel * (0.28 + metallic * 0.65);

            vec3 color = ambient + diffuse + specular + rim + emissiveTerm;
            color = mix(color, vec3(1.0, 0.96, 0.88), clamp(uHitFlash, 0.0, 1.0));

            // Exponential atmospheric distance fog
            float dist = length(uCamPos - vWorldPos);
            float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.65));
            fogFactor = clamp(fogFactor, 0.0, 1.0);
            color = mix(color, uFogColor, fogFactor);

            // Soft filmic tone-curve lift
            color = color / (color + vec3(0.85));
            color = pow(clamp(color, 0.0, 1.0), vec3(0.92));

            gl_FragColor = vec4(color, uAlpha);
        }
    """

    private const val SKY_VERTEX = """
        attribute vec3 aPosition;
        attribute vec2 aTexCoord;
        varying vec2 vUv;
        void main() {
            vUv = aTexCoord;
            gl_Position = vec4(aPosition.xy, 0.9999, 1.0);
        }
    """

    private const val SKY_FRAGMENT = """
        precision mediump float;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyMid;
        uniform vec3 uSkyHorizon;
        uniform vec3 uSunColor;
        uniform vec2 uSunScreenPos;
        uniform float uTime;
        uniform float uCamYaw;
        uniform int uWorldId;
        uniform float uNightBlend;
        varying vec2 vUv;

        float hash21(vec2 p) {
            p = fract(p * vec2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        void main() {
            float h = clamp(vUv.y, 0.0, 1.0);
            vec3 sky = mix(uSkyHorizon, uSkyMid, smoothstep(0.32, 0.65, h));
            sky = mix(sky, uSkyTop, smoothstep(0.62, 1.0, h));

            // Atmospheric sun/moon disc & Mie scattering glow
            vec2 dSun = (vUv - uSunScreenPos) * vec2(1.65, 1.0);
            float r = length(dSun);
            float glow = exp(-r * 3.8) * 0.62;
            float disc = smoothstep(0.062, 0.044, r);
            sky += uSunColor * glow;
            sky = mix(sky, vec3(1.0, 0.98, 0.92), disc * 0.95);

            // Drifting volumetric-style cloud layers (skipped in deep space)
            if (uWorldId != 4 && h > 0.42) {
                vec2 cloudUv = vec2(vUv.x * 3.8 + uCamYaw * 0.8 + uTime * 0.018, (h - 0.42) * 4.2);
                float c = noise(cloudUv) * 0.6 + noise(cloudUv * 2.1 + vec2(3.7, 1.2)) * 0.4;
                float cloudMask = smoothstep(0.56, 0.80, c) * smoothstep(0.42, 0.56, h) * smoothstep(1.0, 0.72, h);
                vec3 cloudLit = mix(uSkyHorizon, vec3(1.0, 0.97, 0.93), 0.72 - uNightBlend * 0.55);
                sky = mix(sky, cloudLit, cloudMask * (0.48 - uNightBlend * 0.18));
            }

            // Crisp stars at night, neon twilight, or deep space
            float starVis = max(uNightBlend, (uWorldId == 1 || uWorldId == 4) ? 0.92 : 0.0);
            if (starVis > 0.05 && h > 0.40) {
                vec2 starCell = floor(vec2(vUv.x * 160.0 + uCamYaw * 35.0, vUv.y * 90.0));
                float rnd = hash21(starCell);
                if (rnd > 0.992) {
                    float twinkle = 0.65 + 0.35 * sin(uTime * 5.0 + rnd * 80.0);
                    sky += vec3(0.95, 0.97, 1.0) * starVis * twinkle * smoothstep(0.40, 0.70, h);
                }
            }

            gl_FragColor = vec4(sky, 1.0);
        }
    """

    private const val FX_VERTEX = """
        uniform mat4 uMvp;
        attribute vec3 aPosition;
        void main() {
            gl_Position = uMvp * vec4(aPosition, 1.0);
        }
    """

    private const val FX_FRAGMENT = """
        precision mediump float;
        uniform vec4 uColor;
        void main() {
            gl_FragColor = uColor;
        }
    """

    class PbrProgram(val handle: Int) {
        val uMvp = GLES20.glGetUniformLocation(handle, "uMvp")
        val uModel = GLES20.glGetUniformLocation(handle, "uModel")
        val uCamPos = GLES20.glGetUniformLocation(handle, "uCamPos")
        val uSunDir = GLES20.glGetUniformLocation(handle, "uSunDir")
        val uSunColor = GLES20.glGetUniformLocation(handle, "uSunColor")
        val uSkyAmbient = GLES20.glGetUniformLocation(handle, "uSkyAmbient")
        val uGroundAmbient = GLES20.glGetUniformLocation(handle, "uGroundAmbient")
        val uFogColor = GLES20.glGetUniformLocation(handle, "uFogColor")
        val uFogDensity = GLES20.glGetUniformLocation(handle, "uFogDensity")
        val uBaseColor = GLES20.glGetUniformLocation(handle, "uBaseColor")
        val uAccentColor = GLES20.glGetUniformLocation(handle, "uAccentColor")
        val uMetallic = GLES20.glGetUniformLocation(handle, "uMetallic")
        val uRoughness = GLES20.glGetUniformLocation(handle, "uRoughness")
        val uEmissive = GLES20.glGetUniformLocation(handle, "uEmissive")
        val uHitFlash = GLES20.glGetUniformLocation(handle, "uHitFlash")
        val uAlpha = GLES20.glGetUniformLocation(handle, "uAlpha")
        val uTime = GLES20.glGetUniformLocation(handle, "uTime")
        val uScrollZ = GLES20.glGetUniformLocation(handle, "uScrollZ")
        val uSurfaceMode = GLES20.glGetUniformLocation(handle, "uSurfaceMode")
        val uWorldId = GLES20.glGetUniformLocation(handle, "uWorldId")

        val aPosition = GLES20.glGetAttribLocation(handle, "aPosition")
        val aNormal = GLES20.glGetAttribLocation(handle, "aNormal")
        val aTexCoord = GLES20.glGetAttribLocation(handle, "aTexCoord")
    }

    class SkyProgram(val handle: Int) {
        val uSkyTop = GLES20.glGetUniformLocation(handle, "uSkyTop")
        val uSkyMid = GLES20.glGetUniformLocation(handle, "uSkyMid")
        val uSkyHorizon = GLES20.glGetUniformLocation(handle, "uSkyHorizon")
        val uSunColor = GLES20.glGetUniformLocation(handle, "uSunColor")
        val uSunScreenPos = GLES20.glGetUniformLocation(handle, "uSunScreenPos")
        val uTime = GLES20.glGetUniformLocation(handle, "uTime")
        val uCamYaw = GLES20.glGetUniformLocation(handle, "uCamYaw")
        val uWorldId = GLES20.glGetUniformLocation(handle, "uWorldId")
        val uNightBlend = GLES20.glGetUniformLocation(handle, "uNightBlend")

        val aPosition = GLES20.glGetAttribLocation(handle, "aPosition")
        val aTexCoord = GLES20.glGetAttribLocation(handle, "aTexCoord")
    }

    class FxProgram(val handle: Int) {
        val uMvp = GLES20.glGetUniformLocation(handle, "uMvp")
        val uColor = GLES20.glGetUniformLocation(handle, "uColor")
        val aPosition = GLES20.glGetAttribLocation(handle, "aPosition")
    }

    fun compilePbr(): PbrProgram? = linkProgram(PBR_VERTEX, PBR_FRAGMENT)?.let { PbrProgram(it) }
    fun compileSky(): SkyProgram? = linkProgram(SKY_VERTEX, SKY_FRAGMENT)?.let { SkyProgram(it) }
    fun compileFx(): FxProgram? = linkProgram(FX_VERTEX, FX_FRAGMENT)?.let { FxProgram(it) }

    private fun linkProgram(vsSource: String, fsSource: String): Int? {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource) ?: return null
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource) ?: run {
            GLES20.glDeleteShader(vs)
            return null
        }
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return null
        }
        return prog
    }

    private fun compileShader(type: Int, source: String): Int? {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return null
        }
        return shader
    }
}
