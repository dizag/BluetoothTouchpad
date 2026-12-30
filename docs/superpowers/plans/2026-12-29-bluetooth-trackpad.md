# Bluetooth trackpad and voice keyboard: Implementation Plan

> **Historical document.** This is the plan the first version was built from, kept apart from this note. The checkboxes were not
> updated during the work, so they do not show what is done; later changes are not in it either. What the app does now is
> in the [README](../../../README.md), how it is built in [architecture](../../architecture.md), and what has been checked
> on a phone in [device-check](../../device-check.md).

**Goal:** An Android application that turns the phone into a Bluetooth trackpad for any computer and enters into it text dictated in Bulgarian. The trackpad can be swapped for a panel with arrows or with numbers.

**Architecture:** The `core` module holds all the logic (gestures, motion, layouts, typing, the queue to the computer) in pure Kotlin and is tested without a phone. The `app` module holds Bluetooth, the microphone, recognition, storage and the three views. The two meet only through small interfaces that `core` defines.

**Tech Stack:** Kotlin Multiplatform 2.5.0, Android Gradle Plugin 9.5.3, Gradle 9.9.4, kotlinx-serialization-json 1.13.0, androidx.core 1.20.0, sherpa-onnx 2.0.4, JDK 21, Android Views (without Compose).

**Spec:** `docs/superpowers/specs/2026-12-29-bluetooth-trackpad-design.md`

## Global Constraints

- **Code is written only after an explicit word from the owner.** Approval of the plan is not such a word.
- `minSdk 29`. `compileSdk` and `targetSdk` = the newest stable platform that `sdkmanager --list` shows. Only `arm64-v8a`.
- SOLID everywhere: every class has one responsibility and depends on an interface, not on a concrete part; interfaces are small. The strip, trackpad, arrows, numbers and settings views do not know each other and do not affect each other. Every task review checks this.
- `core` does not use `android.*` and `java.*`. This is proven by also compiling it for `iosSimulatorArm64`.
- `core` works on one thread. Time comes only through `Scheduler`.
- The manifest has no `android.permission.INTERNET`. Audio is not recorded to a file.
- All user-facing texts are in Bulgarian. The click is sent at once, without waiting for a second tap.
- Thresholds and curves live only in `GestureConfig` and `MotionConfig`; the numbers in the plan are initial and are tuned on the phone.
- Package `io.github.dizag.trackpad`, working name “Touchpad”.
- Main phone: Pixel 10 Pro XL. Second: Moto G100, if its profile is turned on. The Pixel is not mid-range, so goal 5 counts as proven only after measuring on the G100 or another mid-range phone.

## Review Focus

1. **Caps Lock is on at the computer:** dictation still comes out with the correct uppercase and lowercase letters (task 8).
2. **A second utterance while the first is still being recognised or typed:** both texts come out whole and in the order spoken (task 11).
3. **The link drops between speaking and typing:** the text stays in the field and does not appear later, nor on another computer (task 11).
4. **A palm or a fourth finger on the trackpad:** there is no click and no stuck button (task 4).
5. **Undoing a dictation:** the next one starts with the same space and capital letter that the undone one would have started with (task 9).

---

## Files

```
core/src/commonMain/kotlin/io/github/dizag/trackpad/core/
  Scheduler.kt        time and deferred actions
  hid/                HidReport.kt, HidDescriptor.kt, HidLink.kt, Keys.kt
  output/Output.kt    the only queue to the computer
  motion/             Acceleration.kt, ScrollMotion.kt, MotionConfig.kt
  gesture/            GestureRecognizer.kt, GestureConfig.kt, Intent.kt
  command/            SystemCommand.kt, CommandTable.kt
  layout/             Layout.kt, Layouts.kt
  typing/             Typist.kt, LanguageSwitch.kt
  text/TextComposer.kt
  dictation/DictationFlow.kt
  panel/              Panel.kt, StickyMods.kt, PanelKeys.kt
  profile/            ComputerProfile.kt, AppSettings.kt, ProfileStore.kt
  session/            Session.kt, PointerRouter.kt
core/src/commonTest/…   one test file for each class + FakeScheduler.kt, FakeLink.kt
app/src/main/kotlin/io/github/dizag/trackpad/
  App.kt              assembling the parts; the only place with concrete classes
  CoreThread.kt       Scheduler on a HandlerThread
  bluetooth/          AndroidHidLink.kt, BluetoothAccess.kt
  audio/MicRecorder.kt
  speech/SherpaRecognizer.kt
  storage/JsonProfileStore.kt
  ui/                 MainActivity.kt, StripView.kt, TrackpadView.kt, ButtonBarView.kt
  ui/panel/           PanelHost.kt, KeyGridView.kt, ArrowsPanel.kt, NumbersPanel.kt
  ui/settings/        SettingsActivity.kt and one screen for each group
tools/fetch-speech.sh   model and library; the large files do not go into git
```

---

### Task 0: Phone check (no code)

**Files:** Create: `docs/device-check.md`

A USB cable and “USB debugging” turned on on each phone are needed.

- [ ] **Step 1: Read the profile state for each phone**

```bash
adb shell 'getprop ro.product.model; getprop ro.build.version.release; getprop bluetooth.profile.hid.device.enabled; dumpsys bluetooth_manager | grep -i -A3 hiddevice'
```

It passes if `dumpsys` shows `HidDeviceService`. An empty property on its own does not mean “no”. The final answer comes in task 3.

- [ ] **Step 2: Record** the model, Android version and result in `docs/device-check.md`. If the Pixel does not show the profile, stop and report to the owner.

---

### Task 1: Project, HID reports and descriptor

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `.gitignore`, `core/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `core/…/hid/HidReport.kt`, `HidDescriptor.kt`, `Keys.kt`
- Test: `core/…/hid/HidReportTest.kt`, `HidDescriptorTest.kt`

**Interfaces — Produces:**

```kotlin
enum class MouseButton(val bit: Int) { LEFT(1), RIGHT(2), MIDDLE(4) }
class EncodedReport(val id: Int, val data: ByteArray)          // data is without the report number
sealed interface HidReport {
  fun encode(): EncodedReport
  data class Mouse(val buttons: Int, val dx: Int, val dy: Int, val wheel: Int, val pan: Int) : HidReport
  data class Keyboard(val mods: Int, val usages: List<Int>) : HidReport   // up to 6; there is also a constructor (mods, usage), 0 = empty
}
data class KeyStroke(val usage: Int, val mods: Int = 0)        // usage 0 = modifiers only
object Mods { const val CTRL = 1; const val SHIFT = 2; const val ALT = 4; const val GUI = 8 }
object Keys { /* HID Usage Page 0x07: A..Z, D0..D9, ENTER=0x28, BACKSPACE=0x2A, SPACE=0x2C, CAPS_LOCK=0x39, arrows, F11… */ }
object HidDescriptor { const val MOUSE_ID = 1; const val KEYBOARD_ID = 2; const val WHEEL_UNITS = 120
  fun build(fineScroll: Boolean): ByteArray }
