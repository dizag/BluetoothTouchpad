# Trackpad Skin Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A grid of light blue lines that waves around the finger, and a round equaliser while talking, without slowing the trackpad or the dictation.

**Architecture:** The skin draws on a `SurfaceView` under the transparent `TrackpadView`, from its own low-priority thread. It learns of touches and sound through two decorators that pass everything on first and then leave the newest value in a slot that nobody waits for. Shapes and movement are pure Kotlin; only the layers and the surface know Android.

**Tech Stack:** Kotlin 2.5.0, plain Android views, `Surface.lockHardwareCanvas`, kotlin.test. No new dependency.

**Spec:** `docs/superpowers/specs/2026-12-30-trackpad-skin-design.md`

## Global Constraints

- SOLID: one responsibility for each class; depend on small interfaces; one view does not leak into another; no repeated code.
- New code is in package `io.github.dizag.trackpad.skin` (`app/src/main/kotlin/io/github/dizag/trackpad/skin/`), except the settings store (`storage`) and the settings screen (`ui/settings`). `core`, `bluetooth`, `ui/panel` and `CoreTouchInput` never refer to it.
- The skin never makes the screen's thread, the core thread or the microphone thread wait. No lock is shared with them.
- With the background plain and the voice off (the defaults) there is no skin thread, no surface, and no copy of the sound.
- Sound stays in memory. No new permission, no `INTERNET`.
- All numbers below live in `SkinConfig`. Lengths are in dp; the canvas is scaled once by the density.
- minSdk 29, arm64-v8a only. User texts in English (default), Bulgarian and French. Code, comments and commits in English.
- Tests first. Commits end with `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. No task pushes.
- Every build call: `cd /Users/dizag/BluetoothTouchpad` and `export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/opt/homebrew/share/android-commandlinetools`.
- No implementer touches the phone.

Values from the spec: strength 0.35, radius 80, wave width 0.36 × radius, push factor 1.1, hexagon side 14, 72 bars, bar length 2 to 80, bar thickness 1.3 to 2.8, loudness power 1.5, at most 60 frames a second. Colours: background `#080C12`, quiet `#1E4260`, middle `#7DD3FC`, loud `#F0FAFF`, grid at rest `#243648`.

## Review Focus

- **A phone turned, or the app left, while a finger is down or a recording runs:** no crash, no wave left under a finger that is gone (Task 5: the slot is cleared when a surface starts).
- **A second recording that starts before the first microphone has closed:** the late close must not hide the new voice (Task 3).
- **A small or sideways trackpad:** the equaliser fits inside instead of being cut (Task 2).
- **Several fingers, and fingers lifted one by one:** one wave in the middle, no wave after the last (Task 3).
- **Battery saver switched on while the trackpad is shown:** the plain background comes back at once (Task 5).

## Files

| File in `skin/` | Its only job |
|---|---|
| `SkinConfig.kt` | the numbers and colours |
| `Grid.kt` | `Mesh`, `Grid`, `HexagonGrid`, `TriangleGrid` |
| `Wave.kt` | moves the corners |
| `VoiceBands.kt` | sound to band heights |
| `VoiceShape.kt` | size of the equaliser that fits, length and thickness of a bar |
| `Ease.kt` | movement towards a value, the same at any frame rate |
| `Shades.kt` | colour for a loudness |
| `LatestTouch.kt`, `LatestSound.kt` | the newest value, never waited for |
| `WatchedTouchInput.kt`, `WatchedPcmSource.kt` | the decorators |
| `SkinFault.kt` | remembers that the skin failed |
| `SkinSettings.kt` | the two choices and the port of their store |
| `SkinLooks.kt` | what is to be shown now, or nothing |
| `MotionAllowed.kt` | battery saver and system animations |
| `Waker.kt` | wakes the thread that draws now |
| `FrameLoop.kt` | when to draw a frame, and stopping |
| `SkinLayer.kt`, `PlateLayer.kt`, `GridLayer.kt`, `VoiceLayer.kt` | drawing |
| `SkinScene.kt` | the layers of one look, in order |
| `SkinSurface.kt` | the view, its surface and the thread |
| `Skin.kt` | the parts put together, for `App.kt` |

---

### Task 1: The grid and the wave

**Files:** create `skin/SkinConfig.kt`, `skin/Ease.kt`, `skin/Grid.kt`, `skin/Wave.kt`; tests `GridTest.kt`, `WaveTest.kt`, `EaseTest.kt` in `app/src/test/kotlin/io/github/dizag/trackpad/skin/`.

