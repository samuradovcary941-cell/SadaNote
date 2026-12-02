package com.sada.note.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons drawn for this template (24 × 24 grid), tinted with `Icon(..., tint = ...)`. */
object CinemaIcons {
    val Home by lazy {
        filled("home", "M3.6 10.2 L11 3.9 C11.6 3.4 12.4 3.4 13 3.9 L20.4 10.2 C20.8 10.5 21 11 21 11.5 V19.3 C21 20.3 20.2 21 19.3 21 H15 V15.4 C15 14.9 14.6 14.5 14.1 14.5 H9.9 C9.4 14.5 9 14.9 9 15.4 V21 H4.7 C3.8 21 3 20.3 3 19.3 V11.5 C3 11 3.2 10.5 3.6 10.2 Z")
    }
    val Search by lazy { stroke("search", "M10.6 4.2 A6.4 6.4 0 1 1 10.6 17 A6.4 6.4 0 1 1 10.6 4.2 Z", "M15.4 15.4 L20.2 20.2", width = 2.2f) }
    val Download by lazy { stroke("download", "M12 3.8 V15", "M7 10.4 L12 15.4 L17 10.4", "M5 20 H19", width = 2.1f) }
    val Mic by lazy { stroke("mic", "M12 3.2 C13.7 3.2 15 4.5 15 6.2 V11 C15 12.7 13.7 14 12 14 C10.3 14 9 12.7 9 11 V6.2 C9 4.5 10.3 3.2 12 3.2 Z", "M5.6 11 C5.6 14.6 8.5 17.4 12 17.4 C15.5 17.4 18.4 14.6 18.4 11", "M12 17.4 V20.8", width = 1.8f) }
    val Swap by lazy { stroke("swap", "M4.5 8 H18.5", "M15.5 5 L18.5 8 L15.5 11", "M19.5 16 H5.5", "M8.5 13 L5.5 16 L8.5 19", width = 1.8f) }
    val Back by lazy { stroke("back", "M14.8 5 L8 12 L14.8 19", width = 2.3f) }
    val Chevron by lazy { stroke("chevron", "M9.5 5.5 L16 12 L9.5 18.5", width = 2.4f) }
    val Close by lazy { stroke("close", "M6.5 6.5 L17.5 17.5", "M17.5 6.5 L6.5 17.5", width = 2.1f) }
    val Check by lazy { stroke("check", "M5 12.5 L10 17.2 L19.2 7", width = 2.3f) }
    val Plus by lazy { stroke("plus", "M12 5 V19", "M5 12 H19", width = 2.2f) }
    val Play by lazy { filled("play", "M8 5.9 C8 5.1 8.9 4.6 9.6 5 L18.6 10.7 C19.3 11.1 19.3 12.1 18.6 12.5 L9.6 18.2 C8.9 18.6 8 18.1 8 17.3 Z") }
    val Star by lazy { filled("star", "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z") }
    val Share by lazy { stroke("share", "M12 3.5 V14.5", "M7.8 7.5 L12 3.3 L16.2 7.5", "M8 10.5 H6.5 C5.7 10.5 5 11.2 5 12 V19 C5 19.8 5.7 20.5 6.5 20.5 H17.5 C18.3 20.5 19 19.8 19 19 V12 C19 11.2 18.3 10.5 17.5 10.5 H16", width = 1.9f) }
    val Trash by lazy { stroke("trash", "M4.5 7 H19.5", "M9.5 7 V4.8 H14.5 V7", "M6.5 7 L7.4 19.2 C7.5 20.2 8.2 20.8 9.1 20.8 H14.9 C15.8 20.8 16.5 20.2 16.6 19.2 L17.5 7", width = 1.8f) }
    val Settings by lazy {
        filled(
            "settings",
            "M19.43 12.98c.04-.32.07-.64.07-.98 0-.34-.03-.66-.07-.98l2.11-1.65c.19-.15.24-.42.12-.64l-2-3.46c-.09-.16-.26-.25-.44-.25-.06 0-.12.01-.17.03l-2.49 1c-.52-.4-1.08-.73-1.69-.98l-.38-2.65C14.46 2.18 14.25 2 14 2h-4c-.25 0-.46.18-.49.42l-.38 2.65c-.61.25-1.17.59-1.69.98l-2.49-1c-.06-.02-.12-.03-.18-.03-.17 0-.34.09-.43.25l-2 3.46c-.13.22-.07.49.12.64l2.11 1.65c-.04.32-.07.65-.07.98 0 .33.03.66.07.98l-2.11 1.65c-.19.15-.24.42-.12.64l2 3.46c.09.16.26.25.44.25.06 0 .12-.01.17-.03l2.49-1c.52.4 1.08.73 1.69.98l.38 2.65c.03.24.24.42.49.42h4c.25 0 .46-.18.49-.42l.38-2.65c.61-.25 1.17-.59 1.69-.98l2.49 1c.06.02.12.03.18.03.17 0 .34-.09.43-.25l2-3.46c.12-.22.07-.49-.12-.64l-2.11-1.65zm-1.98-1.71c.04.31.05.52.05.73 0 .21-.02.43-.05.73l-.14 1.13.89.7 1.08.84-.7 1.21-1.27-.51-1.04-.42-.9.68c-.43.32-.84.56-1.25.73l-1.06.43-.16 1.13-.2 1.35h-1.4l-.19-1.35-.16-1.13-1.06-.43c-.43-.18-.83-.41-1.23-.71l-.91-.7-1.06.43-1.27.51-.7-1.21 1.08-.84.89-.7-.14-1.13c-.03-.31-.05-.54-.05-.74s.02-.43.05-.73l.14-1.13-.89-.7-1.08-.84.7-1.21 1.27.51 1.04.42.9-.68c.43-.32.84-.56 1.25-.73l1.06-.43.16-1.13.2-1.35h1.39l.19 1.35.16 1.13 1.06.43c.43.18.83.41 1.23.71l.91.7 1.06-.43 1.27-.51.7 1.21-1.07.85-.89.7.14 1.13zM12 8c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4zm0 6c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2z",
        )
    }

