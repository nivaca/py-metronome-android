# py-metronome para Android 1.2: descripción

## Análisis

py-metronome para Android es un metrónomo con acentos, subdivisiones y tempo marcado a golpes, en un teléfono Android. Es la versión para Android de py-metronome 0.1.0, el metrónomo de escritorio de Nicolas Vaughan, hecho el mismo mes, y de él vienen los requisitos.

Lo primero era que el tempo fuera exacto: cada golpe en su muestra, sin que se acumule error a ningún tempo, de 20 a 300 BPM, y un tempo nuevo contado desde el último golpe oído. Lo segundo, que lo que se ve caiga con lo que se oye, también con auriculares Bluetooth, que retrasan el sonido. Debía tener lo mismo que el escritorio ofrece en su ventana: el nombre italiano del tempo, el tempo marcado a golpes, de 1 a 16 pulsos por compás, el acento, las subdivisiones en corcheas, tresillos y semicorcheas, los siete sonidos, el volumen y su refuerzo, los pulsos del compás y las seis animaciones, y el ruido débil que mantiene despiertos los auriculares. La interfaz debía hacerse para el dedo, girar con el teléfono y hablar inglés y español.

Del escritorio quedan fuera la interfaz de la terminal, la línea de comandos (con sus archivos WAV y su cuenta de compases) y la elección de la tarjeta de sonido. A cambio, la configuración pasa de ida y vuelta a la de py-metronome, y desde la versión 1.1 el metrónomo sigue sonando con la pantalla apagada o fuera de la app, que es lo que se espera de él en un atril.

## Diseño

Cada módulo de py-metronome que la ventana necesita tiene aquí su archivo de Kotlin, con sus nombres, sus constantes y sus comentarios: `Tempo.kt` (los límites, los nombres italianos y el tempo marcado), `Sounds.kt` (los siete sonidos), `Clicker.kt` (la pista de golpes, bloque a bloque), `Settings.kt` y `Store.kt` (la configuración y su JSON) y `Display.kt` (las teclas, el péndulo, la pelota, el progreso del compás y el gesto del director).

`Player.kt` ocupa el lugar del `Metronome` del escritorio: lleva la pista a la salida y dice qué golpe se oye. `Engine.kt` guarda el único `Player` de la app, y `MetronomeService.kt` es el servicio en primer plano que lo mantiene sonando cuando la ventana no se ve. `MainActivity.kt` es la ventana, ordenada como la del escritorio; `Views.kt`, sus dibujos (los pulsos con la pelota, y una vista para las otras cinco animaciones), con los colores de py-metronome; `Dialogs.kt`, los ajustes, la importación de la configuración, las licencias y el «Acerca de»; `Licenses.kt`, la lista de lo que lleva el APK.

La forma de todo lo demás viene de py-tuner para Android, del mismo autor: una ventana sin AndroidX, dibujada en el lienzo de Android; la configuración como el `settings.json` del escritorio; el idioma de la app sola; la compilación, la firma y la publicación.

## Implementación

Está escrito en Kotlin 2.2, sin código nativo y sin otra biblioteca que la estándar de Kotlin; se compila con Gradle y el complemento de Android, para la plataforma 36, desde Android 10. La app tiene unas 2080 líneas de Kotlin; sus pruebas, unas 610.

### Lo que NumPy hacía

Los sonidos y la mezcla, que en Python son operaciones con arreglos, son aquí bucles. Dos detalles se copiaron a propósito. Python redondea la mitad al par, y `Math.round` de Kotlin hacia arriba: la pista redondea con `Math.rint`, para que cada golpe caiga en la misma muestra que en el escritorio. El ruido de algunos sonidos viene del generador de Java con una semilla fija; no da los mismos números que el de NumPy, pero sí siempre los mismos.

### La salida

En lugar de la llamada de PortAudio, un hilo de prioridad de audio escribe bloques de 10 ms en un `AudioTrack`, que espera mientras su búfer de 100 ms está lleno. Lo que se oye lo da `AudioTrack.getTimestamp`, el cuadro que salió por el altavoz y el instante en que salió, con el retardo de todo el camino, Bluetooth incluido. Con ese cuadro, el mismo cálculo del escritorio da el golpe oído y lo que va de su pulso. La pista empieza a sonar con el búfer lleno, y usa la frecuencia de muestreo propia de la salida.

### Lo que se adaptó al dedo

