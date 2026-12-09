package com.aminx.familydocs.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.ui.PageImage
import com.aminx.familydocs.ui.findActivity
import com.aminx.familydocs.ui.typeName

@Composable
fun QuickShowScreen(data: AppData, docId: String, onClose: () -> Unit) {
    val doc = data.doc(docId) ?: com.aminx.familydocs.data.Vault.data.value.doc(docId)
    val activity = LocalContext.current.findActivity()
    DisposableEffect(Unit) {
        val w = activity.window
        val old = w.attributes.screenBrightness
        w.attributes = w.attributes.apply { screenBrightness = 1f }
        onDispose { w.attributes = w.attributes.apply { screenBrightness = old } }
    }
    androidx.compose.runtime.LaunchedEffect(doc) { if (doc == null) onClose() }
    if (doc == null) return
    val pager = rememberPagerState { doc.pages.size }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { i ->
            Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                PageImage(doc.pages[i], 2200, Modifier.fillMaxSize())
            }
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.close), tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text(
                    (data.person(doc.personId)?.fullName ?: "") + " · " + typeName(data, doc.type),
                    color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1
                )
                if (doc.number.isNotBlank()) Text(doc.number, color = Color.White.copy(alpha = 0.8f))
            }
            Text("${pager.currentPage + 1}/${doc.pages.size}", color = Color.White, modifier = Modifier.padding(end = 12.dp))
        }
    }
}