```

- [ ] **Step 1: Environment.** `brew install --cask temurin@21 android-commandlinetools`, then the platform and `platform-tools` with `sdkmanager`. Create the two modules. `core` has the targets `jvm()` and `iosSimulatorArm64()`; `app` depends on `core`. If AGP asks for a different Gradle, use the one it names.
- [ ] **Step 2: Failing tests**

```kotlin
@Test fun mouseIsLittleEndianWithoutId() {
  val r = HidReport.Mouse(buttons = 1, dx = 300, dy = -2, wheel = -1, pan = 5).encode()
  assertEquals(1, r.id)
  assertContentEquals(byteArrayOf(1, 0x2C, 0x01, 0xFE.toByte(), 0xFF.toByte(), 0xFF.toByte(), 5), r.data)
}
@Test fun mouseClampsInsteadOfWrapping() {
  val d = HidReport.Mouse(0, 40000, 0, 200, -200).encode().data
  assertContentEquals(byteArrayOf(0, 0xFF.toByte(), 0x7F, 0, 0, 127, -127), d)
}
@Test fun keyboardIsEightBytes() =
  assertContentEquals(byteArrayOf(2, 0, 4, 0, 0, 0, 0, 0), HidReport.Keyboard(Mods.SHIFT, Keys.A).encode().data)
@Test fun descriptorSizesMatchReports() {           // a small descriptor parser in the test code
  val p = parse(HidDescriptor.build(fineScroll = true))
  assertEquals(7 * 8, p.inputBits(1)); assertEquals(8 * 8, p.inputBits(2))
  assertEquals(8, p.outputBits(2)); assertEquals(8, p.featureBits(1))
  assertEquals(0, parse(HidDescriptor.build(fineScroll = false)).featureBits(1))
}
```

- [ ] **Step 3: Run** `./gradlew :core:jvmTest`. Expected: FAIL (the classes are missing).
- [ ] **Step 4: Write** the classes. Composition of the descriptor:
  - Report 1 (Generic Desktop / Mouse): 3 buttons + 5 empty bits; X and Y, 16 bits each, relative, ±32767; Wheel 8 bits, ±127; AC Pan (Consumer 0x0238) 8 bits, ±127.
  - With `fineScroll`, Wheel and AC Pan each sit in their own Logical collection with a Resolution Multiplier (0x48) as a Feature: 2 bits each, logical 0–1, physical 1–120, plus 4 empty bits.
  - Report 2 (Keyboard): 8 modifier bits, 1 empty byte, 6 keys; output 5 indicator LEDs + 3 empty bits.
- [ ] **Step 5: Run** `./gradlew :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `feat: project skeleton and HID reports`

---

### Task 2: Queue to the computer

**Files:** Create: `core/…/Scheduler.kt`, `hid/HidLink.kt`, `output/Output.kt` · Test: `FakeScheduler.kt`, `FakeLink.kt`, `output/OutputTest.kt`

**Interfaces**
- Consumes: `HidReport`, `MouseButton`, `KeyStroke`.
- Produces:

```kotlin
interface Cancellable { fun cancel() }
interface Scheduler { fun nowMs(): Long; fun at(timeMs: Long, block: () -> Unit): Cancellable }
interface HidLink { fun send(report: HidReport): Boolean }
interface PointerOut { fun move(dx: Int, dy: Int); fun wheel(v: Int, h: Int); fun button(b: MouseButton, down: Boolean) }
sealed interface KeyStep { data class Tap(val stroke: KeyStroke) : KeyStep; data class Pause(val ms: Long) : KeyStep }
interface KeyOut { fun submit(batch: List<KeyStep>, onDone: (completed: Boolean) -> Unit = {}) }
interface HeldKeys { fun key(usage: Int, down: Boolean); fun mod(mod: Int, down: Boolean) }   // stays pressed until released
class Output(link: HidLink, scheduler: Scheduler, keyIntervalMs: Long = 8) : PointerOut, KeyOut, HeldKeys {
  fun releaseAll()      // clears what is pending, releases what is pressed; unfinished batches get false
  fun linkLost()        // the same, without sending anything
}
```

Rules: a key batch is indivisible. Movement and scroll keep going during a batch too. A button press waits for the end of the batch, and the movements after it wait for the button, so that the order does not change. Before a batch, held keys and modifiers are released and do not come back by themselves; a press during a batch is ignored. Adjacent pending movements are merged into one. Sending is deferred with `scheduler.at(nowMs())`, so that accumulated touches are processed before it.

- [ ] **Step 1: Failing tests.** `FakeLink(var up = true)` keeps `sent`; `FakeScheduler.advanceBy(ms)` runs what has come due, in order.

```kotlin
@Test fun pendingMotionMerges() { out.move(3, 1); out.move(2, -4); sched.advanceBy(0)
  assertEquals(listOf(Mouse(0, 5, -3, 0, 0)), link.sent) }
@Test fun motionNeverCrossesButton() { out.move(1, 0); out.button(LEFT, true); out.move(1, 0); sched.advanceBy(0)
  assertEquals(listOf(Mouse(0,1,0,0,0), Mouse(1,0,0,0,0), Mouse(1,1,0,0,0)), link.sent) }
@Test fun largeMotionIsSplitNotLost() { out.wheel(300, 0); sched.advanceBy(0)
  assertEquals(300, link.sent.sumOf { (it as Mouse).wheel }) }
@Test fun batchesDoNotInterleave() { out.submit(taps(A, B)); out.submit(taps(C)); sched.advanceBy(1000)
  assertEquals(listOf(A, 0, B, 0, C, 0), link.sent.map { (it as Keyboard).usages.firstOrNull() ?: 0 }) }
@Test fun cursorMovesWhileTypingButClickWaits() { out.submit(taps(A, B)); out.move(1, 0); out.button(LEFT, true)
  sched.advanceBy(1000)
  val click = link.sent.indexOfFirst { it is Mouse && it.buttons == 1 }
  assertTrue(link.sent.indexOfFirst { it is Mouse } < click)
  assertTrue(link.sent.indexOfLast { it is Keyboard } < click) }
@Test fun releaseAllFreesButtonsAndKeysAndDropsTheRest() { var done: Boolean? = null
  out.button(LEFT, true); sched.advanceBy(0); out.submit(taps(A, B)) { done = it }; sched.advanceBy(0)
  out.releaseAll(); sched.advanceBy(1000)
  assertEquals(false, done); assertEquals(Mouse(0,0,0,0,0), link.sent.last { it is Mouse })
  assertEquals(Keyboard(0, 0), link.sent.last { it is Keyboard }); assertTrue(link.sent.none { it == Keyboard(0, B) }) }
@Test fun heldKeyStaysDownUntilReleased() { out.mod(Mods.SHIFT, true); out.key(LEFT_ARROW, true); sched.advanceBy(2000)
  assertEquals(Keyboard(Mods.SHIFT, LEFT_ARROW), link.sent.last())
  out.key(LEFT_ARROW, false); sched.advanceBy(10); assertEquals(Keyboard(Mods.SHIFT, 0), link.sent.last()) }
@Test fun batchNeverInheritsHeldShift() { out.mod(Mods.SHIFT, true); sched.advanceBy(10); link.sent.clear()
  out.submit(taps(A)); sched.advanceBy(1000)
  assertEquals(listOf(Keyboard(0, 0), Keyboard(0, A), Keyboard(0, 0)), link.sent) }
@Test fun failedSendAbortsBatch() { var done: Boolean? = null; link.up = false
  out.submit(taps(A)) { done = it }; sched.advanceBy(1000); assertEquals(false, done) }
@Test fun nothingSurvivesALostLink() { out.submit(taps(A, B)); sched.advanceBy(0); out.linkLost(); link.sent.clear()
  sched.advanceBy(1000); assertTrue(link.sent.isEmpty()) }
```

