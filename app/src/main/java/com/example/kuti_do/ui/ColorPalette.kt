package com.example.kuti_do.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController

@Composable
fun RightSidePanel(
    onColorSelected: (Color) -> Unit,
    selectedColor: Color,
    currentTool: DrawTool,
    onToolSelected: (DrawTool) -> Unit,
    currentStrokeWidth: Float,
    onStrokeWidthChange: (Float) -> Unit
) {
    // Persist 10 swatch colors through configuration changes
    val swatchColors = rememberSaveable(saver = listSaver(
        save = { it.map { color -> color.toArgb() } },
        restore = { 
            val list = mutableStateListOf<Color>()
            it.forEach { argb -> list.add(Color(argb)) }
            list
        }
    )) {
        mutableStateListOf<Color>().apply {
            repeat(10) { add(Color.White) }
        }
    }

    var selectedSwatchIndex by rememberSaveable { mutableIntStateOf(0) }
    val controller = rememberColorPickerController()

    Column(
        modifier = Modifier
            .width(180.dp)
            .fillMaxHeight(0.95f)
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .background(Color.White.copy(alpha = 0.98f))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tool Selection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(
                onClick = { onToolSelected(DrawTool.BRUSH) },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (currentTool == DrawTool.BRUSH) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
            ) {
                Icon(Icons.Default.Brush, contentDescription = "Brush")
            }
            IconButton(
                onClick = { onToolSelected(DrawTool.BUCKET) },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (currentTool == DrawTool.BUCKET) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
            ) {
                Icon(Icons.Default.FormatColorFill, contentDescription = "Bucket")
            }
        }

        // Brush Size Slider moved here
        Text("Brush Size", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = currentStrokeWidth,
            onValueChange = onStrokeWidthChange,
            valueRange = 1f..100f,
            modifier = Modifier.fillMaxWidth()
        )

        Divider()

        // Intuitive Color Chooser using skydoves/colorpicker-compose
        Text("Color Picker", style = MaterialTheme.typography.labelMedium)
        
        Box(modifier = Modifier.size(120.dp)) {
            HsvColorPicker(
                modifier = Modifier.fillMaxSize(),
                controller = controller,
                onColorChanged = { colorEnvelope ->
                    if (colorEnvelope.fromUser) {
                        val newColor = colorEnvelope.color
                        swatchColors[selectedSwatchIndex] = newColor
                        onColorSelected(newColor)
                    }
                }
            )
        }
        
        // Manual color update button if needed, but onColorChanged handles it
        
        Divider()
        
        Text("Swatches", style = MaterialTheme.typography.labelMedium)

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(swatchColors) { index, color ->
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selectedSwatchIndex == index) 3.dp else 1.dp,
                            color = if (selectedSwatchIndex == index) MaterialTheme.colorScheme.primary else Color.LightGray,
                            shape = CircleShape
                        )
                        .clickable { 
                            selectedSwatchIndex = index
                            onColorSelected(color)
                            // Optionally sync picker to this color
                            // controller.selectColor(color) // Library might not support setting color easily without infinite loop if not careful
                        }
                )
            }
        }
    }
}
