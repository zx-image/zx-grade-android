package com.zx.grade

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Locale
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val BgCanvas = Color(0xFF0E0E11)
private val BgSurface = Color(0xFF16161A)
private val BgSurfaceAlt = Color(0xFF1C1C21)
private val BgChip = Color(0xFF23232A)
private val BorderLine = Color(0xFF2B2B33)
private val TextInk = Color(0xFFF2F2F5)
private val TextMuted = Color(0xFF9C9CA8)
private val AccentCrimson = Color(0xFFB31E2D)
private val AccentCrimsonSoft = Color(0xFF9E1C28)
private val AccentGreen = Color(0xFF2F855A)
private val AccentAmber = Color(0xFFD97706)

private enum class RenderEngine(val label: String) {
    GPU_GL("GPU"),
    CPU("CPU")
}

private enum class EditorTab(val label: String) {
    BASIC("Dasar"),
    HSL("HSL"),
    WHEEL("Wheel"),
    DETAIL("Detail"),
    CROP("Rasio"),
    AI("AI")
}

private enum class GradeParam(val label: String) {
    EXPOSURE("Exposure"),
    CONTRAST("Contrast"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    SATURATION("Saturation"),
    WARMTH("Warmth")
}

private enum class HslColor(val label: String, val centerHue: Float, val chipColor: Color) {
    RED("Merah", 0f, Color(0xFFE53935)),
    ORANGE("Oranye", 30f, Color(0xFFFB8C00)),
    YELLOW("Kuning", 60f, Color(0xFFFDD835)),
    GREEN("Hijau", 120f, Color(0xFF43A047)),
    AQUA("Aqua", 180f, Color(0xFF00ACC1)),
    BLUE("Biru", 225f, Color(0xFF1E88E5)),
    PURPLE("Ungu", 275f, Color(0xFF8E24AA)),
    MAGENTA("Magenta", 325f, Color(0xFFD81B60))
}

private enum class HslChannel(val label: String) {
    HUE("Hue"),
    SAT("Saturation"),
    LUM("Luminance")
}

private enum class WheelTarget(val label: String) {
    SHADOWS("Shadows"),
    MIDTONES("Midtones"),
    HIGHLIGHTS("Highlights")
}

private enum class AspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Asli", null),
    R_1_1("1:1", 1f),
    R_4_5("4:5", 4f / 5f),
    R_3_4("3:4", 3f / 4f),
    R_9_16("9:16", 9f / 16f),
    R_16_9("16:9", 16f / 9f),
    CUSTOM("Custom", null)
}

private enum class ExportFormat(val label: String, val extension: String) {
    JPG("JPG", "jpg"),
    JPEG("JPEG", "jpeg")
}

private data class HslAdjustment(
    val hue: Float = 0f,   // -100..100
    val sat: Float = 0f,   // -100..100
    val lum: Float = 0f    // -100..100
) {
    fun isModified(): Boolean = hue != 0f || sat != 0f || lum != 0f
}

private data class WheelAdjustment(
    val hue: Float = 0f,       // 0..360
    val amount: Float = 0f,    // 0..1
    val luminance: Float = 0f  // -100..100 (Lightroom-style wheel luminance)
) {
    fun isModified(): Boolean = amount > 0.01f || abs(luminance) > 0.5f
}

private data class ExportBannerState(
    val title: String,
    val detail: String,
    val isError: Boolean = false
)

private data class GeometryKey(
    val aspectPreset: AspectPreset,
    val customW: String,
    val customH: String,
    val baseRotationDeg: Int,
    val fineRotationDeg: Float
)

private data class EditState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val sharpen: Float = 0f,
    val clarity: Float = 0f,
    val hsl: Map<HslColor, HslAdjustment> = HslColor.values().associateWith { HslAdjustment() },
    val shadowWheel: WheelAdjustment = WheelAdjustment(),
    val midtoneWheel: WheelAdjustment = WheelAdjustment(),
    val highlightWheel: WheelAdjustment = WheelAdjustment(),
    val wheelBlending: Float = 50f,  // 0..100 (default 50 like Lightroom)
    val wheelBalance: Float = 0f,    // -100..100 (shift toward shadows or highlights)
    val aspectPreset: AspectPreset = AspectPreset.ORIGINAL,
    val customW: String = "4",
    val customH: String = "5",
    val baseRotationDeg: Int = 0,
    val fineRotationDeg: Float = 0f
) {
    fun geometryKey(): GeometryKey = GeometryKey(aspectPreset, customW, customH, baseRotationDeg, fineRotationDeg)

    fun getBasic(param: GradeParam): Float = when (param) {
        GradeParam.EXPOSURE -> exposure
        GradeParam.CONTRAST -> contrast
        GradeParam.HIGHLIGHTS -> highlights
        GradeParam.SHADOWS -> shadows
        GradeParam.SATURATION -> saturation
        GradeParam.WARMTH -> warmth
    }

    fun updateBasic(param: GradeParam, value: Float): EditState = when (param) {
        GradeParam.EXPOSURE -> copy(exposure = value)
        GradeParam.CONTRAST -> copy(contrast = value)
        GradeParam.HIGHLIGHTS -> copy(highlights = value)
        GradeParam.SHADOWS -> copy(shadows = value)
        GradeParam.SATURATION -> copy(saturation = value)
        GradeParam.WARMTH -> copy(warmth = value)
    }

    fun updateHsl(color: HslColor, channel: HslChannel, value: Float): EditState {
        val current = hsl[color] ?: HslAdjustment()
        val updated = when (channel) {
            HslChannel.HUE -> current.copy(hue = value)
            HslChannel.SAT -> current.copy(sat = value)
            HslChannel.LUM -> current.copy(lum = value)
        }
        return copy(hsl = hsl.toMutableMap().apply { put(color, updated) })
    }

    fun getWheel(target: WheelTarget): WheelAdjustment = when (target) {
        WheelTarget.SHADOWS -> shadowWheel
        WheelTarget.MIDTONES -> midtoneWheel
        WheelTarget.HIGHLIGHTS -> highlightWheel
    }

    fun updateWheel(target: WheelTarget, adj: WheelAdjustment): EditState = when (target) {
        WheelTarget.SHADOWS -> copy(shadowWheel = adj)
        WheelTarget.MIDTONES -> copy(midtoneWheel = adj)
        WheelTarget.HIGHLIGHTS -> copy(highlightWheel = adj)
    }

    fun activeRatio(): Float? {
        return if (aspectPreset == AspectPreset.CUSTOM) {
            val w = customW.toFloatOrNull()
            val h = customH.toFloatOrNull()
            if (w != null && h != null && w > 0f && h > 0f) {
                (w / h).coerceIn(0.2f, 5f)
            } else null
        } else {
            aspectPreset.ratio
        }
    }

    fun hasColorChanges(): Boolean {
        return exposure != 0f || contrast != 0f || highlights != 0f ||
            shadows != 0f || saturation != 0f || warmth != 0f ||
            sharpen != 0f || clarity != 0f ||
            hsl.values.any { it.isModified() } ||
            shadowWheel.isModified() || midtoneWheel.isModified() || highlightWheel.isModified()
    }

    fun isDefault(): Boolean {
        return !hasColorChanges() &&
            wheelBlending == 50f && wheelBalance == 0f &&
            aspectPreset == AspectPreset.ORIGINAL &&
            baseRotationDeg == 0 && fineRotationDeg == 0f
    }
}

