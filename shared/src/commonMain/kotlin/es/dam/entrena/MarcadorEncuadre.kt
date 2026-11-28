package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Variantes del componente «Marcador de encuadre» de Figma (propiedad «estado»). Viene del Tema 6.
 * Cada variante de Figma es un valor del enum (Tema 3.2), con su texto y su color.
 * Cambio respecto al Tema 6: texto de 24 sp (antes 16) y colores más oscuros para leerlo a 2–3 m.
 */
enum class Encuadre(val texto: String, val color: Color) {
    SIN_PERSONA("No te veo: ponte delante", Color(0xFFC62828)),
    PARCIAL("Aléjate: necesito verte entero", Color(0xFFB26A00)),
    CORRECTO("Te veo bien", Color(0xFF00796B)),
}

/** Decide la variante a partir de la postura. */
fun encuadre(p: Postura?): Encuadre {
    if (p == null || p.puntos.values.none { it.confianza > 0.6f }) return Encuadre.SIN_PERSONA
    val necesarias = listOf(Parte.HOMBRO_IZQ, Parte.HOMBRO_DER, Parte.CADERA_IZQ, Parte.CADERA_DER, Parte.TOBILLO_IZQ, Parte.TOBILLO_DER)
    return if (necesarias.all { p.visible(it) != null }) Encuadre.CORRECTO else Encuadre.PARCIAL
}

/** Componente «Marcador de encuadre»: pastilla de color con una instrucción. Texto de 24 sp: se lee a 2–3 m. */
@Composable
fun MarcadorEncuadre(encuadre: Encuadre, modifier: Modifier = Modifier) {
    Text(
        encuadre.texto,
        modifier = modifier.background(encuadre.color, RoundedCornerShape(50)).padding(horizontal = 20.dp, vertical = 10.dp),
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
    )
}
