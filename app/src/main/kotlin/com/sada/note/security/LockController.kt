package com.sada.note.security

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sada.note.data.PinConfig
import com.sada.note.data.Store

/** What the PIN pad is doing. */
enum class LockMode {
    Unlock,
    Set,
    Repeat,
    /** Unlock with the phone's screen lock (fingerprint, PIN or pattern). */
    Device,
}

/** Which text the pad shows as its title. */
enum class LockTitle { Enter, Make, Repeat, Mismatch }

/**
 * State of the PIN screen. Mirrors the web app: the app locks whenever it goes to the
 * background, except while we ourselves opened another app (photo picker, share sheet, browser).
 */
@Stable
class LockController(private val store: Store) {
    var mode: LockMode? by mutableStateOf(null)
        private set
    var title: LockTitle by mutableStateOf(LockTitle.Enter)
        private set
    var entered: Int by mutableIntStateOf(0)
        private set
    var wrong: Boolean by mutableStateOf(false)
        private set

    /** Bumped to ask the lock screen to show the fingerprint prompt. */
    var bioRequests: Int by mutableIntStateOf(0)
        private set

    /** Last request the lock screen already answered. */
    var bioHandled: Int = 0

    /** Shake animation trigger for a wrong PIN. */
    var shakes: Int by mutableIntStateOf(0)
        private set

    /** True while an activity we launched is in front, so leaving the app does not lock it. */
    var external: Boolean = false

    private var buffer = ""
    private var first = ""

    val visible: Boolean get() = mode != null

    fun lock(autoBio: Boolean) {
        if (!store.locked) return
        reset(if (store.deviceLock) LockMode.Device else LockMode.Unlock, LockTitle.Enter)
        if (autoBio) requestBio()
    }

    fun startSetPin() = reset(LockMode.Set, LockTitle.Make)

    fun cancel() {
        if (mode != LockMode.Unlock && mode != LockMode.Device) mode = null
    }

    fun requestBio() {
        if (mode == LockMode.Unlock && store.pin?.bio == true || mode == LockMode.Device) bioRequests++
    }

    fun unlocked() {
        mode = null
        buffer = ""
    }

    fun backspace() {
        buffer = buffer.dropLast(1)
        entered = buffer.length
    }

    /** Returns true when a new PIN was just saved (the caller shows a confirmation). */
    fun digit(d: Char): Boolean {
        if (buffer.length >= 4) return false
        buffer += d
        entered = buffer.length
        wrong = false
        if (buffer.length < 4) return false
        val pin = buffer
        buffer = ""
        entered = 0
        when (mode) {
            LockMode.Unlock -> {
                if (store.pin?.matches(pin) == true) {
                    mode = null
                } else {
                    wrong = true
                    shakes++
                }
            }
            LockMode.Set -> {
                first = pin
                mode = LockMode.Repeat
                title = LockTitle.Repeat
            }
            LockMode.Repeat -> {
                if (pin == first) {
                    store.changePin(PinConfig.create(pin, bio = store.pin?.bio == true))
                    first = ""
                    mode = null
                    return true
                }
                first = ""
                mode = LockMode.Set
                title = LockTitle.Mismatch
                shakes++
            }
            LockMode.Device, null -> Unit
        }
        return false
    }

    private fun reset(m: LockMode, t: LockTitle) {
        mode = m
        title = t
        buffer = ""
        first = ""
        entered = 0
        wrong = false
    }
}

val LocalLock = androidx.compose.runtime.staticCompositionLocalOf<LockController> { error("LockController not provided") }
