# Bluetooth тъчпад и гласова клавиатура — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Android приложение, с което телефонът е Bluetooth тъчпад за всеки компютър и въвежда в него текст, продиктуван на български. Тъчпадът се сменя с панел със стрелки или с числа.

**Architecture:** Модул `core` съдържа цялата логика (жестове, движение, подредби, въвеждане, опашка към компютъра) на чист Kotlin и се тества без телефон. Модул `app` съдържа Bluetooth, микрофона, разпознаването, записа и трите изгледа. Двата се срещат само през малки интерфейси, които `core` определя.

**Tech Stack:** Kotlin Multiplatform 2.5.0, Android Gradle Plugin 9.5.3, Gradle 9.9.4, kotlinx-serialization-json 1.13.0, androidx.core 1.20.0, sherpa-onnx 2.0.4, JDK 21, Android Views (без Compose).

**Spec:** `docs/superpowers/specs/2026-12-29-bluetooth-trackpad-design.md`

## Global Constraints

- **Код се пише само след изрична дума на собственика.** Одобрението на плана не е такава дума.
- `minSdk 29`. `compileSdk` и `targetSdk` = най-новата стабилна платформа, която показва `sdkmanager --list`. Само `arm64-v8a`.
- SOLID навсякъде: всеки клас има една отговорност, зависи от интерфейс, а не от конкретна част; интерфейсите са малки. Изгледите ивица, тъчпад, стрелки, числа и настройки не се познават и не си влияят. Всеки преглед на задача проверява това.
- `core` не ползва `android.*` и `java.*`. Доказва се, като се компилира и за `iosSimulatorArm64`.
- `core` работи в една нишка. Времето идва само през `Scheduler`.
- Манифестът няма `android.permission.INTERNET`. Звукът не се записва във файл.
- Всички текстове за потребителя са на български. Кликът се праща веднага, без да се чака второ докосване.
- Прагове и криви стоят само в `GestureConfig` и `MotionConfig`; числата в плана са начални и се настройват на телефона.
- Пакет `io.github.dizag.trackpad`, работно име „Тъчпад“.
- Основен телефон: Pixel 10 Pro XL. Втори: Moto G100, ако профилът му е включен. Pixel не е среден клас, затова цел 5 се смята за доказана само след мерене на G100 или друг телефон от среден клас.

## Review Focus

1. **Caps Lock е включен на компютъра:** диктовката пак излиза с правилни главни и малки букви (задача 8).
2. **Второ говорене, докато първото още се разпознава или въвежда:** двата текста излизат цели и в реда на говорене (задача 11).
3. **Връзката пада между говоренето и въвеждането:** текстът остава в полето и не се появява по-късно, нито на друг компютър (задача 11).
4. **Длан или четвърти пръст върху тъчпада:** няма клик и няма заседнал бутон (задача 4).
5. **Отмяна на диктовка:** следващата започва със същия интервал и главна буква, с каквито би започнала отменената (задача 9).

---

## Файлове

```
core/src/commonMain/kotlin/io/github/dizag/trackpad/core/
  Scheduler.kt        време и отложени действия
  hid/                HidReport.kt, HidDescriptor.kt, HidLink.kt, Keys.kt
  output/Output.kt    единствената опашка към компютъра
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
core/src/commonTest/…   по един тестов файл за всеки клас + FakeScheduler.kt, FakeLink.kt
app/src/main/kotlin/io/github/dizag/trackpad/
  App.kt              сглобяване на частите; единственото място с конкретни класове
  CoreThread.kt       Scheduler върху HandlerThread
  bluetooth/          AndroidHidLink.kt, BluetoothAccess.kt
  audio/MicRecorder.kt
  speech/SherpaRecognizer.kt
  storage/JsonProfileStore.kt
  ui/                 MainActivity.kt, StripView.kt, TrackpadView.kt, ButtonBarView.kt
  ui/panel/           PanelHost.kt, KeyGridView.kt, ArrowsPanel.kt, NumbersPanel.kt
  ui/settings/        SettingsActivity.kt и по един екран за всяка група
tools/fetch-speech.sh   модел и библиотека; големите файлове не влизат в git
```

---

### Task 0: Проверка на телефоните (без код)

**Files:** Create: `docs/device-check.md`

Нужни са USB кабел и включено „USB debugging“ на всеки телефон.

- [ ] **Step 1: Прочети състоянието на профила за всеки телефон**

```bash
adb shell 'getprop ro.product.model; getprop ro.build.version.release; getprop bluetooth.profile.hid.device.enabled; dumpsys bluetooth_manager | grep -i -A3 hiddevice'
```

Минава, ако `dumpsys` показва `HidDeviceService`. Празно свойство само по себе си не значи „не“. Окончателният отговор идва в задача 3.

- [ ] **Step 2: Запиши** модел, версия на Android и резултат в `docs/device-check.md`. Ако Pixel не показва профила, спри и докладвай на собственика.

---

### Task 1: Проект, HID отчети и дескриптор

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `.gitignore`, `core/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `core/…/hid/HidReport.kt`, `HidDescriptor.kt`, `Keys.kt`
- Test: `core/…/hid/HidReportTest.kt`, `HidDescriptorTest.kt`

**Interfaces — Produces:**

```kotlin
enum class MouseButton(val bit: Int) { LEFT(1), RIGHT(2), MIDDLE(4) }
class EncodedReport(val id: Int, val data: ByteArray)          // data е без номера на отчета
sealed interface HidReport {
  fun encode(): EncodedReport
  data class Mouse(val buttons: Int, val dx: Int, val dy: Int, val wheel: Int, val pan: Int) : HidReport
  data class Keyboard(val mods: Int, val usages: List<Int>) : HidReport   // до 6; има и конструктор (mods, usage), 0 = празно
}
data class KeyStroke(val usage: Int, val mods: Int = 0)        // usage 0 = само модификатори
object Mods { const val CTRL = 1; const val SHIFT = 2; const val ALT = 4; const val GUI = 8 }
object Keys { /* HID Usage Page 0x07: A..Z, D0..D9, ENTER=0x28, BACKSPACE=0x2A, SPACE=0x2C, CAPS_LOCK=0x39, стрелки, F11… */ }
object HidDescriptor { const val MOUSE_ID = 1; const val KEYBOARD_ID = 2; const val WHEEL_UNITS = 120
  fun build(fineScroll: Boolean): ByteArray }
