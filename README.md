# Cube Master 3×3

An offline-first Android 3×3 Rubik's Cube helper.

## Features
- Manual sticker entry for all six faces (U, R, F, D, L, B).
- Colour-count and centre-colour checks before solving.
- Kociemba two-phase solver via the WCA TNoodle min2phase library.
- Random scramble generation.
- Guided move-by-move solution with previous/next controls.
- Practice timer.
- Android 6.0+ target (minSdk 23).

## Build an APK
Every push to `main` starts the **Build Android APK** GitHub Actions workflow. You can also start it manually from **Actions → Build Android APK → Run workflow**.

When the run succeeds, open it and download the `Cube-Master-3x3-debug-apk` artifact. Install the APK on your Android phone (you may need to allow installation from your browser/file manager).

## Important
- This build includes manual cube entry and the two-phase solving engine. It does not yet include automatic camera colour scanning or a rendered 3D cube animation.
- Keep the same cube orientation while following the solution notation.
- The solver library is distributed under GPL-3.0. See the WCA TNoodle/min2phase project for its source and license.
