package com.megatransition.core.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Persists [AppSettings]. Android uses DataStore, tests and previews use [InMemorySettingsStore]. */
interface SettingsStore {
    suspend fun load(): AppSettings
    suspend fun save(settings: AppSettings)
}

class InMemorySettingsStore(private var current: AppSettings = AppSettings()) : SettingsStore {
    override suspend fun load(): AppSettings = current
    override suspend fun save(settings: AppSettings) {
        current = settings
    }
}

/**
 * Single source of truth for settings while the app runs.
 *
 * Updates are applied to Compose state *synchronously* (so a theme transition can snapshot the
 * old frame, flip the state and reveal the new frame in the very next vsync) and written to the
 * [SettingsStore] in the background, in order, without blocking the UI.
 */
@Stable
class SettingsController(
    initial: AppSettings,
    private val store: SettingsStore,
    scope: CoroutineScope,
) {
    var settings: AppSettings by mutableStateOf(initial)
        private set

    private val pending = MutableStateFlow(initial)

    init {
        scope.launch {
            pending.drop(1).collect { runCatching { store.save(it) } }
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(settings)
        if (next == settings) return
        settings = next
        pending.value = next
    }
}
