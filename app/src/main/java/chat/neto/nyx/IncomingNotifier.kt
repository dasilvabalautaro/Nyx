package chat.neto.nyx

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import chat.neto.nyx.core.model.Contact
import chat.neto.nyx.core.model.Message
import chat.neto.nyx.p2p.CallPhase
import chat.neto.nyx.p2p.CallService
import chat.neto.nyx.p2p.LikeService
import chat.neto.nyx.p2p.CallState
import chat.neto.nyx.p2p.ChatService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dueño único de los **avisos al usuario** (mensajes y llamadas entrantes). Lo instancia
 * [NyxApplication] en `onCreate`, así que existe **siempre que exista el proceso**, venga
 * de donde venga: la Activity, el [NyxForegroundService] o un simple `BroadcastReceiver`
 * ([HeartbeatReceiver], [BootReceiver]).
 *
 * Ese "siempre" es justo el arreglo. Antes el aviso lo posteaba el servicio en primer plano
 * coleccionando `ChatService.incoming`, un `SharedFlow` sin replay: cuando el OEM
 * (Transsion/TECNO y compañía) mataba el proceso y lo revivía **solo la alarma del latido**,
 * el servicio no existía, nadie coleccionaba, y el mensaje se retiraba del buzón, se
 * persistía, se confirmaba al nodo (borrándolo allí) y el aviso **se descartaba en silencio**.
 * Resultado observado: "el mensaje está, pero no sonó nada" — y al abrir la app aparecía sin
 * haber avisado nunca. Lo mismo con las llamadas: `CallService` solo se instanciaba desde el
 * servicio, así que un `invite` que llegaba por el buzón en un proceso revivido por la alarma
 * se perdía sin timbrar. Aquí se inyecta [calls] por eso: para que el consumidor de señales
 * de llamada exista desde el arranque del proceso.
 *
 * Además decide **cuándo callar**: solo si estás mirando *esa misma* conversación. Antes
 * bastaba con tener la app abierta en cualquier pantalla para que no sonara nada, que es otra
 * fuente de "no me avisó".
 */
