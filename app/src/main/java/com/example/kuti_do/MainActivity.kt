package com.example.kuti_do

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.kuti_do.ui.*
import com.example.kuti_do.ui.theme.KutidoTheme
import java.io.InputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KutidoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    var currentColor by remember { mutableStateOf(Color.Black) }
    var currentStrokeWidth by remember { mutableFloatStateOf(10f) }
    var currentTool by remember { mutableStateOf(DrawTool.BRUSH) }
    
    var isUiVisible by remember { mutableStateOf(true) }
    var isPaletteVisible by remember { mutableStateOf(true) }
    var backgroundImage by remember { mutableStateOf<Bitmap?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    
    // Direct bitmap for drawing to support bounded flood fill
    var drawingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var drawVersion by remember { mutableIntStateOf(0) }
    
    val context = LocalContext.current

    // Sound Management
    val brushMediaPlayer = remember<MediaPlayer?> {
        try {
            MediaPlayer.create(context, R.raw.brush_stroke)?.apply { isLooping = true }
        } catch (e: Exception) { null }
    }

    val bucketMediaPlayer = remember<MediaPlayer?> {
        try {
            MediaPlayer.create(context, R.raw.bucket_fill)
        } catch (e: Exception) { null }
    }

    DisposableEffect(Unit) {
        onDispose {
            brushMediaPlayer?.release()
            bucketMediaPlayer?.release()
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            backgroundImage = renderPdfPage(context, it)
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            backgroundImage = loadPhotoAsOutline(context, it)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { size ->
                if (canvasSize != size.size) {
                    canvasSize = size.size
                    // Initialize or resize drawing bitmap
                    if (drawingBitmap == null && size.size.width > 0) {
                        drawingBitmap = Bitmap.createBitmap(
                            size.size.width, 
                            size.size.height, 
                            Bitmap.Config.ARGB_8888
                        )
                    }
                }
            }
            .background(Color.White)
    ) {
        // Paper Texture simulation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFDFCF0).copy(alpha = 0.5f)) 
        )

        backgroundImage?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                alpha = 0.6f 
            )
        }

        // The drawing canvas layer
        DrawingCanvas(
            drawingBitmap = drawingBitmap,
            drawVersion = drawVersion,
            onBitmapUpdated = { drawVersion++ },
            currentColor = currentColor,
            currentStrokeWidth = currentStrokeWidth,
            currentTool = currentTool,
            onDrawingStarted = {
                isUiVisible = false
                if (currentTool == DrawTool.BRUSH) {
                    brushMediaPlayer?.start()
                } else {
                    bucketMediaPlayer?.start()
                }
            },
            onDrawingStopped = {
                brushMediaPlayer?.pause()
                brushMediaPlayer?.seekTo(0)
            }
        )

        // Top Menu
        AnimatedVisibility(
            visible = isUiVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { 
                            drawingBitmap?.let {
                                saveDrawing(context, it, backgroundImage, canvasSize) 
                            }
                        },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Save")
                    }

                    IconButton(
                        onClick = { pdfLauncher.launch("application/pdf") },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Import PDF")
                    }

                    IconButton(
                        onClick = { photoLauncher.launch("image/*") },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    ) {
                        Icon(Icons.Default.Face, contentDescription = "Photo to Outline")
                    }

                    IconButton(
                        onClick = {
                            drawingBitmap?.eraseColor(android.graphics.Color.TRANSPARENT)
                            backgroundImage = null
                            drawVersion++
                        },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear")
                    }
                }

                // Brush size slider removed from top menu as it is now in the side panel

                IconButton(
                    onClick = { isPaletteVisible = !isPaletteVisible },
                    modifier = Modifier.background(Color.White.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Toggle Palette")
                }
            }
        }

        // Right side panel (Tools + Colors + Stroke Width)
        AnimatedVisibility(
            visible = isUiVisible && isPaletteVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            RightSidePanel(
                onColorSelected = { currentColor = it },
                selectedColor = currentColor,
                currentTool = currentTool,
                onToolSelected = { currentTool = it },
                currentStrokeWidth = currentStrokeWidth,
                onStrokeWidthChange = { currentStrokeWidth = it }
            )
        }

        // Floating Show Menu Button
        if (!isUiVisible) {
            FloatingActionButton(
                onClick = { isUiVisible = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Show Menu")
            }
        }
    }
}

fun loadPhotoAsOutline(context: Context, uri: Uri): Bitmap? {
    return try {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val original = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        original?.let {
            val width = it.width
            val height = it.height
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            val paint = Paint()

            // Convert to grayscale
            val cm = ColorMatrix()
            cm.setSaturation(0f)
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(it, 0f, 0f, paint)

            val finalResult = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val finalCanvas = Canvas(finalResult)
            val alphaPaint = Paint().apply { alpha = 80 } 
            finalCanvas.drawBitmap(result, 0f, 0f, alphaPaint)
            
            finalResult
        }
    } catch (e: Exception) {
        null
    }
}

fun renderPdfPage(context: Context, uri: Uri): Bitmap? {
    return try {
        val parcelFileDescriptor: ParcelFileDescriptor? =
            context.contentResolver.openFileDescriptor(uri, "r")
        parcelFileDescriptor?.let {
            val pdfRenderer = PdfRenderer(it)
            if (pdfRenderer.pageCount > 0) {
                val page = pdfRenderer.openPage(0)
                val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                pdfRenderer.close()
                it.close()
                bitmap
            } else {
                pdfRenderer.close()
                it.close()
                null
            }
        }
    } catch (e: Exception) {
        null
    }
}

fun saveDrawing(context: Context, drawingLayer: Bitmap, background: Bitmap?, size: IntSize) {
    val width = drawingLayer.width
    val height = drawingLayer.height
    
    val finalBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(finalBitmap)
    
    // 1. White base
    canvas.drawColor(android.graphics.Color.WHITE)
    // 2. Paper texture color
    val paperPaint = Paint().apply { color = android.graphics.Color.parseColor("#FDFCF0") }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paperPaint)

    // 3. Background (PDF/Photo)
    background?.let {
        val src = Rect(0, 0, it.width, it.height)
        val dst = Rect(0, 0, width, height)
        val alphaPaint = Paint().apply { alpha = 130 }
        canvas.drawBitmap(it, src, dst, alphaPaint)
    }

    // 4. User drawing
    canvas.drawBitmap(drawingLayer, 0f, 0f, null)

    val filename = "KutiDo_${System.currentTimeMillis()}.png"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/KutiDo")
        }
    }

    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    uri?.let {
        try {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                Toast.makeText(context, "Saved to Pictures/KutiDo", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
