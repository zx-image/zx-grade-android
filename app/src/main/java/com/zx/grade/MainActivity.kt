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
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.DngCreator
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.RggbChannelVector
import android.media.ImageReader
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.util.Range
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.core.content.ContextCompat
import android.util.Base64
import android.content.ClipData
import android.content.ClipboardManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF as AndroidRectF
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import androidx.compose.ui.window.DialogProperties
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.text.SimpleDateFormat
import java.util.Date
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

private val BgCanvas = Color(0xFF0A0A0C)
private val BgSurface = Color(0xFF131317)
private val BgChip = Color(0xFF1C1C22)
private val BorderLine = Color(0xFF26262E)
private val BorderActive = Color(0xFF4A4A56)
private val TextInk = Color(0xFFF0F0F3)
private val TextMuted = Color(0xFF8E8E9B)
private val AccentCrimson = Color(0xFFDCDCE2)
private val AccentCrimsonSoft = Color(0xFF272730)
private val AccentGreen = Color(0xFF7C8A82)

private enum class EditorTab(val label: String) {
    BASIC("Dasar"),
    HSL("HSL"),
    WHEEL("Wheel"),
    DETAIL("Detail"),
    CROP("Rasio"),
    MASK("Mask"),
    PRESET("Preset"),
    AI("AI")
}

private enum class AiTool(val label: String) {
    BOKEH("Bokeh"),
    ERASE("Hapus Objek")
}

private enum class BokehMode(val label: String) {
    SUBJECT("AI Bokeh"),
    RADIAL("Bokeh Lingkar")
}

private enum class MaskTarget(val label: String) {
    SUBJECT("Subjek"),
    BACKGROUND("Latar")
}

private data class MaskLayerEdit(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f
) {
    fun isModified(): Boolean =
        kotlin.math.abs(exposure) > 0.01f ||
            kotlin.math.abs(contrast) > 0.01f ||
            kotlin.math.abs(saturation) > 0.01f ||
            kotlin.math.abs(warmth) > 0.01f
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

private enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPG("JPG", "jpg", "image/jpeg"),
    JPEG("JPEG", "jpeg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

private data class HslAdjustment(
    val hue: Float = 0f,
    val sat: Float = 0f,
    val lum: Float = 0f
) {
    fun isModified(): Boolean = hue != 0f || sat != 0f || lum != 0f
}

private data class WheelAdjustment(
    val hue: Float = 0f,
    val amount: Float = 0f,
    val luminance: Float = 0f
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

private data class VaultPhoto(
    val id: String,
    val imageFile: File,
    val thumbFile: File,
    val metaFile: File,
    val maskFile: File,
    val createdAt: Long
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
    val wheelBlending: Float = 50f,
    val wheelBalance: Float = 0f,
    val aspectPreset: AspectPreset = AspectPreset.ORIGINAL,
    val customW: String = "4",
    val customH: String = "5",
    val baseRotationDeg: Int = 0,
    val fineRotationDeg: Float = 0f,
    val bokehStrength: Float = 0f,  // 0..100
    val bokehRadius: Float = 32f,   // 10..80 (%)
    val bokehFeather: Float = 35f,  // 5..80 (%)
    val bokehX: Float = 0.5f,       // 0..1
    val bokehY: Float = 0.45f,      // 0..1
    val bokehMode: BokehMode = BokehMode.SUBJECT,
    val maskTarget: MaskTarget = MaskTarget.SUBJECT,
    val subjectMaskEdit: MaskLayerEdit = MaskLayerEdit(),
    val backgroundMaskEdit: MaskLayerEdit = MaskLayerEdit()
) {
    fun activeMaskEdit(): MaskLayerEdit =
        if (maskTarget == MaskTarget.SUBJECT) subjectMaskEdit else backgroundMaskEdit

    fun updateActiveMaskEdit(block: (MaskLayerEdit) -> MaskLayerEdit): EditState =
        if (maskTarget == MaskTarget.SUBJECT) {
            copy(subjectMaskEdit = block(subjectMaskEdit))
        } else {
            copy(backgroundMaskEdit = block(backgroundMaskEdit))
        }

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
            if (w != null && h != null && w > 0f && h > 0f) (w / h).coerceIn(0.2f, 5f) else null
        } else {
            aspectPreset.ratio
        }
    }

    fun isDefault(): Boolean {
        return exposure == 0f && contrast == 0f && highlights == 0f &&
            shadows == 0f && saturation == 0f && warmth == 0f &&
            sharpen == 0f && clarity == 0f &&
            hsl.values.none { it.isModified() } &&
            !shadowWheel.isModified() && !midtoneWheel.isModified() && !highlightWheel.isModified() &&
            wheelBlending == 50f && wheelBalance == 0f &&
            aspectPreset == AspectPreset.ORIGINAL &&
            baseRotationDeg == 0 && fineRotationDeg == 0f &&
            bokehStrength == 0f
    }

    fun toJson(): String {
        val o = JSONObject()
        o.put("exposure", exposure.toDouble())
        o.put("contrast", contrast.toDouble())
        o.put("highlights", highlights.toDouble())
        o.put("shadows", shadows.toDouble())
        o.put("saturation", saturation.toDouble())
        o.put("warmth", warmth.toDouble())
        o.put("sharpen", sharpen.toDouble())
        o.put("clarity", clarity.toDouble())
        o.put("wheelBlending", wheelBlending.toDouble())
        o.put("wheelBalance", wheelBalance.toDouble())
        o.put("aspectPreset", aspectPreset.name)
        o.put("customW", customW)
        o.put("customH", customH)
        o.put("baseRotationDeg", baseRotationDeg)
        o.put("fineRotationDeg", fineRotationDeg.toDouble())
        o.put("bokehStrength", bokehStrength.toDouble())
        o.put("bokehRadius", bokehRadius.toDouble())
        o.put("bokehFeather", bokehFeather.toDouble())
        o.put("bokehX", bokehX.toDouble())
        o.put("bokehY", bokehY.toDouble())
        o.put("bokehMode", bokehMode.name)
        o.put("maskTarget", maskTarget.name)
        o.put("subjExp", subjectMaskEdit.exposure.toDouble())
        o.put("subjCon", subjectMaskEdit.contrast.toDouble())
        o.put("subjSat", subjectMaskEdit.saturation.toDouble())
        o.put("subjWarm", subjectMaskEdit.warmth.toDouble())
        o.put("bgExp", backgroundMaskEdit.exposure.toDouble())
        o.put("bgCon", backgroundMaskEdit.contrast.toDouble())
        o.put("bgSat", backgroundMaskEdit.saturation.toDouble())
        o.put("bgWarm", backgroundMaskEdit.warmth.toDouble())

        val hslObj = JSONObject()
        HslColor.values().forEach { c ->
            val a = hsl[c] ?: HslAdjustment()
            if (a.isModified()) {
                val co = JSONObject()
                co.put("h", a.hue.toDouble())
                co.put("s", a.sat.toDouble())
                co.put("l", a.lum.toDouble())
                hslObj.put(c.name, co)
            }
        }
        o.put("hsl", hslObj)

        fun wheelJson(w: WheelAdjustment) = JSONObject().apply {
            put("h", w.hue.toDouble())
            put("a", w.amount.toDouble())
            put("l", w.luminance.toDouble())
        }
        o.put("wSh", wheelJson(shadowWheel))
        o.put("wMd", wheelJson(midtoneWheel))
        o.put("wHl", wheelJson(highlightWheel))
        return o.toString()
    }

    companion object {
        fun fromJson(raw: String): EditState {
            return try {
                val o = JSONObject(raw)
                val hslMap = HslColor.values().associateWith { HslAdjustment() }.toMutableMap()
                val hslObj = o.optJSONObject("hsl")
                if (hslObj != null) {
                    HslColor.values().forEach { c ->
                        val co = hslObj.optJSONObject(c.name)
                        if (co != null) {
                            hslMap[c] = HslAdjustment(
                                hue = co.optDouble("h", 0.0).toFloat(),
                                sat = co.optDouble("s", 0.0).toFloat(),
                                lum = co.optDouble("l", 0.0).toFloat()
                            )
                        }
                    }
                }
                fun readWheel(key: String): WheelAdjustment {
                    val wo = o.optJSONObject(key) ?: return WheelAdjustment()
                    return WheelAdjustment(
                        hue = wo.optDouble("h", 0.0).toFloat(),
                        amount = wo.optDouble("a", 0.0).toFloat(),
                        luminance = wo.optDouble("l", 0.0).toFloat()
                    )
                }
                val presetName = o.optString("aspectPreset", AspectPreset.ORIGINAL.name)
                val preset = AspectPreset.values().firstOrNull { it.name == presetName } ?: AspectPreset.ORIGINAL
                EditState(
                    exposure = o.optDouble("exposure", 0.0).toFloat(),
                    contrast = o.optDouble("contrast", 0.0).toFloat(),
                    highlights = o.optDouble("highlights", 0.0).toFloat(),
                    shadows = o.optDouble("shadows", 0.0).toFloat(),
                    saturation = o.optDouble("saturation", 0.0).toFloat(),
                    warmth = o.optDouble("warmth", 0.0).toFloat(),
                    sharpen = o.optDouble("sharpen", 0.0).toFloat(),
                    clarity = o.optDouble("clarity", 0.0).toFloat(),
                    hsl = hslMap,
                    shadowWheel = readWheel("wSh"),
                    midtoneWheel = readWheel("wMd"),
                    highlightWheel = readWheel("wHl"),
                    wheelBlending = o.optDouble("wheelBlending", 50.0).toFloat(),
                    wheelBalance = o.optDouble("wheelBalance", 0.0).toFloat(),
                    aspectPreset = preset,
                    customW = o.optString("customW", "4"),
                    customH = o.optString("customH", "5"),
                    baseRotationDeg = o.optInt("baseRotationDeg", 0),
                    fineRotationDeg = o.optDouble("fineRotationDeg", 0.0).toFloat(),
                    bokehStrength = o.optDouble("bokehStrength", 0.0).toFloat(),
                    bokehRadius = o.optDouble("bokehRadius", 32.0).toFloat(),
                    bokehFeather = o.optDouble("bokehFeather", 35.0).toFloat(),
                    bokehX = o.optDouble("bokehX", 0.5).toFloat(),
                    bokehY = o.optDouble("bokehY", 0.45).toFloat(),
                    bokehMode = BokehMode.values().firstOrNull { it.name == o.optString("bokehMode", BokehMode.SUBJECT.name) } ?: BokehMode.SUBJECT,
                    maskTarget = MaskTarget.values().firstOrNull { it.name == o.optString("maskTarget", MaskTarget.SUBJECT.name) } ?: MaskTarget.SUBJECT,
                    subjectMaskEdit = MaskLayerEdit(
                        exposure = o.optDouble("subjExp", 0.0).toFloat(),
                        contrast = o.optDouble("subjCon", 0.0).toFloat(),
                        saturation = o.optDouble("subjSat", 0.0).toFloat(),
                        warmth = o.optDouble("subjWarm", 0.0).toFloat()
                    ),
                    backgroundMaskEdit = MaskLayerEdit(
                        exposure = o.optDouble("bgExp", 0.0).toFloat(),
                        contrast = o.optDouble("bgCon", 0.0).toFloat(),
                        saturation = o.optDouble("bgSat", 0.0).toFloat(),
                        warmth = o.optDouble("bgWarm", 0.0).toFloat()
                    )
                )
            } catch (_: Exception) {
                EditState()
            }
        }
    }
}

// =========================================================================
// PRIVATE IN-APP VAULT STORAGE (NOT IN GALLERY)
// =========================================================================

private fun getVaultDir(context: Context): File {
    val dir = File(context.filesDir, "vault")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun listVaultPhotos(context: Context): List<VaultPhoto> {
    val dir = getVaultDir(context)
    return dir.listFiles()
        ?.filter { it.isFile && it.name.endsWith(".jpg") && !it.name.endsWith("_thumb.jpg") }
        ?.map { file ->
            val id = file.name.removeSuffix(".jpg")
            VaultPhoto(
                id = id,
                imageFile = file,
                thumbFile = File(dir, "${id}_thumb.jpg"),
                metaFile = File(dir, "${id}.json"),
                maskFile = File(dir, "${id}_mask.png"),
                createdAt = file.lastModified()
            )
        }
        ?.sortedByDescending { it.createdAt }
        ?: emptyList()
}

private fun savePhotoToVault(
    context: Context,
    id: String,
    bitmap: Bitmap,
    editState: EditState,
    subjectMask: Bitmap? = null
): VaultPhoto {
    val dir = getVaultDir(context)
    val imageFile = File(dir, "${id}.jpg")
    val thumbFile = File(dir, "${id}_thumb.jpg")
    val metaFile = File(dir, "${id}.json")
    val maskFile = File(dir, "${id}_mask.png")

    FileOutputStream(imageFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
    }
    val thumb = makePreviewBitmap(bitmap, 420)
    FileOutputStream(thumbFile).use { out ->
        thumb.compress(Bitmap.CompressFormat.JPEG, 82, out)
    }
    if (thumb !== bitmap) thumb.recycle()
    metaFile.writeText(editState.toJson())
    if (subjectMask != null && !subjectMask.isRecycled) {
        FileOutputStream(maskFile).use { out ->
            subjectMask.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    return VaultPhoto(id, imageFile, thumbFile, metaFile, maskFile, System.currentTimeMillis())
}

private fun updateVaultMeta(photo: VaultPhoto, state: EditState, subjectMask: Bitmap? = null) {
    photo.metaFile.writeText(state.toJson())
    if (subjectMask != null && !subjectMask.isRecycled) {
        FileOutputStream(photo.maskFile).use { out ->
            subjectMask.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}

private fun deleteVaultPhoto(photo: VaultPhoto) {
    photo.imageFile.delete()
    photo.thumbFile.delete()
    photo.metaFile.delete()
    photo.maskFile.delete()
}

private enum class VaultFilter(val label: String) {
    ALL("Semua"),
    EDITED("Diedit"),
    RAW("Asli")
}

private fun isVaultPhotoEdited(photo: VaultPhoto): Boolean {
    return try {
        if (!photo.metaFile.exists()) return false
        !EditState.fromJson(photo.metaFile.readText()).isDefault()
    } catch (_: Exception) { false }
}

private fun vaultTotalSizeText(photos: List<VaultPhoto>): String {
    var total = 0L
    for (p in photos) {
        if (p.imageFile.exists()) total += p.imageFile.length()
        if (p.maskFile.exists()) total += p.maskFile.length()
    }
    val kb = total / 1024.0
    return if (kb >= 1024.0) String.format(Locale.US, "%.1f MB", kb / 1024.0)
    else String.format(Locale.US, "%.0f KB", kb)
}

private data class ZxPreset(
    val id: String,
    val name: String,
    val stateJson: String,
    val file: File,
    val createdAt: Long
)

private fun getPresetsDir(context: Context): File {
    val dir = File(context.filesDir, "presets")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun listPresets(context: Context): List<ZxPreset> {
    return getPresetsDir(context).listFiles()
        ?.filter { it.isFile && it.name.endsWith(".json") }
        ?.mapNotNull { f ->
            try {
                val o = JSONObject(f.readText())
                ZxPreset(
                    id = f.name.removeSuffix(".json"),
                    name = o.optString("name", "Preset"),
                    stateJson = o.optString("state", "{}"),
                    file = f,
                    createdAt = o.optLong("createdAt", f.lastModified())
                )
            } catch (_: Exception) { null }
        }
        ?.sortedByDescending { it.createdAt }
        ?: emptyList()
}

private fun savePreset(context: Context, name: String, state: EditState, idOverride: String? = null): ZxPreset {
    val id = idOverride ?: "p_${System.currentTimeMillis()}"
    val file = File(getPresetsDir(context), "$id.json")
    val cleanName = name.trim().ifEmpty { "Preset Baru" }.take(32)
    val now = System.currentTimeMillis()
    val payload = JSONObject().apply {
        put("format", "ZXGradePreset")
        put("version", 1)
        put("name", cleanName)
        put("createdAt", now)
        put("state", state.toJson())
    }
    file.writeText(payload.toString())
    return ZxPreset(id, cleanName, state.toJson(), file, now)
}

private fun deletePreset(preset: ZxPreset) {
    preset.file.delete()
}

private fun encodePresetPayload(preset: ZxPreset): String {
    val compact = JSONObject().apply {
        put("n", preset.name)
        put("s", JSONObject(preset.stateJson))
    }.toString()
    val b64 = Base64.encodeToString(compact.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
    return "ZXG1:$b64"
}

private fun decodePresetPayload(raw: String): Pair<String, EditState>? {
    return try {
        val text = raw.trim()
        if (text.startsWith("ZXG1:")) {
            val decoded = String(Base64.decode(text.removePrefix("ZXG1:"), Base64.URL_SAFE), Charsets.UTF_8)
            val o = JSONObject(decoded)
            val name = o.optString("n", "Preset QR").ifBlank { "Preset QR" }
            val stateStr = o.optJSONObject("s")?.toString() ?: return null
            name to EditState.fromJson(stateStr)
        } else {
            val o = JSONObject(text)
            val name = o.optString("name", o.optString("n", "Preset Impor")).ifBlank { "Preset Impor" }
            val stateStr = when {
                o.has("state") -> o.optString("state", "{}")
                o.has("s") -> o.optJSONObject("s")?.toString() ?: "{}"
                else -> text
            }
            name to EditState.fromJson(stateStr)
        }
    } catch (_: Exception) {
        null
    }
}

private fun generateQrBitmap(
    content: String,
    sizePx: Int = 560,
    presetName: String = "",
    brandLogo: Bitmap? = null
): Bitmap? {
    return try {
        val hintsH = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 2
        )
        val hintsM = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        var usedHighEcc = true
        val matrix = try {
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hintsH)
        } catch (_: Exception) {
            usedHighEcc = false
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hintsM)
        }

        val w = matrix.width
        val h = matrix.height
        val qrPixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                qrPixels[row + x] = if (matrix.get(x, y)) AndroidColor.rgb(18, 18, 20) else AndroidColor.WHITE
            }
        }
        val qrOnly = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(qrPixels, 0, w, 0, 0, w, h)
        }

        // Compose branded white card with quiet zone + subtle center ZX logo + footer
        val pad = 42
        val headerH = 20
        val footerH = 112
        val cardW = w + pad * 2
        val cardH = h + pad + headerH + footerH
        val card = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(card)
        c.drawColor(AndroidColor.WHITE)

        val qrTop = pad
        c.drawBitmap(qrOnly, pad.toFloat(), qrTop.toFloat(), null)
        qrOnly.recycle()

        // Center ZX logo badge (only when High ECC succeeded so QR stays super reliable!)
        if (usedHighEcc) {
            val badgeSize = (w * 0.16f).coerceIn(56f, 96f)
            val cx = cardW / 2f
            val cy = qrTop + h / 2f
            val half = badgeSize / 2f
            val whitePad = 8f

            val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
            c.drawRoundRect(
                AndroidRectF(cx - half - whitePad, cy - half - whitePad, cx + half + whitePad, cy + half + whitePad),
                16f, 16f, bgPaint
            )
            val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(18, 18, 20) }
            c.drawRoundRect(
                AndroidRectF(cx - half, cy - half, cx + half, cy + half),
                12f, 12f, darkPaint
            )
            if (brandLogo != null && !brandLogo.isRecycled) {
                val logoPad = badgeSize * 0.20f
                val lw = brandLogo.width.toFloat()
                val lh = brandLogo.height.toFloat()
                val sc = min((badgeSize - logoPad * 2f) / lw, (badgeSize - logoPad * 2f) / lh)
                val dw = lw * sc
                val dh = lh * sc
                c.drawBitmap(brandLogo, null, AndroidRectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f), null)
            } else {
                val zxPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.WHITE
                    textSize = badgeSize * 0.44f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = AndroidPaint.Align.CENTER
                }
                c.drawText("ZX", cx, cy + badgeSize * 0.14f, zxPaint)
            }
        }

        // Divider + brand footer
        val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(225, 225, 232)
            strokeWidth = 2f
        }
        val footerTop = qrTop + h + 18f
        c.drawLine(pad.toFloat(), footerTop, (cardW - pad).toFloat(), footerTop, linePaint)

        // Small crimson brand accent bar
        val accentPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(179, 30, 45)
        }
        c.drawRect(pad.toFloat(), footerTop + 26f, pad + 30f, footerTop + 32f, accentPaint)

        val brandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(18, 18, 20)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        c.drawText("ZX GRADE", pad + 42f, footerTop + 38f, brandPaint)

        val nameLabel = if (presetName.isNotBlank()) presetName.take(28) else "Preset"
        val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(110, 110, 122)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText(nameLabel, pad.toFloat(), footerTop + 74f, subPaint)

        val tagPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(140, 140, 152)
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = AndroidPaint.Align.RIGHT
        }
        c.drawText("PRESET QR", (cardW - pad).toFloat(), footerTop + 36f, tagPaint)

        card
    } catch (_: Exception) { null }
}

