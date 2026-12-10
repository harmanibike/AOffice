package com.harmanibike.tataoffice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EpubReaderScreen(book: EpubBook, onBack: () -> Unit) {
    var chapterIndex by remember(book) { mutableIntStateOf(0) }
    val chapter = book.chapters[chapterIndex]
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text(
                "${chapterIndex + 1} / ${book.chapters.size}",
                modifier = Modifier.padding(top = 14.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(book.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(chapter.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    chapter.text,
                    fontSize = 16.sp,
                    lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(
                onClick = { chapterIndex = (chapterIndex - 1).coerceAtLeast(0) },
                enabled = chapterIndex > 0
            ) { Text("Bab sebelumnya") }
            Button(
                onClick = { chapterIndex = (chapterIndex + 1).coerceAtMost(book.chapters.lastIndex) },
                enabled = chapterIndex < book.chapters.lastIndex
            ) { Text("Bab berikutnya") }
        }
        Text(
            "Mode baca EPUB offline. Tata letak kompleks, gambar, audio, dan font khusus belum ditampilkan.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
