package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PANTALLA ENTRENAMIENTO. Lleva todo lo que pide el enunciado: cámara con esqueleto y Marcador de encuadre,
 * contador grande, ejercicio y objetivo, tiempo, Indicador de voz, barra de la postura de pausa, botones y ayuda.
 *
 * Esta pantalla NO decide nada: solo ENSEÑA lo que hay en ControlEntrenamiento y le PASA lo que pasa
 * (las posturas de la cámara y los toques de los botones). Toda la lógica está en ControlEntrenamiento.
 *
 * Diseño para leer a 2–3 m (Tema 3.3): contador de 120 sp, títulos de 40 sp, textos de apoyo de 20 sp o más,
 * fondo oscuro con texto blanco (contraste alto) y una sola acción principal (el botón grande).
 *
 * @param voz   la variante del Indicador de voz y su texto (lo calcula App.kt)
 * @param ahora función que da la hora en ms (para pasársela al control con cada orden)
 */
@Composable
fun PantallaEntrenamiento(
    control: ControlEntrenamiento,
    permisoCamara: Permiso,
    voz: Pair<VarianteVoz, String>,
    ahora: () -> Long,
) {
    // Estado que solo importa a esta pantalla (por eso no está en ControlEntrenamiento).
    var sinCamara by remember { mutableStateOf(false) }          // true = usar el maniquí en vez de la cámara
    var verPruebas by remember { mutableStateOf(false) }         // enseñar el panel «Pruebas y medidas»
    var confirmarTerminar by remember { mutableStateOf(false) }  // el enunciado pide «Botón con confirmación»

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Ejercicio, objetivo y tiempo.
        Text(control.serie.ejercicio.nombre, fontSize = TAM_TITULO, fontWeight = FontWeight.Bold)
        Text(
            "Ejercicio ${control.indice + 1} de ${control.rutina.series.size} · objetivo ${control.serie.objetivo} · ⏱ ${formatoTiempo(control.tiempoMs)}",
            fontSize = TAM_APOYO, color = COLOR_TEXTO_SUAVE,
        )

        // Contador grande.
        Text(
            "${control.hechas[control.indice]} / ${control.serie.objetivo}",
            fontSize = TAM_CONTADOR, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )
        // Lo que pasa ahora, incluido por qué no cuenta (requisito 4).
        Text(
            control.instruccion,
            fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
                .background(if (control.contando) COLOR_PRIMARIO else COLOR_SUPERFICIE, RoundedCornerShape(12.dp))
                .padding(12.dp),
        )

        // Cámara, o la Tarjeta de permiso si no hay permiso.
        if (sinCamara || permisoCamara.estado == EstadoPermiso.CONCEDIDO) {
            CamaraConEsqueleto(
                postura = control.postura,
                usarCamara = !sinCamara,
                contando = control.contando,
                modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
            ) { control.nuevaPostura(it, ahora()) }   // cada imagen analizada → al cerebro (ENTRADA 3)
        } else {
            // Sin permiso de cámara la app sigue funcionando con voz y botones (alternativa táctil).
            TarjetaPermiso(
                permisoCamara.estado, Recurso.CAMARA.nombre,
                "Sin cámara no puedo contar. Puedes seguir con la voz y los botones, o usar el maniquí de «Pruebas».",
                permisoCamara.pedir, permisoCamara.abrirAjustes,
            )
        }

        IndicadorVoz(voz.first, voz.second)

        // Barra de la postura de pausa.
        val enMarcha = control.fase == Fase.EN_MARCHA || control.fase == Fase.AVANZANDO
        Text(if (enMarcha) "Brazos en cruz 2 s = pausa" else "Brazos en cruz 2 s = empezar / seguir", fontSize = TAM_APOYO)
        LinearProgressIndicator(progress = { control.progresoCruz }, modifier = Modifier.fillMaxWidth().height(14.dp))

        if (control.anuncio.isNotEmpty()) Text("💬 ${control.anuncio}", fontSize = TAM_APOYO, color = COLOR_TEXTO_SUAVE)

        // ALTERNATIVA TÁCTIL de todas las órdenes (Tema 1.3). Los botones llaman a la MISMA función que la voz
        // y la postura, control.orden(), pero con Origen.TOQUE. Así el enfriamiento de 1 s vale para todo.
        // El botón grande cambia: «Pausa» si está en marcha, «Empezar»/«Seguir» si está parado.
        if (enMarcha) BotonGrande("⏸ Pausa", { control.orden(Accion.PAUSA, Origen.TOQUE, ahora()) })
        else BotonGrande(
            if (control.fase == Fase.PREPARADO) "▶ Empezar" else "▶ Seguir",
            { control.orden(Accion.EMPEZAR, Origen.TOQUE, ahora()) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonSecundario("⏭ Siguiente", { control.orden(Accion.SIGUIENTE, Origen.TOQUE, ahora()) }, Modifier.weight(1f))
            BotonSecundario("❓ Ayuda", { control.orden(Accion.AYUDA, Origen.TOQUE, ahora()) }, Modifier.weight(1f))
        }

        // Terminar con confirmación (Tema 1.3: «confirmar las acciones que no se pueden deshacer»).
        // Primero sale el botón rojo; al pulsarlo, se cambia por la pregunta «¿Terminar?» con Sí / No.
        if (!confirmarTerminar) {
            BotonGrande("■ Terminar", { confirmarTerminar = true }, color = COLOR_PELIGRO)
        } else {
            Text("¿Terminar el entrenamiento?", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonGrande("Sí, terminar", {
                    confirmarTerminar = false
                    control.orden(Accion.TERMINAR, Origen.TOQUE, ahora())
                }, Modifier.weight(1f), color = COLOR_PELIGRO)
                BotonSecundario("No", { confirmarTerminar = false }, Modifier.weight(1f))
            }
        }

        if (control.ayudaVisible) Ayuda { control.ayudaVisible = false }

        // Pruebas sin cámara/micrófono y medidas para el informe.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = verPruebas, onCheckedChange = { verPruebas = it })
            Text("Pruebas y medidas", fontSize = 20.sp)
        }
        if (verPruebas) PanelPruebas(control, sinCamara, { sinCamara = it }, ahora)
    }
}