- [ ] **Step 2: Run** `./gradlew :core:jvmTest --tests '*OutputTest'`. Expected: FAIL.
- [ ] **Step 3: Write** `Output` according to the rules above.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `feat: single output queue`

---

### Task 3: Bluetooth link

**Files:**
- Create: `app/…/CoreThread.kt`, `bluetooth/AndroidHidLink.kt`, `bluetooth/BluetoothAccess.kt`, `ui/MainActivity.kt`, `App.kt`
- Modify: `core/…/hid/HidLink.kt`, `AndroidManifest.xml` · Test: `app/src/androidTest/…/HidRegistrationTest.kt`

**Interfaces — Produces:**

```kotlin
data class HostId(val address: String)
sealed interface LinkState { object Unsupported; object BluetoothOff; object NoPermission; object Busy   // another application holds the profile
  object Waiting; data class Connecting(val host: HostId); data class Connected(val host: HostId, val name: String) }  // all : LinkState
interface LinkListener { fun onState(s: LinkState); fun onFineScroll(enabled: Boolean); fun onCapsLock(on: Boolean) }
interface LinkControl { fun start(lastHost: HostId?); fun connect(host: HostId); fun stop() }
class AndroidHidLink(context: Context, core: CoreThread, listener: LinkListener) : HidLink, LinkControl
class CoreThread : Scheduler { fun post(block: () -> Unit) }    // HandlerThread, THREAD_PRIORITY_URGENT_DISPLAY
```

- [ ] **Step 1: Permissions.** API 31+: `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` (for visibility). Up to API 30: `BLUETOOTH`, `BLUETOOTH_ADMIN` with `maxSdkVersion=30`. `BluetoothAccess` asks for the missing ones and opens `ACTION_REQUEST_DISCOVERABLE` for 120 s only when “New computer” is pressed.
- [ ] **Step 2: A failing test on a phone:** `registersWithinFiveSeconds()` opens `MainActivity`, grants the permissions with `GrantPermissionRule` and waits up to 5 s for `LinkState.Waiting`, `Connecting` or `Connected`.
- [ ] **Step 3: Run** `./gradlew :app:connectedDebugAndroidTest`. Expected: FAIL.
- [ ] **Step 4: Write** `AndroidHidLink`:
  - `getProfileProxy(HID_DEVICE)`: `false` or no answer for 3 s → `Unsupported`.
  - `registerApp` with subclass `SUBCLASS1_COMBO` and QoS `null`. A returned `true` is not success; success is `onAppStatusChanged(registered = true)`. `false` in the foreground → `Busy`.
  - `onSetReport` for Feature, report 1 → `onFineScroll(value ≠ 0)` and acknowledgement with `reportError(device, ERROR_RSP_SUCCESS)`. `onGetReport` returns the last state with a length according to the report. `onInterruptData`, report 2, bit 1 → `onCapsLock`.
  - All callbacks go through `core.post`.
  - `App` counts the open screens: on the first one `start(lastHost)`, at zero `stop()`. That way rotation and opening the settings do not break the connection.
- [ ] **Step 5: Check screen:** `MainActivity` shows the state in words and a temporary button that sends a movement of 50 points to the right. For `Unsupported` the text is: “This phone cannot work as a Bluetooth mouse. The manufacturer has turned the feature off and the application cannot turn it on.”
- [ ] **Step 6: Run** the test on the Pixel 10 Pro, then on the G100. Expected: PASS; for the G100 “Unsupported” is a valid result. Record it in `docs/device-check.md`.
- [ ] **Step 7: By hand with a Mac:** pair from the Mac's Bluetooth settings, press the button, the cursor moves. Hide and bring back the application: the connection restores itself. Record after how many seconds.
- [ ] **Step 8: Commit** `feat: bluetooth HID link`

---

### Task 4: Cursor, click and measuring responsiveness

**Files:**
- Create: `core/…/motion/{Acceleration,MotionConfig}.kt`, `gesture/{Intent,GestureConfig,GestureRecognizer}.kt`, `session/{PointerRouter,Session}.kt`, `app/…/ui/TrackpadView.kt`, `app/src/debug/…/LatencyLog.kt`
- Modify: `MainActivity.kt` (remove the temporary button), `App.kt` · Test: one each for `Acceleration`, `GestureRecognizer`, `PointerRouter`, `Session`

**Interfaces — Produces:**

```kotlin
data class Finger(val id: Int, val x: Float, val y: Float)                    // in dp
data class TouchFrame(val timeMs: Long, val fingers: List<Finger>)            // empty list = all lifted
sealed interface Intent {
  data class Move(val dx: Float, val dy: Float, val dtMs: Long) : Intent
  data class Click(val button: MouseButton) : Intent
  data class Press(val button: MouseButton) : Intent
  data class Release(val button: MouseButton) : Intent }                      // tasks 5 and 6 add more
fun interface InertiaQuery { fun isRunning(): Boolean }
class GestureRecognizer(config: () -> GestureConfig, scheduler: Scheduler, inertia: InertiaQuery, emit: (Intent) -> Unit) {
  fun onFrame(f: TouchFrame); fun cancel() }
class Acceleration(config: () -> MotionConfig) { fun apply(dx: Float, dy: Float, dtMs: Long): Pair<Int, Int> }
class PointerRouter(out: PointerOut, acceleration: Acceleration) { fun on(i: Intent) }
class Session(/* the ports */) : LinkListener { fun onTouch(f: TouchFrame); fun onTouchCancelled(); fun onHidden() }
```

Initial values: `moveSlopDp = 3`, `tapMaxMs = 200`, `landingGraceMs = 80` (more fingers that have landed by then change the gesture). Acceleration: multiplier 1.0 up to 0.1 dp/ms, linear up to 3.5 at 1.5 dp/ms, times the speed from the settings (0.25–4; initially 1).

- [ ] **Step 1: Failing tests.** The helper `play("0:1@10,10 50:1@10,10 60:")` turns a “time:finger@x,y” record into frames.

