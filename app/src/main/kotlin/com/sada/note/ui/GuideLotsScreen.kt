package com.sada.note.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.LocalCoreStrings
import com.megatransition.core.ui.bouncyClickable
import com.sada.note.funpay.CopyLine
import com.sada.note.funpay.FunPayClient
import com.sada.note.funpay.Guide
import com.sada.note.funpay.GuideCatalog
import com.sada.note.funpay.LocalFunPay
import com.sada.note.funpay.Section
import com.sada.note.funpay.UnauthorizedException
import com.sada.note.funpay.fpText
import com.sada.note.funpay.publishGuides
import com.sada.note.funpay.resolveSection
import com.sada.note.funpay.defaultGuideSection
import com.sada.note.glass.backdropSource
import com.sada.note.glass.rememberBackdrop
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.theme.Cinema
import kotlinx.coroutines.launch

/** Creates one lot per guide of the bundled catalog on the chosen account and section. */
@Composable
fun GuideLotsScreen(onBack: () -> Unit) {
    val fp = LocalFunPay.current
    val s = LocalSadaStrings.current
    val core = LocalCoreStrings.current
    val c = Cinema.colors
    val t = Cinema.type
    val ctx = LocalContext.current
    val backdrop = rememberBackdrop()
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    val guides = remember { GuideCatalog.load(ctx) }
    var accountId by remember { mutableStateOf(fp.mainId.ifEmpty { fp.activeId }) }
    var sections by remember { mutableStateOf<List<Section>?>(null) }
    var node by remember { mutableStateOf<Long?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("0.01") }
    var picked by remember { mutableStateOf(setOf<Int>()) }
    var busy by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf<List<CopyLine>>(emptyList()) }
    var ask by remember { mutableStateOf(false) }

    val shown = remember(query, guides) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) guides else guides.filter { it.title.lowercase().contains(q) || it.n.toString() == q }
    }

    fun loadSections() {
        if (loading || accountId.isEmpty()) return
        loading = true; error = ""; node = null
        scope.launch {
            runCatching { fp.ready(accountId).mySections() }
                .onSuccess { sections = it; node = defaultGuideSection(it)?.nodeId; if (it.isEmpty()) error = s.glNoSections }
                .onFailure { if (it is UnauthorizedException) fp.removeAccount(accountId); error = it.fpText() }
            loading = false
        }
    }

    fun label(sec: Section?) = sec?.let { listOf(it.gameName, it.name).filter { x -> x.isNotBlank() }.joinToString(" · ") }.orEmpty()

    // Every guide goes to the section of its game (tutorial/guide section); the rest use the default section.
    val plan = remember(sections, node, guides) {
        val secs = sections.orEmpty()
        val def = secs.firstOrNull { it.nodeId == node }
        guides.associate { it.n to (resolveSection(it, secs) ?: def) }
    }

    fun run() {
        if (busy) return
        val secs = sections.orEmpty()
        val chosen = guides.filter { it.n in picked }
        val groups = chosen.groupBy { plan[it.n]?.nodeId }
        busy = true
        lines = listOf(CopyLine(s.cpCopying, null))
        scope.launch {
            try {
                val client: FunPayClient = fp.ready(accountId)
                for ((nid, list) in groups) {
                    if (nid == null) {
                        list.forEach { lines = lines + CopyLine("✗ #${it.n}: ${s.glNoTarget}", false) }
                        continue
                    }
                    lines = lines + CopyLine("→ " + label(secs.firstOrNull { it.nodeId == nid }), null)
                    publishGuides(client, nid, list, price.trim().replace(',', '.')) { lines = lines + it }
                }
                haptics.confirm()
                lines = lines + CopyLine(s.cpFinished, true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is UnauthorizedException) fp.removeAccount(accountId)
                lines = lines + CopyLine(e.fpText(), false)
            }
            busy = false
        }
    }

    // Sections load by themselves when the screen opens and when another account is picked.
    LaunchedEffect(accountId) { loadSections() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().backdropSource(backdrop).background(c.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 76.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Column(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 6.dp)) {
                    Text(s.glTitle, style = t.headline, color = c.text)
                    Text(s.glHint, style = t.caption, color = c.textSecondary)
                }
            }
            item(key = "setup") {
                SurfaceCard(Modifier.animateContentSize()) {
                    Text(s.glAccount, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                    fp.accounts.forEach { acc ->
                        val on = acc.id == accountId
                        Row(
                            Modifier.padding(vertical = 3.dp).fillMaxWidth()
                                .bouncyClickable(pressedScale = 0.98f) { if (!busy) { accountId = acc.id; sections = null; node = null } }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (on) c.accent.copy(alpha = 0.14f) else c.surfaceHigh)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PickBox(on)
                            Spacer(Modifier.width(12.dp))
                            Text(acc.name, style = t.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (fp.accounts.size > 1) RoleBadge(fp.isMain(acc.id))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AccentButton(if (loading) s.cpLoading else s.glLoadSections, CinemaIcons.Refresh, ::loadSections, Modifier.fillMaxWidth())
                    if (error.isNotEmpty()) Text(error, style = t.label, color = c.danger, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
                    sections?.takeIf { it.isNotEmpty() }?.let { list ->
                        Spacer(Modifier.height(12.dp))
                        Text(s.glSection, style = t.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        list.forEach { sec ->
                            val on = node == sec.nodeId
                            Row(
                                Modifier.padding(vertical = 3.dp).fillMaxWidth()
                                    .bouncyClickable(pressedScale = 0.98f) { node = sec.nodeId }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (on) c.accent.copy(alpha = 0.14f) else c.surfaceHigh)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PickBox(on, 20)
                                Spacer(Modifier.width(10.dp))
                                Text(listOf(sec.gameName, sec.name).filter { it.isNotBlank() }.joinToString(" · "), style = t.caption, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SadaField(price, { price = it }, Modifier.fillMaxWidth(), label = s.glPrice, keyboardType = KeyboardType.Decimal)
                }
            }
            if (lines.isNotEmpty()) {
                item(key = "result") {
                    SurfaceCard(Modifier.animateContentSize()) {
                        lines.forEach { l ->
                            Text(l.text, style = t.label, modifier = Modifier.padding(vertical = 3.dp),
                                color = when (l.ok) { true -> c.sold; false -> c.danger; null -> c.textSecondary })
                        }
                    }
                }
            }
            item(key = "search") {
                SadaField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = s.glSearch)
            }
            item(key = "bar") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.cpSelectedN.replace("{n}", picked.size.toString()) + " / " + shown.size, style = t.label, color = c.textSecondary,
                        modifier = Modifier.weight(1f).padding(start = 4.dp))
                    SoftButton(s.cpAll, null, { picked = picked + shown.map { it.n } })
                    SoftButton(s.cpNone, null, { picked = emptySet() })
                }
            }
            items(shown, key = { it.n }) { g: Guide ->
                val on = g.n in picked
                Column(
                    Modifier.fillMaxWidth()
                        .bouncyClickable(pressedScale = 0.98f) { if (!busy) picked = if (on) picked - g.n else picked + g.n }
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface)
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PickBox(on)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("#${g.n} " + g.title, style = t.caption, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val target = plan[g.n]
                            Text(
                                "→ " + (if (target != null) label(target) else s.glNoTarget),
                                style = t.label, color = if (target != null) c.textTertiary else c.danger,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        GlassBackButton(backdrop, core.back, onBack, Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp))
        if (picked.isNotEmpty()) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                AccentButton(
                    if (busy) s.cpCopying else s.glCreate + " (${picked.size})",
                    CinemaIcons.Upload,
                    { when { busy -> {}; picked.any { plan[it] == null } -> lines = listOf(CopyLine(s.glPickSection, false)); else -> ask = true } },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (ask) {
        ConfirmDialog(
            title = s.glCreateQ.replace("{n}", picked.size.toString()),
            message = s.glCreateHint,
            confirm = s.glCreate,
            cancel = s.cancel,
            onDismiss = { ask = false },
            onConfirm = { ask = false; run() },
        )
    }
}

