py-metronome para Android
=========================

Un metrónomo con acentos, subdivisiones y tempo marcado a golpes, siete
sonidos y un péndulo animado (o una pelota que rebota, un barrido, el
progreso del compás, un destello o el gesto del director). Es la versión
para Android de [py-metronome](https://github.com/nivaca/py-metronome): los
mismos golpes, escritos de nuevo en Kotlin, y la misma configuración.

*Read in English: [README.md](README.md).*

Cada golpe se pone en su muestra exacta dentro del sonido que va al
altavoz; no lo marca un reloj que el teléfono pueda despertar tarde, así que
el tempo no se desvía a ninguna velocidad, de 20 a 300 BPM. Los dibujos
siguen lo que se oye: la app pregunta al sistema qué muestra salió por el
altavoz y cuándo, y muestra el pulso de ese momento, también con auriculares
Bluetooth, que retrasan el sonido una fracción de segundo.


Capturas de pantalla
--------------------

<p>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="120 BPM, sonando"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Un tempo marcado a golpes en 3/4 con corcheas, en el tema oscuro"></a>
</p>


Instalación
-----------

Pide Android 10 o posterior. El único permiso que pide, en Android 13 y
posteriores, es el de mostrar su notificación mientras suena, que se puede
negar; no usa internet. El
APK firmado de cada versión está en las
[publicaciones de GitHub](https://github.com/nivaca/py-metronome-android/releases).

[![Obtenerlo con Obtainium](docs/img/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.nivaca.pymetronome%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fnivaca%2Fpy-metronome-android%22%2C%22author%22%3A%22nivaca%22%2C%22name%22%3A%22py-metronome%22%7D)

Con [Obtainium](https://github.com/ImranR98/Obtainium) el teléfono instala la
versión más nueva y después cada nueva sobre la anterior. La insignia añade
la app a Obtainium con un toque, si Obtainium está instalado (el enlace pasa
por la página de redirección del propio Obtainium, que tiene analítica); sin
ella, se añade a mano en Obtainium con la dirección
`https://github.com/nivaca/py-metronome-android`.

También está en mi propio repositorio de F-Droid, con los mismos APK
firmados, de modo que cada uno actualiza al otro: en F-Droid (o Droid-ify,
Neo Store), añada el repositorio `https://nivaca.codeberg.page/fdroid/repo`,
cuya clave tiene la huella
`E930B855E234BD2DE4F083D454DA0195549005D91A89309F9A3E5510D71E2E46`; la página
<https://nivaca.codeberg.page/fdroid/> lo añade con un toque.


Qué hace
--------

- El tempo de 20 a 300 BPM, con su nombre italiano (Largo, Andante,
  Allegro...): − y + lo cambian de uno en uno (mantenidos, de diez en diez),
  la barra lo mueve libremente, y un toque en el número deja escribirlo.
- El tempo marcado a golpes: se toca Marcar con el pulso unas cuantas veces.
  El tempo es la mediana de los últimos intervalos, para que un golpe
  desparejo no lo mueva, y una pausa de dos segundos empieza a contar de
  nuevo. El golpe cuenta al bajar el dedo, no al levantarlo.
- De 1 a 16 pulsos por compás, el primero acentuado (más agudo y más
  fuerte) o no, y el pulso dividido en corcheas, tresillos o semicorcheas,
  con un golpe más suave.
- Siete sonidos: madera, caja china, cencerro, claves, hi-hat, pitido y
  clic.
- El volumen, y un refuerzo (Refuerzo) que multiplica los golpes por ×1,2 a
  ×3, a elegir en Ajustes; donde los golpes más fuertes se recortan, el
  número del volumen se pone rojo.
- Los pulsos del compás como círculos, el que suena encendido y
  apagándose a lo largo del pulso, y las subdivisiones como puntos; se
  pueden ocultar (menú > Mostrar los pulsos).
- Una animación: el péndulo de un metrónomo mecánico, con la pesa arriba
  para un tempo lento y abajo para uno rápido; una pelota que salta de
  pulso en pulso; un barrido; un anillo que se llena a lo largo del compás;
  un destello en cada pulso; o el dibujo que hace la mano del director en
  el compás (menú > Animación).
- Todo cambio se oye desde el golpe siguiente; un tempo nuevo cuenta desde
  el último golpe oído.
- Un ruido muy débil entre los golpes mantiene despiertos los auriculares
  Bluetooth, que de otro modo se apagan en el silencio y se tragan los
  primeros golpes; se puede quitar en Ajustes.
- Sigue sonando con la pantalla apagada o fuera de la app, con una
  notificación que muestra el tempo y tiene un botón Parar; en Ajustes se
  le puede pedir que pare al dejarla. Se detiene al desconectarse los
  auriculares, para que los golpes no salgan de pronto por el altavoz, y al
  quitar la app de las recientes. Mientras se ve su ventana, la pantalla
  sigue encendida (también se puede quitar).
- Con un teclado, las teclas del escritorio: el espacio empieza y para, ←
  → cambian el tempo, Av Pág / Re Pág de diez en diez, ↓ ↑ el volumen, T
  marca, P pasa a la siguiente animación, V enciende o apaga el refuerzo y D
  muestra u oculta los pulsos.
- La configuración es la de py-metronome, con los mismos nombres y valores:
  Ajustes > Copiar la configuración la deja en el portapapeles como el
  `settings.json` de py-metronome, e Importar la configuración lee ese
  archivo pegado.
- En inglés y en español, según el teléfono (o según se elija en Ajustes,
  en Android 13 y posteriores). En vertical y en horizontal, claro y oscuro.

Lo que py-metronome tiene y esta versión no: la interfaz de la terminal, la
línea de comandos (con sus archivos WAV y su cuenta de compases) y la
elección de la tarjeta de sonido (el teléfono manda el sonido adonde toca).


Compilación
-----------

Hace falta un JDK (17 o posterior) y el SDK de Android con la plataforma 36;
no hay código nativo. La ruta del SDK va en `local.properties`
(`sdk.dir=/home/yo/Android/Sdk`), o en `ANDROID_HOME`. Con el teléfono
conectado y la depuración por USB activada:

    ./gradlew installDebug
    adb shell am start -n io.github.nivaca.pymetronome/.MainActivity

`tools/test.sh` corre todas las pruebas a la vez: las del código en Kotlin,
en la JVM (la pista de golpes, los sonidos, el tempo marcado, las animaciones
y la configuración, como en py-metronome), y las de las herramientas de
publicación, en Python.


Versiones y firmas
------------------

`./gradlew assembleRelease` hace el APK de la versión, reducido con R8, y lo
copia a `dist/py-metronome-android-VERSIÓN.apk`, en lugar de los anteriores. Solo
sale firmado si existe el archivo `keystore.properties` en la raíz del
proyecto, con las claves `storeFile`, `storePassword`, `keyAlias` y
`keyPassword`; la clave y ese archivo no están en git. Sin ellos, el APK sale
sin firmar, como en el servidor de compilación de F-Droid.

La copia de `dist/` también va firmada con OpenPGP, como
`dist/py-metronome-android-VERSIÓN.apk.asc`, cuando gpg tiene la clave secreta
del proyecto (la misma de py-metronome; su mitad pública es
[GPG-KEY-py-metronome-android.asc](GPG-KEY-py-metronome-android.asc)). La variable
`PY_METRONOME_GPG_KEY` nombra otra clave; sin la clave, la compilación lo dice y
deja solo la firma de Android. Para comprobar una versión:

    gpg --import GPG-KEY-py-metronome-android.asc
    gpg --verify py-metronome-android-VERSIÓN.apk.asc py-metronome-android-VERSIÓN.apk
    gpg --verify SHA256SUMS.asc SHA256SUMS && sha256sum -c SHA256SUMS
    apksigner verify --print-certs py-metronome-android-VERSIÓN.apk

El SHA-256 del certificado de Android es
`9e81a007acfa401e009a6e220327aab17e0e9ba3a3718b7d2e17939d852a5cd7`.

Una versión nueva se publica con una orden, después de escribir lo nuevo
bajo `## Unreleased` en `CHANGELOG.md` y `## Sin publicar` en
`CHANGELOG_es.md`:

    python3 tools/release.py [--version X.Y] [--dry-run] [--yes]

Primero corre todas las pruebas, y se detiene si una falla. Sube
`versionCode` y `versionName` (de 1.0 a 1.1, salvo que `--version` diga
otra; la primera vez publica la versión escrita en `app/build.gradle.kts`),
pone en esas dos secciones la versión y la fecha de hoy, pone la versión en
`docs/` y escribe las notas para las tiendas. Confirma los cambios (`vX.Y`),
firma la etiqueta y compila el APK firmado desde ella, como pide F-Droid; si
la compilación falla, deshace la confirmación y la etiqueta. Escribe
`dist/SHA256SUMS` y su firma `SHA256SUMS.asc`, y comprueba cada firma, y la
de la etiqueta, como lo haría un usuario, solo con la clave pública; si una
falla, no se publica nada. Después sube `main` y la etiqueta a `origin`
(GitHub), crea allí la versión con el APK,
`SHA256SUMS`, sus `.asc` y la clave pública, con notas tomadas del registro
de cambios, pone el APK en mi repositorio de F-Droid y publica el código de
la etiqueta en Zenodo. Pregunta antes de cambiar nada, y `--dry-run` solo
dice lo que haría. Necesita `gh`, `gpg` con la clave del proyecto, un
`main` limpio y `keystore.properties`. Si se detiene después de etiquetar,
correrlo otra vez publica lo que falte.


F-Droid
-------

La descripción, el icono, las capturas y las notas de cada versión para
F-Droid están en `fastlane/metadata/android/` (en inglés y en español;
las capturas, en inglés). La receta de
compilación para el repositorio de F-Droid es
`fdroid/io.github.nivaca.pymetronome.yml`: compila la etiqueta `vVERSIÓN` desde
la carpeta `app` y encuentra las versiones nuevas por sus etiquetas.
`tools/check_reproducible.py [VERSIÓN]` comprueba, como lo haría F-Droid,
que la etiqueta vuelve a dar el APK de la versión, salvo la firma.


Documentación
-------------

- Cómo se hizo: [docs/DESCRIPCIÓN_es.md](docs/DESCRIPCIÓN_es.md) (en inglés,
  [docs/DESCRIPTION.md](docs/DESCRIPTION.md)).
- El software libre que usa, y lo que tomó de mis otros programas:
  [docs/TERCEROS_es.md](docs/TERCEROS_es.md).
- Los cambios de cada versión: [CHANGELOG_es.md](CHANGELOG_es.md).
- Cómo se usa el metrónomo: el manual de py-metronome,
  [MANUAL_es.pdf](https://github.com/nivaca/py-metronome/blob/main/docs/MANUAL_es.pdf),
  cuenta la misma ventana y la misma configuración.


Licencia
--------

py-metronome para Android es software libre: puede redistribuirlo y modificarlo
según los términos de la Licencia Pública General de GNU publicada por la
Free Software Foundation, en su versión 3 o (a su elección) cualquier
versión posterior (`GPL-3.0-or-later`; véase [LICENSE](LICENSE)).

El APK lleva también la [biblioteca estándar de
Kotlin](https://kotlinlang.org) 2.2.10, © JetBrains y colaboradores, bajo la
Licencia Apache 2.0. Los textos completos de las dos licencias están en
[`LICENSES/`](LICENSES), y en la propia app (menú > Licencias).

Nicolas Vaughan, nicolasvaughan@proton.me