// =========================================================================
// CUSTOM VECTOR ICONS (Lightweight, Zero extra Gradle deps)
// =========================================================================

@Composable
private fun ZxLogoMark(size: Dp = 26.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = min(w, h) * 0.44f
        val c = Offset(w / 2f, h / 2f)
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFFB31E2D),
                    Color(0xFFD97706),
                    Color(0xFF00ACC1),
                    Color(0xFF1E88E5),
                    Color(0xFFB31E2D)
                ),
                center = c
            ),
            radius = r,
            center = c,
            style = Stroke(width = w * 0.11f)
        )
        drawCircle(
            color = AccentCrimson,
            radius = r * 0.34f,
            center = c
        )
    }
}

@Composable
private fun TabVectorIcon(
    tab: EditorTab,
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            EditorTab.BASIC -> {
                // 3 horizontal sliders
                drawLine(tint, Offset(w * 0.12f, h * 0.25f), Offset(w * 0.88f, h * 0.25f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.38f, h * 0.25f))
                drawLine(tint, Offset(w * 0.12f, h * 0.52f), Offset(w * 0.88f, h * 0.52f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.52f))
                drawLine(tint, Offset(w * 0.12f, h * 0.79f), Offset(w * 0.88f, h * 0.79f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.79f))
            }
            EditorTab.HSL -> {
                // 3 overlapping color dots
                drawCircle(Color(0xFFE53935), radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.31f))
                drawCircle(Color(0xFF43A047), radius = w * 0.22f, center = Offset(w * 0.31f, h * 0.67f))
                drawCircle(Color(0xFF1E88E5), radius = w * 0.22f, center = Offset(w * 0.69f, h * 0.67f))
            }
            EditorTab.WHEEL -> {
                // Color grading ring + crosshair
                val c = Offset(w / 2f, h / 2f)
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
                        center = c
                    ),
                    radius = w * 0.39f,
                    center = c,
                    style = Stroke(width = w * 0.14f)
                )
                drawCircle(tint, radius = w * 0.08f, center = c)
            }
            EditorTab.DETAIL -> {
                // Sharpness triangle prism
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.15f)
                    lineTo(w * 0.86f, h * 0.82f)
                    lineTo(w * 0.14f, h * 0.82f)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), strokeWidth = w * 0.08f)
            }
            EditorTab.CROP -> {
                // Crop frame brackets
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.10f)
                    lineTo(w * 0.28f, h * 0.72f)
                    lineTo(w * 0.90f, h * 0.72f)
                }
                drawPath(path, color = tint, style = stroke)
                val path2 = Path().apply {
                    moveTo(w * 0.10f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.90f)
                }
                drawPath(path2, color = tint, style = stroke)
            }
            EditorTab.AI -> {
                // 4-point sparkle star
                val star = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    quadraticBezierTo(w * 0.55f, h * 0.45f, w * 0.92f, h * 0.5f)
                    quadraticBezierTo(w * 0.55f, h * 0.55f, w * 0.5f, h * 0.92f)
                    quadraticBezierTo(w * 0.45f, h * 0.55f, w * 0.08f, h * 0.5f)
                    quadraticBezierTo(w * 0.45f, h * 0.45f, w * 0.5f, h * 0.08f)
                    close()
                }
                drawPath(star, color = tint)
            }
        }
    }
}

// =========================================================================
// OPENGL ES 2.0 REAL-TIME GPU SHADER ENGINE
// =========================================================================

private const val VERTEX_SHADER_SRC = """
attribute vec4 aPosition;
attribute vec2 aTexCoord;
varying vec2 vTexCoord;
void main() {
    gl_Position = aPosition;
    vTexCoord = aTexCoord;
}
"""

private const val FRAGMENT_SHADER_SRC = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

varying vec2 vTexCoord;
uniform sampler2D uTexture;
uniform vec2 uTexelSize;
uniform float uBypass;

uniform float uExposure;
uniform float uContrast;
uniform float uHighlights;
uniform float uShadows;
uniform float uSaturation;
uniform float uWarmth;
uniform float uClarity;
uniform float uSharpen;

uniform vec3 uHsl[8];
uniform vec3 uWheelShadow;
uniform vec3 uWheelMid;
uniform vec3 uWheelHigh;
uniform float uWheelLumShadow;
uniform float uWheelLumMid;
uniform float uWheelLumHigh;
uniform float uWheelBlending;
uniform float uWheelBalance;

