package es.dam.entrena

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * VOZ EN ANDROID («actual» del «expect» de Voz.kt). Es el ReconocedorAndroid del Tema 5 con dos cambios:
 *   1. ESCUCHA CONTINUA: al terminar cada frase (o si no oye nada) vuelve a escuchar solo → otraVez().
 *   2. VARIAS ALTERNATIVAS: se piden hasta 5 y se pasan todas, para buscar la orden en todas.
 * El permiso de micrófono ya no se pide aquí: lo pide la pantalla Inicio con la Tarjeta de permiso (Tema 4),
 * y App() solo llama a escucharSiempre() si está concedido.
 */
private class ReconocedorAndroid(context: Context) : Reconocedor {
    // Estado de Compose: si cambia, el Indicador de voz se repinta solo.
    override var estado by mutableStateOf(EstadoVoz.PARADO)
    override var error by mutableStateOf<String?>(null)

    /** El reconocedor del sistema. Es null si el móvil no tiene (p. ej. emulador sin Google Play). */
    val sistema: SpeechRecognizer? =
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null

    /** false cuando se sale de la pantalla: así otraVez() deja de relanzar la escucha. */
    private var activo = false

    /** Qué queremos que escuche: habla libre, en español de España, y hasta 5 alternativas (NUEVO). */
    private val peticion = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
    }

    override fun escucharSiempre(alOir: (List<String>) -> Unit) {
        if (sistema == null) {
            error = "Este dispositivo no tiene reconocimiento de voz. En el emulador usa una imagen con Google Play."
            return
        }
        activo = true
        error = null
        // 1. Qué hacer en cada momento de la escucha (igual que en el Tema 5).
        sistema.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { estado = EstadoVoz.ESCUCHANDO }
            override fun onEndOfSpeech() { estado = EstadoVoz.PROCESANDO }
            override fun onResults(results: Bundle?) {
                estado = EstadoVoz.PARADO
                // NUEVO: se entregan TODAS las alternativas, no solo la primera.
                val frases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf()
                if (frases.isNotEmpty()) alOir(frases)
                otraVez()                                    // NUEVO: escucha continua
            }
            override fun onError(codigo: Int) {
                estado = EstadoVoz.PARADO
                when (codigo) {
                    // Sin permiso no tiene sentido insistir.
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { error = "Falta el permiso de micrófono"; activo = false }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> { error = "Sin conexión a Internet"; otraVez() }
                    // No ha oído nada o estaba ocupado: no es un fallo, se vuelve a escuchar.
                    else -> otraVez()
                }
            }
            // Momentos que no usamos, pero que la interfaz obliga a escribir (igual que en el Tema 5).
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        // 2. A escuchar.
        sistema.startListening(peticion)
    }

    /** Vuelve a escuchar, si no se ha parado. Es lo que hace que la escucha sea continua. */
    private fun otraVez() {
        if (!activo) return
        sistema?.cancel()                    // por si se había quedado algo a medias
        sistema?.startListening(peticion)
    }

    override fun parar() {
        activo = false
        sistema?.cancel()
        estado = EstadoVoz.PARADO
    }
}

@Composable
actual fun rememberReconocedor(): Reconocedor {
    val context = LocalContext.current
    val reconocedor = remember { ReconocedorAndroid(context) }
    // Al salir de la app se suelta el micrófono.
    DisposableEffect(Unit) { onDispose { reconocedor.parar(); reconocedor.sistema?.destroy() } }
    return reconocedor
}

/** La «boca» de la app: texto a voz de Android. Igual que en el Tema 5. */
@Composable
actual fun rememberHablante(): Hablante {
    val context = LocalContext.current
    val tts = remember {
        var motor: TextToSpeech? = null
        // Cuando el motor de voz está listo, se le pone el idioma español.
        TextToSpeech(context) { ok ->
            if (ok == TextToSpeech.SUCCESS) motor?.language = Locale.forLanguageTag("es-ES")
        }.also { motor = it }
    }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }
    return remember {
        object : Hablante {
            // QUEUE_FLUSH: si estaba diciendo otra cosa, la corta y dice esta.
            override fun decir(texto: String) { tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "respuesta") }
        }
    }
}