```

- [ ] **Step 1: Среда.** `brew install --cask temurin@21 android-commandlinetools`, после със `sdkmanager` платформата и `platform-tools`. Създай двата модула. `core` има цели `jvm()` и `iosSimulatorArm64()`; `app` зависи от `core`. Ако AGP поиска друг Gradle, ползвай посочения от него.
- [ ] **Step 2: Тестове, които падат**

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
@Test fun descriptorSizesMatchReports() {           // малък парсер на дескриптори в тестовия код
  val p = parse(HidDescriptor.build(fineScroll = true))
  assertEquals(7 * 8, p.inputBits(1)); assertEquals(8 * 8, p.inputBits(2))
  assertEquals(8, p.outputBits(2)); assertEquals(8, p.featureBits(1))
  assertEquals(0, parse(HidDescriptor.build(fineScroll = false)).featureBits(1))
}
```

- [ ] **Step 3: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL (липсват класовете).
- [ ] **Step 4: Напиши** класовете. Състав на дескриптора:
  - Отчет 1 (Generic Desktop / Mouse): 3 бутона + 5 празни бита; X и Y по 16 бита, относителни, ±32767; Wheel 8 бита, ±127; AC Pan (Consumer 0x0238) 8 бита, ±127.
  - При `fineScroll` Wheel и AC Pan стоят всеки в своя Logical колекция с Resolution Multiplier (0x48) като Feature: по 2 бита, логически 0–1, физически 1–120, плюс 4 празни бита.
  - Отчет 2 (Keyboard): 8 бита модификатори, 1 празен байт, 6 клавиша; изход 5 светлинни индикатора + 3 празни бита.
- [ ] **Step 5: Пусни** `./gradlew :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:assembleDebug`. Очаква се BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `feat: project skeleton and HID reports`

---

### Task 2: Опашка към компютъра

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
interface HeldKeys { fun key(usage: Int, down: Boolean); fun mod(mod: Int, down: Boolean) }   // стои натиснат до пускане
class Output(link: HidLink, scheduler: Scheduler, keyIntervalMs: Long = 8) : PointerOut, KeyOut, HeldKeys {
  fun releaseAll()      // чисти чакащото, пуска натиснатото; недовършените пакети получават false
  fun linkLost()        // същото, без да праща нищо
}
```

Правила: пакет от клавиши е неделим. Движението и скролът вървят и по време на пакет. Натискане на бутон чака края на пакета, а движенията след него чакат бутона, за да не се смени редът. Преди пакет задържаните клавиши и модификатори се пускат и не се връщат сами; натискане по време на пакет се пренебрегва. Чакащи съседни движения се събират в едно. Изпращането е отложено с `scheduler.at(nowMs())`, така че натрупани докосвания се обработват преди него.

- [ ] **Step 1: Тестове, които падат.** `FakeLink(var up = true)` пази `sent`; `FakeScheduler.advanceBy(ms)` изпълнява настъпилото по ред.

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

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest --tests '*OutputTest'`. Очаква се FAIL.
- [ ] **Step 3: Напиши** `Output` по правилата горе.
- [ ] **Step 4: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 5: Commit** `feat: single output queue`

---

### Task 3: Bluetooth връзка

**Files:**
- Create: `app/…/CoreThread.kt`, `bluetooth/AndroidHidLink.kt`, `bluetooth/BluetoothAccess.kt`, `ui/MainActivity.kt`, `App.kt`
- Modify: `core/…/hid/HidLink.kt`, `AndroidManifest.xml` · Test: `app/src/androidTest/…/HidRegistrationTest.kt`

**Interfaces — Produces:**

```kotlin
data class HostId(val address: String)
sealed interface LinkState { object Unsupported; object BluetoothOff; object NoPermission; object Busy   // друго приложение държи профила
  object Waiting; data class Connecting(val host: HostId); data class Connected(val host: HostId, val name: String) }  // всички : LinkState
interface LinkListener { fun onState(s: LinkState); fun onFineScroll(enabled: Boolean); fun onCapsLock(on: Boolean) }
interface LinkControl { fun start(lastHost: HostId?); fun connect(host: HostId); fun stop() }
class AndroidHidLink(context: Context, core: CoreThread, listener: LinkListener) : HidLink, LinkControl
class CoreThread : Scheduler { fun post(block: () -> Unit) }    // HandlerThread, THREAD_PRIORITY_URGENT_DISPLAY
```

- [ ] **Step 1: Разрешения.** API 31+: `BLUETOOTH_CONNECT`, `BLUETOOTH_ADVERTISE` (за видимост). До API 30: `BLUETOOTH`, `BLUETOOTH_ADMIN` с `maxSdkVersion=30`. `BluetoothAccess` иска липсващите и отваря `ACTION_REQUEST_DISCOVERABLE` за 120 s само при натискане на „Нов компютър“.
- [ ] **Step 2: Тест на телефон, който пада:** `registersWithinFiveSeconds()` отваря `MainActivity`, дава разрешенията с `GrantPermissionRule` и чака `LinkState.Waiting`, `Connecting` или `Connected` до 5 s.
- [ ] **Step 3: Пусни** `./gradlew :app:connectedDebugAndroidTest`. Очаква се FAIL.
- [ ] **Step 4: Напиши** `AndroidHidLink`:
  - `getProfileProxy(HID_DEVICE)`: `false` или липса на отговор 3 s → `Unsupported`.
  - `registerApp` с подклас `SUBCLASS1_COMBO` и QoS `null`. Върнатото `true` не е успех; успехът е `onAppStatusChanged(registered = true)`. `false` на преден план → `Busy`.
  - `onSetReport` за Feature, отчет 1 → `onFineScroll(стойност ≠ 0)` и потвърждение с `reportError(device, ERROR_RSP_SUCCESS)`. `onGetReport` връща последното състояние с дължина според отчета. `onInterruptData`, отчет 2, бит 1 → `onCapsLock`.
  - Всички обратни извиквания минават през `core.post`.
  - `App` брои отворените екрани: при първия `start(lastHost)`, при нула `stop()`. Така завъртане и отваряне на настройките не късат връзката.