```kotlin
@Test fun tapClicksOnLift() { play("0:1@10,10 50:1@11,10 60:"); assertEquals(listOf(Click(LEFT)), intents) }
@Test fun twoQuickTapsAreTwoClicksWithoutMotion() { play("0:1@10,10 50: 120:1@12,10 170:")
  assertEquals(listOf(Click(LEFT), Click(LEFT)), intents) }
@Test fun crossingSlopLosesNoDistance() { play("0:1@0,0 8:1@2,0 16:1@5,0 24:1@9,0 32:")
  assertEquals(9f, intents.filterIsInstance<Move>().sumOf { it.dx.toDouble() }.toFloat())
  assertTrue(intents.none { it is Click }) }
@Test fun fourFingersDoNothing() { play("0:1@0,0 5:1@0,0;2@50,0;3@100,0;4@150,0 90:1@0,0 100:"); assertTrue(intents.isEmpty()) }
@Test fun cancelMeansNoClick() { play("0:1@10,10 50:1@10,10"); recognizer.cancel(); play("60:"); assertTrue(intents.isEmpty()) }
@Test fun slowMotionKeepsFractions() { var x = 0; repeat(10) { x += acc.apply(0.25f, 0f, 8).first }; assertEquals(2, x) }
@Test fun hidingReleasesTheButton() { session.pressForTest(LEFT); session.onHidden(); sched.advanceBy(10)
  assertEquals(Mouse(0, 0, 0, 0, 0), link.sent.last()) }
```

`pressForTest` is a helper function in the test code, not in `Session`.

- [ ] **Step 2: Run** `./gradlew :core:jvmTest`. Expected: FAIL.
- [ ] **Step 3: Write** the parts in `core`. `Session` only connects: touches → gestures → `PointerRouter` → `Output`.
- [ ] **Step 4: Write** `TrackpadView`: on touch it calls `requestUnbufferedDispatch(event)`, passes the historical points too, converts px to dp and sends through `core.post`. `ACTION_CANCEL` and lost focus → `onTouchCancelled()`. Dark background, `FLAG_KEEP_SCREEN_ON`, hidden system bars, `systemGestureExclusionRects` along the edges, `configChanges` for rotation.
- [ ] **Step 5: Run** `./gradlew :core:jvmTest :app:installDebug`. Expected: PASS.
- [ ] **Step 6: Measure inside the phone.** `LatencyLog` (debug only) records the time from `MotionEvent.eventTime` to the return of `sendReport`, for 60 s of continuous movement. Record p50, p95 and the worst for each phone in `docs/latency.md`. Target: p95 under 10 ms.
- [ ] **Step 7: Measure end to end.** Slow-motion video (240 fps) that captures the finger and the cursor: 10 starts, average and worst, next to the same number for the Mac's trackpad.
- [ ] **Step 8: Commit** `feat: cursor and click`
- [ ] **Step 9: STOP. The owner works for a few minutes and decides.** On “no”, try, one at a time and with a new measurement: low-latency QoS in `registerApp`; sending every second movement; the other phone. Without a “yes” task 5 does not start.

---

### Task 5: Right click, dragging and three fingers

**Files:** Modify: `gesture/*`, `session/PointerRouter.kt` · Create: `core/…/Haptics.kt`, `app/…/AndroidHaptics.kt` · Test: `GestureRecognizerTest.kt`

**Interfaces — Produces:** `Intent.HoldArmed`, `Intent.Swipe(val direction: Direction)`, `Intent.Zoom(val steps: Int)`; `enum class Direction { LEFT, RIGHT, UP, DOWN }`; `enum class Buzz { HOLD, LISTENING, NOTHING_HEARD, NO_LINK }`; `interface Haptics { fun play(b: Buzz) }`.

Initial values: `holdMs = 300`, `dragLiftGraceMs = 400`, `multiTapMaxMs = 250`, `swipeDp = 40`, `pinchStartDp = 16`, `zoomStepDp = 40`, `holdDrag = true`, `fastDrag = false`, `fastDragWaitMs = 200`.

- [ ] **Step 1: Failing tests**

| Test | Input | Expected intents |
|---|---|---|
| `twoFingerTapIsRightClick` | two fingers, 100 ms, no movement | `Click(RIGHT)` |
| `threeFingerTapIsMiddleClick` | three fingers, 100 ms | `Click(MIDDLE)` |
| `holdAndReleaseIsRightClick` | one finger 350 ms, lift | `HoldArmed, Click(RIGHT)` |
| `holdAndMoveDrags` | 350 ms, movement 20 dp, lift, 500 ms | `HoldArmed, Press(LEFT), Move…, Release(LEFT)` |
| `briefLiftKeepsDragging` | as above, a new touch 200 ms after the lift and movement | only one `Press` and one `Release`, at the end |
| `pauseAfterMovingDoesNotArm` | movement 20 dp, 500 ms in place, movement | only `Move` |
| `holdDragOffStillRightClicks` | `holdDrag=false`: hold + movement; hold + lift | `HoldArmed, Move…`; `HoldArmed, Click(RIGHT)` |
| `fastDragDelaysOnlyWhenOn` | `fastDrag=true`: tap, a second after 100 ms and movement | `Press(LEFT), Move…, Release(LEFT)`, without `Click` |
| `fastDragSingleTapStillClicks` | `fastDrag=true`: one tap, 200 ms of silence | `Click(LEFT)` |
| `threeFingersSwipeOnce` | three fingers, 120 dp to the left | exactly one `Swipe(LEFT)` |
| `pinchZoomsInSteps` | the distance grows by 90 dp | `Zoom(1)` twice |
| `lockedGestureStays` | movement with one finger 20 dp, then a second finger | only `Move` |
| `cancelDuringDragReleases` | drag, `cancel()` | the last is `Release(LEFT)` |

- [ ] **Step 2: Run** `./gradlew :core:jvmTest --tests '*GestureRecognizerTest'`. Expected: FAIL.
- [ ] **Step 3: Write** the gestures: one small class for each (movement, hold, several fingers) behind a shared internal interface, and `GestureRecognizer` only chooses which of them leads. `HoldArmed` → `Buzz.HOLD`.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: By hand with a Mac:** context menu both ways; dragging a window across the whole screen with one re-grip.
- [ ] **Step 6: Commit** `feat: full gesture set`

---

### Task 6: Scroll and inertia

**Files:** Create: `core/…/motion/ScrollMotion.kt` · Modify: `gesture/*`, `PointerRouter.kt`, `Session.kt` · Test: `ScrollMotionTest.kt`

**Interfaces — Produces:**

```kotlin
// Intent.Scroll(dx, dy, dtMs), Intent.ScrollEnd(vx, vy) in dp/ms, Intent.StopInertia
data class ScrollSettings(val speed: Float = 1f, val inertia: Boolean = true, val invert: Boolean = false)
class ScrollMotion(out: PointerOut, scheduler: Scheduler, settings: () -> ScrollSettings, hostIsMac: () -> Boolean) : InertiaQuery {
  var fine: Boolean; fun scroll(dx: Float, dy: Float); fun fling(vx: Float, vy: Float); fun stop() }
```

