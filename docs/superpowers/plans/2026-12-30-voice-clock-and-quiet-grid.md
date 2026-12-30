# Voice Clock and Quiet Grid Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The rings inside the equaliser show the parts of the second and the voice so far, and turn with the speech; the grid is quiet until touched; the skin is on by default.

**Architecture:** All new behaviour is pure Kotlin in small classes (`GridLight`, `VoiceTrace`, `VoiceTurn`, `secondArc`) tested on the JVM. `VoiceLayer` is split: it scales and asks its parts to draw, and each part draws one thing. The layers, the surface and the threads keep their interfaces.

**Tech Stack:** Kotlin 2.5.0, plain Android views, kotlin.test. No new dependency.

**Spec:** `docs/superpowers/specs/2026-12-30-trackpad-skin-design.md`

## Global Constraints

- SOLID: one responsibility for each class; depend on small interfaces; one view does not leak into another; no repeated code; no unused code.
- New code is in package `io.github.dizag.trackpad.skin`, which imports nothing from `ui`. `core`, `bluetooth` and `ui/panel` never refer to it.
- The skin never makes the screen's thread, the core thread or the microphone thread wait. No lock is shared with them.
- With the background plain and the voice off there is no skin thread, no surface, and no copy of the sound.
- `step` and `draw` allocate nothing while a recording goes on, except the piece of sound that is copied already.
- Sound stays in memory. No new permission.
- Every number lives in `SkinConfig`, in dp and rates per second. `SkinConfig` has no value that nobody reads.
- minSdk 29. Code, comments, docs and commits in English.
- Tests first. No task pushes. No implementer touches the phone.

## Review Focus

- **The button is let go and pressed again while the old rings still fade:** the new recording starts with an empty trace and from zero (Task 2).
- **Frames that come late or are skipped:** the seconds stay those of the clock (Task 2).
- **A finger held still, then lifted:** drawing stops when the grid is bright, and again when it is quiet (Task 1).
- **Long steady speech or steady noise:** the rings keep one direction (Task 3).
- **A user who chose "Plain" or voice off before this version:** the choice stays (Task 1).

### Task 1: A quiet grid, and the skin on by default

**Files:**
- Create: `skin/GridLight.kt`; Test: `skin/GridLightTest.kt`
- Modify: `skin/SkinConfig.kt`, `skin/GridLayer.kt`, `skin/SkinSettings.kt`
- Modify tests that assume the old defaults: `SkinLooksTest`, `PreferencesSkinSettingsStoreTest`, and `app/src/androidTest` if any does
- Modify: `README.md`, `docs/architecture.md`, `docs/device-check.md`, `docs/latency.md` wherever they state a default or how the grid looks at rest

**Interfaces:**
- Produces: `class GridLight(config: SkinConfig) { val opacity: Float; fun step(touched: Boolean, seconds: Float): Boolean }`
- `SkinConfig`: `gridAtRest = 0.3f`, `litRate = 6f`, `quietRate = 2.5f`, `restLight = 0.004f`

- [ ] **Step 1: Failing tests** in `GridLightTest`:
  - new: `opacity == 0.3f`, and `step(false, FRAME)` is false;
  - touched for one frame: `opacity == between(0.3f, 1f, ease(0f, 1f, 6f, FRAME))`, returns true;
  - touched for 5 s: `opacity == 1f` exactly and `step` returns false;
  - lifted then: one frame later still above 0.95; after 5 s `opacity == 0.3f` exactly and `step` returns false;
  - `SkinSettings()` is `SkinSettings(Background.HEXAGONS, showVoice = true)`; an empty store gives the same; a stored `PLAIN` with the voice off is read back as such.
- [ ] **Step 2:** Run `./gradlew --offline :app:testDebugUnitTest`; expect these to fail.
- [ ] **Step 3: Implement.** `GridLight` eases a share of 0..1 with `ease`, by `litRate` up and `quietRate` down, and takes the target itself once within `restLight`. In `GridLayer.step` the opacity is `light.opacity * (1 - config.gridDimming * moment.voice)`, and the layer moves while the wave or the light does. Change the two defaults in `SkinSettings`.
- [ ] **Step 4:** Run the tests again; expect all to pass. Update the docs; add a row for the quiet grid to "The look of the trackpad" in `docs/device-check.md`, as open.
- [ ] **Step 5:** Commit `feat: a quiet grid that brightens when touched, on by default`.

