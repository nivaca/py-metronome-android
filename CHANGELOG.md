# Changelog

All notable changes to py-metronome for Android, the Android version of
[py-metronome](https://github.com/nivaca/py-metronome). The source is on
[GitHub](https://github.com/nivaca/py-metronome-android).

## 1.4 — 2027-01-01

- The F-Droid repository is now at `https://nicolasvaughan.org/fdroid/repo`,
  on GitHub Pages; the old address on Codeberg is no longer updated. Its key
  is the same, but it has to be added again in F-Droid.
- `tools/zenodo.py` collects the deposit in `build/zenodo/`, no longer in
  `dist/`, which keeps only the release; `upload --resume` finishes a
  draft whose upload was cut, and sends only the files that are missing.
- The Zenodo deposit holds the source of the tag as a `.zip`
  (`py-metronome-android-VERSION-source.zip`, made by `git archive`), with
  its signature, a signed `SHA256SUMS` and the public key; before, it was a
  `.tar.gz`. `tools/zenodo.py` still takes a deposit with a `.tar.gz`, as
  older drafts have.
- The release script (`tools/release.py`) makes the tag with
  the address of the signing key as the tagger's, so that GitHub shows
  the tag as verified.
- The documentation was revised, in English and in Spanish: plainer wording,
  no contractions, and curly quotes in the Spanish.

## 1.3 — 2026-12-01

- The source and the releases are on GitHub only; the Codeberg repository
  is no longer kept up to date (the F-Droid repository stays where it is).

## 1.2 — 2026-11-30

- A new icon, the same as py-metronome 0.1.1's: a pendulum caught at one
  end of its swing, with a faint ghost at the other end, and under it four
  beats, the first one accented. Its one-colour version follows the
  themed icons of Android 13 and later, and the notification shows it too.

## 1.1 — 2026-11-29

- It keeps playing with the screen off or the app left, with a
  notification that shows the tempo and the beats and has a Stop button.
  The processor is kept awake while it plays, so that no click is late.
  It still stops when the headphones are disconnected, and now also when
  the app is swiped away from the recent ones. Settings > Keep playing with
  the screen off or the app left (on by default) brings back the former
  behaviour, which stopped it on leaving the app.
- On Android 13 and later, it asks once, the first time it plays, to show
  that notification; refused, it plays on all the same.
- Tap is larger, and has a row of its own under Start, in the middle.

## 1.0 — 2026-11-29

The first version: py-metronome 0.1.0 on Android.

- The click track of py-metronome, written again in Kotlin: each click at
  its exact sample, with no drift at any tempo, and a new tempo counted
  from the last click heard.
- The tempo from 20 to 300 BPM with its Italian marking, tap tempo, 1 to 16
  beats in a bar, an accent, and subdivisions in eighths, triplets or
  sixteenths.
- Seven sounds (wood, woodblock, cowbell, claves, hi-hat, beep, click), the
  volume and its boost.
- The beats of the bar, and an animation: the pendulum, a bouncing ball, a
  sweep, the bar's progress, a flash or a conductor's pattern, in time with
  what is heard, also through Bluetooth headphones.
- The faint noise that keeps Bluetooth headphones awake; the screen kept on
  while it plays; a stop when the headphones are disconnected.
- The keys of the desktop, with a keyboard.
- The settings of py-metronome, copied to it and imported from it.
- In English and Spanish, in portrait and landscape.