- [ ] **Step 5: Екран за проверка:** `MainActivity` показва състоянието с думи и временен бутон, който праща движение 50 точки надясно. За `Unsupported` текстът е: „Този телефон не позволява да работи като Bluetooth мишка. Производителят е изключил тази възможност и приложението не може да я включи.“
- [ ] **Step 6: Пусни** теста на Pixel 10 Pro, после на G100. Очаква се PASS; за G100 „Unsupported“ е валиден резултат. Запиши го в `docs/device-check.md`.
- [ ] **Step 7: Ръчно с Mac:** сдвои от Bluetooth настройките на Mac, натисни бутона, курсорът мърда. Скрий и върни приложението: връзката се възстановява сама. Запиши за колко секунди.
- [ ] **Step 8: Commit** `feat: bluetooth HID link`

---

### Task 4: Курсор, клик и мерене на отзивчивостта

**Files:**
- Create: `core/…/motion/{Acceleration,MotionConfig}.kt`, `gesture/{Intent,GestureConfig,GestureRecognizer}.kt`, `session/{PointerRouter,Session}.kt`, `app/…/ui/TrackpadView.kt`, `app/src/debug/…/LatencyLog.kt`
- Modify: `MainActivity.kt` (махни временния бутон), `App.kt` · Test: по един за `Acceleration`, `GestureRecognizer`, `PointerRouter`, `Session`

**Interfaces — Produces:**

```kotlin
data class Finger(val id: Int, val x: Float, val y: Float)                    // в dp
data class TouchFrame(val timeMs: Long, val fingers: List<Finger>)            // празен списък = всички вдигнати
sealed interface Intent {
  data class Move(val dx: Float, val dy: Float, val dtMs: Long) : Intent
  data class Click(val button: MouseButton) : Intent
  data class Press(val button: MouseButton) : Intent
  data class Release(val button: MouseButton) : Intent }                      // задачи 5 и 6 добавят още
fun interface InertiaQuery { fun isRunning(): Boolean }
class GestureRecognizer(config: () -> GestureConfig, scheduler: Scheduler, inertia: InertiaQuery, emit: (Intent) -> Unit) {
  fun onFrame(f: TouchFrame); fun cancel() }
class Acceleration(config: () -> MotionConfig) { fun apply(dx: Float, dy: Float, dtMs: Long): Pair<Int, Int> }
class PointerRouter(out: PointerOut, acceleration: Acceleration) { fun on(i: Intent) }
class Session(/* портовете */) : LinkListener { fun onTouch(f: TouchFrame); fun onTouchCancelled(); fun onHidden() }
```

Начални стойности: `moveSlopDp = 3`, `tapMaxMs = 200`, `landingGraceMs = 80` (още пръсти, кацнали дотогава, сменят жеста). Ускорение: множител 1,0 до 0,1 dp/ms, линейно до 3,5 при 1,5 dp/ms, по скоростта от настройките (0,25–4; начално 1).

- [ ] **Step 1: Тестове, които падат.** Помощникът `play("0:1@10,10 50:1@10,10 60:")` превръща запис „време:пръст@x,y“ в кадри.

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

`pressForTest` е помощна функция в тестовия код, не в `Session`.

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL.
- [ ] **Step 3: Напиши** частите в `core`. `Session` само свързва: докосвания → жестове → `PointerRouter` → `Output`.
- [ ] **Step 4: Напиши** `TrackpadView`: при докосване вика `requestUnbufferedDispatch(event)`, подава и историческите точки, превръща px в dp и праща през `core.post`. `ACTION_CANCEL` и загубен фокус → `onTouchCancelled()`. Тъмен фон, `FLAG_KEEP_SCREEN_ON`, скрити системни ленти, `systemGestureExclusionRects` по краищата, `configChanges` за завъртане.
- [ ] **Step 5: Пусни** `./gradlew :core:jvmTest :app:installDebug`. Очаква се PASS.
- [ ] **Step 6: Мери в телефона.** `LatencyLog` (само debug) записва времето от `MotionEvent.eventTime` до връщането на `sendReport`, за 60 s непрекъснато движение. Запиши p50, p95 и най-лошото за всеки телефон в `docs/latency.md`. Цел: p95 под 10 ms.
- [ ] **Step 7: Мери от край до край.** Забавен кадър (240 к/с), който хваща пръста и курсора: 10 тръгвания, средно и най-лошо, до същото число за тъчпада на Mac.
- [ ] **Step 8: Commit** `feat: cursor and click`
- [ ] **Step 9: СПРИ. Собственикът работи няколко минути и решава.** При „не“ опитай, по едно и с ново мерене: QoS с ниско закъснение в `registerApp`; изпращане на всяко второ движение; другия телефон. Без „да“ задача 5 не започва.

---

### Task 5: Десен клик, влачене и три пръста

**Files:** Modify: `gesture/*`, `session/PointerRouter.kt` · Create: `core/…/Haptics.kt`, `app/…/AndroidHaptics.kt` · Test: `GestureRecognizerTest.kt`

**Interfaces — Produces:** `Intent.HoldArmed`, `Intent.Swipe(val direction: Direction)`, `Intent.Zoom(val steps: Int)`; `enum class Direction { LEFT, RIGHT, UP, DOWN }`; `enum class Buzz { HOLD, LISTENING, NOTHING_HEARD, NO_LINK }`; `interface Haptics { fun play(b: Buzz) }`.

Начални стойности: `holdMs = 300`, `dragLiftGraceMs = 400`, `multiTapMaxMs = 250`, `swipeDp = 40`, `pinchStartDp = 16`, `zoomStepDp = 40`, `holdDrag = true`, `fastDrag = false`, `fastDragWaitMs = 200`.

- [ ] **Step 1: Тестове, които падат**

