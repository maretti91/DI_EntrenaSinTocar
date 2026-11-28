package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
 * Las tres variantes del componente «Tarjeta de permiso» de Figma (Tema 4.5). Viene del Tema 4/6.
 * Cambios: texto casi negro (para el contraste sobre el fondo claro), letra más grande y BotonGrande.
 */
enum class EstadoPermiso { SIN_PEDIR, CONCEDIDO, DENEGADO }

/**
 * Componente «Tarjeta de permiso» de Figma.
 * Propiedades de Figma → parámetros: Estado → [estado], Recurso → [recurso], Motivo → [motivo].
 */
@Composable
fun TarjetaPermiso(
    estado: EstadoPermiso,
    recurso: String,
    motivo: String,
    alPedir: () -> Unit,
    alAbrirAjustes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Variables de color de Figma: fondo de cada variante. El texto es casi negro para tener contraste AA.
    val fondo = when (estado) {
        EstadoPermiso.SIN_PEDIR -> Color(0xFFFFF3E0)   // naranja claro
        EstadoPermiso.CONCEDIDO -> Color(0xFFE0F7F4)   // verde agua
        EstadoPermiso.DENEGADO -> Color(0xFFFDE7E7)    // rojo claro
    }
    val tinta = Color(0xFF1B1B1B)
    val titulo = when (estado) {
        EstadoPermiso.SIN_PEDIR -> "Necesito el $recurso"
        EstadoPermiso.CONCEDIDO -> "✅ $recurso permitido"
        EstadoPermiso.DENEGADO -> "Has rechazado el $recurso"
    }
    Column(
        modifier.fillMaxWidth().background(fondo, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),   // auto layout vertical, separación 8
    ) {
        Text(titulo, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = tinta)
        if (estado != EstadoPermiso.CONCEDIDO) Text(motivo, fontSize = 18.sp, color = tinta)
        when (estado) {
            EstadoPermiso.SIN_PEDIR -> BotonGrande("Permitir $recurso", alPedir)
            EstadoPermiso.DENEGADO -> {
                // Tras dos rechazos Android ya no vuelve a preguntar: queda la vía de Ajustes.
                BotonGrande("Volver a pedirlo", alPedir)
                Text("Si no aparece la pregunta, pulsa «Abrir Ajustes» y permítelo allí. Mientras, puedes usar los botones.", fontSize = 18.sp, color = tinta)
                BotonGrande("Abrir Ajustes", alAbrirAjustes)
            }
            EstadoPermiso.CONCEDIDO -> {}
        }
    }
}
