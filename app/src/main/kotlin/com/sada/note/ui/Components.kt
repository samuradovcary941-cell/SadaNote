package com.sada.note.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sada.note.data.Account
import com.sada.note.data.Images
import com.sada.note.data.Status
import com.sada.note.glass.Backdrop
import com.sada.note.glass.GlassButton
import com.sada.note.theme.Cinema
import com.megatransition.core.app.rememberHaptics
import com.megatransition.core.i18n.LocalAppLanguage
import com.megatransition.core.ui.bouncyClickable

fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@Composable
fun statusColor(status: Status): Color {
    val c = Cinema.colors
    return when (status) {
        Status.Wait -> c.wait
        Status.Listed -> c.listed
        Status.Sold -> c.sold
    }
}

/** Rounded surface card used for every grouped block. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(13.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Cinema.colors.surface)
            .border(1.dp, Cinema.colors.divider, RoundedCornerShape(18.dp))
            .padding(padding),
        content = content,
    )
}

/** Small uppercase heading above a card. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        LocalAppLanguage.current.upper(text),
        style = Cinema.type.overline,
        color = Cinema.colors.textSecondary,
        modifier = modifier.padding(start = 4.dp),
    )
}

/** Filter chip; an icon-only chip when [label] is null. */
@Composable
fun FilterChip(label: String?, selected: Boolean, onClick: () -> Unit, icon: ImageVector? = null, dot: Color? = null) {
    val c = Cinema.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .bouncyClickable(pressedScale = 0.92f, onClick = onClick)
            .clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.14f) else c.surface)
            .border(1.dp, if (selected) c.accent else c.divider, shape)
            .padding(horizontal = if (label == null) 10.dp else 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(8.dp).background(dot, CircleShape))
            Spacer(Modifier.width(7.dp))
        }
        if (icon != null) Icon(icon, null, tint = if (selected) c.accent else c.text, modifier = Modifier.size(18.dp))
        if (label != null) {
            Text(label, style = Cinema.type.label.copy(fontSize = 13.sp), color = if (selected) c.accent else c.text, maxLines = 1)
        }
    }
}

/** Primary filled button. */
@Composable
fun AccentButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    Row(
        modifier
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(c.accent)
            .heightIn(min=44.dp).padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.onAccent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Cinema.type.button, color = c.onAccent, maxLines = 2, textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Secondary button on a soft surface; [tint] colors text and icon (e.g. red for delete). */
@Composable
fun SoftButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Cinema.colors.text,
    background: Color = Cinema.colors.surfaceHigh,
) {
    Row(
        modifier
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(1.dp, Cinema.colors.divider, RoundedCornerShape(14.dp))
            .heightIn(min=44.dp).padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = Cinema.type.button, color = tint, maxLines = 2, textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Round icon button on a soft surface. */
@Composable
fun IconCircle(icon: ImageVector, description: String?, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp, tint: Color = Cinema.colors.text) {
    val haptics = rememberHaptics()
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Cinema.colors.surfaceHigh)
            .bouncyClickable(pressedScale = 0.85f) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** Labelled text field in the Cinema style. */
@Composable
fun SadaField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    error: Boolean = false,
    singleLine: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    /** When set, the keyboard shows "Done" and runs this. */
    onDone: (() -> Unit)? = null,
) {
    val c = Cinema.colors
    val t = Cinema.type
    var focused by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(modifier) {
        if (label != null) {
            Text(label, style = t.label, color = if(focused)c.accent else c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(14.dp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = t.body.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    autoCorrectEnabled = keyboardType == KeyboardType.Text,
                    imeAction = if (onDone != null) androidx.compose.ui.text.input.ImeAction.Done else androidx.compose.ui.text.input.ImeAction.Default,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = onDone?.let { f -> { f() } }),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .clip(shape)
                    .background(c.surfaceHigh)
                    .onFocusChanged { focused=it.isFocused }
                    .border(if(focused)1.5.dp else 1.dp, when { error->c.danger;focused->c.accent;else->c.divider }, shape),
                decorationBox = { inner ->
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(placeholder, style = t.body, color = c.textTertiary, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/** Round liquid-glass back button, mirrored for RTL. */
@Composable
fun GlassBackButton(backdrop: Backdrop, label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    GlassButton(backdrop, onClick = onBack, modifier = modifier.size(46.dp), contentDescription = label) {
        Icon(
            CinemaIcons.Back,
            null,
            tint = c.onGlass,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { scaleX = if (rtl) -1f else 1f },
        )
    }
}

/** Round liquid-glass icon button. */
@Composable
fun GlassIconButton(backdrop: Backdrop, icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Cinema.colors.onGlass) {
    GlassButton(backdrop, onClick = onClick, modifier = modifier.size(46.dp), contentDescription = label) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Hue derived from the id. Ids are timestamps, so the hash is mixed to spread neighbours apart. */
fun accountHue(id: String): Float {
    var h = 0x811C9DC5.toInt()
    for (ch in id) h = (h xor ch.code) * 0x01000193
    h = h xor (h ushr 15)
    return Math.floorMod(h, 360).toFloat()
}

/** The account's photo, or a colored gradient generated from its id. */
@Composable
fun AccountArt(account: Account, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    val image by Images.rememberImage(account.img)
    val hue = accountHue(account.id)
    Box(
        modifier.drawBehind {
            if (image == null) {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.hsl(hue, 0.40f, 0.42f), Color.hsl((hue + 40f) % 360f, 0.45f, 0.26f)),
                        start = Offset(size.width * 0.33f, 0f),
                        end = Offset(size.width * 0.67f, size.height),
                    ),
                )
            }
        },
    ) {
        image?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        content()
    }
}

/** A Cinema-styled dialog card. */
@Composable
fun SadaDialog(
    title: String,
    onDismiss: () -> Unit,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable () -> Unit,
) {
    val c = Cinema.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface)
                .padding(22.dp),
        ) {
            Text(title, style = Cinema.type.section, color = c.text)
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = Cinema.type.body, color = c.textSecondary, modifier=Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()))
            }
            content()
            Spacer(Modifier.height(20.dp))
            buttons()
        }
    }
}