| Тест | Вход | Очаквани намерения |
|---|---|---|
| `twoFingerTapIsRightClick` | два пръста, 100 ms, без движение | `Click(RIGHT)` |
| `threeFingerTapIsMiddleClick` | три пръста, 100 ms | `Click(MIDDLE)` |
| `holdAndReleaseIsRightClick` | един пръст 350 ms, вдигане | `HoldArmed, Click(RIGHT)` |
| `holdAndMoveDrags` | 350 ms, движение 20 dp, вдигане, 500 ms | `HoldArmed, Press(LEFT), Move…, Release(LEFT)` |
| `briefLiftKeepsDragging` | като горе, ново докосване 200 ms след вдигането и движение | само един `Press` и един `Release`, накрая |
| `pauseAfterMovingDoesNotArm` | движение 20 dp, 500 ms на място, движение | само `Move` |
| `holdDragOffStillRightClicks` | `holdDrag=false`: задържане + движение; задържане + вдигане | `HoldArmed, Move…`; `HoldArmed, Click(RIGHT)` |
| `fastDragDelaysOnlyWhenOn` | `fastDrag=true`: докосване, второ след 100 ms и движение | `Press(LEFT), Move…, Release(LEFT)`, без `Click` |
| `fastDragSingleTapStillClicks` | `fastDrag=true`: едно докосване, 200 ms тишина | `Click(LEFT)` |
| `threeFingersSwipeOnce` | три пръста, 120 dp наляво | точно един `Swipe(LEFT)` |
| `pinchZoomsInSteps` | разстоянието расте с 90 dp | `Zoom(1)` два пъти |
| `lockedGestureStays` | движение с един пръст 20 dp, после втори пръст | само `Move` |
| `cancelDuringDragReleases` | влачене, `cancel()` | последното е `Release(LEFT)` |

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest --tests '*GestureRecognizerTest'`. Очаква се FAIL.
- [ ] **Step 3: Напиши** жестовете: по един малък клас за всеки (движение, задържане, няколко пръста) зад общ вътрешен интерфейс, а `GestureRecognizer` само избира кой от тях води. `HoldArmed` → `Buzz.HOLD`.
- [ ] **Step 4: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 5: Ръчно с Mac:** контекстно меню по двата начина; влачене на прозорец през целия екран с едно прехващане.
- [ ] **Step 6: Commit** `feat: full gesture set`

---

### Task 6: Скрол и инерция

**Files:** Create: `core/…/motion/ScrollMotion.kt` · Modify: `gesture/*`, `PointerRouter.kt`, `Session.kt` · Test: `ScrollMotionTest.kt`

**Interfaces — Produces:**

```kotlin
// Intent.Scroll(dx, dy, dtMs), Intent.ScrollEnd(vx, vy) в dp/ms, Intent.StopInertia
data class ScrollSettings(val speed: Float = 1f, val inertia: Boolean = true, val invert: Boolean = false)
class ScrollMotion(out: PointerOut, scheduler: Scheduler, settings: () -> ScrollSettings, hostIsMac: () -> Boolean) : InertiaQuery {
  var fine: Boolean; fun scroll(dx: Float, dy: Float); fun fling(vx: Float, vy: Float); fun stop() }
```

- Фино: 40 dp = 120 единици. Цели стъпки: една на 12 dp. Дробният остатък се пази.
- Инерция: `v(t) = v0·e^(−t/325 ms)`, стъпка 8 ms, тръгва от 0,15 dp/ms, спира под 0,02 dp/ms.
- Посока, при която съдържанието следва пръстите (y расте надолу): Windows и Linux `wheel = +dy`, `pan = −dx`; Mac `wheel = −dy`, `pan = +dx`, защото macOS сам обръща колелото при включено „Natural scrolling“ (по подразбиране). `invert` обръща и двете.

- [ ] **Step 1: Тестове, които падат**

```kotlin
@Test fun fineScrollUsesHighResolution() { s.fine = true; s.scroll(0f, 40f); assertEquals(120, out.wheelSum) }
@Test fun coarseKeepsRemainder() { repeat(4) { s.scroll(0f, 6f) }; assertEquals(2, out.wheelSum) }
@Test fun macReversesBothAxes() { mac = true; s.scroll(12f, 12f); assertEquals(-1, out.wheelSum); assertEquals(1, out.panSum) }
@Test fun flingDecaysAndEnds() { s.fling(0f, 1f); assertTrue(s.isRunning()); sched.advanceBy(3000); assertFalse(s.isRunning()) }
@Test fun stopIsImmediate() { s.fling(0f, 1f); sched.advanceBy(50); s.stop(); val n = out.wheelSum; sched.advanceBy(1000); assertEquals(n, out.wheelSum) }
@Test fun touchDuringInertiaStopsWithoutClick() { inertia = true; play("0:1@10,10 50:"); assertEquals(listOf(StopInertia), intents) }
```

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL.
- [ ] **Step 3: Напиши** `ScrollMotion` и двупръстовия жест (праг 8 dp за общо движение; който от скрол и щипване мине прага пръв, печели). `onFineScroll` от връзката задава `fine`. Прекъсване и скриване викат `stop()`.
- [ ] **Step 4: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 5: Сравни на Mac** дескриптор с `fineScroll` и без него, с ново сдвояване за всеки (компютърът помни стария). Запиши в `docs/latency.md` дали Mac включва финия режим и кое е по-гладко. Избраното от собственика става по подразбиране.
- [ ] **Step 6: Commit** `feat: scrolling with inertia`

---

### Task 7: Компютри и команди по система

**Files:** Create: `core/…/command/*`, `profile/*`, `app/…/storage/JsonProfileStore.kt`, `app/…/ui/FirstConnectDialog.kt` · Modify: `Session.kt`, `App.kt` · Test: `CommandTableTest.kt`, `ProfileJsonTest.kt`

**Interfaces — Produces:**

```kotlin
enum class HostOs { MAC, WINDOWS, LINUX_GNOME, LINUX_KDE }
enum class SystemCommand { DESKTOP_LEFT, DESKTOP_RIGHT, OVERVIEW, SHOW_DESKTOP, BACK, FORWARD, ZOOM_IN, ZOOM_OUT }
class CommandTable { fun stroke(os: HostOs, c: SystemCommand, overrides: Map<SystemCommand, KeyStroke>): KeyStroke }
@Serializable data class ComputerProfile(val id: HostId, val name: String, val os: HostOs,
  val layout: LayoutId = LayoutId.PHONETIC_TRADITIONAL, val switch: LanguageSwitch = LanguageSwitch.Manual,
  val usual: Language = Language.OTHER, val current: Language = usual, val overrides: Map<SystemCommand, KeyStroke> = emptyMap())
@Serializable data class AppSettings(/* GestureConfig превключватели, скорост на курсора, ScrollSettings,
  swipeNavigates = false, visibleButtons = false, spokenPunctuation = true, newLineIsEnter = false */)
