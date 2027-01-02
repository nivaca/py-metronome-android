# Registro de cambios

Los cambios de py-metronome para Android, la versión para Android de
[py-metronome](https://github.com/nivaca/py-metronome). El código está en
[GitHub](https://github.com/nivaca/py-metronome-android).

## 1.4 — 2027-01-01

- El repositorio de F-Droid está ahora en
  `https://nicolasvaughan.org/fdroid/repo`, en GitHub Pages; la dirección
  anterior, en Codeberg, ya no se actualiza. La clave es la misma, pero hay
  que volver a añadirlo en F-Droid.
- `tools/zenodo.py` reúne el depósito en `build/zenodo/` y ya no en
  `dist/`, donde queda solo la versión; `upload --resume` termina un
  borrador cuya subida se cortó y sube solo los archivos que faltan.
- El depósito de Zenodo lleva el código de la etiqueta en un `.zip`
  (`py-metronome-android-VERSIÓN-source.zip`, hecho con `git archive`), con
  su firma, un `SHA256SUMS` firmado y la clave pública; antes era un
  `.tar.gz`. `tools/zenodo.py` sigue aceptando un depósito con `.tar.gz`,
  como los borradores de antes.
- El guion de publicación (`tools/release.py`) pone la etiqueta con
  la dirección de la clave de firma como la de quien etiqueta, para que
  GitHub la muestre como verificada.
- La documentación, revisada en español y en inglés, con comillas “ ” en
  español.

## 1.3 — 2026-12-01

- El código y las versiones están solo en GitHub; el repositorio de Codeberg
  ya no se mantiene al día (el repositorio de F-Droid sigue donde está).

## 1.2 — 2026-11-30

- Un ícono nuevo, el mismo de py-metronome 0.1.1: un péndulo detenido en un
  extremo de su vaivén, con un fantasma tenue en el otro, y debajo cuatro
  pulsos, el primero acentuado. Su versión de un solo color sigue los
  íconos temáticos de Android 13 y posteriores, y la notificación también
  lo muestra.

## 1.1 — 2026-11-29

- Sigue sonando con la pantalla apagada o fuera de la app, con una
  notificación que muestra el tempo y los pulsos y tiene un botón Parar. El
  procesador se mantiene despierto mientras suena, para que ningún golpe
  llegue tarde. Sigue parando al desconectarse los auriculares, y ahora
  también al quitar la app de las recientes. Ajustes > Seguir sonando con
  la pantalla apagada o fuera de la app (encendido por omisión) devuelve el
  comportamiento anterior, que lo detenía al salir de la app.
- En Android 13 y posteriores pide una vez, la primera vez que suena,
  permiso para mostrar esa notificación; si se niega, suena igual.
- Marcar es más grande, y tiene una fila propia debajo de Empezar, en el
  centro.

## 1.0 — 2026-11-29

La primera versión: py-metronome 0.1.0 en Android.

- La pista de golpes de py-metronome, escrita de nuevo en Kotlin: cada golpe
  en su muestra exacta, sin deriva a ningún tempo, y un tempo nuevo contado
  desde el último golpe oído.
- El tempo de 20 a 300 BPM con su nombre italiano, el tempo marcado a
  golpes, de 1 a 16 pulsos por compás, el acento y las subdivisiones en
  corcheas, tresillos o semicorcheas.
- Siete sonidos (madera, caja china, cencerro, claves, hi-hat, pitido,
  clic), el volumen y su refuerzo.
- Los pulsos del compás y una animación: el péndulo, una pelota que rebota,
  un barrido, el progreso del compás, un destello o el gesto del director,
  a tiempo con lo que se oye, también con auriculares Bluetooth.
- El ruido débil que mantiene despiertos los auriculares Bluetooth; la
  pantalla encendida mientras suena; la parada al desconectarse los
  auriculares.
- Las teclas del escritorio, con un teclado.
- La configuración de py-metronome, copiada a él e importada de él.
- En inglés y en español, en vertical y en horizontal.