private fun decodeQrFromBitmap(bmp: Bitmap): String? {
    return try {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().decode(binary).text
    } catch (_: Exception) { null }
}

private fun saveQrToGallery(context: Context, qrBmp: Bitmap, presetName: String): Boolean {
    return try {
        val safeName = presetName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        val fileName = "ZXPreset_${safeName}_${System.currentTimeMillis()}.png"
        val buffer = ByteArrayOutputStream()
        qrBmp.compress(Bitmap.CompressFormat.PNG, 100, buffer)
        val bytes = buffer.toByteArray()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZXGrade/QR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ZXGrade/QR")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
        }
        true
    } catch (_: Exception) { false }
}

private fun savePresetFileToDownloads(context: Context, preset: ZxPreset): Boolean {
    return try {
        val safeName = preset.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        val fileName = "ZXPreset_${safeName}.zxg.json"
        val jsonContent = JSONObject().apply {
            put("format", "ZXGradePreset")
            put("version", 1)
            put("name", preset.name)
            put("createdAt", preset.createdAt)
            put("state", preset.stateJson)
        }.toString(2)
        val bytes = jsonContent.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Documents/ZXGrade")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
            values.clear(); values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "ZXGrade")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
        }
        true
    } catch (_: Exception) { false }
}

private fun formatShortDate(millis: Long): String {
    return SimpleDateFormat("dd MMM", Locale("id", "ID")).format(Date(millis))
}

// =========================================================================
// CUSTOM VECTOR ICONS
// =========================================================================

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
                drawLine(tint, Offset(w * 0.12f, h * 0.25f), Offset(w * 0.88f, h * 0.25f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.38f, h * 0.25f))
                drawLine(tint, Offset(w * 0.12f, h * 0.52f), Offset(w * 0.88f, h * 0.52f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.52f))
                drawLine(tint, Offset(w * 0.12f, h * 0.79f), Offset(w * 0.88f, h * 0.79f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.79f))
            }
            EditorTab.HSL -> {
                drawCircle(Color(0xFFE53935), radius = w * 0.22f, center = Offset(w * 0.50f, h * 0.31f))
                drawCircle(Color(0xFF43A047), radius = w * 0.22f, center = Offset(w * 0.31f, h * 0.67f))
                drawCircle(Color(0xFF1E88E5), radius = w * 0.22f, center = Offset(w * 0.69f, h * 0.67f))
            }
            EditorTab.WHEEL -> {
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
            EditorTab.MASK -> {
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.68f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = minOf(w, h) * 0.19f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = stroke
                )
            }
            EditorTab.PRESET -> {
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.14f)
                    lineTo(w * 0.76f, h * 0.14f)
                    lineTo(w * 0.76f, h * 0.86f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.24f, h * 0.86f)
                    close()
                }
                drawPath(path, color = tint, style = stroke)
            }
            EditorTab.AI -> {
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
// OPENGL ES 2.0 REAL-TIME GPU SHADER (INCLUDES BOKEH)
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
uniform sampler2D uMaskTexture;
uniform float uHasSubjectMask;
uniform float uBokehUseSubject;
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

uniform float uBokehStrength;
uniform float uBokehRadius;
uniform float uBokehFeather;
uniform vec2 uBokehCenter;
uniform vec4 uSubjMask; // exp, con, sat, warm
uniform vec4 uBgMask;   // exp, con, sat, warm
uniform float uMaskOverlay;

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

vec3 sampleBokeh(vec2 uv, float blurPx) {
    vec2 stepUv = uTexelSize * blurPx;
    vec3 sum = texture2D(uTexture, uv).rgb * 0.16;
    sum += texture2D(uTexture, uv + vec2(stepUv.x, 0.0)).rgb * 0.105;
    sum += texture2D(uTexture, uv - vec2(stepUv.x, 0.0)).rgb * 0.105;
    sum += texture2D(uTexture, uv + vec2(0.0, stepUv.y)).rgb * 0.105;
    sum += texture2D(uTexture, uv - vec2(0.0, stepUv.y)).rgb * 0.105;
    sum += texture2D(uTexture, uv + stepUv * vec2(0.707, 0.707)).rgb * 0.105;
    sum += texture2D(uTexture, uv + stepUv * vec2(-0.707, 0.707)).rgb * 0.105;
    sum += texture2D(uTexture, uv + stepUv * vec2(0.707, -0.707)).rgb * 0.105;
    sum += texture2D(uTexture, uv + stepUv * vec2(-0.707, -0.707)).rgb * 0.105;
    // Outer ring
    vec2 outer = stepUv * 2.1;
    vec3 ring = texture2D(uTexture, uv + vec2(outer.x, 0.0)).rgb;
    ring += texture2D(uTexture, uv - vec2(outer.x, 0.0)).rgb;
    ring += texture2D(uTexture, uv + vec2(0.0, outer.y)).rgb;
    ring += texture2D(uTexture, uv - vec2(0.0, outer.y)).rgb;
    ring += texture2D(uTexture, uv + outer * vec2(0.707, 0.707)).rgb;
    ring += texture2D(uTexture, uv + outer * vec2(-0.707, 0.707)).rgb;
    ring += texture2D(uTexture, uv + outer * vec2(0.707, -0.707)).rgb;
    ring += texture2D(uTexture, uv + outer * vec2(-0.707, -0.707)).rgb;
    return mix(sum, ring / 8.0, 0.42);
}

void main() {
    vec4 baseSample = texture2D(uTexture, vTexCoord);
    vec3 col = baseSample.rgb;

    if (uBypass > 0.5) {
        if (uHasSubjectMask > 0.5) {
            float mSubj = clamp(texture2D(uMaskTexture, vTexCoord).r, 0.0, 1.0);
            float mBg = 1.0 - mSubj;
            if (dot(abs(uSubjMask), vec4(1.0)) > 0.001 && mSubj > 0.005) {
                vec3 sCol = col * pow(2.0, uSubjMask.x * 1.6);
                sCol = (sCol - 0.5) * (1.0 + uSubjMask.y * 0.75) + 0.5;
                float sLum = dot(sCol, vec3(0.299, 0.587, 0.114));
                sCol = mix(vec3(sLum), sCol, 1.0 + uSubjMask.z);
                sCol.r += uSubjMask.w * 0.12;
                sCol.b -= uSubjMask.w * 0.12;
                col = mix(col, clamp(sCol, 0.0, 1.0), mSubj);
            }
            if (dot(abs(uBgMask), vec4(1.0)) > 0.001 && mBg > 0.005) {
                vec3 bCol = col * pow(2.0, uBgMask.x * 1.6);
                bCol = (bCol - 0.5) * (1.0 + uBgMask.y * 0.75) + 0.5;
                float bLum = dot(bCol, vec3(0.299, 0.587, 0.114));
                bCol = mix(vec3(bLum), bCol, 1.0 + uBgMask.z);
                bCol.r += uBgMask.w * 0.12;
                bCol.b -= uBgMask.w * 0.12;
                col = mix(col, clamp(bCol, 0.0, 1.0), mBg);
            }
            if (uMaskOverlay > 0.01) {
                float wOv = (uMaskOverlay > 1.5) ? mBg : mSubj;
                vec3 tintCol = (uMaskOverlay > 1.5) ? vec3(0.22, 0.68, 1.0) : vec3(1.0, 0.25, 0.36);
                col = mix(col, tintCol, clamp(wOv * 0.26, 0.0, 0.26));
            }
        }
        gl_FragColor = vec4(col, 1.0);
        return;
    }

    // 0. Real-time Bokeh (ML Kit Subject Mask OR Focus Circle)
    if (uBokehStrength > 0.01) {
        float mask = 0.0;
        if (uBokehUseSubject > 0.5 && uHasSubjectMask > 0.5) {
            float subjConf = texture2D(uMaskTexture, vTexCoord).r;
            float lowEdge = clamp(0.32 - uBokehFeather * 0.22, 0.02, 0.45);
            float highEdge = clamp(0.68 + uBokehFeather * 0.25, 0.55, 0.98);
            mask = 1.0 - smoothstep(lowEdge, highEdge, subjConf);
        } else {
            float dist = distance(vTexCoord, uBokehCenter);
            mask = smoothstep(uBokehRadius, uBokehRadius + max(0.05, uBokehFeather), dist);
        }
        if (mask > 0.005) {
            float blurPx = uBokehStrength * 10.5 * mask;
            vec3 blurred = sampleBokeh(vTexCoord, blurPx);
            col = mix(col, blurred, mask);
        }
    }

    // 1. Sharpen
    if (uSharpen > 0.005) {
        vec3 n = texture2D(uTexture, vTexCoord + vec2(0.0, -uTexelSize.y)).rgb;
        vec3 s = texture2D(uTexture, vTexCoord + vec2(0.0, uTexelSize.y)).rgb;
        vec3 l = texture2D(uTexture, vTexCoord + vec2(-uTexelSize.x, 0.0)).rgb;
        vec3 r = texture2D(uTexture, vTexCoord + vec2(uTexelSize.x, 0.0)).rgb;
        vec3 avg = (n + s + l + r) * 0.25;
        col = clamp(col + (col - avg) * (uSharpen * 1.4), 0.0, 1.0);
    }

    // 2. Exposure
    col *= pow(2.0, uExposure);

    // 3. Contrast + Clarity + Highlights + Shadows
    float contrastScale = 1.0 + uContrast * 0.75 + uClarity * 0.20;
    float highlightScale = 1.0 + uHighlights * 0.25;
    float shadowLift = uShadows * (42.0 / 255.0);
    col = (col - 0.5) * contrastScale + 0.5;
    col = clamp(col * highlightScale + shadowLift, 0.0, 1.0);

    // 4. Saturation
    float lumBase = dot(col, vec3(0.299, 0.587, 0.114));
    col = clamp(mix(vec3(lumBase), col, clamp(1.0 + uSaturation, 0.0, 2.0)), 0.0, 1.0);

    // 5. Warmth
    float wShift = uWarmth * (28.0 / 255.0);
    col.r += wShift;
    col.g += wShift * 0.15;
    col.b -= wShift;
    col = clamp(col, 0.0, 1.0);

    // 6. 8-Band HSL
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

    // 7. 3-Way Color Wheels + Luminance + Blending + Balance
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    float balShift = uWheelBalance * 0.25;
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
    private var maskTextureId = 0
    private var pendingBitmap: Bitmap? = null
    private var pendingMaskBitmap: Bitmap? = null
    @Volatile var hasSubjectMask: Boolean = false
    private var texW = 1
    private var texH = 1
    private var viewW = 1
    private var viewH = 1

    @Volatile var editState: EditState = EditState()
    @Volatile var bypass: Boolean = false
    @Volatile var maskOverlayMode: Float = 0f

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
        .apply { put(quadVertices); position(0) }

    private var aPositionLoc = 0; private var aTexCoordLoc = 0
    private var uTextureLoc = 0; private var uMaskTextureLoc = 0
    private var uHasSubjectMaskLoc = 0; private var uBokehUseSubjectLoc = 0
    private var uTexelSizeLoc = 0; private var uBypassLoc = 0
    private var uExposureLoc = 0; private var uContrastLoc = 0
    private var uHighlightsLoc = 0; private var uShadowsLoc = 0
    private var uSaturationLoc = 0; private var uWarmthLoc = 0
    private var uClarityLoc = 0; private var uSharpenLoc = 0
    private var uHslLoc = 0
    private var uWheelShadowLoc = 0; private var uWheelMidLoc = 0; private var uWheelHighLoc = 0
    private var uWheelLumShadowLoc = 0; private var uWheelLumMidLoc = 0; private var uWheelLumHighLoc = 0
    private var uWheelBlendingLoc = 0; private var uWheelBalanceLoc = 0
    private var uBokehStrengthLoc = 0; private var uBokehRadiusLoc = 0
    private var uBokehFeatherLoc = 0; private var uBokehCenterLoc = 0

    private val hslBuffer = FloatArray(24)

    fun setBitmap(bmp: Bitmap) {
        synchronized(this) { pendingBitmap = bmp }
    }

    fun setSubjectMaskBitmap(mask: Bitmap?) {
        synchronized(this) {
            pendingMaskBitmap = mask
            hasSubjectMask = mask != null
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.078f, 0.078f, 0.094f, 1f)
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_SRC)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SRC)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)

        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(program, "aTexCoord")
        uTextureLoc = GLES20.glGetUniformLocation(program, "uTexture")
        uMaskTextureLoc = GLES20.glGetUniformLocation(program, "uMaskTexture")
        uHasSubjectMaskLoc = GLES20.glGetUniformLocation(program, "uHasSubjectMask")
        uBokehUseSubjectLoc = GLES20.glGetUniformLocation(program, "uBokehUseSubject")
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
        uBokehStrengthLoc = GLES20.glGetUniformLocation(program, "uBokehStrength")
        uBokehRadiusLoc = GLES20.glGetUniformLocation(program, "uBokehRadius")
        uBokehFeatherLoc = GLES20.glGetUniformLocation(program, "uBokehFeather")
        uBokehCenterLoc = GLES20.glGetUniformLocation(program, "uBokehCenter")

        val textures = IntArray(2)
        GLES20.glGenTextures(2, textures, 0)
        textureId = textures[0]
        maskTextureId = textures[1]
        for (tid in textures) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tid)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = max(1, width); viewH = max(1, height)
        GLES20.glViewport(0, 0, viewW, viewH)
        updateFitQuad()
    }

    private fun updateFitQuad() {
        val imgAspect = texW.toFloat() / max(1, texH).toFloat()
        val viewAspect = viewW.toFloat() / max(1, viewH).toFloat()
        val sx: Float; val sy: Float
        if (imgAspect > viewAspect) {
            sx = 1f; sy = viewAspect / imgAspect
        } else {
            sx = imgAspect / viewAspect; sy = 1f
        }
        quadVertices[0] = -sx; quadVertices[1] = -sy
        quadVertices[4] =  sx; quadVertices[5] = -sy
        quadVertices[8] = -sx; quadVertices[9] =  sy
        quadVertices[12] = sx; quadVertices[13] = sy
        vertexBuffer.position(0); vertexBuffer.put(quadVertices); vertexBuffer.position(0)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        var toUpload: Bitmap? = null
        var maskToUpload: Bitmap? = null
        synchronized(this) {
            toUpload = pendingBitmap; pendingBitmap = null
            maskToUpload = pendingMaskBitmap; pendingMaskBitmap = null
        }
        if (toUpload != null && !toUpload!!.isRecycled) {
            texW = max(1, toUpload!!.width); texH = max(1, toUpload!!.height)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, toUpload, 0)
            updateFitQuad()
        }
        if (maskToUpload != null && !maskToUpload!!.isRecycled) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTextureId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, maskToUpload, 0)
        }
        if (program == 0 || textureId == 0) return

        val s = editState
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniform1i(uTextureLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTextureId)
        GLES20.glUniform1i(uMaskTextureLoc, 1)
        GLES20.glUniform1f(uHasSubjectMaskLoc, if (hasSubjectMask) 1f else 0f)
        GLES20.glUniform1f(uBokehUseSubjectLoc, if (s.bokehMode == BokehMode.SUBJECT) 1f else 0f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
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

        GLES20.glUniform1f(uBokehStrengthLoc, s.bokehStrength / 100f)
        GLES20.glUniform1f(uBokehRadiusLoc, s.bokehRadius / 100f)
        GLES20.glUniform1f(uBokehFeatherLoc, s.bokehFeather / 100f)
        GLES20.glUniform2f(uBokehCenterLoc, s.bokehX, s.bokehY)
        GLES20.glUniform4f(
            GLES20.glGetUniformLocation(program, "uSubjMask"),
            s.subjectMaskEdit.exposure / 100f,
            s.subjectMaskEdit.contrast / 100f,
            s.subjectMaskEdit.saturation / 100f,
            s.subjectMaskEdit.warmth / 100f
        )
        GLES20.glUniform4f(
            GLES20.glGetUniformLocation(program, "uBgMask"),
            s.backgroundMaskEdit.exposure / 100f,
            s.backgroundMaskEdit.contrast / 100f,
            s.backgroundMaskEdit.saturation / 100f,
            s.backgroundMaskEdit.warmth / 100f
        )
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uMaskOverlay"), maskOverlayMode)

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
// ON-DEVICE INPAINTING (AI ERASE / SPOT REMOVAL)
// =========================================================================

private data class FitRect(val left: Float, val top: Float, val width: Float, val height: Float)

private fun computeFitRect(boxW: Float, boxH: Float, imgW: Int, imgH: Int): FitRect {
    if (boxW <= 1f || boxH <= 1f || imgW <= 0 || imgH <= 0) {
        return FitRect(0f, 0f, max(1f, boxW), max(1f, boxH))
    }
    val imgAspect = imgW.toFloat() / imgH.toFloat()
    val boxAspect = boxW / boxH
    return if (imgAspect > boxAspect) {
        val h = boxW / imgAspect
        FitRect(0f, (boxH - h) / 2f, boxW, h)
    } else {
        val w = boxH * imgAspect
        FitRect((boxW - w) / 2f, 0f, w, boxH)
    }
}

private fun runSubjectSegmentation(
    bitmap: Bitmap,
    onSuccess: (Bitmap) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        segmenter.process(inputImage)
            .addOnSuccessListener { result ->
                val maskBuf = result.foregroundConfidenceMask
                if (maskBuf == null) {
                    onError("Mask subjek tidak tersedia")
                    segmenter.close()
                    return@addOnSuccessListener
                }
                val w = bitmap.width
                val h = bitmap.height
                val outPixels = IntArray(w * h)
                maskBuf.rewind()
                var i = 0
                while (i < outPixels.size && maskBuf.hasRemaining()) {
                    val v = (maskBuf.get().coerceIn(0f, 1f) * 255f).roundToInt()
                    outPixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                    i++
                }
                val maskBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                maskBmp.setPixels(outPixels, 0, w, 0, 0, w, h)
                segmenter.close()
                onSuccess(maskBmp)
            }
            .addOnFailureListener { e ->
                segmenter.close()
                onError(e.message ?: "Gagal mendeteksi subjek (pastikan Google Play Services aktif)")
            }
    } catch (e: Exception) {
        onError(e.message ?: "ML Kit tidak tersedia di perangkat ini")
    }
}

