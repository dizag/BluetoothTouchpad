# LoudLens Inside the Trackpad Application: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One application in which a LoudLens button opens the magnifier, and the read text can be typed on the computer.

**Architecture:** `:magnifier` becomes an Android library that knows its host by two small interfaces. `:app` implements them, opens the screen and types the text through the existing `Typist`, in pieces decided by pure code in `:core`. What both sides need of threads and observing lives once, in `:shared`.

**Tech Stack:** Kotlin 2.5.0 multiplatform, AGP 9.5.3, Gradle 9.9.4, JDK 21, Android views.

**Spec:** `docs/superpowers/specs/2026-12-30-joined-app-design.md`

## Global Constraints

- SOLID and DRY in every class. The trackpad knows nothing of the camera; the magnifier knows nothing of Bluetooth, keys or layouts. One view does not affect another.
- `core`, `magnifier-core` and `shared` have no `android.*` and no `java.*`, and compile for iosSimulatorArm64.
- No `android.permission.INTERNET` and no `android.permission.ACCESS_NETWORK_STATE` in the merged manifest.
- No text, photo or sound is logged or written to a file.
- Texts for the person: English by default, Bulgarian and French beside it. The button is `LoudLens` in all three.
- compileSdk 37 minor 2, buildTools 37.0.0, minSdk 29, targetSdk 37, arm64-v8a only. No new download: build with `./gradlew --offline`.
- Application id `io.github.dizag.trackpad`; one launcher entry.
- Tests first. No build warnings. Public text, comments and commits in English.
- `Output`, `TypingBatch` and `Turns` are not changed; `Typist` only gets the interface of Task 4.

## Review Focus

1. The phone is turned while text is being typed: typing goes on and the button is still Stop (Task 5).
2. The link is lost in the middle: the button becomes disabled with its reason, and nothing is typed when the link returns (Task 4).
3. A recipe in Bulgarian with Latin words and numbers inside ("200 г Nutella"): both alphabets arrive, no letter is skipped (Task 3).
4. Send is pressed twice quickly: the text is typed once (Task 4).
5. A line longer than 100 characters without a space: it is cut and nothing is lost or doubled (Task 3).

### Task 1: One application

**Files:**
- Modify: `gradle/libs.versions.toml`, root `build.gradle.kts`, `magnifier/build.gradle.kts`, `app/build.gradle.kts`, both manifests
- Modify: `magnifier/.../ui/MagnifierActivity.kt`, `app/.../App.kt`
- Delete: `magnifier/.../MagnifierApp.kt`, launcher icon and filter of the magnifier
- Create: `magnifier/.../MagnifierHost.kt`
- Test: `app/src/androidTest/.../ManifestTest.kt`, `app/src/test/.../ui/MagnifierLanguageTest.kt` or the nearest existing home

**Interfaces:**
- Produces: `interface MagnifierHost { val magnifierParts: MagnifierParts; fun inChosenLanguage(base: Context): Context }`, implemented by `App`, reached through `applicationContext`.
- Produces: `MagnifierActivity`, not exported, no launcher filter, opened by an explicit `Intent`.

- [ ] **Step 1:** Add the `com.android.library` alias (same AGP version) and make `:magnifier` a library; `:app` depends on it. Everything that must hold in the final APK (`noCompress onnx`, keepDebugSymbols, abi filter, resolution consistency) holds in `:app`; the checks of the model files still run on a clean build.
- [ ] **Step 2:** Prefix with `magnifier_` every resource whose name is in both modules (`app_name`, `language_bulgarian`, color `screen`, and any other a comparison of all values, layouts, drawables, ids and xml files shows). Set `resourcePrefix` only if it adds no warnings.
- [ ] **Step 3:** Extend the manifest test: exactly one launcher activity; `MagnifierActivity` not exported; permissions are exactly those of the trackpad plus CAMERA; `allowBackup` false.
- [ ] **Step 4:** `App` makes `MagnifierParts` lazily, so nothing of the magnifier is loaded before LoudLens is opened. The rule "the chosen language, and recreate if it changed" exists once and serves `TranslatedActivity` and the host.
- [ ] **Step 5:** Move or keep the tests of the magnifier so that all of them still run: JVM tests in `:magnifier`, device tests compiled by `:magnifier:compileDebugAndroidTestKotlin` with a test host application.
- [ ] **Step 6:** Full check of all modules; inspect the merged manifest and that the APK holds `libsherpa-onnx-jni.so`, `libonnxruntime.so`, `libonnxruntime4j_jni.so` once each. Commit.

### Task 2: What both sides need exists once

**Files:**
- Create: module `:shared` (`io.github.dizag.shared`, KMP jvm + iosSimulatorArm64, as `:core` is configured): `TaskQueue.kt`, `Observed.kt`, `LoadedOnce.kt` with `Answer` and `attempt`
- Modify: every user of the two `TaskQueue`s, `Observed`, `LoadedOnce`; `QueuedRecognizer` where `LoadedOnce` does the same
- Test: the tests of the moved classes move with them

**Interfaces:**
- Produces: `fun interface TaskQueue { fun post(block: () -> Unit) }`; `interface Observed<T> { fun observe(observer: (T) -> Unit); fun stopObserving(observer: (T) -> Unit) }`; `LoadedOnce` with its present signature.

- [ ] **Step 1:** Move the three with their tests; behaviour does not change. What needs `java.*` (`asExecutor`) stays on the Android side.
- [ ] **Step 2:** Express `QueuedRecognizer` through `LoadedOnce` if every one of its existing tests stays as it is. If one would have to change, leave it and say in the report which and why.
- [ ] **Step 3:** Full check. Commit.

