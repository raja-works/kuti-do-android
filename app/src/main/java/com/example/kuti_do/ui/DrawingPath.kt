package com.example.kuti_do.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

enum class DrawTool {
    BRUSH, BUCKET
}

data class DrawingPath(
    val path: Path,
    val color: Color,
    val strokeWidth: Float,
    val tool: DrawTool = DrawTool.BRUSH
)