### Task 2: The parts of the second and the trace of the voice

**Files:**
- Create: `skin/Recorded.kt`, `skin/VoiceTrace.kt`, `skin/SecondArc.kt`, `skin/VoiceState.kt`, `skin/VoicePart.kt`, `skin/VoiceBars.kt`, `skin/SecondRing.kt`, `skin/TraceRing.kt`, `skin/BarSize.kt`
- Modify: `skin/LatestSound.kt`, `skin/VoiceBands.kt`, `skin/VoiceLayer.kt`, `skin/VoiceShape.kt`, `skin/SkinConfig.kt`, `skin/Skin.kt`, `core/.../dictation/Recording.kt`
- Test: one for each pure class; `LatestSoundTest`, `VoiceBandsTest`, `VoiceShapeTest` follow the changes
- Modify: `docs/architecture.md`, `docs/device-check.md`, `README.md` where they describe the circles

**Interfaces:**
- `core`: the limit of a recording becomes a public constant beside `SAMPLE_RATE`: `const val LONGEST_RECORDING_MS = 60_000L`, read by `Recording`.
- `class Recorded(private val nanos: () -> Long) { val seconds: Float }`: the time since it was made. One for each recording; its identity tells recordings apart. It holds no sound.
- `LatestSound(wanted, wake, nanos: () -> Long = System::nanoTime)`; `val recorded: Recorded?` is null when nothing records; `recording` stays.
- `VoiceBands.loudness: Float`: 0..1 of the newest piece, not eased; 0 after `silence()`.
- `class VoiceTrace(config) { val heights: FloatArray; fun clear(); fun hear(second: Int, loudness: Float); fun step(seconds: Float) }`
- `class Arc(var from: Float, var share: Float)` and `fun secondArc(seconds: Float, into: Arc)`, in turns of a circle.
- `class VoiceState(sound: LatestSound, config: SkinConfig) { val bands: VoiceBands; val trace: VoiceTrace; val seconds: Float; fun step(seconds: Float) }`: everything the parts show; no Android.
- `interface VoicePart { fun draw(canvas: Canvas, voice: Float) }`, implemented by `VoiceBars`, `SecondRing`, `TraceRing`. They draw around the origin and do not know each other.
- `class BarSize(config) { fun length(height: Float): Float; fun thickness(height: Float): Float }`, moved out of `VoiceShape`, which keeps only `scale`.
- `SkinConfig`: `Ring`, `rings`, `ringShade`, `ringShadeSwell` go. New: `traceSeconds = (LONGEST_RECORDING_MS / 1000).toInt()`; `traceRadius 24`, `traceShortest 1.5`, `traceLongest 30`, `traceThickness 1.4`, `traceOpacity 0.9`, `traceShade 0.3`, `traceShadeSwell 0.6`; `secondRadius 63`, `secondThickness 2`, `secondOpacity 0.95`; `trackThickness 1`, `trackOpacity 0.6` (the quiet circle under the arc and the lines of seconds to come).

- [ ] **Step 1: Failing tests:**
  - `secondArc`: 0 → from 0, share 0; 0.25 → 0, 0.25; 1.0 → 0, 1; 1.25 → 0.25, 0.75; 2.0 → 0, 0; just before and just after a whole second the drawn arc differs by less than 0.01 of a turn.
  - `Recorded`: with a fake clock, 1.5e9 ns later `seconds == 1.5f`.
  - `LatestSound`: `recorded` is null before, one object during, null after `closed()` and after `clear()`; another recording gives another object; a late `closed()` of the first keeps the second.
  - `VoiceTrace`: a quieter piece in the same second does not lower the line; each second has its own; a second past the last goes to the last; heights come smoothly by `riseRate`; `clear()` empties at once.
  - `VoiceState`: loud pieces in second 0, silence in second 1, loud in second 2 → heights high, 0, high; after the recording ends `seconds` and the trace stay as they were; a new recording, also one that starts between two steps, starts with an empty trace and the new time; two steps 3 s of clock apart but with `seconds = 0.05` still give 3 s.
