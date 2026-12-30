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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.util.Locale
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

private val BgCanvas = Color(0xFF121214)
private val BgSurface = Color(0xFF18181B)
private val BgChip = Color(0xFF232328)
private val BorderLine = Color(0xFF2B2B30)
private val TextInk = Color(0xFFEDEDEF)
private val TextMuted = Color(0xFFA1A1AA)
private val AccentCrimson = Color(0xFF9E1C28)
private val AccentGreen = Color(0xFF2F855A)

private enum class EditorTab(val label: String) {
    BASIC("Dasar"),
    HSL("HSL"),
    WHEEL("Wheel"),
    DETAIL("Detail"),
    CROP("Rasio & Putar")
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
    val hue: Float = 0f,        // 0..360
    val amount: Float = 0f      // 0..1
) {
    fun isModified(): Boolean = amount > 0.01f
}

private data class ExportBannerState(
    val title: String,
    val detail: String,
    val isError: Boolean = false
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
    val aspectPreset: AspectPreset = AspectPreset.ORIGINAL,
    val customW: String = "4",
    val customH: String = "5",
    val baseRotationDeg: Int = 0, // 0, 90, 180, 270
    val fineRotationDeg: Float = 0f // -45..45
) {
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

    fun hasBasicOrColorChanges(): Boolean {
        return exposure != 0f || contrast != 0f || highlights != 0f ||
            shadows != 0f || saturation != 0f || warmth != 0f ||
            sharpen != 0f || clarity != 0f ||
            hsl.values.any { it.isModified() } ||
            shadowWheel.isModified() || midtoneWheel.isModified() || highlightWheel.isModified()
    }

    fun isDefault(): Boolean {
        return !hasBasicOrColorChanges() &&
            aspectPreset == AspectPreset.ORIGINAL &&
            baseRotationDeg == 0 && fineRotationDeg == 0f
    }
}

private fun buildAndroidColorMatrix(state: EditState): AndroidColorMatrix {
    val combined = AndroidColorMatrix()

    // 1. Exposure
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

    // 2. Contrast + Shadows + Highlights + Clarity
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

    // 3. Saturation
    val satMatrix = AndroidColorMatrix()
    satMatrix.setSaturation((1f + state.saturation / 100f).coerceIn(0f, 2f))
    combined.postConcat(satMatrix)

    // 4. Warmth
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

private fun wheelToRgbDelta(wheel: WheelAdjustment, strength: Float): FloatArray {
    if (!wheel.isModified()) return floatArrayOf(0f, 0f, 0f)
    val color = AndroidColor.HSVToColor(floatArrayOf(wheel.hue, 1f, 1f))
    val r = AndroidColor.red(color) / 255f - 0.5f
    val g = AndroidColor.green(color) / 255f - 0.5f
    val b = AndroidColor.blue(color) / 255f - 0.5f
    val scale = wheel.amount * strength
    return floatArrayOf(r * scale, g * scale, b * scale)
}

private fun applyGeometry(source: Bitmap, state: EditState): Bitmap {
    val totalAngle = (state.baseRotationDeg + state.fineRotationDeg)
    val rotated = if (abs(totalAngle) > 0.05f) {
        val m = Matrix().apply { postRotate(totalAngle) }
        val rBmp = Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
        rBmp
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
    // 1. Apply geometry (rotation + crop ratio)
    val geomBmp = applyGeometry(source, state)
    val w = geomBmp.width
    val h = geomBmp.height

    // 2. Apply ColorMatrix (Basic Grading)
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

    // 3. Apply HSL & Color Wheels per pixel
    if (needHsl || needWheel) {
        val shDelta = wheelToRgbDelta(state.shadowWheel, 70f)
        val mdDelta = wheelToRgbDelta(state.midtoneWheel, 55f)
        val hlDelta = wheelToRgbDelta(state.highlightWheel, 70f)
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
                val wShadow = (1f - lum).pow(1.6f)
                val wHighlight = lum.pow(1.6f)
                val wMid = (1f - abs(lum - 0.5f) * 2f).coerceIn(0f, 1f)

                val nr = (r + shDelta[0] * wShadow + mdDelta[0] * wMid + hlDelta[0] * wHighlight)
                val ng = (g + shDelta[1] * wShadow + mdDelta[1] * wMid + hlDelta[1] * wHighlight)
                val nb = (b + shDelta[2] * wShadow + mdDelta[2] * wMid + hlDelta[2] * wHighlight)

                r = nr.roundToInt().coerceIn(0, 255)
                g = ng.roundToInt().coerceIn(0, 255)
                b = nb.roundToInt().coerceIn(0, 255)
            }

            pixels[i] = a or (r shl 16) or (g shl 8) or b
        }
    }

    // 4. Apply Sharpen (simple unsharp 3x3 kernel)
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

        if (rotationDeg == 0) {
            raw to 0
        } else {
            val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
            val fixed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            if (fixed !== raw) raw.recycle()
            fixed to rotationDeg
        }
    } catch (_: Exception) {
        null to 0
    }
}

