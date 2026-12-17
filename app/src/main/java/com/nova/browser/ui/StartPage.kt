package com.nova.browser

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutTile(item: Shortcut, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val host = hostOf(item.url)
    val version = Favicons.version
    val icon = remember(host, version) { Favicons.get(host) }
    Column(
        modifier.clip(MaterialTheme.shapes.medium).combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(cs.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            if (icon != null) androidx.compose.foundation.Image(icon.asImageBitmap(), null, Modifier.size(26.dp))
            else Text(item.title.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = cs.primary)
        }
        Spacer(Modifier.height(6.dp))
        Text(item.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun StartPage(
    incognito: Boolean, activeDl: Int, onSearchClick: () -> Unit, onVoice: () -> Unit,
    onOpen: (String) -> Unit, onDownloads: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var removing by remember { mutableStateOf<Shortcut?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Text(if (incognito) L("التصفح الخفي") else "Nova", fontSize = if (incognito) 26.sp else 44.sp, fontWeight = FontWeight.Bold, color = cs.primary)
        Spacer(Modifier.height(28.dp))
        Surface(onClick = onSearchClick, shape = CircleShape, color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Row(Modifier.padding(start = 20.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null, tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(L("ابحث أو اكتب عنوان"), Modifier.weight(1f), color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = onVoice) { Icon(painterResource(R.drawable.ic_mic), L("البحث الصوتي"), tint = cs.primary) }
            }
        }
        if (incognito) {
            Spacer(Modifier.height(24.dp))
            Text(
                L("لا يُحفظ السجل ولا الكوكيز بعد إغلاق التبويبات الخفية. قد يظل نشاطك ظاهراً للمواقع ومزوّد الإنترنت."),
                style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center
            )
        } else {
            Spacer(Modifier.height(28.dp))
            Shortcuts.items.toList().chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { item -> ShortcutTile(item, Modifier.weight(1f), { onOpen(item.url) }, { removing = item }) }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            val recent = Library.history.toList().sortedByDescending { it.time }.distinctBy { it.url }.take(4)
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(L("المواقع الأخيرة"), Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    recent.forEachIndexed { i, h ->
                        ListRow(groupShape(i, recent.size), h.title.ifBlank { hostOf(h.url) }, hostOf(h.url), { onOpen(h.url) }) {
                            IconCircle { Icon(Icons.Default.Refresh, null) }
                        }
                    }
                }
            }
            if (activeDl > 0) {
                Spacer(Modifier.height(16.dp))
                ListRow(groupShape(0, 1), L("التنزيلات"), "" + activeDl + L(" قيد التنزيل"), onDownloads) {
                    IconCircle { Icon(Icons.Default.KeyboardArrowDown, null) }
                }
            }
        }
    }
    removing?.let { item ->
        NovaDialog(
            title = item.title, icon = Icons.Default.Delete, onDismiss = { removing = null },
            confirmText = L("حذف"), onConfirm = { Shortcuts.remove(item); removing = null },
            dismissText = L("إلغاء"), onDismissClick = { removing = null }
        ) { DialogText(L("حذف الاختصار من الصفحة الرئيسية؟")) }
    }
}