interface ProfileStore { fun load(id: HostId): ComputerProfile?; fun save(p: ComputerProfile); fun all(): List<ComputerProfile>; var last: HostId? }
interface SettingsStore { fun load(): AppSettings; fun save(s: AppSettings) }
enum class Language { BULGARIAN, OTHER }
enum class LayoutId { BDS, PHONETIC_TRADITIONAL, PHONETIC_NEW }
@Serializable sealed interface LanguageSwitch { object Manual; data class Toggle(val stroke: KeyStroke)
  data class Direct(val toBulgarian: KeyStroke, val back: KeyStroke?) }        // всички : LanguageSwitch
```

| Команда | Mac | Windows | GNOME | KDE |
|---|---|---|---|---|
| DESKTOP_LEFT / RIGHT | Ctrl+←/→ | Ctrl+Win+←/→ | Super+PageUp/PageDown | Ctrl+Meta+←/→ |
| OVERVIEW | Ctrl+↑ | Win+Tab | Super (само) | Meta+W |
| SHOW_DESKTOP | F11 | Win+D | Super+D | Meta+D |
| BACK / FORWARD | Cmd+[ / Cmd+] | Alt+←/→ | Alt+←/→ | Alt+←/→ |
| ZOOM_IN / OUT | Cmd+= / Cmd+- | Ctrl+= / Ctrl+- | Ctrl+= / Ctrl+- | Ctrl+= / Ctrl+- |

Съдържанието следва пръстите: `Swipe(LEFT)` → `DESKTOP_RIGHT`, `Swipe(RIGHT)` → `DESKTOP_LEFT`; при `swipeNavigates` съответно `FORWARD` и `BACK`. `UP` → `OVERVIEW`, `DOWN` → `SHOW_DESKTOP`.

- [ ] **Step 1: Тестове, които падат:** `everyCellOfTheTable()` проверява 32-те стойности; `overrideWins()`; `swipeLeftGoesRight()`; `roundTrip()` записва и чете профил с `Direct` и две смени; `unknownFieldsAreIgnored()`; `brokenJsonGivesNullNotCrash()`.
- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL.
- [ ] **Step 3: Напиши** (`HostId` и `KeyStroke` също стават `@Serializable`) таблицата, профилите и `JsonProfileStore` (файл в `filesDir`, запис през временен файл и преименуване).
- [ ] **Step 4: Първо свързване:** непознат компютър отваря `FirstConnectDialog` за система, подредба и превключване. Дотогава мишката работи с профил Mac.
- [ ] **Step 5: Пусни** `./gradlew :core:jvmTest :app:installDebug`. Очаква се PASS. На Mac провери трите пръста и щипването, включително при българска подредба; комбинация, която не работи, се сменя в таблицата.
- [ ] **Step 6: Commit** `feat: per-computer profiles and system commands`

---

### Task 8: Подредби

**Files:** Create: `core/…/layout/Layout.kt`, `Layouts.kt` · Test: `LayoutsTest.kt`

**Interfaces — Produces:**

```kotlin
class Layout(val id: LayoutId, private val map: Map<Char, KeyStroke>) {
  fun encode(text: String, capsLock: Boolean): Encoded }        // capsLock обръща Shift само при букви
data class Encoded(val strokes: List<KeyStroke>, val skipped: String)
object Layouts { fun get(id: LayoutId): Layout; const val PROBE = "чшщъьюяжв йцф ЧШЩ .,?!" }
```

Букви по клавиши (ред `` ` `` · `q…]` · `a…'` · `\` · `z…/`):

| Подредба | `` ` `` | q w e r t y u i o p [ ] | a s d f g h j k l ; ' | \ | z x c v b n m , . / |
|---|---|---|---|---|---|
| БДС | – | , у е и ш щ к с д з ц ; | ь я а о ж г т н в м ч | – | ю й ъ э ф х п р л б |
| Фонетична традиционна | ч | я в е р т ъ у и о п ш щ | а с д ф г х й к л ; ' | ю | з ь ц ж б н м , . / |
| Фонетична нова | ю | ч ш е р т ъ у и о п я щ | а с д ф г х й к л ; ' | ь | з ж ц в б н м , . / |

Знаци: при фонетичните `. , / ;` са на място, `?` = Shift+`/`, `!` = Shift+1, `:` = Shift+`;`. При БДС `.` = `=`, `,` = q, `?` = Shift+2, `!` = Shift+1, `:` = Shift+7. Цифрите и интервалът са на място навсякъде.

Първите две са сверени с macOS и xkeyboard-config, третата само с xkeyboard-config. Отговарящите имена в Windows не са сверени; там решава пробният текст.

- [ ] **Step 1: Тестове, които падат**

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

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest --tests '*LayoutsTest'`. Очаква се FAIL.
- [ ] **Step 3: Напиши** трите подредби.
- [ ] **Step 4: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 5: Commit** `feat: bulgarian keyboard layouts`

---

### Task 9: Знаци и въвеждане

**Files:** Create: `core/…/text/TextComposer.kt`, `typing/Typist.kt`, `typing/LanguageSwitch.kt` · Test: `TextComposerTest.kt`, `TypistTest.kt`

**Interfaces**
- Consumes: `KeyOut`, `Layout`, `ComputerProfile`, `LanguageSwitch`.
- Produces:

```kotlin
class TextComposer(spokenPunctuation: () -> Boolean) {
  fun compose(raw: String): String        // '\n' за нов ред
  fun caretMoved()                        // следващата започва с главна буква и без интервал
  fun undoLast() }                        // връща състоянието отпреди последния compose