- [ ] **Step 2:** Run the tests; expect them to fail.
- [ ] **Step 3: Implement.** `VoiceState.step` does what `VoiceLayer.step` did for the sound, and clears the trace when `sound.recorded` is another object than last time. The loudness goes to the trace only while recording. Angles start at the top and grow clockwise. The line of second `i` is at `(i + 0.5) / traceSeconds` of a turn. A line up to the present second has shade `shades.of(traceShade + traceShadeSwell * height)` and `traceOpacity`; a later one has `traceShortest`, `quietColor` and `trackOpacity`. The arc has `middleColor`, its circle `quietColor`. `VoiceLayer` keeps the scale, the middle and the list of parts.
- [ ] **Step 4:** Run `:core:jvmTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`; expect all to pass with no warning. Update the docs.
- [ ] **Step 5:** Commit `feat: the rings show the second and the voice so far`.

### Task 3: The rings turn with the speech

**Files:**
- Create: `skin/VoiceTurn.kt`; Test: `skin/VoiceTurnTest.kt`
- Modify: `skin/VoiceState.kt`, `skin/SecondRing.kt`, `skin/TraceRing.kt`, `skin/SkinConfig.kt`, `docs/device-check.md`, `docs/architecture.md`

**Interfaces:**
- `class VoiceTurn(config) { val turned: Float; val traceTurned: Float; fun step(level: Float, turning: Boolean, seconds: Float) }`, `turned` in radians.
- `VoiceState.turn: VoiceTurn`, stepped with `bands.level` and whether something records.
- `SkinConfig`: `turnSpeed 0.35`, `turnRate 5`, `traceTurn -0.8` (the turn of the trace, in turns of the other ring), `usualRate 4`, `wordJump 0.2`, `turnPause 0.5` (seconds).

- [ ] **Step 1: Failing tests** in `VoiceTurnTest`, at 60 steps a second:
  - not turning: `turned` stays 0;
  - level 0 for 2 s: speed settles at 0.35 rad/s within 1%;
  - from 0 to 0.8 after a pause: the direction changes, no step changes the speed by more than `2 * 0.35 * (1 - wayLeft(5, FRAME))`;
  - level 0.8 held for 10 s: one change only;
  - level swinging 0.75..0.85 five times a second: one change only;
  - 0.35, then 0.9 without a pause: changes again, if 0.5 s have passed;
  - pulses 0/0.8 every 0.1 s for 3 s: changes at least 0.5 s apart;
  - `turning` false: comes to a stop;
  - after hours of turning `turned` stays within one turn of 0 for the ring and the trace is still drawn without a jump.
- [ ] **Step 2:** Run the tests; expect them to fail.
- [ ] **Step 3: Implement.** `usual` eases towards the level by `usualRate`. A change needs: level above `usual` by more than `wordJump`; `turnPause` has passed since the last change. By then `usual` has made up all but 0.135 of any jump, less than `wordJump`, so one jump is one change. The first word may change it at once. The speed eases towards the direction times `turnSpeed` by `turnRate`, towards 0 when not turning. Since the trace turns by `traceTurn` times `turned`, wrapping one angle would make the other jump: keep `turned` for the ring and `traceTurned` for the trace, each wrapped by itself.
- [ ] **Step 4:** Run everything as in Task 2 and `:app:assembleRelease :app:compileDebugAndroidTestKotlin :core:compileKotlinIosSimulatorArm64`; expect success. Add open rows for the rings to `docs/device-check.md`.
- [ ] **Step 5:** Commit `feat: the rings turn with the speech`.

After the final review, steps 2 to 5 of Task 6 in `2026-12-30-trackpad-skin.md` are done on the phone with this version.