- Fine: 40 dp = 120 units. Whole steps: one per 12 dp. The fractional remainder is kept.
- Inertia: `v(t) = v0·e^(−t/325 ms)`, step 8 ms, starts from 0.15 dp/ms, stops below 0.02 dp/ms.
- Direction in which the content follows the fingers (y grows downwards): Windows and Linux `wheel = +dy`, `pan = −dx`; Mac `wheel = −dy`, `pan = +dx`, because macOS reverses the wheel itself when “Natural scrolling” is on (the default). `invert` reverses both.

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun fineScrollUsesHighResolution() { s.fine = true; s.scroll(0f, 40f); assertEquals(120, out.wheelSum) }
@Test fun coarseKeepsRemainder() { repeat(4) { s.scroll(0f, 6f) }; assertEquals(2, out.wheelSum) }
@Test fun macReversesBothAxes() { mac = true; s.scroll(12f, 12f); assertEquals(-1, out.wheelSum); assertEquals(1, out.panSum) }
@Test fun flingDecaysAndEnds() { s.fling(0f, 1f); assertTrue(s.isRunning()); sched.advanceBy(3000); assertFalse(s.isRunning()) }
@Test fun stopIsImmediate() { s.fling(0f, 1f); sched.advanceBy(50); s.stop(); val n = out.wheelSum; sched.advanceBy(1000); assertEquals(n, out.wheelSum) }
@Test fun touchDuringInertiaStopsWithoutClick() { inertia = true; play("0:1@10,10 50:"); assertEquals(listOf(StopInertia), intents) }
```

- [ ] **Step 2: Run** `./gradlew :core:jvmTest`. Expected: FAIL.
- [ ] **Step 3: Write** `ScrollMotion` and the two-finger gesture (threshold 8 dp for common movement; whichever of scroll and pinch crosses its threshold first wins). `onFineScroll` from the link sets `fine`. Interruption and hiding call `stop()`.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Compare on a Mac** a descriptor with `fineScroll` and without it, with a new pairing for each (the computer remembers the old one). Record in `docs/latency.md` whether the Mac turns fine mode on and which is smoother. The owner's choice becomes the default.
- [ ] **Step 6: Commit** `feat: scrolling with inertia`

---

### Task 7: Computers and commands by system

**Files:** Create: `core/…/command/*`, `profile/*`, `app/…/storage/JsonProfileStore.kt`, `app/…/ui/FirstConnectDialog.kt` · Modify: `Session.kt`, `App.kt` · Test: `CommandTableTest.kt`, `ProfileJsonTest.kt`

**Interfaces — Produces:**

```kotlin
enum class HostOs { MAC, WINDOWS, LINUX_GNOME, LINUX_KDE }
enum class SystemCommand { DESKTOP_LEFT, DESKTOP_RIGHT, OVERVIEW, SHOW_DESKTOP, BACK, FORWARD, ZOOM_IN, ZOOM_OUT }
class CommandTable { fun stroke(os: HostOs, c: SystemCommand, overrides: Map<SystemCommand, KeyStroke>): KeyStroke }
@Serializable data class ComputerProfile(val id: HostId, val name: String, val os: HostOs,
  val layout: LayoutId = LayoutId.PHONETIC_TRADITIONAL, val switch: LanguageSwitch = LanguageSwitch.Manual,
  val usual: Language = Language.OTHER, val current: Language = usual, val overrides: Map<SystemCommand, KeyStroke> = emptyMap())
@Serializable data class AppSettings(/* GestureConfig switches, cursor speed, ScrollSettings,
  swipeNavigates = false, visibleButtons = false, spokenPunctuation = true, newLineIsEnter = false */)
interface ProfileStore { fun load(id: HostId): ComputerProfile?; fun save(p: ComputerProfile); fun all(): List<ComputerProfile>; var last: HostId? }
interface SettingsStore { fun load(): AppSettings; fun save(s: AppSettings) }
enum class Language { BULGARIAN, OTHER }
enum class LayoutId { BDS, PHONETIC_TRADITIONAL, PHONETIC_NEW }
@Serializable sealed interface LanguageSwitch { object Manual; data class Toggle(val stroke: KeyStroke)
  data class Direct(val toBulgarian: KeyStroke, val back: KeyStroke?) }        // all : LanguageSwitch
```

| Command | Mac | Windows | GNOME | KDE |
|---|---|---|---|---|
| DESKTOP_LEFT / RIGHT | Ctrl+←/→ | Ctrl+Win+←/→ | Super+PageUp/PageDown | Ctrl+Meta+←/→ |
| OVERVIEW | Ctrl+↑ | Win+Tab | Super (alone) | Meta+W |
| SHOW_DESKTOP | F11 | Win+D | Super+D | Meta+D |
| BACK / FORWARD | Cmd+[ / Cmd+] | Alt+←/→ | Alt+←/→ | Alt+←/→ |
| ZOOM_IN / OUT | Cmd+= / Cmd+- | Ctrl+= / Ctrl+- | Ctrl+= / Ctrl+- | Ctrl+= / Ctrl+- |

The content follows the fingers: `Swipe(LEFT)` → `DESKTOP_RIGHT`, `Swipe(RIGHT)` → `DESKTOP_LEFT`; with `swipeNavigates`, `FORWARD` and `BACK` respectively. `UP` → `OVERVIEW`, `DOWN` → `SHOW_DESKTOP`.

- [ ] **Step 1: Failing tests:** `everyCellOfTheTable()` checks the 32 values; `overrideWins()`; `swipeLeftGoesRight()`; `roundTrip()` writes and reads a profile with `Direct` and two changes; `unknownFieldsAreIgnored()`; `brokenJsonGivesNullNotCrash()`.
- [ ] **Step 2: Run** `./gradlew :core:jvmTest`. Expected: FAIL.
- [ ] **Step 3: Write** (`HostId` and `KeyStroke` also become `@Serializable`) the table, the profiles and `JsonProfileStore` (a file in `filesDir`, written through a temporary file and renaming).
- [ ] **Step 4: First connection:** an unknown computer opens `FirstConnectDialog` for system, layout and switching. Until then the mouse works with a Mac profile.
- [ ] **Step 5: Run** `./gradlew :core:jvmTest :app:installDebug`. Expected: PASS. On a Mac check the three fingers and pinch, including with a Bulgarian layout; a combination that does not work is changed in the table.
- [ ] **Step 6: Commit** `feat: per-computer profiles and system commands`

---

### Task 8: Layouts

**Files:** Create: `core/…/layout/Layout.kt`, `Layouts.kt` · Test: `LayoutsTest.kt`

**Interfaces — Produces:**

```kotlin
class Layout(val id: LayoutId, private val map: Map<Char, KeyStroke>) {
  fun encode(text: String, capsLock: Boolean): Encoded }        // capsLock flips Shift for letters only
data class Encoded(val strokes: List<KeyStroke>, val skipped: String)
object Layouts { fun get(id: LayoutId): Layout; const val PROBE = "чшщъьюяжв йцф ЧШЩ .,?!" }
```

Letters by key (row `` ` `` · `q…]` · `a…'` · `\` · `z…/`):

| Layout | `` ` `` | q w e r t y u i o p [ ] | a s d f g h j k l ; ' | \ | z x c v b n m , . / |
|---|---|---|---|---|---|
| BDS | – | , у е и ш щ к с д з ц ; | ь я а о ж г т н в м ч | – | ю й ъ э ф х п р л б |
| Phonetic traditional | ч | я в е р т ъ у и о п ш щ | а с д ф г х й к л ; ' | ю | з ь ц ж б н м , . / |
| Phonetic new | ю | ч ш е р т ъ у и о п я щ | а с д ф г х й к л ; ' | ь | з ж ц в б н м , . / |

