package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

/**
 * VOZ EN EL ORDENADOR («actual» del «expect» de Voz.kt). Es el ReconocedorEscritorio del Tema 5 con dos cambios:
 *   1. ESCUCHA CONTINUA: el bucle ya no termina a los 8 s; sigue hasta que se llama a parar().
 *   2. VARIAS ALTERNATIVAS: Vosk devuelve hasta 3 y se pasan todas.
 * Vosk funciona sin Internet. El modelo de español está en C:\Users\<tú>\.vosk (lo descarga Gradle).
 */

/** Dónde está el modelo de español de Vosk. */
private val CARPETA_MODELO = File(System.getProperty("user.home"), ".vosk/vosk-model-small-es-0.42")

/** El modelo tarda un par de segundos en cargarse: con "by lazy" se carga una sola vez, la primera vez que se usa. */
private val modelo: Model by lazy {
    LibVosk.setLogLevel(LogLevel.WARNINGS)
    Model(CARPETA_MODELO.path)
}

/**
 * Con varias alternativas, Vosk devuelve un JSON así:
 *   {"alternatives" : [{"confidence" : 2.1, "text" : "pausa"}, {"confidence" : 1.3, "text" : "pues a"}]}
 * El Regex busca todos los "text" : "..." y se queda con lo de dentro de las comillas.
 * (En el Tema 5 se hacía igual, pero solo con un texto.)
 */
private fun textosDe(json: String): List<String> =
    Regex("\"text\"\\s*:\\s*\"([^\"]*)\"").findAll(json).map { it.groupValues[1] }.filter { it.isNotBlank() }.toList()

private class ReconocedorEscritorio : Reconocedor {
    override var estado by mutableStateOf(EstadoVoz.PARADO)
    override var error by mutableStateOf<String?>(null)
    /** @Volatile: la cambia la ventana y la lee el hilo del micrófono. false = el hilo se para. */
    @Volatile var seguir = false

    override fun escucharSiempre(alOir: (List<String>) -> Unit) {
        error = null
        if (!CARPETA_MODELO.exists()) {
            error = "Falta el modelo de voz en ${CARPETA_MODELO.path}. Compila desktopApp con Internet una vez."
            return
        }
        seguir = true
        estado = EstadoVoz.ESCUCHANDO
        // El micrófono se lee en OTRO HILO para que la ventana no se congele (igual que en el Tema 5).
        thread(isDaemon = true) {
            try {
                val formato = AudioFormat(16000f, 16, 1, true, false)   // 16 kHz, mono: lo que pide Vosk
                val micro = AudioSystem.getTargetDataLine(formato).apply { open(formato); start() }
                Recognizer(modelo, 16000f).use { rec ->
                    rec.setMaxAlternatives(3)                            // NUEVO: varias alternativas
                    val trozo = ByteArray(4096)
                    while (seguir) {                                     // NUEVO: sin límite de tiempo
                        val n = micro.read(trozo, 0, trozo.size)
                        if (rec.acceptWaveForm(trozo, n)) {              // true = ha detectado un silencio (fin de frase)
                            val frases = textosDe(rec.result)
                            // Volver al hilo de la ventana para avisar a la app.
                            if (frases.isNotEmpty()) SwingUtilities.invokeLater { if (seguir) alOir(frases) }
                        }
                    }
                }
                micro.stop(); micro.close()
            } catch (e: Exception) {
                // Sin micrófono, sin permiso de Windows, o lo está usando otra aplicación.
                SwingUtilities.invokeLater {
                    estado = EstadoVoz.PARADO
                    error = "No puedo usar el micrófono: ${e.message}"
                }
            }
        }
    }

    override fun parar() {
        seguir = false                     // el bucle del hilo termina en la siguiente vuelta
        estado = EstadoVoz.PARADO
    }
}

@Composable
actual fun rememberReconocedor(): Reconocedor {
    val r = remember { ReconocedorEscritorio() }
    DisposableEffect(Unit) { onDispose { r.parar() } }
    return r
}

/** La «boca» de la app: la voz del sistema operativo. Igual que en el Tema 5. */
@Composable
actual fun rememberHablante(): Hablante = remember {
    object : Hablante {
        override fun decir(texto: String) {
            val so = System.getProperty("os.name").lowercase()
            val orden = when {
                // Windows: PowerShell con la voz del sistema.
                so.contains("win") -> listOf(
                    "powershell", "-Command",
                    "Add-Type -AssemblyName System.Speech; " +
                        "(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('${texto.replace("'", "")}')",
                )
                so.contains("mac") -> listOf("say", "-v", "Monica", texto)
                else -> listOf("espeak-ng", "-v", "es", texto)          // Linux: sudo apt install espeak-ng
            }
            runCatching { ProcessBuilder(orden).start() }
        }
    }
}
