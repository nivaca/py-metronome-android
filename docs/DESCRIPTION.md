How py-metronome for Android was made
=====================================

py-metronome for Android is a metronome with accents, subdivisions and tap
tempo, on an Android phone. Nicolas Vaughan made it in November 2026, as
the Android version of py-metronome 0.1.0, his metronome for the desktop
(Python, NumPy and Qt), made the same month: the click track and the sounds
of py-metronome were translated into Kotlin, and the window was written
again for a phone; the current one is 1.4. It follows in everything the
Android version of py-tuner, made a few days before, from which it took its
build, its release and the shape of its window. Here I explain how it was
made, in eight stages.

py-metronome for Android is free software, under the GNU General Public
License, version 3 or later. It carries only the Kotlin standard library
(Apache License 2.0); everything else it uses is part of Android.
`docs/THIRD-PARTY.md` lists it, with the tools that build the app and what
was taken from my other programs.

Nicolas Vaughan is Associate Professor of Literature at the School of Arts
and Humanities of the Universidad de los Andes, Bogotá, Colombia.


1. Kotlin again
---------------

The question of the language had been answered for py-tuner, and the answer
was the same here. py-metronome needs NumPy only to make seven short sounds
and to mix them into the track, and Python with NumPy would have made an APK
of tens of megabytes for a program whose code is a few hundred lines. Its
window, made for a mouse, had to be made again anyway. So everything went to
Kotlin, without native code and without AndroidX, as py-tuner for Android
did: the APK is small and runs on every phone.

The modules were translated one by one, keeping their names, their
constants and their comments: `tempo.py` became `Tempo.kt`, `sounds.py`
`Sounds.kt`, the `Clicker` of `engine.py` `Clicker.kt`, `settings.py`
`Settings.kt`, and the part of `display.py` that the window uses (the keys,
the pendulum's swing, the ball, the bar's progress, the conductor's
pattern) `Display.kt`. What NumPy did in one line became a loop, and
nothing else had to change.

Two details of Python had to be copied on purpose. Python rounds a half to
the even number, and Kotlin's `Math.round` rounds it up; a click whose place
falls exactly between two samples would have gone to another sample than on
the desktop, so the click track rounds with `Math.rint`, which is Python's
rule. And the noise of the click, the hi-hat and the stick of the woodblock
came from NumPy's random generator with a fixed seed; Java's generator gives
other numbers from the same seed. The sounds are therefore not the same
samples as on the desktop, only the same kind of noise, always the same on
every phone. The tests of the sounds, which measure their length, level,
pitch and brightness, do not notice the difference.


2. The output
-------------

