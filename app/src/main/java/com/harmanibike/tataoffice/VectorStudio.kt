package com.harmanibike.tataoffice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

enum class VectorKind { RECT, CIRCLE, TEXT }
data class VectorItem(
    val kind: VectorKind,
    val x: Float,
    val y: Float,
    val width: Float = 120f,
    val height: Float = 80f,
    val color: String = "#2563EB",
    val text: String = "Teks"
)

object CdrStudioCodec {
    fun newDocument(): MutableList<VectorItem> = mutableListOf()

    fun toSvg(items: List<VectorItem>): String {
        val body = items.joinToString("\n") { item ->
            when (item.kind) {
                VectorKind.RECT -> "<rect x=\"${item.x}\" y=\"${item.y}\" width=\"${item.width}\" height=\"${item.height}\" fill=\"${item.color}\"/>"
                VectorKind.CIRCLE -> "<circle cx=\"${item.x}\" cy=\"${item.y}\" r=\"${item.width / 2}\" fill=\"${item.color}\"/>"
                VectorKind.TEXT -> "<text x=\"${item.x}\" y=\"${item.y}\" fill=\"${item.color}\" font-size=\"28\">${escapeXml(item.text)}</text>"
            }
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"800\" height=\"600\" viewBox=\"0 0 800 600\">\n$body\n</svg>"
    }

    fun fromSvg(source: String): List<VectorItem> {
        require(source.contains("<svg", ignoreCase = true)) { "File bukan SVG." }
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(InputSource(StringReader(source)))
        val root = doc.documentElement
        val result = mutableListOf<VectorItem>()
        val nodes = root.childNodes
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val attrs = node.attributes ?: continue
            fun attr(name: String, fallback: String) = attrs.getNamedItem(name)?.nodeValue ?: fallback
            fun num(name: String, fallback: Float) = attr(name, fallback.toString()).removeSuffix("px").toFloatOrNull() ?: fallback
            val color = attr("fill", "#2563EB")
            when (node.nodeName.substringAfter(':')) {
                "rect" -> result += VectorItem(VectorKind.RECT, num("x", 0f), num("y", 0f), num("width", 100f), num("height", 70f), color)
                "circle" -> result += VectorItem(VectorKind.CIRCLE, num("cx", 0f), num("cy", 0f), num("r", 40f) * 2, num("r", 40f) * 2, color)
                "text" -> result += VectorItem(VectorKind.TEXT, num("x", 0f), num("y", 40f), color = color, text = node.textContent ?: "")
            }
        }
        return result
    }