**Produces:**

```kotlin
data class SkinConfig(
    val strength: Float = 0.35f, val radius: Float = 80f, val cell: Float = 14f,
    /* later tasks add their own values */
)
/** Corners, and the lines between them by index. A line shared by two cells is there once. */
class Mesh(val x: FloatArray, val y: FloatArray, val from: IntArray, val to: IntArray)
fun interface Grid { fun mesh(width: Float, height: Float): Mesh }
class HexagonGrid(side: Float) : Grid      // flat side up and down
class TriangleGrid(side: Float) : Grid     // made with cell * 1.9
/** [value] after [seconds] on the way to [target]; [rate] is per second. */
fun ease(value: Float, target: Float, rate: Float, seconds: Float): Float
class Wave(mesh: Mesh, config: SkinConfig) {
    val x: FloatArray; val y: FloatArray; val glow: FloatArray   // glow 0..1 for each corner
    fun press(x: Float, y: Float)
    fun lift()
    /** False once nothing moves any more. */
    fun step(seconds: Float): Boolean
}
```

- [ ] **Step 1: Failing tests**
  - `neighbouringCellsShareTheirLines`: for both grids on 300×400, no unordered pair of corners appears twice, and every corner at least 40 dp inside the edge has exactly 3 lines (hexagons) or 6 (triangles).
  - `everyLineHasTheSideOfTheCell`: all lines are 14 (hexagons) or 26.6 (triangles) long, ±0.1.
  - `aHexagonHasAFlatSideUp`: some line has equal `y` at both ends and none has equal `x` (±0.1).
  - `theGridCoversTheWholePad`: smallest corner ≤ 0 and largest ≥ size, on both axes.
  - `underTheFingerNothingMoves`: finger at (150, 200), `step(1f)` ten times; every corner within 20 dp of the finger moved less than 0.2.
  - `theRingIsPushedStraightAway`: after the same steps the largest push is 11.09 ±0.3, and each moved corner stays on its ray from the finger.
  - `theWaveNeverFoldsTheGrid`: on a `Mesh` with corners each 1 dp along one ray from the finger, distances after the wave strictly increase.
  - `itSettlesAndThenRests`: after `lift()` and at most 3 s of 16 ms steps, `step` returns false and all corners are within 0.1 of their places.
  - `aFingerExactlyOnACornerGivesNumbers`: no NaN.
  - `easeIsTheSameAtAnyFrameRate`: one step of 0.1 s equals ten of 0.01 s, ±0.001.
- [ ] **Step 2:** `./gradlew --offline :app:testDebugUnitTest --tests '*skin*'` fails to compile.
- [ ] **Step 3: Implement.** `ease` is `target + (value - target) * exp(-rate * seconds)`. Corners are found by rounded position (half a dp) in a map while building, then stored in arrays. In `Wave.step`, `press` strength eases with rate 9 towards 1 or 0 and stays where the last finger was; for a corner at distance `r`: `z = (r - radius) / width`, push `1.1 * strength * press * width * exp(-z²)` outwards, glow target `min(1, 1.3 * strength * press * exp(-1.5 * (z + 0.7)²))`; corners and glow ease with rate 18. Moving means any corner more than 0.05 from its target, or press more than 0.01 from its own. No allocation in `step`.
- [ ] **Step 4:** the same command passes.
- [ ] **Step 5:** commit `feat: the grid of the skin and its wave`.

### Task 2: The voice as numbers and colours

**Files:** create `skin/VoiceBands.kt`, `skin/VoiceShape.kt`, `skin/Shades.kt`; modify `skin/SkinConfig.kt`; tests `VoiceBandsTest.kt`, `VoiceShapeTest.kt`, `ShadesTest.kt`.

**Consumes:** `ease`, `SkinConfig`.

**Produces:**

```kotlin
/** 72 heights 0..1, mirrored left and right, from 16 kHz sound. */
class VoiceBands(config: SkinConfig) {
    val heights: FloatArray
    var level: Float; private set                      // 0..1, of the whole sound
    fun hear(sound: ShortArray)                        // sets the targets
    fun silence()
    fun step(seconds: Float): Boolean                  // false once at rest
}
/** The equaliser as large as fits in [width] by [height]; [scale] is at most 1. */
class VoiceShape(width: Float, height: Float, config: SkinConfig) {
    val scale: Float
    fun barLength(height: Float): Float; fun barThickness(height: Float): Float
}
class Shades(config: SkinConfig) { fun of(loudness: Float): Int; fun grid(glow: Float): Int }   // opaque ARGB
```

