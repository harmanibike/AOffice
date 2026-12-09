package com.harmanibike.tataoffice

import android.content.Context
import android.graphics.Bitmap
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.MotionEvent
import android.graphics.pdf.PdfRenderer
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF185ABD),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDCE8F8),
                    onPrimaryContainer = Color(0xFF123B70),
                    secondary = Color(0xFF52657A),
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFE8EDF3),
                    onSecondaryContainer = Color(0xFF263746),
                    background = Color(0xFFF4F6F8),
                    onBackground = Color(0xFF202124),
                    surface = Color.White,
                    onSurface = Color(0xFF202124),
                    surfaceVariant = Color(0xFFF1F3F5),
                    onSurfaceVariant = Color(0xFF5F6368),
                    outline = Color(0xFFDADCE0),
                    outlineVariant = Color(0xFFE4E7EB),
                    error = Color(0xFFB3261E)
                )
            ) {
                AOfficeApp()
            }
        }
    }
}

@Composable
private fun AOfficeApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val screenConfiguration = LocalConfiguration.current
    val screenWidthDp = screenConfiguration.screenWidthDp
    // Orientasi landscape pada ponsel tidak boleh mengaktifkan tata letak tablet.
    val isTabletLayout = screenConfiguration.smallestScreenWidthDp >= 600
    val draftPrefs = remember { context.getSharedPreferences("aoffice_writer_draft", Context.MODE_PRIVATE) }
    val officeDraftPrefs = remember { context.getSharedPreferences("aoffice_editor_drafts", Context.MODE_PRIVATE) }
    var showOfficeRecovery by remember { mutableStateOf(officeDraftPrefs.getString("kind", "").orEmpty().isNotBlank()) }
    var officeDraftKind by remember { mutableStateOf(officeDraftPrefs.getString("kind", "").orEmpty()) }
    var recoveredDraft by remember { mutableStateOf(draftPrefs.getString("writer_text", "").orEmpty()) }
    var recoveredDraftName by remember { mutableStateOf(draftPrefs.getString("writer_name", "Dokumen Pemulihan.txt").orEmpty()) }
    var showDraftRecovery by remember { mutableStateOf(recoveredDraft.isNotBlank()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf<String?>(null) }
    var selectedMime by remember { mutableStateOf<String?>(null) }
    var showPdfReader by remember { mutableStateOf(false) }
    var showWriter by remember { mutableStateOf(false) }
    var showSheets by remember { mutableStateOf(false) }
    var showSlides by remember { mutableStateOf(false) }
    var showCreateFileMenu by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val appVersion = remember { runCatching { val info = context.packageManager.getPackageInfo(context.packageName, 0); "Versi ${info.versionName ?: "Tidak diketahui"} • build ${info.longVersionCode}" }.getOrDefault("Versi tidak diketahui") }
    var presentationSlides by remember { mutableStateOf(listOf(OfficeSlide("Presentasi Baru", ""))) }
    var presentationTheme by remember { mutableStateOf(SlideTheme("Indigo", "FFFFFF", "EEF2FF", "312E81", "4F46E5")) }
    var showVectorStudio by remember { mutableStateOf(false) }
    var vectorItems by remember { mutableStateOf(CdrStudioCodec.newDocument().toList()) }
    var pendingSvg by remember { mutableStateOf("") }
    var sheetRows by remember { mutableStateOf(listOf(listOf(""))) }
    var sheetFormats by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var workbookSheets by remember { mutableStateOf(listOf(XlsxSheet("Sheet1", listOf(listOf(""))))) }
    var writerText by remember { mutableStateOf("") }
    var writerTable by remember { mutableStateOf<DocxTable?>(null) }
    var writerImages by remember { mutableStateOf(listOf<Uri>()) }
    var writerImageLayout by remember { mutableStateOf("front") }
    var writerColumnCount by remember { mutableIntStateOf(1) }
    var writerBold by remember { mutableStateOf(false) }
    var writerItalic by remember { mutableStateOf(false) }
    var writerUnderline by remember { mutableStateOf(false) }
    var writerParagraphAlignment by remember { mutableStateOf("left") }
    var writerLineSpacing by remember { mutableStateOf(1.15f) }
    var writerFontSize by remember { mutableIntStateOf(12) }
    var writerFontFamily by remember { mutableStateOf("Arial") }
    var writerMarginMm by remember { mutableIntStateOf(25) }
    var writerFileName by remember { mutableStateOf("Dokumen Baru.txt") }
    var statusMessage by remember { mutableStateOf("") }

    LaunchedEffect(sheetRows, workbookSheets, showSheets) {
        if (showSheets) {
            delay(900)
            runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = XlsxCodec.writeWorkbook(workbookSheets.mapIndexed { index, sheet ->
                        if (index == 0) sheet.copy(rows = sheetRows, formats = sheetFormats) else sheet
                    })
                    val target = java.io.File(context.filesDir, "excel_autosave.xlsx")
                    val temporary = java.io.File(context.filesDir, "excel_autosave.tmp")
                    val backup = java.io.File(context.filesDir, "excel_autosave.bak")
                    temporary.outputStream().use { stream ->
                        stream.write(bytes)
                        stream.flush()
                        (stream as? java.io.FileOutputStream)?.fd?.sync()
                    }
                    if (backup.exists() && !backup.delete()) error("Cadangan Excel lama tidak dapat dibersihkan.")
                    val hadPrevious = target.exists()
                    if (hadPrevious && !target.renameTo(backup)) {
                        temporary.delete()
                        error("Draf Excel lama tidak dapat diamankan.")
                    }
                    if (!temporary.renameTo(target)) {
                        temporary.delete()
                        if (hadPrevious && backup.exists()) backup.renameTo(target)
                        error("Draf Excel baru gagal dipasang; draf sebelumnya dipulihkan.")
                    }
                    officeDraftPrefs.edit().putString("kind", "excel").remove("excel").apply()
                }
            }
        }
    }

    LaunchedEffect(presentationSlides, presentationTheme, showSlides) {
        if (showSlides) {
            delay(900)
            val slidesJson = JSONArray().apply {
                presentationSlides.forEach { slide ->
                    put(JSONObject().put("title", slide.title).put("body", slide.body))
                }
            }
            officeDraftPrefs.edit().putString("kind", "powerpoint")
                .putString("slides", slidesJson.toString())
                .putString("theme_name", presentationTheme.name)
                .putString("theme_bg", presentationTheme.background)
                .putString("theme_panel", presentationTheme.panel)
                .putString("theme_title", presentationTheme.title)
                .putString("theme_accent", presentationTheme.accent).apply()
        }
    }

    LaunchedEffect(writerText, writerFileName, showWriter) {
        if (showWriter) {
            delay(700)
            if (writerText.isNotBlank()) {
                draftPrefs.edit()
                    .putString("writer_text", writerText)
                    .putString("writer_name", writerFileName)
                    .apply()
            }
        }
    }

    val insertWriterImages = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri -> runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } }
            writerImages = writerImages + uris
            statusMessage = "${uris.size} gambar ditambahkan ke dokumen."
        }
    }

    val saveText = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(writerText)
                } ?: error("Tidak dapat membuka lokasi penyimpanan")
                writerFileName = queryDisplayName(context, uri)
                draftPrefs.edit().remove("writer_text").remove("writer_name").apply()
                statusMessage = "Dokumen berhasil disimpan."
            } catch (error: Exception) {
                statusMessage = "Gagal menyimpan: ${error.localizedMessage ?: "kesalahan file"}"
            }
        }
    }

    val saveXlsx = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(XlsxCodec.writeWorkbook(workbookSheets)) }
                    ?: error("Tidak dapat membuka lokasi penyimpanan")
                officeDraftPrefs.edit().remove("kind").remove("excel").apply()
                java.io.File(context.filesDir, "excel_autosave.xlsx").delete()
                java.io.File(context.filesDir, "excel_autosave.tmp").delete()
                java.io.File(context.filesDir, "excel_autosave.bak").delete()
                statusMessage = "Lembar kerja XLSX berhasil disimpan."
            } catch (error: Exception) {
                statusMessage = "Gagal menyimpan XLSX: ${error.localizedMessage ?: "kesalahan file"}"
            }
        }
    }

    val saveCsv = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(CsvCodec.write(sheetRows))
                } ?: error("Tidak dapat membuka lokasi penyimpanan")
                statusMessage = "Lembar kerja CSV berhasil disimpan."
            } catch (error: Exception) {
                statusMessage = "Gagal menyimpan CSV: ${error.localizedMessage ?: "kesalahan file"}"
            }
        }
    }

    val saveDocx = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        if (uri != null) {
            try {
                val embeddedImages = writerImages.mapNotNull { imageUri ->
                    runCatching {
                        val sourceBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                            ?: error("Gambar tidak dapat dibaca")
                        val mime = context.contentResolver.getType(imageUri).orEmpty()
                        if (mime.equals("image/png", true)) {
                            DocxImage(sourceBytes, "image/png")
                        } else {
                            val bitmap = android.graphics.BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size)
                                ?: error("Format gambar tidak didukung")
                            val compressed = java.io.ByteArrayOutputStream().use { output ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, output)
                                output.toByteArray()
                            }
                            bitmap.recycle()
                            DocxImage(compressed, "image/jpeg")
                        }
                    }.getOrElse { throw it }
                }
                context.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(DocxCodec.write(writerText, writerBold, writerItalic, writerFontSize,
                        writerMarginMm, writerFontFamily, embeddedImages, writerImageLayout, writerColumnCount,
                        writerUnderline, writerParagraphAlignment, writerLineSpacing, writerTable))
                } ?: error("Tidak dapat membuka lokasi penyimpanan")
                writerFileName = queryDisplayName(context, uri)
                draftPrefs.edit().remove("writer_text").remove("writer_name").apply()
                statusMessage = "Dokumen Word berhasil disimpan."
            } catch (error: Exception) {
                statusMessage = "Gagal menyimpan DOCX: ${error.localizedMessage ?: "kesalahan file"}"
            }
        }
    }

    val savePptx = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.presentationml.presentation")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(PptxCodec.write(presentationSlides, presentationTheme)) }
                    ?: error("Tidak dapat membuka lokasi penyimpanan")
                officeDraftPrefs.edit().remove("kind").remove("slides").apply()
                statusMessage = "Presentasi PPTX berhasil disimpan."
            } catch (error: Exception) {
                statusMessage = "Gagal menyimpan PPTX: ${error.localizedMessage ?: "kesalahan file"}"
            }
        }
    }

    val saveSvg = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(pendingSvg) }
                    ?: error("Tidak dapat membuka lokasi penyimpanan")
                vectorItems = CdrStudioCodec.fromSvg(pendingSvg)
                statusMessage = "Desain berhasil disimpan sebagai SVG yang dapat diedit kembali."
            }.onFailure { statusMessage = "Gagal menyimpan SVG: ${it.localizedMessage ?: "kesalahan file"}" }
        }
    }

    val openSvg = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val source = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("File SVG tidak dapat dibaca")
                vectorItems = CdrStudioCodec.fromSvg(source)
                showVectorStudio = true
                statusMessage = "SVG berhasil dibuka."
            }.onFailure { statusMessage = "Tidak dapat membuka SVG: ${it.localizedMessage ?: "format belum didukung"}" }
        }
    }

    val openDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = queryDisplayName(context, uri)
            selectedMime = context.contentResolver.getType(uri)
            showPdfReader = selectedMime == "application/pdf" ||
                selectedName?.endsWith(".pdf", ignoreCase = true) == true
            val isDocx = selectedName?.endsWith(".docx", ignoreCase = true) == true
            val isEpub = selectedName?.endsWith(".epub", ignoreCase = true) == true || selectedMime == "application/epub+zip"
            val isXlsx = selectedName?.endsWith(".xlsx", ignoreCase = true) == true || selectedMime == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            val isCsv = selectedName?.endsWith(".csv", ignoreCase = true) == true || selectedMime == "text/csv"
            if (isEpub) {
                statusMessage = "Membuka buku EPUB…"
                coroutineScope.launch {
                    try {
                        val extracted = withContext(Dispatchers.IO) {
                            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: error("File EPUB tidak dapat dibaca.")
                            EpubCodec.readText(bytes)
                        }
                        writerText = extracted
                        writerFileName = selectedName ?: "Buku EPUB"
                        showWriter = true
                        showSheets = false
                        showPdfReader = false
                        statusMessage = "EPUB dibuka sebagai teks. Tata letak asli, gambar, dan catatan buku belum ditampilkan."
                    } catch (error: Exception) {
                        statusMessage = "Tidak dapat membuka EPUB: ${error.localizedMessage ?: "format tidak didukung"}"
                    }
                }
            } else if (isXlsx || isCsv) {
                // File reading and XLSX decompression/parsing must not block Compose's main thread.
                statusMessage = if (isXlsx) "Membuka workbook XLSX…" else "Membuka file CSV…"
                coroutineScope.launch {
                    try {
                        val loaded = withContext(Dispatchers.IO) {
                            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: error("File tidak dapat dibaca dari penyimpanan.")
                            if (isXlsx) {
                                XlsxCodec.readWorkbook(bytes)
                            } else {
                                listOf(XlsxSheet("Sheet1", CsvCodec.parse(bytes.toString(Charsets.UTF_8))))
                            }
                        }
                        workbookSheets = loaded
                        sheetRows = loaded.firstOrNull()?.rows ?: listOf(listOf(""))
                        sheetFormats = loaded.firstOrNull()?.formats ?: emptyMap()
                        showSheets = true
                        showPdfReader = false
                        showWriter = false
                        statusMessage = if (isXlsx) "Workbook XLSX dibuka: ${loaded.size} sheet." else "File CSV dibuka."
                    } catch (error: Exception) {
                        statusMessage = "Tidak dapat membaca lembar kerja: ${error.localizedMessage ?: "format tidak didukung"}"
                    }
                }
            } else if (isDocx || selectedName?.endsWith(".txt", ignoreCase = true) == true || selectedMime == "text/plain") {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: byteArrayOf()
                    writerText = if (isDocx) DocxCodec.read(bytes) else bytes.toString(Charsets.UTF_8)
                    writerFileName = selectedName ?: if (isDocx) "Dokumen.docx" else "Dokumen.txt"
                    showWriter = true
                    showPdfReader = false
                    statusMessage = if (isDocx) "Dokumen Word dibuka (mode teks)." else "Dokumen teks dibuka."
                } catch (error: Exception) {
                    statusMessage = "Tidak dapat membaca dokumen: ${error.localizedMessage ?: "format tidak didukung"}"
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (showOfficeRecovery) {
            AlertDialog(
                onDismissRequest = { showOfficeRecovery = false },
                title = { Text("Pulihkan pekerjaan terakhir?") },
                text = { Text(if (officeDraftKind == "excel") "Ditemukan draf Excel yang belum disimpan." else "Ditemukan draf PowerPoint yang belum disimpan.") },
                confirmButton = {
                    TextButton(onClick = {
                        if (officeDraftKind == "excel") {
                            val encoded = officeDraftPrefs.getString("excel", "").orEmpty()
                            coroutineScope.launch {
                                runCatching {
                                    val sheets = withContext(Dispatchers.IO) {
                                        val autosave = java.io.File(context.filesDir, "excel_autosave.xlsx")
                                        val backup = java.io.File(context.filesDir, "excel_autosave.bak")
                                        val primaryBytes = autosave.takeIf { it.isFile }?.runCatching { readBytes() }?.getOrNull()
                                        val backupBytes = backup.takeIf { it.isFile }?.runCatching { readBytes() }?.getOrNull()
                                        val draftBytes = primaryBytes?.takeIf { runCatching { XlsxCodec.readWorkbook(it) }.isSuccess }
                                            ?: backupBytes?.takeIf { runCatching { XlsxCodec.readWorkbook(it) }.isSuccess }
                                            ?: Base64.decode(encoded, Base64.DEFAULT)
                                        XlsxCodec.readWorkbook(draftBytes)
                                    }
                                    workbookSheets = sheets
                                    sheetRows = sheets.firstOrNull()?.rows ?: listOf(listOf(""))
                                    sheetFormats = sheets.firstOrNull()?.formats ?: emptyMap()
                                    showSheets = true
                                    statusMessage = "Draf Excel berhasil dipulihkan."
                                }.onFailure { statusMessage = "Draf Excel tidak dapat dipulihkan: ${it.localizedMessage}" }
                            }
                        } else if (officeDraftKind == "powerpoint") {
                            val array = JSONArray(officeDraftPrefs.getString("slides", "[]"))
                            presentationSlides = (0 until array.length()).map { i ->
                                val item = array.getJSONObject(i)
                                OfficeSlide(item.optString("title"), item.optString("body"))
                            }.ifEmpty { listOf(OfficeSlide("Presentasi Baru", "")) }
                            presentationTheme = SlideTheme(
                                officeDraftPrefs.getString("theme_name", "Indigo") ?: "Indigo",
                                officeDraftPrefs.getString("theme_bg", "FFFFFF") ?: "FFFFFF",
                                officeDraftPrefs.getString("theme_panel", "EEF2FF") ?: "EEF2FF",
                                officeDraftPrefs.getString("theme_title", "312E81") ?: "312E81",
                                officeDraftPrefs.getString("theme_accent", "4F46E5") ?: "4F46E5"
                            )
                            showSlides = true
                            statusMessage = "Draf PowerPoint berhasil dipulihkan."
                        }
                        showOfficeRecovery = false
                    }) { Text("Pulihkan") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            officeDraftPrefs.edit().clear().apply()
                            officeDraftKind = ""
                            showOfficeRecovery = false
                        }) { Text("Hapus draf") }
                        TextButton(onClick = { showOfficeRecovery = false }) { Text("Nanti") }
                    }
                }
            )
        }
        if (showDraftRecovery) {
            AlertDialog(
                onDismissRequest = { showDraftRecovery = false },
                title = { Text("Pulihkan dokumen?") },
                text = {
                    Text("AOffice menemukan draf Writer yang tersimpan otomatis: $recoveredDraftName. Pulihkan teks terakhir yang dikerjakan?")
                },
                confirmButton = {
                    TextButton(onClick = {
                        writerText = recoveredDraft
                        writerFileName = recoveredDraftName
                        showWriter = true
                        showDraftRecovery = false
                        statusMessage = "Draf Writer berhasil dipulihkan."
                    }) { Text("Pulihkan") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            draftPrefs.edit().remove("writer_text").remove("writer_name").apply()
                            recoveredDraft = ""
                            showDraftRecovery = false
                        }) { Text("Hapus draf") }
                        TextButton(onClick = { showDraftRecovery = false }) { Text("Nanti") }
                    }
                }
            )
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Pengaturan Aksara", fontWeight = FontWeight.Bold)
                    Text("Atur perangkat dan pintasan kerja", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } },
                text = {
                    Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PERANGKAT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("🖨 Printer", fontWeight = FontWeight.SemiBold)
                                Text("Kelola layanan cetak, printer jaringan, atau Simpan sebagai PDF melalui Android.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = {
                                    showSettings = false
                                    runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_PRINT_SETTINGS)) }
                                        .onFailure { statusMessage = "Pengaturan printer tidak tersedia pada perangkat ini." }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Buka pengaturan printer") }
                            }
                        }
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("Bluetooth", fontWeight = FontWeight.SemiBold)
                                Text("Hubungkan keyboard, mouse, dan perangkat Bluetooth melalui pengaturan Android.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = {
                                    showSettings = false
                                    runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
                                        .onFailure { statusMessage = "Pengaturan Bluetooth tidak dapat dibuka." }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Buka pengaturan Bluetooth") }
                            }
                        }
                        Text("PINTASAN KEYBOARD", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Gunakan keyboard fisik. Dukungan pintasan bergantung pada aplikasi dan fokus editor.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val shortcuts = listOf(
                            "Ctrl + A" to "Pilih semua teks/isi aktif", "Ctrl + B" to "Tebal (Word)",
                            "Ctrl + C" to "Salin", "Ctrl + F" to "Cari", "Ctrl + I" to "Miring (Word)",
                            "Ctrl + N" to "Dokumen baru (pengembangan)", "Ctrl + O" to "Buka file (pengembangan)",
                            "Ctrl + P" to "Cetak", "Ctrl + S" to "Simpan", "Ctrl + U" to "Garis bawah (Word)",
                            "Ctrl + V" to "Tempel", "Ctrl + X" to "Potong", "Ctrl + Y" to "Ulangi", "Ctrl + Z" to "Urungkan",
                            "F1" to "Bantuan", "F2" to "Edit sel Excel / tebal Word", "F3" to "Cari",
                            "F4" to "Format sel Excel / miring Word", "F5" to "Cari dan ganti / navigasi",
                            "F6" to "Pindah tab menu", "F7" to "Tab Tinjau", "F8" to "Garis bawah Word",
                            "F9" to "Hitung ulang Excel / zoom Word", "F10" to "Menu File / menu editor",
                            "F11" to "Tampilan / zoom", "F12" to "Simpan DOCX/XLSX"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            shortcuts.forEach { (keyName, description) ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(keyName, modifier = Modifier.width(104.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(description, modifier = Modifier.weight(1f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                            }
                        }
                        Text("TENTANG", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Aksara • $appVersion", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Aplikasi produktivitas dokumen Android. Versi dibaca langsung dari paket aplikasi.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { runCatching {
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://github.com/harmanibike/AOffice")))
                        } }) { Text("Proyek Aksara di GitHub") }
                    }
                },
                confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Tutup") } }
            )
        }
        if (showAbout) {
            AlertDialog(
                onDismissRequest = { showAbout = false },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Tentang Aksara", fontWeight = FontWeight.Bold)
                        Text("Ruang kerja dokumen Android", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Aksara", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary)
                                Text(appVersion,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 13.sp)
                            }
                        }
                        Text("Aplikasi produktivitas untuk membuat, membuka, dan mengelola dokumen Word, spreadsheet, presentasi, PDF, serta buku EPUB.",
                            fontSize = 14.sp)
                        Text("Dirancang agar ringan dan dapat digunakan secara offline. File tetap berada di penyimpanan perangkat Anda.",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/harmanibike/AOffice")
                                ))
                            }
                        }) {
                            Text("Lihat proyek di GitHub")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAbout = false }) { Text("Tutup") }
                }
            )
        }
        if (showCreateFileMenu) {
            AlertDialog(
                onDismissRequest = { showCreateFileMenu = false },
                title = { Text("Buat file baru") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = {
                                draftPrefs.edit().remove("writer_text").remove("writer_name").apply()
                                recoveredDraft = ""
                                writerText = ""
                                writerTable = null
                                writerBold = false
                                writerItalic = false
                                writerFontSize = 12
                                writerFontFamily = "Arial"
                                writerMarginMm = 25
                                writerFileName = "Dokumen Baru.docx"
                                statusMessage = ""
                                showCreateFileMenu = false
                                showWriter = true
                            }
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Word — Dokumen DOCX", fontWeight = FontWeight.SemiBold)
                                Text("Buat dan edit dokumen teks", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = {
                                officeDraftPrefs.edit().remove("kind").remove("excel").apply()
                                sheetRows = List(100) { List(12) { "" } }
                                sheetFormats = emptyMap()
                                workbookSheets = listOf(XlsxSheet("Sheet1", sheetRows))
                                statusMessage = ""
                                showCreateFileMenu = false
                                showSheets = true
                            }
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Excel — Buku kerja XLSX", fontWeight = FontWeight.SemiBold)
                                Text("Buat tabel, data, dan rumus", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = {
                                vectorItems = CdrStudioCodec.newDocument().toList()
                                statusMessage = "Kanvas desain baru dibuat."
                                showCreateFileMenu = false
                                showVectorStudio = true
                            }
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Design — Desain vektor SVG", fontWeight = FontWeight.SemiBold)
                                Text("Buat sampul, banner, poster, dan background", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = {
                                officeDraftPrefs.edit().remove("kind").remove("slides").apply()
                                presentationSlides = listOf(OfficeSlide("Presentasi Baru", ""))
                                presentationTheme = SlideTheme("Indigo", "FFFFFF", "EEF2FF", "312E81", "4F46E5")
                                statusMessage = ""
                                showCreateFileMenu = false
                                showSlides = true
                            }
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("PowerPoint — Presentasi PPTX", fontWeight = FontWeight.SemiBold)
                                Text("Buat presentasi dengan slide baru", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCreateFileMenu = false }) { Text("Tutup") }
                }
            )
        }
        when {
            showVectorStudio -> VectorStudioScreen(
                initialItems = vectorItems,
                onSaveSvg = { svg -> pendingSvg = svg; saveSvg.launch("Desain Aksara.svg") },
                onOpenSvg = { openSvg.launch(arrayOf("image/svg+xml", "image/svg", "text/xml", "application/xml")) },
                onOpenCdr = { statusMessage = "Format CDR asli belum didukung. Ekspor file dari CorelDRAW sebagai SVG, lalu impor SVG di sini." },
                onBack = { showVectorStudio = false }
            )
            showSlides -> SlidesStudioScreen(
                slides = presentationSlides,
                onSlidesChange = { presentationSlides = it },
                onExport = { theme -> presentationTheme = theme; savePptx.launch("Presentasi Baru.pptx") },
                onPrint = { printHtmlDocument(context, "Presentasi", slidesPrintHtml(presentationSlides, presentationTheme)) },
                onBack = { showSlides = false }
            )
            showSheets -> SheetsScreen(
                rows = sheetRows,
                formats = sheetFormats,
                initialSheets = workbookSheets,
                onWorkbookChange = { workbookSheets = it },
                onFormatChange = { address, format -> sheetFormats = sheetFormats + (address to format) },
                status = statusMessage,
                onAddRow = {
                    if (sheetRows.size < 1_048_576) sheetRows = sheetRows + listOf(List((sheetRows.firstOrNull()?.size ?: 12).coerceAtMost(16_384)) { "" })
                },
                onAddColumn = {
                    if ((sheetRows.maxOfOrNull { it.size } ?: 0) < 16_384) sheetRows = sheetRows.map { it + "" }
                },
                onSave = { saveCsv.launch("Lembar Kerja.csv") },
                onSaveXlsx = { saveXlsx.launch("Lembar Kerja.xlsx") },
                onPrint = { printHtmlDocument(context, "Lembar Kerja", excelPrintHtml(workbookSheets.map { it.copy(rows = if (it.name == workbookSheets.firstOrNull()?.name) sheetRows else it.rows) })) },
                onBack = { showSheets = false },
                onLoadSheet = { newRows, newFormats -> sheetRows = newRows; sheetFormats = newFormats }
            )
            showWriter -> WriterScreen(
                fileName = writerFileName,
                text = writerText,
                table = writerTable,
                onTableChange = { writerTable = it },
                status = statusMessage,
                bold = writerBold,
                italic = writerItalic,
                underline = writerUnderline,
                paragraphAlignment = writerParagraphAlignment,
                lineSpacing = writerLineSpacing,
                fontSize = writerFontSize,
                fontFamilyName = writerFontFamily,
                marginMm = writerMarginMm,
                imageUris = writerImages,
                imageLayout = writerImageLayout,
                onImageLayoutChange = { writerImageLayout = it },
                columnCount = writerColumnCount,
                onColumnCountChange = { writerColumnCount = it },
                onInsertImage = { insertWriterImages.launch(arrayOf("image/*")) },
                onRemoveImage = { uri -> writerImages = writerImages - uri },
                onMarginChange = { writerMarginMm = it },
                onBoldChange = { writerBold = it },
                onItalicChange = { writerItalic = it },
                onUnderlineChange = { writerUnderline = it },
                onParagraphAlignmentChange = { writerParagraphAlignment = it },
                onLineSpacingChange = { writerLineSpacing = it },
                onFontSizeChange = { writerFontSize = it },
                onFontFamilyChange = { writerFontFamily = it },
                onTextChange = { writerText = it },
                onSave = {
                    val suggested = if (writerFileName.endsWith(".txt", true)) writerFileName
                        else "$writerFileName.txt"
                    saveText.launch(suggested)
                },
                onPrint = { printHtmlDocument(context, writerFileName, wordPrintHtml(writerText, writerFileName, writerFontFamily, writerFontSize, writerBold, writerItalic, writerUnderline)) },
                onSaveDocx = {
                    val suggested = writerFileName.substringBeforeLast(".").ifBlank { "Dokumen" } + ".docx"
                    saveDocx.launch(suggested)
                },
                onNewDocument = {
                    writerFileName = "Dokumen Baru.txt"
                    writerText = ""
                    writerTable = null
                    writerImages = emptyList()
                    writerBold = false
                    writerItalic = false
                    writerUnderline = false
                    writerParagraphAlignment = "Kiri"
                    writerLineSpacing = 1f
                    writerFontSize = 12
                    writerFontFamily = "Arial"
                    writerColumnCount = 1
                    statusMessage = "Dokumen baru dibuat."
                },
                onBack = { showWriter = false }
            )
            showPdfReader && selectedUri != null -> PdfReaderScreen(
                uri = selectedUri!!,
                fileName = selectedName ?: "Dokumen PDF",
                onBack = { showPdfReader = false }
            )
            else -> Column(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isTabletLayout) 36.dp else if (screenWidthDp <= 360) 12.dp else 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF185ABD),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(
                            horizontal = if (screenWidthDp <= 360) 13.dp else 16.dp,
                            vertical = 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(13.dp), color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text("A", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Aksara", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                Text("Ruang kerja dokumen Anda", color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, maxLines = 1)
                            }
                            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.18f)) {
                                Text("OFFLINE", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showSettings = true }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                            ) { Text("⚙ Pengaturan", fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = { showAbout = true }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                            ) { Text("Tentang", fontSize = 12.sp) }
                        }
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Apa yang ingin Anda buat?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Buat dokumen baru atau lanjutkan pekerjaan dari file perangkat.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Button(onClick = { showCreateFileMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("+ Buat file baru")
                        }
                        OutlinedButton(onClick = { openDocument.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Buka file dari perangkat")
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Buat baru", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("5 alat utama", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 5.dp))
                }
                if (isTabletLayout) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OfficeToolCard("W", "Word", "Dokumen • DOCX / TXT", Modifier.weight(1f), onClick = {
                            writerText = ""; writerTable = null; writerBold = false; writerItalic = false; writerFontSize = 12; writerFontFamily = "Arial"; writerMarginMm = 25
                            writerFileName = "Dokumen Baru.txt"; statusMessage = ""; showWriter = true
                        })
                        OfficeToolCard("X", "Excel", "Spreadsheet • XLSX / CSV", Modifier.weight(1f), onClick = {
                            sheetRows = List(100) { List(12) { "" } }
                            sheetFormats = emptyMap(); workbookSheets = listOf(XlsxSheet("Sheet1", sheetRows))
                            statusMessage = ""; showSheets = true
                        })
                        OfficeToolCard("P", "PowerPoint", "Presentasi • PPTX", Modifier.weight(1f), onClick = {
                            presentationSlides = listOf(OfficeSlide("Presentasi Baru", ""))
                            statusMessage = ""; showSlides = true
                        })
                        OfficeToolCard("PDF", "PDF", "Pembaca dokumen PDF", Modifier.weight(1f), onClick = {
                            openDocument.launch(arrayOf("application/pdf"))
                        })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OfficeToolCard("D", "Design", "Sampul • banner • vektor", Modifier.weight(1f), onClick = {
                            vectorItems = CdrStudioCodec.newDocument().toList()
                            statusMessage = "Kanvas desain baru dibuat."
                            showVectorStudio = true
                        })
                        Spacer(Modifier.weight(3f))
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeToolCard("W", "Word", "Dokumen • DOCX / TXT", Modifier.weight(1f), onClick = {
                            writerText = ""; writerBold = false; writerItalic = false; writerFontSize = 12; writerFontFamily = "Arial"; writerMarginMm = 25
                            writerFileName = "Dokumen Baru.txt"; statusMessage = ""; showWriter = true
                        })
                        OfficeToolCard("X", "Excel", "Spreadsheet • XLSX / CSV", Modifier.weight(1f), onClick = {
                            sheetRows = List(100) { List(12) { "" } }
                            sheetFormats = emptyMap(); workbookSheets = listOf(XlsxSheet("Sheet1", sheetRows))
                            statusMessage = ""; showSheets = true
                        })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeToolCard("P", "PowerPoint", "Presentasi • PPTX", Modifier.weight(1f), onClick = {
                            presentationSlides = listOf(OfficeSlide("Presentasi Baru", ""))
                            statusMessage = ""; showSlides = true
                        })
                        OfficeToolCard("PDF", "PDF", "Pembaca dokumen PDF", Modifier.weight(1f), onClick = {
                            openDocument.launch(arrayOf("application/pdf"))
                        })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeToolCard("D", "Design", "Sampul • banner • vektor", Modifier.weight(1f), onClick = {
                            vectorItems = CdrStudioCodec.newDocument().toList()
                            statusMessage = "Kanvas desain baru dibuat."
                            showVectorStudio = true
                        })
                        Spacer(Modifier.weight(1f))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Format yang didukung", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("DOCX", "TXT", "XLSX", "CSV", "PPTX", "PDF", "EPUB").forEach { format ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(format, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text("Akses file", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(selectedName ?: "Belum ada file dibuka", fontWeight = FontWeight.SemiBold)
                                Text(if (selectedUri == null) "Pilih file DOCX, XLSX, PPTX, TXT, CSV, PDF atau EPUB dari penyimpanan."
                                    else selectedMime ?: "File lokal", fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("›", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        if (selectedUri != null && (selectedMime == "application/pdf" || selectedName?.endsWith(".pdf", true) == true)) {
                            OutlinedButton(onClick = { showPdfReader = true }, modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan membaca PDF") }
                        }
                    }
                }
                if (statusMessage.isNotBlank()) {
                    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(statusMessage, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 13.sp)
                    }
                }
                Text("Aksara 0.6.2 • Bekerja offline • File tersimpan di perangkat",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
        }
    }
}


private fun htmlEscape(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;")
    .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

private fun printHtmlDocument(context: Context, title: String, content: String) {
    val html = """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>
        @page{size:A4;margin:18mm}body{font-family:Arial,sans-serif;color:#202124;font-size:11pt;line-height:1.45}
        table{border-collapse:collapse;width:100%;font-size:9pt}td,th{border:1px solid #aeb6bf;padding:5px;vertical-align:top}
        h1{font-size:20pt} .slide{page-break-after:always;min-height:230mm;box-sizing:border-box;padding:18mm 10mm}
        .slide:last-child{page-break-after:auto}
        </style></head><body>$content</body></html>"""
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = view.createPrintDocumentAdapter(title)
            manager.print(title, adapter, PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("aksara", "Aksara", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun wordPrintHtml(text: String, title: String, font: String, size: Int, bold: Boolean, italic: Boolean, underline: Boolean): String {
    val style = "font-family:'${htmlEscape(font)}';font-size:${size}pt;font-weight:${if (bold) "bold" else "normal"};font-style:${if (italic) "italic" else "normal"};text-decoration:${if (underline) "underline" else "none"}"
    val paragraphs = text.split("\n").joinToString("") { "<p>${htmlEscape(it).ifBlank { "&nbsp;" }}</p>" }
    return "<h1>${htmlEscape(title.substringBeforeLast('.', title))}</h1><div style=\"$style\">$paragraphs</div>"
}

private fun excelPrintHtml(sheets: List<XlsxSheet>): String = sheets.joinToString("") { sheet ->
    val rows = sheet.rows.take(500).joinToString("") { row ->
        "<tr>" + row.take(30).joinToString("") { "<td>${htmlEscape(it)}</td>" } + "</tr>"
    }
    "<h2>${htmlEscape(sheet.name)}</h2><table>$rows</table>"
}

private fun slidesPrintHtml(slides: List<OfficeSlide>, theme: SlideTheme): String = slides.mapIndexed { index, slide ->
    "<section class=\"slide\" style=\"background:#${theme.background};color:#${theme.title}\"><small>Slide ${index + 1}</small><h1>${htmlEscape(slide.title)}</h1><p style=\"white-space:pre-wrap\">${htmlEscape(slide.body)}</p></section>"
}.joinToString("")

private fun printPdfPage(context: Context, fileName: String, pageNumber: Int, bitmap: Bitmap) {
    val bytes = java.io.ByteArrayOutputStream().use { output ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        output.toByteArray()
    }
    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    printHtmlDocument(context, "$fileName - halaman $pageNumber",
        "<h2>${htmlEscape(fileName)} — halaman $pageNumber</h2><img style=\"width:100%;height:auto\" src=\"data:image/png;base64,$encoded\"/>")
}

private const val SHEET_MAX_ROWS = 1_048_576
private const val SHEET_MAX_COLUMNS = 16_384

private data class SheetTab(val name: String, val rows: List<List<String>>, val formats: Map<String, String>, val hidden: Boolean = false, val protected: Boolean = false, val tabColor: Long = 0xFF217346, val columnWidths: Map<Int, Int> = emptyMap(), val rowHeights: Map<Int, Int> = emptyMap(), val mergedCells: List<String> = emptyList(), val chartMetadata: String = "")

private data class SheetChartState(val range: String, val type: String, val title: String, val values: List<Pair<String, Float>>)

private fun encodeSheetChartState(state: SheetChartState): String = JSONObject().apply {
    put("range", state.range)
    put("type", state.type)
    put("title", state.title)
    put("values", JSONArray().apply {
        state.values.forEach { (label, value) ->
            put(JSONObject().put("label", label).put("value", value.toDouble()))
        }
    })
}.toString()

private fun decodeSheetChartState(raw: String): SheetChartState? = runCatching {
    val json = JSONObject(raw)
    val array = json.optJSONArray("values") ?: JSONArray()
    val values = (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val label = item.optString("label")
        val value = item.optDouble("value", Double.NaN)
        if (value.isNaN() || value.isInfinite()) null else label to value.toFloat()
    }
    if (values.isEmpty()) null else SheetChartState(
        json.optString("range", "A1:B5"),
        json.optString("type", "Kolom"),
        json.optString("title", "Grafik data"),
        values
    )
}.getOrNull()

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SheetsScreen(
    rows: List<List<String>>,
    formats: Map<String, String>,
    onFormatChange: (String, String) -> Unit,
    status: String,
    onAddRow: () -> Unit,
    onAddColumn: () -> Unit,
    onSave: () -> Unit,
    onSaveXlsx: (List<XlsxSheet>) -> Unit,
    onPrint: () -> Unit,
    onBack: () -> Unit,
    onLoadSheet: (List<List<String>>, Map<String, String>) -> Unit,
    initialSheets: List<XlsxSheet>,
    onWorkbookChange: (List<XlsxSheet>) -> Unit
) {
    var selectedRow by remember { mutableIntStateOf(0) }
    var selectedColumn by remember { mutableIntStateOf(0) }
    var selectedAxis by remember { mutableStateOf("cell") }
    val sheetContext = LocalContext.current
    val sheetKeyboard = LocalSoftwareKeyboardController.current
    var sheetHasPhysicalKeyboard by remember {
        mutableStateOf(InputDevice.getDeviceIds().any { id ->
            val device = InputDevice.getDevice(id)
            device != null && !device.isVirtual &&
                (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
        })
    }
    var focusedCellAddress by remember { mutableStateOf<String?>(null) }
    DisposableEffect(sheetContext) {
        val manager = sheetContext.getSystemService(Context.INPUT_SERVICE) as? InputManager
        fun refreshKeyboard() {
            sheetHasPhysicalKeyboard = InputDevice.getDeviceIds().any { id ->
                val device = InputDevice.getDevice(id)
                device != null && !device.isVirtual &&
                    (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
            }
        }
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshKeyboard()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshKeyboard()
            override fun onInputDeviceChanged(deviceId: Int) = refreshKeyboard()
        }
        refreshKeyboard()
        manager?.registerInputDeviceListener(listener, null)
        onDispose { manager?.unregisterInputDeviceListener(listener) }
    }
    // Selecting a cell is a viewing action; the formula/input bar is the explicit edit area.
    LaunchedEffect(sheetHasPhysicalKeyboard) {
        if (sheetHasPhysicalKeyboard) sheetKeyboard?.hide()
    }
    var sheetZoom by remember { mutableStateOf(0.7f) }
    var pinchScale by remember { mutableStateOf(1f) }
    LaunchedEffect(pinchScale) {
        if (pinchScale != 1f) {
            delay(120)
            sheetZoom = (sheetZoom * pinchScale).coerceIn(0.55f, 2.25f)
            pinchScale = 1f
        }
    }
    var ribbonTab by remember { mutableStateOf("Home") }
    var showMobileRibbonContent by remember { mutableStateOf(false) }
    var tabs by remember(initialSheets) { mutableStateOf(initialSheets.map { SheetTab(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) }.ifEmpty { listOf(SheetTab("Sheet1", rows, formats)) }) }
    var activeTab by remember { mutableIntStateOf(0) }
    var renameValue by remember { mutableStateOf("Sheet1") }
    var targetSheetPosition by remember { mutableStateOf("1") }
    var showSheetManager by remember { mutableStateOf(false) }
    var workbookNotice by remember { mutableStateOf("") }
    val restoredChart = remember(initialSheets) { decodeSheetChartState(initialSheets.firstOrNull()?.chartMetadata.orEmpty()) }
    var chartRangeText by remember(initialSheets) { mutableStateOf(restoredChart?.range ?: "A1:B5") }
    var chartType by remember(initialSheets) { mutableStateOf(restoredChart?.type ?: "Kolom") }
    var chartTitle by remember(initialSheets) { mutableStateOf(restoredChart?.title ?: "Grafik data") }
    var chartVisible by remember(initialSheets) { mutableStateOf(restoredChart != null) }
    var chartValues by remember(initialSheets) { mutableStateOf(restoredChart?.values ?: emptyList()) }
    var chartOffsetX by remember { mutableStateOf(0f) }
    var chartOffsetY by remember { mutableStateOf(0f) }
    var chartScale by remember { mutableStateOf(1f) }
    var diagramVisible by remember { mutableStateOf(false) }
    var diagramTitle by remember { mutableStateOf("Alur proses") }
    var diagramType by remember { mutableStateOf("Proses") }
    var diagramSteps by remember { mutableStateOf("Mulai\nProses\nKeputusan\nSelesai") }
    var clipboardCell by remember { mutableStateOf<String?>(null) }
    var contextMenuCellKey by remember { mutableIntStateOf(-1) }
    val sheetClipboardManager = LocalClipboardManager.current
    var searchText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var filterText by remember { mutableStateOf("") }
    var filterEnabled by remember { mutableStateOf(false) }
    var mergeRangeText by remember { mutableStateOf("A1:B2") }
    var undoHistory by remember { mutableStateOf<List<List<SheetTab>>>(emptyList()) }
    var redoHistory by remember { mutableStateOf<List<List<SheetTab>>>(emptyList()) }
    var customColumnWidths by remember(activeTab, initialSheets) { mutableStateOf(tabs.getOrNull(activeTab)?.columnWidths.orEmpty()) }
    var customRowHeights by remember(activeTab, initialSheets) { mutableStateOf(tabs.getOrNull(activeTab)?.rowHeights.orEmpty()) }
    val active = tabs.getOrNull(activeTab) ?: SheetTab("Sheet1", rows, formats)
    // Keep the worksheet canvas Excel-like even when an imported sheet only contains A1:C3.
    // The backing data grows to this visible baseline when the user edits or pastes into the blank area.
    // AbstractList membentuk baris dan sel kosong hanya saat baris diminta UI/rumus.
    // Ini menghindari menyalin dan mengisi padding seluruh workbook setiap recomposition.
    val sourceRows = active.rows
    val rowCount = maxOf(100, sourceRows.size).coerceAtMost(SHEET_MAX_ROWS)
    val columnCount = maxOf(12, sourceRows.maxOfOrNull { it.size } ?: 1).coerceAtMost(SHEET_MAX_COLUMNS)
    // Stabilkan instance grid agar perhitungan turunan tidak diulang pada setiap recomposition.
    val gridRows = remember(sourceRows, rowCount, columnCount) {
        object : AbstractList<List<String>>() {
            override val size: Int = rowCount
            override fun get(index: Int): List<String> {
                if (index !in 0 until size) throw IndexOutOfBoundsException("Row $index outside 0 until $size")
                val row = sourceRows.getOrNull(index).orEmpty().take(SHEET_MAX_COLUMNS)
                return if (row.size >= columnCount) row else row + List(columnCount - row.size) { "" }
            }
        }
    }
    val gridFormats = active.formats
    val displayRows = remember(sourceRows, rowCount, columnCount, selectedColumn, filterText, filterEnabled) {
        if (!filterEnabled || filterText.isBlank()) {
            // Daftar baris lazy: jangan alokasikan IndexedValue untuk seluruh workbook.
            object : AbstractList<IndexedValue<List<String>>>() {
                override val size: Int = rowCount
                override fun get(index: Int): IndexedValue<List<String>> {
                    if (index !in 0 until size) throw IndexOutOfBoundsException("Row $index outside 0 until $size")
                    return IndexedValue(index, gridRows[index])
                }
            }
        } else {
            buildList {
                for (index in 0 until rowCount) {
                    val row = gridRows[index]
                    if (index == 0 || row.getOrNull(selectedColumn).orEmpty().contains(filterText, ignoreCase = true)) {
                        add(IndexedValue(index, row))
                    }
                }
            }
        }
    }
    // Parse merged ranges once per sheet change, not repeatedly for every visible cell.
    val mergedRanges = remember(active.mergedCells) {
        active.mergedCells.mapNotNull { ref ->
            val match = Regex("^([A-Z]+)([0-9]+):([A-Z]+)([0-9]+)$").matchEntire(ref.uppercase())
                ?: return@mapNotNull null
            fun colNumber(value: String): Int = value.fold(0) { acc, ch -> acc * 26 + (ch.code - 64) }
            val startCol = colNumber(match.groupValues[1]) - 1
            val startRow = match.groupValues[2].toIntOrNull()?.minus(1) ?: return@mapNotNull null
            val endCol = colNumber(match.groupValues[3]) - 1
            val endRow = match.groupValues[4].toIntOrNull()?.minus(1) ?: return@mapNotNull null
            if (startRow != endRow || endCol <= startCol) null
            else (startRow to startCol) to endCol
        }.toMap()
    }
    val mergedCoveredCells = remember(mergedRanges) {
        mergedRanges.flatMap { (start, endCol) ->
            (start.second + 1..endCol).map { start.first to it }
        }.toSet()
    }
    val selectedAddress = "${sheetColumnName(selectedColumn + 1)}${selectedRow + 1}"
    val selectedValue = gridRows.getOrNull(selectedRow)?.getOrNull(selectedColumn).orEmpty()
    var cellEditDraft by remember(selectedAddress, selectedValue) { mutableStateOf(selectedValue) }
    val selectedFormat = gridFormats[selectedAddress] ?: "Umum"

    // Dynamic-array formulas spill into adjacent empty cells, while preserving existing cell content.
    val dynamicArrayCells = remember(sourceRows, rowCount, columnCount) {
        buildMap<Pair<Int, Int>, String> {
            gridRows.forEachIndexed { formulaRow, cells ->
                cells.forEachIndexed { formulaColumn, raw ->
                    if (raw.trimStart().startsWith("=")) {
                        val array = FormulaEngine.evaluateArrayFormula(raw, gridRows) ?: return@forEachIndexed
                        array.forEachIndexed { offsetRow, resultRow ->
                            resultRow.forEachIndexed { offsetColumn, result ->
                                val targetRow = formulaRow + offsetRow
                                val targetColumn = formulaColumn + offsetColumn
                                val isAnchor = offsetRow == 0 && offsetColumn == 0
                                val targetIsEmpty = gridRows.getOrNull(targetRow)?.getOrNull(targetColumn).isNullOrBlank()
                                if (isAnchor || targetIsEmpty) put(targetRow to targetColumn, result)
                            }
                        }
                    }
                }
            }
        }
    }
    val selectedResult = remember(gridRows, selectedRow, selectedColumn, dynamicArrayCells) {
        dynamicArrayCells[selectedRow to selectedColumn]
            ?: FormulaEngine.evaluateCell(gridRows, selectedRow, selectedColumn)
    }
    val displayedResult = formatSheetDisplay(selectedResult, gridFormats[selectedAddress] ?: "Umum")
    val horizontalGrid = rememberScrollState()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val rowHeaderWidth = (when { screenWidthDp <= 360 -> 36.dp; screenWidthDp >= 700 -> 52.dp; else -> 48.dp }) * sheetZoom
    // Lebar kolom standar seperti spreadsheet desktop; 12 kolom awal digeser horizontal.
    val baseCellWidth = 108.dp
    val cellWidth = baseCellWidth * sheetZoom
    // Prefix sum lebar kolom: rentang sel gabungan dapat dihitung O(1).
    val columnWidthPrefix = remember(customColumnWidths, columnCount, baseCellWidth.value) {
        IntArray(columnCount + 1).also { prefix ->
            for (column in 0 until columnCount) {
                prefix[column + 1] = prefix[column] +
                    (customColumnWidths[column] ?: baseCellWidth.value.toInt())
            }
        }
    }
    val isTabletLayout = screenWidthDp >= 700
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.primary

    fun updateDimensions(widths: Map<Int, Int> = customColumnWidths, heights: Map<Int, Int> = customRowHeights) {
        customColumnWidths = widths
        customRowHeights = heights
        tabs = tabs.mapIndexed { index, tab ->
            if (index == activeTab) tab.copy(columnWidths = widths, rowHeights = heights) else tab
        }
        onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
    }
    fun updateMergedRanges(addRange: Boolean) {
        val range = mergeRangeText.trim().uppercase()
        val valid = Regex("^[A-Z]+[1-9][0-9]*:[A-Z]+[1-9][0-9]*$").matches(range)
        if (!valid) {
            workbookNotice = "Format rentang tidak valid. Contoh: A1:B2."
            return
        }
        val parts = range.split(":")
        val rowA = Regex("[0-9]+$").find(parts[0])?.value?.toIntOrNull()
        val rowB = Regex("[0-9]+$").find(parts[1])?.value?.toIntOrNull()
        if (rowA != rowB) {
            workbookNotice = "Untuk saat ini, gabung horizontal dalam satu baris (contoh A1:C1)."
            return
        }
        if (parts[0] == parts[1]) {
            workbookNotice = "Pilih minimal dua sel untuk digabung."
            return
        }
        val current = active.mergedCells
        val updatedRanges = if (addRange) {
            if (range in current) current else current + range
        } else current.filterNot { it.equals(range, ignoreCase = true) }
        if (updatedRanges == current) {
            workbookNotice = if (addRange) "Rentang sudah digabung." else "Rentang tersebut tidak ditemukan."
            return
        }
        tabs = tabs.mapIndexed { index, tab ->
            if (index == activeTab) tab.copy(mergedCells = updatedRanges) else tab
        }
        onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
        workbookNotice = if (addRange) "Rentang $range ditandai untuk digabung dan disimpan ke XLSX." else "Penggabungan $range dibatalkan."
    }
    fun replaceActive(
        newRows: List<List<String>> = gridRows,
        newFormats: Map<String, String> = gridFormats,
        newColumnWidths: Map<Int, Int> = active.columnWidths,
        newRowHeights: Map<Int, Int> = active.rowHeights,
        newMergedCells: List<String> = active.mergedCells
    ) {
        // Semua jalur perubahan data dibatasi ke ukuran maksimum format Excel.
        val boundedRows = newRows.take(SHEET_MAX_ROWS).map { it.take(SHEET_MAX_COLUMNS) }
        val updated = tabs.mapIndexed { index, tab ->
            if (index == activeTab) tab.copy(rows = boundedRows, formats = newFormats, columnWidths = newColumnWidths, rowHeights = newRowHeights, mergedCells = newMergedCells) else tab
        }
        if (updated != tabs) {
            undoHistory = (undoHistory + listOf(tabs)).takeLast(50)
            redoHistory = emptyList()
        }
        tabs = updated
        onWorkbookChange(updated.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
        // Keep the parent document state synchronized so CSV export always saves the active sheet.
        onLoadSheet(boundedRows, newFormats)
    }
    fun applyFormatToSelection(format: String) {
        val updated = gridFormats.toMutableMap()
        val rowLimit = gridRows.size
        val columnLimit = maxOf(1, gridRows.maxOfOrNull { it.size } ?: 1)
        when (selectedAxis) {
            "row" -> {
                val row = selectedRow.coerceIn(0, maxOf(0, rowLimit - 1))
                for (column in 0 until columnLimit) {
                    val address = "${sheetColumnName(column + 1)}${row + 1}"
                    updated[address] = format
                    onFormatChange(address, format)
                }
            }
            "column" -> {
                val column = selectedColumn.coerceIn(0, maxOf(0, columnLimit - 1))
                for (row in 0 until rowLimit) {
                    val address = "${sheetColumnName(column + 1)}${row + 1}"
                    updated[address] = format
                    onFormatChange(address, format)
                }
            }
            "all" -> {
                for (row in 0 until rowLimit) for (column in 0 until columnLimit) {
                    val address = "${sheetColumnName(column + 1)}${row + 1}"
                    updated[address] = format
                    onFormatChange(address, format)
                }
            }
            else -> {
                updated[selectedAddress] = format
                onFormatChange(selectedAddress, format)
            }
        }
        replaceActive(newFormats = updated)
        workbookNotice = when (selectedAxis) {
            "row" -> "Format diterapkan ke baris ${selectedRow + 1}."
            "column" -> "Format diterapkan ke kolom ${sheetColumnName(selectedColumn + 1)}."
            "all" -> "Format diterapkan ke seluruh lembar."
            else -> "Format diterapkan ke sel $selectedAddress."
        }
    }
    fun insertSelectedRow(at: Int) {
        if (gridRows.size >= SHEET_MAX_ROWS) { workbookNotice = "Batas maksimum 1.048.576 baris sudah tercapai."; return }
        val result = transformSheetStructure(gridRows, gridFormats, at, true, true)
        val movedHeights = active.rowHeights.mapNotNull { (row, height) ->
            when { row >= at -> (row + 1).takeIf { it < SHEET_MAX_ROWS }?.let { it to height }; else -> row to height }
        }.toMap()
        replaceActive(newRows = result.first, newFormats = result.second, newRowHeights = movedHeights, newMergedCells = transformMergedRanges(active.mergedCells, at, true, true))
        selectedRow = at.coerceIn(0, SHEET_MAX_ROWS - 1)
        workbookNotice = "Baris baru disisipkan."
    }
    fun insertSelectedColumn(at: Int) {
        if (columnCount >= SHEET_MAX_COLUMNS) { workbookNotice = "Batas maksimum 16.384 kolom (XFD) sudah tercapai."; return }
        val result = transformSheetStructure(gridRows, gridFormats, at, false, true)
        val movedWidths = active.columnWidths.mapNotNull { (column, width) ->
            when { column >= at -> (column + 1).takeIf { it < SHEET_MAX_COLUMNS }?.let { it to width }; else -> column to width }
        }.toMap()
        replaceActive(newRows = result.first, newFormats = result.second, newColumnWidths = movedWidths, newMergedCells = transformMergedRanges(active.mergedCells, at, false, true))
        selectedColumn = at.coerceIn(0, SHEET_MAX_COLUMNS - 1)
        workbookNotice = "Kolom baru disisipkan."
    }
    fun deleteSelectedRow() {
        if (gridRows.size <= 1) { workbookNotice = "Minimal satu baris harus tersisa."; return }
        val result = transformSheetStructure(gridRows, gridFormats, selectedRow, true, false)
        val movedHeights = active.rowHeights.mapNotNull { (row, height) ->
            when { row == selectedRow -> null; row > selectedRow -> (row - 1) to height; else -> row to height }
        }.toMap()
        replaceActive(newRows = result.first, newFormats = result.second, newRowHeights = movedHeights, newMergedCells = transformMergedRanges(active.mergedCells, selectedRow, true, false))
        selectedRow = selectedRow.coerceAtMost((result.first.size - 1).coerceAtLeast(0))
        workbookNotice = "Baris terpilih telah dihapus."
    }
    fun deleteSelectedColumn() {
        if (columnCount <= 1) { workbookNotice = "Minimal satu kolom harus tersisa."; return }
        val result = transformSheetStructure(gridRows, gridFormats, selectedColumn, false, false)
        val movedWidths = active.columnWidths.mapNotNull { (column, width) ->
            when { column == selectedColumn -> null; column > selectedColumn -> (column - 1) to width; else -> column to width }
        }.toMap()
        replaceActive(newRows = result.first, newFormats = result.second, newColumnWidths = movedWidths, newMergedCells = transformMergedRanges(active.mergedCells, selectedColumn, false, false))
        selectedColumn = selectedColumn.coerceAtMost((columnCount - 2).coerceAtLeast(0))
        workbookNotice = "Kolom terpilih telah dihapus."
    }
    fun copyRange(cut: Boolean) {
        val match = Regex("^([A-Z]+)([1-9][0-9]*):([A-Z]+)([1-9][0-9]*)$").matchEntire(mergeRangeText.trim().uppercase())
        if (match == null) { workbookNotice = "Rentang tidak valid. Contoh A1:C3."; return }
        fun colNumber(value: String): Int = value.fold(0) { acc, ch -> acc * 26 + (ch.code - 64) } - 1
        val aCol = colNumber(match.groupValues[1]); val aRow = match.groupValues[2].toInt() - 1
        val bCol = colNumber(match.groupValues[3]); val bRow = match.groupValues[4].toInt() - 1
        val top = minOf(aRow, bRow); val bottom = maxOf(aRow, bRow)
        val left = minOf(aCol, bCol); val right = maxOf(aCol, bCol)
        val matrix = (top..bottom).map { r -> (left..right).map { c -> gridRows.getOrNull(r)?.getOrNull(c).orEmpty() } }
        clipboardCell = matrix.joinToString("\\n") { it.joinToString("\\t") }
        if (cut) {
            if (active.protected) { workbookNotice = "Sheet dilindungi. Nonaktifkan proteksi untuk memotong."; return }
            val changed = gridRows.mapIndexed { r, row ->
                row.mapIndexed { c, value -> if (r in top..bottom && c in left..right) "" else value }
            }
            replaceActive(newRows = changed)
        }
        workbookNotice = if (cut) "Rentang dipotong dan siap ditempel." else "Rentang disalin ke clipboard Aksara."
    }
    fun updateCell(row: Int, column: Int, value: String) {
        if (row !in 0 until SHEET_MAX_ROWS || column !in 0 until SHEET_MAX_COLUMNS) {
            workbookNotice = "Batas maksimum Excel: 1.048.576 baris (1–1.048.576) dan 16.384 kolom (A–XFD)."
            return
        }
        if (active.protected) { workbookNotice = "Sheet dilindungi. Nonaktifkan proteksi untuk mengedit sel."; return }
        workbookNotice = ""
        // Rows in imported workbooks can have different lengths. Extend the selected row
        // before writing so editing an apparently blank cell never silently loses input.
        // Simpan hanya sampai sel yang diedit; kanvas kosong 100 × 12 tetap virtual.
        // Jangan materialisasikan 100 baris × 12 kolom saat pengguna baru mengisi satu sel.
        val changed = sourceRows.toMutableList()
        while (changed.size <= row) changed.add(emptyList())
        val editedRow = changed[row].toMutableList()
        while (editedRow.size <= column) editedRow.add("")
        editedRow[column] = value
        changed[row] = editedRow
        replaceActive(newRows = changed)
    }
    LaunchedEffect(cellEditDraft, selectedAddress, selectedRow, selectedColumn) {
        delay(350)
        if (cellEditDraft != selectedValue) {
            updateCell(selectedRow, selectedColumn, cellEditDraft)
        }
    }
    fun undoChange() {
        val previous = undoHistory.lastOrNull() ?: return
        redoHistory = (redoHistory + listOf(tabs)).takeLast(50)
        undoHistory = undoHistory.dropLast(1)
        tabs = previous
        activeTab = activeTab.coerceIn(0, tabs.lastIndex)
        val target = tabs[activeTab]
        selectedRow = selectedRow.coerceIn(0, (target.rows.size - 1).coerceAtLeast(0))
        selectedColumn = selectedColumn.coerceIn(0, ((target.rows.maxOfOrNull { it.size } ?: 1) - 1).coerceAtLeast(0))
        renameValue = target.name
        onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
        onLoadSheet(target.rows, target.formats)
    }
    fun redoChange() {
        val next = redoHistory.lastOrNull() ?: return
        undoHistory = (undoHistory + listOf(tabs)).takeLast(50)
        redoHistory = redoHistory.dropLast(1)
        tabs = next
        activeTab = activeTab.coerceIn(0, tabs.lastIndex)
        val target = tabs[activeTab]
        selectedRow = selectedRow.coerceIn(0, (target.rows.size - 1).coerceAtLeast(0))
        selectedColumn = selectedColumn.coerceIn(0, ((target.rows.maxOfOrNull { it.size } ?: 1) - 1).coerceAtLeast(0))
        renameValue = target.name
        onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
        onLoadSheet(target.rows, target.formats)
    }
    fun chooseTab(index: Int) {
        activeTab = index
        selectedRow = 0
        selectedColumn = 0
        renameValue = tabs[index].name
        val target = tabs[index]
        val savedChart = decodeSheetChartState(target.chartMetadata)
        chartRangeText = savedChart?.range ?: "A1:B5"
        chartType = savedChart?.type ?: "Kolom"
        chartTitle = savedChart?.title ?: "Grafik data"
        chartValues = savedChart?.values ?: emptyList()
        chartVisible = savedChart != null
        onLoadSheet(target.rows, target.formats)
    }
    fun publishWorkbook(updated: List<SheetTab>, selectedIndex: Int) {
        undoHistory = (undoHistory + listOf(tabs)).takeLast(50)
        redoHistory = emptyList()
        tabs = updated
        activeTab = selectedIndex.coerceIn(0, updated.lastIndex)
        val target = tabs[activeTab]
        renameValue = target.name
        selectedRow = 0
        selectedColumn = 0
        onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
        onLoadSheet(target.rows, target.formats)
    }
    fun duplicateActiveSheet() {
        val source = tabs[activeTab]
        val base = (source.name + " - Salinan").take(31)
        var name = base
        var suffix = 2
        while (tabs.any { it.name.equals(name, ignoreCase = true) }) {
            val ending = " ($suffix)"
            name = base.take(31 - ending.length) + ending
            suffix++
        }
        val copy = source.copy(name = name, rows = source.rows.map { it.toList() }, formats = source.formats.toMap())
        val updated = tabs.toMutableList().apply { add(activeTab + 1, copy) }
        publishWorkbook(updated, activeTab + 1)
    }
    fun moveActiveSheet(offset: Int) {
        val destination = activeTab + offset
        if (destination !in tabs.indices) return
        val updated = tabs.toMutableList()
        val moved = updated.removeAt(activeTab)
        updated.add(destination, moved)
        publishWorkbook(updated, destination)
    }
    fun moveSheetToIndex(fromIndex: Int, destination: Int) {
        if (fromIndex !in tabs.indices || destination !in tabs.indices || fromIndex == destination) return
        val updated = tabs.toMutableList()
        val moved = updated.removeAt(fromIndex)
        updated.add(destination, moved)
        publishWorkbook(updated, destination)
        targetSheetPosition = (destination + 1).toString()
        workbookNotice = "Sheet dipindahkan ke posisi ${destination + 1}."
    }
    fun moveActiveSheetToPosition(position: Int) {
        val destination = position - 1
        if (destination !in tabs.indices) {
            workbookNotice = "Posisi harus antara 1 dan ${tabs.size}."
            return
        }
        if (destination == activeTab) {
            workbookNotice = "Sheet sudah berada di posisi tersebut."
            return
        }
        moveSheetToIndex(activeTab, destination)
    }
    fun hideActiveSheet() {
        if (tabs.count { !it.hidden } <= 1) { workbookNotice = "Workbook harus menyisakan minimal satu sheet terlihat."; return }
        val updated = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(hidden = true) else tab }
        val nextIndex = updated.indices.firstOrNull { !updated[it].hidden } ?: return
        publishWorkbook(updated, nextIndex)
        workbookNotice = "Sheet disembunyikan."
    }
    fun showHiddenSheets() {
        val hidden = tabs.indices.filter { tabs[it].hidden }
        if (hidden.isEmpty()) { workbookNotice = "Tidak ada sheet tersembunyi."; return }
        val index = hidden.first()
        val updated = tabs.mapIndexed { i, tab -> if (i == index) tab.copy(hidden = false) else tab }
        publishWorkbook(updated, index)
        workbookNotice = "Sheet " + tabs[index].name + " ditampilkan kembali."
    }
    fun toggleSheetProtection() {
        val updated = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(protected = !tab.protected) else tab }
        publishWorkbook(updated, activeTab)
        workbookNotice = if (tabs[activeTab].protected) "Proteksi edit sheet diaktifkan." else "Proteksi edit sheet dinonaktifkan."
    }
    fun setActiveTabColor(color: Long) {
        val updated = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(tabColor = color) else tab }
        publishWorkbook(updated, activeTab)
        workbookNotice = "Warna tab diperbarui."
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = if (screenWidthDp >= 840) 28.dp else if (screenWidthDp <= 360) 6.dp else 10.dp,
                vertical = if (screenWidthDp >= 840) 18.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF217346),
            shape = RoundedCornerShape(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("‹", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.clickable { onBack() }.padding(horizontal = 3.dp))
                Surface(color = Color.White, shape = RoundedCornerShape(4.dp)) {
                    Text("X", color = Color(0xFF217346), fontSize = 16.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Excel", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Buku kerja • ${tabs.size} sheet", color = Color(0xFFDCEFE3), fontSize = 10.sp)
                }
                Surface(
                    color = Color(0xFF2F8054),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable { onSave() }
                ) {
                    Text("CSV", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp))
                }
                Surface(
                    color = Color(0xFF185C37),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable {
                        onSaveXlsx(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                    }
                ) {
                    Text("Simpan XLSX", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp))
                }
            }
        }
        OfficeRibbon(
            tabs = listOf("File", "Home", "Insert", "Formulas", "Data", "View"),
            selected = ribbonTab,
            onSelect = { tab ->
                if (!isTabletLayout && ribbonTab == tab && showMobileRibbonContent) {
                    showMobileRibbonContent = false
                } else {
                    ribbonTab = tab
                    showMobileRibbonContent = true
                }
            },
            commands = when (ribbonTab) {
                "File" -> listOf("Buka", "Simpan CSV", "Simpan XLSX")
                "Insert" -> listOf("Baris", "Kolom", "Sheet")
                "Insert" -> listOf("Baris", "Kolom", "Sheet", "Grafik", "Diagram")
                "Formulas" -> listOf("fx", "SUM", "AVERAGE", "MIN", "MAX", "COUNT")
                "Data" -> listOf("Format angka", "Rupiah", "Persen", "Kelola sheet")
                "View" -> listOf("Grid", "Sel aktif", "Lembar kerja")
                else -> listOf("Potong", "Salin", "Tempel", "Format sel", "Tambah baris", "Tambah kolom")
            }
        )
        if (isTabletLayout || showMobileRibbonContent) {
        if (!isTabletLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(onClick = { showMobileRibbonContent = false }) {
                    Text("Tutup menu  ×", fontSize = 12.sp)
                }
            }
        }
        if (ribbonTab == "Home" && isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
                @Composable fun RibbonGroup(title: String, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
                    Surface(color = Color.White, shape = RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
                            Text(title, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally),
                                fontSize = 10.sp, color = Color(0xFF687385))
                        }
                    }
                }
                RibbonGroup("Clipboard") {
                    OutlinedButton(onClick = { clipboardCell = selectedValue }) { Text("Salin") }
                    OutlinedButton(onClick = { clipboardCell = selectedValue; updateCell(selectedRow, selectedColumn, "") }) { Text("Potong") }
                    OutlinedButton(onClick = {
                        val copied = clipboardCell ?: sheetClipboardManager.getText()?.text
                        if (!copied.isNullOrEmpty()) {
                            val matrix = copied.trimEnd('\n', '\r').split(Regex("\\r?\\n"))
                                .map { it.split('\t') }
                            val rowCountToPaste = minOf(matrix.size, SHEET_MAX_ROWS - selectedRow)
                            val columnCountToPaste = minOf(
                                matrix.maxOfOrNull { it.size } ?: 0,
                                SHEET_MAX_COLUMNS - selectedColumn
                            )
                            if (rowCountToPaste <= 0 || columnCountToPaste <= 0) {
                                workbookNotice = "Tidak ada ruang untuk menempel pada posisi sel ini."
                            } else {
                                // Salin hanya baris yang berubah; jangan membuat ulang seluruh grid
                                // dengan lebar maksimum hanya untuk menempelkan beberapa sel.
                                val expanded = gridRows.toMutableList()
                                val requiredRows = selectedRow + rowCountToPaste
                                while (expanded.size < requiredRows) expanded.add(emptyList())
                                for (r in 0 until rowCountToPaste) {
                                    val targetRow = expanded[selectedRow + r].toMutableList()
                                    val values = matrix[r]
                                    for (c in 0 until minOf(values.size, columnCountToPaste)) {
                                        val targetColumn = selectedColumn + c
                                        while (targetRow.size <= targetColumn) targetRow.add("")
                                        targetRow[targetColumn] = values[c]
                                    }
                                    expanded[selectedRow + r] = targetRow
                                }
                                replaceActive(newRows = expanded)
                                workbookNotice = "Rentang ${rowCountToPaste} × ${columnCountToPaste} ditempel."
                            }
                        }
                    }, enabled = clipboardCell != null || sheetClipboardManager.getText()?.text?.isNotEmpty() == true) { Text("Tempel") }
                }
                RibbonGroup("Font & Format") {
                    listOf("Umum", "Angka", "Rupiah", "Persen").forEach { format ->
                        if (selectedFormat == format) Button(onClick = {
                            applyFormatToSelection(format)
                        }) { Text(format) } else OutlinedButton(onClick = {
                            applyFormatToSelection(format)
                        }) { Text(format) }
                    }
                }
                RibbonGroup("Editing") {
                    OutlinedButton(onClick = { undoChange() }, enabled = undoHistory.isNotEmpty()) { Text("↶ Undo") }
                    OutlinedButton(onClick = { redoChange() }, enabled = redoHistory.isNotEmpty()) { Text("↷ Redo") }
                    Text(selectedAddress, modifier = Modifier.padding(8.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
        if (ribbonTab == "Home" && !isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(selectedAddress, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(Color(0xFFF1F3F5), RoundedCornerShape(4.dp))
                        .padding(horizontal = 9.dp, vertical = 8.dp))
                OutlinedButton(onClick = { clipboardCell = selectedValue }) { Text("Salin") }
                OutlinedButton(onClick = { clipboardCell = selectedValue; updateCell(selectedRow, selectedColumn, "") }) { Text("Potong") }
                OutlinedButton(onClick = { clipboardCell?.let { updateCell(selectedRow, selectedColumn, it) } },
                    enabled = clipboardCell != null) { Text("Tempel") }
                OutlinedButton(onClick = { undoChange() }, enabled = undoHistory.isNotEmpty()) { Text("↶") }
                OutlinedButton(onClick = { redoChange() }, enabled = redoHistory.isNotEmpty()) { Text("↷") }
                listOf("Umum", "Angka", "Rupiah", "Persen").forEach { format ->
                    if (selectedFormat == format) Button(onClick = {
                        applyFormatToSelection(format)
                    }) { Text(format) } else OutlinedButton(onClick = {
                        applyFormatToSelection(format)
                    }) { Text(format) }
                }
            }
        }
        if (ribbonTab == "Insert" && isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = Color.White, shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
                    Column(Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            OutlinedButton(onClick = { insertSelectedRow(selectedRow) }, enabled = gridRows.size < SHEET_MAX_ROWS) { Text("Baris di atas") }
                            OutlinedButton(onClick = { insertSelectedRow(selectedRow + 1) }, enabled = gridRows.size < SHEET_MAX_ROWS) { Text("Baris di bawah") }
                            OutlinedButton(onClick = { deleteSelectedRow() }, enabled = gridRows.size > 1) { Text("Hapus baris") }
                            OutlinedButton(onClick = { insertSelectedColumn(selectedColumn) }, enabled = columnCount < SHEET_MAX_COLUMNS) { Text("Kolom di kiri") }
                            OutlinedButton(onClick = { insertSelectedColumn(selectedColumn + 1) }, enabled = columnCount < SHEET_MAX_COLUMNS) { Text("Kolom di kanan") }
                            OutlinedButton(onClick = { deleteSelectedColumn() }, enabled = columnCount > 1) { Text("Hapus kolom") }
                            OutlinedButton(onClick = {
                                val name = "Sheet${tabs.size + 1}"
                                val next = SheetTab(name, List(100) { List(12) { "" } }, emptyMap())
                                tabs = tabs + next; activeTab = tabs.lastIndex; renameValue = name
                                onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                                onLoadSheet(next.rows, next.formats)
                            }) { Text("Lembar baru") }
                        }
                        Text("Tabel & Lembar", fontSize = 10.sp, color = Color(0xFF687385),
                            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
                    }
                }
                Surface(color = Color.White, shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
                    Column(Modifier.padding(10.dp)) {
                        OutlinedTextField(value = renameValue, onValueChange = { renameValue = it.take(31) },
                            modifier = Modifier.width(190.dp).physicalKeyboardAware(), singleLine = true, label = { Text("Nama lembar") })
                        OutlinedButton(onClick = {
                            val clean = renameValue.trim().ifBlank { active.name }.replace(Regex("[\\\\/?*\\[\\]:]"), "_")
                            tabs = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(name = clean) else tab }
                            onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) }); renameValue = clean
                        }) { Text("Terapkan nama") }
                    }
                }
            }
        }
        if (ribbonTab == "Insert" && !isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OutlinedButton(onClick = { insertSelectedRow(selectedRow) }, enabled = gridRows.size < SHEET_MAX_ROWS) { Text("Baris di atas") }
                OutlinedButton(onClick = { insertSelectedRow(selectedRow + 1) }, enabled = gridRows.size < SHEET_MAX_ROWS) { Text("Baris di bawah") }
                OutlinedButton(onClick = { deleteSelectedRow() }, enabled = gridRows.size > 1) { Text("Hapus baris") }
                OutlinedButton(onClick = { insertSelectedColumn(selectedColumn) }, enabled = columnCount < SHEET_MAX_COLUMNS) { Text("Kolom di kiri") }
                OutlinedButton(onClick = { insertSelectedColumn(selectedColumn + 1) }, enabled = columnCount < SHEET_MAX_COLUMNS) { Text("Kolom di kanan") }
                OutlinedButton(onClick = { deleteSelectedColumn() }, enabled = columnCount > 1) { Text("Hapus kolom") }
                OutlinedButton(onClick = {
                    val name = "Sheet${tabs.size + 1}"
                    val next = SheetTab(name, List(100) { List(12) { "" } }, emptyMap())
                    tabs = tabs + next; activeTab = tabs.lastIndex; selectedRow = 0; selectedColumn = 0
                    renameValue = name; onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                    onLoadSheet(next.rows, next.formats)
                }) { Text("+ Sheet") }
            }
        }
        if (ribbonTab == "Insert") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                OutlinedTextField(
                    value = mergeRangeText,
                    onValueChange = { mergeRangeText = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == ':' }.take(24) },
                    modifier = Modifier.fillMaxWidth().physicalKeyboardAware(),
                    singleLine = true,
                    label = { Text("Rentang gabung sel (contoh A1:B2)") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { updateMergedRanges(true) }) { Text("Gabungkan") }
                    OutlinedButton(onClick = { updateMergedRanges(false) }) { Text("Pisahkan") }
                }
                Text("Salin atau potong rentang memakai alamat di atas.", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { copyRange(false) }) { Text("Salin rentang") }
                    OutlinedButton(onClick = { copyRange(true) }) { Text("Potong rentang") }
                }
                if (active.mergedCells.isNotEmpty()) {
                    Text("Rentang tergabung: " + active.mergedCells.joinToString(", "), fontSize = 11.sp)
                }
            }
        }
        if (ribbonTab == "Insert") {
            Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Grafik dari data lembar kerja", fontWeight = FontWeight.SemiBold, color = Color(0xFF185C37))
                    OutlinedTextField(value = chartRangeText, onValueChange = { chartRangeText = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == ':' }.take(24) },
                        modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), singleLine = true, label = { Text("Rentang kategori dan nilai (contoh A1:B5)") })
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Kolom", "Batang", "Garis", "Lingkaran", "Kombinasi").forEach { type ->
                            if (chartType == type) Button(onClick = { chartType = type }) { Text(type) }
                            else OutlinedButton(onClick = { chartType = type }) { Text(type) }
                        }
                    }
                    OutlinedTextField(value = chartTitle, onValueChange = { chartTitle = it.take(60) },
                        modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), singleLine = true, label = { Text("Judul grafik") })
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(onClick = {
                            val parsed = extractSheetChartValues(gridRows, chartRangeText)
                            if (parsed.isEmpty()) workbookNotice = "Rentang tidak valid. Pilih dua kolom: kategori dan angka."
                            else {
                                chartValues = parsed
                                chartVisible = true
                                val metadata = encodeSheetChartState(SheetChartState(chartRangeText, chartType, chartTitle, parsed))
                                val updated = tabs.toMutableList().apply { this[activeTab] = this[activeTab].copy(chartMetadata = metadata) }
                                tabs = updated
                                onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                                workbookNotice = "Grafik berhasil dibuat dan disimpan bersama sheet."
                            }
                        }) { Text("Buat grafik") }
                        OutlinedButton(onClick = {
                            chartVisible = false
                            chartValues = emptyList()
                            val updated = tabs.toMutableList().apply { this[activeTab] = this[activeTab].copy(chartMetadata = "") }
                            tabs = updated
                            onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                            workbookNotice = "Grafik dihapus dari sheet."
                        }, enabled = chartVisible) { Text("Hapus grafik") }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFD9DEE5)))
                    Text("Diagram alur", fontWeight = FontWeight.SemiBold, color = Color(0xFF185C37))
                    OutlinedTextField(value = diagramTitle, onValueChange = { diagramTitle = it.take(60) },
                        modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), singleLine = true, label = { Text("Judul diagram") })
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Proses", "Organisasi", "Hierarki", "Siklus").forEach { kind ->
                            if (diagramType == kind) Button(onClick = { diagramType = kind }) { Text(kind) }
                            else OutlinedButton(onClick = { diagramType = kind }) { Text(kind) }
                        }
                    }
                    OutlinedTextField(value = diagramSteps, onValueChange = { diagramSteps = it.take(500) },
                        modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), minLines = 3, label = { Text("Satu langkah per baris") })
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(onClick = { if (diagramSteps.lines().count { it.isNotBlank() } < 2) workbookNotice = "Diagram perlu minimal dua langkah." else { diagramVisible = true; workbookNotice = "Diagram alur dibuat." } }) { Text("Buat diagram") }
                        OutlinedButton(onClick = { diagramVisible = false }, enabled = diagramVisible) { Text("Tutup diagram") }
                    }
                }
            }
        }
        if (ribbonTab == "Data" && isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Surface(color = Color.White, shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
                    Column(Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            OutlinedTextField(value = searchText, onValueChange = { searchText = it },
                                modifier = Modifier.width(180.dp).physicalKeyboardAware(), singleLine = true, label = { Text("Cari data") })
                            OutlinedButton(onClick = {
                                val found = gridRows.withIndex().firstNotNullOfOrNull { (r, row) ->
                                    val col = row.indexOfFirst { it.contains(searchText, ignoreCase = true) }
                                    if (col >= 0) r to col else null
                                }
                                found?.let { selectedRow = it.first; selectedColumn = it.second }
                            }, enabled = searchText.isNotBlank()) { Text("Temukan") }
                            OutlinedButton(onClick = { replaceActive(newRows = sortSheetRows(gridRows, selectedColumn, true)) },
                                enabled = gridRows.size > 2) { Text("Urut A–Z") }
                            OutlinedButton(onClick = { replaceActive(newRows = sortSheetRows(gridRows, selectedColumn, false)) },
                                enabled = gridRows.size > 2) { Text("Urut Z–A") }
                        }
                        Text("Urutkan & Filter", fontSize = 10.sp, color = Color(0xFF687385),
                            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
                    }
                }
                Surface(color = Color.White, shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
                    Column(Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            OutlinedTextField(value = replaceText, onValueChange = { replaceText = it },
                                modifier = Modifier.width(160.dp).physicalKeyboardAware(), singleLine = true, label = { Text("Ganti dengan") })
                            OutlinedButton(onClick = {
                                if (searchText.isNotBlank()) replaceActive(newRows = gridRows.map { row ->
                                    row.map { it.replace(searchText, replaceText, ignoreCase = true) }
                                })
                            }, enabled = searchText.isNotBlank()) { Text("Ganti semua") }
                        }
                        Text("Alat data", fontSize = 10.sp, color = Color(0xFF687385),
                            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
                    }
                }
            }
        }
        if (ribbonTab == "Data" && !isTabletLayout) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(value = searchText, onValueChange = { searchText = it },
                    modifier = Modifier.width(145.dp).physicalKeyboardAware(), singleLine = true, label = { Text("Cari") })
                OutlinedButton(onClick = {
                    val found = gridRows.withIndex().firstNotNullOfOrNull { (r, row) ->
                        val col = row.indexOfFirst { it.contains(searchText, ignoreCase = true) }
                        if (col >= 0) r to col else null
                    }
                    found?.let { selectedRow = it.first; selectedColumn = it.second }
                }, enabled = searchText.isNotBlank()) { Text("Temukan") }
                OutlinedTextField(value = replaceText, onValueChange = { replaceText = it },
                    modifier = Modifier.width(130.dp).physicalKeyboardAware(), singleLine = true, label = { Text("Ganti") })
                OutlinedButton(onClick = {
                    if (searchText.isNotBlank()) replaceActive(newRows = gridRows.map { row ->
                        row.map { it.replace(searchText, replaceText, ignoreCase = true) }
                    })
                }, enabled = searchText.isNotBlank()) { Text("Ganti semua") }
                OutlinedButton(onClick = {
                    replaceActive(newRows = sortSheetRows(gridRows, selectedColumn, true)); selectedRow = 0
                }, enabled = gridRows.size > 2) { Text("A–Z") }
                OutlinedButton(onClick = {
                    replaceActive(newRows = sortSheetRows(gridRows, selectedColumn, false)); selectedRow = 0
                }, enabled = gridRows.size > 2) { Text("Z–A") }
            }
        }
        if (ribbonTab == "Data") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    modifier = Modifier.width(if (isTabletLayout) 220.dp else 150.dp).physicalKeyboardAware(),
                    singleLine = true,
                    label = { Text("Filter kolom ${sheetColumnName(selectedColumn + 1)}") },
                    placeholder = { Text("Ketik nilai yang dicari") }
                )
                Button(
                    onClick = {
                        filterEnabled = filterText.isNotBlank()
                        workbookNotice = if (filterText.isBlank()) "Isi nilai filter terlebih dahulu." else
                            "Filter kolom ${sheetColumnName(selectedColumn + 1)} diterapkan."
                    },
                    enabled = filterText.isNotBlank()
                ) { Text("Terapkan") }
                OutlinedButton(onClick = {
                    filterText = ""
                    filterEnabled = false
                    workbookNotice = "Filter dihapus; semua baris ditampilkan."
                }) { Text("Hapus filter") }
                Text(
                    if (filterEnabled) "${(displayRows.size - 1).coerceAtLeast(0)} baris cocok" else "Semua baris",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (ribbonTab == "View") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${gridRows.size} baris • $columnCount kolom • Sel aktif $selectedAddress",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Kolom ${sheetColumnName(selectedColumn + 1)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = {
                        val longest = gridRows.maxOfOrNull { it.getOrNull(selectedColumn).orEmpty().length } ?: 0
                        val fitted = ((longest.coerceAtMost(42) * 7) + 28).coerceIn(72, 320)
                        updateDimensions(widths = customColumnWidths + (selectedColumn to fitted))
                    }) { Text("Otomatis") }
                    OutlinedButton(onClick = {
                        val fittedWidths = (0 until columnCount).associateWith { col ->
                            val longest = gridRows.maxOfOrNull { it.getOrNull(col).orEmpty().length } ?: 0
                            ((longest.coerceAtMost(42) * 7) + 28).coerceIn(72, 320)
                        }
                        updateDimensions(widths = fittedWidths)
                    }) { Text("Semua kolom") }
                    OutlinedButton(onClick = { updateDimensions(widths = customColumnWidths + (selectedColumn to ((customColumnWidths[selectedColumn] ?: baseCellWidth.value.toInt()) - 16).coerceAtLeast(48))) }) { Text("− Lebar") }
                    OutlinedButton(onClick = { updateDimensions(widths = customColumnWidths + (selectedColumn to ((customColumnWidths[selectedColumn] ?: baseCellWidth.value.toInt()) + 16).coerceAtMost(320))) }) { Text("+ Lebar") }
                    OutlinedButton(onClick = { updateDimensions(widths = customColumnWidths - selectedColumn) }) { Text("Reset") }
                    Text("Baris ${selectedRow + 1}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { updateDimensions(heights = customRowHeights + (selectedRow to ((customRowHeights[selectedRow] ?: if (isTabletLayout) 38 else 32) - 8).coerceAtLeast(24))) }) { Text("− Tinggi") }
                    OutlinedButton(onClick = { updateDimensions(heights = customRowHeights + (selectedRow to ((customRowHeights[selectedRow] ?: if (isTabletLayout) 38 else 32) + 8).coerceAtMost(96))) }) { Text("+ Tinggi") }
                    OutlinedButton(onClick = { updateDimensions(heights = customRowHeights - selectedRow) }) { Text("Reset baris") }
                }
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxWidth()
            .pointerInput(Unit) { detectTransformGestures { _, _, zoomChange, _ ->
                pinchScale = (pinchScale * zoomChange).coerceIn(0.55f / sheetZoom, 2.25f / sheetZoom)
            } }
            .graphicsLayer {
                scaleX = pinchScale
                scaleY = pinchScale
            }) {
            Row(modifier = Modifier.horizontalScroll(horizontalGrid)) {
                Box(modifier = Modifier.width(rowHeaderWidth).height((if (isTabletLayout) 34.dp else 28.dp) * sheetZoom)
                    .background(if (selectedAxis == "all") activeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, borderColor).clickable {
                        selectedAxis = "all"
                        workbookNotice = "Seluruh lembar dipilih. Pilih baris/kolom untuk operasi struktural tertentu."
                    },
                    contentAlignment = androidx.compose.ui.Alignment.Center) { Text("⌗", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                repeat(columnCount) { column ->
                    Box(modifier = Modifier.width((customColumnWidths[column] ?: baseCellWidth.value.toInt()).dp * sheetZoom).height((if (isTabletLayout) 34.dp else 28.dp) * sheetZoom)
                        .background(if (selectedAxis == "column" && selectedColumn == column) activeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                        .border(0.5.dp, borderColor).clickable {
                            selectedColumn = column
                            selectedAxis = "column"
                            workbookNotice = "Kolom ${sheetColumnName(column + 1)} dipilih."
                        },
                        contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(sheetColumnName(column + 1), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Box(modifier = Modifier.align(androidx.compose.ui.Alignment.CenterEnd)
                            .width(10.dp).fillMaxHeight()
                            .pointerInput(column) {
                                val initialWidth = customColumnWidths[column] ?: baseCellWidth.value.toInt()
                                var totalDrag = 0f
                                detectDragGestures(
                                    onDragStart = { totalDrag = 0f },
                                    onDragEnd = {
                                        val finalWidth = (initialWidth + totalDrag.toInt()).coerceIn(48, 420)
                                        if (finalWidth != initialWidth) updateDimensions(widths = customColumnWidths + (column to finalWidth))
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    totalDrag += dragAmount.x
                                }
                            })
                    }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f).horizontalScroll(horizontalGrid)) {
                itemsIndexed(displayRows, key = { _, indexed -> indexed.index }, contentType = { _, _ -> "worksheet-row" }) { _, indexed ->
                    val rowIndex = indexed.index
                    val row = indexed.value
                    Row {
                        val baseRowHeight = if (isTabletLayout) 38 else 32
                        // Hitung dari data yang benar-benar tersimpan, bukan baris tampilan
                        // yang dipenuhi ribuan sel kosong untuk mempertahankan grid.
                        val sourceRow = sourceRows.getOrNull(rowIndex).orEmpty()
                        val calculatedRowHeight = remember(sourceRow, customColumnWidths, baseCellWidth.value, baseRowHeight) {
                            sourceRow.indices.maxOfOrNull { col ->
                                val cellText = sourceRow.getOrNull(col).orEmpty()
                                if (cellText.isEmpty()) baseRowHeight else {
                                    val width = customColumnWidths[col] ?: baseCellWidth.value.toInt()
                                    val charsPerLine = (width / 7).coerceAtLeast(8)
                                    val lines = ((cellText.length + charsPerLine - 1) / charsPerLine)
                                        .coerceAtLeast(1).coerceAtMost(10)
                                    (lines * 18 + 8).coerceAtLeast(baseRowHeight)
                                }
                            } ?: baseRowHeight
                        }
                        val sharedRowHeight = (customRowHeights[rowIndex] ?: calculatedRowHeight).coerceIn(28, 180).dp * sheetZoom
                        Box(modifier = Modifier.width(rowHeaderWidth).height(sharedRowHeight)
                            .background(if (selectedAxis == "row" && selectedRow == rowIndex) activeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant)
                            .border(0.5.dp, borderColor).clickable {
                                selectedRow = rowIndex
                                selectedAxis = "row"
                                workbookNotice = "Baris ${rowIndex + 1} dipilih."
                            },
                            contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text((rowIndex + 1).toString(), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Box(modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                .fillMaxWidth().height(9.dp)
                                .pointerInput(rowIndex) {
                                    val initialHeight = customRowHeights[rowIndex] ?: calculatedRowHeight
                                    var totalDrag = 0f
                                    detectDragGestures(
                                        onDragStart = { totalDrag = 0f },
                                        onDragEnd = {
                                            val finalHeight = (initialHeight + totalDrag.toInt()).coerceIn(28, 180)
                                            if (finalHeight != initialHeight) updateDimensions(heights = customRowHeights + (rowIndex to finalHeight))
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount.y
                                    }
                                })
                        }
                        var columnIndex = 0
                        while (columnIndex < columnCount) {
                            val mergeEndColumn = mergedRanges[rowIndex to columnIndex]
                            val merge = mergeEndColumn?.let { columnIndex..it }
                            val coveredByMerge = rowIndex to columnIndex in mergedCoveredCells
                            if (coveredByMerge) {
                                columnIndex++
                                continue
                            }
                            val span = merge ?: (columnIndex..columnIndex)
                            val cellColumnIndex = columnIndex
                            val value = row.getOrNull(cellColumnIndex).orEmpty()
                            val displayCellValue = dynamicArrayCells[rowIndex to cellColumnIndex] ?: value
                            val isSelected = selectedRow == rowIndex && selectedColumn == columnIndex
                            val rowHeight = sharedRowHeight
                            val mergedWidth = columnWidthPrefix[span.last + 1] - columnWidthPrefix[span.first]
                            val columnWidth = mergedWidth.dp * sheetZoom
                            val cellContextKey = rowIndex * SHEET_MAX_COLUMNS + cellColumnIndex
                            Box(modifier = Modifier.width(columnWidth).height(rowHeight)
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface)
                                .border(if (isSelected) 1.5.dp else 0.5.dp, if (isSelected) activeColor else borderColor)
                                .clickable { selectedRow = rowIndex; selectedColumn = cellColumnIndex }
                                .pointerInteropFilter { event ->
                                    if (event.action == MotionEvent.ACTION_DOWN &&
                                        event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                                        selectedRow = rowIndex
                                        selectedColumn = cellColumnIndex
                                        contextMenuCellKey = cellContextKey
                                        true
                                    } else false
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                                DropdownMenu(expanded = contextMenuCellKey == cellContextKey, onDismissRequest = { contextMenuCellKey = -1 }) {
                                    DropdownMenuItem(text = { Text("Salin") }, onClick = { clipboardCell = value; sheetClipboardManager.setText(androidx.compose.ui.text.AnnotatedString(value)); contextMenuCellKey = -1 })
                                    DropdownMenuItem(text = { Text("Potong") }, onClick = {
                                        clipboardCell = value; sheetClipboardManager.setText(androidx.compose.ui.text.AnnotatedString(value)); updateCell(rowIndex, cellColumnIndex, ""); contextMenuCellKey = -1
                                    }, enabled = value.isNotEmpty())
                                    DropdownMenuItem(text = { Text("Tempel") }, onClick = {
                                        (sheetClipboardManager.getText()?.text ?: clipboardCell)?.let { updateCell(rowIndex, cellColumnIndex, it) }; contextMenuCellKey = -1
                                    }, enabled = clipboardCell != null || sheetClipboardManager.getText()?.text?.isNotEmpty() == true)
                                    DropdownMenuItem(text = { Text("Hapus isi") }, onClick = {
                                        updateCell(rowIndex, cellColumnIndex, ""); contextMenuCellKey = -1
                                    }, enabled = value.isNotEmpty())
                                    listOf("Umum", "Angka", "Rupiah", "Persen").forEach { format ->
                                        DropdownMenuItem(text = { Text("Format: $format") }, onClick = {
                                            val address = "${sheetColumnName(cellColumnIndex + 1)}${rowIndex + 1}"
                                            replaceActive(newFormats = gridFormats + (address to format))
                                            onFormatChange(address, format)
                                            contextMenuCellKey = -1
                                        })
                                    }
                                }
                                // Sel dasar hanya untuk tampilan/pemilihan teks; pengeditan dilakukan
                                // melalui bilah rumus. Hindari coroutine debounce pada setiap sel.
                                var cellEditorValue by remember(rowIndex, cellColumnIndex, displayCellValue) {
                                    mutableStateOf(TextFieldValue(displayCellValue, TextRange(displayCellValue.length)))
                                }
                                BasicTextField(
                                    value = cellEditorValue,
                                    onValueChange = {
                                        cellEditorValue = it
                                    },
                                    readOnly = true,
                                    singleLine = false,
                                    maxLines = 10,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = (rowHeight - 4.dp), max = 176.dp)
                                        .onFocusChanged { focus ->
                                            val address = "$rowIndex:$cellColumnIndex"
                                            if (focus.isFocused) focusedCellAddress = address
                                            else if (focusedCellAddress == address) focusedCellAddress = null
                                        }
                                        .pointerHoverIcon(PointerIcon.Text)
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) {
                                                false
                                            } else if (event.isCtrlPressed) {
                                                when (event.key) {
                                                    Key.A -> {
                                                        cellEditorValue = cellEditorValue.copy(
                                                            selection = TextRange(0, cellEditorValue.text.length)
                                                        )
                                                        true
                                                    }
                                                    Key.P -> { onPrint(); true }
                                                    Key.S -> { onSaveXlsx(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) }); workbookNotice = "Menyimpan buku kerja XLSX."; true }
                                                    Key.F -> { ribbonTab = "Data"; workbookNotice = "Tab Data dibuka untuk pencarian."; true }
                                                    Key.C -> {
                                                        clipboardCell = value
                                                        sheetClipboardManager.setText(androidx.compose.ui.text.AnnotatedString(value))
                                                        true
                                                    }
                                                    Key.X -> {
                                                        clipboardCell = value
                                                        sheetClipboardManager.setText(androidx.compose.ui.text.AnnotatedString(value))
                                                        updateCell(rowIndex, cellColumnIndex, "")
                                                        true
                                                    }
                                                    Key.V -> {
                                                        (sheetClipboardManager.getText()?.text ?: clipboardCell)?.let { updateCell(rowIndex, cellColumnIndex, it) }
                                                        true
                                                    }
                                                    Key.Z -> { undoChange(); true }
                                                    Key.Y -> { redoChange(); true }
                                                    else -> false
                                                }
                                            } else {
                                                when (event.key) {
                                                    Key.F1 -> { workbookNotice = "Bantuan Excel: F3 cari, F4 format sel, F6 pindah tab, F9 hitung ulang, F12 simpan XLSX."; true }
                                                    Key.F2 -> { workbookNotice = "Sel $selectedAddress siap diedit. Ketik untuk mengubah isi."; true }
                                                    Key.F3 -> { ribbonTab = "Data"; workbookNotice = "Pencarian data tersedia pada tab Data."; true }
                                                    Key.F4 -> {
                                                        val formats = listOf("Umum", "Angka", "Rupiah", "Persen")
                                                        val nextFormat = formats[(formats.indexOf(gridFormats[selectedAddress] ?: "Umum") + 1) % formats.size]
                                                        replaceActive(newFormats = gridFormats + (selectedAddress to nextFormat))
                                                        onFormatChange(selectedAddress, nextFormat)
                                                        workbookNotice = "Format $selectedAddress: $nextFormat"
                                                        true
                                                    }
                                                    Key.F5 -> { selectedRow = 0; selectedColumn = 0; workbookNotice = "Berpindah ke A1."; true }
                                                    Key.F6 -> {
                                                        val tabs = listOf("File", "Home", "Insert", "Formulas", "Data", "View")
                                                        ribbonTab = tabs[(tabs.indexOf(ribbonTab).coerceAtLeast(0) + 1) % tabs.size]
                                                        workbookNotice = "Tab aktif: $ribbonTab"
                                                        true
                                                    }
                                                    Key.F7 -> { ribbonTab = "Data"; workbookNotice = "Tab Data dibuka."; true }
                                                    Key.F8 -> { ribbonTab = "Insert"; workbookNotice = "Tab Insert dibuka."; true }
                                                    Key.F9 -> {
                                                        val result = FormulaEngine.evaluateCell(gridRows, rowIndex, cellColumnIndex)
                                                        workbookNotice = "Hasil hitung $selectedAddress: $result"
                                                        true
                                                    }
                                                    Key.F10 -> { ribbonTab = "File"; workbookNotice = "Menu File dibuka."; true }
                                                    Key.F11 -> { sheetZoom = if (sheetZoom < 1.1f) 1.2f else 1f; workbookNotice = "Zoom ${(sheetZoom * 100).toInt()}%"; true }
                                                    Key.F12 -> {
                                                        onSaveXlsx(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                                                        workbookNotice = "Menyimpan buku kerja XLSX."
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            }
                                        }
                                        .onFocusChanged { focus ->
                                            if (focus.isFocused) { selectedRow = rowIndex; selectedColumn = cellColumnIndex }
                                        }
                                )
                            }
                            columnIndex = span.last + 1
                        }
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(9.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDDE3E8))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("fx", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF217346))
                    Text(selectedAddress, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.background(Color(0xFFF1F3F5), RoundedCornerShape(4.dp)).padding(7.dp))
                    OutlinedTextField(
                        value = cellEditDraft,
                        onValueChange = { cellEditDraft = it },
                        modifier = Modifier.weight(1f).physicalKeyboardAware(),
                        singleLine = true,
                        placeholder = { Text("Masukkan teks atau rumus", maxLines = 1) },
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
                if (selectedValue.trim().startsWith("=")) {
                    Text(
                        "Hasil: $displayedResult",
                        fontSize = 11.sp,
                        color = Color(0xFF217346),
                        maxLines = 1,
                        modifier = Modifier.padding(start = 27.dp)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            tabs.forEachIndexed { index, tab ->
                if (!tab.hidden) {
                    val tabLabel = if (tab.protected) "🔒 " + tab.name else tab.name
                    val reorderModifier = Modifier.pointerInput(index, tabs.size) {
                        var horizontalDrag = 0f
                        detectDragGestures(
                            onDragEnd = {
                                val steps = (horizontalDrag / 90f).roundToInt()
                                if (steps != 0) {
                                    moveSheetToIndex(index, (index + steps).coerceIn(0, tabs.lastIndex))
                                }
                            },
                            onDragCancel = { horizontalDrag = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                horizontalDrag += dragAmount.x
                            }
                        )
                    }
                    if (index == activeTab) Button(
                        onClick = { chooseTab(index) },
                        modifier = reorderModifier
                    ) { Text(tabLabel, color = Color(tab.tabColor)) }
                    else OutlinedButton(
                        onClick = { chooseTab(index) },
                        modifier = reorderModifier
                    ) { Text(tabLabel, color = Color(tab.tabColor)) }
                }
            }
            OutlinedButton(onClick = {
                val name = "Sheet${tabs.size + 1}"
                val next = SheetTab(name, List(100) { List(12) { "" } }, emptyMap())
                tabs = tabs + next
                onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                activeTab = tabs.lastIndex
                selectedRow = 0
                selectedColumn = 0
                renameValue = name
                onLoadSheet(next.rows, next.formats)
            }) { Text("+ Sheet") }
            OutlinedButton(onClick = { duplicateActiveSheet() }, enabled = tabs.isNotEmpty()) { Text("Duplikat") }
            OutlinedButton(onClick = { renameValue = active.name; showSheetManager = true }, enabled = tabs.isNotEmpty()) { Text("Kelola") }
            OutlinedButton(onClick = { moveActiveSheet(-1) }, enabled = activeTab > 0) { Text("←") }
            OutlinedButton(onClick = { moveActiveSheet(1) }, enabled = activeTab < tabs.lastIndex) { Text("→") }
            OutlinedButton(onClick = {
                if (tabs.size > 1) {
                    val updated = tabs.filterIndexed { index, _ -> index != activeTab }
                    publishWorkbook(updated, (activeTab - 1).coerceAtLeast(0))
                }
            }, enabled = tabs.size > 1) { Text("Hapus") }
        }
        if (showSheetManager) {
            AlertDialog(
                onDismissRequest = { showSheetManager = false },
                title = { Text("Kelola sheet") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Sheet aktif: ${active.name}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        OutlinedTextField(
                            value = renameValue,
                            onValueChange = { renameValue = it.take(31) },
                            modifier = Modifier.fillMaxWidth().physicalKeyboardAware(),
                            singleLine = true,
                            label = { Text("Ubah nama sheet") }
                        )
                        Text("Nama maksimal 31 karakter. Nama harus unik dan tidak boleh berisi \\ / ? * [ ] :",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Warna tab", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        val sheetColors = listOf(
                            0xFF217346L, 0xFF4472C4L, 0xFF00A6A6L, 0xFFFFC000L,
                            0xFFED7D31L, 0xFFC00000L, 0xFF7030A0L, 0xFFE84A8AL,
                            0xFF607D8BL, 0xFF555555L, 0xFF8BC34AL, 0xFF000000L
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sheetColors.chunked(6).forEach { colorRow ->
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    colorRow.forEach { color ->
                                        Surface(
                                            modifier = Modifier.size(30.dp).clickable { setActiveTabColor(color) },
                                            color = Color(color),
                                            shape = RoundedCornerShape(8.dp),
                                            border = androidx.compose.foundation.BorderStroke(
                                                if (active.tabColor == color) 3.dp else 1.dp,
                                                if (active.tabColor == color) MaterialTheme.colorScheme.primary else borderColor
                                            )
                                        ) {}
                                    }
                                }
                            }
                        }
                        Text("Pilih warna untuk membedakan tab sheet. Warna ikut disimpan saat ekspor XLSX.",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { moveActiveSheet(-1) }, enabled = activeTab > 0) { Text("Pindah kiri") }
                            OutlinedButton(onClick = { moveActiveSheet(1) }, enabled = activeTab < tabs.lastIndex) { Text("Pindah kanan") }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = targetSheetPosition,
                                onValueChange = { targetSheetPosition = it.filter(Char::isDigit).take(3) },
                                modifier = Modifier.weight(1f).physicalKeyboardAware(),
                                singleLine = true,
                                label = { Text("Posisi tujuan") },
                                supportingText = { Text("1 sampai ${tabs.size}") }
                            )
                            OutlinedButton(
                                onClick = {
                                    val position = targetSheetPosition.toIntOrNull()
                                    if (position == null) {
                                        workbookNotice = "Masukkan nomor posisi sheet."
                                    } else {
                                        moveActiveSheetToPosition(position)
                                    }
                                },
                                enabled = tabs.size > 1
                            ) { Text("Pindahkan") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { duplicateActiveSheet(); showSheetManager = false }) { Text("Duplikat") }
                            OutlinedButton(onClick = { hideActiveSheet(); showSheetManager = false }, enabled = !active.hidden && tabs.count { !it.hidden } > 1) { Text("Sembunyikan") }
                        }
                        OutlinedButton(
                            onClick = {
                                if (tabs.size > 1) {
                                    val updated = tabs.filterIndexed { index, _ -> index != activeTab }
                                    publishWorkbook(updated, (activeTab - 1).coerceAtLeast(0))
                                    showSheetManager = false
                                } else {
                                    workbookNotice = "Workbook harus memiliki minimal satu sheet."
                                }
                            },
                            enabled = tabs.size > 1,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Hapus sheet") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val clean = renameValue.trim().replace(Regex("[\\\\/?*\\[\\]:]"), "_")
                        val duplicate = tabs.withIndex().any { (index, tab) ->
                            index != activeTab && tab.name.equals(clean, ignoreCase = true)
                        }
                        when {
                            clean.isBlank() -> workbookNotice = "Nama sheet tidak boleh kosong."
                            duplicate -> workbookNotice = "Nama sheet sudah digunakan."
                            else -> {
                                tabs = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(name = clean) else tab }
                                publishWorkbook(tabs, activeTab)
                                workbookNotice = "Nama sheet diubah menjadi $clean."
                                showSheetManager = false
                            }
                        }
                    }) { Text("Simpan nama") }
                },
                dismissButton = { TextButton(onClick = { showSheetManager = false }) { Text("Tutup") } }
            )
        }
        if (ribbonTab == "View" || ribbonTab == "Review" || ribbonTab == "Insert") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedButton(onClick = { hideActiveSheet() }, enabled = !active.hidden) { Text("Sembunyikan sheet") }
                    OutlinedButton(onClick = { showHiddenSheets() }, enabled = tabs.any { it.hidden }) { Text("Tampilkan sheet") }
                    OutlinedButton(onClick = { toggleSheetProtection() }) {
                        Text(if (active.protected) "Buka proteksi" else "Lindungi sheet")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Warna tab", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    listOf(0xFF217346L, 0xFF4472C4L, 0xFFFFC000L, 0xFFC00000L, 0xFF7030A0L, 0xFF00A6A6L).forEach { color ->
                        Surface(modifier = Modifier.size(25.dp).clickable { setActiveTabColor(color) },
                            color = Color(color), shape = RoundedCornerShape(5.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)) {}
                    }
                }
            }
        }
        if (ribbonTab == "Insert") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(value = renameValue, onValueChange = { renameValue = it.take(31) },
                    modifier = Modifier.weight(1f).physicalKeyboardAware(), singleLine = true, label = { Text("Nama sheet aktif") })
                OutlinedButton(onClick = {
                    val clean = renameValue.trim().ifBlank { active.name }.replace(Regex("[\\\\/?*\\[\\]:]"), "_")
                    tabs = tabs.mapIndexed { index, tab -> if (index == activeTab) tab.copy(name = clean) else tab }
                    onWorkbookChange(tabs.map { XlsxSheet(it.name, it.rows, it.formats, it.hidden, it.protected, it.tabColor, it.columnWidths, it.rowHeights, it.mergedCells, it.chartMetadata) })
                    renameValue = clean
                }) { Text("Ubah nama") }
            }
        }
        }
        if (chartVisible && chartValues.isNotEmpty()) SheetChartCard(
            chartTitle.ifBlank { "Grafik data" }, chartType, chartValues, chartOffsetX, chartOffsetY, chartScale,
            onMove = { dx, dy -> chartOffsetX += dx; chartOffsetY += dy },
            onResize = { factor -> chartScale = (chartScale * factor).coerceIn(0.7f, 1.5f) }
        )
        if (diagramVisible) SheetFlowDiagram(diagramTitle.ifBlank { "Diagram alur" }, diagramType, diagramSteps.lines().map { it.trim() }.filter { it.isNotEmpty() })
        if (workbookNotice.isNotBlank()) Text(workbookNotice, color = activeColor, fontSize = 11.sp)
        if (status.isNotBlank()) Text(status, color = activeColor, fontSize = 11.sp)

    }
}


