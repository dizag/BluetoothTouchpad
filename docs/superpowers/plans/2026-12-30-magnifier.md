# Magnifier Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A screen that recognises print in Bulgarian, English and French with the camera, reads it aloud by itself, and types it into the computer on request.

**Architecture:** `core` gets the pure parts: text cleaning, language choice, line geometry, the flow, the page sender, and the rules for capture and torch. `app` gets the adapters: camera, ONNX, sound, the phone's voices and one new activity. They meet at small ports defined in `core`.

**Tech Stack:** Kotlin Multiplatform, Android Views, CameraX, ONNX Runtime 1.28.2, PP-OCRv5 (detection + `eslav` recognition), bgmtts2, Android `TextToSpeech`.

**Spec:** `docs/superpowers/specs/2026-12-30-magnifier-design.md`

## Global Constraints

- **No code before the owner approves the design and this plan.**
- **Each download needs the owner's yes in chat first**: file, source, size. Task 1 lists them.
- SOLID and DRY, both checked in every review. The magnifier and the trackpad do not know each other. The skin is not touched.
- `core` has no `android.*` or `java.*` and still compiles for iOS. Its logic runs on the one core thread; nothing slow runs there.
- No `INTERNET` and no `ACCESS_NETWORK_STATE` in the merged manifest.
- Photos, texts and sound are never logged or written to files. Failures are logged by kind only.
- Tests use hand-written fakes and virtual time, as the existing ones do. Test photos are made for the test; the owner's photos never enter the repository.
- Strings in `values`, `values-bg` and `values-fr`. No names or paths of one computer in the repository.
- `minSdk 29`, `arm64-v8a` only. Models are not in git; `tools/fetch-speech.sh` checks SHA-256.
- Commit after each task.

## Review Focus

1. **A dose or a medicine's name** ("0,5 mg", "АСПИРИН"): comes out exactly as recognised, never "corrected" (task 3).
2. **The link drops in the middle of a page:** typing stops, the rest never appears later or on another computer (task 5).
3. **The screen is closed while recognising or speaking:** no voice starts afterwards, the torch goes off (tasks 6, 10).
4. **Bulgarian text with Latin words in it:** each part is typed with the right layout (tasks 3, 5).
5. **The only English voice needs the network, or is listed but not downloaded:** the hint shows, the text stays usable (task 7).

## Files

```
core/…/core/reading/   PageLine, PageText, PageCleaner, WordFixer, LanguageGuess, LanguageRuns,
                       Ports, ReadingFlow, ReadingState, PageTyping, CaptureTrigger, TorchPolicy
core/…/core/ocr/       Mask, LineFinder, LineCurve, CtcDecoder
core/…/core/voice/     BulgarianNormalizer, BulgarianPhonemes, StressInput, SpeechPauses
app/…/onnx/            OnnxModel (one way to open and run a model)
app/…/ocr/             PaddleReader, LineStraightener
app/…/voice/           BulgarianVoice, PhoneVoice, VoiceByLanguage, PcmPlayer
app/…/camera/          MagnifierCamera, FrameMeter
app/…/permission/      PermissionAccess (shared with the microphone)
app/…/LoadedOnce.kt    load once on a worker (shared with dictation)
app/…/Magnifier.kt     the parts put together, like Dictation.kt
app/…/ui/magnifier/    MagnifierActivity, MagnifierHost, MagnifierView, VoiceHint
```

---

### Task 1: Trial on the phone, then stop

Answers what the rest depends on. The trial code is thrown away.

**Downloads to ask for:** `onnxruntime-android` 1.28.2 (Maven Central, about 15–20 MB in the APK); for way B also the sherpa-onnx 2.0.4 library without the built-in runtime (GitHub releases). State the exact sizes when asking.

- [ ] **Step 1:** Ask the owner for the downloads and for permission to install a trial app beside the real one, under another application id.
- [ ] **Step 2: Choose the runtime.** The present sherpa library holds ONNX Runtime 1.28.2 but exports nothing of it, so it cannot be shared.
  - A: add `onnxruntime-android` beside it. Simple, about 15–20 MB more.
  - B: the sherpa library without a runtime, plus one shared `libonnxruntime.so`. Smaller, but dictation must be proven again.
  - Take B only if all `Sherpa*` device tests pass with it; otherwise A.