Marks: in the phonetic layouts `. , / ;` are in place, `?` = Shift+`/`, `!` = Shift+1, `:` = Shift+`;`. In BDS `.` = `=`, `,` = q, `?` = Shift+2, `!` = Shift+1, `:` = Shift+7. The digits and the space are in place everywhere.

The first two are checked against macOS and xkeyboard-config, the third only against xkeyboard-config. The corresponding names in Windows are not checked; there the test text decides.

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun wholeAlphabetInEveryLayout() { for (id in LayoutId.entries)
  assertEquals("", Layouts.get(id).encode(ALPHABET + ALPHABET.uppercase() + "0123456789 .,?!:", false).skipped) }
@Test fun noTwoLettersShareAKey() { for (id in LayoutId.entries)
  assertEquals(30, Layouts.get(id).encode(ALPHABET, false).strokes.toSet().size) }
@Test fun knownKeys() { assertEquals(KeyStroke(Keys.GRAVE), one(PHONETIC_TRADITIONAL, "ч"))
  assertEquals(KeyStroke(Keys.Q), one(PHONETIC_NEW, "ч")); assertEquals(KeyStroke(Keys.APOSTROPHE), one(BDS, "ч")) }
@Test fun capsLockFlipsLettersOnly() { val e = Layouts.get(PHONETIC_TRADITIONAL).encode("Аа?", true).strokes
  assertEquals(listOf(0, Mods.SHIFT, Mods.SHIFT), e.map { it.mods }) }
@Test fun unknownCharactersAreReported() { val e = Layouts.get(BDS).encode("а€б", false)
  assertEquals("€", e.skipped); assertEquals(2, e.strokes.size) }
```

- [ ] **Step 2: Run** `./gradlew :core:jvmTest --tests '*LayoutsTest'`. Expected: FAIL.
- [ ] **Step 3: Write** the three layouts.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `feat: bulgarian keyboard layouts`

---

### Task 9: Marks and typing

**Files:** Create: `core/…/text/TextComposer.kt`, `typing/Typist.kt`, `typing/LanguageSwitch.kt` · Test: `TextComposerTest.kt`, `TypistTest.kt`

**Interfaces**
- Consumes: `KeyOut`, `Layout`, `ComputerProfile`, `LanguageSwitch`.
- Produces:

```kotlin
class TextComposer(spokenPunctuation: () -> Boolean) {
  fun compose(raw: String): String        // '\n' for a new line
  fun caretMoved()                        // the next one starts with a capital letter and without a space
  fun undoLast() }                        // restores the state from before the last compose
class Typist(out: KeyOut, profile: () -> ComputerProfile, saveLanguage: (Language) -> Unit, capsLock: () -> Boolean, newLine: () -> KeyStroke) {
  fun type(text: String, onDone: (TypeResult) -> Unit)
  fun undo(): Boolean; fun retypeInOtherLanguage(): Boolean     // false if there is no certain last dictation
  fun caretMoved() }
data class TypeResult(val completed: Boolean, val skipped: String)
```

Language: if `current ≠ BULGARIAN`, first a switch and `Pause(120)`; at the end, if the language is not the usual one, switching back. `Direct` without `back` does not switch back. `retypeInOtherLanguage` deletes, flips `current` and types the same text by the same rules. One `type` is one batch. Deletion is one Backspace for each typed character, without the skipped ones. With a `Toggle` on Caps Lock, the Shift flipping is off.

- [ ] **Step 1: Failing tests for the marks**

The strings in these tests are dictated Bulgarian samples, including the spoken punctuation words “запетая” (comma), “въпросителен знак” (question mark), “точка” (full stop), “нов ред” (new line) and “удивителен знак” (exclamation mark).

```kotlin
@Test fun spokenMarks() = assertEquals("Здравей, как си? Добре.", c.compose("здравей запетая как си въпросителен знак добре точка"))
@Test fun newLineCapitalises() = assertEquals("Едно\nДве!", c.compose("едно нов ред две удивителен знак"))
@Test fun spaceGoesBeforeTheNext() { assertEquals("Едно", c.compose("едно")); assertEquals(" две", c.compose("две")) }
@Test fun noSpaceBeforePunctuation() { c.compose("едно"); assertEquals(". Две", c.compose("точка две")) }
@Test fun afterClickStartsFresh() { c.compose("едно"); c.caretMoved(); assertEquals("Две", c.compose("две")) }
@Test fun undoRestoresStart() { c.compose("едно точка"); c.compose("две"); c.undoLast(); assertEquals(" Три", c.compose("три")) }
@Test fun offLeavesWords() { on = false; assertEquals("Точка", c.compose("точка")) }
@Test fun wordsContainingMarksStay() = assertEquals("Точката е тук", c.compose("точката е тук"))
```

- [ ] **Step 2: Failing tests for typing.** They check the list of `KeyStep` passed to `KeyOut`:

| Test | Expected |
|---|---|
| `togglesAroundText` | switch, pause 120, letters, switch |
| `bulgarianAsUsualNeverSwitches` | letters only |
| `manualNeverSwitches` | letters only |
| `directUsesItsOwnBack` | `toBulgarian`, letters, `back` |
| `directWithoutBackStays` | no switching back; `saveLanguage(BULGARIAN)` |
| `undoDeletesExactly` | „ две“ (" two") → 4 × Backspace; a second `undo()` returns `false` |
| `undoIgnoresSkipped` | „а€б“ → 2 × Backspace |
| `retypeFlipsTheGuess` | with `current=OTHER`: Backspace × n, letters without a switch in front, a switch at the end |
| `caretMovedDisablesUndo` | `undo()` and `retype…()` return `false` |
| `interruptedTypingCannotBeUndone` | `completed=false` → `undo()` returns `false` |
| `capsLockAsSwitchKeepsShift` | `Toggle(CAPS_LOCK)` with Caps Lock lit: „А“ still has Shift, „а“ does not |
| `newLineUsesSetting` | `\n` → Shift+Enter; with the setting → Enter |

- [ ] **Step 3: Run** `./gradlew :core:jvmTest`. Expected: FAIL.
- [ ] **Step 4: Write** the two classes. `Session` calls `caretMoved()` on both on a click, a pressed button and a system command, but not on movement and scroll.
- [ ] **Step 5: Run** the same command. Expected: PASS.
- [ ] **Step 6: By hand on a Mac** with a temporary debug button: type `Layouts.PROBE` into TextEdit with the three layouts, then a sentence with switching from English. If the first letters come out in Latin script, increase the pause and record the value.
- [ ] **Step 7: Commit** `feat: typing with language switching and undo`

---

### Task 10: Microphone and recognition

**Files:** Create: `tools/fetch-speech.sh`, `app/…/audio/MicRecorder.kt`, `app/…/speech/SherpaRecognizer.kt`, `NOTICE.md`, `core/…/dictation/Ports.kt` · Modify: `app/build.gradle.kts`, манифест, `.gitignore` · Test: `app/src/androidTest/…/SherpaRecognizerTest.kt`, `ManifestTest.kt`

**Interfaces — Produces:**

```kotlin
interface Recorder { fun start(onReady: () -> Unit, onError: () -> Unit); fun stop(): FloatArray }   // 16 kHz, mono, −1..1
interface SpeechRecognizer { fun recognize(samples: FloatArray, onText: (String) -> Unit) }          // "" = nothing; keeps the order
```

- [ ] **Step 1: `fetch-speech.sh`** downloads `sherpa-onnx-static-link-onnxruntime-2.0.4.aar` from the `v2.0.4` release of `k2-fsa/sherpa-onnx` into `app/libs/`, checks SHA-256 `0a8a733aeec4da28f0a22375606ee1c7d8b9c7125babd707a9a0d4e3a3975087` and stops on a mismatch. It copies `encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx` and `tokens.txt` from the folder given as an argument into `app/src/main/assets/speech/` and checks the sizes 72828389, 540689, 259417 and 7119 bytes. Run: `tools/fetch-speech.sh ~/projects/glas-bg/web/dictation/models`.
- [ ] **Step 2: Failing tests:** `recognisesKnownPhrase()` plays a 16 kHz WAV with „добър ден“ (good day), recorded by the owner, and expects „добър ден“; `silenceGivesEmpty()` passes 2 s of zeros; `noInternetPermission()` checks that `PackageManager` does not show `INTERNET` for the application.
- [ ] **Step 3: Run** `./gradlew :app:connectedDebugAndroidTest`. Expected: FAIL.
- [ ] **Step 4: Write** `SherpaRecognizer`: `OfflineRecognizer(assetManager, config)`, `modelType = "transducer"`, `decodingMethod = "modified_beam_search"`, `numThreads = 2`; loaded once on a background thread, requests go one at a time. A recording with too low a level returns "" without recognition. `noCompress` for `onnx`. `MicRecorder`: `AudioRecord` with `VOICE_RECOGNITION`, in memory only, `onReady` after the first buffer read.
- [ ] **Step 5: `NOTICE.md`** with the attribution for the model, sherpa-onnx and ONNX Runtime from `glas-bg/NOTICE.md`.
- [ ] **Step 6: Run** the same command. Expected: PASS. Record in `docs/latency.md` the time to recognise 5 s of speech for each phone.
- [ ] **Step 7: Commit** `feat: offline speech recognition`

---

### Task 11: Dictation and top strip

**Files:** Create: `core/…/dictation/DictationFlow.kt`, `app/…/ui/StripView.kt` · Modify: `Session.kt`, `App.kt`, `MainActivity.kt` · Test: `DictationFlowTest.kt`

**Interfaces**
- Consumes: `Recorder`, `SpeechRecognizer`, `Haptics`, `Scheduler`, `TextComposer`, `Typist`.
- Produces:

```kotlin
interface StatusSink { fun show(text: String) }
class DictationFlow(recorder: Recorder, recognizer: SpeechRecognizer, composer: TextComposer, typist: Typist,
  haptics: Haptics, status: StatusSink, scheduler: Scheduler, connected: () -> Boolean) {
  fun press(); fun release(); fun linkLost(); fun undo(); fun retype() }