- [ ] **Step 1: Failing tests**
  - `silenceIsFlat`: 320 zeros and 1 s of steps give heights and level of exactly 0 (±0.001).
  - `aToneRaisesItsBandMost`: a 1 kHz sine at amplitude 8000 makes the highest band one whose frequency is nearest 1 kHz, on both sides.
  - `louderIsHigher`: amplitude 8000 gives a higher peak than 800, and that one higher than 80.
  - `quietStaysLow`: the curve is a power of 1.5: a band half way between floor and ceiling settles at 0.354 ±0.01.
  - `fullScaleStaysWithinOne`: samples of ±32767 give no height above 1 and no NaN.
  - `itRisesFasterThanItFalls`: after 50 ms, the share of the way up is larger than the share of the way down.
  - `aShortPieceIsAccepted`: arrays of 0 and 5 samples do not throw.
  - `itFitsASmallPad`: for 360×640 the scale is 1; for 640×250 the outermost point, `160 * scale`, is at most 119 (half the short side without the 6 dp inset).
  - `barsGrowInLengthAndThickness`: heights 0 and 1 give 2 and 80, 1.3 and 2.8.
  - `shadesGoFromQuietThroughMiddleToLoud`: 0, 0.5, 1 give `#1E4260`, `#7DD3FC`, `#F0FAFF`; `grid(0)` is `#243648`, `grid(1)` is `#7DD3FC`; values outside 0..1 are held inside.
- [ ] **Step 2:** the command of Task 1 fails.
- [ ] **Step 3: Implement.** 36 bands with frequencies evenly spaced on a log scale from 100 to 6000 Hz, each by the Goertzel algorithm over a Hann window; no FFT. Loudness of a band is its amplitude in dB of full scale, from floor −65 to ceiling −20 as 0..1, then to the power 1.5. `level` is the same mapping of the RMS. Rise rate 30, fall rate 11. Floor, ceiling, rates and frequencies are in `SkinConfig`; the floor and ceiling are first guesses, set on the phone in Task 6. Base radius of the bars is 70 + 5 × level.
- [ ] **Step 4:** passes. **Step 5:** commit `feat: the voice of the skin as heights and colours`.

### Task 3: Hearing of touches and sound without disturbing them

**Files:** create `skin/LatestTouch.kt`, `skin/LatestSound.kt`, `skin/WatchedTouchInput.kt`, `skin/WatchedPcmSource.kt`, `skin/SkinFault.kt`; tests with the same names.

**Consumes:** `TouchInput`, `TouchFrame`, `PcmSource`, `ScreenValue`.

**Produces:**

```kotlin
interface TouchWatcher { fun at(x: Float, y: Float); fun lifted() }
/** [wake] tells the skin's thread that something is new; it must not wait. */
class LatestTouch(private val wake: () -> Unit) : TouchWatcher {
    fun read(into: FloatArray): Boolean                 // false when no finger is down
    fun clear()
}
fun interface SoundWatcher { /** Null when nobody wants the sound. */ fun opened(): SoundFeed? }
interface SoundFeed { fun heard(samples: ShortArray, count: Int); fun closed() }
/** [wanted] is asked once, when a recording starts. */
class LatestSound(private val wanted: () -> Boolean, private val wake: () -> Unit) : SoundWatcher {
    val recording: Boolean
    fun take(): ShortArray?                             // the newest piece, once; null if none is new
}
class SkinFault(private val report: (String) -> Unit, private val onFailed: () -> Unit) {
    val failed: Boolean
    fun hit(e: Throwable)                               // reports the kind of the first error only
}
class WatchedTouchInput(next: TouchInput, watcher: TouchWatcher, fault: SkinFault) : TouchInput
/** [source] itself when nobody wants the sound. */
fun watched(source: PcmSource, watcher: SoundWatcher, fault: SkinFault): PcmSource
```

