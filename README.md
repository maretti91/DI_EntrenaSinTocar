# Entrena sin tocar

App de entrenamiento en casa que se usa sin tocar el dispositivo: cuenta **sentadillas** y **zancadas** con la cámara y obedece a la **voz** y a la **postura**, en el **móvil Android** y en el **ordenador**, con el mismo `commonMain` (Kotlin Multiplatform + Compose Multiplatform). Todo se puede hacer también tocando la pantalla.

Práctica del RA2 de Desarrollo de Interfaces (2º DAM). Valida los criterios a, b, c y d.

## Cómo ejecutarla

1. *File → Open* → esta carpeta, en Android Studio o IntelliJ IDEA, y espera a que sincronice Gradle. **La primera compilación necesita Internet**: descarga el modelo de postura (`~/.di-modelos`) y el modelo de voz en español de Vosk (`~/.vosk`, unos 40 MB).
2. **Ordenador:** panel **Gradle** → `EntrenaSinTocar → desktopApp → Tasks → compose desktop → run`.
3. **Móvil:** configuración **androidApp** ▶. En el emulador hace falta una imagen *con Google Play* para el reconocimiento de voz.
4. **Pruebas automáticas:** panel **Gradle** → `shared → Tasks → verification → jvmTest`.

Sin cámara o sin micrófono: en la pantalla de entrenamiento, activa **Pruebas y medidas** → *Sin cámara: usar el maniquí* (deslizadores de rodilla y brazos) y *Orden escrita*.

## Pantallas

| Pantalla | Qué hace |
|---|---|
| Inicio | Permisos de cámara y micrófono con la Tarjeta de permiso (sin pedir, concedido, denegado con Ajustes) y elección de rutina |
| Entrenamiento | Cámara con esqueleto y Marcador de encuadre, contador grande, ejercicio y objetivo, tiempo, Indicador de voz, barra de la postura de pausa, botones y ayuda |
| Resumen | Repeticiones por ejercicio, tiempo, últimas órdenes con su origen, y guardar como favorito (por voz o con botón) |

## Rutinas

| Rutina | Ejercicios (repeticiones) |
|---|---|
| Suave | Sentadillas 8 · Zancadas 8 · Sentadillas 8 |
| Intensa | Sentadillas 15 · Zancadas 16 · Sentadillas 20 |

## Órdenes admitidas

| Acción | Voz (sinónimos) | Postura | Toque |
|---|---|---|---|
| Empezar / seguir | empezar, empieza, comenzar, sigue, seguir, continúa, reanudar, adelante… | Brazos en cruz 2 s (al principio o en pausa) | Botón ▶ |
| Pausa | pausa, para, parar, espera, detente, alto, stop | Brazos en cruz 2 s (en marcha) | Botón ⏸ |
| Siguiente ejercicio | siguiente, próximo, salta, cambia | — | Botón ⏭ |
| Terminar | terminar, termina, acabar, finalizar, fin | — | Botón ■ con confirmación |
| Ayuda | ayuda, ayúdame, comandos | — | Botón ❓ |
| Favorito (Resumen) | favorito, favorita, guardar, guárdala | — | Botón ☆ |

La lista completa está en `Ordenes.kt` (`SINONIMOS`). La orden se busca en **todas las alternativas** que devuelve el reconocedor, no solo en la más probable. Si no hay ninguna orden, la app dice «No te he entendido».

## Cómo cumple los requisitos de integración

1. **Una sola clase** `ControlEntrenamiento` (commonMain) recibe todas las órdenes con su origen (`Origen.VOZ`, `POSTURA`, `TOQUE`). La misma acción repetida en menos de 1 s (`ENFRIAMIENTO_MS`) se ignora, venga de donde venga.
2. **Mapa de órdenes completo:** tabla de arriba.
3. **Avance automático:** al llegar al objetivo se anuncia en pantalla y en voz alta y, a los 3 s (`ESPERA_AVANCE_MS`), se pasa al siguiente ejercicio. Si se pide pausa en esos 3 s, se espera.
4. **Solo se cuenta con datos fiables:** sin encuadre correcto o en pausa no se cuenta, y la pantalla dice por qué («No cuento: necesito verte de la cabeza a los pies»). El esqueleto se ve verde cuando cuenta y naranja cuando no.
5. **La app no se obedece a sí misma:** ninguna frase de `Frases.kt` contiene una orden (lo comprueba el test `laAppNuncaDiceUnaOrden`), y el micrófono se silencia mientras la app habla.
6. **Android y ordenador con el mismo commonMain:** solo la cámara, la postura, la voz y los permisos tienen versión de cada plataforma (`androidMain` / `jvmMain`).

## Conteo

| Ejercicio | Medida | Umbral abajo | Umbral arriba |
|---|---|---|---|
| Sentadillas | Media de los ángulos de las dos rodillas | < 100° | > 160° |
| Zancadas | Ángulo de la rodilla más doblada | < 110° | > 160° |

Dos umbrales (histéresis): entre ellos no cambia nada, así el temblor del modelo no suma repeticiones falsas. Los valores están en `Ejercicios.kt` y se calibran con la tabla de medidas del informe (en *Pruebas y medidas* se ve el ángulo y el mínimo de cada repetición).

## Pruebas en Android

La app de Android se ha probado en el emulador de Android Studio (Pixel 8). En este portátil el
emulador no consigue leer la webcam (la imagen de la cámara sale en negro en cualquier emulador,
incluida la app Cámara del propio Android), así que en el vídeo la parte de Android usa el modo
**«Sin cámara»** del panel de Pruebas: la postura la genera el maniquí y el resto (voz, permisos,
botones, conteo, pausa con brazos en cruz y avance automático) funciona igual. El código de la
cámara de Android es el de los Temas 5 y 6 sin cambios. El conteo con cámara real se enseña en
la app de escritorio.

## Estructura

| Archivo (shared/src/commonMain) | Qué hace |
|---|---|
| `ControlEntrenamiento.kt` | Recibe todas las órdenes, cuenta, avanza y guarda el historial |
| `Ordenes.kt` · `Frases.kt` | Sinónimos, búsqueda en alternativas y frases que dice la app |
| `Ejercicios.kt` · `Angulo.kt` · `BrazosEnCruz.kt` | Ejercicios, rutinas, umbrales, ángulo de la rodilla y postura de pausa |
| `TarjetaPermiso.kt` · `IndicadorVoz.kt` · `MarcadorEncuadre.kt` | Los tres componentes de Figma, con sus variantes como `enum` |
| `PantallaInicio.kt` · `PantallaEntrenamiento.kt` · `PantallaResumen.kt` | Las tres pantallas |
| `Voz.kt` (+ `Voz.android.kt`, `Voz.jvm.kt`) | Escucha continua y voz de la app en cada plataforma |

## Autoría

Trabajo individual: **Marco Maretti Escrig**.

- **Base:** proyecto del Tema 6 del profesor (cámara, postura, maniquí y permisos) y código de voz del Tema 5.
- **Ayudas:** he usado un asistente de IA (Claude) para escribir parte del código, el diseño de Figma y el informe, siguiendo los temas del módulo.
- **Hecho por mí:** las pruebas en el ordenador y en el emulador, las medidas para calibrar el umbral de la sentadilla (de 100° a 125°), el vídeo y la revisión de la app.
