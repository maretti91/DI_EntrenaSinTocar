package es.dam.entrena

import androidx.compose.runtime.Composable

/*
 * EXPECT / ACTUAL (Tema 2, apartado 3.3):
 *   aquí, en commonMain, se DECLARA qué hace la voz (interfaces y funciones "expect", sin código);
 *   cada plataforma lo IMPLEMENTA a su manera con "actual":
 *     shared/src/androidMain/.../Voz.android.kt  → SpeechRecognizer y TextToSpeech de Android
 *     shared/src/jvmMain/.../Voz.jvm.kt          → Vosk y la voz del sistema operativo
 *   El resto de la app solo usa Reconocedor y Hablante: no sabe en qué plataforma está.
 */

/** Los momentos del micrófono, como en el Tema 5. La pantalla los enseña en el Indicador de voz. */
enum class EstadoVoz { PARADO, ESCUCHANDO, PROCESANDO }

/**
 * Convierte voz en texto, igual que el Reconocedor del Tema 5, pero con ESCUCHA CONTINUA:
 * en el Tema 5 se pulsaba un botón para cada frase; aquí, al terminar una frase, vuelve a escuchar solo.
 *   Android    → el reconocedor del móvil (SpeechRecognizer), que se vuelve a lanzar tras cada frase.
 *   Escritorio → Vosk leyendo el micrófono en un bucle (sin Internet).
 */
interface Reconocedor {
    val estado: EstadoVoz
    val error: String?
    /** Escucha sin parar. Cada frase llega con todas sus alternativas, la más probable primero. */
    fun escucharSiempre(alOir: (alternativas: List<String>) -> Unit)
    fun parar()
}

/** Convierte texto en voz: la app contesta hablando (Tema 5, paso 4). */
interface Hablante {
    fun decir(texto: String)
}

@Composable
expect fun rememberReconocedor(): Reconocedor

@Composable
expect fun rememberHablante(): Hablante