vec3 rgb2hsv(vec3 c) {
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

void applyHslBand(float hue, float center, vec3 adj, inout float dH, inout float dS, inout float dL) {
    float diff = abs(hue - center);
    if (diff > 180.0) diff = 360.0 - diff;
    if (diff < 35.0) {
        float w = 1.0 - (diff / 35.0);
        dH += (adj.x * 35.0) * w;
        dS += (adj.y * 0.65) * w;
        dL += (adj.z * 0.35) * w;
    }
}

void main() {
    vec4 baseSample = texture2D(uTexture, vTexCoord);
    vec3 col = baseSample.rgb;

    if (uBypass > 0.5) {
        gl_FragColor = vec4(col, 1.0);
        return;
    }

    // 1. Sharpen (fast 3x3 unsharp mask directly on GPU)
    if (uSharpen > 0.005) {
        vec3 n = texture2D(uTexture, vTexCoord + vec2(0.0, -uTexelSize.y)).rgb;
        vec3 s = texture2D(uTexture, vTexCoord + vec2(0.0, uTexelSize.y)).rgb;
        vec3 l = texture2D(uTexture, vTexCoord + vec2(-uTexelSize.x, 0.0)).rgb;
        vec3 r = texture2D(uTexture, vTexCoord + vec2(uTexelSize.x, 0.0)).rgb;
        vec3 avg = (n + s + l + r) * 0.25;
        col = clamp(col + (col - avg) * (uSharpen * 1.4), 0.0, 1.0);
    }

    // 2. Exposure
    float expGain = pow(2.0, uExposure);
    col *= expGain;

    // 3. Contrast + Clarity + Highlights + Shadows
    float contrastScale = 1.0 + uContrast * 0.75 + uClarity * 0.20;
    float highlightScale = 1.0 + uHighlights * 0.25;
    float shadowLift = uShadows * (42.0 / 255.0);
    col = (col - 0.5) * contrastScale + 0.5;
    col = col * highlightScale + shadowLift;
    col = clamp(col, 0.0, 1.0);

    // 4. Saturation
    float lumBase = dot(col, vec3(0.299, 0.587, 0.114));
    col = clamp(mix(vec3(lumBase), col, clamp(1.0 + uSaturation, 0.0, 2.0)), 0.0, 1.0);

    // 5. Warmth
    float wShift = uWarmth * (28.0 / 255.0);
    col.r += wShift;
    col.g += wShift * 0.15;
    col.b -= wShift;
    col = clamp(col, 0.0, 1.0);

    // 6. 8-Band HSL (unrolled with constant indices for maximum GPU compatibility)
    vec3 hsv = rgb2hsv(col);
    float hueDeg = hsv.x * 360.0;
    float dH = 0.0;
    float dS = 0.0;
    float dL = 0.0;
    applyHslBand(hueDeg, 0.0,   uHsl[0], dH, dS, dL);
    applyHslBand(hueDeg, 30.0,  uHsl[1], dH, dS, dL);
    applyHslBand(hueDeg, 60.0,  uHsl[2], dH, dS, dL);
    applyHslBand(hueDeg, 120.0, uHsl[3], dH, dS, dL);
    applyHslBand(hueDeg, 180.0, uHsl[4], dH, dS, dL);
    applyHslBand(hueDeg, 225.0, uHsl[5], dH, dS, dL);
    applyHslBand(hueDeg, 275.0, uHsl[6], dH, dS, dL);
    applyHslBand(hueDeg, 325.0, uHsl[7], dH, dS, dL);
    if (dH != 0.0 || dS != 0.0 || dL != 0.0) {
        hsv.x = mod(hsv.x + (dH / 360.0) + 1.0, 1.0);
        hsv.y = clamp(hsv.y + dS, 0.0, 1.0);
        hsv.z = clamp(hsv.z + dL, 0.0, 1.0);
        col = hsv2rgb(hsv);
    }

    // 7. 3-Way Color Wheels + Per-Wheel Luminance + Blending + Balance
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    float balShift = uWheelBalance * 0.25; // shift midpoint
    float pivot = clamp(0.5 - balShift, 0.15, 0.85);
    float feather = mix(0.18, 0.65, clamp(uWheelBlending, 0.0, 1.0));

    float wSh = 1.0 - smoothstep(max(0.0, pivot - feather), min(1.0, pivot + feather * 0.35), lum);
    float wHl = smoothstep(max(0.0, pivot - feather * 0.35), min(1.0, pivot + feather), lum);
    float wMid = clamp(1.0 - abs(lum - pivot) / max(0.15, feather), 0.0, 1.0);

    vec3 wheelColorShift = uWheelShadow * wSh + uWheelMid * wMid + uWheelHigh * wHl;
    float wheelLumShift = uWheelLumShadow * wSh + uWheelLumMid * wMid + uWheelLumHigh * wHl;

    col = clamp(col + wheelColorShift + vec3(wheelLumShift), 0.0, 1.0);
    gl_FragColor = vec4(col, 1.0);
}
"""

private fun wheelToRgbDelta(wheel: WheelAdjustment, strength: Float): FloatArray {
    if (wheel.amount <= 0.01f) return floatArrayOf(0f, 0f, 0f)
    val color = AndroidColor.HSVToColor(floatArrayOf(wheel.hue, 1f, 1f))
    val r = AndroidColor.red(color) / 255f - 0.5f
    val g = AndroidColor.green(color) / 255f - 0.5f
    val b = AndroidColor.blue(color) / 255f - 0.5f
    val scale = wheel.amount * strength
    return floatArrayOf(r * scale, g * scale, b * scale)
}

private class ZxGradeGlRenderer : GLSurfaceView.Renderer {
    private var program = 0
    private var textureId = 0
    private var pendingBitmap: Bitmap? = null
    private var texW = 1
    private var texH = 1
    private var viewW = 1
    private var viewH = 1

    @Volatile
    var editState: EditState = EditState()
    @Volatile
    var bypass: Boolean = false

    private val quadVertices = floatArrayOf(
        -1f, -1f, 0f, 1f,
         1f, -1f, 1f, 1f,
        -1f,  1f, 0f, 0f,
         1f,  1f, 1f, 0f
    )
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(quadVertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(quadVertices)
            position(0)
        }

    // Uniform handles
    private var aPositionLoc = 0
    private var aTexCoordLoc = 0
    private var uTextureLoc = 0
    private var uTexelSizeLoc = 0
    private var uBypassLoc = 0
    private var uExposureLoc = 0
    private var uContrastLoc = 0
    private var uHighlightsLoc = 0
    private var uShadowsLoc = 0
    private var uSaturationLoc = 0
    private var uWarmthLoc = 0
    private var uClarityLoc = 0
    private var uSharpenLoc = 0
    private var uHslLoc = 0
    private var uWheelShadowLoc = 0
    private var uWheelMidLoc = 0
    private var uWheelHighLoc = 0
    private var uWheelLumShadowLoc = 0
    private var uWheelLumMidLoc = 0
    private var uWheelLumHighLoc = 0
    private var uWheelBlendingLoc = 0
    private var uWheelBalanceLoc = 0

    private val hslBuffer = FloatArray(24)

    fun setBitmap(bmp: Bitmap) {
        synchronized(this) {
            pendingBitmap = bmp
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.086f, 0.086f, 0.102f, 1f)
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_SRC)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SRC)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)

        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(program, "aTexCoord")
        uTextureLoc = GLES20.glGetUniformLocation(program, "uTexture")
        uTexelSizeLoc = GLES20.glGetUniformLocation(program, "uTexelSize")
        uBypassLoc = GLES20.glGetUniformLocation(program, "uBypass")
        uExposureLoc = GLES20.glGetUniformLocation(program, "uExposure")
        uContrastLoc = GLES20.glGetUniformLocation(program, "uContrast")
        uHighlightsLoc = GLES20.glGetUniformLocation(program, "uHighlights")
        uShadowsLoc = GLES20.glGetUniformLocation(program, "uShadows")
        uSaturationLoc = GLES20.glGetUniformLocation(program, "uSaturation")
        uWarmthLoc = GLES20.glGetUniformLocation(program, "uWarmth")
        uClarityLoc = GLES20.glGetUniformLocation(program, "uClarity")
        uSharpenLoc = GLES20.glGetUniformLocation(program, "uSharpen")
        uHslLoc = GLES20.glGetUniformLocation(program, "uHsl")
        uWheelShadowLoc = GLES20.glGetUniformLocation(program, "uWheelShadow")
        uWheelMidLoc = GLES20.glGetUniformLocation(program, "uWheelMid")
        uWheelHighLoc = GLES20.glGetUniformLocation(program, "uWheelHigh")
        uWheelLumShadowLoc = GLES20.glGetUniformLocation(program, "uWheelLumShadow")
        uWheelLumMidLoc = GLES20.glGetUniformLocation(program, "uWheelLumMid")
        uWheelLumHighLoc = GLES20.glGetUniformLocation(program, "uWheelLumHigh")
        uWheelBlendingLoc = GLES20.glGetUniformLocation(program, "uWheelBlending")
        uWheelBalanceLoc = GLES20.glGetUniformLocation(program, "uWheelBalance")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = max(1, width)
        viewH = max(1, height)
        GLES20.glViewport(0, 0, viewW, viewH)
        updateFitQuad()
    }

    private fun updateFitQuad() {
        val imgAspect = texW.toFloat() / max(1, texH).toFloat()
        val viewAspect = viewW.toFloat() / max(1, viewH).toFloat()
        val sx: Float
        val sy: Float
        if (imgAspect > viewAspect) {
            sx = 1f
            sy = viewAspect / imgAspect
        } else {
            sx = imgAspect / viewAspect
            sy = 1f
        }
        quadVertices[0] = -sx; quadVertices[1] = -sy
        quadVertices[4] =  sx; quadVertices[5] = -sy
        quadVertices[8] = -sx; quadVertices[9] =  sy
        quadVertices[12] = sx; quadVertices[13] = sy
        vertexBuffer.position(0)
        vertexBuffer.put(quadVertices)
        vertexBuffer.position(0)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val toUpload: Bitmap? = synchronized(this) {
            val b = pendingBitmap
            pendingBitmap = null
            b
        }
        if (toUpload != null && !toUpload.isRecycled) {
            texW = max(1, toUpload.width)
            texH = max(1, toUpload.height)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, toUpload, 0)
            updateFitQuad()
        }

        if (program == 0 || textureId == 0) return

        val s = editState
        GLES20.glUseProgram(program)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniform1i(uTextureLoc, 0)
        GLES20.glUniform2f(uTexelSizeLoc, 1f / texW.toFloat(), 1f / texH.toFloat())
        GLES20.glUniform1f(uBypassLoc, if (bypass) 1f else 0f)

        GLES20.glUniform1f(uExposureLoc, s.exposure / 100f)
        GLES20.glUniform1f(uContrastLoc, s.contrast / 100f)
        GLES20.glUniform1f(uHighlightsLoc, s.highlights / 100f)
        GLES20.glUniform1f(uShadowsLoc, s.shadows / 100f)
        GLES20.glUniform1f(uSaturationLoc, s.saturation / 100f)
        GLES20.glUniform1f(uWarmthLoc, s.warmth / 100f)
        GLES20.glUniform1f(uClarityLoc, s.clarity / 100f)
        GLES20.glUniform1f(uSharpenLoc, s.sharpen / 100f)

        val hslOrder = HslColor.values()
        for (i in hslOrder.indices) {
            val adj = s.hsl[hslOrder[i]] ?: HslAdjustment()
            hslBuffer[i * 3] = adj.hue / 100f
            hslBuffer[i * 3 + 1] = adj.sat / 100f
            hslBuffer[i * 3 + 2] = adj.lum / 100f
        }
        GLES20.glUniform3fv(uHslLoc, 8, hslBuffer, 0)

        val shD = wheelToRgbDelta(s.shadowWheel, 0.28f)
        val mdD = wheelToRgbDelta(s.midtoneWheel, 0.22f)
        val hlD = wheelToRgbDelta(s.highlightWheel, 0.28f)
        GLES20.glUniform3f(uWheelShadowLoc, shD[0], shD[1], shD[2])
        GLES20.glUniform3f(uWheelMidLoc, mdD[0], mdD[1], mdD[2])
        GLES20.glUniform3f(uWheelHighLoc, hlD[0], hlD[1], hlD[2])
        GLES20.glUniform1f(uWheelLumShadowLoc, (s.shadowWheel.luminance / 100f) * 0.28f)
        GLES20.glUniform1f(uWheelLumMidLoc, (s.midtoneWheel.luminance / 100f) * 0.28f)
        GLES20.glUniform1f(uWheelLumHighLoc, (s.highlightWheel.luminance / 100f) * 0.28f)
        GLES20.glUniform1f(uWheelBlendingLoc, s.wheelBlending / 100f)
        GLES20.glUniform1f(uWheelBalanceLoc, s.wheelBalance / 100f)

        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

        vertexBuffer.position(2)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aTexCoordLoc)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}

// =========================================================================
// CPU PIPELINE (Used for Full-Resolution Export & CPU Fallback Mode)
// =========================================================================

private fun buildAndroidColorMatrix(state: EditState): AndroidColorMatrix {
    val combined = AndroidColorMatrix()
    val expGain = 2f.pow(state.exposure / 100f)
    combined.postConcat(
        AndroidColorMatrix(
            floatArrayOf(
                expGain, 0f, 0f, 0f, 0f,
                0f, expGain, 0f, 0f, 0f,
                0f, 0f, expGain, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    val clarityBoost = (state.clarity / 100f) * 0.2f
    val contrastScale = 1f + (state.contrast / 100f) * 0.75f + clarityBoost
    val contrastTranslate = 128f * (1f - contrastScale)
    val shadowLift = (state.shadows / 100f) * 42f
    val highlightScale = 1f + (state.highlights / 100f) * 0.25f
    val finalScale = contrastScale * highlightScale
    val finalTranslate = contrastTranslate + shadowLift
    combined.postConcat(
        AndroidColorMatrix(
            floatArrayOf(
                finalScale, 0f, 0f, 0f, finalTranslate,
                0f, finalScale, 0f, 0f, finalTranslate,
                0f, 0f, finalScale, 0f, finalTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    val satMatrix = AndroidColorMatrix()
    satMatrix.setSaturation((1f + state.saturation / 100f).coerceIn(0f, 2f))
    combined.postConcat(satMatrix)

    val w = (state.warmth / 100f) * 28f
    combined.postConcat(
        AndroidColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, w,
                0f, 1f, 0f, 0f, w * 0.15f,
                0f, 0f, 1f, 0f, -w,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    return combined
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val denom = (edge1 - edge0).coerceAtLeast(0.0001f)
    val t = ((x - edge0) / denom).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun applyGeometry(source: Bitmap, state: EditState): Bitmap {
    val totalAngle = (state.baseRotationDeg + state.fineRotationDeg)
    val rotated = if (abs(totalAngle) > 0.05f) {
        val m = Matrix().apply { postRotate(totalAngle) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    } else {
        source
    }

    val targetRatio = state.activeRatio() ?: return rotated
    val rw = rotated.width
    val rh = rotated.height
    val currentRatio = rw.toFloat() / rh.toFloat()

    val cropW: Int
    val cropH: Int
    if (currentRatio > targetRatio) {
        cropH = rh
        cropW = (rh * targetRatio).roundToInt().coerceIn(1, rw)
    } else {
        cropW = rw
        cropH = (rw / targetRatio).roundToInt().coerceIn(1, rh)
    }

    val startX = ((rw - cropW) / 2).coerceAtLeast(0)
    val startY = ((rh - cropH) / 2).coerceAtLeast(0)
    val cropped = Bitmap.createBitmap(rotated, startX, startY, cropW, cropH)
    if (rotated !== source && rotated !== cropped) rotated.recycle()
    return cropped
}

private fun applyFullPipeline(source: Bitmap, state: EditState): Bitmap {
    val geomBmp = applyGeometry(source, state)
    val w = geomBmp.width
    val h = geomBmp.height

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
    }
    canvas.drawBitmap(geomBmp, 0f, 0f, paint)
    if (geomBmp !== source) geomBmp.recycle()

    val needHsl = state.hsl.values.any { it.isModified() }
    val needWheel = state.shadowWheel.isModified() || state.midtoneWheel.isModified() || state.highlightWheel.isModified()
    val needSharpen = state.sharpen > 0.5f
    if (!needHsl && !needWheel && !needSharpen) return out

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)

    if (needHsl || needWheel) {
        val shDelta = wheelToRgbDelta(state.shadowWheel, 71f)
        val mdDelta = wheelToRgbDelta(state.midtoneWheel, 56f)
        val hlDelta = wheelToRgbDelta(state.highlightWheel, 71f)
        val shLum = (state.shadowWheel.luminance / 100f) * 71f
        val mdLum = (state.midtoneWheel.luminance / 100f) * 71f
        val hlLum = (state.highlightWheel.luminance / 100f) * 71f

        val balShift = (state.wheelBalance / 100f) * 0.25f
        val pivot = (0.5f - balShift).coerceIn(0.15f, 0.85f)
        val feather = 0.18f + (state.wheelBlending / 100f) * (0.65f - 0.18f)

        val hslArray = HslColor.values().map { it.centerHue to (state.hsl[it] ?: HslAdjustment()) }
        val hsv = FloatArray(3)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = p and 0xFF000000.toInt()
            var r = (p shr 16) and 0xFF
            var g = (p shr 8) and 0xFF
            var b = p and 0xFF

            if (needHsl) {
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val hue = hsv[0]
                var dHue = 0f
                var dSat = 0f
                var dLum = 0f
                for ((center, adj) in hslArray) {
                    if (!adj.isModified()) continue
                    var diff = abs(hue - center)
                    if (diff > 180f) diff = 360f - diff
                    if (diff < 35f) {
                        val weight = 1f - (diff / 35f)
                        dHue += (adj.hue / 100f) * 35f * weight
                        dSat += (adj.sat / 100f) * 0.65f * weight
                        dLum += (adj.lum / 100f) * 0.35f * weight
                    }
                }
                if (dHue != 0f || dSat != 0f || dLum != 0f) {
                    hsv[0] = (hsv[0] + dHue + 360f) % 360f
                    hsv[1] = (hsv[1] + dSat).coerceIn(0f, 1f)
                    hsv[2] = (hsv[2] + dLum).coerceIn(0f, 1f)
                    val newRgb = AndroidColor.HSVToColor(hsv)
                    r = (newRgb shr 16) and 0xFF
                    g = (newRgb shr 8) and 0xFF
                    b = newRgb and 0xFF
                }
            }

            if (needWheel) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val wSh = 1f - smoothstep(max(0f, pivot - feather), min(1f, pivot + feather * 0.35f), lum)
                val wHl = smoothstep(max(0f, pivot - feather * 0.35f), min(1f, pivot + feather), lum)
                val wMid = (1f - abs(lum - pivot) / max(0.15f, feather)).coerceIn(0f, 1f)
                val lumAdd = shLum * wSh + mdLum * wMid + hlLum * wHl

                r = (r + shDelta[0] * wSh + mdDelta[0] * wMid + hlDelta[0] * wHl + lumAdd).roundToInt().coerceIn(0, 255)
                g = (g + shDelta[1] * wSh + mdDelta[1] * wMid + hlDelta[1] * wHl + lumAdd).roundToInt().coerceIn(0, 255)
                b = (b + shDelta[2] * wSh + mdDelta[2] * wMid + hlDelta[2] * wHl + lumAdd).roundToInt().coerceIn(0, 255)
            }

            pixels[i] = a or (r shl 16) or (g shl 8) or b
        }
    }

    if (needSharpen) {
        val amount = (state.sharpen / 100f) * 1.4f
        val srcCopy = pixels.clone()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = srcCopy[idx]
                val top = srcCopy[idx - w]
                val bot = srcCopy[idx + w]
                val lft = srcCopy[idx - 1]
                val rgt = srcCopy[idx + 1]
                val a = c and 0xFF000000.toInt()
                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF
                val ar = (((top shr 16) and 0xFF) + ((bot shr 16) and 0xFF) + ((lft shr 16) and 0xFF) + ((rgt shr 16) and 0xFF)) / 4f
                val ag = (((top shr 8) and 0xFF) + ((bot shr 8) and 0xFF) + ((lft shr 8) and 0xFF) + ((rgt shr 8) and 0xFF)) / 4f
                val ab = ((top and 0xFF) + (bot and 0xFF) + (lft and 0xFF) + (rgt and 0xFF)) / 4f
                val nr = (cr + (cr - ar) * amount).roundToInt().coerceIn(0, 255)
                val ng = (cg + (cg - ag) * amount).roundToInt().coerceIn(0, 255)
                val nb = (cb + (cb - ab) * amount).roundToInt().coerceIn(0, 255)
                pixels[idx] = a or (nr shl 16) or (ng shl 8) or nb
            }
        }
    }

    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun decodeAutoOrientedBitmap(context: Context, uri: Uri): Pair<Bitmap?, Int> {
    return try {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null to 0

        val rotationDeg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

        if (rotationDeg == 0) raw to 0
        else {
            val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
            val fixed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            if (fixed !== raw) raw.recycle()
            fixed to rotationDeg
        }
    } catch (_: Exception) {
        null to 0
    }
}

private fun makePreviewBitmap(source: Bitmap, maxDim: Int = 1280): Bitmap {
    val maxSide = max(source.width, source.height)
    if (maxSide <= maxDim) return source
    val scale = maxDim.toFloat() / maxSide.toFloat()
    val nw = (source.width * scale).roundToInt().coerceAtLeast(1)
    val nh = (source.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, nw, nh, true)
}

private fun formatFileSize(bytes: Int): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) String.format(Locale.US, "%.2f MB", kb / 1024.0)
    else String.format(Locale.US, "%.0f KB", kb)
}

private data class SaveResult(
    val success: Boolean,
    val fileName: String = "",
    val sizeText: String = "",
    val outW: Int = 0,
    val outH: Int = 0,
    val error: String = ""
)

private fun renderAndSaveImage(
    context: Context,
    source: Bitmap,
    state: EditState,
    format: ExportFormat,
    quality: Int
): SaveResult {
    return try {
        val output = applyFullPipeline(source, state)
        val outW = output.width
        val outH = output.height
        val buffer = ByteArrayOutputStream()
        output.compress(Bitmap.CompressFormat.JPEG, quality, buffer)
        val bytes = buffer.toByteArray()
        if (output !== source) output.recycle()

        val fileName = "ZXGrade_${System.currentTimeMillis()}.${format.extension}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZXGrade")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SaveResult(false, error = "Gagal membuat file di galeri")
            resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                ?: return SaveResult(false, error = "Tidak dapat menulis stream file")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "ZXGrade"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out -> out.write(bytes) }
        }
        SaveResult(true, fileName, formatFileSize(bytes.size), outW, outH)
    } catch (e: Exception) {
        SaveResult(false, error = e.message ?: "Terjadi kesalahan saat ekspor")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgCanvas,
                    surface = BgSurface,
                    primary = AccentCrimson,
                    onPrimary = Color.White,
                    onBackground = TextInk,
                    onSurface = TextInk
                )
            ) {
                ZxGradeApp()
            }
        }
    }
}

@Composable
private fun ColorWheelPicker(
    adjustment: WheelAdjustment,
    onChange: (WheelAdjustment) -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelColors = remember {
        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
    }
    Box(
        modifier = modifier
            .size(112.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = change.position.x - cx
                    val dy = change.position.y - cy
                    val radius = min(cx, cy).coerceAtLeast(1f)
                    val dist = hypot(dx, dy).coerceAtMost(radius)
                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    if (angle < 0f) angle += 360f
                    onChange(adjustment.copy(hue = angle, amount = (dist / radius).coerceIn(0f, 1f)))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val radius = min(cx, cy).coerceAtLeast(1f)
                    val dist = hypot(dx, dy).coerceAtMost(radius)
                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    if (angle < 0f) angle += 360f
                    onChange(adjustment.copy(hue = angle, amount = (dist / radius).coerceIn(0f, 1f)))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Brush.sweepGradient(wheelColors, center), radius = radius, center = center)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF28282E), Color.Transparent), center = center, radius = radius),
                radius = radius, center = center
            )
            drawCircle(BorderLine, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
            drawLine(Color.White.copy(alpha = 0.22f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.22f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 1.dp.toPx())

            val rad = adjustment.hue * (PI / 180.0)
            val px = center.x + (cos(rad) * adjustment.amount * radius).toFloat()
            val py = center.y + (sin(rad) * adjustment.amount * radius).toFloat()
            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(px, py))
            drawCircle(AccentCrimson, radius = 3.5.dp.toPx(), center = Offset(px, py))
        }
    }
}

@Composable
private fun HomeEmptyHero(onPickGallery: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2A1419), BgSurface, BgSurface),
                    radius = 680f
                )
            )
    ) {
        // Subtle studio grid lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 44.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.03f)
            var x = step
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top version chip
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, BorderLine, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AccentGreen)
                )
                Text(
                    text = "v0.5 · GPU OpenGL ES 2.0 Aktif",
                    fontSize = 11.sp,
                    color = TextInk,
                    fontWeight = FontWeight.Medium
                )
            }

            // Center hero
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(BgSurfaceAlt)
                        .border(1.dp, AccentCrimson.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    ZxLogoMark(size = 50.dp)
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Studio Grading di Genggaman",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextInk,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Real-time GPU shader ala Lightroom — tanpa lag saat geser HSL, 3-Way Color Wheel, dan Sharpen.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Text(
                        text = "Pilih Foto dari Galeri",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            // Bottom feature strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeaturePill(EditorTab.BASIC, "6 Slider Dasar", Modifier.weight(1f))
                    FeaturePill(EditorTab.HSL, "HSL 8 Warna", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeaturePill(EditorTab.WHEEL, "Wheel + Lum", Modifier.weight(1f))
                    FeaturePill(EditorTab.CROP, "Rasio & EXIF", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FeaturePill(tab: EditorTab, title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BgSurfaceAlt.copy(alpha = 0.85f))
            .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TabVectorIcon(tab = tab, tint = TextInk, modifier = Modifier.size(15.dp))
        Text(text = title, fontSize = 11.sp, color = TextInk, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ZxGradeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var geomPreview by remember { mutableStateOf<Bitmap?>(null) }
    var cpuRenderedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var detectedExifRot by remember { mutableStateOf(0) }

    var engine by remember { mutableStateOf(RenderEngine.GPU_GL) }
    var editState by remember { mutableStateOf(EditState()) }
    var activeTab by remember { mutableStateOf(EditorTab.BASIC) }
    var activeBasic by remember { mutableStateOf(GradeParam.EXPOSURE) }
    var activeHslColor by remember { mutableStateOf(HslColor.RED) }
    var activeHslChannel by remember { mutableStateOf(HslChannel.HUE) }
    var activeWheel by remember { mutableStateOf(WheelTarget.MIDTONES) }
    var showOriginal by remember { mutableStateOf(false) }

    var showExportDialog by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPG) }
    var selectedQuality by remember { mutableStateOf(90) }
    var isExporting by remember { mutableStateOf(false) }
    var exportStage by remember { mutableStateOf("") }
    var bannerState by remember { mutableStateOf<ExportBannerState?>(null) }

    // OpenGL renderer & view reference
    val glRenderer = remember { ZxGradeGlRenderer() }
    var glSurfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }

    LaunchedEffect(bannerState) {
        if (bannerState != null) {
            delay(3800)
            bannerState = null
        }
    }

    // Recompute geometry bitmap ONLY when crop/rotation parameters change
    val geoKey = editState.geometryKey()
    LaunchedEffect(previewSource, geoKey) {
        val src = previewSource ?: return@LaunchedEffect
        val out = withContext(Dispatchers.Default) {
            applyGeometry(src, editState)
        }
        geomPreview = out
        glRenderer.setBitmap(out)
        glSurfaceView?.requestRender()
    }

    // Update GPU shader uniforms instantly whenever editState or showOriginal changes
    LaunchedEffect(editState, showOriginal, engine) {
        if (engine == RenderEngine.GPU_GL) {
            glRenderer.editState = editState
            glRenderer.bypass = showOriginal
            glSurfaceView?.requestRender()
        }
    }

    // CPU fallback mode preview
    LaunchedEffect(geomPreview, editState, engine) {
        if (engine != RenderEngine.CPU) return@LaunchedEffect
        val src = geomPreview ?: return@LaunchedEffect
        val out = withContext(Dispatchers.Default) {
            applyFullPipeline(src, editState.copy(aspectPreset = AspectPreset.ORIGINAL, baseRotationDeg = 0, fineRotationDeg = 0f))
        }
        cpuRenderedPreview = out
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val (loaded, exifDeg) = withContext(Dispatchers.IO) {
                    decodeAutoOrientedBitmap(context, uri)
                }
                if (loaded != null) {
                    val prev = makePreviewBitmap(loaded, 1280)
                    fullBitmap = loaded
                    previewSource = prev
                    geomPreview = prev
                    cpuRenderedPreview = prev
                    detectedExifRot = exifDeg
                    editState = EditState()
                    showOriginal = false
                    glRenderer.setBitmap(prev)
                    glRenderer.editState = EditState()
                    glRenderer.bypass = false
                    glSurfaceView?.requestRender()
                    if (exifDeg != 0) {
                        bannerState = ExportBannerState(
                            title = "Rotasi otomatis diterapkan",
                            detail = "Orientasi EXIF dikoreksi ${exifDeg}°"
                        )
                    }
                }
            }
        }
    }

    val openGallery = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Box(modifier = Modifier.fillMaxSize().background(BgCanvas)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZxLogoMark(size = 24.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ZX", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextInk)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Grade", fontSize = 17.sp, color = TextMuted)
                    }
                }

                if (fullBitmap != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Toggle GPU/CPU badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (engine == RenderEngine.GPU_GL) AccentGreen.copy(alpha = 0.2f) else BgChip)
                                .border(
                                    1.dp,
                                    if (engine == RenderEngine.GPU_GL) AccentGreen else BorderLine,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    engine = if (engine == RenderEngine.GPU_GL) RenderEngine.CPU else RenderEngine.GPU_GL
                                    bannerState = ExportBannerState(
                                        title = if (engine == RenderEngine.GPU_GL) "Mode GPU · OpenGL ES 2.0" else "Mode CPU (Fallback)",
                                        detail = if (engine == RenderEngine.GPU_GL) "Slider diproses real-time di shader GPU" else "Preview dihitung bertahap di CPU"
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = engine.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (engine == RenderEngine.GPU_GL) AccentGreen else TextMuted
                            )
                        }

                        OutlinedButton(
                            onClick = openGallery,
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Ganti", fontSize = 11.sp, color = TextInk)
                        }
                        Button(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text("Ekspor", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Canvas / Home Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap == null) {
                    HomeEmptyHero(onPickGallery = openGallery)
                } else {
                    if (engine == RenderEngine.GPU_GL) {
                        AndroidView(
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(2)
                                    setRenderer(glRenderer)
                                    renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                                    glSurfaceView = this
                                    geomPreview?.let { glRenderer.setBitmap(it) }
                                    requestRender()
                                }
                            },
                            update = { view ->
                                glSurfaceView = view
                                glRenderer.editState = editState
                                glRenderer.bypass = showOriginal
                                view.requestRender()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val displayBitmap = if (showOriginal) geomPreview else (cpuRenderedPreview ?: geomPreview)
                        if (displayBitmap != null) {
                            Image(
                                bitmap = displayBitmap.asImageBitmap(),
                                contentDescription = "Pratinjau foto",
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    // Before / After badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgCanvas.copy(alpha = 0.80f))
                            .border(1.dp, BorderLine, RoundedCornerShape(8.dp))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        showOriginal = true
                                        tryAwaitRelease()
                                        showOriginal = false
                                    }
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (showOriginal) "Asli" else "Tahan: Asli",
                            fontSize = 11.sp,
                            color = if (showOriginal) AccentCrimson else TextInk,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (fullBitmap != null) {
                Spacer(modifier = Modifier.height(10.dp))

                // Editor Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Icon Tab Bar + Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditorTab.values().forEach { tab ->
                                val selected = tab == activeTab
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) AccentCrimsonSoft else BgChip)
                                        .border(
                                            1.dp,
                                            if (selected) AccentCrimson else BorderLine,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    TabVectorIcon(
                                        tab = tab,
                                        tint = if (selected) Color.White else TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color.White else TextMuted
                                    )
                                }
                            }
                        }

                        if (!editState.isDefault()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset",
                                fontSize = 11.sp,
                                color = AccentCrimson,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable { editState = EditState() }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (activeTab) {
                        EditorTab.BASIC -> {
                            val currentVal = editState.getBasic(activeBasic).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(activeBasic.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text(if (currentVal > 0) "+$currentVal" else "$currentVal", fontSize = 12.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.getBasic(activeBasic),
                                onValueChange = { editState = editState.updateBasic(activeBasic, it) },
                                valueRange = -100f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCrimson,
                                    activeTrackColor = AccentCrimson,
                                    inactiveTrackColor = BorderLine
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GradeParam.values().forEach { param ->
                                    val selected = param == activeBasic
                                    val modified = editState.getBasic(param).roundToInt() != 0
                                    FilterChip(
                                        selected = selected,
                                        onClick = { activeBasic = param },
                                        label = {
                                            Text(if (modified) "${param.label} •" else param.label, fontSize = 11.sp)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = BgChip,
                                            labelColor = TextMuted,
                                            selectedContainerColor = AccentCrimson.copy(alpha = 0.22f),
                                            selectedLabelColor = TextInk
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = BorderLine,
                                            selectedBorderColor = AccentCrimson
                                        )
                                    )
                                }
                            }
                        }

                        EditorTab.HSL -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HslColor.values().forEach { col ->
                                    val selected = col == activeHslColor
                                    val modified = editState.hsl[col]?.isModified() == true
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) BgChip else Color.Transparent)
                                            .clickable { activeHslColor = col }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(col.chipColor)
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) Color.White else BorderLine,
                                                    shape = CircleShape
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (modified) "${col.label}•" else col.label,
                                            fontSize = 10.sp,
                                            color = if (selected) TextInk else TextMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HslChannel.values().forEach { ch ->
                                    val active = ch == activeHslChannel
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) AccentCrimson.copy(alpha = 0.22f) else BgChip)
                                            .border(1.dp, if (active) AccentCrimson else BorderLine, RoundedCornerShape(8.dp))
                                            .clickable { activeHslChannel = ch }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(ch.label, fontSize = 11.sp, color = if (active) TextInk else TextMuted)
                                    }
                                }
                            }

                            val hslAdj = editState.hsl[activeHslColor] ?: HslAdjustment()
                            val valNow = when (activeHslChannel) {
                                HslChannel.HUE -> hslAdj.hue
                                HslChannel.SAT -> hslAdj.sat
                                HslChannel.LUM -> hslAdj.lum
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${activeHslColor.label} · ${activeHslChannel.label}", fontSize = 11.sp, color = TextInk)
                                Text(if (valNow.roundToInt() > 0) "+${valNow.roundToInt()}" else "${valNow.roundToInt()}", fontSize = 11.sp, color = TextMuted)
                            }
                            Slider(
                                value = valNow,
                                onValueChange = { editState = editState.updateHsl(activeHslColor, activeHslChannel, it) },
                                valueRange = -100f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = activeHslColor.chipColor,
                                    activeTrackColor = activeHslColor.chipColor,
                                    inactiveTrackColor = BorderLine
                                )
                            )
                        }

                        EditorTab.WHEEL -> {
                            val currentWheel = editState.getWheel(activeWheel)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ColorWheelPicker(
                                        adjustment = currentWheel,
                                        onChange = { editState = editState.updateWheel(activeWheel, it) }
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        WheelTarget.values().forEach { wt ->
                                            val selected = wt == activeWheel
                                            val mod = editState.getWheel(wt).isModified()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (selected) AccentCrimson.copy(alpha = 0.22f) else BgChip)
                                                    .border(1.dp, if (selected) AccentCrimson else BorderLine, RoundedCornerShape(8.dp))
                                                    .clickable { activeWheel = wt }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (mod) "${wt.label} •" else wt.label,
                                                    fontSize = 11.sp,
                                                    color = if (selected) TextInk else TextMuted,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val pct = (currentWheel.amount * 100).roundToInt()
                                            Text("Sat: $pct%", fontSize = 10.sp, color = TextMuted)
                                            if (currentWheel.isModified()) {
                                                Text(
                                                    text = "Nolkan",
                                                    fontSize = 10.sp,
                                                    color = AccentCrimson,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.clickable {
                                                        editState = editState.updateWheel(activeWheel, WheelAdjustment())
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Per-Wheel Luminance (ala Lightroom)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Luminance (${activeWheel.label})", fontSize = 11.sp, color = TextInk)
                                    val lVal = currentWheel.luminance.roundToInt()
                                    Text(if (lVal > 0) "+$lVal" else "$lVal", fontSize = 11.sp, color = TextMuted)
                                }
                                Slider(
                                    value = currentWheel.luminance,
                                    onValueChange = {
                                        editState = editState.updateWheel(activeWheel, currentWheel.copy(luminance = it))
                                    },
                                    valueRange = -100f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = TextInk,
                                        activeTrackColor = AccentCrimson,
                                        inactiveTrackColor = BorderLine
                                    ),
                                    modifier = Modifier.height(28.dp)
                                )

                                // Blending & Balance (ala Lightroom)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Blending", fontSize = 10.sp, color = TextMuted)
                                            Text("${editState.wheelBlending.roundToInt()}", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = editState.wheelBlending,
                                            onValueChange = { editState = editState.copy(wheelBlending = it) },
                                            valueRange = 0f..100f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = AccentCrimson,
                                                activeTrackColor = AccentCrimson,
                                                inactiveTrackColor = BorderLine
                                            ),
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Balance", fontSize = 10.sp, color = TextMuted)
                                            val bVal = editState.wheelBalance.roundToInt()
                                            Text(if (bVal > 0) "+$bVal" else "$bVal", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = editState.wheelBalance,
                                            onValueChange = { editState = editState.copy(wheelBalance = it) },
                                            valueRange = -100f..100f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = AccentCrimson,
                                                activeTrackColor = AccentCrimson,
                                                inactiveTrackColor = BorderLine
                                            ),
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                }
                            }
                        }

                        EditorTab.DETAIL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Sharpen (Ketajaman)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text("${editState.sharpen.roundToInt()}", fontSize = 12.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.sharpen,
                                onValueChange = { editState = editState.copy(sharpen = it) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCrimson,
                                    activeTrackColor = AccentCrimson,
                                    inactiveTrackColor = BorderLine
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Clarity (Detail Lokal)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                val cVal = editState.clarity.roundToInt()
                                Text(if (cVal > 0) "+$cVal" else "$cVal", fontSize = 12.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.clarity,
                                onValueChange = { editState = editState.copy(clarity = it) },
                                valueRange = -100f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCrimson,
                                    activeTrackColor = AccentCrimson,
                                    inactiveTrackColor = BorderLine
                                )
                            )
                        }

                        EditorTab.CROP -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AspectPreset.values().forEach { preset ->
                                    val selected = preset == editState.aspectPreset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) AccentCrimson.copy(alpha = 0.22f) else BgChip)
                                            .border(1.dp, if (selected) AccentCrimson else BorderLine, RoundedCornerShape(8.dp))
                                            .clickable { editState = editState.copy(aspectPreset = preset) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            fontSize = 11.sp,
                                            color = if (selected) TextInk else TextMuted,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            if (editState.aspectPreset == AspectPreset.CUSTOM) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = editState.customW,
                                        onValueChange = { v -> editState = editState.copy(customW = v.filter { it.isDigit() || it == '.' }) },
                                        label = { Text("Lebar", fontSize = 10.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(":", fontSize = 16.sp, color = TextInk, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = editState.customH,
                                        onValueChange = { v -> editState = editState.copy(customH = v.filter { it.isDigit() || it == '.' }) },
                                        label = { Text("Tinggi", fontSize = 10.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { editState = editState.copy(baseRotationDeg = (editState.baseRotationDeg + 90) % 360) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Putar 90°", fontSize = 11.sp, color = TextInk)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextRot = if (fullBitmap != null && fullBitmap!!.width > fullBitmap!!.height) 90 else 0
                                        editState = editState.copy(baseRotationDeg = nextRot, fineRotationDeg = 0f)
                                        bannerState = ExportBannerState(
                                            title = "Auto Rotasi",
                                            detail = if (detectedExifRot != 0) "EXIF ${detectedExifRot}° + orientasi dirapikan" else "Disesuaikan ke orientasi tegak"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Auto Rotasi", fontSize = 11.sp, color = TextInk)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Putar Halus (Straighten)", fontSize = 11.sp, color = TextInk)
                                Text(String.format(Locale.US, "%.1f°", editState.fineRotationDeg), fontSize = 11.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.fineRotationDeg,
                                onValueChange = { editState = editState.copy(fineRotationDeg = it) },
                                valueRange = -45f..45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCrimson,
                                    activeTrackColor = AccentCrimson,
                                    inactiveTrackColor = BorderLine
                                )
                            )
                        }

                        EditorTab.AI -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip)
                                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("AI Bokeh (Depth Blur)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                        Text("Segmentasi subjek otomatis + aperture f/1.4–f/5.6", fontSize = 10.sp, color = TextMuted)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AccentAmber.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("v0.6", fontSize = 10.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip)
                                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("AI Erase (Hapus Objek)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                        Text("Kuas penanda objek + inpainting latar belakang", fontSize = 10.sp, color = TextMuted)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AccentAmber.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("v0.7", fontSize = 10.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom In-App Notification Banner
        AnimatedVisibility(
            visible = bannerState != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            bannerState?.let { banner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgSurface)
                        .border(
                            1.dp,
                            if (banner.isError) AccentCrimson else AccentGreen,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { bannerState = null }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (banner.isError) AccentCrimson else AccentGreen)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(banner.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                        Text(banner.detail, fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }

        // Export Settings Dialog
        if (showExportDialog && fullBitmap != null) {
            val currentBitmap = fullBitmap!!
            Dialog(onDismissRequest = { showExportDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text("Ekspor Foto", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Sumber: ${currentBitmap.width} × ${currentBitmap.height} px", fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Format file", fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.values().forEach { fmt ->
                            val active = fmt == selectedFormat
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AccentCrimson.copy(alpha = 0.22f) else BgChip)
                                    .border(1.dp, if (active) AccentCrimson else BorderLine, RoundedCornerShape(10.dp))
                                    .clickable { selectedFormat = fmt }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fmt.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) TextInk else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Kualitas kompresi", fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(80, 90, 100).forEach { q ->
                            val active = q == selectedQuality
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AccentCrimson.copy(alpha = 0.22f) else BgChip)
                                    .border(1.dp, if (active) AccentCrimson else BorderLine, RoundedCornerShape(10.dp))
                                    .clickable { selectedQuality = q }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$q%",
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) TextInk else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Lokasi: Pictures/ZXGrade", fontSize = 11.sp, color = TextMuted)

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showExportDialog = false },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batal", fontSize = 13.sp, color = TextInk)
                        }
                        Button(
                            onClick = {
                                showExportDialog = false
                                isExporting = true
                                scope.launch {
                                    exportStage = "Memotong rasio & merotasi..."
                                    delay(140)
                                    exportStage = "Menerapkan grading, HSL, wheel, blending & detail..."
                                    val result = withContext(Dispatchers.Default) {
                                        renderAndSaveImage(context, currentBitmap, editState, selectedFormat, selectedQuality)
                                    }
                                    exportStage = "Menyimpan ke galeri..."
                                    delay(140)
                                    isExporting = false
                                    bannerState = if (result.success) {
                                        ExportBannerState(
                                            title = "Ekspor selesai · ${selectedFormat.label} $selectedQuality%",
                                            detail = "${result.fileName} (${result.outW}×${result.outH}, ${result.sizeText})"
                                        )
                                    } else {
                                        ExportBannerState("Ekspor gagal", result.error, isError = true)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simpan", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Processing Overlay Dialog
        if (isExporting) {
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = AccentCrimson,
                        trackColor = BorderLine,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Memproses ekspor...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(exportStage, fontSize = 12.sp, color = TextMuted)
                }
            }
        }
    }
}
