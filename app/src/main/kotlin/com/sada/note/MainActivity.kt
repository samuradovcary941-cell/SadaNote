package com.sada.note

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.sada.note.data.Store
import com.sada.note.funpay.FunPayService
import kotlinx.coroutines.flow.MutableStateFlow
import com.megatransition.core.platform.AndroidSettingsStore
import com.megatransition.core.platform.megaPlatformHooks
import com.megatransition.core.settings.AppSettings
import com.megatransition.core.settings.SettingsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A chat to open, asked for by a tap on a message notification. */
data class ChatTarget(val profileId: String, val chatId: String, val chatName: String)

object ChatOpen {
    val pending = MutableStateFlow<ChatTarget?>(null)
}

class MainActivity : ComponentActivity() {

    private var loaded by mutableStateOf<Pair<AppSettings, Store>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashReporter.install(this)
        // Keep the system splash up until settings and data are read, so the first frame is final.
        installSplashScreen().setKeepOnScreenCondition { loaded == null }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readChatTarget(intent)

        val settingsStore = AndroidSettingsStore(applicationContext)
        lifecycleScope.launch {
            val settings = settingsStore.load()
            val store = withContext(Dispatchers.IO) { Store.get(applicationContext) }
            loaded = settings to store
        }
        val hooks = megaPlatformHooks()

        setContent {
            val (initial, store) = loaded ?: return@setContent
            val controller = remember { SettingsController(initial, settingsStore, lifecycleScope) }
            // Like the web app, Russian is the default unless the phone speaks Turkmen or Turkish.
            val device = LocalConfiguration.current.locales[0]?.language
            val systemLanguage = if (device in setOf("ru", "tk", "tr")) device!! else "ru"
            SadaApp(
                controller = controller,
                store = store,
                systemLanguageTag = systemLanguage,
                hooks = hooks,
                showIntro = savedInstanceState == null,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readChatTarget(intent)
    }

    private fun readChatTarget(intent: Intent?) {
        val chatId = intent?.getStringExtra(FunPayService.EXTRA_CHAT_ID) ?: return
        ChatOpen.pending.value = ChatTarget(
            profileId = intent.getStringExtra(FunPayService.EXTRA_PROFILE).orEmpty(),
            chatId = chatId,
            chatName = intent.getStringExtra(FunPayService.EXTRA_CHAT_NAME).orEmpty(),
        )
        intent.removeExtra(FunPayService.EXTRA_CHAT_ID)
    }
}