@Singleton
class IncomingNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chat: ChatService,
    private val calls: CallService,
    // Inyectado, no usado directamente: instanciarlo es lo que registra su procesador de
    // "me gusta" entrantes. Mismo motivo que `calls` — sin alguien que lo cree al arrancar el
    // proceso, un like que llegue en un proceso revivido por el latido se descartaría.
    private val likes: LikeService,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())

    /** Visibilidad de la UI, observada en el hilo PRINCIPAL (leerla desde otro no es fiable). */
    @Volatile
    private var uiVisible = false

    /** Conversación abierta ahora mismo (null = ninguna). La fija/limpia la pantalla de chat. */
    @Volatile
    private var visibleConversationId: String? = null

    private var ringtone: Ringtone? = null
    private var attached = false

    /** Llamado una vez desde [NyxApplication.onCreate]. Idempotente. */
    fun attach() {
        if (attached) return
        attached = true
        NyxNotifications.ensureChannels(context)
        NotificationPrivacy.init(context)
        main.post {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    uiVisible = true
                    // Abrir la app limpia la bandeja y el conteo del icono de una vez. Los no
                    // leídos por contacto NO se tocan: viven en Room y solo los borra entrar
                    // en la conversación, así que la lista sigue mostrando su badge.
                    NyxNotifications.cancelAllMessages(context)
                }

                override fun onStop(owner: LifecycleOwner) {
                    uiVisible = false
                    visibleConversationId = null
                }
            })
        }
        // Gancho directo (no un Flow): se invoca en el sitio tras persistir cada entrante, así
        // que no depende de que haya un suscriptor vivo. Ver ChatService.setIncomingNotifier.
        chat.setIncomingNotifier { contact, message -> onIncoming(contact, message) }
        scope.launch { calls.state.collect { st -> runCatching { onCallState(st) } } }
        // Los matches se observan AQUÍ y no en un ViewModel por el mismo motivo que los
        // mensajes: un like que cierra el match puede llegar con la app cerrada, en un proceso
        // que revivió solo la alarma del latido. Si el aviso dependiera de que la pantalla del
        // tablón esté abierta, el match se perdería en silencio — y a diferencia de un mensaje,
        // aquí no queda ni una fila que ver luego, porque el contacto no existía todavía.
        scope.launch { likes.matches.collect { like -> runCatching { onMatch(like) } } }
    }

    /**
     * Un match nuevo: **se crea el contacto** y se avisa.
     *
     * Crear el contacto es lo que convierte el match en algo usable — hasta aquí sólo había un
     * PeerID en una tabla de likes, sin conversación donde escribir. El nombre sale de
     * [BoardNames], que lo guardó al dar "me interesa"; si no estuviera, cae a un identificador
     * corto antes que dejar el contacto sin nombre.
     *
     * `addContact` es idempotente sobre el PeerID (es la clave primaria), así que un match
     * reentregado no duplica nada. Y si esa persona estuviera bloqueada, `addContact` lanza a
     * propósito: el bloqueo gana sobre el match, no al revés.
     */
    private suspend fun onMatch(like: chat.neto.nyx.core.model.Like) {
        val nombre = BoardNames.nameFor(context, like.peerId)
        val contacto = runCatching { chat.addContact(nombre, like.peerId) }.getOrNull() ?: return
        NyxNotifications.notifyMatch(context, contacto.id, contacto.displayName, NotificationPrivacy.current(context))
    }

    /** La pantalla de chat declara qué conversación se está mirando (null al salir). */
    fun setVisibleConversation(contactId: String?) {
        visibleConversationId = contactId
        if (contactId != null) NyxNotifications.cancel(context, contactId)
    }

    private fun onIncoming(contact: Contact, message: Message) {
        // Solo se calla si tienes ESA conversación delante; con la app abierta en la lista,
        // en ajustes o en otro chat sí avisa (heads-up), como cualquier mensajería.
        if (uiVisible && visibleConversationId == contact.id) return
        val content = NotificationPrivacy.current(context)
        // Si el texto no se va a enseñar, ni se descifra para el aviso.
        val text = if (content != NotificationContent.NAME_AND_MESSAGE) "" else
            runCatching { chat.notificationText(contact, message) }.getOrDefault("Mensaje nuevo")
        runCatching {
            NyxNotifications.notifyMessage(
                context, contact.id, contact.displayName, text, message.timestamp, content,
            )
        }
    }

    /**
     * Timbre + vibración + notificación mientras la llamada entrante suena; se retiran al
     * salir de RINGING. También levanta el servicio en primer plano: si el proceso lo revivió
     * la alarma, el nodo/audio deben estar vivos para poder contestar.
     */
    private fun onCallState(state: CallState) {
        if (state.phase == CallPhase.RINGING) {
            runCatching { NyxForegroundService.start(context) }
            startRinging()
            NyxNotifications.notifyIncomingCall(
                context, state.contact?.displayName ?: "Contacto", NotificationPrivacy.current(context),
            )
        } else {
            stopRinging()
            NyxNotifications.cancelCall(context)
        }
    }

    private fun startRinging() {
        if (ringtone != null) return
        runCatching {
            ringtone = RingtoneManager.getRingtone(
                context,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            )?.apply {
                // Explícito: sin estos atributos el tono puede salir por el stream de música
                // (volumen equivocado, silenciado con el timbre alto).
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                isLooping = true
                runCatching { play() }
            }
        }
        // Vibración en bucle aparte del tono: en silencio/vibración el timbre no suena y la
        // vibración del canal solo daría un pulso al postear la notificación.
        runCatching {
            vibrator()?.vibrate(
                VibrationEffect.createWaveform(VIBRATE_PATTERN, 0),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .build(),
            )
        }
    }

    private fun stopRinging() {
        ringtone?.let { runCatching { it.stop() } }
        ringtone = null
        runCatching { vibrator()?.cancel() }
    }

    /**
     * `VibratorManager` es API 31 y el `minSdk` es 30: en Android 11 la referencia a la clase
     * no resuelve, así que ahí hay que caer al `Vibrator` clásico (obsoleto desde la 31, pero
     * es el único que existe en la 30). Sin este reparto, el móvil más antiguo que soportamos
     * se quedaba **sin vibración de llamada** — y en silencio la vibración es el único aviso.
     */
    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private companion object {
        // espera, vibra, espera, vibra… (se repite desde el índice 0)
        val VIBRATE_PATTERN = longArrayOf(0, 700, 900)
    }
}
