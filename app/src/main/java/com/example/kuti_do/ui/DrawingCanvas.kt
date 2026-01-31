package com.example.kuti_do.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInteropFilter
import java.util.*

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DrawingCanvas(
    drawingBitmap: Bitmap?,
    drawVersion: Int, // Added to trigger recomposition/redraw
    onBitmapUpdated: () -> Unit,
    currentColor: androidx.compose.ui.graphics.Color,
    currentStrokeWidth: Float,
    currentTool: DrawTool,
    onDrawingStarted: () -> Unit,
    onDrawingStopped: () -> Unit
) {
    val paint = remember(currentColor, currentStrokeWidth) {
        Paint().apply {
            isAntiAlias = true
            color = currentColor.toArgb()
            strokeWidth = currentStrokeWidth
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }

    val currentPath = remember { Path() }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInteropFilter { event ->
                drawingBitmap?.let { bitmap ->
                    val canvas = Canvas(bitmap)
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            onDrawingStarted()
                            if (currentTool == DrawTool.BRUSH) {
                                currentPath.moveTo(event.x, event.y)
                            } else {
                                // Bounded Flood Fill
                                floodFill(bitmap, event.x.toInt(), event.y.toInt(), currentColor.toArgb())
                                onBitmapUpdated()
                            }
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (currentTool == DrawTool.BRUSH) {
                                currentPath.lineTo(event.x, event.y)
                                canvas.drawPath(currentPath, paint)
                                // Segment drawing for direct bitmap updates
                                currentPath.reset()
                                currentPath.moveTo(event.x, event.y)
                                onBitmapUpdated()
                            }
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            onDrawingStopped()
                            currentPath.reset()
                        }
                    }
                }
                true
            }
    ) {
        // By reading drawVersion here, we ensure this block re-executes whenever it changes
        @Suppress("UNUSED_VARIABLE")
        val version = drawVersion
        drawingBitmap?.let {
            drawImage(it.asImageBitmap())
        }
    }
}

/**
 * Standard Queue-based Flood Fill algorithm for Bitmap
 */
fun floodFill(bitmap: Bitmap, x: Int, y: Int, targetColor: Int) {
    val width = bitmap.width
    val height = bitmap.height
    if (x !in 0 until width || y !in 0 until height) return

    val srcColor = bitmap.getPixel(x, y)
    if (srcColor == targetColor) return

    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    val queue: Queue<Int> = LinkedList()
    queue.add(y * width + x)

    while (queue.isNotEmpty()) {
        val pos = queue.poll() ?: continue
        val currY = pos / width
        val currX = pos % width

        if (pixels[pos] == srcColor) {
            pixels[pos] = targetColor

            if (currX > 0 && pixels[pos - 1] == srcColor) queue.add(pos - 1)
            if (currX < width - 1 && pixels[pos + 1] == srcColor) queue.add(pos + 1)
            if (currY > 0 && pixels[pos - width] == srcColor) queue.add(pos - width)
            if (currY < height - 1 && pixels[pos + width] == srcColor) queue.add(pos + width)
        }
    }
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
}
