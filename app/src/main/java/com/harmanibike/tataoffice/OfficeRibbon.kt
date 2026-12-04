package com.harmanibike.tataoffice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Compact Office-style tab strip and contextual command ribbon, designed for phone screens. */
@Composable
fun OfficeRibbon(
    tabs: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    commands: List<String>
) {
    BoxWithConstraints {
        val wide = maxWidth >= 720.dp
        Column(verticalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 6.dp)) {
        Row(
            modifier = if (wide) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(18.dp)
        ) {
            tabs.forEach { tab ->
                Column(
                    modifier = Modifier.clickable { onSelect(tab) }.padding(vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        tab,
                        color = if (selected == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected == tab) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    if (selected == tab) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Spacer(Modifier.fillMaxWidth().height(2.dp))
                        }
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = (if (wide) Modifier.fillMaxWidth() else Modifier.horizontalScroll(rememberScrollState())) .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = if (wide) Arrangement.SpaceEvenly else Arrangement.spacedBy(16.dp)
            ) {
                commands.forEach { command ->
                    Text(command, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
        }
    }
}
