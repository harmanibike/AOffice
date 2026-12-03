package com.harmanibike.tataoffice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                AOfficeApp()
            }
        }
    }
}

@Composable
private fun AOfficeApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf<String?>(null) }
    var selectedMime by remember { mutableStateOf<String?>(null) }
    var showPdfReader by remember { mutableStateOf(false) }

    val openDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = queryDisplayName(context, uri)
            selectedMime = context.contentResolver.getType(uri)
            showPdfReader = selectedMime == "application/pdf" ||
                selectedName?.endsWith(".pdf", ignoreCase = true) == true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (showPdfReader && selectedUri != null) {
            PdfReaderScreen(
                uri = selectedUri!!,
                fileName = selectedName ?: "Dokumen PDF",
                onBack = { showPdfReader = false }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("AOffice", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Semua dokumen kerja dalam satu tempat.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Mulai bekerja", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text("Buka file dari penyimpanan perangkat. File tetap berada di lokasi asalnya.")
                        Button(
                            onClick = { openDocument.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka dokumen")
                        }
                    }
                }

                Text("Alat Office", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OfficeToolCard("Writer", "DOCX · DOC · TXT", Modifier.weight(1f))
                    OfficeToolCard("Sheets", "XLSX · XLS · CSV", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OfficeToolCard("Slides", "PPTX · PPT", Modifier.weight(1f))
                    OfficeToolCard("PDF", "Baca dokumen", Modifier.weight(1f))
                }

                Text("Dokumen terakhir", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (selectedUri == null) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Belum ada dokumen dibuka. Pilih Buka dokumen untuk mulai.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(selectedName ?: "Dokumen dipilih", fontWeight = FontWeight.SemiBold)
                            Text(
                                selectedMime ?: "Jenis file tidak diketahui",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedMime == "application/pdf" ||
                                selectedName?.endsWith(".pdf", ignoreCase = true) == true
                            ) {
                                Button(onClick = { showPdfReader = true }) {
                                    Text("Baca PDF")
                                }
                            } else {
                                Text(
                                    "File terpilih. Editor format Office akan ditambahkan bertahap.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "AOffice 0.2.0 • Offline-first",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun OfficeToolCard(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PdfReaderScreen(uri: Uri, fileName: String, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var pageIndex by remember(uri) { mutableIntStateOf(0) }

    val pageCount by produceState(initialValue = 0, key1 = uri) {
        value = withContext(Dispatchers.IO) { getPdfPageCount(context, uri) }
    }
    val pageBitmap by produceState<Bitmap?>(initialValue = null, key1 = uri, key2 = pageIndex) {
        value = withContext(Dispatchers.IO) { renderPdfPage(context, uri, pageIndex) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text(
                text = if (pageCount > 0) "${pageIndex + 1} / $pageCount" else "Memuat PDF",
                modifier = Modifier.padding(top = 14.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(fileName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (pageBitmap != null) {
            Image(
                bitmap = pageBitmap!!.asImageBitmap(),
                contentDescription = "Halaman ${pageIndex + 1}",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            Text(
                if (pageCount == 0) "Tidak dapat membuka PDF atau file tidak memiliki halaman."
                else "Memuat halaman PDF…",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                enabled = pageIndex > 0
            ) { Text("Sebelumnya") }
            Button(
                onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) },
                enabled = pageCount > 0 && pageIndex < pageCount - 1
            ) { Text("Berikutnya") }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            } else null
        } ?: uri.lastPathSegment ?: "Dokumen"
    } catch (_: Exception) {
        uri.lastPathSegment ?: "Dokumen"
    }
}

private fun getPdfPageCount(context: Context, uri: Uri): Int {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
        } ?: 0
    } catch (_: Exception) {
        0
    }
}

private fun renderPdfPage(context: Context, uri: Uri, pageIndex: Int): Bitmap? {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) return null
                renderer.openPage(pageIndex).use { page ->
                    val scale = (1200f / page.width).coerceAtMost(2f)
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
    } catch (_: Exception) {
        null
    }
}
