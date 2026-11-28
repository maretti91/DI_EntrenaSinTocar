package es.dam.entrena

// Estado de Compose: cuando una variable "by mutableStateOf" cambia, la pantalla que la usa se repinta sola.
// Es lo mismo que usábamos en los Temas 5 y 6 (frase, lista, repeticiones...).
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.ceil

// ─────────────────────────────────────────────────────────────────────────────
// CONSTANTES (los números del enunciado, con nombre para que se entiendan)
// ─────────────────────────────────────────────────────────────────────────────

/** Requisito 1: la misma acción repetida antes de 1 s se ignora, venga de donde venga (voz, postura o toque). */
const val ENFRIAMIENTO_MS = 1000L

/** Requisito 3: al llegar al objetivo, se pasa al siguiente ejercicio a los 3 segundos. */
const val ESPERA_AVANCE_MS = 3000L

/**
 * Las fases del entrenamiento (una "máquina de estados", como el contador de sentadillas del Tema 6
 * pero con más estados):
 *   PREPARADO  → aún no ha empezado
 *   EN_MARCHA  → contando repeticiones
 *   PAUSA      → parado, no cuenta
 *   AVANZANDO  → objetivo conseguido, esperando 3 s para cambiar de ejercicio
 *   TERMINADO  → se va al Resumen
 */
enum class Fase { PREPARADO, EN_MARCHA, PAUSA, AVANZANDO, TERMINADO }

/**
 * Una orden que la app ha obedecido. Se guarda para enseñarla en el Resumen ("últimas órdenes con su origen").
 * data class = clase que solo guarda datos (Kotlin le crea solo equals, toString...).
 */
data class OrdenRecibida(val accion: Accion, val origen: Origen, val instanteMs: Long, val frase: String = "")

/** Lo último que ha oído la voz. Si [accion] es null, no era una orden ("no te he entendido"). Lo usa el Indicador de voz. */
data class UltimaFrase(val texto: String, val accion: Accion?, val instanteMs: Long)

/**
 * EL CEREBRO DE LA APP (requisito 1 del enunciado).
 *
 * TODAS las órdenes pasan por esta clase, vengan de:
 *   - la VOZ     → función voz()
 *   - la POSTURA → función nuevaPostura() (brazos en cruz)
 *   - un TOQUE   → función orden() con Origen.TOQUE (los botones)
 *
 * Está en commonMain: es el mismo código en el móvil y en el ordenador (requisito 6).
 * No sabe nada de cámaras ni micrófonos, solo recibe datos. Por eso se puede probar con tests sin cámara.
 *
 * @param rutina    la rutina elegida en Inicio (Suave o Intensa)
 * @param inicioMs  cuándo se creó, para guardar las órdenes en tiempo relativo (00:15, 01:02...)
 * @param hablar    cómo dice la app las cosas en voz alta. En la app real es el Hablante del Tema 5.
 *                  En los tests se pasa una función que solo apunta las frases.
 */
