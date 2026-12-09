package com.harmanibike.tataoffice

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.view.MotionEvent
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class OfficeSlide(val title: String, val body: String)

data class SlideTheme(
    val name: String,
    val background: String,
    val panel: String,
    val title: String,
    val accent: String
)

private val slideThemes = listOf(
    SlideTheme("Indigo", "FFFFFF", "EEF2FF", "312E81", "4F46E5"),
    SlideTheme("Office", "FFFFFF", "EAF2F8", "1F4E79", "4472C4"),
    SlideTheme("Forest", "F7FAF7", "E3F0E6", "205C3B", "39845A"),
    SlideTheme("Dark", "20242C", "303846", "FFFFFF", "69A7FF")
)

object PptxCodec {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    fun write(slides: List<OfficeSlide>, theme: SlideTheme = slideThemes.first()): ByteArray {
        val data = slides.ifEmpty { listOf(OfficeSlide("Presentasi Baru", "")) }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun put(path: String, xml: String) {
                z.putNextEntry(ZipEntry(path)); z.write(xml.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
            put("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/><Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/><Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/><Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""" + data.indices.joinToString("") { "<Override PartName=\"/ppt/slides/slide${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slide+xml\"/>" } + "</Types>")
            put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/></Relationships>""")
            put("ppt/presentation.xml", """<?xml version="1.0" encoding="UTF-8"?><p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst><p:sldIdLst>""" + data.indices.joinToString("") { "<p:sldId id=\"${256 + it}\" r:id=\"rId${it + 2}\"/>" } + """</p:sldIdLst><p:sldSz cx="9144000" cy="5143500" type="wide"/><p:notesSz cx="6858000" cy="9144000"/></p:presentation>""")
            put("ppt/_rels/presentation.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""" + data.indices.joinToString("") { "<Relationship Id=\"rId${it + 2}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide\" Target=\"slides/slide${it + 1}.xml\"/>" } + "</Relationships>")
            put("ppt/slideMasters/slideMaster1.xml", """<?xml version="1.0" encoding="UTF-8"?><p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvGrpSpPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr></p:spTree></p:cSld><p:clrMap accent1="${theme.accent}" accent2="06B6D4" accent3="70AD47" accent4="FFC000" accent5="5B9BD5" accent6="A5A5A5" bg1="lt1" bg2="lt2" tx1="dk1" tx2="dk2" hlink="hlink" folHlink="folHlink"/><p:sldLayoutIdLst><p:sldLayoutId id="1" r:id="rId1"/></p:sldLayoutIdLst><p:txStyles><p:titleStyle/><p:bodyStyle/><p:otherStyle/></p:txStyles></p:sldMaster>""")
            put("ppt/slideMasters/_rels/slideMaster1.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/></Relationships>""")
            put("ppt/slideLayouts/slideLayout1.xml", """<?xml version="1.0" encoding="UTF-8"?><p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1"><p:cSld name="Blank"><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvGrpSpPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr></p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>""")
            put("ppt/slideLayouts/_rels/slideLayout1.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/></Relationships>""")
            put("ppt/theme/theme1.xml", """<?xml version="1.0" encoding="UTF-8"?><a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="AOffice"><a:themeElements><a:clrScheme name="AOffice"><a:dk1><a:srgbClr val="000000"/></a:dk1><a:lt1><a:srgbClr val="FFFFFF"/></a:lt1><a:dk2><a:srgbClr val="1F2937"/></a:dk2><a:lt2><a:srgbClr val="F3F4F6"/></a:lt2><a:accent1><a:srgbClr val="${theme.accent}"/></a:accent1><a:accent2><a:srgbClr val="06B6D4"/></a:accent2><a:accent3><a:srgbClr val="70AD47"/></a:accent3><a:accent4><a:srgbClr val="FFC000"/></a:accent4><a:accent5><a:srgbClr val="5B9BD5"/></a:accent5><a:accent6><a:srgbClr val="A5A5A5"/></a:accent6><a:hlink><a:srgbClr val="0563C1"/></a:hlink><a:folHlink><a:srgbClr val="954F72"/></a:folHlink></a:clrScheme><a:fontScheme name="AOffice"><a:majorFont><a:latin typeface="Arial"/></a:majorFont><a:minorFont><a:latin typeface="Arial"/></a:minorFont></a:fontScheme><a:fmtScheme name="AOffice"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="6350"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme></a:themeElements></a:theme>""")
            data.forEachIndexed { i, slide ->
                val paragraphs = slide.body.split("\n").joinToString("") { line -> "<a:p><a:pPr marL=\"220000\" indent=\"-180000\"><a:buChar char=\"•\"/></a:pPr><a:r><a:rPr lang=\"id-ID\" sz=\"2000\"/><a:t>${esc(line)}</a:t></a:r><a:endParaRPr lang=\"id-ID\"/></a:p>" }
                put("ppt/slides/slide${i + 1}.xml", """<?xml version="1.0" encoding="UTF-8"?><p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvGrpSpPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr><p:sp><p:nvSpPr><p:cNvPr id="2" name="Judul"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="600000" y="500000"/><a:ext cx="7900000" cy="1100000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:solidFill><a:srgbClr val="${theme.panel}"/></a:solidFill><a:ln><a:noFill/></a:ln></p:spPr><p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="id-ID" sz="3000" b="1"><a:solidFill><a:srgbClr val="${theme.title}"/></a:solidFill></a:rPr><a:t>${esc(slide.title)}</a:t></a:r><a:endParaRPr lang="id-ID"/></a:p></p:txBody></p:sp><p:sp><p:nvSpPr><p:cNvPr id="3" name="Isi"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="700000" y="1900000"/><a:ext cx="7700000" cy="3000000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/><a:ln><a:noFill/></a:ln></p:spPr><p:txBody><a:bodyPr wrap="square"/><a:lstStyle/>$paragraphs</p:txBody></p:sp></p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>""")
                put("ppt/slides/_rels/slide${i + 1}.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/></Relationships>""")
            }
        }
        return out.toByteArray()
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SlidesStudioScreen(slides: List<OfficeSlide>, onSlidesChange: (List<OfficeSlide>) -> Unit, onExport: (SlideTheme) -> Unit, onPrint: () -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    var ribbonTab by remember { mutableStateOf("Home") }
    var selectedTheme by remember { mutableStateOf(slideThemes.first()) }
    val current = slides.getOrNull(selected) ?: OfficeSlide("Presentasi Baru", "")
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val wideWorkspace = screenWidthDp >= 700
    val accent = Color(0xFFD65A31)
    Column(Modifier.fillMaxSize().focusable().onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
            when (event.key) {
                Key.P -> { onPrint(); true }
                Key.S -> { onExport(selectedTheme); true }
                Key.M -> { onSlidesChange(slides + OfficeSlide("Slide ${slides.size + 1}", "")); selected = slides.size; true }
                Key.D -> {
                    val currentSlide = slides.getOrNull(selected)
                    if (currentSlide != null) {
                        onSlidesChange(slides.toMutableList().apply { add(selected + 1, currentSlide.copy(title = currentSlide.title + " (Salinan)")) })
                        selected++
                    }
                    true
                }
                else -> false
            }
        } else if (event.type == KeyEventType.KeyDown && event.key == Key.PageDown) {
            selected = (selected + 1).coerceAtMost(slides.lastIndex); true
        } else if (event.type == KeyEventType.KeyDown && event.key == Key.PageUp) {
            selected = (selected - 1).coerceAtLeast(0); true
        } else false
    }.background(Color(0xFFF3F4F6))
        .padding(horizontal = if (wideWorkspace) 20.dp else 8.dp, vertical = if (wideWorkspace) 12.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(color = Color.White, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFE1E4E8))) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("‹", Modifier.clickable { onBack() }.padding(horizontal = 5.dp), color = Color(0xFF444746), fontSize = 25.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("PowerPoint", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color(0xFF333333))
                    Text("Presentasi ${slides.size} slide", fontSize = 10.sp, color = Color(0xFF777777), maxLines = 1)
                }
                TextButton(onClick = { onExport(selectedTheme) }) { Text("Simpan PPTX", color = accent, fontSize = 12.sp) }
            }
        }
        OfficeRibbon(tabs = listOf("Home", "Insert", "Design", "View"), selected = ribbonTab, onSelect = { ribbonTab = it },
            commands = when (ribbonTab) {
                "Insert" -> listOf("+ Slide", "Duplikat", "Hapus")
                "Design" -> listOf("Tema", "Latar slide", "Format 16:9")
                "View" -> listOf("Normal", "Daftar slide", "Zoom")
                else -> listOf("Judul", "Isi", "Sebelumnya", "Berikutnya")
            })
        if (ribbonTab == "Design") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                slideThemes.forEach { theme ->
                    if (selectedTheme.name == theme.name) Button(onClick = { selectedTheme = theme }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(theme.name, fontSize = 11.sp) }
                    else OutlinedButton(onClick = { selectedTheme = theme }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(theme.name, fontSize = 11.sp) }
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (wideWorkspace) {
                Surface(Modifier.width(112.dp).fillMaxHeight(), color = Color.White, shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, Color(0xFFE1E4E8))) {
                    LazyColumn(Modifier.padding(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        itemsIndexed(slides) { i, slide ->
                            var showSlideContextMenu by remember(i) { mutableStateOf(false) }
                            Surface(Modifier.fillMaxWidth()
                                .clickable { selected = i }
                                .pointerInteropFilter { event ->
                                    if (event.action == MotionEvent.ACTION_DOWN &&
                                        event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                                        selected = i
                                        showSlideContextMenu = true
                                        true
                                    } else false
                                },
                                color = if (i == selected) Color(0xFFFFE9E1) else Color(0xFFF7F7F7),
                                shape = RoundedCornerShape(5.dp), border = BorderStroke(0.5.dp, if (i == selected) accent else Color(0xFFE2E2E2))) {
                                Column(Modifier.padding(5.dp)) {
                                    Text("${i + 1}", fontSize = 9.sp, color = Color.Gray)
                                    Text(slide.title.ifBlank { "Slide ${i + 1}" }, fontSize = 10.sp, maxLines = 2)
                                    DropdownMenu(expanded = showSlideContextMenu, onDismissRequest = { showSlideContextMenu = false }) {
                                        DropdownMenuItem(text = { Text("Duplikat slide") }, onClick = {
                                            onSlidesChange(slides.toMutableList().apply { add(i + 1, slide.copy(title = slide.title + " (Salinan)")) })
                                            selected = i + 1
                                            showSlideContextMenu = false
                                        })
                                        DropdownMenuItem(text = { Text("Pindahkan ke atas") }, enabled = i > 0, onClick = {
                                            onSlidesChange(slides.toMutableList().apply { add(i - 1, removeAt(i)) })
                                            selected = i - 1
                                            showSlideContextMenu = false
                                        })
                                        DropdownMenuItem(text = { Text("Pindahkan ke bawah") }, enabled = i < slides.lastIndex, onClick = {
                                            onSlidesChange(slides.toMutableList().apply { add(i + 1, removeAt(i)) })
                                            selected = i + 1
                                            showSlideContextMenu = false
                                        })
                                        DropdownMenuItem(text = { Text("Hapus slide") }, enabled = slides.size > 1, onClick = {
                                            onSlidesChange(slides.filterIndexed { index, _ -> index != i })
                                            selected = (i - 1).coerceAtLeast(0)
                                            showSlideContextMenu = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(Modifier.fillMaxWidth().weight(1f), color = Color(0xFFE7E9EC), shape = RoundedCornerShape(7.dp)) {
                    BoxWithConstraints {
                        Surface(Modifier.fillMaxWidth().padding(if (wideWorkspace) 16.dp else 7.dp).aspectRatio(16f / 9f)
                            .align(androidx.compose.ui.Alignment.Center),
                            color = Color(android.graphics.Color.parseColor("#${selectedTheme.background}")), shape = RoundedCornerShape(2.dp), shadowElevation = 2.dp) {
                            Column(Modifier.fillMaxSize().background(Color(android.graphics.Color.parseColor("#${selectedTheme.panel}")))
                                .padding(if (wideWorkspace) 22.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(current.title.ifBlank { "Judul slide" }, fontSize = if (wideWorkspace) 25.sp else 17.sp,
                                    fontWeight = FontWeight.Bold, color = Color(android.graphics.Color.parseColor("#${selectedTheme.title}")))
                                Text(current.body.ifBlank { "Mulai tulis isi presentasi..." }, fontSize = if (wideWorkspace) 15.sp else 11.sp,
                                    color = if (selectedTheme.name == "Dark") Color.White else Color(0xFF424242))
                            }
                        }
                    }
                }
                Surface(color = Color.White, shape = RoundedCornerShape(7.dp), border = BorderStroke(1.dp, Color(0xFFE1E4E8))) {
                    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = current.title, onValueChange = { v -> onSlidesChange(slides.mapIndexed { i, s -> if (i == selected) s.copy(title = v) else s }) },
                            modifier = Modifier.fillMaxWidth().physicalKeyboardAware(), label = { Text("Judul slide — ketuk untuk mengedit") }, singleLine = true)
                        OutlinedTextField(value = current.body, onValueChange = { v -> onSlidesChange(slides.mapIndexed { i, s -> if (i == selected) s.copy(body = v) else s }) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp, max = if (wideWorkspace) 130.dp else 90.dp).physicalKeyboardAware(), label = { Text("Isi slide — ketuk untuk mengedit") })
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedButton(onClick = { selected = (selected - 1).coerceAtLeast(0) }, enabled = selected > 0,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text("‹", fontSize = 15.sp) }
            Text("Slide ${selected + 1} / ${slides.size}", Modifier.weight(1f), fontSize = 11.sp, color = Color(0xFF555555))
            OutlinedButton(onClick = { onSlidesChange(slides.toMutableList().apply { add(selected + 1, current.copy(title = current.title + " (Salinan)")) }); selected++ },
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text("Duplikat", fontSize = 10.sp) }
            OutlinedButton(onClick = { if (slides.size > 1) { onSlidesChange(slides.filterIndexed { i, _ -> i != selected }); selected = (selected - 1).coerceAtLeast(0) } },
                enabled = slides.size > 1, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)) { Text("Hapus", fontSize = 10.sp) }
            Button(onClick = { onSlidesChange(slides + OfficeSlide("Slide ${slides.size + 1}", "")); selected = slides.size },
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp)) { Text("+ Slide", fontSize = 10.sp) }
        }
        Text("Editor presentasi dasar • ekspor PPTX", fontSize = 10.sp, color = Color(0xFF777777))
    }
}