/** Sort data rows by the selected column while keeping the first row as the header. */
private fun sortSheetRows(source: List<List<String>>, column: Int, ascending: Boolean): List<List<String>> {
    if (source.size <= 2) return source
    val header = source.first()
    val indexed = source.drop(1).withIndex()
    val sorted = indexed.sortedWith { left, right ->
        val a = left.value.getOrNull(column).orEmpty().trim()
        val b = right.value.getOrNull(column).orEmpty().trim()
        val comparison = when {
            a.isEmpty() && b.isEmpty() -> 0
            a.isEmpty() -> 1
            b.isEmpty() -> -1
            a.toDoubleOrNull() != null && b.toDoubleOrNull() != null ->
                a.toDouble().compareTo(b.toDouble())
            else -> a.compareTo(b, ignoreCase = true)
        }
        val ordered = if (ascending) comparison else -comparison
        if (ordered == 0) left.index.compareTo(right.index) else ordered
    }.map { it.value }
    return listOf(header) + sorted
}

/** Insert or remove a row/column while keeping cell formats and A1 formula references aligned. */
private fun transformSheetStructure(
    sourceRows: List<List<String>>,
    formats: Map<String, String>,
    index: Int,
    isRow: Boolean,
    insert: Boolean
): Pair<List<List<String>>, Map<String, String>> {
    val width = (sourceRows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
    val rows = if (isRow) {
        if (insert) sourceRows.toMutableList().apply { add(index.coerceIn(0, size), List(width) { "" }) }
        else sourceRows.filterIndexed { rowIndex, _ -> rowIndex != index }
    } else {
        sourceRows.map { row ->
            val padded = row + List((width - row.size).coerceAtLeast(0)) { "" }
            if (insert) padded.toMutableList().apply { add(index.coerceIn(0, size), "") }
            else padded.filterIndexed { columnIndex, _ -> columnIndex != index }
        }
    }

    val movedFormats = mutableMapOf<String, String>()
    val addressPattern = Regex("^([A-Z]+)([0-9]+)$")
    formats.forEach { (address, format) ->
        val match = addressPattern.matchEntire(address) ?: return@forEach
        val columnIndex = match.groupValues[1].fold(0) { acc, char -> acc * 26 + (char - 'A' + 1) } - 1
        val rowIndex = match.groupValues[2].toIntOrNull()?.minus(1) ?: return@forEach
        if (isRow && !insert && rowIndex == index) return@forEach
        if (!isRow && !insert && columnIndex == index) return@forEach
        val nextRow = when {
            !isRow -> rowIndex
            insert && rowIndex >= index -> rowIndex + 1
            !insert && rowIndex > index -> rowIndex - 1
            else -> rowIndex
        }
        val nextColumn = when {
            isRow -> columnIndex
            insert && columnIndex >= index -> columnIndex + 1
            !insert && columnIndex > index -> columnIndex - 1
            else -> columnIndex
        }
        movedFormats[sheetColumnName(nextColumn + 1) + (nextRow + 1)] = format
    }

    val adjustedRows = rows.map { row ->
        row.map { value ->
            if (value.startsWith("=")) rewriteFormulaReferences(value, index, isRow, insert) else value
        }
    }
    return adjustedRows to movedFormats
}

/** Keep merged-cell ranges aligned when rows or columns are inserted/deleted. */
private fun transformMergedRanges(ranges: List<String>, index: Int, isRow: Boolean, insert: Boolean): List<String> {
    fun columnNumber(label: String): Int = label.fold(0) { acc, ch -> acc * 26 + (ch - 'A' + 1) } - 1
    fun columnLabel(value: Int): String {
        var n = value + 1
        val out = StringBuilder()
        while (n > 0) { val r = (n - 1) % 26; out.append(('A'.code + r).toChar()); n = (n - 1) / 26 }
        return out.reverse().toString()
    }
    val pattern = Regex("^([A-Z]+)([1-9][0-9]*):([A-Z]+)([1-9][0-9]*)$")
    return ranges.mapNotNull { raw ->
        val m = pattern.matchEntire(raw.uppercase()) ?: return@mapNotNull raw
        var c1 = columnNumber(m.groupValues[1]); var r1 = m.groupValues[2].toInt() - 1
        var c2 = columnNumber(m.groupValues[3]); var r2 = m.groupValues[4].toInt() - 1
        if (isRow) {
            val low = minOf(r1, r2); val high = maxOf(r1, r2)
            if (insert) {
                if (index <= low) { r1++; r2++ } else if (index <= high) { r2++ }
            } else {
                if (index < low) { r1--; r2-- }
                else if (index <= high) {
                    if (low == high) return@mapNotNull null
                    if (r1 <= r2) r2-- else r1--
                }
            }
        } else {
            val low = minOf(c1, c2); val high = maxOf(c1, c2)
            if (insert) {
                if (index <= low) { c1++; c2++ } else if (index <= high) { c2++ }
            } else {
                if (index < low) { c1--; c2-- }
                else if (index <= high) {
                    if (low == high) return@mapNotNull null
                    if (c1 <= c2) c2-- else c1--
                }
            }
        }
        if (c1 == c2 && r1 == r2) null
        else "${columnLabel(c1)}${r1 + 1}:${columnLabel(c2)}${r2 + 1}"
    }.distinct()
}

/** Rewrite A1 references outside quoted string literals after a structural edit. */
private fun rewriteFormulaReferences(formula: String, index: Int, isRow: Boolean, insert: Boolean): String {
    val reference = Regex("(?<![A-Za-z0-9_])(\\$?)([A-Z]{1,3})(\\$?)([1-9][0-9]*)(?![A-Za-z0-9_])")
    val output = StringBuilder()
    val segment = StringBuilder()
    var inString = false
    fun flushSegment() {
        val source = segment.toString()
        if (inString) {
            output.append(source)
        } else {
            output.append(reference.replace(source) { match ->
                val nextChar = source.getOrNull(match.range.last + 1)
                // Do not treat sheet names (Sheet1!) or function names (LOG10(...)) as cell references.
                if (nextChar == '!' || nextChar == '(') return@replace match.value
                val columnText = match.groupValues[2]
                val rowNumber = match.groupValues[4].toIntOrNull() ?: return@replace match.value
                val columnIndex = columnText.fold(0) { acc, char -> acc * 26 + (char - 'A' + 1) } - 1
                val coordinate = if (isRow) rowNumber - 1 else columnIndex
                if (!insert && coordinate == index) {
                    "#REF!"
                } else {
                    val adjusted = when {
                        insert && coordinate >= index -> coordinate + 1
                        !insert && coordinate > index -> coordinate - 1
                        else -> coordinate
                    }
                    val nextColumn = if (isRow) columnText else sheetColumnName(adjusted + 1)
                    val nextRow = if (isRow) adjusted + 1 else rowNumber
                    match.groupValues[1] + nextColumn + match.groupValues[3] + nextRow
                }
            })
        }
        segment.clear()
    }
    var position = 0
    while (position < formula.length) {
        val char = formula[position]
        if (char == '"') {
            if (inString && position + 1 < formula.length && formula[position + 1] == '"') {
                segment.append("\"\"")
                position += 2
                continue
            }
            flushSegment()
            inString = !inString
            output.append(char)
        } else {
            segment.append(char)
        }
        position++
    }
    flushSegment()
    return output.toString()
}

private fun formatSheetDisplay(value: String?, format: String): String? {
    if (value == null) return null
    val number = value.toDoubleOrNull() ?: return value
    return when (format) {
        "Rupiah" -> NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(number)
        "Persen" -> NumberFormat.getPercentInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 2
        }.format(number)
        "Angka" -> NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 6
        }.format(number)
        else -> value
    }
}

