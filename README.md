# Entre recuerdos y creaciones

*Porque aprender y crear no tiene edad.*

App Android para talleres de estimulación cognitiva, expresión y creatividad con personas mayores:
un espacio para compartir, aprender, crear y disfrutar.

## Para quién y para qué

A veces los días se vuelven todos iguales, la memoria se siente más frágil o falta con quién conversar.
La app acompaña encuentros grupales guiados por una persona coordinadora, con tres ejes:

- **Mente activa**: refranes, series lógicas, memotest, sopa de letras, rompecabezas y laberintos, sin puntajes ni tiempo límite.
- **Recuerdos que se comparten**: objetos de antes, cuentos y "Nuestro libro" para relatar la propia historia.
- **El gusto de crear**: manualidades, collage de gustos y mandalas para colorear.

## Talleres

| Taller | Ejercita |
|---|---|
| La valija de los recuerdos | Memoria, conversación |
| Palabras que nos unen | Lenguaje, atención |
| Manos que crean | Motricidad fina, creatividad |
| Un cuento, muchas historias | Comprensión, imaginación |
| Nuestro libro | Identidad, expresión |
| Mandalas y obsequios | Concentración, calma |
| Desafíos para la mente | Razonamiento, memoria |

## Accesibilidad

Letra en 4 tamaños, alto contraste, lectura en voz alta de cada consigna (voz en español sin conexión),
botones de 64 dp como mínimo, sin límites de tiempo y mensajes siempre positivos.

## Privacidad

Los datos quedan solo en el dispositivo (sin copia automática a la nube). El área de coordinación se protege con PIN.
Las copias de seguridad son archivos JSON sin cifrar: guardarlos en un lugar seguro.
Es un registro recreativo, no un diagnóstico.

## Compilar

Requisitos: JDK 17 y Android SDK 35.

```bash
./gradlew assembleRelease          # APK en app/build/outputs/apk/release/
./gradlew testDebugUnitTest        # tests de lógica
./gradlew recordRoborazziDebug     # capturas de pantalla en la JVM (sin emulador)
```

El build de release se firma con la clave de depuración solo para pruebas. Para publicar,
configurar una clave propia en `app/build.gradle.kts`.

## Estructura

- `data/`: base Room (compatible con la v2.0, `taller_v2.db`), catálogo, PIN, copias y PDF.
- `logic/`: lógica pura de los juegos (probada con tests de JVM).
- `ui/`: tema, componentes, pantallas y juegos en Jetpack Compose.
- `assets/`: catálogo de actividades, fotos de objetos e imágenes del afiche.
