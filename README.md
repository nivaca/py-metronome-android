py-metronome for Android
========================

A metronome with accents, subdivisions and tap tempo, seven sounds and an
animated pendulum (or a bouncing ball, a sweep, the bar's progress, a flash
or a conductor's pattern). It is the Android version of
[py-metronome](https://github.com/nivaca/py-metronome), with the same clicks
written again in Kotlin, and the same settings.

*Leer en español: [README_es.md](README_es.md).*

Each click is placed at its exact sample in the sound that goes to the
speaker, not timed by a clock that the phone may wake late, so the tempo
does not drift at any speed, from 20 to 300 BPM. The drawings follow what
is heard: the app asks the system which sample left the speaker and when,
and shows the beat at that moment, also through Bluetooth headphones,
which delay the sound by a fraction of a second.


Screenshots
-----------

<p>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="120 BPM, playing"></a>
<a href="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="A tapped tempo in 3/4 with eighths, in the dark theme"></a>
</p>


Installing
----------

It needs Android 10 or later. The only permission it asks for, on Android 13
and later, is to show its notification while it plays, which can be
refused; it does not use the internet. The signed APK of each version is in the
[releases on GitHub](https://github.com/nivaca/py-metronome-android/releases).

[![Get it on Obtainium](docs/img/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.nivaca.pymetronome%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fnivaca%2Fpy-metronome-android%22%2C%22author%22%3A%22nivaca%22%2C%22name%22%3A%22py-metronome%22%7D)

With [Obtainium](https://github.com/ImranR98/Obtainium) the phone installs the
newest release and then each new one over the old. The badge adds the app to
Obtainium in one touch, if Obtainium is installed (the link passes through
Obtainium's own redirect page, which has analytics); without it, add the app
in Obtainium by hand, with the address
`https://github.com/nivaca/py-metronome-android`.

It is also in my own F-Droid repository, with the same signed APKs, so each
one updates the other: in F-Droid (or Droid-ify, Neo Store), add the
repository `https://nivaca.codeberg.page/fdroid/repo`, whose key has the
fingerprint `E930B855E234BD2DE4F083D454DA0195549005D91A89309F9A3E5510D71E2E46`;
the page <https://nivaca.codeberg.page/fdroid/> adds it in one touch.


What it does
------------

- The tempo from 20 to 300 BPM, with its Italian marking (Largo, Andante,
  Allegro...): − and + change it by 1 (held, by 10), the bar moves it
  freely, and a touch on the number lets you type it.
- Tap tempo: touch Tap, the large button under Start, with the beat a few
  times. The tempo is the median
  of the last intervals, so one uneven tap does not move it, and a pause of
  two seconds begins a new count. The tap counts when the finger comes
  down, not when it lifts.
- From 1 to 16 beats in a bar, the first one accented (higher and louder)
  or not, and the beat divided into eighths, triplets or sixteenths, with
  a softer click.
- Seven sounds: wood, woodblock, cowbell, claves, hi-hat, beep and click.
- The volume, and a boost (Boost) that multiplies the clicks by ×1.2 to
  ×3, chosen in Settings; where the loudest clicks are cut off, the
  volume's number turns red.
- The beats of the bar as circles, the one heard lit and fading through
  the beat, and the subdivisions as dots; they can be hidden (menu > Show
  the beats).
- One animation: the pendulum of a mechanical metronome, with its weight
  high for a slow tempo and low for a fast one; a ball that bounces from
  beat to beat; a sweep; a ring that fills through the bar; a flash on each
  beat; or the pattern a conductor's hand draws for the bar (menu >
  Animation).
- Every change is heard from the next click; a new tempo counts from the
  last click heard.
- A very faint noise between the clicks keeps Bluetooth headphones awake,
  which otherwise fall silent in silence and swallow the first clicks; it
  can be turned off in Settings.
- It keeps playing with the screen off or the app left, with a
  notification that shows the tempo and has a Stop button; in Settings it
  can be told to stop when you leave it instead. It stops when the
  headphones are disconnected, so that the clicks do not suddenly come out
  of the speaker, and when the app is swiped away from the recent ones.
  While its window is seen, the screen stays on (this too can be turned
  off).
- With a keyboard, the keys of the desktop: Space starts and stops, ← →
  change the tempo, Page Down / Page Up by ten, ↓ ↑ the volume, T taps, P
  goes to the next animation, V turns the boost on or off and D shows or
  hides the beats.
- The settings are those of py-metronome, with the same names and values:
  Settings > Copy the settings puts them on the clipboard as the
  `settings.json` of py-metronome, and Import settings reads that file
  pasted in.
- In English and Spanish, as the phone is set (or as chosen in Settings, on
  Android 13 and later). Portrait and landscape, light and dark.

What py-metronome has and this version doesn't: the terminal interface, the
command line (with its WAV files and its count of bars), and the choice of
a sound card (the phone sends the sound where it should).


Building
--------

It needs a JDK (17 or newer) and the Android SDK with platform 36; there is
no native code. Write the path of the SDK in `local.properties`
(`sdk.dir=/home/me/Android/Sdk`), or set `ANDROID_HOME`. With the phone
connected and USB debugging on:

    ./gradlew installDebug
    adb shell am start -n io.github.nivaca.pymetronome/.MainActivity

`tools/test.sh` runs all the tests at once: those of the Kotlin code, on the
JVM (the click track, the sounds, the tapped tempo, the animations and the
settings, as in py-metronome), and those of the release tools, in Python.


Releases and signing
--------------------

`./gradlew assembleRelease` makes the release APK, shrunk with R8, and copies
it to `dist/py-metronome-android-VERSION.apk`, replacing the older ones
there. It is signed only if the file `keystore.properties` exists in the
root of the project, with the keys `storeFile`, `storePassword`, `keyAlias`
and `keyPassword`; the key and that file are not in git. Without them, the
release APK comes out unsigned, as on F-Droid's build server.

The copy in `dist/` is also signed with OpenPGP, as
`dist/py-metronome-android-VERSION.apk.asc`, when gpg has the secret key of
the project (the same as py-metronome's; its public half is
[GPG-KEY-py-metronome-android.asc](GPG-KEY-py-metronome-android.asc)). The
variable `PY_METRONOME_GPG_KEY` names another key; without the key, the
build says so and leaves only the Android signature. To check a release:

    gpg --import GPG-KEY-py-metronome-android.asc
    gpg --verify py-metronome-android-VERSION.apk.asc py-metronome-android-VERSION.apk
    gpg --verify SHA256SUMS.asc SHA256SUMS && sha256sum -c SHA256SUMS
    apksigner verify --print-certs py-metronome-android-VERSION.apk

The Android certificate's SHA-256 is
`9e81a007acfa401e009a6e220327aab17e0e9ba3a3718b7d2e17939d852a5cd7`.

A new version is published with one command, after writing what is new
under `## Unreleased` in `CHANGELOG.md` and `## Sin publicar` in
`CHANGELOG_es.md`:

    python3 tools/release.py [--version X.Y] [--dry-run] [--yes]

It runs all the tests first, and stops if one fails. It raises
`versionCode` and `versionName` (1.0 to 1.1, unless `--version` says
otherwise; the first time, it releases the version written in
`app/build.gradle.kts`), gives those two sections the version and today's
date, puts the version in `docs/`, and writes the notes for the stores. It
commits (`vX.Y`), signs the tag, and builds the signed APK from the tag, as
F-Droid needs; if the build fails, it undoes the commit and the tag. It
writes `dist/SHA256SUMS` and its signature `SHA256SUMS.asc`, and checks every
signature, and the tag's, as a user would, with only the public key; if one
fails, nothing is published. Then it pushes `main` and the tag to `origin`
(GitHub), makes the release there with the APK,
`SHA256SUMS`, their `.asc` and the public key, with notes taken from the
changelog, puts the APK in my F-Droid repository, and publishes the source
of the tag on Zenodo. It asks before changing anything, and `--dry-run`
only says what it would do. It needs `gh`, `gpg` with the key of the
project, a clean `main` and `keystore.properties`. If it stops after
tagging, running it again publishes what is missing.


F-Droid
-------

The description, the icon, the screenshots and the notes of each version
for F-Droid are in `fastlane/metadata/android/` (in English and Spanish;
the screenshots in English). The build recipe for
F-Droid's own repository is `fdroid/io.github.nivaca.pymetronome.yml`: it
builds the tag `vVERSION` from the folder `app`, and finds new versions by
their tags. `tools/check_reproducible.py [VERSION]` checks, as F-Droid
would, that the tag builds again into the APK of the release, apart from
the signature.


Documentation
-------------

- How it was made: [docs/DESCRIPTION.md](docs/DESCRIPTION.md) (in Spanish,
  [docs/DESCRIPCIÓN_es.md](docs/DESCRIPCIÓN_es.md)).
- The open-source software it uses, and what it took from my other
  programs: [docs/THIRD-PARTY.md](docs/THIRD-PARTY.md).
- The changes of each version: [CHANGELOG.md](CHANGELOG.md).
- How to use the metronome: the manual of py-metronome,
  [MANUAL_en.pdf](https://github.com/nivaca/py-metronome/blob/main/docs/MANUAL_en.pdf),
  tells the same window and settings.


License
-------

py-metronome for Android is free software: you can redistribute it and/or
modify it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or (at your
option) any later version (`GPL-3.0-or-later`; see [LICENSE](LICENSE)).

The APK also carries the [Kotlin standard
library](https://kotlinlang.org) 2.2.10, © JetBrains and contributors, under
the Apache License 2.0. The full texts of both licences are in
[`LICENSES/`](LICENSES), and in the app itself (menu > Licences).

Nicolas Vaughan, nicolasvaughan@proton.me
