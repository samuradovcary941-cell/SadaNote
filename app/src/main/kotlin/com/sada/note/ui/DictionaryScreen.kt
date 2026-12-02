package com.sada.note.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sada.note.data.LocalStore
import com.sada.note.glass.backdropSource
import com.sada.note.glass.rememberBackdrop
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.ui.bouncyClickable
import com.megatransition.core.ui.entrance

/** Russian phrase → English translation pairs; translations can be edited or removed. */
@Composable
fun DictionaryScreen(onBack: () -> Unit) {
    val store = LocalStore.current
    val s = LocalSadaStrings.current
    val core = LocalCoreStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val backdrop = rememberBackdrop()
    // Snapshot of the keys so rows don't jump while typing.
    val keys = remember(store.dict.size) { store.dict.keys.toList() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(c.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 76.dp, bottom = bottom + 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp).entrance(0)) {
                    Text(s.dictBtn, style = t.headline, color = c.text)
                    Text(s.dictHint, style = t.caption, color = c.textSecondary)
                }
            }
            if (keys.isEmpty()) {
                item(key = "empty") { EmptyText(s.dictEmpty, Modifier.fillMaxWidth().padding(32.dp)) }
            }
            items(keys, key = { it }) { ru ->
                var en by remember(ru) { mutableStateOf(store.dict[ru].orEmpty()) }
                Column(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ru, style = t.title.copy(fontSize = t.body.fontSize), color = c.text, modifier = Modifier.weight(1f))
                        Box(
                            Modifier
                                .size(40.dp)
                                .bouncyClickable(pressedScale = 0.85f) { store.removeTranslation(ru) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(CinemaIcons.Trash, s.del, tint = c.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SadaField(
                        en,
                        {
                            en = it
                            store.setTranslation(ru, it)
                        },
                        Modifier.padding(end = 8.dp),
                    )
                }
            }
        }
        GlassBackButton(backdrop, core.back, onBack, Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp))
    }
}
