package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
 * PANTALLA INICIO: permisos de cámara y micrófono con la Tarjeta de permiso, y elección de rutina.
 *
 * Permisos (Tema 1.4 y Tema 4): se piden explicando PARA QUÉ («motivo») antes de usarlos.
 * Cada tarjeta cambia sola de variante (sin pedir → concedido / denegado con Ajustes) porque
 * el estado del permiso es estado de Compose.
 * Aunque se denieguen, se puede entrar: todo tiene alternativa táctil.
 *
 * @param alElegir se llama al tocar una rutina (App.kt guarda cuál es)
 * @param alEntrar se llama al pulsar «Ir al entrenamiento» (App.kt crea el ControlEntrenamiento)
 */
@Composable
fun PantallaInicio(
    permisoCamara: Permiso,
    permisoMicro: Permiso,
    rutina: Rutina,
    alElegir: (Rutina) -> Unit,
    alEntrar: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Entrena sin tocar", fontSize = TAM_TITULO, fontWeight = FontWeight.Bold)
        Text("Apoya el móvil o ponte delante del ordenador a 2–3 metros.", fontSize = TAM_APOYO, color = COLOR_TEXTO_SUAVE)

        TarjetaPermiso(
            permisoCamara.estado, Recurso.CAMARA.nombre,
            "La cámara cuenta tus repeticiones y ve la postura de pausa. Las imágenes se analizan en el dispositivo y no se guardan.",
            permisoCamara.pedir, permisoCamara.abrirAjustes,
        )
        TarjetaPermiso(
            permisoMicro.estado, Recurso.MICROFONO.nombre,
            "El micrófono escucha órdenes como «pausa» o «siguiente» para que no tengas que tocar la pantalla.",
            permisoMicro.pedir, permisoMicro.abrirAjustes,
        )

        Text("Elige rutina", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        // Una tarjeta por rutina. La elegida se pinta de color primario y con borde blanco.
        RUTINAS.forEach { r ->
            val elegida = r == rutina
            Column(
                Modifier.fillMaxWidth()
                    .background(if (elegida) COLOR_PRIMARIO else COLOR_SUPERFICIE, RoundedCornerShape(16.dp))
                    .border(2.dp, if (elegida) COLOR_TEXTO else COLOR_SUPERFICIE, RoundedCornerShape(16.dp))
                    .clickable { alElegir(r) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text((if (elegida) "● " else "○ ") + r.nombre, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(r.descripcion, fontSize = 18.sp)
                Text(r.series.joinToString(" · ") { "${it.ejercicio.nombre} ${it.objetivo}" }, fontSize = 20.sp)
            }
        }

        BotonGrande("Ir al entrenamiento", alEntrar)
        Text(
            "Allí puedes empezar diciendo «empezar», con los brazos en cruz 2 segundos o con el botón.",
            fontSize = 18.sp, color = COLOR_TEXTO_SUAVE,
        )
    }
}
