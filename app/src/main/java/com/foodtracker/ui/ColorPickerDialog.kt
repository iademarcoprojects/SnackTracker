package com.foodtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

private fun hsvToArgb(h: Float, s: Float, v: Float): Int =
    android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))

private fun hexOf(argb: Int) = "%06X".format(argb and 0xFFFFFF)

/** Hue, saturation and brightness sliders plus a hex field. */
@Composable
fun ColorPickerDialog(title: String, initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val start = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var h by remember { mutableStateOf(start[0]) }
    var s by remember { mutableStateOf(start[1]) }
    var v by remember { mutableStateOf(start[2]) }
    var hex by remember { mutableStateOf(hexOf(initial)) }
    val current = hsvToArgb(h, s, v)

    fun fromSliders() { hex = hexOf(hsvToArgb(h, s, v)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Old color on the left, new on the right.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                ) {
                    Box(Modifier.weight(1f).height(48.dp).background(Color(initial)))
                    Box(Modifier.weight(1f).height(48.dp).background(Color(current)))
                }
                GradientBar((0..6).map { Color(hsvToArgb(it * 60f, 1f, 1f)) })
                LabeledSlider("Hue", "${h.toInt()}°", h, 0f..360f) { h = it; fromSliders() }
                GradientBar(listOf(Color(hsvToArgb(h, 0f, v)), Color(hsvToArgb(h, 1f, v))))
                LabeledSlider("Saturation", "${(s * 100).toInt()}%", s, 0f..1f) { s = it; fromSliders() }
                GradientBar(listOf(Color.Black, Color(hsvToArgb(h, s, 1f))))
                LabeledSlider("Brightness", "${(v * 100).toInt()}%", v, 0f..1f) { v = it; fromSliders() }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        val clean = text.removePrefix("#").uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                        hex = clean
                        if (clean.length == 6) {
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(0xFF000000.toInt() or clean.toInt(16), hsv)
                            h = hsv[0]; s = hsv[1]; v = hsv[2]
                        }
                    },
                    prefix = { Text("#") },
                    label = { Text("Hex") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(current) }) { Text("Use color") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun GradientBar(colors: List<Color>) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.horizontalGradient(colors)),
    )
}
