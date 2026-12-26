package com.rckwd.srfriset.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rckwd.srfriset.data.ContentPack

@Composable
fun KontenScreen(
    pack: ContentPack,
    onCopy: (label: String, text: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1-Tap Copy All Package
        Button(
            onClick = {
                val allText = buildString {
                    appendLine("=== JUDUL SEO ===")
                    appendLine(pack.titleSeo)
                    appendLine()
                    appendLine("=== DESKRIPSI ANTI-RETUR ===")
                    appendLine(pack.descriptionReady)
                    appendLine()
                    appendLine("=== HASHTAG ===")
                    appendLine(pack.hashtags)
                }.trim()
                onCopy("Paket Posting (Judul + Deskripsi + Hashtag)", allText)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Salin Paket Posting (Judul + Deskripsi + Tag)", fontWeight = FontWeight.Bold)
        }

        CopyBlockCard(
            badge = "JUDUL 1 · SEO UTAMA",
            content = pack.titleSeo,
            onCopy = { onCopy("Judul SEO", pack.titleSeo) }
        )

        CopyBlockCard(
            badge = "JUDUL 2 · ANTI-KOMPLAIN",
            content = pack.titleAntiKomplain,
            onCopy = { onCopy("Judul Anti-Komplain", pack.titleAntiKomplain) }
        )

        CopyBlockCard(
            badge = "JUDUL 3 · PENDEK / TIKTOK",
            content = pack.titlePendek,
            onCopy = { onCopy("Judul Pendek", pack.titlePendek) }
        )

        CopyBlockCard(
            badge = "DESKRIPSI ANTI-RETUR + INSOLE CM",
            content = pack.descriptionReady,
            onCopy = { onCopy("Deskripsi", pack.descriptionReady) }
        )

        CopyBlockCard(
            badge = "PROMPT FOTO STUDIO MUJI (1:1)",
            content = pack.photoPromptMuji,
            onCopy = { onCopy("Prompt Foto", pack.photoPromptMuji) }
        )

        pack.ugcScripts.forEach { (title, script) ->
            CopyBlockCard(
                badge = title.uppercase(),
                content = script,
                onCopy = { onCopy(title, script) }
            )
        }

        CopyBlockCard(
            badge = "HASHTAG SIAP TEMPEL",
            content = pack.hashtags,
            onCopy = { onCopy("Hashtag", pack.hashtags) }
        )

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun CopyBlockCard(
    badge: String,
    content: String,
    onCopy: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Salin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = content,
                    modifier = Modifier.padding(11.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