private fun sheetColumnName(index: Int): String {
    var number = index
    val result = StringBuilder()
    while (number > 0) {
        val remainder = (number - 1) % 26
        result.append(('A'.code + remainder).toChar())
        number = (number - 1) / 26
    }
    return result.reverse().toString()
}

@Composable
internal fun Modifier.physicalKeyboardAware(): Modifier = composed {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    var physicalKeyboard by remember {
        mutableStateOf(InputDevice.getDeviceIds().any { id ->
            val device = InputDevice.getDevice(id)
            device != null && !device.isVirtual &&
                (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
        })
    }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        fun refresh() {
            physicalKeyboard = InputDevice.getDeviceIds().any { id ->
                val device = InputDevice.getDevice(id)
                device != null && !device.isVirtual &&
                    (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
            }
        }
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refresh()
            override fun onInputDeviceRemoved(deviceId: Int) = refresh()
            override fun onInputDeviceChanged(deviceId: Int) = refresh()
        }
        refresh()
        manager?.registerInputDeviceListener(listener, null)
        onDispose { manager?.unregisterInputDeviceListener(listener) }
    }
    LaunchedEffect(physicalKeyboard, focused) {
        if (focused) {
            if (physicalKeyboard) keyboard?.hide() else keyboard?.show()
        }
    }
    this.onFocusChanged { focused = it.isFocused }
        .pointerHoverIcon(PointerIcon.Text)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WriterScreen(
    fileName: String,
    text: String,
    table: DocxTable?,
    onTableChange: (DocxTable?) -> Unit,
    status: String,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    paragraphAlignment: String,
    lineSpacing: Float,
    fontSize: Int,
    fontFamilyName: String,
    marginMm: Int,
    imageUris: List<Uri>,
    imageLayout: String,
    onImageLayoutChange: (String) -> Unit,
    columnCount: Int,
    onColumnCountChange: (Int) -> Unit,
    onInsertImage: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    onMarginChange: (Int) -> Unit,
    onBoldChange: (Boolean) -> Unit,
    onItalicChange: (Boolean) -> Unit,
    onUnderlineChange: (Boolean) -> Unit,
    onParagraphAlignmentChange: (String) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onFontFamilyChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onSaveDocx: () -> Unit,
    onPrint: () -> Unit,
    onNewDocument: () -> Unit,
    onBack: () -> Unit
) {
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var showFindReplace by remember { mutableStateOf(false) }
    var writerRibbonTab by remember { mutableStateOf("Home") }
    var showWriterMenu by remember { mutableStateOf(false) }
    var showWordContextMenu by remember { mutableStateOf(false) }
    var pageZoom by remember { mutableStateOf(1f) }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val softwareKeyboard = LocalSoftwareKeyboardController.current
    var editorHasFocus by remember(fileName) { mutableStateOf(false) }
    var editorValue by remember(fileName) { mutableStateOf(TextFieldValue(text)) }
    LaunchedEffect(text) {
        if (editorValue.text != text) editorValue = TextFieldValue(text, TextRange(text.length))
    }
    var hasPhysicalKeyboard by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        fun refreshPhysicalKeyboard() {
            hasPhysicalKeyboard = InputDevice.getDeviceIds().any { deviceId ->
                val device = InputDevice.getDevice(deviceId)
                device != null && !device.isVirtual &&
                    (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
            }
        }
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshPhysicalKeyboard()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshPhysicalKeyboard()
            override fun onInputDeviceChanged(deviceId: Int) = refreshPhysicalKeyboard()
        }
        refreshPhysicalKeyboard()
        inputManager?.registerInputDeviceListener(listener, null)
        onDispose { inputManager?.unregisterInputDeviceListener(listener) }
    }
    LaunchedEffect(hasPhysicalKeyboard, editorHasFocus) {
        if (editorHasFocus) {
            if (hasPhysicalKeyboard) softwareKeyboard?.hide()
            else softwareKeyboard?.show()
        }
    }
    var editorLineCount by remember(fileName) { mutableIntStateOf(1) }
    var findStatus by remember { mutableStateOf("") }
    var showShortcutHelp by remember { mutableStateOf(false) }
    // Keep undo history isolated per document; switching files must not reuse the previous document's edits.
    val history = remember(fileName) { mutableStateListOf(text) }
    var historyIndex by remember(fileName) { mutableIntStateOf(0) }
    fun changeText(next: String) {
        if (next == text) return
        while (history.lastIndex > historyIndex) history.removeAt(history.lastIndex)
        history.add(next)
        if (history.size > 100) history.removeAt(0)
        historyIndex = history.lastIndex
        onTextChange(next)
    }
    val canUndo = historyIndex > 0
    val canRedo = historyIndex < history.lastIndex
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val wideWorkspace = screenWidthDp >= 840
    val pageWidthDp = ((if (wideWorkspace) (screenWidthDp * 0.72f).coerceAtMost(680f)
        else (screenWidthDp - 40f).coerceAtLeast(260f)) * pageZoom)
    val pageHeightDp = pageWidthDp * 297f / 210f
    val lineHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) {
        (fontSize * lineSpacing).sp.toDp().value.coerceAtLeast(8f)
    }
    val pageLineCapacity = ((pageHeightDp - marginMm * 1.56f - 22f) / lineHeightDp)
        .toInt().coerceAtLeast(1)
    val pageCount = ((editorLineCount + pageLineCapacity - 1) / pageLineCapacity).coerceAtLeast(1)
    val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    Column(
        modifier = Modifier.fillMaxSize().imePadding().background(Color(0xFFF4F6F8))
            .padding(horizontal = if (wideWorkspace) 22.dp else if (screenWidthDp <= 360) 6.dp else 10.dp,
                vertical = if (wideWorkspace) 10.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (wideWorkspace) 8.dp else 5.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("‹")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Word", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(fileName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                OutlinedButton(onClick = onSave, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("TXT")
                }
                Button(onClick = onSaveDocx, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("DOCX")
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                listOf("Home" to "Beranda", "Insert" to "Sisipkan", "Layout" to "Tata Letak", "Review" to "Tinjau", "View" to "Tampilan").forEach { (tab, label) ->
                    if (writerRibbonTab == tab) {
                        Button(onClick = { showWriterMenu = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp)) {
                            Text(label, fontSize = 11.sp)
                        }
                    } else {
                        TextButton(onClick = { writerRibbonTab = tab; showWriterMenu = true },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
                            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                TextButton(onClick = { showFindReplace = !showFindReplace }) { Text("⌕ Cari", fontSize = 11.sp) }
            }
            if (showWriterMenu) {
                Surface(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.52f).dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(listOf("Home" to "Beranda", "Insert" to "Sisipkan", "Layout" to "Tata Letak", "Review" to "Tinjau", "View" to "Tampilan").firstOrNull { it.first == writerRibbonTab }?.second ?: "Menu",
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            TextButton(onClick = { showWriterMenu = false }) { Text("Tutup") }
                        }
        if (writerRibbonTab == "Insert") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Button(onClick = onInsertImage) { Text("＋ Sisipkan gambar") }
                Text("${imageUris.size} gambar", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf("front" to "Depan teks", "beside" to "Sebelah teks", "behind" to "Belakang teks").forEach { (value, label) ->
                    if (imageLayout == value) Button(onClick = { onImageLayoutChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text(label, fontSize = 11.sp) }
                    else OutlinedButton(onClick = { onImageLayoutChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text(label, fontSize = 11.sp) }
                }
            }
        }
        if (writerRibbonTab == "Insert") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (table == null) {
                    OutlinedButton(onClick = { onTableChange(DocxTable(List(3) { List(3) { "" } })) }) { Text("＋ Tabel 3×3") }
                } else {
                    OutlinedButton(onClick = {
                        if (table.rows.size < 30) onTableChange(table.copy(rows = table.rows + listOf(List(table.rows.firstOrNull()?.size ?: 1) { "" })))
                    }, enabled = table.rows.size < 30) { Text("+ Baris") }
                    OutlinedButton(onClick = {
                        if ((table.rows.firstOrNull()?.size ?: 0) < 8) onTableChange(table.copy(rows = table.rows.map { it + "" }))
                    }, enabled = (table.rows.firstOrNull()?.size ?: 0) < 8) { Text("+ Kolom") }
                    OutlinedButton(onClick = { onTableChange(null) }) { Text("Hapus tabel") }
                }
            }
            Text("Tabel dapat diedit per sel dan diekspor sebagai tabel DOCX asli.", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = {
                if (canUndo) { historyIndex--; onTextChange(history[historyIndex]) }
            }, enabled = canUndo) { Text("↶ Undo") }
            OutlinedButton(onClick = {
                if (canRedo) { historyIndex++; onTextChange(history[historyIndex]) }
            }, enabled = canRedo) { Text("↷ Redo") }
            if (bold) Button(onClick = { onBoldChange(false) }) { Text("B") }
            else OutlinedButton(onClick = { onBoldChange(true) }) { Text("B") }
            if (italic) Button(onClick = { onItalicChange(false) }) { Text("I") }
            else OutlinedButton(onClick = { onItalicChange(true) }) { Text("I") }
            if (underline) Button(onClick = { onUnderlineChange(false) }) { Text("U̲") }
            else OutlinedButton(onClick = { onUnderlineChange(true) }) { Text("U̲") }
            OutlinedButton(onClick = { onFontSizeChange((fontSize - 1).coerceAtLeast(8)) }) { Text("A−") }
            Text("$fontSize pt", modifier = Modifier.padding(top = 12.dp))
            OutlinedButton(onClick = { onFontSizeChange((fontSize + 1).coerceAtMost(36)) }) { Text("A+") }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Font", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            listOf("Arial", "Aptos", "Aptos Display", "Calibri", "Cambria", "Candara", "Times New Roman", "Georgia", "Garamond", "Palatino Linotype", "Verdana", "Tahoma", "Trebuchet MS", "Segoe UI", "Arial Narrow", "Roboto", "Noto Sans", "Consolas", "Courier New", "Impact", "Comic Sans MS").forEach { family ->
                if (fontFamilyName == family) Button(onClick = { onFontFamilyChange(family) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(family, fontSize = 11.sp, maxLines = 1) }
                else OutlinedButton(onClick = { onFontFamilyChange(family) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(family, fontSize = 11.sp, maxLines = 1) }
            }
        }
        if (writerRibbonTab == "Home") {
            Text("Daftar", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = {
                    val lines = text.split("\n")
                    val nonEmpty = lines.filter { it.isNotBlank() }
                    val hasBullets = nonEmpty.isNotEmpty() && nonEmpty.all { it.trimStart().startsWith("• ") }
                    val updated = lines.map { line ->
                        if (line.isBlank()) line
                        else if (hasBullets) line.replaceFirst(Regex("^\\s*•\\s?"), "")
                        else line.replaceFirst(Regex("^\\s*(?:•\\s?|\\d+[.)]\\s+)"), "").let { "• $it" }
                    }.joinToString("\n")
                    changeText(updated)
                }) { Text("• Bullet") }
                OutlinedButton(onClick = {
                    val lines = text.split("\n")
                    val nonEmpty = lines.filter { it.isNotBlank() }
                    val hasNumbers = nonEmpty.isNotEmpty() && nonEmpty.all { Regex("^\\s*\\d+[.)]\\s+").containsMatchIn(it) }
                    var number = 0
                    val updated = lines.map { line ->
                        if (line.isBlank()) line
                        else if (hasNumbers) line.replaceFirst(Regex("^\\s*\\d+[.)]\\s+"), "")
                        else {
                            number += 1
                            val clean = line.replaceFirst(Regex("^\\s*(?:•\\s?|\\d+[.)]\\s+)"), "")
                            "$number. $clean"
                        }
                    }.joinToString("\n")
                    changeText(updated)
                }) { Text("1. Numbering") }
            }
            Text("Daftar diterapkan pada semua baris berisi teks.", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Perataan paragraf", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("left" to "Kiri", "center" to "Tengah", "right" to "Kanan", "both" to "Rata kiri-kanan").forEach { (value, label) ->
                    if (paragraphAlignment == value) Button(onClick = { onParagraphAlignmentChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text(label, fontSize = 11.sp) }
                    else OutlinedButton(onClick = { onParagraphAlignmentChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text(label, fontSize = 11.sp) }
                }
            }
            Text("Jarak baris", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1.0f to "1,0", 1.15f to "1,15", 1.5f to "1,5", 2.0f to "2,0").forEach { (value, label) ->
                    if (lineSpacing == value) Button(onClick = { onLineSpacingChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(label) }
                    else OutlinedButton(onClick = { onLineSpacingChange(value) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(label) }
                }
            }
        }
        if (writerRibbonTab == "Layout") {
            Text("Margin halaman A4", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(15, 20, 25, 30).forEach { margin ->
                    if (marginMm == margin) Button(onClick = { onMarginChange(margin) }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 5.dp)) { Text("${margin} mm", fontSize = 10.sp) }
                    else OutlinedButton(onClick = { onMarginChange(margin) }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 5.dp)) { Text("${margin} mm", fontSize = 10.sp) }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Kolom koran", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "Satu", 2 to "Dua", 3 to "Tiga").forEach { (count, label) ->
                    if (columnCount == count) Button(onClick = { onColumnCountChange(count) }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) { Text(label, fontSize = 11.sp) }
                    else OutlinedButton(onClick = { onColumnCountChange(count) }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) { Text(label, fontSize = 11.sp) }
                }
            }
            Text("Kolom diterapkan pada dokumen DOCX saat diekspor.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$wordCount kata • ${text.length} karakter • ${text.lineSequence().count()} baris",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { showFindReplace = !showFindReplace }) {
                Text(if (showFindReplace) "Tutup cari" else "Cari / Ganti")
            }
        }
        if (showFindReplace) {
            OutlinedTextField(value = findText, onValueChange = { findText = it },
                modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), singleLine = true, label = { Text("Cari teks") })
            OutlinedTextField(value = replaceText, onValueChange = { replaceText = it },
                modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), singleLine = true, label = { Text("Ganti dengan") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    if (findText.isNotEmpty()) findStatus = "Ditemukan ${Regex(Regex.escape(findText), RegexOption.IGNORE_CASE).findAll(text).count()} kecocokan."
                }) { Text("Hitung") }
                Button(onClick = {
                    if (findText.isNotEmpty()) changeText(text.replace(findText, replaceText, ignoreCase = true))
                }, enabled = findText.isNotEmpty()) { Text("Ganti semua") }
            }
        }

                    }
                }
            }
        }
        // A small always-visible quick toolbar keeps the page editable without opening the ribbon.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E5EA))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(onClick = { if (canUndo) { historyIndex--; onTextChange(history[historyIndex]) } },
                    enabled = canUndo, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text("↶", fontSize = 17.sp) }
                TextButton(onClick = { if (canRedo) { historyIndex++; onTextChange(history[historyIndex]) } },
                    enabled = canRedo, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text("↷", fontSize = 17.sp) }
                TextButton(onClick = { onBoldChange(!bold) },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("B", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { onItalicChange(!italic) },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("I", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (italic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { onUnderlineChange(!underline) },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("U̲", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (underline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        TextButton(onClick = { onFontSizeChange((fontSize - 1).coerceAtLeast(8)) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text("A−") }
                        Text("$fontSize pt", fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        TextButton(onClick = { onFontSizeChange((fontSize + 1).coerceAtMost(36)) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 3.dp)) { Text("A+") }
                    }
                }
                TextButton(onClick = { showFindReplace = !showFindReplace },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text("⌕", fontSize = 17.sp) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { pageZoom = (pageZoom - 0.1f).coerceAtLeast(0.6f) }, enabled = pageZoom > 0.6f) { Text("-") }
            TextButton(onClick = { pageZoom = 1f }) { Text("${(pageZoom * 100).toInt()}%", fontWeight = FontWeight.SemiBold) }
            TextButton(onClick = { pageZoom = (pageZoom + 0.1f).coerceAtMost(1.5f) }, enabled = pageZoom < 1.5f) { Text("+") }
            TextButton(onClick = { pageZoom = 1f }) { Text("Sesuaikan") }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .background(Color(0xFFE9EDF2), RoundedCornerShape(8.dp))
                .padding(if (wideWorkspace) 18.dp else 8.dp)
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("LEMBAR DOKUMEN", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.7.sp)
                Text("A4 • ${marginMm} mm", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                modifier = Modifier.width(pageWidthDp.dp)
                    .height((pageHeightDp * pageCount + 10f * (pageCount - 1)).dp)
                    .align(androidx.compose.ui.Alignment.CenterHorizontally)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)),
                color = Color.Transparent,
                shadowElevation = 0.dp,
                shape = RoundedCornerShape(2.dp)
            ) {
                Box(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val pageHeightPx = pageHeightDp.dp.toPx()
                        val gapPx = 10.dp.toPx()
                        drawRect(color = Color(0xFFE8EBEF), size = size)
                        for (pageIndex in 0 until pageCount) {
                            val pageTop = pageIndex * (pageHeightPx + gapPx)
                            drawRect(
                                color = Color.White,
                                topLeft = androidx.compose.ui.geometry.Offset(0f, pageTop),
                                size = androidx.compose.ui.geometry.Size(size.width, pageHeightPx)
                            )
                            drawRect(
                                color = Color(0xFFD5DAE0),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, pageTop),
                                size = androidx.compose.ui.geometry.Size(size.width, pageHeightPx),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                    Column(
                    modifier = Modifier.fillMaxSize().padding((marginMm * 0.78f).dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(fileName.substringBeforeLast(".", fileName), fontSize = 8.sp,
                        color = Color(0xFF777777), maxLines = 1)
                    imageUris.forEach { imageUri ->
                        key(imageUri) {
                            WriterInsertedImage(imageUri = imageUri, layout = imageLayout, onRemove = { onRemoveImage(imageUri) })
                        }
                    }
                    BasicTextField(
                        value = editorValue,
                        onValueChange = { value ->
                            editorValue = value
                            changeText(value.text)
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .pointerHoverIcon(PointerIcon.Text)
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) {
                                    false
                                } else if (event.isCtrlPressed) {
                                    when (event.key) {
                                        Key.N -> { onNewDocument(); true }
                                        Key.A -> { editorValue = editorValue.copy(selection = TextRange(0, editorValue.text.length)); true }
                                        Key.P -> { onPrint(); true }
                                        Key.B -> { onBoldChange(!bold); true }
                                        Key.I -> { onItalicChange(!italic); true }
                                        Key.U -> { onUnderlineChange(!underline); true }
                                        Key.F -> { showFindReplace = true; writerRibbonTab = "Home"; true }
                                        Key.S -> { onSaveDocx(); true }
                                        Key.Z -> {
                                            if (canUndo) { historyIndex--; onTextChange(history[historyIndex]) }
                                            true
                                        }
                                        Key.Y -> {
                                            if (canRedo) { historyIndex++; onTextChange(history[historyIndex]) }
                                            true
                                        }
                                        else -> false
                                    }
                                } else {
                                    when (event.key) {
                                        Key.F1 -> { showShortcutHelp = true; true }
                                        Key.F2 -> { onBoldChange(!bold); findStatus = if (!bold) "Teks tebal aktif." else "Teks tebal nonaktif."; true }
                                        Key.F3 -> { showFindReplace = true; writerRibbonTab = "Home"; findStatus = "Panel pencarian dibuka."; true }
                                        Key.F4 -> { onItalicChange(!italic); findStatus = if (!italic) "Teks miring aktif." else "Teks miring nonaktif."; true }
                                        Key.F5 -> { showFindReplace = true; findStatus = "Panel Cari dan Ganti dibuka."; true }
                                        Key.F6 -> {
                                            val tabs = listOf("Home", "Insert", "Layout", "Review", "View")
                                            writerRibbonTab = tabs[(tabs.indexOf(writerRibbonTab).coerceAtLeast(0) + 1) % tabs.size]
                                            showWriterMenu = true
                                            findStatus = "Tab $writerRibbonTab dibuka."
                                            true
                                        }
                                        Key.F7 -> { writerRibbonTab = "Review"; showWriterMenu = true; findStatus = "Tab Tinjau dibuka."; true }
                                        Key.F8 -> { onUnderlineChange(!underline); findStatus = if (!underline) "Garis bawah aktif." else "Garis bawah nonaktif."; true }
                                        Key.F9 -> { pageZoom = 1f; findStatus = "Zoom dikembalikan ke 100%."; true }
                                        Key.F10 -> { showWriterMenu = !showWriterMenu; true }
                                        Key.F11 -> { writerRibbonTab = "View"; showWriterMenu = true; true }
                                        Key.F12 -> { onSaveDocx(); findStatus = "Menyimpan dokumen DOCX."; true }
                                        else -> false
                                    }
                                }
                            }
                            .pointerInteropFilter { event ->
                                if (event.action == MotionEvent.ACTION_DOWN &&
                                    event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                                    showWordContextMenu = true
                                    true
                                } else false
                            }
                            .onFocusChanged { focus ->
                                editorHasFocus = focus.isFocused
                                if (focus.isFocused && hasPhysicalKeyboard) softwareKeyboard?.hide()
                            },
                        onTextLayout = { layout -> editorLineCount = layout.lineCount.coerceAtLeast(1) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF202124),
                            fontSize = (fontSize * 0.72f).sp,
                            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic
                                else androidx.compose.ui.text.font.FontStyle.Normal,
                            textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else androidx.compose.ui.text.style.TextDecoration.None,
                            textAlign = when (paragraphAlignment) {
                                "center" -> androidx.compose.ui.text.style.TextAlign.Center
                                "right" -> androidx.compose.ui.text.style.TextAlign.End
                                "both" -> androidx.compose.ui.text.style.TextAlign.Justify
                                else -> androidx.compose.ui.text.style.TextAlign.Start
                            },
                            fontFamily = FontFamily(android.graphics.Typeface.create(
                                fontFamilyName,
                                android.graphics.Typeface.NORMAL
                            )),
                            lineHeight = (fontSize * lineSpacing).sp
                        ),
                        decorationBox = { innerTextField ->
                            Box {
                                if (text.isEmpty()) Text("Mulai mengetik dokumen…",
                                    color = Color(0xFF9AA0A6), fontSize = 10.sp)
                                innerTextField()
                            }
                        }
                    )
                    DropdownMenu(expanded = showWordContextMenu, onDismissRequest = { showWordContextMenu = false }) {
                        DropdownMenuItem(text = { Text("Salin pilihan") }, enabled = editorValue.selection.start != editorValue.selection.end, onClick = {
                            val start = minOf(editorValue.selection.start, editorValue.selection.end)
                            val end = maxOf(editorValue.selection.start, editorValue.selection.end)
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(editorValue.text.substring(start, end)))
                            showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text("Potong pilihan") }, enabled = editorValue.selection.start != editorValue.selection.end, onClick = {
                            val start = minOf(editorValue.selection.start, editorValue.selection.end)
                            val end = maxOf(editorValue.selection.start, editorValue.selection.end)
                            val updated = editorValue.text.removeRange(start, end)
                            editorValue = TextFieldValue(updated, TextRange(start))
                            changeText(updated)
                            showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text("Tempel") }, onClick = {
                            clipboardManager.getText()?.text?.let { pasted ->
                                val start = minOf(editorValue.selection.start, editorValue.selection.end)
                                val end = maxOf(editorValue.selection.start, editorValue.selection.end)
                                val updated = editorValue.text.replaceRange(start, end, pasted)
                                val cursor = start + pasted.length
                                editorValue = TextFieldValue(updated, TextRange(cursor))
                                changeText(updated)
                            }
                            showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text(if (bold) "Nonaktifkan Tebal" else "Tebal") }, onClick = {
                            onBoldChange(!bold); showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text(if (italic) "Nonaktifkan Miring" else "Miring") }, onClick = {
                            onItalicChange(!italic); showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text(if (underline) "Nonaktifkan Garis Bawah" else "Garis Bawah") }, onClick = {
                            onUnderlineChange(!underline); showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text("Perbesar font") }, onClick = {
                            onFontSizeChange((fontSize + 1).coerceAtMost(36)); showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text("Perkecil font") }, onClick = {
                            onFontSizeChange((fontSize - 1).coerceAtLeast(6)); showWordContextMenu = false
                        })
                        DropdownMenuItem(text = { Text("Rata kiri") }, onClick = { onParagraphAlignmentChange("left"); showWordContextMenu = false })
                        DropdownMenuItem(text = { Text("Rata tengah") }, onClick = { onParagraphAlignmentChange("center"); showWordContextMenu = false })
                        DropdownMenuItem(text = { Text("Rata kanan") }, onClick = { onParagraphAlignmentChange("right"); showWordContextMenu = false })
                        DropdownMenuItem(text = { Text("Rata kiri-kanan") }, onClick = { onParagraphAlignmentChange("both"); showWordContextMenu = false })
                        DropdownMenuItem(text = { Text("Sisipkan gambar") }, onClick = { onInsertImage(); showWordContextMenu = false })
                        DropdownMenuItem(text = { Text("Simpan dokumen") }, onClick = { onSaveDocx(); showWordContextMenu = false })
                    }
                    if (table != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            table.rows.forEachIndexed { rowIndex, row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    row.forEachIndexed { columnIndex, cell ->
                                        var showTableCellMenu by remember(rowIndex, columnIndex) { mutableStateOf(false) }
                                        Surface(
                                            modifier = Modifier.width(104.dp).heightIn(min = 34.dp)
                                                .pointerInteropFilter { event ->
                                                    if (event.action == MotionEvent.ACTION_DOWN &&
                                                        event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                                                        showTableCellMenu = true
                                                        true
                                                    } else false
                                                },
                                            color = if (rowIndex == 0) Color(0xFFEAF1FB) else Color.White,
                                            border = androidx.compose.foundation.BorderStroke(0.7.dp, Color(0xFF9AA7B5)),
                                            shape = RoundedCornerShape(2.dp)
                                        ) {
                                            Box {
                                                BasicTextField(
                                                    value = cell,
                                                    onValueChange = { value ->
                                                        val updated = table.rows.map { it.toMutableList() }.toMutableList()
                                                        updated[rowIndex][columnIndex] = value
                                                        onTableChange(DocxTable(updated.map { it.toList() }))
                                                    },
                                                    modifier = Modifier.padding(5.dp).fillMaxWidth().physicalKeyboardAware(),
                                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF202124), fontSize = 9.sp),
                                                    decorationBox = { inner ->
                                                        Box {
                                                            if (cell.isEmpty()) Text("Isi sel", color = Color(0xFF9AA0A6), fontSize = 8.sp)
                                                            inner()
                                                        }
                                                    }
                                                )
                                                DropdownMenu(expanded = showTableCellMenu, onDismissRequest = { showTableCellMenu = false }) {
                                                    DropdownMenuItem(text = { Text("Salin sel") }, onClick = {
                                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cell))
                                                        showTableCellMenu = false
                                                    })
                                                    DropdownMenuItem(text = { Text("Potong sel") }, onClick = {
                                                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(cell))
                                                        val updated = table.rows.map { it.toMutableList() }.toMutableList()
                                                        updated[rowIndex][columnIndex] = ""
                                                        onTableChange(DocxTable(updated.map { it.toList() }))
                                                        showTableCellMenu = false
                                                    })
                                                    DropdownMenuItem(text = { Text("Tempel") }, onClick = {
                                                        val updated = table.rows.map { it.toMutableList() }.toMutableList()
                                                        updated[rowIndex][columnIndex] = clipboardManager.getText()?.text.orEmpty()
                                                        onTableChange(DocxTable(updated.map { it.toList() }))
                                                        showTableCellMenu = false
                                                    })
                                                    DropdownMenuItem(text = { Text("Kosongkan sel") }, onClick = {
                                                        val updated = table.rows.map { it.toMutableList() }.toMutableList()
                                                        updated[rowIndex][columnIndex] = ""
                                                        onTableChange(DocxTable(updated.map { it.toList() }))
                                                        showTableCellMenu = false
                                                    })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text("Halaman 1 dari $pageCount", fontSize = 7.sp,
                        color = Color(0xFF888888), modifier = Modifier.align(androidx.compose.ui.Alignment.End))
                    }
                }
            }
            
        }
        if (findStatus.isNotBlank()) Text(findStatus, color = MaterialTheme.colorScheme.primary)
        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.primary)
        
    }

    if (showShortcutHelp) {
        AlertDialog(
            onDismissRequest = { showShortcutHelp = false },
            title = { Text("Pintasan keyboard Word") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Ctrl + B" to "Tebal",
                        "Ctrl + I" to "Miring",
                        "Ctrl + U" to "Garis bawah",
                        "Ctrl + F" to "Cari",
                        "Ctrl + S" to "Simpan DOCX",
                        "Ctrl + P" to "Cetak",
                        "Ctrl + Z / Y" to "Urungkan / Ulangi",
                        "F1" to "Bantuan pintasan",
                        "F2 / F4 / F8" to "Tebal / Miring / Garis bawah",
                        "F3 / F5" to "Cari / Cari dan Ganti",
                        "F6" to "Pindah tab pita",
                        "F7" to "Buka tab Tinjau",
                        "F9" to "Zoom 100%",
                        "F10 / F11" to "Menu / tab Tampilan",
                        "F12" to "Simpan DOCX"
                    ).forEach { (key, action) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(key, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(action, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Pintasan memerlukan keyboard fisik. Fungsi cetak mengikuti layanan cetak Android yang tersedia.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showShortcutHelp = false }) { Text("Tutup") }
            }
        )
    }

}

