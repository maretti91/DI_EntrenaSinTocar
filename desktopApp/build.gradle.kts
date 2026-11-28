import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)          // Compose para el sistema en el que compilas
    implementation(libs.kotlinx.coroutines.swing)      // hilo principal de la ventana
}

compose.desktop {
    application {
        mainClass = "es.dam.entrena.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Msi, TargetFormat.Dmg)
            packageName = "EntrenaSinTocar"
            packageVersion = "1.0.0"
        }
    }
}

// Modelo de postura para escritorio (OpenCV Zoo, Tema 6). Se descarga una vez en ~/.di-modelos.
val descargarModelos = tasks.register("descargarModelos") {
    val carpeta = File(System.getProperty("user.home"), ".di-modelos")
    val archivos = mapOf(
        "pose_estimation_mediapipe_2023mar.onnx" to "https://media.githubusercontent.com/media/opencv/opencv_zoo/main/models/pose_estimation_mediapipe/pose_estimation_mediapipe_2023mar.onnx",
    )
    doLast {
        carpeta.mkdirs()
        for ((nombre, url) in archivos) {
            val destino = File(carpeta, nombre)
            if (!destino.exists() || destino.length() == 0L) {
                // Se descarga a un .part y solo al terminar se renombra: si se corta, no queda un modelo a medias.
                val parcial = File(carpeta, "$nombre.part")
                uri(url).toURL().openStream().use { entrada -> parcial.outputStream().use { entrada.copyTo(it) } }
                destino.delete()
                check(parcial.renameTo(destino)) { "No se pudo guardar ${destino.path}" }
            }
        }
    }
}

// Modelo de voz en español de Vosk (unos 40 MB, Tema 5). Se descarga una vez en ~/.vosk.
val descargarModeloVoz = tasks.register("descargarModeloVoz") {
    val carpeta = File(System.getProperty("user.home"), ".vosk")
    val destino = File(carpeta, "vosk-model-small-es-0.42")
    outputs.dir(destino)
    doLast {
        if (!destino.exists()) {
            carpeta.mkdirs()
            val zip = File(carpeta, "modelo-es.zip")
            uri("https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip").toURL().openStream().use { entrada ->
                zip.outputStream().use { salida -> entrada.copyTo(salida) }
            }
            project.copy { from(project.zipTree(zip)); into(carpeta) }
            zip.delete()
        }
    }
}

tasks.named("compileKotlin") { dependsOn(descargarModelos, descargarModeloVoz) }
