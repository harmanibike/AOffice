package com.harmanibike.tataoffice

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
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

@Composable
fun SlidesStudioScreen(slides: List<OfficeSlide>, onSlidesChange: (List<OfficeSlide>) -> Unit, onExport: (SlideTheme) -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    var ribbonTab by remember { mutableStateOf("Home") }
    var selectedTheme by remember { mutableStateOf(slideThemes.first()) }
    val current = slides.getOrNull(selected) ?: OfficeSlide("Presentasi Baru", "")
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val wideWorkspace = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 840
    Column(Modifier.fillMaxSize().background(Color(0xFFF4F6F8))
        .padding(horizontal = if (wideWorkspace) 28.dp else if (screenWidthDp <= 360) 6.dp else 8.dp,
            vertical = if (wideWorkspace) 18.dp else 5.dp), verticalArrangement = Arrangement.spacedBy(if (wideWorkspace) 10.dp else 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("‹", modifier = Modifier.clickable { onBack() }.padding(horizontal = 5.dp),
                fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
            Text("Slides", modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("PPTX", modifier = Modifier.clickable { onExport(selectedTheme) }
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        OfficeRibbon(
            tabs = listOf("File", "Home", "Insert", "Design", "Transitions", "Slide Show", "Review", "View"),
            selected = ribbonTab,
            onSelect = { ribbonTab = it },
            commands = when (ribbonTab) {
                "File" -> listOf("Presentasi baru", "Buka", "Simpan PPTX")
                "Insert" -> listOf("Slide baru", "Kotak teks", "Gambar", "Bentuk", "Tabel")
                "Design" -> listOf("Tema", "Warna", "Latar belakang", "Ukuran slide 16:9")
                "Transitions" -> listOf("Transisi", "Durasi", "Terapkan ke semua")
                "Slide Show" -> listOf("Mulai dari awal", "Slide aktif", "Presenter view")
                "Review" -> listOf("Periksa teks", "Catatan")
                "View" -> listOf("Normal", "Pengurut slide", "Zoom")
                else -> listOf("Slide baru", "Judul", "Isi", "Duplikat", "Hapus")
            }
        )
        Card(
            Modifier.fillMaxWidth(if (wideWorkspace) 0.92f else 1f),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDADCE0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.fillMaxWidth().background(Color.White).padding(if (wideWorkspace) 20.dp else 12.dp)) {
                Text("Pratinjau slide ${selected + 1}", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Surface(Modifier.fillMaxWidth().aspectRatio(16f / 9f), color = Color(android.graphics.Color.parseColor("#${selectedTheme.background}")), shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.fillMaxSize().background(Color(android.graphics.Color.parseColor("#${selectedTheme.panel}")), RoundedCornerShape(10.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(current.title.ifBlank { "Judul slide" }, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(android.graphics.Color.parseColor("#${selectedTheme.title}")))
                        Text(current.body.ifBlank { "Isi presentasi..." }, fontSize = 15.sp, color = if (selectedTheme.name == "Dark") Color.White else Color.DarkGray)
                    }
                }
            }
        }
        Text("Tema presentasi", fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            slideThemes.forEach { theme ->
                OutlinedButton(onClick = { selectedTheme = theme }, enabled = selectedTheme.name != theme.name) { Text(theme.name) }
            }
        }
        OutlinedTextField(value = current.title, onValueChange = { v -> onSlidesChange(slides.mapIndexed { i, s -> if (i == selected) s.copy(title = v) else s }) }, modifier = Modifier.fillMaxWidth(), label = { Text("Judul slide") }, singleLine = true)
        OutlinedTextField(value = current.body, onValueChange = { v -> onSlidesChange(slides.mapIndexed { i, s -> if (i == selected) s.copy(body = v) else s }) }, modifier = Modifier.weight(1f).fillMaxWidth(), label = { Text("Isi slide (satu baris per poin)") })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { selected = (selected - 1).coerceAtLeast(0) }, enabled = selected > 0) { Text("‹") }
            Text("Slide ${selected + 1} / ${slides.size}", modifier = Modifier.padding(top = 12.dp))
            OutlinedButton(onClick = { selected = (selected + 1).coerceAtMost(slides.lastIndex) }, enabled = selected < slides.lastIndex) { Text("›") }
            OutlinedButton(onClick = {
                if (selected > 0) {
                    val moved = slides.toMutableList()
                    val item = moved.removeAt(selected)
                    moved.add(selected - 1, item)
                    onSlidesChange(moved)
                    selected--
                }
            }, enabled = selected > 0) { Text("↑") }
            OutlinedButton(onClick = {
                if (selected < slides.lastIndex) {
                    val moved = slides.toMutableList()
                    val item = moved.removeAt(selected)
                    moved.add(selected + 1, item)
                    onSlidesChange(moved)
                    selected++
                }
            }, enabled = selected < slides.lastIndex) { Text("↓") }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { if (slides.size > 1) { onSlidesChange(slides.filterIndexed { i, _ -> i != selected }); selected = (selected - 1).coerceAtLeast(0) } }, enabled = slides.size > 1) { Text("Hapus") }
            Button(onClick = { onSlidesChange(slides + OfficeSlide("Slide ${slides.size + 1}", "")); selected = slides.size }) { Text("+ Slide") }
        }
        LazyColumn(Modifier.height(74.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            itemsIndexed(slides) { i, s ->
                Text("${i + 1}. ${s.title}", Modifier.fillMaxWidth().background(if (i == selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp)).clickable { selected = i }.padding(8.dp), fontSize = 12.sp)
            }
        }
        Text("Ekspor menghasilkan PPTX dasar berisi judul dan poin teks. Gambar, animasi, dan tema lanjutan belum didukung.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