On the desktop, PortAudio asks for each block of sound in its own thread
and says when that block will reach the speaker; py-metronome keeps that
pair (the block's first frame and its time) and from it knows, at any
moment, which frame is being heard. Android has no such callback for plain
Java code, so here a thread of audio priority makes blocks of 10 ms and
writes them into an `AudioTrack` in streaming mode. `write()` waits while
the track's buffer is full, so the thread runs ahead of the speaker by the
size of the buffer, 100 ms, as the output latency of the desktop. A new
tempo or sound is therefore heard at most a tenth of a second after it is
chosen, and always on a click, since the click track itself counts a new
tempo from the last click.

What is heard comes from `AudioTrack.getTimestamp`: the frame that left the
speaker and the moment it did, on the system's monotonic clock. The window
asks for it a few times a second and counts the frames between one answer
and the next, and with that frame the same code as on the desktop finds
the last click heard and how far its beat has gone. The timestamp takes
into account the delay of the whole path, Bluetooth headphones included, so
the pendulum reaches its side when the click is heard and not a quarter of
a second before.

The track starts to play only when its buffer is full, so that the first
blocks are not lost while the system wakes the output up, and the 250 ms of
faint noise before the first click, which on the desktop wake Bluetooth
headphones, are kept for the same reason. The track asks for low latency and
uses the output's own sample rate, 48 kHz on most phones, to avoid a
resampling.


3. The window
-------------

The window is laid out as that of py-metronome: the tempo in large digits
with its Italian marking, a bar with − and +, the animation, the beats of
the bar, and then Start and Tap, the beats in a bar, the subdivision, the
sound, the accent and the volume with its boost. The drawings (`Views.kt`)
are those of `gui/window.py`, with the same colours, the accent orange and
the other beats blue, drawn on Android's canvas, light or dark as the phone
is set. The five animations of the desktop that have a panel of their own
(the pendulum, the sweep, the ring of the bar, the flash and the conductor)
are one view here, which draws the one chosen; the bouncing ball, as on the
desktop, lives with the beats.

What the mouse does on the desktop is done with the finger. − and + move the
tempo by one, and held, by ten; the number of the tempo, touched, opens a
box to type it. The help that the desktop shows when the mouse rests on a
control is written under it in Settings. Tap counts when the finger comes
down on the button, with the time of that touch, and not when it lifts,
which comes a variable time later and would make the tapped tempo uneven.

In landscape the window has two columns: the drawings on the left, and the
tempo and the controls on the right, which scroll if they do not fit.
Turning the phone does not restart the window, as Android does by default:
it builds the layout of the new orientation itself, and the clicks go on.
With a keyboard, the keys of the desktop work in the whole window, as
there: Space, the arrows, Page Up and Page Down, T, P, V and D. Android
uses the arrows to move the focus between controls, and Space presses the
control that has it, so the window takes these keys before the controls
see them.


4. When it plays
----------------

A metronome on a phone raises a question that the desktop does not: what
to do when its window is not seen. The answer here is the simplest one, and
the same as py-tuner's with its microphone: it plays while its window is
seen and stops when it is left. It stops in `onStop`, not in `onPause`, so
that it goes on in split screen beside a score, where the window is seen
without the focus. Playing with the screen off would need a foreground
service with its notification; that came in 1.1 (stage 7). Instead, the
screen stays on while it plays, which can be turned off in Settings.

It also stops when the headphones are disconnected, as music players do:
otherwise the clicks of a practice with headphones would suddenly come out
of the speaker. Version 1.0 asks for no permission at all, and the volume
keys of the phone move the volume of media, which is that of the clicks.


5. The settings
---------------

The settings are those of py-metronome, with its names and its values,
kept in the app's preferences as the same JSON as its `settings.json`
(`Store.kt`). Settings > Copy the settings puts them on the clipboard in
that form, and Import settings reads such a file pasted in: what the desktop
has and the phone does not (the output device, the animation of the
terminal, the language) is read without an error and left aside. A value
that is missing or wrong goes back to its default, as on the desktop; the
checks are the same, down to a boolean that does not count as a number and
a boost factor that must be one of the six.

The language is not a setting of its own here: Android 13 and later keep a
language for each app, which Settings changes, as in py-tuner for Android.
The texts of the window are in Android's resources, in English and
Spanish, the Spanish taken from py-metronome's `locale/es.xml`.


6. Building and releasing
-------------------------

The build, the release and the F-Droid recipe were copied from py-tuner for
Android, with their names changed. `./gradlew assembleRelease` shrinks the
app with R8, signs it with the app's own key (a new one, kept out of git)
and copies it to `dist/`, with an OpenPGP signature made with the same key
as py-metronome's packages. `tools/release.py` runs the tests, raises the
version, signs the tag, builds the APK from it, writes and signs
`SHA256SUMS`, checks every signature with only the public key, and only
then publishes on GitHub, in the own F-Droid repository and on Zenodo.
The store texts and the icon are in `fastlane/`; the icon of the app is
that of py-metronome without the square behind it, as Android's
adaptive icons want: since 1.2, a pendulum at one end of its swing, its
ghost at the other and four beats, which replaced a pyramid that was a
thin triangle at the size of a launcher.  A one-colour version, with the
ghost fainter, serves the themed icons, and the notification has its own,
heavier lines.



7. Playing with the screen off
------------------------------

Once 1.0 was out, the first thing missed was what stage 4 had left for
later: a metronome that goes on while the phone lies on the music stand
with its screen off, or while another app shows the score. For that,
version 1.1 moved the playing out of the window. `Engine.kt` holds the one
`Player` of the app, which the window starts, stops and gives its settings
to, and `MetronomeService.kt` is a foreground service of the media-playback
kind, started with the clicks and stopped with them. It shows a
notification with the tempo, its marking and the beats in a bar, and a
Stop button, and it holds a partial wake lock, so that the processor does
not sleep and the thread that writes the clicks is never late; Android's
own mixer would keep it awake too, but not every phone promises that. The
window is now only a view of what plays: when it comes back, it asks the
engine whether the clicks go on, and it is told when they stop elsewhere,
from the notification or because the headphones were disconnected. The
receiver of that event moved to the service, since the window may be gone.
Swiping the app away from the recent ones stops it, as one would expect of
a metronome, and so does the system if it closes the service.

The old behaviour stays as a setting, Keep playing with the screen off or
the app left, on by default: without it, the window stops the clicks in
`onStop`, as in 1.0. On Android 13 and later a notification needs a
permission, asked for once, the first time the metronome plays; refused,
the clicks play on all the same, and Android still lists the service among
the running ones. In the emulator the notification did not appear when the
permission was granted after the service had posted it, since Android does
not show again what was posted before; the window now posts it again as
soon as the permission is given.

The same version made Tap larger and gave it a row of its own, under Start
and in the middle, where a thumb finds it without looking.


8. GitHub only
--------------

I stopped using Codeberg for my programs. From 1.3 the source and the
releases of the app are on GitHub alone, and the copy on Codeberg is no
longer kept up to date. The release script lost its Codeberg steps, which
made a second release there with `tea`, and the README, the About dialog,
the documents and the credits name GitHub only. The own F-Droid repository
did not move: it was still served from Codeberg's pages, and each release
went on putting its APK there. At the end of December 2026 it moved to
GitHub Pages as well, to `https://nicolasvaughan.org/fdroid/repo`, with the
same key; whoever had the old address has to add the new one.


Testing
-------

There are 45 tests in Kotlin, run on the JVM, and 28 in Python. The first
ones are those of py-metronome, translated: the click track without drift
after two thousand beats at four tempi and two sample rates, the same track
whatever the size of the blocks, each click at its sample with silence
between them, the counting of bars, beats and subdivisions, a new tempo
counted from the last click (also when that moment has passed), a shorter
bar that wraps at once, a limited number of bars, the volume, the boost and
its cut, and the faint noise for the headphones; the click heard and how far
its beat has gone at a given moment, also from a subdivision; the seven
sounds at two sample rates, their length, level, start and end, their kinds
told apart, the pitch of the wood and the claves, the modes of the
woodblock, the two tones of the cowbell and the brightness of the hi-hat
(measured with a direct Fourier transform, since there is no NumPy); the
tempo's limits and markings and the tapped tempo; the pendulum, the ball,
the bar's progress and the conductor's patterns; the keys. Others check the
settings (the values that do not serve, the JSON written and read back, the
desktop's `settings.json` read), that every text has its Spanish with the
same parts to fill in, that the lists of the window match those of the
settings, and that the licences of the app and of the documents agree. The
tests in Python check the tools of the release (`tools/zenodo.py`).
`tools/test.sh` runs the two kinds at once.

The app was also run in Android's emulator (Android 16, a phone of 1080 ×
2400): the window in portrait and landscape, light and dark, in English and
Spanish; the clicks started, the pendulum and the beats following them, and
each animation shown in turn with the P key; the phone turned while it
played, with the same audio track going on; and, in 1.0, the track stopped
and released when the app was left. For 1.1, the clicks went on with the
screen off, the audio track running and the wake lock held; the permission
was asked for on the first start; the notification appeared with its text
once it was allowed; and its Stop button ended the service and released the
track, and the window, opened again, showed Start. The emulator has no
speaker to hear: how the clicks sound on a phone, and whether the drawings
fall with them through its speaker and through Bluetooth headphones, was
left for a trial on a real phone.

Without the texts of `LICENSES/`, the documentation and Gradle's wrapper,
py-metronome for Android has 58 files of its own (code, layouts, texts,
build files, the store texts, tests and tools) with about 5,850 lines:
2,080 of Kotlin in the app, 610 in its tests and 2,240 in the tools.