    // ---- Sada Note --------------------------------------------------------------------------
    val Gamepad by lazy {
        stroke(
            "gamepad",
            "M7 8 H17 A5 5 0 0 1 17 18 C15.6 18 14.8 17 14 16 H10 C9.2 17 8.4 18 7 18 A5 5 0 0 1 7 8 Z",
            "M8 11 V15", "M6 13 H10", "M15.5 11.6 V11.7", "M17.6 13.8 V13.9",
            width = 1.9f,
        )
    }
    val Phone by lazy { stroke("phone", "M9 2 H15 A2 2 0 0 1 17 4 V20 A2 2 0 0 1 15 22 H9 A2 2 0 0 1 7 20 V4 A2 2 0 0 1 9 2 Z", "M11 18 H13") }
    val Mail by lazy { stroke("mail", "M5 5 H19 A2 2 0 0 1 21 7 V17 A2 2 0 0 1 19 19 H5 A2 2 0 0 1 3 17 V7 A2 2 0 0 1 5 5 Z", "M3 7 L12 13 L21 7") }
    val Social by lazy { stroke("social", "M12 3 A9 9 0 1 1 12 21 A9 9 0 1 1 12 3 Z", "M3 12 H21", "M12 3 C15 6 15 18 12 21", "M12 3 C9 6 9 18 12 21") }
    val Lock by lazy { stroke("lock", "M7 11 H17 A2 2 0 0 1 19 13 V19 A2 2 0 0 1 17 21 H7 A2 2 0 0 1 5 19 V13 A2 2 0 0 1 7 11 Z", "M8 11 V8 A4 4 0 0 1 16 8 V11") }
    val Eye by lazy { stroke("eye", "M2 12 C2 12 6 5 12 5 C18 5 22 12 22 12 C22 12 18 19 12 19 C6 19 2 12 2 12 Z", "M12 9 A3 3 0 1 1 12 15 A3 3 0 1 1 12 9 Z") }
    val EyeOff by lazy { stroke("eyeoff", "M3 3 L21 21", "M10.6 5.1 A9.7 9.7 0 0 1 12 5 C18 5 22 12 22 12 A17 17 0 0 1 18.8 15.9", "M6.6 6.6 C3.7 8.4 2 12 2 12 C2 12 6 19 12 19 C13.6 19 15 18.6 16.3 18") }
    val Copy by lazy { stroke("copy", "M11 9 H18 A2 2 0 0 1 20 11 V18 A2 2 0 0 1 18 20 H11 A2 2 0 0 1 9 18 V11 A2 2 0 0 1 11 9 Z", "M5 15 V6 A2 2 0 0 1 7 4 H16") }
    val Camera by lazy { stroke("camera", "M4 8 H7 L9 5 H15 L17 8 H20 V19 H4 Z", "M12 9.5 A3.5 3.5 0 1 1 12 16.5 A3.5 3.5 0 1 1 12 9.5 Z") }
    val Backspace by lazy { stroke("backspace", "M21 5 H9 L3 12 L9 19 H21 Z", "M13 9 L17 15", "M17 9 L13 15") }
    val External by lazy { stroke("external", "M14 4 H20 V10", "M20 4 L11 13", "M18 14 V19 A1 1 0 0 1 17 20 H5 A1 1 0 0 1 4 19 V7 A1 1 0 0 1 5 6 H10") }
    val Upload by lazy { stroke("upload", "M12 15 V3.8", "M7 8.4 L12 3.4 L17 8.4", "M5 20 H19", width = 2.1f) }
    val Shield by lazy { stroke("shield", "M12 3 L19.5 6 V11.5 C19.5 16 16.3 19.6 12 21 C7.7 19.6 4.5 16 4.5 11.5 V6 Z", "M9 12 L11.2 14.2 L15.2 10", width = 1.9f) }
    val Fingerprint by lazy {
        stroke(
            "fingerprint",
            "M5 9.5 A8 8 0 0 1 19 9.5",
            "M7 5.5 A9 9 0 0 1 17 5.5",
            "M8.5 19.5 C7.5 17.8 7 15.8 7 13.5 A5 5 0 0 1 17 13.5 C17 15.5 17.3 17 18 18.5",
            "M9.8 21 C9.2 19.6 9.6 17 9.6 14 A2.4 2.4 0 0 1 14.4 14 C14.4 16.6 14.9 18.7 15.8 20.4",
            "M12 14 V15 C12 17 12.4 18.8 13.2 20.8",
            width = 1.6f,
        )
    }
    val Pencil by lazy { stroke("pencil", "M4 20 L4.8 16.2 L15.6 5.4 C16.4 4.6 17.6 4.6 18.4 5.4 L18.6 5.6 C19.4 6.4 19.4 7.6 18.6 8.4 L7.8 19.2 Z", "M13.8 7.2 L16.8 10.2") }