− y + mueven el tempo de uno en uno y, mantenidos, de diez en diez; el número, tocado, deja escribirlo. Marcar, grande y en el centro, debajo de Empezar, cuenta al bajar el dedo y no al levantarlo. En horizontal la ventana tiene dos columnas; al girar el teléfono, la ventana se rehace sola y los golpes siguen. Con un teclado valen las teclas del escritorio, que la ventana toma antes que los controles.

### Cuándo suena

Desde la 1.1, lo que suena no es de la ventana sino de un servicio en primer plano de reproducción, con una notificación (el tempo, su nombre y los pulsos, y un botón Parar) y un bloqueo parcial que mantiene despierto el procesador, para que el hilo de los golpes no llegue tarde. La ventana es una vista: al volver pregunta si suena, y se le avisa cuando los golpes paran en otra parte. Para al desconectarse los auriculares y al quitar la app de las recientes. Un ajuste devuelve el comportamiento de la 1.0, que paraba en `onStop` (no en `onPause`, para seguir a pantalla partida). Mientras se ve la ventana, la pantalla sigue encendida, salvo que se quite en Ajustes.

## Validación

Hay 45 pruebas en Kotlin, que corren en la JVM, y 20 en Python. Las primeras son las de py-metronome, traducidas: la pista sin deriva tras dos mil pulsos a cuatro tempos y dos frecuencias de muestreo, la misma pista con bloques de cualquier tamaño, cada golpe en su muestra, la cuenta de compases, pulsos y subdivisiones, el tempo nuevo desde el último golpe, el compás que se acorta, el límite de compases, el volumen, el refuerzo y su recorte, y el ruido para los auriculares; el golpe oído en un instante dado; los siete sonidos (su largo, su nivel, su altura, los modos de la caja china, los tonos del cencerro, el brillo del hi-hat, medidos con una transformada de Fourier directa); el tempo marcado, las animaciones y las teclas. Otras comprueban la configuración y el `settings.json` del escritorio, que cada texto tenga su español con las mismas partes, y que las licencias de la app y las de los documentos coincidan. Las de Python comprueban las herramientas de publicación. `tools/test.sh` corre todas a la vez, en paralelo.

La app se probó además en el emulador de Android (Android 16): la ventana en vertical y en horizontal, clara y oscura, en inglés y en español; los golpes, con el péndulo y los pulsos siguiéndolos; cada animación; el giro del teléfono sin que se detenga el sonido; y, en la 1.1, los golpes con la pantalla apagada, el permiso de las notificaciones pedido al empezar, la notificación con su texto, y su botón Parar, que detuvo el servicio y liberó la salida. El emulador no deja oír los golpes: cómo suenan en un teléfono, y si los dibujos caen con ellos, queda para una prueba en un teléfono de verdad.

## Plataforma

Funciona en Android 10 y posteriores, en cualquier procesador, pues no tiene código nativo. No necesita internet. En Android 13 y posteriores pide, una vez, permiso para mostrar su notificación; si se niega, suena igual. El idioma de la app se elige en Ajustes desde Android 13; antes, sigue al del sistema.

### Licencias

Es software libre, bajo la Licencia Pública General de GNU, versión 3 o posterior. El APK lleva además la biblioteca estándar de Kotlin, bajo la Licencia Apache 2.0, que permite usarla en un programa bajo la GPL 3. Sus textos están en `LICENSES/` y en la app (menú > Licencias); `docs/TERCEROS_es.md` dice lo que se tomó de py-metronome, de py-tuner para Android y de py-slowdown, todos del mismo autor y bajo la GPL 3.

## Ambiente

Fue desarrollado en noviembre de 2026 en Fedora Linux, con el SDK de Android, Gradle y su emulador. El código está en GitHub (https://github.com/nivaca/py-metronome-android) y en Codeberg (https://codeberg.org/nivaca/py-metronome-android), y cada versión publica allí su APK firmado, con su firma OpenPGP, `SHA256SUMS` y la clave pública; también está en el repositorio de F-Droid del autor (https://nivaca.codeberg.page/fdroid/repo) y se puede seguir con Obtainium. Se instala abriendo el APK en el teléfono, y se compila con `./gradlew assembleRelease` o, para probarlo, `./gradlew installDebug`.

La configuración se guarda en las preferencias de la app, como el mismo JSON del `settings.json` de py-metronome (en el escritorio, `~/.config/py-metronome/settings.json`). El autor, Nicolas Vaughan, recibe comentarios en nicolasvaughan@proton.me.
