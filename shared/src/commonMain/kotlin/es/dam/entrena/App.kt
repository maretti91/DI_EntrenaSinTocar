package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/** Las tres pantallas del enunciado. */
enum class Pantalla { INICIO, ENTRENAMIENTO, RESUMEN }

/**
 * PUNTO DE PARTIDA DE LA APP. Lo llaman MainActivity (móvil) y main.kt (ordenador): mismo código en los dos
 * (requisito 6). Aquí se conectan las TRES modalidades con ControlEntrenamiento:
 *
 *   voz     → Reconocedor (escucha continua)  → control.voz(...)
 *   postura → cámara o maniquí                → control.nuevaPostura(...)   (en PantallaEntrenamiento)
 *   toque   → botones                         → control.orden(..., Origen.TOQUE, ...)
 *
 * Y decide qué pantalla se ve: Inicio, Entrenamiento o Resumen.
 */
@Composable
fun App() = TemaEntrena {
    // Reloj en milisegundos desde que se abrió la app (igual que en el Paso 4/5 del Tema 6).
    val reloj = remember { TimeSource.Monotonic.markNow() }
    fun ahora() = reloj.elapsedNow().inWholeMilliseconds

    // Permisos (Tema 4) y voz (Tema 5). Se crean UNA vez aquí y se pasan a las pantallas.
    val permisoCamara = rememberPermiso(Recurso.CAMARA)
    val permisoMicro = rememberPermiso(Recurso.MICROFONO)
    val reconocedor = rememberReconocedor()   // el «oído» de la app
    val hablante = rememberHablante()         // la «boca» de la app

    // Estado de la app: qué pantalla se ve, qué rutina se ha elegido y el entrenamiento en curso.
    var pantalla by remember { mutableStateOf(Pantalla.INICIO) }
    var rutina by remember { mutableStateOf(RUTINAS.first()) }
    var control by remember { mutableStateOf<ControlEntrenamiento?>(null) }   // null = aún no ha empezado
    var ahoraPantalla by remember { mutableLongStateOf(0L) }                  // para refrescar el Indicador de voz

    // ESCUCHA CONTINUA: el micro se enciende en Entrenamiento y en Resumen (para decir «favorito»),
    // solo si hay permiso. DisposableEffect: cuando cambia "escuchar", se ejecuta onDispose (para el micro)
    // y luego el bloque otra vez (lo vuelve a encender si toca).
    val escuchar = pantalla != Pantalla.INICIO && permisoMicro.estado == EstadoPermiso.CONCEDIDO
    DisposableEffect(escuchar) {
        if (escuchar) reconocedor.escucharSiempre { frases -> control?.voz(frases, ahora()) }
        onDispose { reconocedor.parar() }
    }

    // RELOJ cada 100 ms: suma el tiempo, hace el avance automático de 3 s y refresca el Indicador de voz.
    // LaunchedEffect(control): arranca cuando se crea un entrenamiento nuevo y se para al quitarlo.
    LaunchedEffect(control) {
        val c = control ?: return@LaunchedEffect
        while (true) {
            c.tick(ahora())
            ahoraPantalla = ahora()
            delay(100)
        }
    }

    // Al terminar (por voz, por botón o al acabar la rutina) se pasa al Resumen.
    val fase = control?.fase
    LaunchedEffect(fase) { if (fase == Fase.TERMINADO) pantalla = Pantalla.RESUMEN }

    // Qué variante del Indicador de voz toca ahora (IndicadorVoz.kt).
    val c = control
    val voz = varianteVoz(reconocedor.estado, reconocedor.error, c?.ultimaFrase, ahoraPantalla)

    // NAVEGACIÓN entre las tres pantallas (como en el login de la actividad del RA1).
    if (pantalla == Pantalla.INICIO || c == null) {
        PantallaInicio(
            permisoCamara = permisoCamara,
            permisoMicro = permisoMicro,
            rutina = rutina,
            alElegir = { rutina = it },
            alEntrar = {
                // Se crea el «cerebro» con la rutina elegida. Lo que tenga que decir, lo dice el Hablante.
                control = ControlEntrenamiento(rutina, inicioMs = ahora(), hablar = { hablante.decir(it) })
                pantalla = Pantalla.ENTRENAMIENTO
            },
        )
    } else if (pantalla == Pantalla.ENTRENAMIENTO) {
        PantallaEntrenamiento(c, permisoCamara, voz, ahora = { ahora() })
    } else {
        PantallaResumen(c, voz, ahora = { ahora() }, alVolver = { control = null; pantalla = Pantalla.INICIO })
    }
}