- [ ] **Step 1: Failing tests**
  - `theComputerHearsFirst`: a shared log shows `next` before the watcher, for `onFrame` and `onCancel`.
  - `severalFingersAreTheirMiddle`: fingers (10, 20) and (30, 60) give (20, 40); one lifted gives the other; an empty frame and a cancel give `lifted`.
  - `aWatcherThatThrowsStopsNothing`: frames still reach `next`, the fault is hit once, and the watcher is not called again. The same for a throwing `SoundFeed` and a throwing `opened()`: the recorder gets every sample and the source is closed.
  - `anErrorOfTheReceiverIsNotTheSkins`: an exception from `next` passes through and `failed` stays false. The same for the source.
  - `theNewestTouchWins`, `theNewestSoundWins`: two writes, one read, the second value.
  - `aPieceIsTakenOnce`: the second `take()` is null.
  - `theSoundIsCopied`: changing the buffer after `heard` does not change what `take()` gives; only `count` samples are there.
  - `aLateCloseDoesNotEndTheNewRecording`: open A, open B, close A: `recording` is true; close B: false. `heard` from A after B opened is ignored.
  - `nobodyInterestedLeavesTheSourceAlone`: `watched` returns the same object.
  - `samplesAndErrorsPassUnchanged`: counts of 320, 0 and −1 come through; only positive ones are heard.
  - `soundIsHeardOnlyWhenWanted`: with `wanted` false, `opened()` is null and `recording` stays false.
  - `clearForgetsTheFinger`: after `at` and `clear`, `read` is false.
  - `aSkinThatHangsDelaysNothing`: with a reader stuck on another thread, 1000 frames and 1000 pieces of sound still reach their receivers.
  - `everyChangeWakes`: `at`, `lifted`, `opened`, `heard`, `closed` each wake once.
- [ ] **Step 2:** fails. **Step 3: Implement.** The touch is both floats packed in one `AtomicLong`, NaN for none, so a reader never gets half of it and nothing is allocated. The sound is an `AtomicReference`; the feed in force is another, and only it may write or close. No `synchronized`, no lock. `SkinFault` uses an `AtomicBoolean` so `onFailed` runs once; the report has the class of the error, nothing else.
- [ ] **Step 4:** passes. **Step 5:** commit `feat: the skin hears of touches and sound without touching their paths`.

### Task 4: The settings screen "Look"

**Files:** create `skin/SkinSettings.kt`, `storage/PreferencesSkinSettingsStore.kt`, `storage/StoredPreference.kt`, `ui/settings/LookScreen.kt`; modify `storage/PreferencesSettingsStore.kt`, `storage/PreferencesLanguageStore.kt`, `ui/settings/SettingsScreens.kt`, `ui/settings/SettingsHost.kt`, `App.kt`, the three `strings.xml`; test `storage/PreferencesSkinSettingsStoreTest.kt`.

**Produces:**

```kotlin
enum class Background { PLAIN, HEXAGONS, TRIANGLES }
data class SkinSettings(val background: Background = Background.PLAIN, val showVoice: Boolean = false)
interface SkinSettingsStore { var current: SkinSettings }       // any thread
interface SkinSettingsHost { val skinSettingsStore: SkinSettingsStore }   // SettingsHost extends it
```

Texts:

| Name | English | Bulgarian | French |
|---|---|---|---|
| `settings_look` | Look | Изглед | Apparence |
| `background` | Trackpad background | Фон на тъчпада | Fond du pavé tactile |
| `background_plain` | Plain | Обикновен | Uni |
| `background_hexagons` | Hexagons | Шестоъгълници | Hexagones |
| `background_triangles` | Triangles | Триъгълници | Triangles |
| `show_voice` | Show the voice while talking | Показвай гласа, докато говоря | Afficher la voix pendant la dictée |
| `look_note` | Off in battery saver and when system animations are off | Изключва се при пестене на батерията и при спрени анимации в системата | Désactivé en économie de batterie et sans animations système |

- [ ] **Step 1: Failing tests:** nothing stored gives the defaults; both values are read by a new store over the same `FakePreferences`; a background of an unknown name or of another type gives `PLAIN`; `showVoice` of another type gives false; a saved value is current at once.
- [ ] **Step 2:** `./gradlew --offline :app:testDebugUnitTest --tests '*storage*'` fails.
- [ ] **Step 3: Implement.** Move the "another type gives the default" rule out of `PreferencesSettingsStore.stored` into `StoredPreference.kt` as `internal fun <T> SharedPreferences.stored(default: T, read: SharedPreferences.(T) -> T): T`, and use it in all three stores. The new store uses the preferences file `skin`, keys `background` (the enum name) and `show_voice`, with the value cached in a `@Volatile` field. `LookScreen(store: SkinSettingsStore)` has one `addRadioRow` and one `addSwitchRow` (with `look_note`); its entry has the key `look` and stands after `dictation`.
- [ ] **Step 4:** passes, and `./gradlew --offline :app:testDebugUnitTest :app:lintDebug` has no new error. **Step 5:** commit `feat: a settings screen for the look of the trackpad`.