class Typist(out: KeyOut, profile: () -> ComputerProfile, saveLanguage: (Language) -> Unit, capsLock: () -> Boolean, newLine: () -> KeyStroke) {
  fun type(text: String, onDone: (TypeResult) -> Unit)
  fun undo(): Boolean; fun retypeInOtherLanguage(): Boolean     // false, ако няма сигурна последна диктовка
  fun caretMoved() }
data class TypeResult(val completed: Boolean, val skipped: String)
```

Език: ако `current ≠ BULGARIAN`, първо превключване и `Pause(120)`; накрая, ако езикът не е обичайният, връщане. `Direct` без `back` не се връща. `retypeInOtherLanguage` изтрива, обръща `current` и въвежда същия текст по същите правила. Един `type` е един пакет. Изтриването е по един Backspace за всеки въведен знак, без пропуснатите. При `Toggle` с Caps Lock обръщането на Shift е изключено.

- [ ] **Step 1: Тестове за знаците, които падат**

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

- [ ] **Step 2: Тестове за въвеждането, които падат.** Проверяват списъка `KeyStep`, подаден на `KeyOut`:

| Тест | Очаквано |
|---|---|
| `togglesAroundText` | превключване, пауза 120, букви, превключване |
| `bulgarianAsUsualNeverSwitches` | само букви |
| `manualNeverSwitches` | само букви |
| `directUsesItsOwnBack` | `toBulgarian`, букви, `back` |
| `directWithoutBackStays` | без връщане; `saveLanguage(BULGARIAN)` |
| `undoDeletesExactly` | „ две“ → 4 × Backspace; втори `undo()` връща `false` |
| `undoIgnoresSkipped` | „а€б“ → 2 × Backspace |
| `retypeFlipsTheGuess` | при `current=OTHER`: Backspace × n, букви без превключване отпред, превключване накрая |
| `caretMovedDisablesUndo` | `undo()` и `retype…()` връщат `false` |
| `interruptedTypingCannotBeUndone` | `completed=false` → `undo()` връща `false` |
| `capsLockAsSwitchKeepsShift` | `Toggle(CAPS_LOCK)` при светещ Caps Lock: „А“ пак е с Shift, „а“ без |
| `newLineUsesSetting` | `\n` → Shift+Enter; с настройка → Enter |

- [ ] **Step 3: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL.
- [ ] **Step 4: Напиши** двата класа. `Session` вика `caretMoved()` на двата при клик, натиснат бутон и системна команда, но не при движение и скрол.
- [ ] **Step 5: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 6: Ръчно на Mac** с временен debug бутон: въведи `Layouts.PROBE` в TextEdit с трите подредби, после изречение с превключване от английски. Ако първите букви излизат на латиница, увеличи паузата и запиши стойността.
- [ ] **Step 7: Commit** `feat: typing with language switching and undo`

---

### Task 10: Микрофон и разпознаване

**Files:** Create: `tools/fetch-speech.sh`, `app/…/audio/MicRecorder.kt`, `app/…/speech/SherpaRecognizer.kt`, `NOTICE.md`, `core/…/dictation/Ports.kt` · Modify: `app/build.gradle.kts`, манифест, `.gitignore` · Test: `app/src/androidTest/…/SherpaRecognizerTest.kt`, `ManifestTest.kt`

**Interfaces — Produces:**

```kotlin
interface Recorder { fun start(onReady: () -> Unit, onError: () -> Unit); fun stop(): FloatArray }   // 16 kHz, моно, −1..1
interface SpeechRecognizer { fun recognize(samples: FloatArray, onText: (String) -> Unit) }          // "" = нищо; пази реда
```

- [ ] **Step 1: `fetch-speech.sh`** сваля `sherpa-onnx-static-link-onnxruntime-2.0.4.aar` от изданието `v2.0.4` на `k2-fsa/sherpa-onnx` в `app/libs/`, проверява SHA-256 `0a8a733aeec4da28f0a22375606ee1c7d8b9c7125babd707a9a0d4e3a3975087` и спира при разлика. Копира `encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx` и `tokens.txt` от папката, подадена като аргумент, в `app/src/main/assets/speech/` и проверява размерите 72828389, 540689, 259417 и 7119 байта. Пускане: `tools/fetch-speech.sh ~/projects/glas-bg/web/dictation/models`.
- [ ] **Step 2: Тестове, които падат:** `recognisesKnownPhrase()` пуска WAV от 16 kHz с „добър ден“, записан от собственика, и очаква „добър ден“; `silenceGivesEmpty()` подава 2 s нули; `noInternetPermission()` проверява, че `PackageManager` не показва `INTERNET` за приложението.
- [ ] **Step 3: Пусни** `./gradlew :app:connectedDebugAndroidTest`. Очаква се FAIL.
- [ ] **Step 4: Напиши** `SherpaRecognizer`: `OfflineRecognizer(assetManager, config)`, `modelType = "transducer"`, `decodingMethod = "modified_beam_search"`, `numThreads = 2`; зарежда се веднъж във фонова нишка, заявките вървят една по една. Запис с твърде нисък звук връща "" без разпознаване. `noCompress` за `onnx`. `MicRecorder`: `AudioRecord` с `VOICE_RECOGNITION`, само в паметта, `onReady` след първия прочетен буфер.
- [ ] **Step 5: `NOTICE.md`** с авторството на модела, sherpa-onnx и ONNX Runtime от `glas-bg/NOTICE.md`.
- [ ] **Step 6: Пусни** същата команда. Очаква се PASS. Запиши в `docs/latency.md` времето за разпознаване на 5 s реч за всеки телефон.
- [ ] **Step 7: Commit** `feat: offline speech recognition`

---

### Task 11: Диктовка и горна ивица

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

Числа: микрофонът тръгва след 200 ms, най-дълъг запис 60 s (после се държи като пускане).

- [ ] **Step 1: Тестове, които падат**

| Тест | Очаквано |
|---|---|
| `shortPressDoesNothing` | пускане на 150 ms: микрофонът не е тръгвал, няма вибрация |
| `buzzesWhenMicIsReady` | `LISTENING` идва след `onReady`, не при натискането |
| `typesOnRelease` | текстът се въвежда и се вижда в полето |
| `emptyResult` | `NOTHING_HEARD`, поле „не чух нищо“, нищо въведено |
| `noLinkMeansNoRecording` | `NO_LINK`, поле „няма връзка“, микрофонът не е тръгвал |
| `secondPressWhileRecognising` | двата текста се въвеждат в реда на говорене, дори второто пускане да е преди първия резултат |
| `linkLostBeforeResult` | текстът е в полето, нищо не е въведено и след ново свързване |
| `linkLostWhileRecording` | микрофонът спира, `NO_LINK` |
| `longRecordingStopsItself` | на 60 s записът спира и текстът се въвежда; последващото пускане не прави нищо |
| `micErrorIsShown` | поле „микрофонът не е достъпен“, нищо въведено |
| `skippedCharactersAreShown` | полето показва „пропуснати: €“ |
| `undoAfterClickIsRefused` | нищо изтрито, поле „мястото на курсора е сменено“ |

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest --tests '*DictationFlowTest'`. Очаква се FAIL.
- [ ] **Step 3: Напиши** `DictationFlow`. Състоянието на `TextComposer` се сменя чак когато текстът тръгва за въвеждане; отказан текст го връща с `undoLast()`.
- [ ] **Step 4: Напиши** `StripView`: вляво „ГОВОРИ“, вдясно едноредово поле. Плъзгане по полето с 48 dp наляво → `undo`, надясно → `retype`, задържане 500 ms → настройките. Пръст, започнал в ивицата, остава неин. `StripView` дава само събития и не познава `TrackpadView`. `RECORD_AUDIO` се иска при първото натискане.
- [ ] **Step 5: Пусни** `./gradlew :core:jvmTest :app:installDebug`. Очаква се PASS.
- [ ] **Step 6: Ръчно с Mac:** диктовка, докато другата ръка мести курсора; отмяна; поправка на езика; диктовка в чат с „нов ред“, без съобщението да се изпрати.
- [ ] **Step 7: Commit** `feat: push-to-talk dictation`