/**
 * PANEL «PRUEBAS Y MEDIDAS».
 *  - Maniquí (Tema 6): deslizadores de rodilla y brazos, por si no hay cámara.
 *  - Orden escrita: se pasa a control.voz() como si se hubiera dicho (el enunciado lo permite si no hay micro).
 *  - Medidas: los datos para la tabla del informe y para calibrar los umbrales (CE a y CE d).
 */
@Composable
fun PanelPruebas(control: ControlEntrenamiento, sinCamara: Boolean, alCambiarSinCamara: (Boolean) -> Unit, ahora: () -> Long) {
    var escrita by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().background(COLOR_SUPERFICIE, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = sinCamara, onCheckedChange = alCambiarSinCamara)
            Text("Sin cámara: usar el maniquí", fontSize = 18.sp)
        }
        if (sinCamara) Maniqui { control.nuevaPostura(it, ahora()) }

        Text("Orden escrita (si no hay micrófono):", fontSize = 18.sp)
        OutlinedTextField(value = escrita, onValueChange = { escrita = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        BotonSecundario("Enviar orden", { control.voz(listOf(escrita), ahora()); escrita = "" })

        val e = control.serie.ejercicio
        Text("Medidas", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Ángulo ahora: ${control.medidaActual?.toInt() ?: "—"}°", fontSize = 18.sp)
        Text("Mínimo de la última repetición: ${control.minimoUltimaRepeticion?.toInt() ?: "—"}°", fontSize = 18.sp)
        Text("Umbrales de ${e.nombre}: abajo < ${e.umbralAbajo.toInt()}°, arriba > ${e.umbralArriba.toInt()}°", fontSize = 18.sp)
        Text("Imágenes analizadas por segundo: ${control.imagenesPorSegundo}", fontSize = 18.sp)
        Text(
            "Voz: ${control.frasesOidas} frases oídas, ${control.frasesEntendidas} órdenes entendidas, " +
                "${control.ordenesIgnoradas} repetidas ignoradas",
            fontSize = 18.sp,
        )
    }
}

/** Ayuda de órdenes, siempre a mano (Tema 1.3: descubribilidad). */
@Composable
fun Ayuda(alCerrar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(COLOR_SUPERFICIE, RoundedCornerShape(12.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Órdenes", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Empezar / seguir: «empezar», «sigue» o brazos en cruz 2 s", fontSize = 20.sp)
        Text("Pausa: «pausa», «para» o brazos en cruz 2 s", fontSize = 20.sp)
        Text("Siguiente ejercicio: «siguiente»", fontSize = 20.sp)
        Text("Terminar: «terminar»", fontSize = 20.sp)
        Text("Ayuda: «ayuda»", fontSize = 20.sp)
        Text("Favorito (en el resumen): «favorito»", fontSize = 20.sp)
        Text("Todo tiene también su botón.", fontSize = 20.sp)
        BotonSecundario("Cerrar ayuda", alCerrar)
    }
}