private fun makePreviewBitmap(source: Bitmap, maxDim: Int = 960): Bitmap {
    val maxSide = max(source.width, source.height)
    if (maxSide <= maxDim) return source
    val scale = maxDim.toFloat() / maxSide.toFloat()
    val nw = (source.width * scale).roundToInt().coerceAtLeast(1)
    val nh = (source.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, nw, nh, true)
}

private fun formatFileSize(bytes: Int): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f KB", kb)
    }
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
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: return SaveResult(false, error = "Tidak dapat menulis stream file")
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
            FileOutputStream(file).use { out ->
                out.write(bytes)
            }
        }

        SaveResult(
            success = true,
            fileName = fileName,
            sizeText = formatFileSize(bytes.size),
            outW = outW,
            outH = outH
        )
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
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }

    Box(
        modifier = modifier
            .size(118.dp)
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
                    onChange(WheelAdjustment(hue = angle, amount = (dist / radius).coerceIn(0f, 1f)))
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
                    onChange(WheelAdjustment(hue = angle, amount = (dist / radius).coerceIn(0f, 1f)))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.sweepGradient(wheelColors, center),
                radius = radius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2B2B30), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = BorderLine,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Crosshair
            drawLine(
                color = Color.White.copy(alpha = 0.2f),
                start = Offset(center.x - radius, center.y),
                end = Offset(center.x + radius, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.2f),
                start = Offset(center.x, center.y - radius),
                end = Offset(center.x, center.y + radius),
                strokeWidth = 1.dp.toPx()
            )

            // Indicator dot
            val rad = adjustment.hue * (PI / 180.0)
            val px = center.x + (cos(rad) * adjustment.amount * radius).toFloat()
            val py = center.y + (sin(rad) * adjustment.amount * radius).toFloat()
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = AccentCrimson,
                radius = 3.5.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