private fun interpolateBrushPoints(
    from: Offset,
    to: Offset,
    radiusNorm: Float
): List<Pair<Offset, Float>> {
    val dist = hypot(to.x - from.x, to.y - from.y)
    val step = max(0.004f, radiusNorm * 0.28f)
    if (dist <= step) return listOf(to to radiusNorm)
    val count = (dist / step).roundToInt().coerceIn(1, 40)
    return (1..count).map { i ->
        val t = i.toFloat() / count.toFloat()
        Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t) to radiusNorm
    }
}

private fun applySpotErase(source: Bitmap, maskPoints: List<Pair<Offset, Float>>): Bitmap {
    val w = source.width
    val h = source.height
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    if (maskPoints.isEmpty()) return out

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)
    val baseMask = BooleanArray(w * h)

    for ((pt, radiusNorm) in maskPoints) {
        val cx = (pt.x * w).roundToInt()
        val cy = (pt.y * h).roundToInt()
        val rad = max(4, (radiusNorm * min(w, h)).roundToInt())
        val r2 = rad * rad
        val minY = max(0, cy - rad)
        val maxY = min(h - 1, cy + rad)
        val minX = max(0, cx - rad)
        val maxX = min(w - 1, cx + rad)
        for (y in minY..maxY) {
            val dy = y - cy
            val row = y * w
            for (x in minX..maxX) {
                val dx = x - cx
                if (dx * dx + dy * dy <= r2) {
                    baseMask[row + x] = true
                }
            }
        }
    }

    // Dilate mask by 2px to cover dark object edges/halos cleanly
    val mask = baseMask.clone()
    for (y in 2 until h - 2) {
        val row = y * w
        for (x in 2 until w - 2) {
            val idx = row + x
            if (!baseMask[idx]) {
                if (baseMask[idx - 1] || baseMask[idx + 1] || baseMask[idx - w] || baseMask[idx + w] ||
                    baseMask[idx - 2] || baseMask[idx + 2] || baseMask[idx - 2 * w] || baseMask[idx + 2 * w]) {
                    mask[idx] = true
                }
            }
        }
    }

    val known = BooleanArray(w * h) { !mask[it] }
    val dirs = arrayOf(-1, 1, -w, w, -w - 1, -w + 1, w - 1, w + 1)
    val weights = floatArrayOf(1f, 1f, 1f, 1f, 0.7f, 0.7f, 0.7f, 0.7f)

    // Layer-by-layer inward boundary fill (only samples ALREADY KNOWN pixels — avoids gray fog!)
    var remaining = true
    var maxIters = 180
    while (remaining && maxIters-- > 0) {
        remaining = false
        val filledIdx = ArrayList<Int>()
        val filledCol = ArrayList<Int>()

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (known[idx]) continue
                remaining = true
                var sr = 0f; var sg = 0f; var sb = 0f; var sw = 0f
                for (k in dirs.indices) {
                    val ni = idx + dirs[k]
                    if (known[ni]) {
                        val c = pixels[ni]
                        val wt = weights[k]
                        sr += ((c shr 16) and 0xFF) * wt
                        sg += ((c shr 8) and 0xFF) * wt
                        sb += (c and 0xFF) * wt
                        sw += wt
                    }
                }
                if (sw > 0f) {
                    val nr = (sr / sw).roundToInt().coerceIn(0, 255)
                    val ng = (sg / sw).roundToInt().coerceIn(0, 255)
                    val nb = (sb / sw).roundToInt().coerceIn(0, 255)
                    filledIdx.add(idx)
                    filledCol.add((0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb)
                }
            }
        }
        if (filledIdx.isEmpty()) break
        for (i in filledIdx.indices) {
            val idx = filledIdx[i]
            pixels[idx] = filledCol[i]
            known[idx] = true
        }
    }

    // Gentle 4-pass seam smoothing strictly inside the erased mask
    val smoothTmp = pixels.clone()
    repeat(4) {
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (!mask[idx]) continue
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                val p0 = pixels[idx]
                sr += ((p0 shr 16) and 0xFF) * 2
                sg += ((p0 shr 8) and 0xFF) * 2
                sb += (p0 and 0xFF) * 2
                cnt += 2
                for (d in dirs) {
                    val c = pixels[idx + d]
                    sr += (c shr 16) and 0xFF
                    sg += (c shr 8) and 0xFF
                    sb += c and 0xFF
                    cnt++
                }
                smoothTmp[idx] = (0xFF shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
            }
        }
        for (i in mask.indices) {
            if (mask[i]) pixels[i] = smoothTmp[i]
        }
    }

    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

// =========================================================================
// CPU EXPORT PIPELINE (INCLUDES BOKEH)
// =========================================================================

private fun buildAndroidColorMatrix(state: EditState): AndroidColorMatrix {
    val combined = AndroidColorMatrix()
    val expGain = 2f.pow(state.exposure / 100f)
    combined.postConcat(AndroidColorMatrix(floatArrayOf(
        expGain, 0f, 0f, 0f, 0f,
        0f, expGain, 0f, 0f, 0f,
        0f, 0f, expGain, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )))
    val contrastScale = 1f + (state.contrast / 100f) * 0.75f + (state.clarity / 100f) * 0.2f
    val contrastTranslate = 128f * (1f - contrastScale)
    val shadowLift = (state.shadows / 100f) * 42f
    val highlightScale = 1f + (state.highlights / 100f) * 0.25f
    val finalScale = contrastScale * highlightScale
    val finalTranslate = contrastTranslate + shadowLift
    combined.postConcat(AndroidColorMatrix(floatArrayOf(
        finalScale, 0f, 0f, 0f, finalTranslate,
        0f, finalScale, 0f, 0f, finalTranslate,
        0f, 0f, finalScale, 0f, finalTranslate,
        0f, 0f, 0f, 1f, 0f
    )))
    val satMatrix = AndroidColorMatrix()
    satMatrix.setSaturation((1f + state.saturation / 100f).coerceIn(0f, 2f))
    combined.postConcat(satMatrix)

    val w = (state.warmth / 100f) * 28f
    combined.postConcat(AndroidColorMatrix(floatArrayOf(
        1f, 0f, 0f, 0f, w,
        0f, 1f, 0f, 0f, w * 0.15f,
        0f, 0f, 1f, 0f, -w,
        0f, 0f, 0f, 1f, 0f
    )))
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
    } else source

    val targetRatio = state.activeRatio() ?: return rotated
    val rw = rotated.width; val rh = rotated.height
    val currentRatio = rw.toFloat() / rh.toFloat()
    val cropW: Int; val cropH: Int
    if (currentRatio > targetRatio) {
        cropH = rh; cropW = (rh * targetRatio).roundToInt().coerceIn(1, rw)
    } else {
        cropW = rw; cropH = (rw / targetRatio).roundToInt().coerceIn(1, rh)
    }
    val startX = ((rw - cropW) / 2).coerceAtLeast(0)
    val startY = ((rh - cropH) / 2).coerceAtLeast(0)
    val cropped = Bitmap.createBitmap(rotated, startX, startY, cropW, cropH)
    if (rotated !== source && rotated !== cropped) rotated.recycle()
    return cropped
}

private fun applyFastBoxBlur(src: Bitmap, radius: Int): Bitmap {
    val scale = (1f / (1f + radius * 0.18f)).coerceIn(0.10f, 0.5f)
    val sw = max(8, (src.width * scale).roundToInt())
    val sh = max(8, (src.height * scale).roundToInt())
    val small = Bitmap.createScaledBitmap(src, sw, sh, true)
    val up = Bitmap.createScaledBitmap(small, src.width, src.height, true)
    if (small !== src && small !== up) small.recycle()
    return up
}

