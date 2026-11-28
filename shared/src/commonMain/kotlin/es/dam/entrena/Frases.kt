package es.dam.entrena

/**
 * TODO LO QUE LA APP DICE EN VOZ ALTA, en un solo sitio.
 *
 * Requisito 5: «la app no se obedece a sí misma». El micrófono está siempre abierto, así que oye lo que dice
 * la propia app. Si la app dijera «pasamos al SIGUIENTE ejercicio», se oiría y saltaría otro ejercicio.
 * Por eso ninguna frase contiene una palabra de SINONIMOS (ni «para», ni «sigue», ni «siguiente»…).
 * El test laAppNuncaDiceUnaOrden() comprueba TODAS las frases posibles.
 *
 * object = una clase de la que solo hay una (no hace falta crearla con Frases()).
 * const val = texto fijo; fun = frase que cambia según el ejercicio.
 */
object Frases {
    fun enMarcha(serie: Serie) = "En marcha. ${serie.ejercicio.nombre}, ${serie.objetivo} repeticiones"
    const val DE_NUEVO = "De nuevo en marcha"                     // no «seguimos»: es una orden
    const val DESCANSO = "Descanso"                               // no «pausa»: es una orden
    fun ahoraToca(serie: Serie) = "Ahora toca ${serie.ejercicio.nombre.lowercase()}, ${serie.objetivo} repeticiones"   // no «siguiente»
    fun objetivo(proxima: Serie?) =
        if (proxima == null) "Objetivo conseguido. Rutina completa"
        else "Objetivo conseguido. En tres segundos, ${proxima.ejercicio.nombre.lowercase()}"
    const val COMPLETADO = "Entrenamiento completado. Buen trabajo"   // no «terminado»/«fin»
    const val NO_ENTENDIDO = "No te he entendido"
    const val AYUDA = "Mira la pantalla: ahí tienes lo que puedes decir"   // no «ayuda»
    const val FAVORITO = "Rutina añadida a tus preferidas"            // no «favorito»/«guardar»

    /** Todas las frases que puede decir la app con las dos rutinas (para el test). */
    fun todas(): List<String> {
        val series = RUTINAS.flatMap { it.series }
        return listOf(DE_NUEVO, DESCANSO, COMPLETADO, NO_ENTENDIDO, AYUDA, FAVORITO, objetivo(null)) +
            series.map { enMarcha(it) } + series.map { ahoraToca(it) } + series.map { objetivo(it) }
    }
}
