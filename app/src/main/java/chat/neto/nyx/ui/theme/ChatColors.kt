package chat.neto.nyx.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores propios de la pantalla de chat que no son un rol de Material 3.
 *
 * La burbuja recibida usaba `surfaceContainerHighest` con un borde `outlineVariant` al 50 %.
 * En oscuro eso daba **1,39:1** contra el fondo del chat (`surfaceContainerLow`) y el borde
 * apenas se veía: los mensajes recibidos se fundían con el fondo, más aún sobre un fondo con
 * dibujo ([ChatWallpaper][chat.neto.nyx.ui.ChatWallpaper]). Cambiar ese rol global habría
 * afectado a tarjetas y menús de toda la app, así que el chat tiene sus propios valores:
 *
 * - **Oscuro**: relleno `#46454C` (1,80:1 contra el fondo; el texto encima, 7,3:1) y borde
 *   `#6F6D76` (3,36:1, el 3:1 que pide WCAG para el contorno de un elemento no textual). El
 *   relleno no puede llegar a 3:1 sin volverse un gris claro que rompe el modo oscuro: es el
 *   borde el que da ese contraste.
 * - **Claro**: burbuja blanca (como en cualquier mensajero) con borde `#9E9CA5` (2,46:1) y la
 *   sombra. Un borde de 3:1 ahí ya parece el de un campo de formulario.
 *
 * Vienen de Krypta (verde azulado) por el mismo camino que la paleta de [Color.kt]: se
 * conservan L* y croma en CIELAB LCh y se rota solo el matiz al de los neutros de aquí. Por eso
 * los contrastes salen iguales que allí. Medidos con la luminancia relativa de WCAG 2.x.
 */
@Immutable
data class ChatColors(
    val incomingBubble: Color,
    val onIncomingBubble: Color,
    val incomingBorder: Color,
)

val DarkChatColors = ChatColors(
    incomingBubble = Color(0xFF46454C),
    onIncomingBubble = md_dark_onSurface,
    incomingBorder = Color(0xFF6F6D76),
)

val LightChatColors = ChatColors(
    incomingBubble = Color(0xFFFFFFFF),
    onIncomingBubble = md_light_onSurface,
    incomingBorder = Color(0xFF9E9CA5),
)

/** Con Material You (paleta del fondo de pantalla) los fijos no casan: se derivan del esquema. */
internal fun dynamicChatColors(scheme: ColorScheme) = ChatColors(
    incomingBubble = scheme.surfaceContainerHighest,
    onIncomingBubble = scheme.onSurface,
    incomingBorder = scheme.outline.copy(alpha = 0.6f),
)

val LocalChatColors = staticCompositionLocalOf { DarkChatColors }