- [ ] **Step 3: Measure** on the Pixel, median of 10 runs with 2 and 4 threads: detection at 1600 px, recognition of a page of 40 lines, one sentence of Bulgarian speech, memory at the peak. Then on the Moto G100 if at hand.
- [ ] **Step 4:** Check that EN and FR print is read well enough with the `eslav` model, on pages made for the test. It has no "œ". If it is under 95 % of words, propose the `latin` model (8.0 MB, separate yes).
- [ ] **Step 5: Stop.** Report the numbers, the APK size of A and B, and one recommendation. Go on only after the owner answers. The aim: text within 2 s and voice within 3 s of capture on the Pixel.

### Task 2: Shared helpers, no change in behaviour

**Files:**
- Create: `app/…/LoadedOnce.kt`, `app/…/permission/PermissionAccess.kt`; tests `LoadedOnceTest.kt`, `PermissionAccessTest.kt`
- Modify: `app/…/speech/QueuedRecognizer.kt`, `app/…/audio/MicAccess.kt`, their users

**Interfaces — Produces:**

```kotlin
class LoadedOnce<E : Any>(load: () -> E, worker: TaskQueue, core: TaskQueue, name: String, report: (String) -> Unit) {
    fun prepare()
    /** [use] runs on the worker; [onResult] on core, once for each call. */
    fun <R : Any> ask(use: (E) -> R, onResult: (Answer<R>) -> Unit)
}
sealed interface Answer<out R> { data class Ready<R>(val value: R) : Answer<R>; data object NotLoaded : Answer<Nothing>; data object Failed : Answer<Nothing> }

interface AskedPermission { fun isGranted(): Boolean; fun request(activity: Activity); fun onPermissionResult(requestCode: Int, grantResults: IntArray) }
class PermissionAccess(context: Context, permission: String, requestCode: Int, onRefused: () -> Unit) : AskedPermission
```

Request codes live in one place: 1 and 2 Bluetooth, 3 microphone, 4 camera.

