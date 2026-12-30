package com.zx.grade

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.FileOutputStream
import kotlin.math.pow
import kotlin.math.roundToInt

private val BgCanvas = Color(0xFF121214)
private val BgSurface = Color(0xFF18181B)
private val BgChip = Color(0xFF232328)
private val BorderLine = Color(0xFF2B2B30)
private val TextInk = Color(0xFFEDEDEF)
private val TextMuted = Color(0xFFA1A1AA)
private val AccentCrimson = Color(0xFF9E1C28)

private enum class GradeParam(val label: String) {
    EXPOSURE("Exposure"),
    CONTRAST("Contrast"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    SATURATION("Saturation"),
    WARMTH("Warmth")
}

private data class GradeState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f
) {
    fun get(param: GradeParam): Float = when (param) {
        GradeParam.EXPOSURE -> exposure
        GradeParam.CONTRAST -> contrast
        GradeParam.HIGHLIGHTS -> highlights
        GradeParam.SHADOWS -> shadows
        GradeParam.SATURATION -> saturation
        GradeParam.WARMTH -> warmth
    }

    fun update(param: GradeParam, value: Float): GradeState = when (param) {
        GradeParam.EXPOSURE -> copy(exposure = value)
        GradeParam.CONTRAST -> copy(contrast = value)
        GradeParam.HIGHLIGHTS -> copy(highlights = value)
        GradeParam.SHADOWS -> copy(shadows = value)
        GradeParam.SATURATION -> copy(saturation = value)
        GradeParam.WARMTH -> copy(warmth = value)
    }

    fun isDefault(): Boolean =
        exposure == 0f && contrast == 0f && highlights == 0f &&
            shadows == 0f && saturation == 0f && warmth == 0f
}

private fun buildAndroidColorMatrix(state: GradeState): AndroidColorMatrix {
    val combined = AndroidColorMatrix()

    // 1. Exposure (-100..100 -> multiplicative gain ~0.5..2.0)
    val expGain = 2f.pow(state.exposure / 100f)
    val expMatrix = AndroidColorMatrix(
        floatArrayOf(
            expGain, 0f, 0f, 0f, 0f,
            0f, expGain, 0f, 0f, 0f,
            0f, 0f, expGain, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    combined.postConcat(expMatrix)

    // 2. Contrast + Shadows + Highlights tonal approximation
    val contrastScale = 1f + (state.contrast / 100f) * 0.75f
    val contrastTranslate = 128f * (1f - contrastScale)
    val shadowLift = (state.shadows / 100f) * 42f
    val highlightScale = 1f + (state.highlights / 100f) * 0.25f
    val finalScale = contrastScale * highlightScale
    val finalTranslate = contrastTranslate + shadowLift
    val toneMatrix = AndroidColorMatrix(
        floatArrayOf(
            finalScale, 0f, 0f, 0f, finalTranslate,
            0f, finalScale, 0f, 0f, finalTranslate,
            0f, 0f, finalScale, 0f, finalTranslate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    combined.postConcat(toneMatrix)

    // 3. Saturation (-100..100 -> 0..2)
    val satMatrix = AndroidColorMatrix()
    satMatrix.setSaturation((1f + state.saturation / 100f).coerceIn(0f, 2f))
    combined.postConcat(satMatrix)

    // 4. Warmth (-100..100 -> shift R/B balance)
    val w = (state.warmth / 100f) * 28f
    val warmMatrix = AndroidColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, w,
            0f, 1f, 0f, 0f, w * 0.15f,
            0f, 0f, 1f, 0f, -w,
            0f, 0f, 0f, 1f, 0f
        )
    )
    combined.postConcat(warmMatrix)

    return combined
}

private fun saveGradedBitmapToGallery(
    context: Context,
    source: Bitmap,
    state: GradeState
): Boolean {
    return try {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val fileName = "ZXGrade_${System.currentTimeMillis()}.jpg"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZXGrade")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                output.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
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
                output.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
        }
        true
    } catch (_: Exception) {
        false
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
fun ZxGradeApp() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var grade by remember { mutableStateOf(GradeState()) }
    var activeParam by remember { mutableStateOf(GradeParam.EXPOSURE) }
    var showOriginal by remember { mutableStateOf(false) }

    val colorFilter = remember(grade, showOriginal) {
        if (showOriginal || grade.isDefault()) {
            null
        } else {
            ColorFilter.colorMatrix(ColorMatrix(buildAndroidColorMatrix(grade).array))
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                bitmap = BitmapFactory.decodeStream(stream)
                grade = GradeState()
                showOriginal = false
            }
        }
    }

    val openGallery = {
        picker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ZX",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextInk
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Grade",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextMuted
                )
            }

            if (bitmap != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = openGallery,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Ganti", fontSize = 12.sp, color = TextInk)
                    }
                    Button(
                        onClick = {
                            val ok = saveGradedBitmapToGallery(context, bitmap!!, grade)
                            Toast.makeText(
                                context,
                                if (ok) "Tersimpan di Pictures/ZXGrade" else "Gagal menyimpan foto",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCrimson),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Simpan", fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
            val currentBitmap = bitmap
            if (currentBitmap == null) {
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
                        text = "Pilih foto dari galeri buat mulai edit warna & bokeh.",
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
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = "Pratinjau foto",
                    colorFilter = colorFilter,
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

        Spacer(modifier = Modifier.height(12.dp))

        if (bitmap == null) {
            // Status Footer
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
                Text(
                    text = "v0.2 · Basic Grading siap",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Text(
                    text = "Menunggu foto",
                    fontSize = 11.sp,
                    color = TextInk
                )
            }
        } else {
            // Grading Control Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeParam.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextInk
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val currentVal = grade.get(activeParam).roundToInt()
                        Text(
                            text = if (currentVal > 0) "+$currentVal" else "$currentVal",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        if (!grade.isDefault()) {
                            TextButton(
                                onClick = { grade = GradeState() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text("Reset", fontSize = 11.sp, color = AccentCrimson)
                            }
                        }
                    }
                }

                Slider(
                    value = grade.get(activeParam),
                    onValueChange = { newValue ->
                        grade = grade.update(activeParam, newValue)
                    },
                    valueRange = -100f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentCrimson,
                        activeTrackColor = AccentCrimson,
                        inactiveTrackColor = BorderLine
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradeParam.values().forEach { param ->
                        val selected = param == activeParam
                        val modified = grade.get(param).roundToInt() != 0
                        FilterChip(
                            selected = selected,
                            onClick = { activeParam = param },
                            label = {
                                Text(
                                    text = if (modified) "${param.label} •" else param.label,
                                    fontSize = 12.sp
                                )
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
        }
    }
}