```

Numbers: the microphone starts after 200 ms, longest recording 60 s (after that it is treated as a release).

- [ ] **Step 1: Failing tests**

| Test | Expected |
|---|---|
| `shortPressDoesNothing` | release at 150 ms: the microphone has not started, no vibration |
| `buzzesWhenMicIsReady` | `LISTENING` comes after `onReady`, not on press |
| `typesOnRelease` | the text is typed and shows in the field |
| `emptyResult` | `NOTHING_HEARD`, field “heard nothing”, nothing typed |
| `noLinkMeansNoRecording` | `NO_LINK`, field “no connection”, the microphone has not started |
| `secondPressWhileRecognising` | both texts are typed in the order spoken, even if the second release comes before the first result |
| `linkLostBeforeResult` | the text is in the field, nothing is typed, also after reconnecting |
| `linkLostWhileRecording` | the microphone stops, `NO_LINK` |
| `longRecordingStopsItself` | at 60 s the recording stops and the text is typed; the later release does nothing |
| `micErrorIsShown` | field “the microphone is not available”, nothing typed |
| `skippedCharactersAreShown` | the field shows “skipped: €” |
| `undoAfterClickIsRefused` | nothing deleted, field “the cursor has moved” |

- [ ] **Step 2: Run** `./gradlew :core:jvmTest --tests '*DictationFlowTest'`. Expected: FAIL.
- [ ] **Step 3: Write** `DictationFlow`. The state of `TextComposer` changes only when the text goes off to be typed; a refused text restores it with `undoLast()`.
- [ ] **Step 4: Write** `StripView`: “TALK” on the left, a one-line field on the right. Swiping the field 48 dp to the left → `undo`, to the right → `retype`, a 500 ms hold → the settings. A finger that started in the strip stays the strip's. `StripView` only emits events and does not know `TrackpadView`. `RECORD_AUDIO` is requested on the first press.
- [ ] **Step 5: Run** `./gradlew :core:jvmTest :app:installDebug`. Expected: PASS.
- [ ] **Step 6: By hand with a Mac:** dictation while the other hand moves the cursor; undo; language fix; dictation into a chat with “нов ред” (new line), without the message being sent.
- [ ] **Step 7: Commit** `feat: push-to-talk dictation`

---

### Task 12: Arrows and numbers

**Files:** Create: `core/…/panel/{Panel,StickyMods,PanelKeys}.kt`, `app/…/ui/panel/{PanelHost,KeyGridView,ArrowsPanel,NumbersPanel}.kt` · Modify: `StripView.kt`, `Session.kt`, `App.kt`, `Haptics.kt`, `TextComposer.kt`, `Typist.kt`, `ComputerProfile.kt`, `AppSettings.kt` · Test: `StickyModsTest.kt`, `PanelKeysTest.kt`, `TextComposerTest.kt`, `app/src/androidTest/…/PanelSwitchTest.kt`

**Interfaces**
- Consumes: `HeldKeys`, `Scheduler`, `Layout`, `ComputerProfile`, `Haptics`.
- Produces:

```kotlin
enum class PanelId { TRACKPAD, ARROWS, NUMBERS }
class PanelSwitch(onLeave: () -> Unit, onChange: (PanelId) -> Unit) { val current: PanelId; fun tap(p: PanelId) }  // same button → TRACKPAD
enum class PanelKey { UP, DOWN, LEFT, RIGHT, N0, N1, N2, N3, N4, N5, N6, N7, N8, N9, COMMA, POINT, PLUS, MINUS, TIMES, DIVIDE, ENTER, BACKSPACE }
class PanelKeys(held: HeldKeys, profile: () -> ComputerProfile, onCaretMoved: () -> Unit, onTyped: () -> Unit) {
  fun press(k: PanelKey); fun release(k: PanelKey) }
enum class PanelMod { WORD, SHIFT }                              // WORD is the “Ctrl” button
class StickyMods(held: HeldKeys, scheduler: Scheduler, wordMod: () -> Int, onChange: (Set<PanelMod>) -> Unit) {
  fun press(m: PanelMod); fun release(m: PanelMod); fun keyUsed(); fun clear() }
