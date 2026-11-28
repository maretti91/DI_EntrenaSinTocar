package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Variantes del componente «Indicador de voz» de Figma (propiedad «estado», Tema 3.1 y 3.2):
 *   inactivo     → círculo gris: la app no escucha
 *   escuchando   → círculo rojo: la app está grabando
 *   reconocido   → círculo verde y el texto de la orden
 *   no-entendido → «No te he entendido. Prueba: "pausa"»
 */
enum class VarianteVoz(val color: Color, val titulo: String) {
    INACTIVO(Color(0xFF757575), "Voz inactiva"),
    ESCUCHANDO(Color(0xFFD32F2F), "Escuchando"),
    RECONOCIDO(Color(0xFF2E7D32), "Orden reconocida"),
    NO_ENTENDIDO(Color(0xFFB26A00), "No entendido"),
}

/** Cuánto se queda a la vista una orden reconocida o no entendida. */
const val DURACION_AVISO_VOZ_MS = 1500L

/**
 * Decide la variante y el texto del indicador (devuelve las dos cosas juntas con un Pair).
 *  1. Si hace menos de 1,5 s que se oyó una frase → RECONOCIDO o NO_ENTENDIDO (feedback inmediato, Tema 1.3).
 *  2. Si hay un error (sin micro, sin modelo...) → INACTIVO con el motivo.
 *  3. Si no, según el estado del reconocedor.
 * Es una función normal (no @Composable): solo calcula, no pinta.
 */
fun varianteVoz(estado: EstadoVoz, error: String?, ultima: UltimaFrase?, ahoraMs: Long): Pair<VarianteVoz, String> {
    if (ultima != null && ahoraMs - ultima.instanteMs < DURACION_AVISO_VOZ_MS) {
        val accion = ultima.accion
        return if (accion != null) Pair(VarianteVoz.RECONOCIDO, "«${ultima.texto}» → ${accion.etiqueta}")
        else Pair(VarianteVoz.NO_ENTENDIDO, "«${ultima.texto}»: no te he entendido. Prueba: «pausa»")
    }
    if (error != null) return Pair(VarianteVoz.INACTIVO, error)
    return when (estado) {
        EstadoVoz.ESCUCHANDO -> Pair(VarianteVoz.ESCUCHANDO, "Te escucho… di «pausa» o «ayuda»")
        EstadoVoz.PROCESANDO -> Pair(VarianteVoz.ESCUCHANDO, "Pensando…")
        EstadoVoz.PARADO -> Pair(VarianteVoz.INACTIVO, "Micrófono parado: usa los botones")
    }
}

/** Componente «Indicador de voz». Textos de 20–22 sp para leerlos a 2–3 m (Tema 3.3). */
@Composable
fun IndicadorVoz(variante: VarianteVoz, texto: String) {
    Row(
        Modifier.fillMaxWidth().background(COLOR_SUPERFICIE, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).background(variante.color, CircleShape))
        Column {
            Text(variante.titulo, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(texto, color = Color.White, fontSize = 20.sp)
        }
    }
}