### Task 5: Drawing, and putting it together

**Files:** create the remaining files of the table and `res/drawable/pad_skin_background.xml`; modify `res/layout/part_panels.xml`, `res/values/colors.xml`, `res/layout*/activity_main.xml`, `res/layout/activity_settings.xml`, `res/drawable/pad_background.xml`, `Dictation.kt`, `App.kt`, `ui/MainActivity.kt`; tests `FrameLoopTest.kt`, `SkinLooksTest.kt`; extend `app/src/androidTest/.../SettingsTest.kt` only if its use of `R.id.pad` no longer holds.

**Consumes:** everything above.

**Produces:**

```kotlin
/** What to show. Null in its place means no skin at all. */
data class SkinLook(val background: Background, val showVoice: Boolean)
fun lookFor(settings: SkinSettings, motionAllowed: Boolean, failed: Boolean): SkinLook?
/** Looks again whenever somebody starts to follow it, when motion is allowed or not, and on a failure. */
class SkinLooks(...) : Observed<SkinLook?>
interface FramePause { fun nanos(): Long; fun sleep(nanos: Long); fun sleepUntilWoken() }
class FrameLoop(private val pause: FramePause, private val frame: (seconds: Float) -> Boolean) {
    fun run()                                           // on the skin's thread, until stop()
    fun stop()
}
/** One for the whole app; the surface that draws attaches its thread. */
class Waker {
    fun attach(thread: Thread)
    fun detach(thread: Thread)                          // does nothing if another thread is attached by now
    fun wake()                                          // LockSupport.unpark; never waits
}
class Moment(val seconds: Float, val voice: Float)      // voice 0..1: how much it is shown
interface SkinLayer {
    fun resize(width: Float, height: Float)
    fun step(moment: Moment): Boolean                   // true while it still moves
    fun draw(canvas: Canvas)
}
class SkinSurface(context: Context, attrs: AttributeSet?) : SurfaceView { fun show(scene: SkinScene?) }
interface SkinHost { val skinLook: Observed<SkinLook?>; fun skinScene(look: SkinLook): SkinScene }   // a scene holds the Waker
class Skin(...) : SkinHost {
    fun watching(touch: TouchInput): TouchInput
    fun watching(source: PcmSource): PcmSource
}
```

- [ ] **Step 1: Failing tests**
  - `lookFor`: defaults → null; plain with voice, hexagons without → a look; motion not allowed → null; failed → null.
  - `SkinLooks`: a new observer gets the look by the settings of that moment; it hears battery saver come and go, and a failure.
  - `itDrawsAtMostSixtyFramesASecond`: with a fake clock and a frame of 2 ms, the next starts 16.67 ms after the last (±0.1); with a frame of 30 ms it starts at once.
  - `itSleepsWhenNothingMoves`: a frame that returns false is followed by `sleepUntilWoken`, and a wake by one more frame.
  - `theFirstFrameAfterASleepIsAShortStep`: its seconds are 1/60; none is ever above 0.05.
  - `aWakeWhileDrawingIsNotLost`: a wake during a frame that returns false brings one more frame (with the real pause on a real thread, limit 2 s).
  - `aLateDetachKeepsTheNewThread`: attach A, attach B, detach A: `wake` still wakes B (a turned phone may start the new surface before the old one ends).
  - `stopEndsASleepingLoop` (real thread, limit 2 s).