// ComputerProfile: val wordMod: Int? = null   (null → ALT on MAC, CTRL on the others)
// AppSettings: keyVibration = true; Buzz.KEY; TextComposer.typedOutside(); Typist.typedOutside()
```

- Arrows: 0x52 up, 0x51 down, 0x50 left, 0x4F right. Digits: the top row (0x1E–0x27). `/ * − +`: numeric keypad 0x54–0x57, because they do not depend on the language or Num Lock. Enter 0x28, Backspace 0x2A.
- Point and comma: with `current = BULGARIAN` from the computer's layout, otherwise 0x37 and 0x36.
- A modifier stays on if it is released within 200 ms and there is no other key between press and release (`keyUsed`). The next tap turns it off.
- Arrow and Enter → `caretMoved()`. Digit, mark and Backspace → `typedOutside()`: undo is disabled, the next dictation starts with a space and a lowercase letter.

- [ ] **Step 1: Failing tests**

| Test | Expected |
|---|---|
| `holdingShiftReleasesOnLift` | Shift down, ← down and up, Shift up: no modifier at the end |
| `tapLatchesUntilNextTap` | short tap: `SHIFT` stays, also after two arrows; a second tap releases it |
| `slowPressDoesNotLatch` | 400 ms without another key: released |
| `macWordButtonIsOption` | on Mac `ALT`, on Windows `CTRL`, with `wordMod = GUI` → `GUI` |
| `digitsUseTopRow` | `N0` → 0x27, `N1` → 0x1E, `N9` → 0x26 |
| `pointFollowsBdsOnlyInBulgarian` | BDS: `BULGARIAN` → 0x2E; `OTHER` → 0x37 |
| `digitThenDictation` | `typedOutside()`, then `compose("лева")` (“leva”, the Bulgarian currency) → „ лева“ |
| `arrowThenDictation` | `caretMoved()`, then `compose("лева")` → „Лева“ |
| `sameButtonReturnsToTrackpad` | `tap(ARROWS)` twice → `TRACKPAD`; `ARROWS`, then `NUMBERS` → `NUMBERS` |
| `leavingAPanelReleasesEverything` | Shift and ← held, switch: the last report is `Keyboard(0, 0)` |
| `dictationClearsTheLatch` | Shift on, a dictation typed: the letters have no foreign Shift and the button is not lit |

- [ ] **Step 2: Run** `./gradlew :core:jvmTest`. Expected: FAIL.
- [ ] **Step 3: Write** the parts in `core`. On a switch `Session` calls `releaseAll()`, `StickyMods.clear()`, stops inertia and rejects a gesture already started. `StickyMods.clear()` is also called before typing a dictation, on hiding and on a lost link.
- [ ] **Step 4: Write** the views. `KeyGridView` draws keys from a given description and only emits events; `ArrowsPanel` and `NumbersPanel` are two descriptions with the layout from the design. `PanelHost` shows exactly one panel and knows only `View`. A finger belongs to the key it landed on; several fingers work at the same time. `StripView` gets the two buttons and lights the active one. On rotation the panel stays, on a new launch it is the trackpad.
- [ ] **Step 5: Run** `./gradlew :core:jvmTest :app:connectedDebugAndroidTest`. `PanelSwitchTest` switches the three panels and checks that only one is visible. Expected: PASS.
- [ ] **Step 6: By hand with a Mac:** a held arrow repeats; Shift + arrow selects; ⌥ + arrow jumps a word; numbers, comma and point into a spreadsheet with English and with Bulgarian.
- [ ] **Step 7: Commit** `feat: arrow and number panels`

---

### Task 13: Settings

**Files:** Create: `app/…/ui/settings/{SettingsActivity,TouchScreen,ScrollScreen,DictationScreen,ComputersScreen,ComputerScreen,LayoutProbeScreen}.kt`, `ui/ButtonBarView.kt`, `core/…/typing/LayoutProbe.kt` · Test: `LayoutProbeTest.kt`, `app/src/androidTest/…/SettingsTest.kt`

**Interfaces — Produces:** `class LayoutProbe(out: KeyOut) { fun type(id: LayoutId) }`: types the variant number, `Layouts.PROBE` and Shift+Enter, without switching the language.

- [ ] **Step 1: The screens:**
  - **Touch:** cursor speed, hold to drag, fast drag (with the note “delays every click”), visible buttons, three fingers sideways: switch desktops or back/forward, vibrate on key press.
  - **Scrolling:** speed, inertia, reverse direction.
  - **Dictation:** spoken punctuation; “New line” = Shift+Enter or Enter (with the note “may send the message in a chat”).
  - **Computers:** a list, the active one on top, “New computer”, choosing and forgetting. “Forget” removes only the profile; the pairing is removed in the Bluetooth settings.
  - **Computer:** system, usual language, layout, switching (`Win+Space`, `Alt+Shift`, `Ctrl+Shift`, `Ctrl+Space`, `Caps Lock`, own combination, straight to Bulgarian with an optional way back, marked “recommended”, by hand), the Ctrl button beside the arrows sends `Ctrl`, `Option`/`Alt` or `Cmd`/`Win`, “The computer is now in: Bulgarian/another language”, changing each command.
  - **Test text:** “Turn Bulgarian on at the computer and open an empty document.”, types the three variants, the user points to the correct one.
- [ ] **Step 2: Failing tests:** `probeTypesAllVariantsWithoutSwitching()`; `settingsSurviveRestart()`; `openingSettingsKeepsTheLink()` (the state stays `Connected` or `Waiting`, without a new registration); `hiddenButtonsTakeNoSpace()`.
- [ ] **Step 3: Run** `./gradlew :core:jvmTest :app:connectedDebugAndroidTest`. Expected: FAIL.
- [ ] **Step 4: Write** the screens. Each gets only `SettingsStore` or `ProfileStore` and reports a change; `Session` reads the new values through the functions it was already created with. `ButtonBarView` sends `Press`/`Release` for left and right.
- [ ] **Step 5: Run** the same command. Expected: PASS.
- [ ] **Step 6: Commit** `feat: settings`

---

### Task 14: Checking the whole

**Files:** Create: `docs/acceptance.md`, `README.md`

- [ ] **Step 1: Dictation:** 30 sentences of free speech by the owner. Record the share of wrong words and the time from release to the first letter for each phone.
- [ ] **Step 2: Responsiveness:** repeat the measurement from task 4 with the finished application, including while a dictation is being typed. p95 stays under 10 ms.
- [ ] **Step 3: Interruptions on a Mac**, each three times: Bluetooth turned off during a drag; application hidden during a drag; application hidden with Shift on and an arrow held; Bluetooth turned off during dictation; incoming call. No button or key is left pressed anywhere.
- [ ] **Step 4: Phones:** Pixel 10 Pro and G100 (if it works). A phone with Android 10 or 11, and if there is none, an emulator only for the permissions and screens. Record what has not been checked on a real phone.
- [ ] **Step 5: Windows and Linux**, if available: pairing, scroll, three fingers, test text. Whatever is not checked is written down as unchecked.
- [ ] **Step 6:** `./gradlew :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:connectedDebugAndroidTest :app:assembleRelease`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 7: Commit** `docs: acceptance results`