---

### Task 12: Стрелки и числа

**Files:** Create: `core/…/panel/{Panel,StickyMods,PanelKeys}.kt`, `app/…/ui/panel/{PanelHost,KeyGridView,ArrowsPanel,NumbersPanel}.kt` · Modify: `StripView.kt`, `Session.kt`, `App.kt`, `Haptics.kt`, `TextComposer.kt`, `Typist.kt`, `ComputerProfile.kt`, `AppSettings.kt` · Test: `StickyModsTest.kt`, `PanelKeysTest.kt`, `TextComposerTest.kt`, `app/src/androidTest/…/PanelSwitchTest.kt`

**Interfaces**
- Consumes: `HeldKeys`, `Scheduler`, `Layout`, `ComputerProfile`, `Haptics`.
- Produces:

```kotlin
enum class PanelId { TRACKPAD, ARROWS, NUMBERS }
class PanelSwitch(onLeave: () -> Unit, onChange: (PanelId) -> Unit) { val current: PanelId; fun tap(p: PanelId) }  // същият бутон → TRACKPAD
enum class PanelKey { UP, DOWN, LEFT, RIGHT, N0, N1, N2, N3, N4, N5, N6, N7, N8, N9, COMMA, POINT, PLUS, MINUS, TIMES, DIVIDE, ENTER, BACKSPACE }
class PanelKeys(held: HeldKeys, profile: () -> ComputerProfile, onCaretMoved: () -> Unit, onTyped: () -> Unit) {
  fun press(k: PanelKey); fun release(k: PanelKey) }
enum class PanelMod { WORD, SHIFT }                              // WORD е бутонът „Ctrl“
class StickyMods(held: HeldKeys, scheduler: Scheduler, wordMod: () -> Int, onChange: (Set<PanelMod>) -> Unit) {
  fun press(m: PanelMod); fun release(m: PanelMod); fun keyUsed(); fun clear() }
// ComputerProfile: val wordMod: Int? = null   (null → ALT при MAC, CTRL при останалите)
// AppSettings: keyVibration = true; Buzz.KEY; TextComposer.typedOutside(); Typist.typedOutside()
```

- Стрелки: 0x52 нагоре, 0x51 надолу, 0x50 наляво, 0x4F надясно. Цифрите: горният ред (0x1E–0x27). `/ * − +`: цифров блок 0x54–0x57, защото не зависят от езика и Num Lock. Enter 0x28, Backspace 0x2A.
- Точка и запетая: при `current = BULGARIAN` от подредбата на компютъра, иначе 0x37 и 0x36.
- Модификатор остава включен, ако е пуснат до 200 ms и между натискането и пускането няма друг клавиш (`keyUsed`). Следващото докосване го изключва.
- Стрелка и Enter → `caretMoved()`. Цифра, знак и Backspace → `typedOutside()`: отмяната е изключена, следващата диктовка започва с интервал и малка буква.

- [ ] **Step 1: Тестове, които падат**

| Тест | Очаквано |
|---|---|
| `holdingShiftReleasesOnLift` | Shift надолу, ← надолу и нагоре, Shift нагоре: накрая няма модификатор |
| `tapLatchesUntilNextTap` | кратко докосване: `SHIFT` остава и след две стрелки; второ докосване го пуска |
| `slowPressDoesNotLatch` | 400 ms без друг клавиш: пуснат |
| `macWordButtonIsOption` | при Mac `ALT`, при Windows `CTRL`, при `wordMod = GUI` → `GUI` |
| `digitsUseTopRow` | `N0` → 0x27, `N1` → 0x1E, `N9` → 0x26 |
| `pointFollowsBdsOnlyInBulgarian` | БДС: `BULGARIAN` → 0x2E; `OTHER` → 0x37 |
| `digitThenDictation` | `typedOutside()`, после `compose("лева")` → „ лева“ |
| `arrowThenDictation` | `caretMoved()`, после `compose("лева")` → „Лева“ |
| `sameButtonReturnsToTrackpad` | `tap(ARROWS)` два пъти → `TRACKPAD`; `ARROWS`, после `NUMBERS` → `NUMBERS` |
| `leavingAPanelReleasesEverything` | задържан Shift и ←, смяна: последният отчет е `Keyboard(0, 0)` |
| `dictationClearsTheLatch` | включен Shift, въведена диктовка: буквите са без чужд Shift и бутонът не свети |