@Composable
private fun WriterInsertedImage(imageUri: Uri, layout: String, onRemove: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = imageUri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    android.graphics.BitmapFactory.decodeStream(input)
                }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (layout == "beside") androidx.compose.ui.Alignment.Start else androidx.compose.ui.Alignment.CenterHorizontally) {
            Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Gambar dokumen",
                modifier = Modifier.fillMaxWidth(if (layout == "beside") 0.48f else 1f).heightIn(max = 220.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            TextButton(onClick = onRemove) { Text("Hapus gambar") }
        }
    } else {
        Text("Gambar tidak dapat dimuat", color = Color(0xFFB3261E), fontSize = 10.sp)
    }
}

@Composable
private fun OfficeToolCard(icon: String, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = when (icon) {
        "W" -> Color(0xFF185ABD)
        "X" -> Color(0xFF217346)
        "P" -> Color(0xFFD65A31)
        else -> Color(0xFFB3261E)
    }
    Card(
        modifier = modifier.heightIn(min = 126.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(if (LocalConfiguration.current.screenWidthDp <= 360) 11.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Surface(modifier = Modifier.size(44.dp), shape = RoundedCornerShape(12.dp), color = accent) {
                    Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(icon, fontSize = if (icon == "PDF") 11.sp else 22.sp,
                            fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
                Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 25.sp,
                    fontWeight = FontWeight.Light)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(subtitle, fontSize = 10.sp, lineHeight = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PdfReaderScreen(uri: Uri, fileName: String, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var pageIndex by remember(uri) { mutableIntStateOf(0) }
    var pageInput by remember(uri) { mutableStateOf("1") }
    val pageCount by produceState(initialValue = 0, key1 = uri) {
        value = withContext(Dispatchers.IO) { getPdfPageCount(context, uri) }
    }
    val pageBitmap by produceState<Bitmap?>(initialValue = null, key1 = uri, key2 = pageIndex) {
        value = withContext(Dispatchers.IO) { renderPdfPage(context, uri, pageIndex) }
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val wideWorkspace = screenWidthDp >= 840
    LaunchedEffect(pageIndex) { pageInput = (pageIndex + 1).toString() }
    var showPdfContextMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().focusable().background(Color(0xFFF3F5F8))
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.P) {
                    pageBitmap?.let { bitmap -> printPdfPage(context, fileName, pageIndex + 1, bitmap) }
                    true
                } else if (event.type == KeyEventType.KeyDown && event.key == Key.Home) { pageIndex = 0; true }
                else if (event.type == KeyEventType.KeyDown && event.key == Key.MoveEnd) { pageIndex = (pageCount - 1).coerceAtLeast(0); true }
                else if (event.type == KeyEventType.KeyDown && event.key == Key.PageDown) { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1); true }
                else if (event.type == KeyEventType.KeyDown && event.key == Key.PageUp) { pageIndex = (pageIndex - 1).coerceAtLeast(0); true }
                else false
            }
            .padding(horizontal = if (wideWorkspace) 28.dp else if (screenWidthDp <= 360) 8.dp else 14.dp,
                vertical = if (wideWorkspace) 16.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (wideWorkspace) 14.dp else 9.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E5EA))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("‹ Kembali") }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("PDF", color = Color(0xFF185ABD), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(fileName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFEAF1FB)) {
                    Text(
                        if (pageCount > 0) "$pageCount halaman" else "Memuat…",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        color = Color(0xFF185ABD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E5EA))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("Halaman", fontSize = 12.sp, color = Color(0xFF5F6368))
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { value -> pageInput = value.filter { it.isDigit() }.take(6) },
                    modifier = Modifier.width(76.dp).physicalKeyboardAware(),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                    label = { Text("Nomor") }
                )
                Text("/ $pageCount", fontSize = 13.sp, color = Color(0xFF5F6368))
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                    enabled = pageIndex > 0
                ) { Text("‹", fontSize = 18.sp) }
                Button(
                    onClick = {
                        val target = pageInput.toIntOrNull()
                        if (target != null && pageCount > 0) pageIndex = (target - 1).coerceIn(0, pageCount - 1)
                    },
                    enabled = pageCount > 0
                ) { Text("Ke") }
                OutlinedButton(
                    onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) },
                    enabled = pageCount > 0 && pageIndex < pageCount - 1
                ) { Text("›", fontSize = 18.sp) }
            }
        }

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(if (wideWorkspace) 0.82f else 1f)
                .align(androidx.compose.ui.Alignment.CenterHorizontally),
            color = Color(0xFFE7EBF0),
            shape = RoundedCornerShape(10.dp)
        ) {
            if (pageBitmap != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(if (wideWorkspace) 18.dp else 7.dp)
                        .pointerInteropFilter { event ->
                            if (event.action == MotionEvent.ACTION_DOWN &&
                                event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                                showPdfContextMenu = true
                                true
                            } else false
                        },
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.White,
                        shape = RoundedCornerShape(2.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5D9DE)),
                        shadowElevation = 3.dp
                    ) {
                        Image(
                            bitmap = pageBitmap!!.asImageBitmap(),
                            contentDescription = "Halaman PDF ${pageIndex + 1}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                    }
                    DropdownMenu(expanded = showPdfContextMenu, onDismissRequest = { showPdfContextMenu = false }) {
                        DropdownMenuItem(text = { Text("Halaman pertama") }, onClick = {
                            pageIndex = 0; showPdfContextMenu = false
                        }, enabled = pageCount > 0 && pageIndex != 0)
                        DropdownMenuItem(text = { Text("Halaman sebelumnya") }, onClick = {
                            pageIndex = (pageIndex - 1).coerceAtLeast(0); showPdfContextMenu = false
                        }, enabled = pageIndex > 0)
                        DropdownMenuItem(text = { Text("Halaman berikutnya") }, onClick = {
                            pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1); showPdfContextMenu = false
                        }, enabled = pageCount > 0 && pageIndex < pageCount - 1)
                        DropdownMenuItem(text = { Text("Halaman terakhir") }, onClick = {
                            pageIndex = (pageCount - 1).coerceAtLeast(0); showPdfContextMenu = false
                        }, enabled = pageCount > 0 && pageIndex != pageCount - 1)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(if (pageCount == 0) "PDF tidak dapat dibuka" else "Memuat halaman…",
                        fontWeight = FontWeight.SemiBold, color = Color(0xFF394150))
                    Text(
                        if (pageCount == 0) "Pastikan file PDF tidak rusak atau dilindungi kata sandi."
                        else "Sedang menyiapkan tampilan halaman.",
                        color = Color(0xFF697586), fontSize = 12.sp
                    )
                }
            }
        }
        Text(
            if (pageCount > 0) "Halaman ${pageIndex + 1} dari $pageCount"
            else "Pembaca PDF offline",
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = Color(0xFF687385), fontSize = 11.sp
        )
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
        } ?: uri.lastPathSegment ?: "Dokumen"
    } catch (_: Exception) { uri.lastPathSegment ?: "Dokumen" }
}