@Composable
fun ZxGradeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var renderedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var detectedExifRot by remember { mutableStateOf(0) }

    var editState by remember { mutableStateOf(EditState()) }
    var activeTab by remember { mutableStateOf(EditorTab.BASIC) }
    var activeBasic by remember { mutableStateOf(GradeParam.EXPOSURE) }
    var activeHslColor by remember { mutableStateOf(HslColor.RED) }
    var activeHslChannel by remember { mutableStateOf(HslChannel.HUE) }
    var activeWheel by remember { mutableStateOf(WheelTarget.MIDTONES) }
    var showOriginal by remember { mutableStateOf(false) }

    // Export UI states
    var showExportDialog by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPG) }
    var selectedQuality by remember { mutableStateOf(90) }
    var isExporting by remember { mutableStateOf(false) }
    var exportStage by remember { mutableStateOf("") }
    var bannerState by remember { mutableStateOf<ExportBannerState?>(null) }

    LaunchedEffect(bannerState) {
        if (bannerState != null) {
            delay(3800)
            bannerState = null
        }
    }

    // Re-render preview asynchronously whenever editState changes
    LaunchedEffect(previewSource, editState) {
        val src = previewSource ?: return@LaunchedEffect
        val out = withContext(Dispatchers.Default) {
            applyFullPipeline(src, editState)
        }
        renderedPreview = out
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
                    fullBitmap = loaded
                    previewSource = makePreviewBitmap(loaded, 960)
                    renderedPreview = previewSource
                    detectedExifRot = exifDeg
                    editState = EditState()
                    showOriginal = false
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
        picker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ZX", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextInk)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Grade", fontSize = 18.sp, color = TextMuted)
                }

                if (fullBitmap != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = openGallery,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Ganti", fontSize = 12.sp, color = TextInk)
                        }
                        Button(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Ekspor", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Canvas Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val displayBitmap = if (showOriginal) previewSource else (renderedPreview ?: previewSource)
                if (fullBitmap == null || displayBitmap == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Belum ada foto",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextInk
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pilih foto dari galeri buat edit warna, HSL, wheel, rasio & rotasi.",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = openGallery,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                        ) {
                            Text("Pilih foto dari galeri", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    Image(
                        bitmap = displayBitmap.asImageBitmap(),
                        contentDescription = "Pratinjau foto",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentScale = ContentScale.Fit
                    )

                    // Badge Before/After
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgCanvas.copy(alpha = 0.78f))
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

            Spacer(modifier = Modifier.height(10.dp))

            if (fullBitmap == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("v0.4 · HSL, Wheel, Detail & Crop", fontSize = 12.sp, color = TextMuted)
                    Text("Menunggu foto", fontSize = 11.sp, color = TextInk)
                }
            } else {
                // Control Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Tab bar + Reset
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
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) AccentCrimson else BgChip)
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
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
                            // Color dots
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

                            // Channel selector (Hue / Sat / Lum)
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ColorWheelPicker(
                                    adjustment = editState.getWheel(activeWheel),
                                    onChange = { editState = editState.updateWheel(activeWheel, it) }
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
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
                                        val pct = (editState.getWheel(activeWheel).amount * 100).roundToInt()
                                        Text("Intensitas: $pct%", fontSize = 11.sp, color = TextMuted)
                                        if (pct > 0) {
                                            Text(
                                                text = "Nolkan",
                                                fontSize = 11.sp,
                                                color = AccentCrimson,
                                                modifier = Modifier.clickable {
                                                    editState = editState.updateWheel(activeWheel, WheelAdjustment())
                                                }
                                            )
                                        }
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
                            // Aspect ratio presets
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

                            // Rotation buttons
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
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
                            .clip(RoundedCornerShape(5.dp))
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
                    Text(
                        text = "Sumber: ${currentBitmap.width} × ${currentBitmap.height} px",
                        fontSize = 12.sp,
                        color = TextMuted
                    )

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
                                    delay(160)
                                    exportStage = "Menerapkan grading, HSL, wheel & detail..."
                                    val result = withContext(Dispatchers.Default) {
                                        renderAndSaveImage(
                                            context = context,
                                            source = currentBitmap,
                                            state = editState,
                                            format = selectedFormat,
                                            quality = selectedQuality
                                        )
                                    }
                                    exportStage = "Menyimpan ke galeri..."
                                    delay(150)
                                    isExporting = false
                                    bannerState = if (result.success) {
                                        ExportBannerState(
                                            title = "Ekspor selesai · ${selectedFormat.label} $selectedQuality%",
                                            detail = "${result.fileName} (${result.outW}×${result.outH}, ${result.sizeText})"
                                        )
                                    } else {
                                        ExportBannerState(
                                            title = "Ekspor gagal",
                                            detail = result.error,
                                            isError = true
                                        )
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
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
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
