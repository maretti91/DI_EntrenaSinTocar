package es.dam.entrena

/**
 * LOS DOS EJERCICIOS Y SUS DOS UMBRALES (histéresis, Tema 6 paso 3 y Tema 4 ejemplo 5).
 *
 *   ARRIBA --(ángulo < umbralAbajo)--> ABAJO --(ángulo > umbralArriba)--> ARRIBA y suma 1
 *
 * ¿Por qué dos umbrales y no uno? Si solo hubiera uno (p. ej. 130°), el temblor del modelo
 * (129°, 131°, 129°...) contaría muchas repeticiones falsas. Entre los dos umbrales no cambia nada.
 *
 * CALIBRACIÓN (rúbrica CE d: «dos umbrales calibrados con datos»): los valores se ajustan con tu tabla
 * de medidas. En «Pruebas y medidas» se ve el ángulo y el mínimo de cada repetición. Si los cambias,
 * cámbialos aquí y en la tabla del informe.
 *
 * Medidas en el ordenador (28/11): sentadilla de pie 168–178°; al bajar, el último ángulo que el
 * modelo llega a ver es unos 113° (más abajo pierde las rodillas y no da medida).
 * Regla: abajo = mínimo visto + ~10° → 125°; arriba = de pie − ~15° → 160°.
 */
enum class Ejercicio(val nombre: String, val umbralAbajo: Float, val umbralArriba: Float) {
    /** En la sentadilla las dos rodillas se doblan igual: se usa la MEDIA de las dos. */
    SENTADILLA("Sentadillas", umbralAbajo = 125f, umbralArriba = 160f),

    /** En la zancada se adelanta una pierna (cada vez una): se usa la rodilla MÁS doblada. */
    ZANCADA("Zancadas", umbralAbajo = 110f, umbralArriba = 160f);

    /** La medida del ejercicio en grados, o null si no se ve ninguna pierna entera. */
    fun medida(p: Postura): Float? {
        val izq = anguloRodilla(p, izquierda = true)       // Angulo.kt (Tema 6, paso 2)
        val der = anguloRodilla(p, izquierda = false)
        val vistas = listOfNotNull(izq, der)                // solo las que se ven
        if (vistas.isEmpty()) return null
        return when (this) {
            SENTADILLA -> vistas.average().toFloat()
            ZANCADA -> vistas.min()
        }
    }
}

/**
 * Cuenta repeticiones. Es el ContadorSentadillas del Tema 6, pero sirve para cualquier ejercicio
 * porque los umbrales los saca del Ejercicio que recibe.
 */
class ContadorRepeticiones(private val ejercicio: Ejercicio) {
    var repeticiones = 0
        private set
    /** true = está agachado (ha bajado del umbral de abajo y aún no ha subido). */
    var abajo = false
        private set
    /** Ángulo más bajo de la repetición en curso y de la última terminada (para calibrar los umbrales). */
    private var minimo = 180f
    var minimoUltimaRepeticion: Float? = null
        private set

    /** Recibe el ángulo de cada imagen. Devuelve true cuando se completa una repetición. */
    fun nuevaMedida(grados: Float): Boolean {
        if (!abajo) {
            // Estaba arriba: ¿ha bajado lo suficiente?
            if (grados < ejercicio.umbralAbajo) { abajo = true; minimo = grados }
            return false
        }
        // Estaba abajo: se apunta lo más bajo que llega y se mira si ya ha subido.
        minimo = minOf(minimo, grados)
        if (grados > ejercicio.umbralArriba) {
            abajo = false
            repeticiones++
            minimoUltimaRepeticion = minimo
            return true
        }
        return false
    }
}

/** Un ejercicio con su número de repeticiones objetivo. Ej: Serie(SENTADILLA, 8). */
class Serie(val ejercicio: Ejercicio, val objetivo: Int)

/** Una rutina = un nombre y una lista de series. */
class Rutina(val nombre: String, val descripcion: String, val series: List<Serie>)

/** Las dos rutinas de la tabla del enunciado. */
val RUTINAS = listOf(
    Rutina(
        "Suave", "Para empezar o para días de poca energía",
        listOf(Serie(Ejercicio.SENTADILLA, 8), Serie(Ejercicio.ZANCADA, 8), Serie(Ejercicio.SENTADILLA, 8)),
    ),
    Rutina(
        "Intensa", "Para cuando ya tienes práctica",
        listOf(Serie(Ejercicio.SENTADILLA, 15), Serie(Ejercicio.ZANCADA, 16), Serie(Ejercicio.SENTADILLA, 20)),
    ),
)