- [ ] **Step 1:** Tests for `LoadedOnce`: `loadsOnlyOnce`, `failedLoadAnswersNotLoaded`, `failedUseAnswersFailedAndNextWorks`, `answersInOrderOnCore`, `reportNamesOnlyTheKindOfError`. For the permission: `interruptedQuestionIsNotARefusal`, `otherRequestCodeIsIgnored`.
- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest`; expect a compile failure.
- [ ] **Step 3:** Implement; move `QueuedRecognizer` and `MicAccess` onto them. Dictation keeps its meaning: not loaded gives `NoModel`, failed gives `""`.
- [ ] **Step 4:** All existing tests pass unchanged. Commit `refactor: one way to load a model and to ask for a permission`.

### Task 3: From lines to clean text

**Files:** Create in `core/…/reading/`: `PageLine.kt`, `PageText.kt`, `PageCleaner.kt`, `WordFixer.kt`, `LanguageGuess.kt`, `LanguageRuns.kt`; a test for each.

**Interfaces — Produces:**

```kotlin
data class PageLine(val text: String, val confidence: Float, val left: Float, val top: Float, val right: Float, val bottom: Float)
data class PageText(val paragraphs: List<String>) { val text: String; val isEmpty: Boolean }
fun interface WordList { operator fun contains(word: String): Boolean }
class WordFixer(words: WordList) { fun fix(word: String): String }
class PageCleaner(fixer: WordFixer) { fun clean(lines: List<PageLine>): PageText }
object LanguageGuess { fun of(text: String): SpokenLanguage }
data class LanguageRun(val text: String, val language: Language)
object LanguageRuns { fun split(text: String, longest: Int = 120): List<LanguageRun> }
```

- [ ] **Step 1: Tests with these assertions**

```kotlin
// PageCleaner; `line` makes a line of ordinary height
assertEquals("две таблетки дневно", clean(line("две таб-"), line("летки дневно")).text)
assertEquals(2, clean(line("Първи."), gap(), line("Втори.")).paragraphs.size)      // gap over 0.8 of a line
assertTrue(clean(line("шум", confidence = 0.49f)).isEmpty)
// WordFixer; the list holds "ъгъл", "синьо", "на", "лекарство"
assertEquals("ъгъл", fix("ьгьл")); assertEquals("синьо", fix("синьо")); assertEquals("на", fix("па"))
listOf("0,5", "5mg", "АСПИРИН", "Аспирип", "mg", "B12").forEach { assertEquals(it, fix(it)) }
// LanguageGuess
assertEquals(BULGARIAN, of("Приемайте Aspirin след хранене")); assertEquals(FRENCH, of("Prendre un comprimé après le repas"))
assertEquals(ENGLISH, of("Take one tablet")); assertEquals(ENGLISH, of("500"))
// LanguageRuns: joined runs give the text back exactly, none is over 120, and:
assertEquals(listOf(Language.BULGARIAN, Language.OTHER, Language.BULGARIAN), split("вземи Aspirin сега").map { it.language })
```

  Also: a word with two possible corrections stays as it is; digits, spaces and marks stay in the run before them; a word over 120 characters is cut, not lost.
- [ ] **Step 2:** Run `./gradlew :core:allTests`; expect failure.
- [ ] **Step 3:** Implement. Confusions, one per word: п/ш/ц→н, т→г, и→н, н→п, н→и, о→с, е→с. "па" becomes "на" even if listed. The rule for "ъ" comes first and needs no word list, but leaves words with a capital alone too.
- [ ] **Step 4: Choose the word list.** The `vocab.txt` of the stress model will not do: it holds pieces of words ("обвър"). Propose a list with a free licence, its size and source, and ask for the download. Until then `WordFixer` works with an empty list, which only turns corrections off.
- [ ] **Step 5:** Tests pass, iOS compiles. Commit `feat: recognised lines become clean text`.

### Task 4: Recognition

**Files:** Create `core/…/ocr/` (`Mask.kt`, `LineFinder.kt`, `LineCurve.kt`, `CtcDecoder.kt`), `app/…/onnx/OnnxModel.kt`, `app/…/ocr/` (`PaddleReader.kt`, `LineStraightener.kt`); tests, and a device test `PaddleReaderTest`. Modify `tools/fetch-speech.sh`, `app/build.gradle.kts`, `.gitignore`, `NOTICE.md`.

**Interfaces — Consumes:** `LoadedOnce`, `PageLine`. **Produces:**

```kotlin
class Mask(val width: Int, val height: Int, val values: FloatArray)
data class LineBox(val centreX: Float, val centreY: Float, val length: Float, val height: Float, val angle: Float, val curve: LineCurve)
class LineCurve(private val factors: FloatArray) { fun offsetAt(part: Float): Float }   // part is 0..1 along the line
class LineFinder(threshold: Float = 0.3f, minScore: Float = 0.6f, unclip: Float = 1.5f) { fun find(mask: Mask): List<LineBox> }
class CtcDecoder(characters: List<String>) { fun decode(scores: FloatArray, steps: Int): Pair<String, Float> }
class PaddleReader(detect: OnnxModel, recognise: OnnxModel, decoder: CtcDecoder) { fun read(photo: Bitmap): List<PageLine> }
```

- [ ] **Step 1:** Core tests on masks drawn in the test: `findsTwoStraightLines`, `anglesWithinOneDegree`, `curveFollowsAnArcWithinOnePixel`, `weakRegionIsDropped`, `emptyMaskGivesNothing`; decoder: `repeatedLettersNeedABlankBetween`, `confidenceIsTheMeanOfTheKeptSteps`.
- [ ] **Step 2:** Implement in pure Kotlin; no OpenCV. Connected regions, smallest rectangle, then a curve of degree 4 through the middle of the region (degree 1 when the region covers under half of the line; straight when the line is shorter than 4 heights).
- [ ] **Step 3:** `PaddleReader`. Detection: long side at most 1600, both sides a multiple of 32, BGR, /255, mean .485 .456 .406, deviation .229 .224 .225. Recognition: height 48, `x / 127.5 - 1`, padded with zeros to a width of at least 320. Dictionary: blank, the characters of the model, space. Lines are ordered top to bottom, then left to right. If the mean confidence of the six longest lines is under 0.8, try the other three rotations and keep the best `confidence * sqrt(lines)`.
- [ ] **Step 4:** The files script gets the magnifier files through the existing `check_model` and `copy_model`:
  - `PP-OCRv5_mobile_det_onnx`, 4,826,518 B, `a431985659dc921974177a95adcfbb90fd9e51989a5e04d70d0b75f597b6e61d`
  - `eslav_PP-OCRv5_mobile_rec_onnx`, 7,887,627 B, `b3018ef2b09a0250b6e0c8e871c927098363e5fd4df890cc68e8358eb0aaf1bd`

  Rename the script and the Gradle check to `fetch-models` and `checkModelFiles`, with every mention of them.
- [ ] **Step 5:** Device test: text drawn on a bitmap in BG, EN and FR is read with at least 95 % of the words right, upright and turned by 90°. Commit `feat: print is recognised on the phone`.

### Task 5: Typing a page into the computer

**Files:** Create `core/…/reading/PageTyping.kt`, `PageTypingTest.kt`.

**Interfaces — Consumes:** `Typist.type`, `LanguageRuns.split`. **Produces:**

```kotlin
sealed interface SendState {
    data object Idle : SendState
    data class Typing(val sent: Int, val total: Int) : SendState
    data class Done(val skipped: String) : SendState
    data object Cancelled : SendState
    data object NoLink : SendState
}
class PageTyping(typist: Typist, onTyped: () -> Unit, connected: () -> Boolean, show: (SendState) -> Unit) {
    fun send(text: String)
    fun cancel()
    fun linkLost()
}
```

- [ ] **Step 1: Tests:** `mixedTextUsesTheLayoutOfEachRun`; `nothingIsSentWithoutALink` gives `NoLink`; `cancelStopsAfterThePieceNow`; `lostLinkEndsItAndNothingComesAfterReconnecting`; `secondSendWhileTypingIsIgnored`; `skippedCharactersAreCollectedOnce`; `undoAfterAPageErasesNothing`; `dictationAfterAPageStartsWithASpace`; `dictationSpokenDuringAPageIsNotLost`; and that "точка" stays the word "точка".
- [ ] **Step 2:** Implement: one piece at a time, the next from `onDone`. After the last piece, also when cut short, call `onTyped`: `typist.caretMoved()` and `composer.typedOutside()`, the same pair `App.kt` gives to `Panels` as `onTyped`; make it one function used by both. Pieces go to `Typist` as they are, never through `TextComposer.compose`.
- [ ] **Step 3:** `:core:allTests` passes. Commit `feat: a page of text can be typed into the computer`.

### Task 6: The flow

**Files:** Create `core/…/reading/Ports.kt`, `ReadingState.kt`, `ReadingFlow.kt`; `ReadingFlowTest.kt`, `FakeReadingPorts.kt`.

**Interfaces — Produces:**

```kotlin
interface PageReader { fun read(onResult: (PageResult) -> Unit) }          // takes the photo and recognises it
sealed interface PageResult { data class Lines(val lines: List<PageLine>) : PageResult; data object NoModel : PageResult; data object NoPhoto : PageResult }
interface Speaker { fun speak(text: String, language: SpokenLanguage, onEnd: (SpeechEnd) -> Unit); fun stop() }
enum class SpeechEnd { FINISHED, STOPPED, NO_VOICE, NO_ENGINE, FAILED }

