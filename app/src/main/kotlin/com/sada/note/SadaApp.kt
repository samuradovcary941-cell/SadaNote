package com.sada.note

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.staticCompositionLocalOf
import com.sada.note.data.Reminders
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sada.note.data.LocalStore
import com.sada.note.data.Store
import com.sada.note.glass.GlassNavBar
import com.sada.note.glass.GlassNavBarClearance
import com.sada.note.glass.GlassTab
import com.sada.note.glass.backdropSource
import com.sada.note.glass.drawSoftShadow
import com.sada.note.glass.rememberBackdrop
import com.sada.note.i18n.LocalSadaStrings
import com.sada.note.security.LocalLock
import com.sada.note.security.LockController
import com.sada.note.theme.Cinema
import com.sada.note.theme.CinemaTheme
import com.sada.note.theme.cinemaAccent
import com.sada.note.theme.cinemaColors
import com.sada.note.ui.AccountsScreen
import com.sada.note.ui.BackupScreen
import com.sada.note.ui.CinemaIcons
import com.sada.note.ui.EditScreen
import com.sada.note.ui.IntroScreen
import com.sada.note.ui.LockScreen
import com.sada.note.ui.SadaSettingsScreen
import com.sada.note.ui.SettingsTab
import com.sada.note.ui.FunPayScreen
import com.sada.note.ui.GuideLotsScreen
import com.sada.note.ui.LotCopyScreen
import com.sada.note.ui.ChatsScreen
import com.sada.note.ui.ChatScreen
import com.sada.note.ui.BackupPage
import com.sada.note.funpay.FunPayHub
import com.sada.note.funpay.LocalFunPay
import com.sada.note.ui.DictionaryScreen
import com.sada.note.ui.Toaster
import com.sada.note.ui.LocalToaster
import com.sada.note.ui.ToastHost
import com.sada.note.ui.toast
import com.megatransition.core.app.LocalMegaActions
import com.megatransition.core.app.MegaBackHandler
import com.megatransition.core.app.MegaRoot
import com.megatransition.core.app.PlatformHooks
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.settings.SettingsController
import com.megatransition.core.transition.RevealStyle
import com.megatransition.core.ui.bouncyClickable

/**
 * SADA NOTE on the Cinema design: liquid-glass tab bar, glass back buttons and the Lens
 * transition for every theme, color and language change.
 */
@Composable
fun SadaApp(
    controller: SettingsController,
    store: Store,
    systemLanguageTag: String,
    hooks: PlatformHooks = PlatformHooks(),
    showIntro: Boolean = true,
) {
    MegaRoot(
        controller = controller,
        systemLanguageTag = systemLanguageTag,
        signatureStyle = RevealStyle.Lens,
        languageStyle = RevealStyle.Lens,
        accentColor = { index, dark -> cinemaColors(dark, cinemaAccent(index)).accent },
        hooks = hooks,
    ) { dark ->
        // Lens is the only transition: clear any other style saved by an earlier version.
        LaunchedEffect(Unit) {
            if (controller.settings.revealStyle != null) controller.update { it.copy(revealStyle = null) }
        }
        CinemaTheme(dark = dark, accentIndex = controller.settings.accentIndex) {
            // Asks for the PIN / fingerprint only when the app starts from scratch (swiped away from
            // recent apps, phone restarted). Going to the background and back does not lock it.
            val lock = remember(store) { LockController(store) }
            LaunchedEffect(lock) { lock.lock(autoBio = true) }
            val toaster = remember { Toaster() }
            val context = LocalContext.current
            val funPay = remember { FunPayHub.get(context) }
            // Background work that was on keeps running after an app update.
            LaunchedEffect(funPay) { funPay.resume() }
            CompositionLocalProvider(LocalStore provides store, LocalLock provides lock, LocalToaster provides toaster, LocalFunPay provides funPay) {
                val sync = rememberReminderSync(store, lock)
                CompositionLocalProvider(LocalSyncReminders provides sync) {
                    SadaNavigation(showIntro)
                }
            }
        }
    }
}

/**
 * Rebuilds the "time to list" reminders. With ask = true (after saving an account) it also asks
 * for the notification permission on Android 13+ when there is something to remind about.
 */