    val Chart by lazy { stroke("chart", "M5 20 V12", "M12 20 V5", "M19 20 V11", width = 2.4f) }
    val Calendar by lazy { stroke("calendar", "M6 5 H18 A2 2 0 0 1 20 7 V18 A2 2 0 0 1 18 20 H6 A2 2 0 0 1 4 18 V7 A2 2 0 0 1 6 5 Z", "M4 10 H20", "M8 3 V7", "M16 3 V7") }
    val Send by lazy { stroke("send", "M21 3 L10 14", "M21 3 L14.5 21 L10 14 L3 9.5 Z", width = 1.9f) }
    val Translate by lazy { stroke("translate", "M4 5 H13", "M8.5 3 V5", "M11 5 C10 9 7.5 12 4.5 13.5", "M6.5 8 C7.5 10 9.5 12 12 13", "M12.5 21 L16.5 11 L20.5 21", "M14 17.5 H19") }

    val Bell by lazy { stroke("bell", "M6 16 V11 A6 6 0 0 1 18 11 V16 L19.5 18 H4.5 Z", "M10 21 H14") }
    val Bolt by lazy { stroke("bolt", "M13 3 L5 13.5 H11 L10 21 L18 10.5 H12 Z", width = 1.9f) }
    val Refresh by lazy { stroke("refresh", "M20 12 A8 8 0 1 1 17.7 6.3", "M20 4 V8.5 H15.5") }
    val Store by lazy { stroke("store", "M4 9 L5.5 4 H18.5 L20 9", "M4 9 C4 11 7 11 8 9 C9 11 11 11 12 9 C13 11 15 11 16 9 C17 11 20 11 20 9", "M5.5 11 V20 H18.5 V11", "M10 20 V15 H14 V20") }

    val Chat by lazy { stroke("chat", "M5 5 H19 A2 2 0 0 1 21 7 V15 A2 2 0 0 1 19 17 H10 L6 20.5 V17 H5 A2 2 0 0 1 3 15 V7 A2 2 0 0 1 5 5 Z", "M8 10 H16", "M8 13 H13") }

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )

    private fun filled(name: String, path: String): ImageVector =
        builder(name).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()

    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector {
        val b = builder(name)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
