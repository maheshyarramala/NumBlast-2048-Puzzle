# NumBlast: 2048 Puzzle

An Android Jetpack Compose rewrite of the imported `maheshyarramala/2048` Next.js game, styled with a cosmic midnight jewel-block aesthetic, selectable board sizes, and rich 60fps gameplay animations.

## Features

- Selectable **3×3**, **4×4**, **5×5**, and **6×6** boards with swipe gestures and hardware keyboard arrow / WASD controls
- Vibrant 3D-beveled jewel tiles with a floating **golden crown** on the highest tile
- **Rich animations**: spring slide & overshoot, translucent slide motion trails, starburst confetti bursts, floating `+score` popups, dynamic celebration callouts (`NICE!`, `BOOM!`, `AWESOME!`, `EPIC!`, `DOUBLE!`, `TRIPLE!`, and more), and micro screen shake
- **Power-Up Dock**:
  - **Hammer** — flying green-and-gold mallet arcs from the dock to smash and shatter any block into debris shards
  - **Swap** — select any two blocks to swap positions with twin curved animated arrows
  - **Undo** — revert the previous move (up to 10 steps)
  - **Restart** — start a fresh board after confirmation
- Persistent per-size **Best Score** trophy and **Coins** earned automatically from merges (plus starter coins to try power-ups immediately)
- Win celebration with **Keep playing** or **Play again** options, plus clean Game Over overlay

## Tech Stack

- Kotlin + Jetpack Compose + Material 3
- MVVM (`GameViewModel` + `StateFlow` + `GameReducer`)
- Custom Compose `Canvas` animations & vector icons
- Bundled local Google Fonts (`Fredoka`, `Plus Jakarta Sans`)
- Edge-to-edge layout with safe window insets