class ControlEntrenamiento(
    val rutina: Rutina,
    private val inicioMs: Long = 0L,
    private val hablar: (String) -> Unit = {},
) {
    // ── Lo que enseña la pantalla. "private set" = la pantalla lo puede LEER pero solo esta clase lo CAMBIA.
    var fase by mutableStateOf(Fase.PREPARADO); private set
    /** Qué ejercicio de la rutina toca (0 = el primero). */
    var indice by mutableIntStateOf(0); private set
    /** Repeticiones hechas de cada ejercicio. Ej: [8, 3, 0] = 8 sentadillas, 3 zancadas, 0 sentadillas. */
    var hechas by mutableStateOf(rutina.series.map { 0 }); private set
    /** Tiempo entrenando, sin contar las pausas. */
    var tiempoMs by mutableLongStateOf(0L); private set
    /** Lo último que la app ha anunciado (también lo dice en voz alta). */
    var anuncio by mutableStateOf(""); private set
    /** Si se ve la tarjeta de ayuda. Sin "private set" porque la pantalla la cierra con el botón. */
    var ayudaVisible by mutableStateOf(false)
    var favorito by mutableStateOf(false); private set
    /** Órdenes obedecidas, en orden. Se crea una lista nueva en cada cambio, como la lista de la compra del Tema 5. */
    var historial by mutableStateOf(listOf<OrdenRecibida>()); private set
    var ultimaFrase by mutableStateOf<UltimaFrase?>(null); private set
    /** La última postura que ha visto la cámara (para dibujar el esqueleto). */
    var postura by mutableStateOf<Postura?>(null); private set
    /** De 0 a 1: cuánto llevas de los 2 s de brazos en cruz (la barra de la postura de pausa). */
    var progresoCruz by mutableFloatStateOf(0f); private set
    /** Segundos que faltan para cambiar de ejercicio (solo en AVANZANDO). */
    var segundosParaAvanzar by mutableStateOf<Int?>(null); private set

    // ── Datos para la tabla de medidas del informe (se ven en "Pruebas y medidas").
    var medidaActual by mutableStateOf<Float?>(null); private set
    var minimoUltimaRepeticion by mutableStateOf<Float?>(null); private set
    var imagenesPorSegundo by mutableIntStateOf(0); private set
    var frasesOidas by mutableIntStateOf(0); private set
    var frasesEntendidas by mutableIntStateOf(0); private set
    var ordenesIgnoradas by mutableIntStateOf(0); private set

    // ── Cosas internas que la pantalla no necesita ver (private).
    private var contador = ContadorRepeticiones(rutina.series.first().ejercicio)   // el del ejercicio actual
    private val cruz = PosturaMantenida(2000)                                       // Tema 6: postura mantenida 2 s
    private val ultimaVez = mutableMapOf<Accion, Long>()   // cuándo llegó cada acción por última vez (enfriamiento)
    private var ultimoTick: Long? = null                    // para sumar el tiempo entre un tick y el siguiente
    private var avanceEn: Long? = null                      // cuándo toca cambiar de ejercicio (null = no toca)
    /** Se llegó al objetivo pero el usuario pidió pausa: cuando siga, se avanza. */
    private var objetivoPendiente = false
    private var imagenesEsteSegundo = 0
    private var inicioSegundo = 0L

    /** El ejercicio que toca ahora con su objetivo. "get()" = se calcula cada vez que se pide. */
    val serie: Serie get() = rutina.series[indice]
    /** Si se te ve entero, a medias o nada (variantes del Marcador de encuadre). */
    val encuadreActual: Encuadre get() = encuadre(postura)

    /** Requisito 4: SOLO se cuenta en marcha y viendo a la persona entera. */
    val contando: Boolean get() = fase == Fase.EN_MARCHA && encuadreActual == Encuadre.CORRECTO

    /** El texto grande de la pantalla. Requisito 4: si no cuenta, dice POR QUÉ. */
    val instruccion: String
        get() = when (fase) {
            Fase.PREPARADO -> "Preparado. Di «empezar», brazos en cruz 2 s o pulsa Empezar"
            Fase.PAUSA -> "⏸ En pausa: no cuento. Brazos en cruz 2 s o di «sigue»"
            Fase.AVANZANDO -> "✅ ¡Objetivo! Cambio en ${segundosParaAvanzar ?: 0} s. Di «pausa» para esperar"
            Fase.TERMINADO -> "Entrenamiento terminado"
            Fase.EN_MARCHA -> when (encuadreActual) {
                Encuadre.SIN_PERSONA -> "No cuento: no te veo"
                Encuadre.PARCIAL -> "No cuento: necesito verte de la cabeza a los pies"
                Encuadre.CORRECTO -> if (contador.abajo) "⬇ Bien, ahora sube" else "⬆ Baja"
            }
        }

    // ─────────────────────────────────────────────────────────────────────────
    // ENTRADA 1: TODAS LAS ÓRDENES (voz, postura y toque acaban aquí)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Punto de entrada único de las órdenes. Devuelve true si se ha obedecido.
     *
     * ENFRIAMIENTO (requisito 1): si la MISMA acción llegó hace menos de 1 s, se ignora.
     * Ejemplo: dices «pausa» y a la vez pones los brazos en cruz → solo se hace una pausa.
     * Se mira por acción y NO por origen, por eso da igual de dónde venga.
     */
    fun orden(accion: Accion, origen: Origen, ahoraMs: Long, frase: String = ""): Boolean {
        val anterior = ultimaVez[accion]
        if (anterior != null && ahoraMs - anterior < ENFRIAMIENTO_MS) {
            ordenesIgnoradas++
            return false
        }
        ultimaVez[accion] = ahoraMs
        if (!ejecutar(accion, ahoraMs)) return false          // p. ej. «favorito» antes de terminar: no hace nada
        historial = historial + OrdenRecibida(accion, origen, ahoraMs - inicioMs, frase)   // se apunta con su ORIGEN
        return true
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ENTRADA 2: LA VOZ
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lo que ha oído el reconocedor. Llegan TODAS las alternativas (la más probable primero),
     * porque a veces la primera está mal y la orden está en la segunda (rúbrica CE c).
     */
    fun voz(alternativas: List<String>, ahoraMs: Long) {
        val primera = alternativas.firstOrNull { it.isNotBlank() } ?: return   // no ha oído nada
        frasesOidas++
        val interpretacion = interpretar(alternativas)                          // Ordenes.kt: busca la orden
        ultimaFrase = UltimaFrase(interpretacion?.frase ?: primera, interpretacion?.accion, ahoraMs)
        if (interpretacion == null) {
            anunciar(Frases.NO_ENTENDIDO)                                       // ha oído algo, pero no es una orden
            return
        }
        frasesEntendidas++
        orden(interpretacion.accion, Origen.VOZ, ahoraMs, interpretacion.frase) // al mismo sitio que los botones
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ENTRADA 3: LA CÁMARA (o el maniquí) — cada imagen analizada llega aquí
    // ─────────────────────────────────────────────────────────────────────────

    fun nuevaPostura(p: Postura, ahoraMs: Long) {
        postura = p
        contarImagen(ahoraMs)

        // 1) Brazos en cruz 2 s (Tema 6, paso 4): si está parado → empezar/seguir; si está en marcha → pausa.
        //    cruz.actualizar() solo devuelve true en el instante en que se cumplen los 2 s.
        if (cruz.actualizar(brazosEnCruz(p), ahoraMs)) {
            when (fase) {
                Fase.PREPARADO, Fase.PAUSA -> orden(Accion.EMPEZAR, Origen.POSTURA, ahoraMs)
                Fase.EN_MARCHA, Fase.AVANZANDO -> orden(Accion.PAUSA, Origen.POSTURA, ahoraMs)
                Fase.TERMINADO -> {}
            }
        }
        progresoCruz = cruz.progreso

        // 2) Contar (Tema 6, paso 3), pero SOLO con datos fiables (requisito 4).
        val medida = serie.ejercicio.medida(p)           // ángulo de rodilla según el ejercicio (Ejercicios.kt)
        medidaActual = medida
        if (contando && medida != null && contador.nuevaMedida(medida)) {
            // Ha terminado una repetición: se actualiza la lista de repeticiones (lista nueva, como en el Tema 5).
            hechas = hechas.mapIndexed { i, n -> if (i == indice) contador.repeticiones else n }
            minimoUltimaRepeticion = contador.minimoUltimaRepeticion
            if (hechas[indice] >= serie.objetivo) objetivoConseguido(ahoraMs)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ENTRADA 4: EL RELOJ — App.kt la llama cada 100 ms
    // ─────────────────────────────────────────────────────────────────────────

    /** Suma el tiempo entrenado y hace el avance automático cuando llega el momento. */
    fun tick(ahoraMs: Long) {
        val anterior = ultimoTick
        // El tiempo solo cuenta si se está entrenando (no en pausa).
        if (anterior != null && (fase == Fase.EN_MARCHA || fase == Fase.AVANZANDO)) tiempoMs += ahoraMs - anterior
        ultimoTick = ahoraMs
        val cuando = avanceEn ?: return                   // si no hay avance pendiente, no hay nada más que hacer
        if (ahoraMs >= cuando) pasarAlSiguiente()
        else segundosParaAvanzar = ceil((cuando - ahoraMs) / 1000.0).toInt()   // 3, 2, 1...
    }

    // ─────────────────────────────────────────────────────────────────────────
    // QUÉ HACE CADA ACCIÓN (el mapa de órdenes del enunciado)
    // ─────────────────────────────────────────────────────────────────────────

    /** Devuelve true si la acción tiene sentido en la fase actual y se ha hecho. */
    private fun ejecutar(accion: Accion, ahoraMs: Long): Boolean = when (accion) {
        Accion.EMPEZAR -> when (fase) {
            Fase.PREPARADO -> { fase = Fase.EN_MARCHA; anunciar(Frases.enMarcha(serie)); true }
            Fase.PAUSA -> {
                // Si la pausa se pidió justo después de llegar al objetivo, al seguir se cambia de ejercicio.
                if (objetivoPendiente) programarAvance(ahoraMs)
                else { fase = Fase.EN_MARCHA; anunciar(Frases.DE_NUEVO) }
                true
            }
            else -> false                                   // ya estaba en marcha: no hace nada
        }
        Accion.PAUSA -> when (fase) {
            Fase.EN_MARCHA -> { fase = Fase.PAUSA; anunciar(Frases.DESCANSO); true }
            Fase.AVANZANDO -> {
                // Requisito 3: "salvo que el usuario pida pausa" → se cancela el avance hasta que siga.
                fase = Fase.PAUSA; objetivoPendiente = true; avanceEn = null; segundosParaAvanzar = null
                anunciar(Frases.DESCANSO); true
            }
            else -> false
        }
        Accion.SIGUIENTE -> if (fase == Fase.TERMINADO) false else { pasarAlSiguiente(); true }
        Accion.TERMINAR -> if (fase == Fase.TERMINADO) false else { terminar(); true }
        Accion.AYUDA -> { ayudaVisible = true; anunciar(Frases.AYUDA); true }
        // Favorito solo tiene sentido en el Resumen (cuando ya ha terminado).
        Accion.FAVORITO -> if (fase == Fase.TERMINADO) { favorito = true; anunciar(Frases.FAVORITO); true } else false
    }

    /** Requisito 3: se anuncia en pantalla y en voz alta, y se programa el cambio para dentro de 3 s. */
    private fun objetivoConseguido(ahoraMs: Long) {
        anunciar(Frases.objetivo(rutina.series.getOrNull(indice + 1)))   // getOrNull: null si era el último
        programarAvance(ahoraMs)
    }

    private fun programarAvance(ahoraMs: Long) {
        fase = Fase.AVANZANDO
        objetivoPendiente = false
        avanceEn = ahoraMs + ESPERA_AVANCE_MS              // tick() mirará cuándo llega este momento
        segundosParaAvanzar = (ESPERA_AVANCE_MS / 1000).toInt()
    }

    /** Siguiente ejercicio de la rutina; si era el último, se termina. */
    private fun pasarAlSiguiente() {
        avanceEn = null
        segundosParaAvanzar = null
        objetivoPendiente = false
        if (indice == rutina.series.lastIndex) { terminar(); return }
        indice++
        contador = ContadorRepeticiones(serie.ejercicio)   // contador nuevo, con los umbrales del nuevo ejercicio
        minimoUltimaRepeticion = null
        if (fase == Fase.AVANZANDO) fase = Fase.EN_MARCHA   // avance automático: sigue contando solo
        anunciar(Frases.ahoraToca(serie))
    }

    private fun terminar() {
        fase = Fase.TERMINADO                               // App.kt lo ve y cambia a la pantalla Resumen
        avanceEn = null
        segundosParaAvanzar = null
        anunciar(Frases.COMPLETADO)
    }

    /** Lo enseña en pantalla y lo dice en voz alta. Todas las frases salen de Frases.kt (requisito 5). */
    private fun anunciar(frase: String) {
        anuncio = frase
        hablar(frase)
    }

    /** Cuenta cuántas imágenes llegan cada segundo (dato para la tabla de medidas). */
    private fun contarImagen(ahoraMs: Long) {
        imagenesEsteSegundo++
        if (ahoraMs - inicioSegundo >= 1000) {
            imagenesPorSegundo = imagenesEsteSegundo
            imagenesEsteSegundo = 0
            inicioSegundo = ahoraMs
        }
    }
}
