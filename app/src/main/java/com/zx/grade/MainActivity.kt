package com.zx.grade

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgCanvas = Color(0xFF121214)
private val BgSurface = Color(0xFF18181B)
private val BorderLine = Color(0xFF2B2B30)
private val TextInk = Color(0xFFEDEDEF)
private val TextMuted = Color(0xFFA1A1AA)
private val AccentCrimson = Color(0xFF9E1C28)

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

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                bitmap = BitmapFactory.decodeStream(stream)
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
                OutlinedButton(
                    onClick = openGallery,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Ganti foto", fontSize = 12.sp, color = TextInk)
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
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Status Footer v0.1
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
                text = "v0.1 · Fondasi APK siap",
                fontSize = 12.sp,
                color = TextMuted
            )
            Text(
                text = if (bitmap != null) "${bitmap!!.width} × ${bitmap!!.height} px" else "Menunggu foto",
                fontSize = 11.sp,
                color = TextInk
            )
        }
    }
}