private fun extractSheetChartValues(rows: List<List<String>>, rangeText: String): List<Pair<String, Float>> {
    val match = Regex("^([A-Z]+)([0-9]+):([A-Z]+)([0-9]+)$").matchEntire(rangeText.trim().uppercase()) ?: return emptyList()
    fun col(text: String) = text.fold(0) { acc, ch -> acc * 26 + (ch - 'A' + 1) } - 1
    val c1 = col(match.groupValues[1]); val r1 = match.groupValues[2].toIntOrNull()?.minus(1) ?: return emptyList()
    val c2 = col(match.groupValues[3]); val r2 = match.groupValues[4].toIntOrNull()?.minus(1) ?: return emptyList()
    val left = minOf(c1, c2); val right = maxOf(c1, c2); val top = minOf(r1, r2); val bottom = maxOf(r1, r2)
    if (right - left != 1 || bottom <= top || bottom - top > 100 || top < 0 || left < 0) return emptyList()
    return (top + 1..bottom).mapNotNull { row ->
        val label = rows.getOrNull(row)?.getOrNull(left)?.takeIf { it.isNotBlank() } ?: "Item ${row + 1}"
        val number = rows.getOrNull(row)?.getOrNull(right)?.replace(",", ".")?.toFloatOrNull()
        if (number == null || !number.isFinite()) null else label to number
    }
}

