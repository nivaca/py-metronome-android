Open-source software used by py-metronome for Android
=====================================================

*(Español: [TERCEROS_es.md](TERCEROS_es.md))*

py-metronome for Android is free software, under the GNU General Public
License, version 3 or later (GPL-3.0-or-later). Its code is a translation
into Kotlin of py-metronome 0.1.0, by the same author and under the same
licence. This page lists what the APK carries from others, what was taken
from the author's other programs, and the tools that build, test and
publish it. Licences are given as SPDX identifiers, as each project
declares them.


What the APK carries
--------------------

| Software | Version | Licence | Copyright | What it is for |
|---|---|---|---|---|
| [Kotlin standard library](https://kotlinlang.org) | 2.2.10 | Apache-2.0 | © JetBrains s.r.o. and Kotlin contributors | The language of the app |

The Apache License 2.0 allows its use in a program under the GPL 3. Its full
text, and that of the GPL, are in [`LICENSES/`](../LICENSES) and in the app
(menu > Licences). Everything else the app uses (the sound output, the
window, the JSON of the settings) is part of Android.


What it took from other programs
--------------------------------

All of these are programs by the same author, Nicolas Vaughan, under the
GPL 3 or later.

| Program | What was taken |
|---|---|
| [py-metronome](https://github.com/nivaca/py-metronome) | Everything the metronome does: the click track placed at the exact sample, the seven sounds, the tapped tempo, the settings with their names and defaults, the volume boost, the pendulum and the other animations, the keys, the colours and the Spanish texts. Code translated into Kotlin; its tests too. |
| [py-tuner for Android](https://github.com/nivaca/py-tuner-android) | The shape of an Android port: a window without AndroidX, drawn on Android's canvas, light or dark as the phone; the settings kept as the desktop's JSON, copied to and imported from it; the language chosen for the app alone; the licences shown in the app; the build (Gradle, R8, the copy of the signed APK to `dist/` with its OpenPGP signature), the test runner (`tools/test.sh`), the release tools and the F-Droid recipe. Code copied and adapted. |
| [py-slowdown](https://github.com/nivaca/py-slowdown) and Slowdown, its Android version | Through py-metronome: the wood click of the count-in, the median of the tapped intervals, the faint noise that keeps Bluetooth headphones awake, the volume boost. Through py-tuner for Android: the release tools (`tools/release.py`, `tools/zenodo.py`, `tools/store_notes.py`, `tools/check_reproducible.py`). Code copied and adapted. |

The Italian tempo markings and their ranges are the usual ones of music
teaching, and the conductor's patterns are the usual beating patterns; no
program was used for them.


Tools that build and test it
----------------------------

| Software | Licence | What for |
|---|---|---|
| [Gradle](https://gradle.org) and its wrapper (`gradle/wrapper/`, in the source) | Apache-2.0 | Builds the app |
| [Android Gradle Plugin](https://developer.android.com/build) and the Android SDK (build-tools, platform 36, the emulator) | Apache-2.0 (the SDK under the Android Software Development Kit License) | Builds, shrinks (R8), signs and checks the APK; runs it in an emulator |
| [Kotlin compiler](https://kotlinlang.org) | Apache-2.0 | Compiles the app |
| [JUnit](https://junit.org/junit4/) 4.13.2 | EPL-1.0 | The tests of the Kotlin code |
| [JSON-java](https://github.com/stleary/JSON-java) (org.json) 20250517 | Public Domain | The JSON of the settings in the tests on the JVM (on Android, the system has its own) |
| [Python](https://www.python.org) | PSF-2.0 | The tools of the release and their tests |
| [GnuPG](https://gnupg.org) | GPL-3.0-or-later | Signs the APK, `SHA256SUMS` and the tag |
| [gh](https://cli.github.com) and [tea](https://gitea.com/gitea/tea) | MIT | Make the releases on GitHub and Codeberg |
| [fdroidserver](https://gitlab.com/fdroid/fdroidserver) | AGPL-3.0-or-later | Makes the own F-Droid repository |
| [Inkscape](https://inkscape.org) | GPL-2.0-or-later | Draws the icon of the stores from its SVG |