### Task 3: What is typed, and in which pieces

**Files:**
- Create: `core/.../typing/PlainText.kt`, `core/.../typing/TextPieces.kt`
- Test: `PlainTextTest.kt`, `TextPiecesTest.kt`

**Interfaces:**
- Produces: `internal fun String.withPlainMarks(): String`; `internal data class TextPiece(val text: String, val language: Language)`; `internal fun piecesOf(text: String, longest: Int = 100): List<TextPiece>`.

- [ ] **Step 1: Failing tests**, with these values:
  - `"½ ч.л."` → `"1/2 ч.л."`; `"1½ кг"` → `"1 1/2 кг"`; `"10–12"` → `"10-12"`; `"„Да“ «oui»"` → `"\"Да\" \"oui\""`; `"и…"` → `"и..."`; no-break and thin spaces → a space; `"2×3"` → `"2x3"`; `"•"` at a line start → `"-"`; all of ¼ ½ ¾ ⅓ ⅔ ⅛ ⅜ ⅝ ⅞.
  - `"200 г Nutella и мляко"` → pieces in BULGARIAN, OTHER, BULGARIAN, whose texts joined are the input.
  - digits, spaces and marks go with the letters before them, and at the start with the first letters after them; a text without letters is OTHER.
  - a 250-letter word gives three pieces of 100, 100 and 50; a long line is cut after a space; no piece is empty; for each test text the pieces joined give the input.
- [ ] **Step 2:** Implement, run `:core:jvmTest`, compile for iOS. Commit.

### Task 4: Sending

**Files:**
- Create: `core/.../typing/PageTyping.kt`
- Modify: `core/.../typing/Typist.kt` only by extracting an interface it implements
- Test: `PageTypingTest.kt`, with the real `Typist` over `FakeKeyOut`

**Interfaces:**
- Consumes: `piecesOf`, `withPlainMarks`, `TypeResult`.
- Produces: `fun interface TextTyping { fun type(text: String, language: Language, onDone: (TypeResult) -> Unit) }`, implemented by `Typist`.
- Produces: `class PageTyping(typing: TextTyping, connected: () -> Boolean, onTyped: () -> Unit, onState: (PageTypingState) -> Unit) : LinkListener { fun send(text: String); fun stop() }`.
- Produces: `sealed interface PageTypingState { data object NoComputer; data class Ready(val skipped: String = ""); data object Typing }`.

- [ ] **Step 1: Failing tests:** pieces are given one at a time; `send` while typing does nothing; `send` with no computer types nothing; `stop` lets the current piece end and gives no other, then `Ready`; a new `send` after a stop but before the piece ended is ignored; a piece answered `completed = false` ends the sending; a lost link gives `NoComputer`, a new link `Ready`, and nothing is typed by itself; `skipped` holds each skipped character once, in order; `onTyped` is called once after a whole or stopped text and not after a lost one; an empty text types nothing.
- [ ] **Step 2:** Implement. Run the core tests. Commit.

### Task 5: The LoudLens button and the Send button

**Files:**
- Create: `magnifier-core/.../TextOutlet.kt`
- Modify: `app` main activity, both `activity_main.xml`, strings (3), `App.kt`; `magnifier` `ScreenContent.kt`, `MagnifierView.kt`, `ScreenWishes`, `MagnifierActivity.kt`, `MagnifierHost.kt`, `activity_magnifier.xml`, strings (3)
- Create: `app/.../PageOutlet.kt` (the adapter: posts to the core thread, publishes on the screen's)
- Test: `ScreenContentTest`, `PageOutletTest`, device tests of the two screens (compiled)

**Interfaces:**
- Consumes: `PageTyping`, `PageTypingState`, `Observed`, `TaskQueue`.
- Produces: `interface TextOutlet { val state: Observed<OutletState>; fun send(text: String); fun stop() }`; `sealed interface OutletState { data object Closed; data class Open(val skipped: String); data object Sending }`; `MagnifierHost.outlet: TextOutlet`.

- [ ] **Step 1: Failing tests:** `contentOf` gives the send button HIDDEN while aiming, DISABLED with the reason when `Closed`, ENABLED when `Open` and there is text, "Stop" when `Sending`; the skipped characters are a notice under the text that does not take the place of a reading notice. `PageOutlet` posts to the queue and maps each state.
- [ ] **Step 2:** The Send button is a row of its own under the languages, 64dp, hidden while aiming. It changes neither the size of the camera's picture nor of the photo.
- [ ] **Step 3:** The LoudLens button stands after the letters, with its own listener in `MainActivity`; it is not a `PanelId`. It opens one screen however quickly it is tapped. Every touch target stays at least 48dp in both orientations with the largest font.
- [ ] **Step 4:** `MagnifierActivity` stops the sending when it is closed for good (`isFinishing`), not when it is only recreated.
- [ ] **Step 5:** `App` wires `PageTyping` after the session among the link listeners unless a test shows another order is needed; `onTyped` is `textOutside.changed(TextChange.TYPED)`.
- [ ] **Step 6:** Full check of all modules, debug and release. Commit.

### Task 6: On the phone, and the documents

- [ ] **Step 1 (controller, after the owner's permission to install):** memory with dictation loaded and a page being read; both native libraries in one process; the link while LoudLens is opened and closed; a photo enlarged with the fingers. Typing on a computer is tried by the owner.
- [ ] **Step 2:** README, NOTICE and the magnifier documents speak of one application and of cooking recipes; `tools/fetch-magnifier.sh` is among the steps of a build. This replaces Task 11 of the magnifier plan. Commit.