data class ReadingState(val stage: Stage, val text: String, val language: SpokenLanguage, val voice: VoiceNote?)
enum class Stage { AIMING, RECOGNISING, SPEAKING, READY, NOTHING_FOUND, NO_MODEL, NO_PHOTO }
enum class VoiceNote { MISSING, NO_ENGINE, FAILED }

interface ReadingActions { fun capture(); fun readAgain(); fun stop(); fun choose(language: SpokenLanguage?); fun newPhoto(); fun voicesChanged(); fun leave() }
class ReadingFlow(reader: PageReader, cleaner: PageCleaner, speaker: Speaker, show: (ReadingState) -> Unit) : ReadingActions
```

- [ ] **Step 1: Tests:** `speaksByItselfAfterRecognition`; `secondCaptureWhileRecognisingIsIgnored`; `resultAfterLeavingIsSilent`; `resultOfAnOldPhotoIsIgnored`; `noVoiceKeepsTheTextAndShowsMissing`; `voicesChangedTriesAgainOnlyWhenMissing`; `choosingALanguageStopsAndReadsInIt`; `newPhotoForgetsTheChoice`; `emptyPageIsNothingFound`.
- [ ] **Step 2:** Implement; each photo has a number, and answers with an old number are dropped.
- [ ] **Step 3:** Tests pass. Commit `feat: a page is read aloud after it is recognised`.

### Task 7: English and French voices of the phone, with the hint

**Files:** Create `app/…/voice/PhoneVoice.kt`, `VoiceChoice.kt`, `VoiceByLanguage.kt`; tests `VoiceChoiceTest.kt`, `PhoneVoiceTest.kt`. Modify `AndroidManifest.xml`: `<queries>` with `android.intent.action.TTS_SERVICE`.

**Interfaces — Consumes:** `Speaker`, `SpeechEnd`. **Produces:**

```kotlin
data class OfferedVoice(val name: String, val language: String, val needsNetwork: Boolean, val installed: Boolean, val quality: Int)
object VoiceChoice { fun best(voices: List<OfferedVoice>, language: SpokenLanguage): OfferedVoice? }
class PhoneVoice(open: () -> TtsEngine, core: TaskQueue) : Speaker       // TtsEngine is a thin wrapper of TextToSpeech
class VoiceByLanguage(bulgarian: Speaker, others: Speaker) : Speaker
class VoiceDownload(context: Context) { fun intent(): Intent? }          // null when nothing can open
```

- [ ] **Step 1: Tests:** a voice that needs the network is never chosen; one with the feature `notInstalled` is never chosen; the best quality wins; no voice gives `NO_VOICE` and the engine is not asked to speak; an engine that does not start gives `NO_ENGINE`; text over `getMaxSpeechInputLength()` is cut at sentences and ends with one `FINISHED`; `stop` gives one `STOPPED` and nothing after it.
- [ ] **Step 2:** Implement. The engine is opened on first use and closed on leaving. `VoiceDownload` tries `TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA`, then `com.android.settings.TTS_SETTINGS`.
- [ ] **Step 3:** Tests pass. Commit `feat: English and French are read by the voices of the phone`.

### Task 8: Bulgarian text to sounds

A port of the owner's own code: `normalize.js`, `text.js`, `lexicon.js`, `stress.js` of the Глас БГ extension, about 50 KB of dense JavaScript. The largest task; `normalize.js` may be split into several files by kind (numbers, dates, units, abbreviations).

**Files:** Create `core/…/voice/` (`BulgarianNormalizer.kt` and its parts, `BulgarianPhonemes.kt`, `StressInput.kt`, `SpeechPauses.kt`); test data `core/src/commonTest/…/voice/GoldenSentences.kt`; `tools/voice-golden.mjs`.

**Interfaces — Produces:**

```kotlin
class VoiceData(val acronyms: Map<String, String>, val numberStress: Map<String, String>, val latinWords: Map<String, String>, val stressPieces: List<String>, val symbols: Map<String, Int>)
class BulgarianNormalizer(data: VoiceData) { fun normalize(text: String): String }
class StressInput(pieces: List<String>) { fun of(sentence: String): StressBatch; fun apply(sentence: String, scores: FloatArray): String }
class BulgarianPhonemes(symbols: Map<String, Int>) { fun ids(stressed: String): LongArray }     // starts with 0
object SpeechPauses { fun split(text: String): List<Sentence>; fun after(sentence: Sentence): Float }
```

- [ ] **Step 1:** `voice-golden.mjs` takes the folder of the extension as an argument, runs the original code and writes, for at least 200 sentences written for this test, the normalised text, stressed text and ids. Include doses ("0,5 mg", "2 х 1 табл."), dates, prices, phone numbers, abbreviations, Latin words, empty and mark-only text.
- [ ] **Step 2:** Golden tests: all three stages equal the original for every sentence. Pauses: `.` 0.65 s, `?` and `!` 0.8, `…` 1.05, otherwise 0.65; pieces under 20 characters join the next.
- [ ] **Step 3:** Port. No rule is improved here: a difference from the original is an error. JavaScript patterns with `\p{L}` and look-behind must also work in Kotlin for iOS.
- [ ] **Step 4:** All golden sentences pass on JVM and iOS. Commit `feat: Bulgarian text becomes sounds`.

### Task 9: The Bulgarian voice

**Files:** Create `app/…/voice/BulgarianVoice.kt`, `VoiceModel.kt`, `PcmPlayer.kt`; `BulgarianVoiceTest.kt`, device test `VoiceModelTest.kt`. Modify the files script and `NOTICE.md` (bgmtts2, MIT, © 2026 Mony Dochev).

**Interfaces — Consumes:** `LoadedOnce`, `OnnxModel`, task 8, `Speaker`. **Produces:**

```kotlin
fun interface SentenceVoice { fun say(sentence: Sentence): FloatArray }          // 24 kHz, mono
class VoiceModel(stress: OnnxModel, text: OnnxModel, decoder: OnnxModel, data: VoiceData) : SentenceVoice
interface PcmPlayer { fun play(samples: FloatArray, onPlayed: () -> Unit); fun stop() }
class BulgarianVoice(voice: LoadedOnce<SentenceVoice>, player: PcmPlayer) : Speaker
```

- [ ] **Step 1: Tests with fakes:** the first sentence plays before the last is made; at most one sentence is made ahead; `stop` lets nothing more play and gives one `STOPPED`; a model that does not load gives `FAILED`.
- [ ] **Step 2:** Implement. Text model: `tokens`, `voice` → `dur`, `h`, `t_en`. Decoder: `h`, `t_en`, `aln`, `voice`, masks of ones → `wav`. Durations are rounded on the running sum, half to even. Then: silence trimmed to 60 ms at 0.01, de-esser 6 dB from 4500 Hz (0.35), +5.1 dB for the voice `woman`, peak at most 0.97. Values and order as in `worker.js`.
- [ ] **Step 3:** The player asks for short audio focus and stops when it loses it.
- [ ] **Step 4:** Device test: three sentences have the length of the original within 1 % and are not silent. The owner listens and compares. Commit `feat: Bulgarian is read by its own voice`.

### Task 10: Camera, automatic capture and torch

**Files:** Create `core/…/reading/CaptureTrigger.kt`, `TorchPolicy.kt`; `app/…/camera/MagnifierCamera.kt`, `FrameMeter.kt`; tests. Modify the manifest: `CAMERA`, camera `required="false"`, and removal of `ACCESS_NETWORK_STATE` if a library brings it.

**Interfaces — Produces:**

```kotlin
data class FrameLook(val timeMs: Long, val sharpness: Float, val movement: Float, val light: Float)
class CaptureTrigger(stillForMs: Long = 600) { fun onFrame(look: FrameLook): Boolean; fun again() }
class TorchPolicy(darkForMs: Long = 500) { fun onFrame(look: FrameLook): Boolean; fun setByHand(on: Boolean); fun reset() }
interface CameraControl { fun zoomBy(factor: Float); fun focusAt(x: Float, y: Float); fun torch(on: Boolean); fun take(onPhotos: (List<Bitmap>) -> Unit); fun close() }
```

- [ ] **Step 1: Tests:** capture comes once after 600 ms sharp and still; one blurred frame starts the count again; no second capture before `again()`; the torch comes on after 500 ms of darkness, not after one dark frame; it stays on although it is bright now; off by hand wins until `reset()`; frames that come late or in the wrong order do not break it.
- [ ] **Step 2:** `FrameMeter` works on the camera thread on a reduced grey picture and sends at most 10 looks a second to core. `light` joins the brightness of the picture with exposure time and sensitivity.
- [ ] **Step 3:** `MagnifierCamera`: preview, analysis and capture; 2x on opening, limited to what the camera has. With the torch on, `take` gives two photos, with and without it; the reader keeps the more confident one. No flash means no torch button.
- [ ] **Step 4:** `ManifestTest` checks the merged manifest. Commit `feat: the magnifier sees, lights and captures by itself`.

### Task 11: The screen

**Files:** Create `app/…/Magnifier.kt`, `app/…/ui/magnifier/*`, `layout/activity_magnifier.xml` and its landscape form, an icon; `MagnifierViewTest`, `MagnifierScreenTest` (device). Modify `App.kt`, `StripView.kt`, both `activity_main.xml`, the three `strings.xml`.

**Interfaces — Consumes:** all of the above. **Produces:**

```kotlin
interface MagnifierHost { fun openMagnifier(): MagnifierSession; val cameraAccess: AskedPermission; val connected: Observed<Boolean> }
interface MagnifierSession { val reading: Observed<ReadingState>; val sending: Observed<SendState>; val actions: ReadingActions; fun send(); fun cancelSend(); fun close() }
// StripView: fun connectMagnifier(onMagnifier: () -> Unit)
```

- [ ] **Step 1: Tests:** each `ReadingState` and `SendState` shows the right texts and buttons; `MISSING` shows the hint and `Get the voice`; with no screen to open there is only the text; `Send to computer` is disabled without a link; `Cancel` stands in its place while typing; a refused camera explains and leads to the settings; rotation keeps the photo and the text and does not read again; the trackpad screen is the same except for the new button.
- [ ] **Step 2: Texts (en):** `Magnifier`, `Torch`, `Capture`, `Read again`, `Stop`, `New photo`, `Send to computer`, `Cancel`, `No text found. Move closer and hold still.`, `There is no offline %s voice on this phone.`, `Get the voice`, `This phone has no speech engine.`, `Connect a computer to send the text.`, `Typing %1$d of %2$d`, `No key for: %s`, `Always check a dose against the package.` Bulgarian and French say the same.
- [ ] **Step 3:** Implement. Models load on the first opening of the magnifier, not with the app. The three large buttons are at least 64 dp, the text at least 22 sp and follows the size chosen in the phone. `onResume` calls `voicesChanged()`; `onStop` calls `leave()` and releases the camera, but not when the screen is only being rotated.
- [ ] **Step 4:** Check that the strip still fits at 360 dp wide, in both directions, with large letters. Commit `feat: a magnifier that reads aloud and types`.

### Task 12: Documents and check on the phone

**Files:** Modify `README.md`, `NOTICE.md`, `docs/architecture.md`, `docs/device-check.md`.

- [ ] **Step 1:** README: what it does, the size, that photos stay in memory, that English and French text goes to the speech engine of the phone, that doses must be checked. NOTICE: PaddleOCR (Apache-2.0), bgmtts2 (MIT), ONNX Runtime (MIT), CameraX (Apache-2.0), the word list.
- [ ] **Step 2:** Ask the owner before installing. Then check by hand: 5–10 real items (leaflet, box, blister, letter) in BG, EN and FR; darkness; shiny foil; removal of the English voice and its return through the hint; a page typed into the Mac in mixed letters; the link lost in the middle; dictation and the trackpad as before.
- [ ] **Step 3:** Record the results honestly: words right, seconds, what failed. The photos stay out of the repository.
- [ ] **Step 4:** All tests, then commit `docs: the magnifier`.

## Order

1 → stop for the owner. Then 2, 3, 4, 5, 6, 7, 10, 11 give a working magnifier with English and French speech and typing. 8 and 9 add the Bulgarian voice and do not touch the rest; until they are done `VoiceByLanguage` gets a Bulgarian speaker that answers `NO_VOICE`. 12 is last.
