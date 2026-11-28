package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PANTALLA RESUMEN: repeticiones por ejercicio, tiempo, últimas órdenes con su origen, y favorito.
 *
 * El micrófono sigue escuchando aquí (App.kt) para que se pueda decir «favorito».
 * El botón y la voz llaman a la misma función: control.orden(Accion.FAVORITO, ...).
 */
@Composable
fun PantallaResumen(
    control: ControlEntrenamiento,
    voz: Pair<VarianteVoz, String>,
    ahora: () -> Long,
    alVolver: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Resumen", fontSize = TAM_TITULO, fontWeight = FontWeight.Bold)
        Text("Rutina ${control.rutina.nombre} · ⏱ ${formatoTiempo(control.tiempoMs)}", fontSize = 26.sp)

        control.rutina.series.forEachIndexed { i, serie ->
            val hechas = control.hechas[i]
            Row(
                Modifier.fillMaxWidth().background(COLOR_SUPERFICIE, RoundedCornerShape(12.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${i + 1}. ${serie.ejercicio.nombre}", fontSize = 24.sp)
                Text(
                    "$hechas / ${serie.objetivo}" + if (hechas >= serie.objetivo) " ✅" else "",
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                )
            }
        }

        Text("Últimas órdenes", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        // Las 8 últimas órdenes, la más reciente arriba. Cada una con su hora, su icono de origen (🎤 🙆 👆)
        // y, si fue por voz, la frase que se oyó.
        val ultimas = control.historial.takeLast(8).reversed()
        if (ultimas.isEmpty()) Text("Ninguna", fontSize = 20.sp)
        ultimas.forEach { o ->
            Text(
                "${formatoTiempo(o.instanteMs)}  ${o.origen.icono} ${o.accion.etiqueta} (${o.origen.etiqueta}" +
                    (if (o.frase.isNotEmpty()) ": «${o.frase}»" else "") + ")",
                fontSize = 20.sp,
            )
        }

        IndicadorVoz(voz.first, voz.second)
        if (control.favorito) {
            Text("★ Guardada como favorita", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = COLOR_PRIMARIO_CLARO)
        } else {
            BotonGrande("☆ Guardar como favorito", { control.orden(Accion.FAVORITO, Origen.TOQUE, ahora()) })
            Text("o di «favorito»", fontSize = 20.sp, color = COLOR_TEXTO_SUAVE)
        }
        BotonSecundario("Volver al inicio", alVolver)
    }
}

private val COLOR_PRIMARIO_CLARO = androidx.compose.ui.graphics.Color(0xFF4DB6AC)