/** Yes / Cancel question. */
@Composable
fun ConfirmDialog(
    title: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    message: String? = null,
) {
    val c = Cinema.colors
    SadaDialog(title = title, message = message, onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(cancel, null, onDismiss, Modifier.weight(1f))
            if (danger) {
                SoftButton(confirm, null, onConfirm, Modifier.weight(1f), tint = c.danger, background = c.danger.copy(alpha = 0.14f))
            } else {
                AccentButton(confirm, null, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

/** Centered empty-state text. */
@Composable
fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Cinema.type.body, color = Cinema.colors.textSecondary, textAlign = TextAlign.Center, modifier = modifier)
}

// ---- Shared pieces used by several screens ------------------------------------------------

fun copyToClipboard(context: Context, text: String, secret: Boolean = false) {
    val clip = android.content.ClipData.newPlainText("Sada Note", text)
    if (secret) {
        clip.description.extras = android.os.PersistableBundle().apply {
            putBoolean(
                if (android.os.Build.VERSION.SDK_INT >= 33) android.content.ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE",
                true,
            )
        }
    }
    context.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(clip)
}

/** Copies [text]; the button briefly turns into a green check. */
@Composable
fun CopyButton(text: () -> String, secret: Boolean = false, size: Dp = 50.dp) {
    val s = com.sada.note.i18n.LocalSadaStrings.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var copies by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var done by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(copies) {
        if (copies == 0) return@LaunchedEffect
        done = true
        kotlinx.coroutines.delay(1000)
        done = false
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        IconCircle(CinemaIcons.Copy, s.copy, {
            val value = text()
            if (value.isNotEmpty()) {
                copyToClipboard(context, value, secret)
                copies++
            }
        }, size = size)
        androidx.compose.animation.AnimatedVisibility(
            done,
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.6f),
            exit = androidx.compose.animation.fadeOut(),
        ) {
            Box(
                Modifier
                    .size(size)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Cinema.colors.sold),
                contentAlignment = Alignment.Center,
            ) {
                Icon(CinemaIcons.Check, s.copied, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Small pill action ("List", "Short"...) used on account cards. */
@Composable
fun MiniAction(text: String, icon: ImageVector?, primary: Boolean, onClick: () -> Unit) {
    val c = Cinema.colors
    Row(
        Modifier
            .bouncyClickable(pressedScale = 0.9f, onClick = onClick)
            .clip(RoundedCornerShape(9.dp))
            .background(if (primary) c.accent else c.surfaceHigh)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (primary) c.onAccent else c.textSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = Cinema.type.label.copy(fontSize = 12.sp), color = if (primary) c.onAccent else c.text, maxLines = 1)
    }
}

/** A field that opens a list of [options] ("" shows as "not set"). */
@Composable
fun SelectField(label: String, value: String, options: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    val s = com.sada.note.i18n.LocalSadaStrings.current
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(modifier) {
        Text(label, style = Cinema.type.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .bouncyClickable(pressedScale = 0.98f) { open = true }
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value.ifEmpty { s.notSet }, style = Cinema.type.body, color = if (value.isEmpty()) c.textTertiary else c.text, modifier = Modifier.weight(1f))
            Icon(CinemaIcons.Chevron, null, tint = c.textTertiary, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 90f })
        }
    }
    if (open) {
        SadaDialog(title = label, onDismiss = { open = false }, content = {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                options.forEach { opt ->
                    val on = opt == value
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) c.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable {
                                onSelect(opt)
                                open = false
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(opt.ifEmpty { s.notSet }, style = Cinema.type.body, color = if (on) c.accent else c.text, modifier = Modifier.weight(1f))
                        if (on) Icon(CinemaIcons.Check, null, tint = c.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }) {
            SoftButton(s.cancel, null, { open = false }, Modifier.fillMaxWidth())
        }
    }
}

/** Date stored as yyyy-MM-dd, shown as dd.MM.yyyy, picked with the system calendar. */
@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(modifier) {
        Text(label, style = Cinema.type.label, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp), maxLines = 1)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .bouncyClickable(pressedScale = 0.98f) {
                    val d = com.sada.note.data.parseDay(value) ?: java.time.LocalDate.now()
                    android.app.DatePickerDialog(
                        context,
                        if (c.isDark) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert,
                        { _, y, m, day -> onChange(java.time.LocalDate.of(y, m + 1, day).toString()) },
                        d.year,
                        d.monthValue - 1,
                        d.dayOfMonth,
                    ).show()
                }
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(com.sada.note.data.showDay(value).ifEmpty { "—" }, style = Cinema.type.body, color = c.text, modifier = Modifier.weight(1f))
            Icon(CinemaIcons.Calendar, null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

/** Row with an icon, a title, a hint and an animated switch. */
@Composable
fun SwitchRow(icon: ImageVector?, title: String, hint: String?, checked: Boolean, onToggle: () -> Unit) {
    val c = Cinema.colors
    val knob by androidx.compose.animation.core.animateFloatAsState(
        if (checked) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "knob",
    )
    val track by androidx.compose.animation.animateColorAsState(if (checked) c.accent else c.surfaceHigh, label = "track")
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.97f, onClick = onToggle)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = c.text, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Cinema.type.title.copy(fontSize = Cinema.type.body.fontSize), color = c.text)
            if (hint != null) Text(hint, style = Cinema.type.caption, color = c.textSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(CircleShape)
                .background(if (checked) track else c.textTertiary.copy(alpha = 0.3f))
                .padding(3.dp),
        ) {
            Box(
                Modifier
                    .offset(x = 20.dp * knob)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/** Text preview of a description with a copy button and an optional counter. */
@Composable
fun PreviewBox(text: String, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    Row(modifier, verticalAlignment = Alignment.Top) {
        Text(
            text,
            style = Cinema.type.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = c.text,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(c.background)
                .border(1.dp, c.textTertiary.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                .padding(12.dp),
        )
        Spacer(Modifier.width(8.dp))
        CopyButton({ text })
    }
}

/** "Status changed · Undo" message above the tab bar. */
@androidx.compose.runtime.Stable
class Toaster {
    var message by androidx.compose.runtime.mutableStateOf<Pair<String, (() -> Unit)?>?>(null)
        private set
    var serial by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    fun show(text: String, undo: (() -> Unit)? = null) {
        message = text to undo
        serial++
    }

    fun hide() {
        message = null
    }
}

val LocalToaster = androidx.compose.runtime.staticCompositionLocalOf { Toaster() }

@Composable
fun ToastHost(toaster: Toaster, modifier: Modifier = Modifier) {
    val c = Cinema.colors
    val s = com.sada.note.i18n.LocalSadaStrings.current
    val current = toaster.message
    androidx.compose.runtime.LaunchedEffect(toaster.serial) {
        if (current != null) {
            kotlinx.coroutines.delay(5000)
            toaster.hide()
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = current != null,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut(),
    ) {
        val (text, undo) = current ?: ("" to null)
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (c.isDark) c.surfaceHigh else Color(0xFF142038))
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = Cinema.type.label, color = Color.White, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            if (undo != null) {
                Text(
                    s.undo,
                    style = Cinema.type.button.copy(fontSize = 14.sp),
                    color = c.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            undo()
                            toaster.hide()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