    private fun escapeXml(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
}

@Composable
fun VectorStudioScreen(
    initialItems: List<VectorItem>,
    onSaveSvg: (String) -> Unit,
    onOpenSvg: () -> Unit,
    onOpenCdr: () -> Unit,
    onBack: () -> Unit
) {
    val items = remember { mutableStateListOf<VectorItem>().apply { addAll(initialItems) } }
    var selected by remember { mutableStateOf(0) }
    var textValue by remember { mutableStateOf(items.getOrNull(0)?.text ?: "") }
    var xValue by remember { mutableStateOf("70") }
    var yValue by remember { mutableStateOf("70") }
    var widthValue by remember { mutableStateOf("210") }
    var heightValue by remember { mutableStateOf("120") }
    var colorValue by remember { mutableStateOf("#2563EB") }
    val current = items.getOrNull(selected)
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Button(onClick = { onSaveSvg(CdrStudioCodec.toSvg(items)) }) { Text("Simpan SVG") }
        }
        Text("Aksara Design", fontSize = 25.sp)
        Text("Editor vektor offline • SVG dapat dibuka di CorelDRAW", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            Modifier.fillMaxWidth().weight(1f).background(Color.White)
                .pointerInput(items.size) {
                    fun hitTest(px: Float, py: Float): Int {
                        val sx = size.width / 800f
                        val sy = size.height / 600f
                        val x = px / sx
                        val y = py / sy
                        return items.indices.reversed().firstOrNull { index ->
                            val item = items[index]
                            when (item.kind) {
                                VectorKind.RECT -> x >= item.x && x <= item.x + item.width &&
                                    y >= item.y && y <= item.y + item.height
                                VectorKind.CIRCLE -> {
                                    val dx = x - item.x
                                    val dy = y - item.y
                                    dx * dx + dy * dy <= (item.width / 2f) * (item.width / 2f)
                                }
                                VectorKind.TEXT -> x >= item.x && x <= item.x + maxOf(70f, item.text.length * 16f) &&
                                    y >= item.y - 32f && y <= item.y + 6f
                            }
                        } ?: -1
                    }
                    detectTapGestures { offset ->
                        val hit = hitTest(offset.x, offset.y)
                        if (hit >= 0) selected = hit
                    }
                }
                .pointerInput(items.size) {
                    fun hitTest(px: Float, py: Float): Int {
                        val sx = size.width / 800f
                        val sy = size.height / 600f
                        val x = px / sx
                        val y = py / sy
                        return items.indices.reversed().firstOrNull { index ->
                            val item = items[index]
                            when (item.kind) {
                                VectorKind.RECT -> x >= item.x && x <= item.x + item.width &&
                                    y >= item.y && y <= item.y + item.height
                                VectorKind.CIRCLE -> {
                                    val dx = x - item.x
                                    val dy = y - item.y
                                    dx * dx + dy * dy <= (item.width / 2f) * (item.width / 2f)
                                }
                                VectorKind.TEXT -> x >= item.x && x <= item.x + maxOf(70f, item.text.length * 16f) &&
                                    y >= item.y - 32f && y <= item.y + 6f
                            }
                        } ?: -1
                    }
                    detectDragGestures(
                        onDragStart = { offset ->
                            val hit = hitTest(offset.x, offset.y)
                            if (hit >= 0) selected = hit
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val item = items.getOrNull(selected)
                            if (item != null) {
                                val sx = size.width / 800f
                                val sy = size.height / 600f
                                items[selected] = item.copy(
                                    x = (item.x + dragAmount.x / sx).coerceAtLeast(0f),
                                    y = (item.y + dragAmount.y / sy).coerceAtLeast(0f)
                                )
                            }
                        }
                    )
                }
        ) {
            val sx = size.width / 800f
            val sy = size.height / 600f
            items.forEachIndexed { index, item ->
                val color = runCatching { Color(android.graphics.Color.parseColor(item.color)) }.getOrDefault(Color.Blue)
                when (item.kind) {
                    VectorKind.RECT -> drawRect(color, androidx.compose.ui.geometry.Offset(item.x * sx, item.y * sy), androidx.compose.ui.geometry.Size(item.width * sx, item.height * sy))
                    VectorKind.CIRCLE -> drawCircle(color, item.width * sx / 2f, androidx.compose.ui.geometry.Offset(item.x * sx, item.y * sy))
                    VectorKind.TEXT -> drawContext.canvas.nativeCanvas.drawText(item.text, item.x * sx, item.y * sy, android.graphics.Paint().apply { this.color = color.toArgb(); textSize = 28f * sx })
                }
                if (index == selected) {
                    drawRect(Color.DarkGray, androidx.compose.ui.geometry.Offset(item.x * sx - 5, item.y * sy - 5), androidx.compose.ui.geometry.Size((item.width + 10) * sx, (item.height + 10) * sy), style = Stroke(2f))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { items += VectorItem(VectorKind.RECT, 100f, 100f); selected = items.lastIndex }) { Text("+ Kotak") }
            OutlinedButton(onClick = { items += VectorItem(VectorKind.CIRCLE, 300f, 180f, 90f, 90f, "#16A34A"); selected = items.lastIndex }) { Text("+ Lingkaran") }
            OutlinedButton(onClick = { items += VectorItem(VectorKind.TEXT, 100f, 300f, text = "Teks baru"); selected = items.lastIndex; textValue = "Teks baru" }) { Text("+ Teks") }
        }
        if (current != null) {
            Text("Elemen dipilih: ${selected + 1} / ${items.size}")
            androidx.compose.runtime.LaunchedEffect(selected, current) {
                textValue = current.text
                xValue = current.x.toInt().toString()
                yValue = current.y.toInt().toString()
                widthValue = current.width.toInt().toString()
                heightValue = current.height.toInt().toString()
                colorValue = current.color
            }
            if (current.kind == VectorKind.TEXT) {
                OutlinedTextField(textValue, { value -> textValue = value; items[selected] = current.copy(text = value) }, Modifier.fillMaxWidth(), label = { Text("Isi teks") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(xValue, { value -> xValue = value; value.toFloatOrNull()?.let { items[selected] = items[selected].copy(x = it) } }, Modifier.weight(1f), label = { Text("X") }, singleLine = true)
                OutlinedTextField(yValue, { value -> yValue = value; value.toFloatOrNull()?.let { items[selected] = items[selected].copy(y = it) } }, Modifier.weight(1f), label = { Text("Y") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(widthValue, { value -> widthValue = value; value.toFloatOrNull()?.let { items[selected] = items[selected].copy(width = it.coerceAtLeast(1f)) } }, Modifier.weight(1f), label = { Text("Lebar / diameter") }, singleLine = true)
                if (current.kind == VectorKind.RECT) OutlinedTextField(heightValue, { value -> heightValue = value; value.toFloatOrNull()?.let { items[selected] = items[selected].copy(height = it.coerceAtLeast(1f)) } }, Modifier.weight(1f), label = { Text("Tinggi") }, singleLine = true)
            }
            OutlinedTextField(colorValue, { value -> colorValue = value; if (runCatching { android.graphics.Color.parseColor(value) }.isSuccess) items[selected] = items[selected].copy(color = value) }, Modifier.fillMaxWidth(), label = { Text("Warna HEX (contoh #2563EB)") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val copy = current.copy(x = current.x + 20f, y = current.y + 20f)
                        items.add(selected + 1, copy)
                        selected += 1
                    }
                ) { Text("Duplikat") }
                OutlinedButton(
                    onClick = {
                        if (selected > 0) {
                            val item = items.removeAt(selected)
                            items.add(selected - 1, item)
                            selected -= 1
                        }
                    },
                    enabled = selected > 0
                ) { Text("Ke depan") }
                OutlinedButton(
                    onClick = {
                        if (selected < items.lastIndex) {
                            val item = items.removeAt(selected)
                            items.add(selected + 1, item)
                            selected += 1
                        }
                    },
                    enabled = selected < items.lastIndex
                ) { Text("Ke belakang") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { selected = (selected - 1).coerceAtLeast(0) }, enabled = selected > 0) { Text("Elemen −") }
                OutlinedButton(onClick = { selected = (selected + 1).coerceAtMost(items.lastIndex) }, enabled = selected < items.lastIndex) { Text("Elemen +") }
                OutlinedButton(
                    onClick = {
                        items.removeAt(selected)
                        selected = (selected - 1).coerceAtLeast(0)
                    },
                    enabled = items.isNotEmpty()
                ) { Text("Hapus") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenSvg) { Text("Impor SVG") }
            OutlinedButton(onClick = onOpenCdr) { Text("Panduan CDR") }
        }
        Text("Sentuh objek pada kanvas untuk memilih, lalu geser untuk memindahkan. CDR asli belum didukung; ekspor dari CorelDRAW sebagai SVG untuk mengeditnya di sini.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