val LocalSyncReminders = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
private fun rememberReminderSync(store: Store, lock: LockController): (Boolean) -> Unit {
    val context = LocalContext.current
    val s = LocalSadaStrings.current
    val texts = Reminders.Texts(s.ntTitle, s.ntBody, s.acc)
    val textsNow by rememberUpdatedState(texts)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        lock.external = false
        if (granted) Reminders.sync(context, store, textsNow)
    }
    // Keep alarm texts in the current language.
    LaunchedEffect(texts) { Reminders.sync(context, store, texts) }
    return remember(store) {
        { ask ->
            Reminders.sync(context, store, textsNow)
            if (ask && !Reminders.canNotify(context) && Reminders.pending(store).isNotEmpty() && Build.VERSION.SDK_INT >= 33) {
                lock.external = true
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/** Pages pushed over the tabs, encoded as strings so the back stack survives process death. */
private sealed interface Route {
    /** [id] null = new account. */
    data class Edit(val id: String?) : Route
    data object Settings : Route
    data object Dictionary : Route
    data object Backup : Route
    data object Guides : Route
    data class Chat(val id: String, val name: String) : Route

    fun encode(): String = when (this) {
        is Edit -> "edit:" + (id ?: "")
        Settings -> "settings"
        Dictionary -> "dictionary"
        Backup -> "backup"
        Guides -> "guides"
        is Chat -> "chat:" + id + "\u0000" + name
    }

    companion object {
        fun decode(value: String): Route = when {
            value.startsWith("edit:") -> Edit(value.removePrefix("edit:").ifEmpty { null })
            value == "dictionary" -> Dictionary
            value == "backup" -> Backup
            value == "guides" -> Guides
            value.startsWith("chat:") -> value.removePrefix("chat:").split('\u0000', limit = 2).let { Chat(it[0], it.getOrElse(1) { "" }) }
            else -> Settings
        }
    }
}

private val StackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

@Composable
private fun SadaNavigation(showIntro: Boolean) {
    val actions = LocalMegaActions.current
    val lock = LocalLock.current
    val s = LocalSadaStrings.current
    val context = LocalContext.current
    // The intro plays on every launch (not after rotation or returning from the background).
    var introVisible by rememberSaveable { mutableStateOf(showIntro) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val stack = rememberSaveable(saver = StackSaver) { mutableStateListOf() }
    var backProgress by remember { mutableFloatStateOf(0f) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun push(route: Route) {
        val code = route.encode()
        if (stack.lastOrNull() != code) stack.add(code)
    }

    fun pop() {
        backProgress = 0f
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun openFunPay() {
        lock.external = true
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://funpay.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            lock.external = false
            toast(context, s.noBrowser)
        }
    }

    // A tap on a message notification opens that chat (after the intro, on top of the tabs).
    val fpHub = LocalFunPay.current
    val chatTarget by ChatOpen.pending.collectAsState()
    LaunchedEffect(chatTarget, introVisible) {
        val target = chatTarget ?: return@LaunchedEffect
        if (introVisible) return@LaunchedEffect
        ChatOpen.pending.value = null
        if (target.profileId.isNotEmpty()) fpHub.switchTo(target.profileId)
        tab = 1
        push(Route.Chat(target.chatId, target.chatName))
    }

    MegaBackHandler(
        enabled = stack.isNotEmpty() && !lock.visible,
        onProgress = { backProgress = it },
        onCancel = { backProgress = 0f },
        onBack = { pop() },
    )
    MegaBackHandler(enabled = stack.isEmpty() && tab != 0 && !lock.visible, onBack = { tab = 0 })

    Box(
        Modifier
            .fillMaxSize()
            .background(Cinema.colors.background),
    ) {
        if (introVisible) {
            IntroScreen(onFinished = { origin -> actions.transition(RevealStyle.Lens, origin) { introVisible = false } })
        } else {
            MainTabs(
                tab = tab,
                onTab = { tab = it },
                onPush = ::push,
                onFunPay = ::openFunPay,
            )
        }

        AnimatedContent(
            targetState = stack.size to stack.lastOrNull(),
            transitionSpec = {
                val forward = targetState.first > initialState.first
                val dir = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
                if (forward) {
                    (slideInHorizontally(tween(420, easing = EaseOutCubic)) { dir * it / 3 } + fadeIn(tween(300)))
                        .togetherWith(fadeOut(tween(260)) + scaleOut(tween(380), targetScale = 0.96f))
                        .apply { targetContentZIndex = 1f }
                } else {
                    (fadeIn(tween(300)) + scaleIn(tween(380), initialScale = 0.96f))
                        .togetherWith(slideOutHorizontally(tween(360)) { -dir * it / 3 } + fadeOut(tween(300)))
                        .apply { targetContentZIndex = -1f }
                }
            },
            label = "routes",
        ) { (_, code) ->
            if (code == null) return@AnimatedContent
            val pageModifier = Modifier.graphicsLayer {
                val p = backProgress
                val sc = 1f - 0.08f * p
                scaleX = sc
                scaleY = sc
                translationX = (if (rtl) -1f else 1f) * p * 48.dp.toPx()
            }
            Box(pageModifier) {
                when (val route = Route.decode(code)) {
                    is Route.Edit -> EditScreen(route.id, onClose = ::pop)
                    Route.Settings -> SadaSettingsScreen(onBack = ::pop)
                    Route.Dictionary -> DictionaryScreen(onBack = ::pop)
                    Route.Backup -> BackupPage(onBack = ::pop)
                    Route.Guides -> GuideLotsScreen(onBack = ::pop)
                    is Route.Chat -> ChatScreen(route.id, route.name, onBack = ::pop, onOpenAccount = { push(Route.Edit(it)) })
                }
            }
        }

        AnimatedVisibility(
            visible = lock.visible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(260)) + scaleOut(tween(320), targetScale = 1.06f),
        ) {
            LockScreen()
        }
    }
}

@Composable
private fun MainTabs(
    tab: Int,
    onTab: (Int) -> Unit,
    onPush: (Route) -> Unit,
    onFunPay: () -> Unit,
) {
    val c = Cinema.colors
    val s = LocalSadaStrings.current
    val store = LocalStore.current
    val haptics = rememberHaptics()
    val backdrop = rememberBackdrop()
    val holder = rememberSaveableStateHolder()
    val funPay = LocalFunPay.current
    val tabs = listOf(
        GlassTab(CinemaIcons.Gamepad, s.tabAccounts),
        GlassTab(CinemaIcons.Chat, s.fpChats, badge = funPay.unread > 0),
        GlassTab(CinemaIcons.Store, s.tabFunpay),
        GlassTab(CinemaIcons.Copy, s.cpTab),
        GlassTab(CinemaIcons.Settings, s.tabSettings, badge = store.backupOverdue),
    )
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val padding = PaddingValues(top = top + 14.dp, bottom = bottom + GlassNavBarClearance + 70.dp)
    // Lists sit below the status bar themselves (for sticky headers).
    val listPadding = PaddingValues(top = 14.dp, bottom = bottom + GlassNavBarClearance + 70.dp)
    val select by rememberUpdatedState(onTab)

    Box(Modifier.fillMaxSize()) {
        // Everything the glass bar can see through.
        Box(
            Modifier
                .fillMaxSize()
                .backdropSource(backdrop)
                .background(c.background),
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    (fadeIn(tween(260, delayMillis = 40)) + scaleIn(tween(320, easing = EaseOutCubic), initialScale = 0.985f))
                        .togetherWith(fadeOut(tween(160)))
                },
                label = "tabs",
            ) { page ->
                holder.SaveableStateProvider(page) {
                    when (page) {
                        0 -> AccountsScreen(
                            contentPadding = listPadding,
                            onOpen = { onPush(Route.Edit(it)) },
                            onFunPay = onFunPay,
                        )
                        1 -> ChatsScreen(
                            listPadding,
                            onOpenChat = { id, name -> onPush(Route.Chat(id, name)) },
                            onConnect = { onTab(2) },
                        )
                        2 -> FunPayScreen(padding, onOpenSite = onFunPay, onOpenGuides = { onPush(Route.Guides) })
                        3 -> LotCopyScreen(listPadding)
                        else -> SettingsTab(
                            padding,
                            onOpenSettings = { onPush(Route.Settings) },
                            onOpenDictionary = { onPush(Route.Dictionary) },
                            onOpenBackup = { onPush(Route.Backup) },
                        )
                    }
                }
            }
        }

        // Add button floating above the solid navigation bar on the accounts tab.
        AnimatedVisibility(
            visible = tab == 0,
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 420f)) + fadeIn(),
            exit = scaleOut(tween(160)) + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = GlassNavBarClearance - 6.dp),
        ) {
            Box(
                Modifier
                    .size(62.dp)
                    .drawBehind {
                        drawSoftShadow(Rect(0f, 0f, size.width, size.height), size.height / 2f, 12.dp.toPx(), c.shadow * 0.9f, offsetY = 4.dp.toPx())
                    }
                    .bouncyClickable(pressedScale = 0.88f) {
                        haptics.confirm()
                        onPush(Route.Edit(null))
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(CinemaIcons.Plus, s.addAccount, tint = c.onAccent, modifier = Modifier.size(28.dp))
            }
        }

        ToastHost(
            LocalToaster.current,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = GlassNavBarClearance + 72.dp),
        )

        GlassNavBar(
            tabs = tabs,
            selected = tab,
            onSelect = { select(it) },
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
