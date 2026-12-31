<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="DARK-PLAYER App Icon" />

# DARK-PLAYER (`DarkMusic`)

**One UI AMOLED & Cyan native Android local music player powered by a 64-bit IEEE-754 Double Media3 DSP engine, 100%–500% distortion-free Volume Booster, full-screen animated lyrics, kinetic Text Banner, offline Music Wrapped, and 220+ customization options.**

[![Release v5.0](https://img.shields.io/badge/Release-v5.0-00E5FF?style=for-the-badge&logo=github&logoColor=000000)](https://github.com/abhishekdpandey18/DarkMusic/releases/tag/v5.0)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9337)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/abhishekdpandey18/DarkMusic/releases/download/v5.0/DarkMusic-v5.0.apk)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](app/build.gradle.kts)
[![Offline First](https://img.shields.io/badge/Telemetry-Zero%20%2F%20100%25%20Offline-10B981?style=for-the-badge)](#music-wrapped--privacy)

**[Download `DarkMusic-v5.0.apk`](https://github.com/abhishekdpandey18/DarkMusic/releases/download/v5.0/DarkMusic-v5.0.apk)** · **[All Releases](https://github.com/abhishekdpandey18/DarkMusic/releases)** · **[Build from Source](#building-from-source)**

</div>

---

## Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/01_library.png" alt="Library & Demo Pack" width="205" /><br />
      <sub><b>Library &amp; Mini-Player</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/02_now_playing.png" alt="Now Playing Screen" width="205" /><br />
      <sub><b>Now Playing &amp; Liner Notes</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/08_vinyl_player.png" alt="Circular Vinyl Mode" width="205" /><br />
      <sub><b>Circular Vinyl Deck</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/03_lyrics.png" alt="Synced Bilingual Lyrics" width="205" /><br />
      <sub><b>Synced Bilingual Lyrics</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/04_equalizer.png" alt="64-bit DSP & Equalizer" width="205" /><br />
      <sub><b>64-bit DSP &amp; Equalizer</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/09_volume_booster.png" alt="Volume Booster 100-500%" width="205" /><br />
      <sub><b>Volume Booster (100%–500%)</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/10_fullscreen_lyrics.png" alt="Full-Screen Animated Lyrics" width="205" /><br />
      <sub><b>Full-Screen Kinetic Lyrics</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/11_text_banner.png" alt="Text Banner Say-It-Loud Mode" width="205" /><br />
      <sub><b>Text Banner (Say-It-Loud)</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/05_settings.png" alt="One UI AMOLED Settings Hub" width="205" /><br />
      <sub><b>One UI Settings Hub</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/12_pro_customization.png" alt="100 Pro Customizations" width="205" /><br />
      <sub><b>100 Pro Customizations</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/06_wrapped.png" alt="Listening Stats & Wrapped" width="205" /><br />
      <sub><b>Music Wrapped (Offline)</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/07_wrapped_story.png" alt="Wrapped Story Mode" width="205" /><br />
      <sub><b>Wrapped Story Mode</b></sub>
    </td>
  </tr>
</table>

---

## Highlights in `v5.0`

- **One UI AMOLED & Cyan Refresh**: Pitch-black `#000000` AMOLED surfaces with `#00E5FF` Cyan accents, redesigned adaptive app icon, and critically-damped One UI spring physics + Predictive Back gestures (`OneUiMotion`).
- **100%–500% Distortion-Free Volume Booster**: `LoudnessEnhancer` paired with an API 28+ `DynamicsProcessing` 3-band compressor and `-1 dBFS` brickwall limiter (`VolumeBoosterEngine`), presets (*Normal*, *Voice 180%*, *Cinema 250%*, *Max Safe 350%*, *Turbo 500%*), and optional global session mode.
- **Full-Screen Animated Lyrics**: Distraction-free AMOLED canvas (`FullScreenLyricsScreen`) with *Synced Karaoke Glow*, *Wave Bounce*, and *Typewriter Pulse* typography, plus split-screen landscape HUD mode.
- **Text Banner (Say-It-Loud Mode)**: Standalone glowing marquee, neon wave, and LED dot-matrix sign (`TextBannerScreen` + `KineticTextEngine`) with portrait/landscape lock, mirror flip, and saved phrases.
- **Landscape Dual-Pane & Adaptive Layouts**: Split-screen Library + Player Preview (`LandscapeOneUiSplitLayout`) and two-pane Landscape Now Playing (`NowPlayingLandscapePane`) with customizable split ratios, rotation lock, and expansion choreography.
- **Custom Notification Player & Launcher Icon Switcher**: Reorderable notification actions (*Shuffle*, *Prev*, *Play/Pause*, *Next*, *Favorite*, *Boost*, *Close*) with custom compact/expanded layouts (`NotificationPlayerManager`) and 4 switchable launcher icons (*One UI Dark*, *AMOLED Pulse*, *Titanium*, *Crimson Vinyl*).
- **220+ Searchable Customization Options**: 8 One UI Settings menus plus a dedicated 100-option Pro Customization screen (`SettingsProCustomizationScreen`) across 10 categories.

---

## Features

### 64-Bit Audiophile DSP & Volume Booster
Implemented in [`PowerampDspAudioProcessor`](app/src/main/java/com/example/audio/PowerampDspAudioProcessor.kt) and [`VolumeBoosterEngine`](app/src/main/java/com/example/audio/VolumeBoosterEngine.kt) on top of Media3 ExoPlayer's `DefaultAudioSink`:
- **End-to-end 64-bit IEEE-754 Double math** for `PCM_16`, `PCM_24`, `PCM_32`, and `PCM_FLOAT` with zero per-frame allocations.
- **Pure Direct Bypass** toggle for instant A/B comparison against untouched ExoPlayer output (automatically pauses player-session boost).
- **Multi-mode Equalizer**: `5-Band`, `10-Band`, `15-Band`, `31-Band`, `32-Band` graphic EQ + **Parametric EQ** (`Peak`, `Low Shelf`, `High Shelf`, `Low Pass`, `High Pass`, `Band Pass`) with **Independent L/R Channel EQ** and live response curve.
- **AutoEq & Auto-Rules**: Import AutoEq profiles or use built-in targets (*Harman Target*, *Sony WH-1000XM4*), plus automatic rules per output device, genre, album, or track.
- **Spatial & Dynamics Stage**: Rotary Bass/Treble shelves, Preamp, sub-120 Hz mono-safe M/S Stereo Width, 700 Hz / 275 µs Crossfeed, DC-blocked Tube Warmth, Reverb presets (*Small Room*, *Studio*, *Concert Hall*, *Arena*, *Warm Plate*), Lookahead True-Peak Limiter (`-0.3 dBFS` ceiling), TPDF / Noise-Shaped dithering, and peak-capped ReplayGain.
- **Signal Path & Fidelity Inspector**: Real-time source codec/bit-depth/sample-rate, headroom/gain-reduction telemetry, overload counters, and USB DAC detection (`UsbDacMonitor`).

### Library, Playback & Offline Demo Pack
- **Bundled Offline Demo Pack** (`DemoMusicCatalog`): 4 offline synthesized stereo WAV tracks (*Midnight Coffee*, *Neon Pulse*, *Golden Hour Acoustic*, *Deep Orbit*) with cover art, liner notes, and synced lyrics ready out of the box.
- **Local Library & Formats**: MediaStore + Storage Access Framework (SAF) folder scanning, `.cue` sheet parsing (`CueSheetParser`), and M3U/PLS playlist import/export (`PlaylistPortability`).
- **Playback Modes**: Background `MediaSessionService`, Bluetooth/headset button handling, A-B Loop, Focus/Sleep Timer, Driving Mode, Desk Clock Stand Mode, Interactive Cover Art Double-Tap Zones (`CoverArtGestureOverlay`), and optional Lock Screen Player card.

### Synced Lyrics, Skins & Personalization
- **Synced & Word-Level Lyrics**: Inline `ExpressiveLyricsView` and immersive `FullScreenLyricsScreen` with ±50 ms sync offset tuning and shareable Lyric Quote card export (`LyricQuoteExporter`).
- **Skins & Visualizers**: `Rounded Square`, `Edge-to-Edge`, `Circular Vinyl` (33⅓ / 45 RPM), `Compact`, and physical deck skins (`Cassette`, `Walkman`, `CD Jewel`), plus Edge Glow, Spectrum Bars, Milkdrop Wave, and HUD Waveform visualizers.
- **8 One UI Settings Menus + 100 Pro Customizations**:
  1. *Appearance* — AMOLED/Light/Dark/Color-blind palettes, gallery backdrop blur & contrast guard, custom fonts, 4 switchable launcher icons, saved skin slots
  2. *Now Playing* — Portrait & Landscape split layouts, vinyl RPM, waveform seekbar, play button shapes, visualizers
  3. *Navigation* — Docked Pill / Full-Width / Floating Glass mini-player, tab order & startup rules
  4. *Library* — Grid columns, thumbnail shapes, duration/size filters, smart rules, trash bin
  5. *Audio & Equalizer* — Graphic/Parametric EQ, Volume Booster (100%–500%), AutoEq, DVC, reverb, ReplayGain, crossfade
  6. *Gestures & Hardware* — Cover art double-tap zones, swipe map, pocket-safe shake-to-skip, headset click actions, custom notification studio
  7. *Lyrics & Tags* — Full-screen kinetic presets, tag/lyrics editor, opt-in artwork downloader, CUE & playlist tools
  8. *System & Backup* — RAM profile (`2–3 GB`, `4–6 GB`, `8+ GB`), cache cleaner, diagnostics, JSON backup/restore
  - **More Customization (100 Pro Options)**: Categorized across *Playback*, *Audio*, *Visuals*, *Controls*, *Library*, *Search*, *Lyrics*, *Gestures*, *Notify*, and *System*.

### Music Wrapped & Privacy
- **100% Offline Listening Insights**: Track play sessions locally in Room (`PlaySessionTracker` + `WrappedRepository`) with **zero cloud telemetry**.
- **Recaps & Exports**: Filter by Month, Year, All-Time, or Custom date range, replay in **Story Mode** (`WrappedStoryScreen`), mask numbers with Privacy Blur, and export WCAG-checked share cards (`WrappedCardExporter`).

### System Integration
- **Jetpack Glance Home Widget** (`DarkPlayerWidget`) with customizable theme, transparency, corner radius, and layout.
- **Custom Notification Player** (`NotificationPlayerManager`) supporting System `MediaStyle`, Custom One UI compact/expanded bars, or Auto Hybrid mode.
- **Quick Settings Tile & Automation**: Quick Settings tile (`PlaybackQuickTileService`), launcher shortcuts (`Play Music`, `Search`, `Wrapped`), and internal broadcast actions (`AutomationReceiver`) for Tasker/MacroDroid workflows.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Build | Kotlin `2.4.21` · Android Gradle Plugin `9.1.1` · Gradle `9.3.1` · KSP `2.3.14` |
| UI & Theming | Jetpack Compose (`2026.06.01` BOM) · Material 3 · Dynamic Palette KTX · Adaptive WindowSizeClass |
| Audio & Media | AndroidX Media3 (`1.11.1` ExoPlayer, MediaSession, Common) · Custom 64-bit `AudioProcessor` · `LoudnessEnhancer` / `DynamicsProcessing` |
| Persistence | Room (`2.7.0`) · Preferences DataStore (`1.1.7`) |
| Images & Widget | Coil Compose (`2.7.0`) · Jetpack Glance (`1.1.1`) |
| Testing | JUnit 4 · Coroutines Test · Robolectric (`4.16.1`) · Compose UI Test |
| SDK Targets | `minSdk 24` · `targetSdk 37` · `compileSdk 37` |

<details>
<summary><b>Project Structure</b></summary>

```text
app/src/main/java/com/example/
├── audio/      # 64-bit DSP processor, VolumeBoosterEngine, waveform decoder, USB DAC & route monitors, automation
├── data/       # Room DB/DAOs, DataStore preferences, MediaStore/SAF scanners, CUE/LRC/playlist parsers, backup
├── domain/     # Immutable models for tracks, DSP configs, skins, studio/experience/pro options & Wrapped
├── service/    # Media3 MediaSessionService, NotificationPlayerManager & Quick Settings TileService
├── ui/         # Compose screens, HUD/landscape panes, kinetic lyrics/banner, physical decks, themes, launcher icon switcher
└── widget/     # Jetpack Glance home screen widget & broadcast receiver
```

</details>

---

## Installation

### Option 1: Install Prebuilt APK
1. Download **[DarkMusic-v5.0.apk](https://github.com/abhishekdpandey18/DarkMusic/releases/download/v5.0/DarkMusic-v5.0.apk)** from the [v5.0 Release](https://github.com/abhishekdpandey18/DarkMusic/releases/tag/v5.0).
2. Open the APK on Android 7.0+ (API 24+) and allow installation from unknown sources if prompted.

### Option 2: Building from Source

#### Prerequisites
- **JDK 11+** (verified with OpenJDK 25)
- **Android SDK** (`platforms/android-37.0`, `build-tools/36.0.0` or `37.0.0`)
- A local `debug.keystore` at the repository root (gitignored; required by the `debugConfig` signing block in [`app/build.gradle.kts`](app/build.gradle.kts))

#### Steps
```bash
# 1. Clone the repository
git clone https://github.com/abhishekdpandey18/DarkMusic.git
cd DarkMusic

# 2. Point Gradle to your Android SDK (if ANDROID_HOME is not set)
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

# 3. Generate debug.keystore if not already present
keytool -genkeypair -v -keystore debug.keystore \
  -storepass android -alias androiddebugkey -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

# 4. Build the debug APK and run unit tests
./gradlew assembleDebug testDebugUnitTest
```

The built APK is saved at `app/build/outputs/apk/debug/app-debug.apk`.