@Composable
private fun SheetChartCard(
    title: String,
    type: String,
    values: List<Pair<String, Float>>,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    onMove: (Float, Float) -> Unit,
    onResize: (Float) -> Unit
) {
    val colors = listOf(Color(0xFF217346), Color(0xFF4472C4), Color(0xFFFFC000), Color(0xFFED7D31), Color(0xFF7030A0), Color(0xFF00A6A6))
    Card(modifier = Modifier.fillMaxWidth().graphicsLayer {
            translationX = offsetX
            translationY = offsetY
            scaleX = scale
            scaleY = scale
        }, colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4472C4))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Pindahkan grafik", color = Color(0xFF4472C4), fontSize = 10.sp,
                    modifier = Modifier.weight(1f).pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onMove(drag.x, drag.y)
                        }
                    })
                Text("Ubah ukuran", color = Color(0xFF4472C4), fontSize = 10.sp,
                    modifier = Modifier.pointerInput(scale) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val factor = 1f + (drag.x + drag.y) / 500f
                            onResize(factor.coerceIn(0.85f, 1.15f))
                        }
                    })
            }
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF263238))
            Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                val left = 24.dp.toPx(); val right = size.width - 12.dp.toPx()
                val top = 12.dp.toPx(); val bottom = size.height - 22.dp.toPx()
                val maxValue = values.maxOfOrNull { it.second }?.coerceAtLeast(0.01f) ?: 1f
                val minValue = values.minOfOrNull { it.second }?.coerceAtMost(0f) ?: 0f
                val span = (maxValue - minValue).coerceAtLeast(0.01f)
                if (type == "Lingkaran") {
                    val total = values.sumOf { kotlin.math.abs(it.second.toDouble()) }.toFloat().coerceAtLeast(0.01f)
                    val diameter = minOf(size.width, size.height - 8.dp.toPx()) * 0.82f
                    var start = -90f
                    values.forEachIndexed { index, item ->
                        val sweep = kotlin.math.abs(item.second) / total * 360f
                        drawArc(colors[index % colors.size], start, sweep, true,
                            topLeft = androidx.compose.ui.geometry.Offset((size.width - diameter) / 2, (size.height - diameter) / 2),
                            size = androidx.compose.ui.geometry.Size(diameter, diameter))
                        start += sweep
                    }
                } else {
                    repeat(4) { i ->
                        val y = top + (bottom - top) * i / 3f
                        drawLine(Color(0xFFE6E9ED), androidx.compose.ui.geometry.Offset(left, y), androidx.compose.ui.geometry.Offset(right, y), 1.dp.toPx())
                    }
                    val step = (right - left) / values.size.coerceAtLeast(1)
                    val points = values.mapIndexed { index, item ->
                        androidx.compose.ui.geometry.Offset(left + step * (index + 0.5f), bottom - ((item.second - minValue) / span) * (bottom - top))
                    }
                    if (type == "Garis" || type == "Kombinasi") {
                        if (type == "Kombinasi") points.forEachIndexed { index, point ->
                            val barWidth = step * 0.48f
                            drawRect(colors[index % colors.size], androidx.compose.ui.geometry.Offset(point.x - barWidth / 2, point.y),
                                androidx.compose.ui.geometry.Size(barWidth, bottom - point.y))
                        }
                        points.zipWithNext().forEach { (a, b) -> drawLine(Color(0xFF1565C0), a, b, 3.dp.toPx()) }
                        points.forEach { drawCircle(Color(0xFF1565C0), 4.dp.toPx(), it) }
                    } else if (type == "Batang") {
                        val band = (bottom - top) / values.size.coerceAtLeast(1)
                        values.forEachIndexed { index, item ->
                            val barLength = ((item.second - minValue) / span) * (right - left)
                            drawRect(colors[index % colors.size],
                                androidx.compose.ui.geometry.Offset(left, top + index * band + band * 0.18f),
                                androidx.compose.ui.geometry.Size(barLength, band * 0.64f))
                        }
                    } else {
                        points.forEachIndexed { index, point ->
                            val barWidth = step * 0.58f
                            drawRect(colors[index % colors.size], androidx.compose.ui.geometry.Offset(point.x - barWidth / 2, point.y),
                                androidx.compose.ui.geometry.Size(barWidth, bottom - point.y))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                values.forEachIndexed { index, item ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(9.dp).background(colors[index % colors.size], RoundedCornerShape(2.dp)))
                        Text("${item.first}: ${"%.2f".format(item.second)}", fontSize = 10.sp, color = Color(0xFF455A64))
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetFlowDiagram(title: String, type: String, steps: List<String>) {
    val nodes = steps.take(12)
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DEE5))) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF263238))
            when (type) {
                "Siklus" -> {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        nodes.forEachIndexed { index, step ->
                            Surface(color = Color(0xFFE2F0D9), shape = RoundedCornerShape(18.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF78909C))) {
                                Text(step, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), fontSize = 12.sp)
                            }
                            if (index < nodes.lastIndex) Text("↻", color = Color(0xFF217346), fontSize = 20.sp)
                        }
                    }
                    Text("↺ Siklus berulang", color = Color(0xFF217346), fontSize = 11.sp)
                }
                "Organisasi", "Hierarki" -> {
                    nodes.forEachIndexed { index, step ->
                        val indent = if (type == "Organisasi") (index % 3) * 18 else index.coerceAtMost(3) * 14
                        Surface(color = if (index == 0) Color(0xFFDDEBF7) else Color.White,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF78909C)),
                            modifier = Modifier.padding(start = indent.dp)) {
                            Text(step, modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp), fontSize = 12.sp)
                        }
                        if (index < nodes.lastIndex) Text(if (type == "Organisasi") "↙   ↓   ↘" else "↓", color = Color(0xFF217346), fontSize = 18.sp)
                    }
                }
                else -> {
                    nodes.forEachIndexed { index, step ->
                        Surface(color = when (index) { 0 -> Color(0xFFE2F0D9); nodes.lastIndex -> Color(0xFFDDEBF7); else -> Color.White },
                            shape = if (index == 0 || index == nodes.lastIndex) RoundedCornerShape(24.dp) else RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF78909C))) {
                            Text(step, modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp), fontSize = 13.sp)
                        }
                        if (index < nodes.lastIndex) Text("↓", color = Color(0xFF217346), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (steps.size > 12) Text("Maksimal 12 langkah ditampilkan.", fontSize = 10.sp, color = Color.Gray)
        }
    }
}


private fun getPdfPageCount(context: Context, uri: Uri): Int {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
        } ?: 0
    } catch (_: Exception) { 0 }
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
    } catch (_: Exception) { null }
}