- [ ] **Step 2:** fails.
- [ ] **Step 3: Implement the loop.** The real pause is `LockSupport.park`/`parkNanos`, waking is `LockSupport.unpark`: it does not wait and is not lost. A sleep between frames goes on until its time, whatever wakes it.
- [ ] **Step 4: Implement the surface.** Thread name `skin`, priority `5 * Process.THREAD_PRIORITY_LESS_FAVORABLE`. It starts with the size from `surfaceChanged`, resizes the scene on its own thread and clears `LatestTouch`. `surfaceDestroyed` stops the loop and joins for at most 250 ms. A null canvas skips the frame. Any `Throwable` from a frame goes to `SkinFault`, except after `stop()`. `show(null)` makes the view `GONE`; a new scene on a living surface restarts the loop. The canvas is always posted back.
- [ ] **Step 5: Implement the layers.** `SkinScene` eases `voice` with rate 9 towards 1 while recording and wanted, draws the layers in order and does not know their kinds.
  - `PlateLayer`: fills with `@color/screen` (`#101214`, now also used by both `activity_main.xml` and by `activity_settings.xml`), then draws `pad_background` when plain or `pad_skin_background` otherwise: the same shape and edge, filled with `#080C12`. The inset of 6 dp and the corner of 16 dp become `@dimen/pad_inset` and `@dimen/pad_corner`, used by both.
  - `GridLayer`: clipped to the plate; lines in 8 groups by the mean glow of their ends, one `drawLines` for each group from an array made in `resize`. For a group at `e` = 0..1: colour `Shades.grid(e)`, opacity `(0.75 + 0.25e) * (1 - 0.65 * voice)`, thickness `1 + 0.7e`, round ends.
  - `VoiceLayer`: in the middle, scaled by `VoiceShape`. Bar `i` at angle `(i + 0.5) / 72` of a turn from straight down, colour `Shades.of(height)`, opacity `0.65 + 0.35 * height`; above 0.4 a second line under it, 6 thick, opacity `0.4 * (height - 0.4)`. Rings (radius, arcs, drawn share of each, turn in radians a second, opacity, thickness), with colour `Shades.of(0.4 + 0.35 * level)`: `62+5L, 3, .74, .35, .8, 1.2`; `53+5L, 60, .35, -.25, .55, 3`; `43+6L, 2, .62, -.9, .95, 1.6`; `32+7L, 4, .55, 1.2, .75, 1.2`; `20+8L, 1, 1, 0, .5, 1`. All opacities times `voice`. It moves while `voice` is above 0.01.
  - No allocation while drawing.
- [ ] **Step 6: Connect.** In `part_panels.xml` a `FrameLayout` takes the place, weight and `pad_background` of `pad`, and holds `SkinSurface @+id/skin` (`GONE`, not focusable, not important for accessibility) under a `TrackpadView` without a background. `App.touch` becomes `skin.watching(CoreTouchInput(...))`. `Dictation` takes `open: () -> PcmSource?` instead of opening the microphone itself, and `App` gives it `AndroidPcmSource.open(this)?.let(skin::watching)`. `MainActivity` follows `skinLook` with its `Watching` and calls `SkinSurface.show`. `MotionAllowed` listens for `ACTION_POWER_SAVE_MODE_CHANGED` only while followed, and reads `ValueAnimator.areAnimatorsEnabled()` when following starts. `LatestSound.wanted` is true only while the present look has `showVoice`; `LatestTouch` and `LatestSound` wake through the one `Waker`.
- [ ] **Step 7: Verify everything:** `./gradlew --offline --parallel :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:compileDebugAndroidTestKotlin :app:lintDebug --continue --warning-mode all`: successful, no failed test, no lint error. `grep -rn "trackpad.skin" core/src app/src/main/kotlin/io/github/dizag/trackpad/{bluetooth,ui/panel}` finds nothing.
- [ ] **Step 8:** commit `feat: the skin of the trackpad`.

### Task 6: Documents, and the check on the phone

**Files:** modify `README.md` (a row "Look" under Settings), `docs/architecture.md` (the skin: a side branch of both paths, what it costs), `docs/latency.md` (a skin off/on column), `docs/device-check.md`.

- [ ] **Step 1:** write the documents; commit `docs: the skin of the trackpad`.
- [ ] **Step 2 (controller, with the owner's yes to install):** install with `:app:installDebug`. Take pictures of the trackpad with hexagons and triangles, upright and sideways, and compare them with the approved mockup.
- [ ] **Step 3 (owner and controller):** 60 s of movement with the skin off, then with hexagons, reading `TrackpadLatency`. Release only if p95 is under 10 ms and not measurably worse. Android may draw the surface on the render thread shared with the views; if that shows, stop and bring it to the owner.
- [ ] **Step 4 (owner and controller):** a quiet and a loud sentence; set the floor and ceiling in `SkinConfig` so that quiet stays low and loud stands out.
- [ ] **Step 5 (owner):** battery over the same length of use, off and on; the Moto G100 when it is at hand.
