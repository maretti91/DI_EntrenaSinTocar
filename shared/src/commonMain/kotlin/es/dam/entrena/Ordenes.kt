package es.dam.entrena

/**
 * De dónde llega una orden. Se guarda con cada orden para enseñarla en el Resumen
 * («últimas órdenes con su origen»). Cada valor del enum lleva una etiqueta y un icono.
 */
enum class Origen(val etiqueta: String, val icono: String) {
    VOZ("voz", "🎤"),
    POSTURA("postura", "🙆"),
    TOQUE("toque", "👆"),
}

/** Las acciones del mapa de órdenes del enunciado (las filas de la tabla). */
enum class Accion(val etiqueta: String) {
    EMPEZAR("Empezar / seguir"),
    PAUSA("Pausa"),
    SIGUIENTE("Siguiente ejercicio"),
    TERMINAR("Terminar"),
    AYUDA("Ayuda"),
    FAVORITO("Favorito"),
}

/**
 * SINÓNIMOS: las palabras que activan cada acción (la rúbrica del CE c pide sinónimos).
 * Es como PALABRAS_ANADIR / PALABRAS_QUITAR de la lista de la compra del Tema 5.
 * Se escriben sin tildes porque la frase se "normaliza" antes de compararla.
 *
 * Map = diccionario: a cada Accion (clave) le corresponde una lista de palabras (valor).
 * Ninguna frase que dice la app contiene estas palabras (ver Frases.kt y el test): así no se obedece a sí misma.
 */
val SINONIMOS: Map<Accion, List<String>> = mapOf(
    Accion.EMPEZAR to listOf(
        "empezar", "empieza", "empezamos", "comenzar", "comienza", "comenzamos",
        "sigue", "seguir", "seguimos", "continua", "continuar", "continuamos", "reanudar", "reanuda", "adelante",
    ),
    Accion.PAUSA to listOf("pausa", "para", "parar", "paramos", "espera", "esperar", "detente", "alto", "stop"),
    Accion.SIGUIENTE to listOf("siguiente", "proximo", "salta", "saltar", "cambia", "cambiar"),
    Accion.TERMINAR to listOf("terminar", "termina", "terminamos", "acabar", "acaba", "acabamos", "finalizar", "finaliza", "fin"),
    Accion.AYUDA to listOf("ayuda", "ayudame", "comandos"),
    Accion.FAVORITO to listOf("favorito", "favorita", "guardar", "guarda", "guardala"),
)

/**
 * Deja la frase lista para comparar: "¡Próximo!" → "proximo".
 * 1) minúsculas  2) sin tildes  3) sin signos (¡ ! ¿ ? , .)  4) sin espacios de más.
 * Igual que en interpretar() del Tema 5, que quitaba los signos con un Regex.
 */
fun normalizar(frase: String): String {
    val sinTildes = frase.lowercase()
        .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')
    return sinTildes.replace(Regex("[^a-zñ0-9 ]"), " ").replace(Regex(" +"), " ").trim()
}

/** El resultado de interpretar: qué acción es y en qué frase (alternativa) se ha encontrado. */
data class Interpretacion(val accion: Accion, val frase: String)

/**
 * Busca una orden en TODAS las alternativas del reconocedor, empezando por la más probable.
 * (La rúbrica del CE c pide «búsqueda en todas las alternativas».)
 *
 * Ejemplo: el reconocedor devuelve ["pues sa", "pausa"]
 *   - "pues sa" → ninguna palabra es un sinónimo
 *   - "pausa"   → es sinónimo de PAUSA → se devuelve PAUSA
 *
 * Se compara PALABRA A PALABRA: "sigue con zancadas" → "sigue" → EMPEZAR.
 * Devuelve null si ninguna alternativa tiene una orden → la app dice «No te he entendido».
 */
fun interpretar(alternativas: List<String>): Interpretacion? {
    for (alternativa in alternativas) {
        for (palabra in normalizar(alternativa).split(" ")) {
            // ¿En la lista de sinónimos de qué acción está esta palabra?
            val accion = SINONIMOS.entries.firstOrNull { palabra in it.value }?.key
            if (accion != null) return Interpretacion(accion, alternativa)
        }
    }
    return null
}

/** ¿Contiene esta frase alguna orden? La usa el test para comprobar que la app nunca dice una orden. */
fun contieneOrden(frase: String): Boolean = interpretar(listOf(frase)) != null