- [ ] **Step 2: Пусни** `./gradlew :core:jvmTest`. Очаква се FAIL.
- [ ] **Step 3: Напиши** частите в `core`. `Session` при смяна вика `releaseAll()`, `StickyMods.clear()`, спира инерцията и отказва започнатия жест. `StickyMods.clear()` се вика и преди въвеждане на диктовка, при скриване и при прекъсната връзка.
- [ ] **Step 4: Напиши** изгледите. `KeyGridView` рисува клавиши по подадено описание и дава само събития; `ArrowsPanel` и `NumbersPanel` са две описания с подредбата от дизайна. `PanelHost` показва точно един панел и познава само `View`. Пръст принадлежи на клавиша, на който е кацнал; няколко пръста работят едновременно. `StripView` получава двата бутона и свети активния. При завъртане панелът остава, при ново отваряне е тъчпадът.
- [ ] **Step 5: Пусни** `./gradlew :core:jvmTest :app:connectedDebugAndroidTest`. `PanelSwitchTest` сменя трите панела и проверява, че се вижда само един. Очаква се PASS.
- [ ] **Step 6: Ръчно с Mac:** задържана стрелка се повтаря; Shift + стрелка маркира; ⌥ + стрелка прескача дума; числа, запетая и точка в таблица при английски и при български.
- [ ] **Step 7: Commit** `feat: arrow and number panels`

---

### Task 13: Настройки

**Files:** Create: `app/…/ui/settings/{SettingsActivity,TouchScreen,ScrollScreen,DictationScreen,ComputersScreen,ComputerScreen,LayoutProbeScreen}.kt`, `ui/ButtonBarView.kt`, `core/…/typing/LayoutProbe.kt` · Test: `LayoutProbeTest.kt`, `app/src/androidTest/…/SettingsTest.kt`

**Interfaces — Produces:** `class LayoutProbe(out: KeyOut) { fun type(id: LayoutId) }`: въвежда номера на варианта, `Layouts.PROBE` и Shift+Enter, без да превключва езика.

- [ ] **Step 1: Екраните:**
  - **Докосване:** скорост на курсора, влачене със задържане, бързо влачене (с бележка „бави всеки клик“), видими бутони, три пръста настрани: десктопи или назад/напред, вибрация при клавиш.
  - **Скрол:** скорост, инерция, обратна посока.
  - **Диктовка:** изговорени знаци; „нов ред“ = Shift+Enter или Enter (с бележка „в чат може да изпрати съобщението“).
  - **Компютри:** списък, активният отгоре, „Нов компютър“, избор и забравяне. „Забрави“ маха само профила; сдвояването се маха от Bluetooth настройките.
  - **Компютър:** система, обичаен език, подредба, превключване (`Win+Space`, `Alt+Shift`, `Ctrl+Shift`, `Ctrl+Space`, `Caps Lock`, собствена, направо за български с незадължително връщане — отбелязано „препоръчително“, ръчно), бутонът Ctrl при стрелките праща `Ctrl`, `Option`/`Alt` или `Cmd`/`Win`, „Сега компютърът е на: български/друг“, смяна на всяка команда.
  - **Пробен текст:** „Включи български на компютъра и отвори празен документ“, въвежда трите варианта, потребителят посочва верния.
- [ ] **Step 2: Тестове, които падат:** `probeTypesAllVariantsWithoutSwitching()`; `settingsSurviveRestart()`; `openingSettingsKeepsTheLink()` (състоянието остава `Connected` или `Waiting`, без ново регистриране); `hiddenButtonsTakeNoSpace()`.
- [ ] **Step 3: Пусни** `./gradlew :core:jvmTest :app:connectedDebugAndroidTest`. Очаква се FAIL.
- [ ] **Step 4: Напиши** екраните. Всеки получава само `SettingsStore` или `ProfileStore` и съобщава промяна; `Session` чете новите стойности през функциите, с които вече е създаден. `ButtonBarView` праща `Press`/`Release` за ляв и десен.
- [ ] **Step 5: Пусни** същата команда. Очаква се PASS.
- [ ] **Step 6: Commit** `feat: settings`

---

### Task 14: Проверка на цялото

**Files:** Create: `docs/acceptance.md`, `README.md`

- [ ] **Step 1: Диктовка:** 30 изречения свободна реч от собственика. Запиши дял грешни думи и време от пускане до първа буква за всеки телефон.
- [ ] **Step 2: Отзивчивост:** повтори меренето от задача 4 с готовото приложение, включително докато се въвежда диктовка. p95 остава под 10 ms.
- [ ] **Step 3: Прекъсвания на Mac**, всяко по три пъти: изключен Bluetooth по време на влачене; скрито приложение по време на влачене; скрито приложение с включен Shift и задържана стрелка; изключен Bluetooth по време на диктовка; входящо обаждане. Никъде не остава натиснат бутон или клавиш.
- [ ] **Step 4: Телефони:** Pixel 10 Pro и G100 (ако става). Телефон с Android 10 или 11, а ако няма такъв, емулатор само за разрешенията и екраните. Запиши кое не е проверено на истински телефон.
- [ ] **Step 5: Windows и Linux**, ако има достъп: сдвояване, скрол, трите пръста, пробен текст. Каквото не е проверено, се пише като непроверено.
- [ ] **Step 6:** `./gradlew :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:connectedDebugAndroidTest :app:assembleRelease`. Очаква се BUILD SUCCESSFUL.
- [ ] **Step 7: Commit** `docs: acceptance results`
