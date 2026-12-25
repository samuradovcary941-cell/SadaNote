package com.sada.note.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sada.note.funpay.FunPayService
import com.sada.note.funpay.SmartAlertKind
import com.sada.note.funpay.SmartAlertSettings
import com.sada.note.funpay.competitorUrl
import com.sada.note.theme.Cinema

@Composable
internal fun SmartAlertsCard(profile: String) {
    if (profile.isBlank()) return
    val ctx = LocalContext.current
    val c = Cinema.colors
    val t = Cinema.type
    val running by FunPayService.running.collectAsState()
    val toggles = remember(profile) {
        mutableStateMapOf<SmartAlertKind, Boolean>().apply {
            SmartAlertKind.entries.forEach { put(it, SmartAlertSettings.enabled(ctx, profile, it)) }
        }
    }
    var threshold by remember(profile) { mutableStateOf(SmartAlertSettings.lowStock(ctx, profile).toString()) }
    var url by remember(profile) { mutableStateOf(SmartAlertSettings.competitor(ctx, profile)) }
    var note by remember(profile) { mutableStateOf("") }
    SurfaceCard {
        Text("Умные уведомления", style = t.title, color = c.text)
        Text("Настройки для выбранного аккаунта", style = t.caption, color = c.textSecondary)
        Spacer(Modifier.height(6.dp))
        SmartAlertKind.entries.forEach { kind ->
            val hint = when (kind) {
                SmartAlertKind.WaitingReply -> "Одно напоминание до вашего ответа"
                SmartAlertKind.Orders -> "Новые оплаченные заказы и возвраты"
                SmartAlertKind.Reviews -> "Новые и изменённые отзывы: все оценки"
                SmartAlertKind.Stock -> "Когда остаток снизился до порога или нуля"
                SmartAlertKind.Prices -> "Изменение своей цены или выбранного конкурента"
                SmartAlertKind.Automation -> "Отправка автоответов и ошибки"
            }
            SwitchRow(null, kind.title, hint, toggles[kind] == true) {
                val enabled = toggles[kind] != true
                toggles[kind] = enabled
                SmartAlertSettings.set(ctx, profile, kind, enabled)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (toggles[SmartAlertKind.WaitingReply] == true) {
            var mins by remember(profile) { mutableStateOf(com.sada.note.funpay.Waiting.minutes(ctx,profile)) }
            Text("Напомнить через", style = t.label, color = c.textSecondary)
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                listOf(5,10,30).forEach { n ->
                    FilterChip("$n мин", mins == n, {
                        mins = n
                        com.sada.note.funpay.Waiting.setMinutes(ctx,profile,n)
                    })
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        SadaField(threshold, { threshold = it.filter(Char::isDigit).take(4); note = "" },
            label = "Порог остатка", keyboardType = KeyboardType.Number)
        Spacer(Modifier.height(8.dp))
        SadaField(url, { url = it.trim(); note = "" }, label = "Ссылка на лот конкурента (необязательно)",
            placeholder = "https://funpay.com/lots/offer?id=…")
        Spacer(Modifier.height(8.dp))
        SoftButton("Сохранить", null, {
            val n = threshold.toIntOrNull()
            val safe = if (url.isBlank()) "" else competitorUrl(url)
            when {
                n == null -> note = "Укажите порог остатка"
                safe == null -> note = "Нужна публичная ссылка на лот FunPay"
                else -> {
                    SmartAlertSettings.setLowStock(ctx, profile, n)
                    SmartAlertSettings.setCompetitor(ctx, profile, safe)
                    note = "Настройки сохранены"
                }
            }
        }, Modifier.fillMaxWidth())
        if (note.isNotBlank()) Text(note, style = t.caption, color = c.textSecondary)
        if (!androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            SoftButton("Разрешить уведомления Android", null, {
                ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }, Modifier.fillMaxWidth())
        }
        if (!running) Text("Включите фоновую работу и разрешите уведомления Android.", style = t.caption, color = c.textSecondary)
    }
}
