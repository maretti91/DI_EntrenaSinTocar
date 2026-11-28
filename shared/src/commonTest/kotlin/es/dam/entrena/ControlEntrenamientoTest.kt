package es.dam.entrena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * PRUEBAS AUTOMÁTICAS (la rúbrica del CE d pide «pruebas»). Como en Tema6Test del profesor.
 * Se prueba ControlEntrenamiento con el maniquí (posturaManiqui) y con frases escritas: sin cámara ni micrófono.
 * Cada @Test comprueba un requisito del enunciado; assertEquals(esperado, real) falla si no coinciden.
 * Se ejecutan con el panel Gradle → EntrenaSinTocar → shared → Tasks → verification → jvmTest.
 */
class ControlEntrenamientoTest {

    private val suave = RUTINAS.first { it.nombre == "Suave" }
    private val dicho = mutableListOf<String>()
    private fun nuevo() = ControlEntrenamiento(suave, inicioMs = 0) { dicho += it }

    private fun ControlEntrenamiento.pose(t: Long, rodilla: Float = 175f, brazos: Float = 0f) =
        nuevaPostura(posturaManiqui(rodilla, brazos), t)

    /** Una sentadilla completa con el maniquí: de pie → abajo → de pie. Devuelve el instante final. */
    private fun ControlEntrenamiento.sentadilla(desde: Long): Long {
        pose(desde, 175f); pose(desde + 300, 90f); pose(desde + 600, 175f)
        return desde + 900
    }

    @Test
    fun laMismaAccionEnMenosDeUnSegundoSeIgnoraVengaDeDondeVenga() {
        val c = nuevo()
        assertTrue(c.orden(Accion.AYUDA, Origen.VOZ, 1000))
        assertFalse(c.orden(Accion.AYUDA, Origen.TOQUE, 1500))      // otra modalidad, pero < 1 s
        assertTrue(c.orden(Accion.AYUDA, Origen.TOQUE, 2100))
        assertEquals(1, c.ordenesIgnoradas)
        assertEquals(listOf(Origen.VOZ, Origen.TOQUE), c.historial.map { it.origen })
    }

    @Test
    fun noCuentaAntesDeEmpezarNiEnPausa() {
        val c = nuevo()
        c.sentadilla(0)
        assertEquals(0, c.hechas[0])                                 // preparado: no cuenta
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 1000)
        c.sentadilla(1100)
        assertEquals(1, c.hechas[0])
        c.orden(Accion.PAUSA, Origen.TOQUE, 3000)
        c.sentadilla(3100)
        assertEquals(1, c.hechas[0])                                 // en pausa: no cuenta
    }

    @Test
    fun noCuentaSinEncuadreCorrecto() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        val sinPies = Postura(posturaManiqui(90f, 0f).puntos.filterKeys { it != Parte.TOBILLO_IZQ && it != Parte.TOBILLO_DER })
        assertEquals(Encuadre.PARCIAL, encuadre(sinPies))
        c.nuevaPostura(posturaManiqui(175f, 0f), 100)
        c.nuevaPostura(sinPies, 400)
        assertFalse(c.contando)
        assertTrue(c.instruccion.startsWith("No cuento"))           // la pantalla dice por qué no cuenta
        c.nuevaPostura(posturaManiqui(175f, 0f), 700)
        assertEquals(0, c.hechas[0])
    }

    @Test
    fun brazosEnCruzDosSegundosEmpiezaYDespuesPausa() {
        val c = nuevo()
        var t = 0L
        while (t <= 2100) { c.pose(t, brazos = 90f); t += 100 }
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals(Origen.POSTURA, c.historial.last().origen)
        c.pose(t, brazos = 0f); t += 1500                           // bajar los brazos para poder repetir
        val inicio = t
        while (t <= inicio + 2100) { c.pose(t, brazos = 90f); t += 100 }
        assertEquals(Fase.PAUSA, c.fase)
    }

    @Test
    fun alLlegarAlObjetivoAvanzaSoloALosTresSegundos() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        var t = 100L
        repeat(8) { t = c.sentadilla(t) }
        assertEquals(8, c.hechas[0])
        assertEquals(Fase.AVANZANDO, c.fase)
        val objetivo = t - 300                                       // instante de la última postura
        c.tick(objetivo + 2900)
        assertEquals(0, c.indice)
        c.tick(objetivo + 3000)
        assertEquals(1, c.indice)
        assertEquals(Ejercicio.ZANCADA, c.serie.ejercicio)
        assertEquals(Fase.EN_MARCHA, c.fase)
    }

    @Test
    fun pedirPausaDuranteElAvanceLoCancela() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        var t = 100L
        repeat(8) { t = c.sentadilla(t) }
        c.voz(listOf("pausa"), t + 500)
        c.tick(t + 5000)
        assertEquals(0, c.indice)                                    // no ha avanzado
        assertEquals(Fase.PAUSA, c.fase)
        c.orden(Accion.EMPEZAR, Origen.TOQUE, t + 6000)
        c.tick(t + 9000)
        assertEquals(1, c.indice)
    }

    @Test
    fun terminarLlevaAlFinalYFavoritoSoloFuncionaAlFinal() {
        val c = nuevo()
        assertFalse(c.orden(Accion.FAVORITO, Origen.VOZ, 0))
        c.orden(Accion.TERMINAR, Origen.TOQUE, 1000)
        assertEquals(Fase.TERMINADO, c.fase)
        c.voz(listOf("guárdala como favorita"), 3000)
        assertTrue(c.favorito)
    }

    @Test
    fun laVozBuscaLaOrdenEnTodasLasAlternativas() {
        assertEquals(Accion.PAUSA, interpretar(listOf("pues sa", "pausa"))?.accion)
        assertEquals(Accion.SIGUIENTE, interpretar(listOf("¡Próximo!"))?.accion)
        assertEquals(Accion.EMPEZAR, interpretar(listOf("Continúa"))?.accion)
        assertNull(interpretar(listOf("hola qué tal")))
    }

    @Test
    fun unaFraseQueNoEsOrdenDiceNoTeHeEntendido() {
        val c = nuevo()
        c.voz(listOf("hola qué tal"), 0)
        assertEquals(Frases.NO_ENTENDIDO, dicho.last())
        assertNull(c.ultimaFrase?.accion)
    }

    @Test
    fun laAppNuncaDiceUnaOrden() {
        val conOrden = Frases.todas().filter { contieneOrden(it) }
        assertTrue(conOrden.isEmpty(), "Frases que contienen una orden: $conOrden")
    }

    @Test
    fun zancadasConDosUmbrales() {
        val contador = ContadorRepeticiones(Ejercicio.ZANCADA)
        listOf(170f, 130f, 115f, 105f, 120f, 150f, 165f).forEach { contador.nuevaMedida(it) }
        assertEquals(1, contador.repeticiones)
        assertEquals(105f, contador.minimoUltimaRepeticion)
        // Temblor entre los dos umbrales: no cuenta.
        listOf(150f, 120f, 150f, 120f).forEach { contador.nuevaMedida(it) }
        assertEquals(1, contador.repeticiones)
    }
}
