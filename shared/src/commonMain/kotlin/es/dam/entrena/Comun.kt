package es.dam.entrena

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Cosas que usan todas las pantallas: colores, tamaños, el tema y los botones.
// Variables de Figma «Entrena sin tocar» (los mismos valores que en las variables de color del archivo de Figma). Fondo oscuro y texto blanco: contraste alto (AA) para leer a 2–3 m.
val COLOR_FONDO = Color(0xFF121212)
val COLOR_SUPERFICIE = Color(0xFF1E1E1E)
val COLOR_PRIMARIO = Color(0xFF00796B)     // verde azulado: blanco encima = 5,3:1
val COLOR_PELIGRO = Color(0xFFC62828)
val COLOR_TEXTO = Color.White
val COLOR_TEXTO_SUAVE = Color(0xFFBDBDBD)

// Tamaños del Tema 3.3: texto principal de 48 sp o más, apoyo de 20 sp o más.
val TAM_CONTADOR = 120.sp
val TAM_TITULO = 40.sp
val TAM_APOYO = 22.sp

@Composable
fun TemaEntrena(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = COLOR_PRIMARIO, onPrimary = Color.White,
            background = COLOR_FONDO, surface = COLOR_FONDO, onBackground = COLOR_TEXTO, onSurface = COLOR_TEXTO,
            error = COLOR_PELIGRO,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = COLOR_FONDO, contentColor = COLOR_TEXTO) { contenido() }
    }
}

/** Botón grande: se acierta fácil al tocar y se lee de lejos. */
@Composable
fun BotonGrande(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    color: Color = COLOR_PRIMARIO,
    activo: Boolean = true,
) {
    Button(
        onClick = alPulsar,
        enabled = activo,
        modifier = modifier.height(64.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) { Text(texto, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun BotonSecundario(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedButton(onClick = alPulsar, modifier = modifier.height(64.dp)) {
        Text(texto, fontSize = 20.sp, color = COLOR_TEXTO)
    }
}

/** 135 000 ms → "02:15". */
fun formatoTiempo(ms: Long): String {
    val s = ms / 1000
    return "${(s / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}"
}
