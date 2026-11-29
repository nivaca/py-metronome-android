Software libre que usa py-metronome para Android
================================================

*(English: [THIRD-PARTY.md](THIRD-PARTY.md))*

py-metronome para Android es software libre, bajo la Licencia Pública
General de GNU, versión 3 o posterior (GPL-3.0-or-later). Su código es una
traducción a Kotlin de py-metronome 0.1.0, del mismo autor y bajo la misma
licencia. Esta página dice lo que el APK lleva de otros, lo que se tomó de
los otros programas del autor y las herramientas que la compilan, la prueban
y la publican. Las licencias van como identificadores SPDX, tal como las
declara cada proyecto.


Lo que lleva el APK
-------------------

| Software | Versión | Licencia | Derechos | Para qué |
|---|---|---|---|---|
| [Biblioteca estándar de Kotlin](https://kotlinlang.org) | 2.2.10 | Apache-2.0 | © JetBrains s.r.o. y colaboradores de Kotlin | El lenguaje de la app |

La Licencia Apache 2.0 permite usarla en un programa bajo la GPL 3. Su texto
completo, y el de la GPL, están en [`LICENSES/`](../LICENSES) y en la app
(menú > Licencias). Todo lo demás que la app usa (la salida de sonido, la
ventana, el JSON de la configuración) es parte de Android.


Lo que tomó de otros programas
------------------------------

Todos son programas del mismo autor, Nicolas Vaughan, bajo la GPL 3 o
posterior.

| Programa | Lo que se tomó |
|---|---|
| [py-metronome](https://github.com/nivaca/py-metronome) | Todo lo que hace el metrónomo: la pista de golpes puestos en la muestra exacta, los siete sonidos, el tempo marcado a golpes, la configuración con sus nombres y sus valores de fábrica, el refuerzo del volumen, el péndulo y las demás animaciones, las teclas, los colores y los textos en español. Código traducido a Kotlin, y sus pruebas también. |
| [py-tuner para Android](https://github.com/nivaca/py-tuner-android) | La forma de una versión para Android: una ventana sin AndroidX, dibujada en el lienzo de Android, clara u oscura según el teléfono; la configuración guardada como el JSON del escritorio, copiada a él e importada de él; el idioma elegido para la app sola; las licencias mostradas en la app; la compilación (Gradle, R8, la copia del APK firmado a `dist/` con su firma OpenPGP), el programa de las pruebas (`tools/test.sh`), las herramientas de publicación y la receta de F-Droid. Código copiado y adaptado. |
| [py-slowdown](https://github.com/nivaca/py-slowdown) y Slowdown, su versión para Android | Por medio de py-metronome: el golpe de madera de la cuenta previa, la mediana de los intervalos marcados, el ruido débil que mantiene despiertos los auriculares Bluetooth y el refuerzo del volumen. Por medio de py-tuner para Android: las herramientas de publicación (`tools/release.py`, `tools/zenodo.py`, `tools/store_notes.py`, `tools/check_reproducible.py`). Código copiado y adaptado. |

Los nombres italianos del tempo y sus márgenes son los de siempre en la
enseñanza de la música, y los gestos del director son los esquemas de
marcar el compás de siempre; no se usó ningún programa para ellos.


Herramientas que la compilan y la prueban
-----------------------------------------

| Software | Licencia | Para qué |
|---|---|---|
| [Gradle](https://gradle.org) y su envoltorio (`gradle/wrapper/`, en el código) | Apache-2.0 | Compila la app |
| [Complemento de Android para Gradle](https://developer.android.com/build) y el SDK de Android (build-tools, plataforma 36, el emulador) | Apache-2.0 (el SDK, bajo la Android Software Development Kit License) | Compila, reduce (R8), firma y comprueba el APK; lo corre en un emulador |
| [Compilador de Kotlin](https://kotlinlang.org) | Apache-2.0 | Compila la app |
| [JUnit](https://junit.org/junit4/) 4.13.2 | EPL-1.0 | Las pruebas del código en Kotlin |
| [JSON-java](https://github.com/stleary/JSON-java) (org.json) 20250517 | Dominio público | El JSON de la configuración en las pruebas en la JVM (en Android, el sistema tiene el suyo) |
| [Python](https://www.python.org) | PSF-2.0 | Las herramientas de publicación y sus pruebas |
| [GnuPG](https://gnupg.org) | GPL-3.0-or-later | Firma el APK, `SHA256SUMS` y la etiqueta |
| [gh](https://cli.github.com) y [tea](https://gitea.com/gitea/tea) | MIT | Hacen las versiones en GitHub y en Codeberg |
| [fdroidserver](https://gitlab.com/fdroid/fdroidserver) | AGPL-3.0-or-later | Hace el repositorio de F-Droid propio |
| [Inkscape](https://inkscape.org) | GPL-2.0-or-later | Dibuja el icono de las tiendas a partir de su SVG |
