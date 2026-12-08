package com.harmanibike.tataoffice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

/** Compact Office-style tab strip and contextual command ribbon for phones and tablets. */
@Composable
fun OfficeRibbon(
    tabs: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    commands: List<String>
) {
    BoxWithConstraints {
        val wide = maxWidth >= 720.dp
        Column(verticalArrangement = Arrangement.spacedBy(if (wide) 7.dp else 5.dp)) {
            Row(
                modifier = if (wide) Modifier.fillMaxWidth()
                    else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(20.dp)
            ) {
                tabs.forEach { tab ->
                    Column(
                        modifier = Modifier.clickable { onSelect(tab) }.padding(top = 5.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = tab,
                            color = if (selected == tab) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected == tab) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = if (selected == tab) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(3.dp)
                        ) {}
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "PERINTAH",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = if (wide) Modifier.fillMaxWidth()
                            else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = if (wide) Arrangement.spacedBy(7.dp, androidx.compose.ui.Alignment.Start)
                            else Arrangement.spacedBy(7.dp)
                    ) {
                        commands.forEach { command ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = command,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
