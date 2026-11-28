package es.dam.entrena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HUESOS = listOf(
    Parte.HOMBRO_IZQ to Parte.HOMBRO_DER, Parte.CADERA_IZQ to Parte.CADERA_DER,
    Parte.HOMBRO_IZQ to Parte.CADERA_IZQ, Parte.HOMBRO_DER to Parte.CADERA_DER,
    Parte.HOMBRO_IZQ to Parte.CODO_IZQ, Parte.CODO_IZQ to Parte.MUNECA_IZQ,
    Parte.HOMBRO_DER to Parte.CODO_DER, Parte.CODO_DER to Parte.MUNECA_DER,
    Parte.CADERA_IZQ to Parte.RODILLA_IZQ, Parte.RODILLA_IZQ to Parte.TOBILLO_IZQ,
    Parte.CADERA_DER to Parte.RODILLA_DER, Parte.RODILLA_DER to Parte.TOBILLO_DER,
)

/**
 * Cámara con el esqueleto y el Marcador de encuadre encima. Es CamaraConEsqueleto del Tema 6 con dos cambios:
 *   - el interruptor «Sin cámara» ahora está en el panel de Pruebas (por eso llega como parámetro usarCamara);
 *   - el color del esqueleto depende de si se está contando.
 * Box = una capa encima de otra: primero la cámara, encima el dibujo (Canvas) y encima el marcador.
 * El esqueleto es verde cuando se está contando y naranja cuando no (estados del Tema 3).
 * Con [usarCamara] = false no se enciende la cámara: la postura llega del maniquí.
 */
@Composable
fun CamaraConEsqueleto(
    postura: Postura?,
    usarCamara: Boolean,
    contando: Boolean,
    modifier: Modifier = Modifier,
    alDetectar: (Postura) -> Unit,
) {
    Box(modifier.background(Color(0xFF263238))) {
        if (usarCamara) CamaraPostura(Modifier.fillMaxSize(), alDetectar)
        Canvas(Modifier.fillMaxSize()) {
            val p = postura ?: return@Canvas
            val color = if (contando) Color(0xFF66BB6A) else Color(0xFFFFA726)
            fun Punto.enPantalla() = Offset(x * size.width, y * size.height)
            for ((a, b) in HUESOS) {
                val pa = p.visible(a) ?: continue
                val pb = p.visible(b) ?: continue
                drawLine(color, pa.enPantalla(), pb.enPantalla(), strokeWidth = 10f)
            }
            p.puntos.values.filter { it.confianza > 0.6f }.forEach { drawCircle(Color.White, 10f, it.enPantalla()) }
        }
        MarcadorEncuadre(encuadre(postura), Modifier.align(Alignment.TopCenter).padding(8.dp))
    }
}
