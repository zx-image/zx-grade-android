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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private val BgCanvas = Color(0xFF121214)
private val BgSurface = Color(0xFF18181B)
private val BgChip = Color(0xFF232328)
private val BorderLine = Color(0xFF2B2B30)
private val TextInk = Color(0xFFEDEDEF)
private val TextMuted = Color(0xFFA1A1AA)
private val AccentCrimson = Color(0xFF9E1C28)
private val AccentGreen = Color(0xFF2F855A)

private enum class GradeParam(val label: String) {
    EXPOSURE("Exposure"),
    CONTRAST("Contrast"),
    HIGHLIGHTS("Highlights"),
    SHADOWS("Shadows"),
    SATURATION("Saturation"),
    WARMTH("Warmth")
}

private enum class ExportFormat(val label: String, val extension: String) {
    JPG("JPG", "jpg"),
    JPEG("JPEG", "jpeg")
}

private data class ExportBannerState(
    val title: String,
    val detail: String,
    val isError: Boolean = false
)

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
    val error: String = ""
)

private fun renderAndSaveImage(
    context: Context,
    source: Bitmap,
    state: GradeState,
    format: ExportFormat,
    quality: Int
): SaveResult {
    return try {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val buffer = ByteArrayOutputStream()
        output.compress(Bitmap.CompressFormat.JPEG, quality, buffer)
        val bytes = buffer.toByteArray()
        output.recycle()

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
            sizeText = formatFileSize(bytes.size)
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
fun ZxGradeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var grade by remember { mutableStateOf(GradeState()) }
    var activeParam by remember { mutableStateOf(GradeParam.EXPOSURE) }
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
            delay(3600)
            bannerState = null
        }
    }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                            text = "Pilih foto dari galeri buat mulai edit warna & ekspor presisi.",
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
                        text = "v0.3 · Grading & Export Pro",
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

        // Custom In-App Notification Banner (pengganti Toast Android bawaan)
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
                        Text(
                            text = banner.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextInk
                        )
                        Text(
                            text = banner.detail,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Export Settings Dialog
        if (showExportDialog && bitmap != null) {
            val currentBitmap = bitmap!!
            Dialog(onDismissRequest = { showExportDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Ekspor Foto",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Resolusi asli: ${currentBitmap.width} × ${currentBitmap.height} px",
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
                                    .border(
                                        1.dp,
                                        if (active) AccentCrimson else BorderLine,
                                        RoundedCornerShape(10.dp)
                                    )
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
                                    .border(
                                        1.dp,
                                        if (active) AccentCrimson else BorderLine,
                                        RoundedCornerShape(10.dp)
                                    )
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
                    Text(
                        text = "Lokasi: Pictures/ZXGrade",
                        fontSize = 11.sp,
                        color = TextMuted
                    )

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
                                    exportStage = "Menerapkan color grading..."
                                    delay(220)
                                    exportStage = "Mengodekan ${selectedFormat.label} $selectedQuality%..."
                                    val result = withContext(Dispatchers.Default) {
                                        renderAndSaveImage(
                                            context = context,
                                            source = currentBitmap,
                                            state = grade,
                                            format = selectedFormat,
                                            quality = selectedQuality
                                        )
                                    }
                                    exportStage = "Menyimpan ke galeri..."
                                    delay(200)
                                    isExporting = false
                                    bannerState = if (result.success) {
                                        ExportBannerState(
                                            title = "Ekspor selesai · ${selectedFormat.label} $selectedQuality%",
                                            detail = "${result.fileName} (${result.sizeText}) tersimpan di Pictures/ZXGrade"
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
                    Text(
                        text = "Memproses ekspor...",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = exportStage,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