private fun applyFullPipeline(source: Bitmap, state: EditState, subjectMask: Bitmap? = null): Bitmap {
    val geomBmp = applyGeometry(source, state)
    val w = geomBmp.width; val h = geomBmp.height

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
    }
    canvas.drawBitmap(geomBmp, 0f, 0f, paint)
    if (geomBmp !== source) geomBmp.recycle()

    val needBokeh = state.bokehStrength > 1f
    val needHsl = state.hsl.values.any { it.isModified() }
    val needWheel = state.shadowWheel.isModified() || state.midtoneWheel.isModified() || state.highlightWheel.isModified()
    val needMaskLayer = subjectMask != null && !subjectMask.isRecycled && (state.subjectMaskEdit.isModified() || state.backgroundMaskEdit.isModified())
    val needSharpen = state.sharpen > 0.5f
    if (!needBokeh && !needHsl && !needWheel && !needMaskLayer && !needSharpen) return out

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)

    if (needBokeh) {
        val blurBmp = applyFastBoxBlur(out, (state.bokehStrength * 0.45f).roundToInt().coerceAtLeast(2))
        val blurPixels = IntArray(w * h)
        blurBmp.getPixels(blurPixels, 0, w, 0, 0, w, h)
        blurBmp.recycle()

        val useSubjMask = state.bokehMode == BokehMode.SUBJECT && subjectMask != null && !subjectMask.isRecycled
        val scaledMaskPixels = if (useSubjMask) {
            val sm = if (subjectMask!!.width == w && subjectMask.height == h) subjectMask
                     else Bitmap.createScaledBitmap(subjectMask, w, h, true)
            val arr = IntArray(w * h)
            sm.getPixels(arr, 0, w, 0, 0, w, h)
            if (sm !== subjectMask) sm.recycle()
            arr
        } else null
        val rad = state.bokehRadius / 100f
        val feather = max(0.05f, state.bokehFeather / 100f)
        val lowEdge = (0.32f - feather * 0.22f).coerceIn(0.02f, 0.45f)
        val highEdge = (0.68f + feather * 0.25f).coerceIn(0.55f, 0.98f)
        val cx = state.bokehX
        val cy = state.bokehY
        val strength = state.bokehStrength / 100f
        for (y in 0 until h) {
            val vy = y.toFloat() / h.toFloat()
            val row = y * w
            for (x in 0 until w) {
                val idxCheck = row + x
                val mask = if (scaledMaskPixels != null) {
                    val subjConf = ((scaledMaskPixels[idxCheck] shr 16) and 0xFF) / 255f
                    (1f - smoothstep(lowEdge, highEdge, subjConf)) * strength
                } else {
                    val vx = x.toFloat() / w.toFloat()
                    val dist = hypot(vx - cx, vy - cy)
                    smoothstep(rad, rad + feather, dist) * strength
                }
                if (mask > 0.01f) {
                    val idx = row + x
                    val o = pixels[idx]
                    val b = blurPixels[idx]
                    val or = (o shr 16) and 0xFF; val og = (o shr 8) and 0xFF; val ob = o and 0xFF
                    val br = (b shr 16) and 0xFF; val bg = (b shr 8) and 0xFF; val bb = b and 0xFF
                    val inv = 1f - mask
                    val nr = (or * inv + br * mask).roundToInt().coerceIn(0, 255)
                    val ng = (og * inv + bg * mask).roundToInt().coerceIn(0, 255)
                    val nb = (ob * inv + bb * mask).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
    }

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
            var r = (p shr 16) and 0xFF; var g = (p shr 8) and 0xFF; var b = p and 0xFF
            if (needHsl) {
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val hue = hsv[0]
                var dH = 0f; var dS = 0f; var dL = 0f
                for ((center, adj) in hslArray) {
                    if (!adj.isModified()) continue
                    var diff = abs(hue - center)
                    if (diff > 180f) diff = 360f - diff
                    if (diff < 35f) {
                        val wt = 1f - (diff / 35f)
                        dH += (adj.hue / 100f) * 35f * wt
                        dS += (adj.sat / 100f) * 0.65f * wt
                        dL += (adj.lum / 100f) * 0.35f * wt
                    }
                }
                if (dH != 0f || dS != 0f || dL != 0f) {
                    hsv[0] = (hsv[0] + dH + 360f) % 360f
                    hsv[1] = (hsv[1] + dS).coerceIn(0f, 1f)
                    hsv[2] = (hsv[2] + dL).coerceIn(0f, 1f)
                    val newRgb = AndroidColor.HSVToColor(hsv)
                    r = (newRgb shr 16) and 0xFF; g = (newRgb shr 8) and 0xFF; b = newRgb and 0xFF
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

    if (needMaskLayer) {
        val sm = if (subjectMask!!.width == w && subjectMask.height == h) subjectMask
                 else Bitmap.createScaledBitmap(subjectMask, w, h, true)
        val maskPixels = IntArray(w * h)
        sm.getPixels(maskPixels, 0, w, 0, 0, w, h)
        if (sm !== subjectMask) sm.recycle()

        val sSubj = state.subjectMaskEdit
        val sBg = state.backgroundMaskEdit
        val hasSubj = sSubj.isModified()
        val hasBg = sBg.isModified()
        val sExp = Math.pow(2.0, (sSubj.exposure / 100f) * 1.6).toFloat()
        val bExp = Math.pow(2.0, (sBg.exposure / 100f) * 1.6).toFloat()

        for (i in pixels.indices) {
            val mSubj = (((maskPixels[i] shr 16) and 0xFF) / 255f).coerceIn(0f, 1f)
            val mBg = 1f - mSubj
            val p = pixels[i]
            val a = p and 0xFF000000.toInt()
            var r = ((p shr 16) and 0xFF) / 255f
            var g = ((p shr 8) and 0xFF) / 255f
            var b = (p and 0xFF) / 255f

            if (hasSubj && mSubj > 0.005f) {
                var sr = r * sExp
                var sg = g * sExp
                var sb = b * sExp
                val sc = 1f + (sSubj.contrast / 100f) * 0.75f
                sr = (sr - 0.5f) * sc + 0.5f
                sg = (sg - 0.5f) * sc + 0.5f
                sb = (sb - 0.5f) * sc + 0.5f
                val lum = 0.299f * sr + 0.587f * sg + 0.114f * sb
                val sat = 1f + (sSubj.saturation / 100f)
                sr = lum + (sr - lum) * sat
                sg = lum + (sg - lum) * sat
                sb = lum + (sb - lum) * sat
                val wm = sSubj.warmth / 100f * 0.12f
                sr = (sr + wm).coerceIn(0f, 1f)
                sb = (sb - wm).coerceIn(0f, 1f)
                sg = sg.coerceIn(0f, 1f)
                r = r + (sr - r) * mSubj
                g = g + (sg - g) * mSubj
                b = b + (sb - b) * mSubj
            }
            if (hasBg && mBg > 0.005f) {
                var br = r * bExp
                var bg = g * bExp
                var bb = b * bExp
                val bc = 1f + (sBg.contrast / 100f) * 0.75f
                br = (br - 0.5f) * bc + 0.5f
                bg = (bg - 0.5f) * bc + 0.5f
                bb = (bb - 0.5f) * bc + 0.5f
                val lum = 0.299f * br + 0.587f * bg + 0.114f * bb
                val sat = 1f + (sBg.saturation / 100f)
                br = lum + (br - lum) * sat
                bg = lum + (bg - lum) * sat
                bb = lum + (bb - lum) * sat
                val wm = sBg.warmth / 100f * 0.12f
                br = (br + wm).coerceIn(0f, 1f)
                bb = (bb - wm).coerceIn(0f, 1f)
                bg = bg.coerceIn(0f, 1f)
                r = r + (br - r) * mBg
                g = g + (bg - g) * mBg
                b = b + (bb - b) * mBg
            }
            pixels[i] = a or
                ((r * 255f).roundToInt().coerceIn(0, 255) shl 16) or
                ((g * 255f).roundToInt().coerceIn(0, 255) shl 8) or
                (b * 255f).roundToInt().coerceIn(0, 255)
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
                val top = srcCopy[idx - w]; val bot = srcCopy[idx + w]
                val lft = srcCopy[idx - 1]; val rgt = srcCopy[idx + 1]
                val a = c and 0xFF000000.toInt()
                val cr = (c shr 16) and 0xFF; val cg = (c shr 8) and 0xFF; val cb = c and 0xFF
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
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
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
    } catch (_: Exception) { null to 0 }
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
    quality: Int,
    subjectMask: Bitmap? = null
): SaveResult {
    return try {
        val output = applyFullPipeline(source, state, subjectMask)
        val outW = output.width; val outH = output.height
        val buffer = ByteArrayOutputStream()
        val compressFmt = when (format) {
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.JPEG
        }
        val effectiveQuality = if (format == ExportFormat.PNG) 100 else quality
        output.compress(compressFmt, effectiveQuality, buffer)
        val bytes = buffer.toByteArray()
        if (output !== source) output.recycle()

        val fileName = "ZXGrade_${System.currentTimeMillis()}.${format.extension}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZXGrade")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SaveResult(false, error = "Gagal membuat file di galeri")
            resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                ?: return SaveResult(false, error = "Tidak dapat menulis stream file")
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ZXGrade")
            if (!dir.exists()) dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { out -> out.write(bytes) }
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
                    onPrimary = Color(0xFF0A0A0C),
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
            .size(110.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val dx = change.position.x - cx; val dy = change.position.y - cy
                    val radius = min(cx, cy).coerceAtLeast(1f)
                    val dist = hypot(dx, dy).coerceAtMost(radius)
                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    if (angle < 0f) angle += 360f
                    onChange(adjustment.copy(hue = angle, amount = (dist / radius).coerceIn(0f, 1f)))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val dx = offset.x - cx; val dy = offset.y - cy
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
            drawCircle(Brush.radialGradient(listOf(Color(0xFF28282E), Color.Transparent), center = center, radius = radius), radius = radius, center = center)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZxGradeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var showCamera by remember { mutableStateOf(false) }
    var vaultPhotos by remember { mutableStateOf(listVaultPhotos(context)) }
    var activeVaultPhoto by remember { mutableStateOf<VaultPhoto?>(null) }
    var photoToDelete by remember { mutableStateOf<VaultPhoto?>(null) }
    var activeVaultFilter by remember { mutableStateOf(VaultFilter.ALL) }
    val presetsState: MutableState<List<ZxPreset>> = remember { mutableStateOf(listPresets(context)) }
    var presets by presetsState
    val showSavePresetDialogState: MutableState<Boolean> = remember { mutableStateOf(false) }
    var showSavePresetDialog by showSavePresetDialogState
    val presetNameInputState: MutableState<String> = remember { mutableStateOf("") }
    var presetNameInput by presetNameInputState
    var qrPresetToShare by remember { mutableStateOf<ZxPreset?>(null) }

    var fullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var undoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember { mutableStateOf<Bitmap?>(null) }
    var geomPreview by remember { mutableStateOf<Bitmap?>(null) }
    val detectedExifRotState: MutableState<Int> = remember { mutableStateOf(0) }
    var detectedExifRot by detectedExifRotState

    val editStateState: MutableState<EditState> = remember { mutableStateOf(EditState()) }
    var editState by editStateState
    val activeTabState: MutableState<EditorTab> = remember { mutableStateOf(EditorTab.BASIC) }
    var activeTab by activeTabState
    val activeAiToolState: MutableState<AiTool> = remember { mutableStateOf(AiTool.BOKEH) }
    var activeAiTool by activeAiToolState
    val activeBasicState: MutableState<GradeParam> = remember { mutableStateOf(GradeParam.EXPOSURE) }
    var activeBasic by activeBasicState
    val activeHslColorState: MutableState<HslColor> = remember { mutableStateOf(HslColor.RED) }
    var activeHslColor by activeHslColorState
    val activeHslChannelState: MutableState<HslChannel> = remember { mutableStateOf(HslChannel.HUE) }
    var activeHslChannel by activeHslChannelState
    val activeWheelState: MutableState<WheelTarget> = remember { mutableStateOf(WheelTarget.MIDTONES) }
    var activeWheel by activeWheelState
    var showOriginal by remember { mutableStateOf(false) }

    // Zoom & pan state
    var zoomScale by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Erase brush state
    var eraseMaskPoints by remember { mutableStateOf<List<Pair<Offset, Float>>>(emptyList()) }
    val brushSizeNormState: MutableState<Float> = remember { mutableStateOf(0.055f) }
    var brushSizeNorm by brushSizeNormState
    var activeBrushCursor by remember { mutableStateOf<Offset?>(null) }
    var canvasBoxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val isProcessingAiState: MutableState<Boolean> = remember { mutableStateOf(false) }
    var isProcessingAi by isProcessingAiState
    val aiProgressTextState: MutableState<String> = remember { mutableStateOf("Memproses...") }
    var aiProgressText by aiProgressTextState
    var subjectMaskBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val isSegmentingState: MutableState<Boolean> = remember { mutableStateOf(false) }
    var isSegmenting by isSegmentingState

    var showExportDialog by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPG) }
    var selectedQuality by remember { mutableStateOf(90) }
    var isExporting by remember { mutableStateOf(false) }
    var exportStage by remember { mutableStateOf("") }
    var bannerState by remember { mutableStateOf<ExportBannerState?>(null) }

    val glRenderer = remember { ZxGradeGlRenderer() }
    var glSurfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }

    val inEditor = fullBitmap != null
    val eraseModeActive = inEditor && activeTab == EditorTab.AI && activeAiTool == AiTool.ERASE

    BackHandler(enabled = inEditor) {
        activeVaultPhoto?.let { updateVaultMeta(it, editState, subjectMaskBitmap) }
        fullBitmap = null
        undoBitmap = null
        previewSource = null
        geomPreview = null
        activeVaultPhoto = null
        eraseMaskPoints = emptyList()
        subjectMaskBitmap = null
        zoomScale = 1f
        panOffset = Offset.Zero
        activeBrushCursor = null
        glRenderer.setSubjectMaskBitmap(null)
        vaultPhotos = listVaultPhotos(context)
    }

    LaunchedEffect(bannerState) {
        if (bannerState != null) {
            delay(3200)
            bannerState = null
        }
    }

    val geoKey = editState.geometryKey()
    LaunchedEffect(previewSource, geoKey) {
        val src = previewSource ?: return@LaunchedEffect
        val out = withContext(Dispatchers.Default) { applyGeometry(src, editState) }
        geomPreview = out
        glRenderer.setBitmap(out)
        glSurfaceView?.requestRender()
    }

    LaunchedEffect(editState, showOriginal) {
        glRenderer.editState = editState
        glRenderer.bypass = showOriginal
        glSurfaceView?.requestRender()
    }

    fun openVaultPhoto(vp: VaultPhoto) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(vp.imageFile.absolutePath)
            } ?: return@launch
            val savedState = withContext(Dispatchers.IO) {
                if (vp.metaFile.exists()) EditState.fromJson(vp.metaFile.readText()) else EditState()
            }
            val savedMask = withContext(Dispatchers.IO) {
                if (vp.maskFile.exists()) BitmapFactory.decodeFile(vp.maskFile.absolutePath) else null
            }
            val prev = makePreviewBitmap(loaded, 1280)
            activeVaultPhoto = vp
            fullBitmap = loaded
            undoBitmap = null
            previewSource = prev
            geomPreview = prev
            editState = savedState
            detectedExifRot = 0
            showOriginal = false
            eraseMaskPoints = emptyList()
            subjectMaskBitmap = savedMask
            zoomScale = 1f
            panOffset = Offset.Zero
            activeBrushCursor = null
            glRenderer.setSubjectMaskBitmap(savedMask)
            glRenderer.setBitmap(prev)
            glRenderer.editState = savedState
            glRenderer.bypass = false
            glSurfaceView?.requestRender()
        }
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
                    val newId = "zx_${System.currentTimeMillis()}"
                    val savedPhoto = withContext(Dispatchers.IO) {
                        savePhotoToVault(context, newId, loaded, EditState())
                    }
                    vaultPhotos = listVaultPhotos(context)
                    val prev = makePreviewBitmap(loaded, 1280)
                    activeVaultPhoto = savedPhoto
                    fullBitmap = loaded
                    undoBitmap = null
                    previewSource = prev
                    geomPreview = prev
                    detectedExifRot = exifDeg
                    editState = EditState()
                    showOriginal = false
                    eraseMaskPoints = emptyList()
                    subjectMaskBitmap = null
                    zoomScale = 1f
                    panOffset = Offset.Zero
                    activeBrushCursor = null
                    glRenderer.setSubjectMaskBitmap(null)
                    glRenderer.setBitmap(prev)
                    glRenderer.editState = EditState()
                    glRenderer.bypass = false
                    glSurfaceView?.requestRender()
                    bannerState = ExportBannerState(
                        title = "Tersimpan di aplikasi",
                        detail = if (exifDeg != 0) "Orientasi EXIF dikoreksi ${exifDeg}°" else "Foto masuk ke koleksi internal ZX Grade"
                    )
                }
            }
        }
    }

    val openGallery = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCamera = true
        } else {
            bannerState = ExportBannerState("Izin kamera ditolak", "Aktifkan izin kamera untuk mode manual", isError = true)
        }
    }

    val openCamera = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) showCamera = true
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                    val raw = decodeQrFromBitmap(bmp) ?: return@withContext null
                    decodePresetPayload(raw)
                }
                if (res != null) {
                    val (pName, pState) = res
                    savePreset(context, pName, pState)
                    presets = listPresets(context)
                    editState = pState
                    bannerState = ExportBannerState("Preset QR diimpor", pName)
                } else {
                    bannerState = ExportBannerState("QR tidak terbaca", "Pastikan gambar berisi QR preset ZX Grade", isError = true)
                }
            }
        }
    }

    val presetFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return@withContext null
                    decodePresetPayload(text)
                }
                if (res != null) {
                    val (pName, pState) = res
                    savePreset(context, pName, pState)
                    presets = listPresets(context)
                    editState = pState
                    bannerState = ExportBannerState("File preset diimpor", pName)
                } else {
                    bannerState = ExportBannerState("File tidak valid", "Gunakan file .zxg.json dari ZX Grade", isError = true)
                }
            }
        }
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
                    if (inEditor) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BgChip)
                                .clickable {
                                    activeVaultPhoto?.let { updateVaultMeta(it, editState, subjectMaskBitmap) }
                                    fullBitmap = null
                                    undoBitmap = null
                                    previewSource = null
                                    geomPreview = null
                                    activeVaultPhoto = null
                                    eraseMaskPoints = emptyList()
                                    vaultPhotos = listVaultPhotos(context)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("←", fontSize = 15.sp, color = TextInk, fontWeight = FontWeight.Bold)
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.zx_logo),
                        contentDescription = "ZX Logo",
                        modifier = Modifier.height(16.dp),
                        contentScale = ContentScale.Fit
                    )
                    Text("Grade", fontSize = 14.sp, color = TextMuted)
                }

                if (!inEditor) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = openCamera,
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Kamera", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextInk)
                        }
                        Button(
                            onClick = openGallery,
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("+ Impor", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val vp = activeVaultPhoto
                                if (vp != null && fullBitmap != null) {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            savePhotoToVault(context, vp.id, fullBitmap!!, editState, subjectMaskBitmap)
                                        }
                                        vaultPhotos = listVaultPhotos(context)
                                        bannerState = ExportBannerState(
                                            title = "Disimpan ke Koleksi App",
                                            detail = "Tidak masuk ke galeri HP"
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Simpan", fontSize = 11.sp, color = TextInk)
                        }
                        Button(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text("Ekspor", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                        }
                    }
                }
            }

            if (!inEditor) {
                // =========================================================
                // HOME: PRIVATE IN-APP VAULT (MIRIP CLOUD, LOKAL DI APP)
                // =========================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    if (vaultPhotos.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.zx_logo),
                                contentDescription = "ZX",
                                modifier = Modifier.height(54.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Belum ada foto",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Foto yang diimpor disimpan di dalam aplikasi.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = openGallery,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                            ) {
                                Text("Impor dari Galeri", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                            }
                        }
                    } else {
                        val editedMap = remember(vaultPhotos) {
                            vaultPhotos.associate { it.id to isVaultPhotoEdited(it) }
                        }
                        val editedCount = editedMap.values.count { it }
                        val totalSizeLabel = remember(vaultPhotos) { vaultTotalSizeText(vaultPhotos) }
                        val filteredPhotos = remember(vaultPhotos, activeVaultFilter, editedMap) {
                            when (activeVaultFilter) {
                                VaultFilter.ALL -> vaultPhotos
                                VaultFilter.EDITED -> vaultPhotos.filter { editedMap[it.id] == true }
                                VaultFilter.RAW -> vaultPhotos.filter { editedMap[it.id] != true }
                            }
                        }

                        // Compact catalog stats strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BgChip)
                                .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${vaultPhotos.size}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text("Total Foto", fontSize = 10.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$editedCount", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text("Sudah Diedit", fontSize = 10.sp, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(totalSizeLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text("Penyimpanan", fontSize = 10.sp, color = TextMuted)
                            }
                        }

                        // Filter pills
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VaultFilter.values().forEach { f ->
                                    val selected = f == activeVaultFilter
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFF2D2D36) else Color.Transparent)
                                            .border(1.dp, if (selected) BorderActive else BorderLine, RoundedCornerShape(8.dp))
                                            .clickable { activeVaultFilter = f }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = f.label,
                                            fontSize = 11.sp,
                                            color = if (selected) TextInk else TextMuted,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            Text("Tahan: hapus", fontSize = 10.sp, color = TextMuted)
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredPhotos, key = { it.id }) { vp ->
                                val isEdited = editedMap[vp.id] == true
                                val thumbBmp = remember(vp.id, vp.createdAt) {
                                    if (vp.thumbFile.exists()) BitmapFactory.decodeFile(vp.thumbFile.absolutePath)
                                    else BitmapFactory.decodeFile(vp.imageFile.absolutePath)
                                }
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip)
                                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                        .combinedClickable(
                                            onClick = { openVaultPhoto(vp) },
                                            onLongClick = { photoToDelete = vp }
                                        )
                                ) {
                                    if (thumbBmp != null) {
                                        Image(
                                            bitmap = thumbBmp.asImageBitmap(),
                                            contentDescription = "Foto tersimpan",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    val hasDng = remember(vp.id) { File(vp.imageFile.parentFile, "${vp.id}.dng").exists() }
                                    if (hasDng) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFB31E2D).copy(alpha = 0.85f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text("DNG", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (isEdited) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.Black.copy(alpha = 0.62f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text("Edit", fontSize = 8.sp, color = TextInk, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = formatShortDate(vp.createdAt),
                                            fontSize = 9.sp,
                                            color = TextInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Inline quick-import tile in the grid
                            item(key = "add_tile") {
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip.copy(alpha = 0.55f))
                                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                        .clickable { openGallery() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("+", fontSize = 22.sp, color = TextMuted, fontWeight = FontWeight.Light)
                                        Text("Impor", fontSize = 10.sp, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // =========================================================
                // EDITOR CANVAS + GPU PREVIEW + MASK OVERLAY
                // =========================================================
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .onSizeChanged { canvasBoxSize = it },
                    contentAlignment = Alignment.Center
                ) {
                    val refBmpForFit = geomPreview ?: previewSource
                    val imgWForFit = refBmpForFit?.width ?: 1
                    val imgHForFit = refBmpForFit?.height ?: 1

                    fun screenToContent(pt: Offset): Offset {
                        val cw = canvasBoxSize.width.toFloat() / 2f
                        val ch = canvasBoxSize.height.toFloat() / 2f
                        val s = zoomScale.coerceAtLeast(1f)
                        return Offset(
                            (pt.x - cw - panOffset.x) / s + cw,
                            (pt.y - ch - panOffset.y) / s + ch
                        )
                    }

                    fun clampPan(offset: Offset, scale: Float): Offset {
                        val maxX = (canvasBoxSize.width * (scale - 1f)) / 2f
                        val maxY = (canvasBoxSize.height * (scale - 1f)) / 2f
                        return Offset(
                            offset.x.coerceIn(-maxX, maxX),
                            offset.y.coerceIn(-maxY, maxY)
                        )
                    }

                    // Zoomed/panned visual container
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    ) {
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

                        if (activeTab == EditorTab.AI && activeAiTool == AiTool.BOKEH && editState.bokehMode == BokehMode.RADIAL && editState.bokehStrength > 0f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val fit = computeFitRect(size.width, size.height, imgWForFit, imgHForFit)
                                val cx = fit.left + editState.bokehX * fit.width
                                val cy = fit.top + editState.bokehY * fit.height
                                val rPx = (editState.bokehRadius / 100f) * min(fit.width, fit.height)
                                drawCircle(color = TextInk.copy(alpha = 0.45f), radius = rPx, center = Offset(cx, cy), style = Stroke(width = (1.5.dp.toPx() / zoomScale)))
                                drawCircle(color = TextInk, radius = (4.dp.toPx() / zoomScale), center = Offset(cx, cy))
                            }
                        }

                        if (eraseModeActive) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val fit = computeFitRect(size.width, size.height, imgWForFit, imgHForFit)
                                val minD = min(fit.width, fit.height)
                                val brushPx = brushSizeNorm * minD
                                for ((pt, rNorm) in eraseMaskPoints) {
                                    drawCircle(
                                        color = Color(0xFFD94A4A).copy(alpha = 0.45f),
                                        radius = rNorm * minD,
                                        center = Offset(fit.left + pt.x * fit.width, fit.top + pt.y * fit.height)
                                    )
                                }
                                // Brush size cursor indicator
                                val cursor = activeBrushCursor
                                if (cursor != null) {
                                    drawCircle(
                                        color = TextInk.copy(alpha = 0.85f),
                                        radius = brushPx,
                                        center = cursor,
                                        style = Stroke(width = (1.5.dp.toPx() / zoomScale))
                                    )
                                }
                            }
                        }
                    }

                    // Unified gesture layer: 2-finger pinch zoom/pan ALWAYS works; 1-finger paints in Erase mode or taps Bokeh focus
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(eraseModeActive, brushSizeNorm, imgWForFit, imgHForFit, activeTab, activeAiTool, editState.bokehMode, editState.bokehStrength) {
                                if (eraseModeActive) {
                                    awaitEachGesture {
                                        val first = awaitFirstDown(requireUnconsumed = false)
                                        var lastNorm: Offset? = null
                                        var multiTouch = false

                                        val fit0 = computeFitRect(canvasBoxSize.width.toFloat(), canvasBoxSize.height.toFloat(), imgWForFit, imgHForFit)
                                        val c0 = screenToContent(first.position)
                                        if (c0.x in fit0.left..(fit0.left + fit0.width) && c0.y in fit0.top..(fit0.top + fit0.height)) {
                                            val n0 = Offset(
                                                ((c0.x - fit0.left) / max(1f, fit0.width)).coerceIn(0f, 1f),
                                                ((c0.y - fit0.top) / max(1f, fit0.height)).coerceIn(0f, 1f)
                                            )
                                            activeBrushCursor = c0
                                            lastNorm = n0
                                            eraseMaskPoints = eraseMaskPoints + (n0 to brushSizeNorm)
                                        }

                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            if (pressedCount >= 2) {
                                                multiTouch = true
                                                activeBrushCursor = null
                                                val z = event.calculateZoom()
                                                val p = event.calculatePan()
                                                val newScale = (zoomScale * z).coerceIn(1f, 5f)
                                                zoomScale = newScale
                                                panOffset = if (newScale > 1.01f) clampPan(panOffset + p, newScale) else Offset.Zero
                                                event.changes.forEach { it.consume() }
                                            } else if (pressedCount == 1 && !multiTouch) {
                                                val change = event.changes.first()
                                                val fit = computeFitRect(canvasBoxSize.width.toFloat(), canvasBoxSize.height.toFloat(), imgWForFit, imgHForFit)
                                                val cp = screenToContent(change.position)
                                                if (cp.x in fit.left..(fit.left + fit.width) && cp.y in fit.top..(fit.top + fit.height)) {
                                                    activeBrushCursor = cp
                                                    val np = Offset(
                                                        ((cp.x - fit.left) / max(1f, fit.width)).coerceIn(0f, 1f),
                                                        ((cp.y - fit.top) / max(1f, fit.height)).coerceIn(0f, 1f)
                                                    )
                                                    val prev = lastNorm
                                                    if (prev != null) {
                                                        eraseMaskPoints = eraseMaskPoints + interpolateBrushPoints(prev, np, brushSizeNorm)
                                                    } else {
                                                        eraseMaskPoints = eraseMaskPoints + (np to brushSizeNorm)
                                                    }
                                                    lastNorm = np
                                                }
                                                change.consume()
                                            }
                                        } while (event.changes.any { it.pressed })
                                        activeBrushCursor = null
                                    }
                                } else {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (zoomScale * zoom).coerceIn(1f, 5f)
                                        zoomScale = newScale
                                        panOffset = if (newScale > 1.01f) clampPan(panOffset + pan, newScale) else Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(eraseModeActive, imgWForFit, imgHForFit, activeTab, activeAiTool, editState.bokehMode, editState.bokehStrength, zoomScale, panOffset) {
                                if (!eraseModeActive && activeTab == EditorTab.AI && activeAiTool == AiTool.BOKEH && editState.bokehMode == BokehMode.RADIAL && editState.bokehStrength > 0f) {
                                    detectTapGestures { offset ->
                                        val fit = computeFitRect(canvasBoxSize.width.toFloat(), canvasBoxSize.height.toFloat(), imgWForFit, imgHForFit)
                                        val cp = screenToContent(offset)
                                        val nx = ((cp.x - fit.left) / max(1f, fit.width)).coerceIn(0.05f, 0.95f)
                                        val ny = ((cp.y - fit.top) / max(1f, fit.height)).coerceIn(0.05f, 0.95f)
                                        editState = editState.copy(bokehX = nx, bokehY = ny)
                                    }
                                }
                            }
                    )

                    // Zoom badge (tap to reset zoom)
                    if (zoomScale > 1.05f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BgCanvas.copy(alpha = 0.80f))
                                .border(1.dp, BorderLine, RoundedCornerShape(8.dp))
                                .clickable {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1fx · Reset", zoomScale),
                                fontSize = 11.sp,
                                color = TextInk,
                                fontWeight = FontWeight.Medium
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

                Spacer(modifier = Modifier.height(10.dp))

                // Editor Controls Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Icon Tab Bar + Reset
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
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
                                        .border(1.dp, if (selected) BorderActive else BorderLine, RoundedCornerShape(10.dp))
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    TabVectorIcon(tab = tab, tint = if (selected) Color.White else TextMuted, modifier = Modifier.size(14.dp))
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
                                modifier = Modifier.clickable { editState = EditState() }.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ZxEditorTabBody(
                        presetsState = presetsState,
                        showSavePresetDialogState = showSavePresetDialogState,
                        presetNameInputState = presetNameInputState,
                        detectedExifRotState = detectedExifRotState,
                        editStateState = editStateState,
                        activeTabState = activeTabState,
                        activeAiToolState = activeAiToolState,
                        activeBasicState = activeBasicState,
                        activeHslColorState = activeHslColorState,
                        activeHslChannelState = activeHslChannelState,
                        activeWheelState = activeWheelState,
                        brushSizeNormState = brushSizeNormState,
                        isProcessingAiState = isProcessingAiState,
                        aiProgressTextState = aiProgressTextState,
                        isSegmentingState = isSegmentingState,
                        context = context,
                        scope = scope,
                        activeVaultPhoto = activeVaultPhoto,
                        glRenderer = glRenderer
                    )
                                    val modified = editState.getBasic(param).roundToInt() != 0
                                    FilterChip(
                                        selected = selected,
                                        onClick = { activeBasic = param },
                                        label = { Text(if (modified) "${param.label} •" else param.label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = BgChip, labelColor = TextMuted,
                                            selectedContainerColor = Color(0xFF2D2D36), selectedLabelColor = TextInk
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true, selected = selected, borderColor = BorderLine, selectedBorderColor = BorderActive
                                        )
                                    )
                                }
                            }
                        }

                        EditorTab.HSL -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                                                .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else BorderLine, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(if (modified) "${col.label}•" else col.label, fontSize = 10.sp, color = if (selected) TextInk else TextMuted)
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
                                            .background(if (active) Color(0xFF2D2D36) else BgChip)
                                            .border(1.dp, if (active) BorderActive else BorderLine, RoundedCornerShape(8.dp))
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
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${activeHslColor.label} · ${activeHslChannel.label}", fontSize = 11.sp, color = TextInk)
                                Text(if (valNow.roundToInt() > 0) "+${valNow.roundToInt()}" else "${valNow.roundToInt()}", fontSize = 11.sp, color = TextMuted)
                            }
                            Slider(
                                value = valNow,
                                onValueChange = { editState = editState.updateHsl(activeHslColor, activeHslChannel, it) },
                                valueRange = -100f..100f,
                                colors = SliderDefaults.colors(thumbColor = activeHslColor.chipColor, activeTrackColor = activeHslColor.chipColor, inactiveTrackColor = BorderLine)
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
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        WheelTarget.values().forEach { wt ->
                                            val selected = wt == activeWheel
                                            val mod = editState.getWheel(wt).isModified()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (selected) Color(0xFF2D2D36) else BgChip)
                                                    .border(1.dp, if (selected) BorderActive else BorderLine, RoundedCornerShape(8.dp))
                                                    .clickable { activeWheel = wt }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(if (mod) "${wt.label} •" else wt.label, fontSize = 11.sp, color = if (selected) TextInk else TextMuted)
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Sat: ${(currentWheel.amount * 100).roundToInt()}%", fontSize = 10.sp, color = TextMuted)
                                            if (currentWheel.isModified()) {
                                                Text(
                                                    text = "Nolkan",
                                                    fontSize = 10.sp,
                                                    color = AccentCrimson,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.clickable { editState = editState.updateWheel(activeWheel, WheelAdjustment()) }
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Luminance (${activeWheel.label})", fontSize = 11.sp, color = TextInk)
                                    val lVal = currentWheel.luminance.roundToInt()
                                    Text(if (lVal > 0) "+$lVal" else "$lVal", fontSize = 11.sp, color = TextMuted)
                                }
                                Slider(
                                    value = currentWheel.luminance,
                                    onValueChange = { editState = editState.updateWheel(activeWheel, currentWheel.copy(luminance = it)) },
                                    valueRange = -100f..100f,
                                    colors = SliderDefaults.colors(thumbColor = TextInk, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                    modifier = Modifier.height(28.dp)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Blending", fontSize = 10.sp, color = TextMuted)
                                            Text("${editState.wheelBlending.roundToInt()}", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = editState.wheelBlending,
                                            onValueChange = { editState = editState.copy(wheelBlending = it) },
                                            valueRange = 0f..100f,
                                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Balance", fontSize = 10.sp, color = TextMuted)
                                            val bVal = editState.wheelBalance.roundToInt()
                                            Text(if (bVal > 0) "+$bVal" else "$bVal", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = editState.wheelBalance,
                                            onValueChange = { editState = editState.copy(wheelBalance = it) },
                                            valueRange = -100f..100f,
                                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                }
                            }
                        }

                        EditorTab.DETAIL -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sharpen (Ketajaman)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                Text("${editState.sharpen.roundToInt()}", fontSize = 12.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.sharpen,
                                onValueChange = { editState = editState.copy(sharpen = it) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Clarity (Detail Lokal)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                                val cVal = editState.clarity.roundToInt()
                                Text(if (cVal > 0) "+$cVal" else "$cVal", fontSize = 12.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.clarity,
                                onValueChange = { editState = editState.copy(clarity = it) },
                                valueRange = -100f..100f,
                                colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine)
                            )
                        }

                        EditorTab.CROP -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AspectPreset.values().forEach { preset ->
                                    val selected = preset == editState.aspectPreset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFF2D2D36) else BgChip)
                                            .border(1.dp, if (selected) BorderActive else BorderLine, RoundedCornerShape(8.dp))
                                            .clickable { editState = editState.copy(aspectPreset = preset) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(preset.label, fontSize = 11.sp, color = if (selected) TextInk else TextMuted)
                                    }
                                }
                            }
                            if (editState.aspectPreset == AspectPreset.CUSTOM) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            detail = if (detectedExifRot != 0) "EXIF ${detectedExifRot}° + dirapikan" else "Disesuaikan ke orientasi tegak"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Auto Rotasi", fontSize = 11.sp, color = TextInk)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Putar Halus", fontSize = 11.sp, color = TextInk)
                                Text(String.format(Locale.US, "%.1f°", editState.fineRotationDeg), fontSize = 11.sp, color = TextMuted)
                            }
                            Slider(
                                value = editState.fineRotationDeg,
                                onValueChange = { editState = editState.copy(fineRotationDeg = it) },
                                valueRange = -45f..45f,
                                colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine)
                            )
                        }

                        EditorTab.MASK -> {
                            val activeLayer = editState.activeMaskEdit()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MaskTarget.values().forEach { t ->
                                        val active = editState.maskTarget == t
                                        val modified = if (t == MaskTarget.SUBJECT) editState.subjectMaskEdit.isModified() else editState.backgroundMaskEdit.isModified()
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) AccentCrimson else BgChip)
                                                .border(1.dp, if (active) AccentCrimson else BorderLine, RoundedCornerShape(8.dp))
                                                .clickable { editState = editState.copy(maskTarget = t) }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (modified) "${t.label} •" else t.label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color(0xFF0A0A0C) else TextInk
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val bmp = fullBitmap ?: return@OutlinedButton
                                            isSegmenting = true
                                            runSubjectSegmentation(
                                                bitmap = bmp,
                                                onSuccess = { mask ->
                                                    subjectMaskBitmap = mask
                                                    glRenderer.setSubjectMaskBitmap(mask)
                                                    isSegmenting = false
                                                    bannerState = ExportBannerState("Mask AI siap", "Layer Subjek & Latar tersimpan terpisah")
                                                },
                                                onError = { msg ->
                                                    isSegmenting = false
                                                    bannerState = ExportBannerState("Mask gagal", msg, isError = true)
                                                }
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1.2f)
                                    ) {
                                        Text(if (isSegmenting) "Deteksi..." else if (subjectMaskBitmap != null) "Ulang" else "Deteksi AI", fontSize = 11.sp, color = TextInk)
                                    }
                                }
                                if (subjectMaskBitmap != null) {
                                    var showMaskGuide by remember { mutableStateOf(false) }
                                    DisposableEffect(activeTab, editState.maskTarget, showMaskGuide) {
                                        glRenderer.maskOverlayMode = if (activeTab == EditorTab.MASK && showMaskGuide) {
                                            if (editState.maskTarget == MaskTarget.BACKGROUND) 2f else 1f
                                        } else {
                                            0f
                                        }
                                        onDispose { glRenderer.maskOverlayMode = 0f }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Panduan area ${editState.maskTarget.label}",
                                            fontSize = 10.sp,
                                            color = TextMuted
                                        )
                                        Text(
                                            if (showMaskGuide) "Sembunyikan" else "Intip Area",
                                            fontSize = 10.sp,
                                            color = if (showMaskGuide) AccentCrimson else TextInk,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (showMaskGuide) AccentCrimsonSoft else BgChip)
                                                .clickable { showMaskGuide = !showMaskGuide }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    listOf(
                                        Triple("Cahaya", activeLayer.exposure) { v: Float -> editState = editState.updateActiveMaskEdit { it.copy(exposure = v) } },
                                        Triple("Kontras", activeLayer.contrast) { v: Float -> editState = editState.updateActiveMaskEdit { it.copy(contrast = v) } },
                                        Triple("Saturasi", activeLayer.saturation) { v: Float -> editState = editState.updateActiveMaskEdit { it.copy(saturation = v) } },
                                        Triple("Warmth", activeLayer.warmth) { v: Float -> editState = editState.updateActiveMaskEdit { it.copy(warmth = v) } }
                                    ).forEach { (lbl, valF, onChg) ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("$lbl (${editState.maskTarget.label})", fontSize = 10.sp, color = TextMuted)
                                            Text("${valF.roundToInt()}", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = valF,
                                            onValueChange = onChg,
                                            valueRange = -100f..100f,
                                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                            modifier = Modifier.height(24.dp)
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Text(
                                            "Reset ${editState.maskTarget.label}",
                                            fontSize = 10.sp,
                                            color = TextMuted,
                                            modifier = Modifier.clickable {
                                                editState = editState.updateActiveMaskEdit { MaskLayerEdit() }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        EditorTab.PRESET -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            presetNameInput = ""
                                            showSavePresetDialog = true
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1.1f)
                                    ) {
                                        Text("+ Simpan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Scan QR", fontSize = 11.sp, color = TextInk)
                                    }
                                    OutlinedButton(
                                        onClick = { presetFilePicker.launch(arrayOf("*/*")) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Impor File", fontSize = 11.sp, color = TextInk)
                                    }
                                }

                                if (presets.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BgChip)
                                            .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Belum ada preset tersimpan", fontSize = 11.sp, color = TextMuted)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        presets.forEach { preset ->
                                            Column(
                                                modifier = Modifier
                                                    .width(126.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(BgChip)
                                                    .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        editState = EditState.fromJson(preset.stateJson)
                                                        bannerState = ExportBannerState("Preset diterapkan", preset.name)
                                                    }
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = preset.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "QR",
                                                        fontSize = 10.sp,
                                                        color = TextInk,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color(0xFF2B2B33))
                                                            .clickable { qrPresetToShare = preset }
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                    Text(
                                                        text = "File",
                                                        fontSize = 10.sp,
                                                        color = TextMuted,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color(0xFF23232A))
                                                            .clickable {
                                                                val ok = savePresetFileToDownloads(context, preset)
                                                                bannerState = if (ok) {
                                                                    ExportBannerState("File preset tersimpan", "Documents/ZXGrade")
                                                                } else {
                                                                    ExportBannerState("Gagal simpan file", "Coba lagi", isError = true)
                                                                }
                                                            }
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                    Text(
                                                        text = "×",
                                                        fontSize = 12.sp,
                                                        color = TextMuted,
                                                        modifier = Modifier
                                                            .clickable {
                                                                deletePreset(preset)
                                                                presets = listPresets(context)
                                                            }
                                                            .padding(horizontal = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EditorTab.AI -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AiTool.values().forEach { tool ->
                                    val active = tool == activeAiTool
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) Color(0xFF2D2D36) else BgChip)
                                            .border(1.dp, if (active) BorderActive else BorderLine, RoundedCornerShape(8.dp))
                                            .clickable { activeAiTool = tool }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(tool.label, fontSize = 11.sp, color = if (active) TextInk else TextMuted, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (activeAiTool == AiTool.BOKEH) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                                    BokehMode.values().forEach { bm ->
                                        val active = bm == editState.bokehMode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) BgChip else Color.Transparent)
                                                .border(1.dp, if (active) BorderActive else BorderLine, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    editState = editState.copy(bokehMode = bm)
                                                    if (bm == BokehMode.SUBJECT && subjectMaskBitmap == null && !isSegmenting) {
                                                        val src = geomPreview ?: previewSource
                                                        if (src != null) {
                                                            isSegmenting = true
                                                            aiProgressText = "Mendeteksi subjek (ML Kit)..."
                                                            runSubjectSegmentation(
                                                                bitmap = src,
                                                                onSuccess = { mask ->
                                                                    subjectMaskBitmap = mask
                                                                    activeVaultPhoto?.let { vp -> updateVaultMeta(vp, editState, mask) }
                                                                    glRenderer.setSubjectMaskBitmap(mask)
                                                                    glSurfaceView?.requestRender()
                                                                    if (editState.bokehStrength < 1f) {
                                                                        editState = editState.copy(bokehStrength = 55f)
                                                                    }
                                                                    isSegmenting = false
                                                                    bannerState = ExportBannerState("Subjek terdeteksi", "Atur kekuatan blur & feather di bawah")
                                                                },
                                                                onError = { err ->
                                                                    isSegmenting = false
                                                                    editState = editState.copy(bokehMode = BokehMode.RADIAL)
                                                                    bannerState = ExportBannerState("AI Bokeh gagal", err, isError = true)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(bm.label, fontSize = 10.sp, color = if (active) TextInk else TextMuted, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                        }
                                    }
                                }

                                if (editState.bokehMode == BokehMode.SUBJECT) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (subjectMaskBitmap != null) "Mask subjek siap" else "Subjek belum dideteksi",
                                            fontSize = 10.sp,
                                            color = if (subjectMaskBitmap != null) AccentGreen else TextMuted
                                        )
                                        Text(
                                            text = if (isSegmenting) "Memproses..." else "Deteksi Ulang",
                                            fontSize = 10.sp,
                                            color = AccentCrimson,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable(enabled = !isSegmenting) {
                                                val src = geomPreview ?: previewSource ?: return@clickable
                                                isSegmenting = true
                                                aiProgressText = "Mendeteksi subjek (ML Kit)..."
                                                runSubjectSegmentation(
                                                    bitmap = src,
                                                    onSuccess = { mask ->
                                                        subjectMaskBitmap = mask
                                                        activeVaultPhoto?.let { vp -> updateVaultMeta(vp, editState, mask) }
                                                        glRenderer.setSubjectMaskBitmap(mask)
                                                        glSurfaceView?.requestRender()
                                                        if (editState.bokehStrength < 1f) {
                                                            editState = editState.copy(bokehStrength = 55f)
                                                        }
                                                        isSegmenting = false
                                                        bannerState = ExportBannerState("Subjek terdeteksi", "Atur kekuatan blur & feather di bawah")
                                                    },
                                                    onError = { err ->
                                                        isSegmenting = false
                                                        bannerState = ExportBannerState("AI Bokeh gagal", err, isError = true)
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (editState.bokehMode == BokehMode.SUBJECT) "Kekuatan Bokeh" else "Kekuatan Bokeh (ketuk foto utk fokus)", fontSize = 11.sp, color = TextInk)
                                    Text("${editState.bokehStrength.roundToInt()}%", fontSize = 11.sp, color = TextMuted)
                                }
                                Slider(
                                    value = editState.bokehStrength,
                                    onValueChange = { editState = editState.copy(bokehStrength = it) },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                    modifier = Modifier.height(28.dp)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (editState.bokehMode == BokehMode.RADIAL) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Radius Fokus", fontSize = 10.sp, color = TextMuted)
                                                Text("${editState.bokehRadius.roundToInt()}%", fontSize = 10.sp, color = TextInk)
                                            }
                                            Slider(
                                                value = editState.bokehRadius,
                                                onValueChange = { editState = editState.copy(bokehRadius = it) },
                                                valueRange = 10f..75f,
                                                colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                                modifier = Modifier.height(26.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Feather (Kehalusan Tepi)", fontSize = 10.sp, color = TextMuted)
                                            Text("${editState.bokehFeather.roundToInt()}%", fontSize = 10.sp, color = TextInk)
                                        }
                                        Slider(
                                            value = editState.bokehFeather,
                                            onValueChange = { editState = editState.copy(bokehFeather = it) },
                                            valueRange = 5f..70f,
                                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                }
                            } else {
                                Text("Usap objek di foto yang ingin dihapus, lalu tekan Terapkan.", fontSize = 11.sp, color = TextMuted)
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Ukuran Kuas", fontSize = 11.sp, color = TextInk)
                                    Text("${(brushSizeNorm * 100).roundToInt()}", fontSize = 11.sp, color = TextMuted)
                                }
                                Slider(
                                    value = brushSizeNorm,
                                    onValueChange = { brushSizeNorm = it },
                                    valueRange = 0.02f..0.14f,
                                    colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                                    modifier = Modifier.height(28.dp)
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (eraseMaskPoints.isNotEmpty()) {
                                                eraseMaskPoints = emptyList()
                                            } else if (undoBitmap != null) {
                                                val restored = undoBitmap!!
                                                undoBitmap = null
                                                fullBitmap = restored
                                                val prev = makePreviewBitmap(restored, 1280)
                                                previewSource = prev
                                                geomPreview = prev
                                                glRenderer.setBitmap(prev)
                                                glSurfaceView?.requestRender()
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (eraseMaskPoints.isNotEmpty()) "Bersihkan" else "Undo", fontSize = 11.sp, color = TextInk)
                                    }
                                    Button(
                                        enabled = eraseMaskPoints.isNotEmpty() && !isProcessingAi,
                                        onClick = {
                                            val src = fullBitmap ?: return@Button
                                            val pts = eraseMaskPoints
                                            isProcessingAi = true
                                            scope.launch {
                                                val erased = withContext(Dispatchers.Default) {
                                                    // Run on working image (up to 1600px for crisp & fast result)
                                                    val work = makePreviewBitmap(src, 1600)
                                                    applySpotErase(work, pts)
                                                }
                                                undoBitmap = src
                                                fullBitmap = erased
                                                val prev = makePreviewBitmap(erased, 1280)
                                                previewSource = prev
                                                geomPreview = prev
                                                eraseMaskPoints = emptyList()
                                                subjectMaskBitmap = null
                                                glRenderer.setSubjectMaskBitmap(null)
                                                glRenderer.setBitmap(prev)
                                                glSurfaceView?.requestRender()
                                                isProcessingAi = false
                                                bannerState = ExportBannerState(
                                                    title = "Objek dihapus",
                                                    detail = "Tekan Simpan untuk menyimpan perubahan ke Koleksi"
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Terapkan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Banner notification
        AnimatedVisibility(
            visible = bannerState != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            bannerState?.let { banner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderActive, RoundedCornerShape(12.dp))
                        .clickable { bannerState = null }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (banner.isError) AccentCrimson else AccentGreen))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(banner.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                        Text(banner.detail, fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }

        // Delete vault photo confirmation
        if (photoToDelete != null) {
            val target = photoToDelete!!
            AlertDialog(
                onDismissRequest = { photoToDelete = null },
                containerColor = BgSurface,
                title = { Text("Hapus foto dari koleksi?", color = TextInk, fontSize = 16.sp) },
                text = { Text("Foto ini hanya tersimpan di dalam aplikasi dan akan dihapus permanen.", color = TextMuted, fontSize = 12.sp) },
                confirmButton = {
                    Button(
                        onClick = {
                            deleteVaultPhoto(target)
                            vaultPhotos = listVaultPhotos(context)
                            photoToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson)
                    ) { Text("Hapus", color = Color(0xFF0A0A0C)) }
                },
                dismissButton = {
                    TextButton(onClick = { photoToDelete = null }) { Text("Batal", color = TextInk) }
                }
            )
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
                    Text("Ekspor ke Galeri", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Sumber: ${currentBitmap.width} × ${currentBitmap.height} px", fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Format file", fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.values().forEach { fmt ->
                            val active = fmt == selectedFormat
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) Color(0xFF2D2D36) else BgChip)
                                    .border(1.dp, if (active) BorderActive else BorderLine, RoundedCornerShape(10.dp))
                                    .clickable { selectedFormat = fmt }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(fmt.label, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, color = if (active) TextInk else TextMuted)
                            }
                        }
                    }

                    if (selectedFormat != ExportFormat.PNG) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Kualitas kompresi", fontSize = 12.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(80, 90, 100).forEach { q ->
                                val active = q == selectedQuality
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color(0xFF2D2D36) else BgChip)
                                        .border(1.dp, if (active) BorderActive else BorderLine, RoundedCornerShape(10.dp))
                                        .clickable { selectedQuality = q }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$q%", fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, color = if (active) TextInk else TextMuted)
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("PNG disimpan tanpa kompresi (lossless).", fontSize = 11.sp, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Lokasi: Pictures/ZXGrade", fontSize = 11.sp, color = TextMuted)

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showExportDialog = false }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Text("Batal", fontSize = 13.sp, color = TextInk)
                        }
                        Button(
                            onClick = {
                                showExportDialog = false
                                isExporting = true
                                scope.launch {
                                    exportStage = "Memproses gambar..."
                                    val result = withContext(Dispatchers.Default) {
                                        renderAndSaveImage(context, currentBitmap, editState, selectedFormat, selectedQuality, subjectMaskBitmap)
                                    }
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
                        ) { Text("Ekspor", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C)) }
                    }
                }
            }
        }

        // Save Preset Dialog
        if (showSavePresetDialog) {
            Dialog(onDismissRequest = { showSavePresetDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text("Simpan Preset", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextInk)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Simpan seluruh setelan warna, HSL, wheel, dan detail saat ini.", fontSize = 11.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        label = { Text("Nama preset", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showSavePresetDialog = false }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Text("Batal", fontSize = 13.sp, color = TextInk)
                        }
                        Button(
                            onClick = {
                                val saved = savePreset(context, presetNameInput, editState)
                                presets = listPresets(context)
                                showSavePresetDialog = false
                                bannerState = ExportBannerState("Preset disimpan", saved.name)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simpan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                        }
                    }
                }
            }
        }

        // Share Preset QR Dialog
        if (qrPresetToShare != null) {
            val targetPreset = qrPresetToShare!!
            val payload = remember(targetPreset.id) { encodePresetPayload(targetPreset) }
            val brandLogoBmp = remember { BitmapFactory.decodeResource(context.resources, R.drawable.zx_logo) }
            val qrBmp = remember(payload, targetPreset.name) { generateQrBitmap(payload, 560, targetPreset.name, brandLogoBmp) }
            Dialog(onDismissRequest = { qrPresetToShare = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(targetPreset.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Scan pakai fitur 'Scan QR' di ZX Grade", fontSize = 11.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(14.dp))
                    if (qrBmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = "QR Preset",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text("Preset terlalu panjang untuk QR code. Gunakan tombol File (.zxg.json).", fontSize = 11.sp, color = TextMuted)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("ZXGrade Preset", payload))
                                bannerState = ExportBannerState("Kode preset disalin", targetPreset.name)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Salin Kode", fontSize = 11.sp, color = TextInk)
                        }
                        if (qrBmp != null) {
                            Button(
                                onClick = {
                                    val ok = saveQrToGallery(context, qrBmp, targetPreset.name)
                                    qrPresetToShare = null
                                    bannerState = if (ok) {
                                        ExportBannerState("QR disimpan", "Pictures/ZXGrade/QR")
                                    } else {
                                        ExportBannerState("Gagal simpan QR", "Coba lagi", isError = true)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Simpan QR", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A0A0C))
                            }
                        }
                    }
                }
            }
        }

        // Studio opening splash animation (single-stage seamless with Theme.ZXGrade)
        if (showSplash) {
            val reticleAlpha = remember { Animatable(0f) }
            val logoAlpha = remember { Animatable(0f) }
            val logoScale = remember { Animatable(0.90f) }
            val logoOffsetY = remember { Animatable(18f) }
            val barFraction = remember { Animatable(0f) }
            val subAlpha = remember { Animatable(0f) }
            val screenAlpha = remember { Animatable(1f) }

            LaunchedEffect(Unit) {
                reticleAlpha.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                logoAlpha.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
                logoScale.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
                logoOffsetY.animateTo(0f, animationSpec = tween(380, easing = FastOutSlowInEasing))
                barFraction.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
                subAlpha.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                kotlinx.coroutines.delay(340)
                screenAlpha.animateTo(0f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                showSplash = false
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = screenAlpha.value }
                    .background(Color(0xFF121214)),
                contentAlignment = Alignment.Center
            ) {
                // Subtle viewfinder focus reticle corners
                Canvas(
                    modifier = Modifier
                        .size(220.dp)
                        .graphicsLayer { alpha = reticleAlpha.value * 0.42f }
                ) {
                    val arm = 22.dp.toPx()
                    val strokeW = 1.2.dp.toPx()
                    val c = Color(0xFF8E8E9B)
                    // Top-left
                    drawLine(c, Offset(0f, 0f), Offset(arm, 0f), strokeW)
                    drawLine(c, Offset(0f, 0f), Offset(0f, arm), strokeW)
                    // Top-right
                    drawLine(c, Offset(size.width, 0f), Offset(size.width - arm, 0f), strokeW)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, arm), strokeW)
                    // Bottom-left
                    drawLine(c, Offset(0f, size.height), Offset(arm, size.height), strokeW)
                    drawLine(c, Offset(0f, size.height), Offset(0f, size.height - arm), strokeW)
                    // Bottom-right
                    drawLine(c, Offset(size.width, size.height), Offset(size.width - arm, size.height), strokeW)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - arm), strokeW)
                    // Subtle center crosshair dot
                    drawCircle(Color(0xFFB31E2D).copy(alpha = 0.65f), radius = 1.8.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f + 56.dp.toPx()))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        translationY = logoOffsetY.value
                    }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.zx_logo),
                        contentDescription = "ZX Grade",
                        modifier = Modifier.width(82.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .width((58 * barFraction.value).dp)
                            .height(2.dp)
                            .background(Color(0xFFB31E2D))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "GRADE",
                        fontSize = 11.sp,
                        letterSpacing = 5.sp,
                        color = TextInk.copy(alpha = 0.9f * subAlpha.value),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "STUDIO COLOR ENGINE",
                        fontSize = 8.sp,
                        letterSpacing = 2.5.sp,
                        color = TextMuted.copy(alpha = 0.72f * subAlpha.value)
                    )
                }
            }
        }

        // Manual Camera2 overlay (JPG & DNG directly into internal Vault!)
        if (showCamera) {
            ZxManualCameraScreen(
                onClose = { showCamera = false },
                onCaptured = { savedId, isRaw ->
                    vaultPhotos = listVaultPhotos(context)
                    showCamera = false
                    val tag = if (isRaw) "DNG (RAW)" else "JPG"
                    bannerState = ExportBannerState("Foto $tag disimpan ke Koleksi", "Ketuk foto untuk mulai mengedit ($savedId)")
                },
                onError = { msg ->
                    bannerState = ExportBannerState("Kamera", msg, isError = true)
                }
            )
        }

        // Processing overlay (Export or AI Erase)
        if (isExporting || isProcessingAi || isSegmenting) {
            Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = AccentCrimson, trackColor = BorderLine, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(when { isSegmenting -> aiProgressText; isProcessingAi -> "Menghapus objek..."; else -> "Memproses ekspor..." }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                    if (!isProcessingAi && exportStage.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(exportStage, fontSize = 12.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}


// =========================================================================
// MANUAL CAMERA2 SCREEN (JPG & DNG DIRECT TO INTERNAL VAULT)
// =========================================================================

private enum class CamFormat(val label: String) {
    JPG("JPG"),
    DNG("DNG")
}

private enum class CamRatio(val label: String, val aspectFloat: Float) {
    R3_4("3:4", 3f / 4f),
    R1_1("1:1", 1f),
    R9_16("9:16", 9f / 16f)
}

private fun cropBitmapToRatio(bmp: Bitmap, ratio: CamRatio): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return bmp
    val targetAspect = ratio.aspectFloat
    val currentAspect = w.toFloat() / h.toFloat()
    if (kotlin.math.abs(currentAspect - targetAspect) < 0.01f) return bmp
    return if (currentAspect > targetAspect) {
        val newW = (h * targetAspect).roundToInt().coerceIn(1, w)
        val x = (w - newW) / 2
        val cropped = Bitmap.createBitmap(bmp, x, 0, newW, h)
        if (cropped !== bmp) bmp.recycle()
        cropped
    } else {
        val newH = (w / targetAspect).roundToInt().coerceIn(1, h)
        val y = (h - newH) / 2
        val cropped = Bitmap.createBitmap(bmp, 0, y, w, newH)
        if (cropped !== bmp) bmp.recycle()
        cropped
    }
}

private fun configureTextureViewTransform(view: TextureView, bufW: Int, bufH: Int) {
    val vw = view.width.toFloat()
    val vh = view.height.toFloat()
    if (vw <= 0f || vh <= 0f || bufW <= 0 || bufH <= 0) return
    // Camera buffer in portrait is rotated: effective displayed aspect is bufH / bufW
    val effAspect = bufH.toFloat() / bufW.toFloat()
    val viewAspect = vw / vh
    val sx: Float
    val sy: Float
    if (effAspect > viewAspect) {
        // Buffer wider than view -> fill height, crop width evenly
        sx = effAspect / viewAspect
        sy = 1f
    } else {
        // Buffer taller than view -> fill width, crop height evenly
        sx = 1f
        sy = viewAspect / effAspect
    }
    val matrix = android.graphics.Matrix()
    matrix.setScale(sx, sy, vw / 2f, vh / 2f)
    view.setTransform(matrix)
}

private enum class CamWbPreset(val label: String, val kelvin: Int?) {
    AUTO("AWB", null),
    K3000("3000K", 3000),
    K4000("4000K", 4000),
    K5000("5000K", 5000),
    K6000("6000K", 6000),
    K7000("7000K", 7000)
}
private fun kelvinToRggbGains(kelvin: Int): RggbChannelVector {
    val t = ((kelvin.coerceIn(2500, 8500) - 5000f) / 2500f)
    val r = (1.60f + t * 0.45f).coerceIn(1.0f, 2.6f)
    val b = (1.60f - t * 0.48f).coerceIn(1.0f, 2.6f)
    return RggbChannelVector(r, 1.0f, 1.0f, b)
}

@SuppressLint("MissingPermission")
@Composable
private fun ZxManualCameraScreen(
    onClose: () -> Unit,
    onCaptured: (String, Boolean) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val camManager = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }

    var cameraId by remember { mutableStateOf<String?>(null) }
    var rawSupported by remember { mutableStateOf(false) }
    var isoRange by remember { mutableStateOf<Range<Int>?>(null) }
    var exposureRange by remember { mutableStateOf<Range<Long>?>(null) }
    var minFocusDist by remember { mutableStateOf(0f) }
    var evRange by remember { mutableStateOf<Range<Int>?>(null) }
    var sensorOrientation by remember { mutableStateOf(90) }

    var selectedFormat by remember { mutableStateOf(CamFormat.JPG) }
    var selectedRatio by remember { mutableStateOf(CamRatio.R3_4) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var previewBufW by remember { mutableStateOf(1280) }
    var previewBufH by remember { mutableStateOf(960) }
    var manualAe by remember { mutableStateOf(false) }
    var isoValue by remember { mutableStateOf(200f) }
    var shutterIdx by remember { mutableStateOf(4) }
    var evStep by remember { mutableStateOf(0) }
    var manualFocus by remember { mutableStateOf(false) }
    var focusNorm by remember { mutableStateOf(0.5f) }
    var wbPreset by remember { mutableStateOf(CamWbPreset.AUTO) }
    var zoomRatio by remember { mutableStateOf(1.0f) }
    var activeControl by remember { mutableStateOf("ISO") }
    var isCapturing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }

    val shutterOptions = remember {
        listOf(
            "1/4000" to 250_000L,
            "1/1000" to 1_000_000L,
            "1/500" to 2_000_000L,
            "1/250" to 4_000_000L,
            "1/125" to 8_000_000L,
            "1/60" to 16_666_667L,
            "1/30" to 33_333_333L,
            "1/15" to 66_666_667L,
            "1/8" to 125_000_000L,
            "1/4" to 250_000_000L,
            "1/2" to 500_000_000L,
            "1s" to 1_000_000_000L
        )
    }

    var cameraDeviceRef by remember { mutableStateOf<CameraDevice?>(null) }
    var captureSessionRef by remember { mutableStateOf<CameraCaptureSession?>(null) }
    var previewSurfaceRef by remember { mutableStateOf<Surface?>(null) }
    var jpegReaderRef by remember { mutableStateOf<ImageReader?>(null) }
    var rawReaderRef by remember { mutableStateOf<ImageReader?>(null) }
    var bgThreadRef by remember { mutableStateOf<HandlerThread?>(null) }
    var bgHandlerRef by remember { mutableStateOf<Handler?>(null) }

    var pendingCaptureId by remember { mutableStateOf<String?>(null) }
    var pendingRawResult by remember { mutableStateOf<TotalCaptureResult?>(null) }
    var pendingRawImage by remember { mutableStateOf<android.media.Image?>(null) }
    var pendingJpegBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun applyRequestParams(builder: CaptureRequest.Builder) {
        builder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
        val z = zoomRatio.coerceAtLeast(1.0f)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, z)
        } else {
            val cid = cameraId
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val chars = if (cid != null) runCatching { camManager?.getCameraCharacteristics(cid) }.getOrNull() else null
            val activeArray = chars?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            if (activeArray != null) {
                val cw = (activeArray.width() / z).roundToInt().coerceAtLeast(1)
                val ch = (activeArray.height() / z).roundToInt().coerceAtLeast(1)
                val cx = activeArray.centerX()
                val cy = activeArray.centerY()
                builder.set(
                    CaptureRequest.SCALER_CROP_REGION,
                    android.graphics.Rect(cx - cw / 2, cy - ch / 2, cx + cw / 2, cy + ch / 2)
                )
            }
        }

        val manualK = wbPreset.kelvin
        if (manualK == null) {
            builder.set(CaptureRequest.CONTROL_AWB_MODE, CameraMetadata.CONTROL_AWB_MODE_AUTO)
        } else {
            builder.set(CaptureRequest.CONTROL_AWB_MODE, CameraMetadata.CONTROL_AWB_MODE_OFF)
            builder.set(CaptureRequest.COLOR_CORRECTION_MODE, CameraMetadata.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX)
            builder.set(CaptureRequest.COLOR_CORRECTION_GAINS, kelvinToRggbGains(manualK))
        }
        if (manualAe) {
            builder.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_OFF)
            val iso = isoRange?.let { isoValue.roundToInt().coerceIn(it.lower, it.upper) } ?: 200
            val expRaw = shutterOptions.getOrNull(shutterIdx)?.second ?: 8_000_000L
            val exp = exposureRange?.let { expRaw.coerceIn(it.lower, it.upper) } ?: expRaw
            builder.set(CaptureRequest.SENSOR_SENSITIVITY, iso)
            builder.set(CaptureRequest.SENSOR_EXPOSURE_TIME, exp)
        } else {
            builder.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_ON)
            evRange?.let { r ->
                builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, evStep.coerceIn(r.lower, r.upper))
            }
        }
        if (manualFocus && minFocusDist > 0f) {
            builder.set(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_OFF)
            builder.set(CaptureRequest.LENS_FOCUS_DISTANCE, focusNorm * minFocusDist)
        } else {
            builder.set(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        }
    }

    fun updatePreview() {
        val dev = cameraDeviceRef ?: return
        val session = captureSessionRef ?: return
        val surf = previewSurfaceRef ?: return
        val handler = bgHandlerRef ?: return
        try {
            val req = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surf)
                applyRequestParams(this)
            }
            session.setRepeatingRequest(req.build(), null, handler)
        } catch (_: Exception) {}
    }

    fun tryFinalizeRawCapture() {
        val id = pendingCaptureId ?: return
        val rawImg = pendingRawImage ?: return
        val result = pendingRawResult ?: return
        val cid = cameraId ?: return
        val jpegBytes = pendingJpegBytes
        pendingCaptureId = null
        pendingRawImage = null
        pendingRawResult = null
        pendingJpegBytes = null

        try {
            val dir = getVaultDir(context)
            val dngFile = File(dir, "$id.dng")
            val chars = camManager.getCameraCharacteristics(cid)
            DngCreator(chars, result).use { dngCreator ->
                FileOutputStream(dngFile).use { out ->
                    dngCreator.writeImage(out, rawImg)
                }
            }
            rawImg.close()

            // Save fast preview JPG + thumb + meta inside Vault so it opens instantly in editor
            val previewBmp = if (jpegBytes != null) {
                val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                val rot = android.graphics.Matrix().apply { postRotate(sensorOrientation.toFloat()) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, rot, true)
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else null

            if (previewBmp != null) {
                val finalBmp = cropBitmapToRatio(previewBmp, selectedRatio)
                savePhotoToVault(context, id, finalBmp, EditState())
                finalBmp.recycle()
            }
            isCapturing = false
            onCaptured(id, true)
        } catch (e: Exception) {
            try { rawImg.close() } catch (_: Exception) {}
            isCapturing = false
            onError("Gagal simpan DNG: ${e.message}")
        }
    }

    fun triggerCapture() {
        val dev = cameraDeviceRef ?: return
        val session = captureSessionRef ?: return
        val handler = bgHandlerRef ?: return
        if (isCapturing) return
        isCapturing = true
        val newId = "cam_${System.currentTimeMillis()}"
        pendingCaptureId = newId
        pendingRawImage = null
        pendingRawResult = null
        pendingJpegBytes = null
        statusText = if (selectedFormat == CamFormat.DNG) "Menyimpan DNG..." else "Memotret..."

        try {
            val req = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                applyRequestParams(this)
                jpegReaderRef?.surface?.let { addTarget(it) }
                if (selectedFormat == CamFormat.DNG && rawSupported) {
                    rawReaderRef?.surface?.let { addTarget(it) }
                }
                set(CaptureRequest.JPEG_QUALITY, 95.toByte())
            }
            session.capture(req.build(), object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(s: CameraCaptureSession, r: CaptureRequest, res: TotalCaptureResult) {
                    if (selectedFormat == CamFormat.DNG && rawSupported) {
                        pendingRawResult = res
                        tryFinalizeRawCapture()
                    }
                }
            }, handler)
        } catch (e: Exception) {
            isCapturing = false
            statusText = ""
            onError("Gagal memotret: ${e.message}")
        }
    }

    LaunchedEffect(Unit) {
        val chosen = camManager.cameraIdList.firstOrNull { id ->
            val c = camManager.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: camManager.cameraIdList.firstOrNull()
        if (chosen == null) {
            onError("Kamera belakang tidak ditemukan")
            onClose()
            return@LaunchedEffect
        }
        cameraId = chosen
        val chars = camManager.getCameraCharacteristics(chosen)
        val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: IntArray(0)
        rawSupported = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
        isoRange = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        exposureRange = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        minFocusDist = chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
        evRange = chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
        sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        isoRange?.let { isoValue = (200).coerceIn(it.lower, it.upper).toFloat() }
    }

    LaunchedEffect(manualAe, isoValue, shutterIdx, evStep, manualFocus, focusNorm, wbPreset, zoomRatio) {
        updatePreview()
    }

    LaunchedEffect(selectedRatio, previewBufW, previewBufH) {
        textureViewRef?.post {
            textureViewRef?.let { configureTextureViewTransform(it, previewBufW, previewBufH) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { captureSessionRef?.close() } catch (_: Exception) {}
            try { cameraDeviceRef?.close() } catch (_: Exception) {}
            try { jpegReaderRef?.close() } catch (_: Exception) {}
            try { rawReaderRef?.close() } catch (_: Exception) {}
            try { bgThreadRef?.quitSafely() } catch (_: Exception) {}
        }
    }

    BackHandler { onClose() }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Aspect-ratio-locked viewfinder container (prevents vertical stretching!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 56.dp, bottom = 186.dp),
            contentAlignment = Alignment.Center
        ) {
            if (cameraId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(selectedRatio.aspectFloat, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                textureViewRef = this
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                        val cid = cameraId ?: return
                                        val thread = HandlerThread("ZXCamThread").apply { start() }
                                        val handler = Handler(thread.looper)
                                        bgThreadRef = thread
                                        bgHandlerRef = handler

                                        val chars = camManager.getCameraCharacteristics(cid)
                                        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return
                                        val jpegSizes = map.getOutputSizes(ImageFormat.JPEG) ?: arrayOf(Size(1920, 1080))
                                        val bestJpeg = jpegSizes.maxByOrNull { it.width * it.height } ?: Size(1920, 1080)
                                        val jpegReader = ImageReader.newInstance(bestJpeg.width, bestJpeg.height, ImageFormat.JPEG, 2)
                                        jpegReader.setOnImageAvailableListener({ reader ->
                                            val img = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                                            val buf = img.planes[0].buffer
                                            val bytes = ByteArray(buf.remaining())
                                            buf.get(bytes)
                                            img.close()

                                            if (selectedFormat == CamFormat.DNG && rawSupported) {
                                                pendingJpegBytes = bytes
                                                tryFinalizeRawCapture()
                                            } else {
                                                val id = pendingCaptureId ?: "cam_${System.currentTimeMillis()}"
                                                pendingCaptureId = null
                                                try {
                                                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                                    val rot = android.graphics.Matrix().apply { postRotate(sensorOrientation.toFloat()) }
                                                    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, rot, true)
                                                    if (rotated !== decoded) decoded.recycle()
                                                    val finalBmp = cropBitmapToRatio(rotated, selectedRatio)
                                                    savePhotoToVault(context, id, finalBmp, EditState())
                                                    finalBmp.recycle()
                                                    isCapturing = false
                                                    onCaptured(id, false)
                                                } catch (e: Exception) {
                                                    isCapturing = false
                                                    onError("Gagal simpan JPG: ${e.message}")
                                                }
                                            }
                                        }, handler)
                                        jpegReaderRef = jpegReader

                                        val targets = mutableListOf<Surface>()
                                        val pSizes = map.getOutputSizes(SurfaceTexture::class.java)
                                        val chosenPreview = pSizes
                                            ?.filter { it.width in 960..1920 && kotlin.math.abs((it.width.toFloat() / it.height) - (4f / 3f)) < 0.05f }
                                            ?.maxByOrNull { it.width * it.height }
                                            ?: Size(1280, 960)
                                        previewBufW = chosenPreview.width
                                        previewBufH = chosenPreview.height
                                        st.setDefaultBufferSize(chosenPreview.width, chosenPreview.height)
                                        post { configureTextureViewTransform(this@apply, chosenPreview.width, chosenPreview.height) }

                                        val previewSurf = Surface(st)
                                        previewSurfaceRef = previewSurf
                                        targets.add(previewSurf)
                                        targets.add(jpegReader.surface)

                                        if (rawSupported) {
                                            val rawSizes = map.getOutputSizes(ImageFormat.RAW_SENSOR)
                                            val bestRaw = rawSizes?.maxByOrNull { it.width * it.height }
                                            if (bestRaw != null) {
                                                val rReader = ImageReader.newInstance(bestRaw.width, bestRaw.height, ImageFormat.RAW_SENSOR, 2)
                                                rReader.setOnImageAvailableListener({ reader ->
                                                    val img = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                                                    pendingRawImage = img
                                                    tryFinalizeRawCapture()
                                                }, handler)
                                                rawReaderRef = rReader
                                                targets.add(rReader.surface)
                                            }
                                        }

                                        camManager.openCamera(cid, object : CameraDevice.StateCallback() {
                                            override fun onOpened(camera: CameraDevice) {
                                                cameraDeviceRef = camera
                                                camera.createCaptureSession(targets, object : CameraCaptureSession.StateCallback() {
                                                    override fun onConfigured(session: CameraCaptureSession) {
                                                        captureSessionRef = session
                                                        updatePreview()
                                                    }
                                                    override fun onConfigureFailed(session: CameraCaptureSession) {
                                                        onError("Gagal konfigurasi sesi kamera")
                                                    }
                                                }, handler)
                                            }
                                            override fun onDisconnected(camera: CameraDevice) { camera.close() }
                                            override fun onError(camera: CameraDevice, error: Int) {
                                                camera.close()
                                                onError("Error kamera ($error)")
                                            }
                                        }, handler)
                                    }
                                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                                        configureTextureViewTransform(this@apply, previewBufW, previewBufH)
                                    }
                                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                                }
                            }
                        },
                        update = { view ->
                            textureViewRef = view
                            view.post { configureTextureViewTransform(view, previewBufW, previewBufH) }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Floating Zoom Pill (standard camera app position at bottom-center of viewfinder)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1f, 2f, 3f, 5f).forEach { zPreset ->
                    val active = kotlin.math.abs(zoomRatio - zPreset) < 0.15f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) Color.White else Color.Transparent)
                            .clickable { zoomRatio = zPreset }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (active) String.format(java.util.Locale.US, "%.1fx", zoomRatio) else "${zPreset.toInt()}x",
                            fontSize = 11.sp,
                            color = if (active) Color(0xFF0A0A0C) else Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Top Bar (Close + JPG/DNG Format Toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "← Tutup",
                fontSize = 13.sp,
                color = TextInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E1E24))
                    .clickable { onClose() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            // Ratio selector chips
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CamRatio.values().forEach { r ->
                    val active = r == selectedRatio
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) Color(0xFF2B2B34) else Color.Transparent)
                            .border(1.dp, if (active) BorderActive else Color.Transparent, RoundedCornerShape(7.dp))
                            .clickable { selectedRatio = r }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = r.label,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) TextInk else TextMuted
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CamFormat.values().forEach { fmt ->
                    val enabled = fmt == CamFormat.JPG || rawSupported
                    val active = fmt == selectedFormat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) AccentCrimson else Color(0xFF1E1E24))
                            .border(1.dp, if (active) AccentCrimson else BorderLine, RoundedCornerShape(8.dp))
                            .clickable(enabled = enabled) { selectedFormat = fmt }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (fmt == CamFormat.DNG && !rawSupported) "DNG (N/A)" else fmt.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                active -> Color(0xFF0A0A0C)
                                !enabled -> TextMuted.copy(alpha = 0.45f)
                                else -> TextInk
                            }
                        )
                    }
                }
            }
        }

        // Bottom Manual Controls + Shutter Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color(0xFF0A0A0C).copy(alpha = 0.88f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Parameter tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("ISO", "S", "EV", "AF/MF", "WB").forEach { key ->
                    val active = activeControl == key
                    Text(
                        text = key,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) TextInk else TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) Color(0xFF282830) else Color.Transparent)
                            .clickable { activeControl = key }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Active manual control slider / chips
            when (activeControl) {
                "ISO" -> {
                    val range = isoRange
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (manualAe) "ISO ${isoValue.roundToInt()}" else "ISO Auto", fontSize = 11.sp, color = TextInk)
                        Text(if (manualAe) "Kembali Auto" else "Manual", fontSize = 10.sp, color = AccentCrimson, modifier = Modifier.clickable { manualAe = !manualAe })
                    }
                    if (manualAe && range != null) {
                        Slider(
                            value = isoValue.coerceIn(range.lower.toFloat(), range.upper.toFloat()),
                            onValueChange = { isoValue = it },
                            valueRange = range.lower.toFloat()..range.upper.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
                "S" -> {
                    val label = shutterOptions.getOrNull(shutterIdx)?.first ?: "1/125"
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (manualAe) "Shutter $label" else "Shutter Auto", fontSize = 11.sp, color = TextInk)
                        Text(if (manualAe) "Kembali Auto" else "Manual", fontSize = 10.sp, color = AccentCrimson, modifier = Modifier.clickable { manualAe = !manualAe })
                    }
                    if (manualAe) {
                        Slider(
                            value = shutterIdx.toFloat(),
                            onValueChange = { shutterIdx = it.roundToInt().coerceIn(0, shutterOptions.lastIndex) },
                            valueRange = 0f..shutterOptions.lastIndex.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
                "EV" -> {
                    val r = evRange ?: Range(-4, 4)
                    Text("Kompensasi EV: ${if (evStep > 0) "+$evStep" else "$evStep"}", fontSize = 11.sp, color = TextInk)
                    Slider(
                        value = evStep.toFloat(),
                        onValueChange = {
                            manualAe = false
                            evStep = it.roundToInt().coerceIn(r.lower, r.upper)
                        },
                        valueRange = r.lower.toFloat()..r.upper.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                        modifier = Modifier.height(28.dp)
                    )
                }
                "AF/MF" -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (manualFocus) "Fokus Manual (${(focusNorm * 100).roundToInt()}%)" else "Fokus Otomatis (AF)", fontSize = 11.sp, color = TextInk)
                        Text(if (manualFocus) "Auto AF" else "Manual MF", fontSize = 10.sp, color = AccentCrimson, modifier = Modifier.clickable { manualFocus = !manualFocus })
                    }
                    if (manualFocus) {
                        Slider(
                            value = focusNorm,
                            onValueChange = { focusNorm = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
                "WB" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        CamWbPreset.values().forEach { p ->
                            val active = p == wbPreset
                            Text(
                                text = p.label,
                                fontSize = 11.sp,
                                color = if (active) Color(0xFF0A0A0C) else TextInk,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) AccentCrimson else Color(0xFF222229))
                                    .clickable { wbPreset = p }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Shutter Row
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(3.dp, if (isCapturing) TextMuted else TextInk, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(TextInk)
                        .clickable(enabled = !isCapturing) { triggerCapture() }
                )
                if (statusText.isNotEmpty()) {
                    Text(statusText, fontSize = 10.sp, color = TextMuted, modifier = Modifier.align(Alignment.CenterStart))
                }
                Text(
                    text = if (selectedFormat == CamFormat.DNG) "RAW -> Koleksi" else "JPG -> Koleksi",
                    fontSize = 9.sp,
                    color = TextMuted,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
private fun ZxEditorTabBody(
    presetsState: MutableState<List<ZxPreset>>,
    showSavePresetDialogState: MutableState<Boolean>,
    presetNameInputState: MutableState<String>,
    detectedExifRotState: MutableState<Int>,
    editStateState: MutableState<EditState>,
    activeTabState: MutableState<EditorTab>,
    activeAiToolState: MutableState<AiTool>,
    activeBasicState: MutableState<GradeParam>,
    activeHslColorState: MutableState<HslColor>,
    activeHslChannelState: MutableState<HslChannel>,
    activeWheelState: MutableState<WheelTarget>,
    brushSizeNormState: MutableState<Float>,
    isProcessingAiState: MutableState<Boolean>,
    aiProgressTextState: MutableState<String>,
    isSegmentingState: MutableState<Boolean>,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    activeVaultPhoto: VaultPhoto?,
    glRenderer: ZxGradeGlRenderer
) {
    var presets by presetsState
    var showSavePresetDialog by showSavePresetDialogState
    var presetNameInput by presetNameInputState
    var detectedExifRot by detectedExifRotState
    var editState by editStateState
    var activeTab by activeTabState
    var activeAiTool by activeAiToolState
    var activeBasic by activeBasicState
    var activeHslColor by activeHslColorState
    var activeHslChannel by activeHslChannelState
    var activeWheel by activeWheelState
    var brushSizeNorm by brushSizeNormState
    var isProcessingAi by isProcessingAiState
    var aiProgressText by aiProgressTextState
    var isSegmenting by isSegmentingState
when (activeTab) {
    EditorTab.BASIC -> {
        val currentVal = editState.getBasic(activeBasic).roundToInt()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(activeBasic.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
            Text(if (currentVal > 0) "+$currentVal" else "$currentVal", fontSize = 12.sp, color = TextMuted)
        }
        Slider(
            value = editState.getBasic(activeBasic),
            onValueChange = { editState = editState.updateBasic(activeBasic, it) },
            valueRange = -100f..100f,
            colors = SliderDefaults.colors(thumbColor = AccentCrimson, activeTrackColor = AccentCrimson, inactiveTrackColor = BorderLine)
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeParam.values().forEach { param ->
                val selected = param == activeBasic
}
