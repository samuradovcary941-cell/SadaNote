package com.sada.note.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sada.note.funpay.AwayReply
import com.sada.note.funpay.FunPayService
import com.sada.note.funpay.ReviewReplies
import com.sada.note.theme.Cinema

@Composable
internal fun AwayReplyCard(profileId: String) {
    val ctx = LocalContext.current
    val c = Cinema.colors
    val t = Cinema.type
    if (profileId.isBlank()) return
    var enabled by remember(profileId) { mutableStateOf(AwayReply.active(ctx, profileId) != 0L) }
    var text by remember(profileId) { mutableStateOf(AwayReply.message(ctx, profileId)) }
    var status by remember(profileId) { mutableStateOf("") }
    val running by FunPayService.running.collectAsState()
    var reviewOn by remember(profileId) { mutableStateOf(ReviewReplies.enabled(ctx, profileId)) }
    var reviewText by remember(profileId) { mutableStateOf(ReviewReplies.text(ctx, profileId)) }
    SurfaceCard {
        Text("Автоответчик", style = t.title, color = c.text)
        SwitchRow(null, "Меня нет на месте", "Только новым покупателям. Если вы уже писали в чат, автоответ в нём отключается.", enabled) {
            if (enabled) {
                AwayReply.save(ctx, profileId, false, text.ifBlank { AwayReply.DEFAULT })
                enabled = false
                status = "Выключен"
            } else if (text.isNotBlank()) {
                AwayReply.save(ctx, profileId, true, text)
                enabled = true
                status = "Включён"
            }
        }
        SadaField(text, { text = it; status = "" }, label = "Текст ответа", singleLine = false)
        Spacer(Modifier.height(8.dp))
        SoftButton("Сохранить текст", null, {
            if (text.isNotBlank()) {
                AwayReply.save(ctx, profileId, enabled, text)
                status = "Сохранено"
            }
        }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        SwitchRow(null, "Ответы на отзывы 4–5★",
            "Проверяет последние 10 продаж, включая старые без ответа", reviewOn) {
            if (reviewOn || reviewText.isNotBlank()) {
                reviewOn = !reviewOn
                ReviewReplies.save(ctx, profileId, reviewOn, reviewText)
            }
        }
        SadaField(reviewText, { reviewText = it }, label = "Благодарность за отзыв", singleLine = false)
        Spacer(Modifier.height(8.dp))
        SoftButton("Сохранить благодарность", null, {
            if (reviewText.isNotBlank()) {
                ReviewReplies.save(ctx, profileId, reviewOn, reviewText)
                status = "Сохранено"
            }
        }, Modifier.fillMaxWidth())
        if (!running) Text("Для автоответов включите работу в фоне.", style = t.caption, color = c.textSecondary)
        if (status.isNotBlank()) Text(status, style = t.caption, color = c.textSecondary)
    }
}
