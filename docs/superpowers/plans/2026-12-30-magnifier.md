# Magnifier Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A separate Android application that recognises print in Bulgarian, English and French with the camera and reads it aloud by itself, starting before the whole page is ready.

**Architecture:** `:magnifier-core` is pure Kotlin: recognition around a small `Network` port, text cleaning, the flow, Bulgarian text to sounds, rules for capture and torch. `:magnifier` holds the adapters: ONNX, camera, sound, the phone's voices, one activity. Neither depends on the trackpad.

**Tech Stack:** Kotlin Multiplatform, Android Views, ONNX Runtime 1.28.0, PP-OCRv5 (detection, `eslav`, `latin`), bgmtts2, Android `TextToSpeech`, CameraX 1.7.0.

**Spec:** `docs/superpowers/specs/2026-12-30-magnifier-design.md`

**Later changes:** the purpose is reading cooking recipes (amounts and kitchen units). The magnifier is now a part of the
trackpad application, and Task 11 is replaced by Task 6 of
[the joined plan](2026-12-30-joined-app.md).

## Global Constraints

- **Each download needs the owner's yes in chat first**: file, source, size. Approved so far: `onnxruntime-android` 1.28.0 and the three PP-OCRv5 models. Not yet: CameraX, the Bulgarian word list. An implementer downloads nothing.
- SOLID and DRY, both checked in every review. The sources of `:core` and `:app` are not changed. The new modules do not depend on them. Tiny interfaces may exist twice (`TaskQueue`, `Observed`) until the applications are joined; nothing bigger may be copied.
- `:magnifier-core` has no `android.*` or `java.*` in `commonMain` and compiles for iOS (`:magnifier-core:compileKotlinIosSimulatorArm64`). It starts no threads; parallel work goes through the port `Parallel`.
- Packages `io.github.dizag.magnifier.core.*` and `io.github.dizag.magnifier.*`; application id `io.github.dizag.magnifier`.
- No `INTERNET` and no `ACCESS_NETWORK_STATE` in the merged manifest.
- Photos, texts and sound are never logged or written to files. Failures are logged by kind only.
- Tests use hand-written fakes and virtual time. Test photos are made for the test; the owner's photos never enter the repository.
- Strings in `values` (English), `values-bg` and `values-fr`. Public text and commits in English. No names or paths of one computer in the repository.
- `minSdk 29`, `arm64-v8a` only. Models are not in git; a script checks SHA-256.
- Builds run with `./gradlew --offline`. Commit after each task.

## Review Focus

1. **An amount or a name** ("0,5 mg", "АСПИРИН"): comes out exactly as recognised, never "corrected" (task 2).
2. **A long page:** what was already spoken is not repeated, changed or skipped when more lines arrive (tasks 2, 5).
3. **The screen is closed or a new photo is taken while recognising or speaking:** nothing of the old one is heard or shown afterwards, the torch goes off (tasks 5, 9).
4. **A page in columns:** a column is read to its end before the next one (task 3).
5. **The only English voice needs the network, or is listed but not downloaded:** the hint shows, the text stays usable (task 6).

## Files

```
magnifier-core/…/core/text/      PageLine, PageText, PageCleaner, WordFixer, ReadingLanguage, LanguageGuess, SpokenPart
magnifier-core/…/core/ocr/       Picture, Tensor, Network, Parallel, DetectionInput, LineFinder, LineCurve, LineCutter,
                                 RecognitionInput, CtcDecoder, LineReader, ReadingOrder, PageRecogniser
magnifier-core/…/core/reading/   Ports, ReadingState, ReadingFlow, CaptureTrigger, TorchPolicy
magnifier-core/…/core/voice/     BulgarianNormalizer (and its parts), StressInput, BulgarianPhonemes, SpeechPieces, SoundShape
magnifier/…/                     TaskQueue, LoadedOnce, Magnifier (the parts put together)
magnifier/…/onnx/                OnnxFile, OnnxNetwork
magnifier/…/ocr/                 PaddleModels, WorkerPool, Pictures, CameraPageReader
magnifier/…/voice/               PhoneVoice, TtsEngine, VoiceChoice, VoiceDownload, VoiceByLanguage, BulgarianVoice, VoiceModel, PcmPlayer
magnifier/…/camera/              CameraControl, MagnifierCamera, FrameMeter
magnifier/…/ui/                  MagnifierActivity, MagnifierView, VoiceHint
tools/                           model-files.sh (shared), fetch-magnifier.sh, voice-golden.mjs
```

---

### Task 1: Two modules and the shared small parts

**Files:** Create `magnifier-core/build.gradle.kts`, `magnifier/build.gradle.kts`, `magnifier/src/main/AndroidManifest.xml`, an icon, three `strings.xml` with the name only, `magnifier/…/TaskQueue.kt`, `LoadedOnce.kt`, a bare `ui/MagnifierActivity.kt`; `LoadedOnceTest.kt`, `ManifestTest.kt`. Modify `settings.gradle.kts`, `.github/workflows/*` (also `:magnifier-core:jvmTest`).

**Interfaces — Produces:**

```kotlin
fun interface TaskQueue { fun post(block: () -> Unit) }
class MainThread : TaskQueue            // posts to the main looper
class WorkerThread(name: String) : TaskQueue
/** Loads once on [worker], on the first need. Every question gets exactly one answer, on [main], in the order asked. */
class LoadedOnce<E : Any>(load: () -> E, worker: TaskQueue, main: TaskQueue, name: String, report: (String) -> Unit) {
    fun prepare()
    fun <R : Any> ask(use: (E) -> R, onResult: (Answer<R>) -> Unit)
}
sealed interface Answer<out R> { data class Ready<R>(val value: R) : Answer<R>; data object NotLoaded : Answer<Nothing>; data object Failed : Answer<Nothing> }
```

- [ ] **Step 1:** Modules as `:core` and `:app` are built (same SDK, build tools, toolchain, `noCompress += "onnx"`, `keepDebugSymbols`), without serialization and without the speech files. `versionCode 1`, `versionName "0.1"`. Names: `Magnifier`, `Лупа`, `Loupe`.
- [ ] **Step 2: Tests:** `loadsOnlyOnce`, `failedLoadAnswersNotLoaded`, `failedUseAnswersFailedAndNextWorks`, `answersInOrderOnMain`, `reportNamesOnlyTheKindOfError`; the merged manifest has no `INTERNET` and no `ACCESS_NETWORK_STATE` (as the test of the trackpad does it). See them fail.
- [ ] **Step 3:** Implement. Run `./gradlew --offline :magnifier-core:jvmTest :magnifier-core:compileKotlinIosSimulatorArm64 :magnifier:testDebugUnitTest :magnifier:assembleDebug :magnifier:lintDebug :app:testDebugUnitTest`; all pass, no warnings from the new modules.
- [ ] **Step 4:** Commit `feat: the magnifier begins as an application of its own`.

### Task 2: From lines to clean text

**Files:** Create in `magnifier-core/…/core/text/` the files listed above; a test for each.

**Interfaces — Produces:**

```kotlin
enum class ReadingLanguage { BULGARIAN, ENGLISH, FRENCH }
data class PageLine(val text: String, val confidence: Float, val left: Float, val top: Float, val right: Float, val bottom: Float)
data class PageText(val paragraphs: List<String>) { val text: String; val isEmpty: Boolean }     // text joins paragraphs with "\n"
fun interface WordList { operator fun contains(word: String): Boolean }
class WordFixer(words: WordList) { fun fix(word: String): String }
class PageCleaner(fixer: WordFixer) { fun clean(lines: List<PageLine>): PageText }
object LanguageGuess { fun of(text: String): ReadingLanguage }
/** Gives out a growing text once, in complete sentences. */
class SpokenPart { fun next(text: String, last: Boolean): String }
```

- [ ] **Step 1: Tests with these assertions**

```kotlin
// PageCleaner; `line` makes a line of ordinary height
assertEquals("две таблетки дневно", clean(line("две таб-"), line("летки дневно")).text)
assertEquals(2, clean(line("Първи."), gap(), line("Втори.")).paragraphs.size)      // gap over 0.8 of a line
assertEquals(1, clean(lineAt(top = 900f, "края на"), lineAt(top = 10f, "колоната")).paragraphs.size)   // next column
assertTrue(clean(line("шум", confidence = 0.49f)).isEmpty)
// WordFixer; the list holds "ъгъл", "синьо", "на", "лекарство"
assertEquals("ъгъл", fix("ьгьл")); assertEquals("синьо", fix("синьо")); assertEquals("на", fix("па"))
listOf("0,5", "5mg", "АСПИРИН", "Аспирип", "mg", "B12").forEach { assertEquals(it, fix(it)) }
// LanguageGuess
assertEquals(BULGARIAN, of("Приемайте Aspirin след хранене")); assertEquals(FRENCH, of("Prendre un comprimé après le repas"))
assertEquals(ENGLISH, of("Take one tablet")); assertEquals(ENGLISH, of("500"))
// SpokenPart
val part = SpokenPart()
assertEquals("Първо изречение.", part.next("Първо изречение. Второ из", last = false))
assertEquals("", part.next("Първо изречение. Второ изречение", last = false))
assertEquals("Второ изречение без точка", part.next("Първо изречение. Второ изречение без точка", last = true))
```

  Also: a word with two possible corrections stays as it is; a hyphen inside a line stays; "0,5 mg." and "2.5" do not end a sentence in the middle of a number; a finished paragraph is given out although it has no mark at its end; for a page of ten lines, cleaning the first `n` lines gives, for every `n`, a text whose given-out part is a prefix of the final one.
- [ ] **Step 2:** See them fail with `./gradlew --offline :magnifier-core:jvmTest`.
- [ ] **Step 3:** Implement. Confusions, one per word: п/ш/ц→н, т→г, и→н, н→п, н→и, о→с, е→с. "па" becomes "на" even if listed. The rule for "ъ" comes first and needs no word list, but leaves words with a capital alone too. With an empty list the only change is the rule for "ъ".
- [ ] **Step 4:** Tests pass, iOS compiles. Commit `feat: recognised lines become clean text`.

### Task 3: Recognition, without a phone

**Files:** Create in `magnifier-core/…/core/ocr/` the files listed above; a test for each; fakes in `OcrFakes.kt`.

**Interfaces — Consumes:** `PageLine`. **Produces:**

```kotlin
class Picture(val width: Int, val height: Int, val pixels: IntArray) { fun turned(quarters: Int): Picture; fun scaled(width: Int, height: Int): Picture }   // ARGB
class Tensor(val shape: List<Int>, val values: FloatArray)
fun interface Network { fun run(input: Tensor): Tensor }
interface Parallel { fun <T, R> map(items: List<T>, work: (T) -> R): List<R> }      // keeps the order
object DetectionInput { fun of(picture: Picture, longest: Int = 1600): Tensor }
class Mask(val width: Int, val height: Int, val values: FloatArray)
data class LineBox(val centreX: Float, val centreY: Float, val length: Float, val height: Float, val angle: Float, val curve: LineCurve)  // angle in radians
class LineCurve(factors: FloatArray) { fun offsetAt(part: Float): Float }          // part is 0..1 along the line
class LineFinder(threshold: Float = 0.3f, minScore: Float = 0.6f, unclip: Float = 1.5f) { fun find(mask: Mask): List<LineBox> }
object LineCutter { fun cut(picture: Picture, line: LineBox, height: Int = 48): Picture }
object RecognitionInput { fun of(strip: Picture): Tensor }
data class ReadLine(val text: String, val confidence: Float)
class CtcDecoder(characters: List<String>) { fun decode(scores: Tensor): ReadLine }
class LineReader(network: Network, decoder: CtcDecoder) { fun read(strip: Picture): ReadLine }
object ReadingOrder { fun of(lines: List<LineBox>): List<LineBox> }
class PageRecogniser(detection: Network, cyrillic: LineReader, latin: () -> LineReader, parallel: Parallel) {
    /** Of [photos] of one page the one read with more confidence is used. [onPart] gets new lines in reading order; the last call has last = true. */
    fun read(photos: List<Picture>, wanted: () -> Boolean, onPart: (lines: List<PageLine>, last: Boolean) -> Unit)
}
```

- [ ] **Step 1: Tests** on masks and pictures drawn in the test:
  - finder: `findsTwoStraightLines`, `anglesWithinOneDegree` (−20° to 20°), `curveFollowsAnArcWithinOnePixel`, `weakRegionIsDropped`, `emptyMaskGivesNothing`, `lineAtTheEdgeStaysInside`;
  - cutter: `straightLineIsCopied`, `slantedLineComesOutLevel`, `arcComesOutLevel`, `outsideThePictureIsTheNearestEdge`;
  - inputs: exact values of one pixel for both; sides a multiple of 32 and never 0; a strip narrower than 320 is padded with zeros;
  - decoder: `repeatedLettersNeedABlankBetween`, `confidenceIsTheMeanOfTheKeptSteps`, `lastClassIsASpace`, `allBlankIsEmptyWithZero`;
  - order: one column; two columns; a title over two columns; label and value on one row, left to right; slightly slanted rows;
  - recogniser with fake networks: parts are 3 lines, then 6 at a time; an empty page gives one call with no lines and `last = true`; weak lines make it try all rotations, and the best is used; Cyrillic keeps `latin` unopened; Latin letters open it once and the probe lines are read again with it; the second photo wins only if it is more confident; `wanted` returning false stops the work and gives no more calls; positions of the lines are in the coordinates of the turned, full-size picture.
- [ ] **Step 2:** See them fail.
- [ ] **Step 3:** Implement in pure Kotlin.
  - Detection: long side at most `longest`, never enlarged, B, G, R planes, /255, mean .485 .456 .406, deviation .229 .224 .225 in that order of planes. Output `1×1×h×w` is the mask.
  - Finder: connected regions over the threshold with at least 20 points and a mean of at least `minScore`; smallest rectangle around the region; grown on each side by `area * unclip / perimeter`; a curve through the middle of the region: degree 4, degree 1 when the region covers under half of the length, straight when the line is shorter than 4 heights.
  - Cutter: samples the full-size picture along the curve, with linear interpolation.
  - Recognition: height 48, B, G, R planes, `x / 127.5 - 1`, width at least 320. Output `1×steps×classes`; class 0 is the blank, then the characters, the last class a space.
  - Order: a vertical channel of at least one line height that no line of the block crosses, with at least 3 lines on each side, divides left and right; else a horizontal band of at least one line height divides above and below, each part ordered again; else rows top to bottom, each left to right.
  - Probe: the 3 longest lines with `cyrillic`; mean confidence under 0.8 tries the turns 1, 2, 3 and stops at the first of at least 0.8, else takes the best. At least half of the letters Cyrillic keeps `cyrillic`. Lines already read with the right model are not read again.
- [ ] **Step 4:** Tests pass, iOS compiles. Commit `feat: a picture of a page becomes lines of text`.

### Task 4: The models on the phone

**Files:** Create `magnifier/…/onnx/OnnxFile.kt`, `OnnxNetwork.kt`, `magnifier/…/ocr/PaddleModels.kt`, `WorkerPool.kt`, `Pictures.kt`; `WorkerPoolTest.kt`; device test `PageReadingTest.kt`; `tools/model-files.sh`, `tools/fetch-magnifier.sh`. Modify `tools/fetch-speech.sh`, `gradle/libs.versions.toml`, `magnifier/build.gradle.kts`, `.gitignore`, `NOTICE.md`.

**Interfaces — Consumes:** task 3. **Produces:**

```kotlin
class OnnxFile(assets: AssetManager, path: String) { fun open(threads: Int): OrtSession }     // mapped from the APK, not copied to the heap
class OnnxNetwork(session: OrtSession) : Network, AutoCloseable                               // one input, one output; may be called from several threads
class WorkerPool(workers: Int = 6) : Parallel, AutoCloseable                                  // the first failure is thrown to the caller after all have ended
class PaddleModels(assets: AssetManager, parallel: Parallel) { fun open(): PageRecogniser }   // latin is opened on first need, once
fun Bitmap.toPicture(longest: Int = 3200): Picture
```

- [ ] **Step 1:** Tests: `resultsKeepTheirOrder`, `neverMoreThanTheGivenWorkers`, `failureReachesTheCallerAndThePoolStillWorks`. See them fail, implement.
- [ ] **Step 2:** Functions common to both scripts move to `tools/model-files.sh`, which both source. `fetch-speech.sh` behaves as before. `fetch-magnifier.sh [<folder of the Глас БГ extension>]` downloads what is missing, checks SHA-256, and puts into `magnifier/src/main/assets/ocr/`: `detection.onnx`, `eslav.onnx`, `latin.onnx`, `eslav.txt`, `latin.txt` (the characters, one on a line, taken from `inference.yml` in their order).

  | Repository under `https://huggingface.co/PaddlePaddle/` | Bytes | SHA-256 of `inference.onnx` |
  |---|---|---|
  | `PP-OCRv5_mobile_det_onnx` | 4,826,518 | `a431985659dc921974177a95adcfbb90fd9e51989a5e04d70d0b75f597b6e61d` |
  | `eslav_PP-OCRv5_mobile_rec_onnx` | 7,887,627 | `b3018ef2b09a0250b6e0c8e871c927098363e5fd4df890cc68e8358eb0aaf1bd` |
  | `latin_PP-OCRv5_mobile_rec_onnx` | 8,042,023 | `7888113072263cb471b93f66dd5e2ad70548dc526fa1ace760d0d973dd121498` |

- [ ] **Step 3:** A Gradle check before `preBuild` names missing files and the script, as `:app` does. Detection has 4 threads inside, recognition 1.
- [ ] **Step 4:** Device test: text drawn on a bitmap in BG, EN and FR is read with at least 95 % of the words right, upright and turned by 90°. It is compiled now and run when the owner allows the installation.
- [ ] **Step 5:** Commit `feat: print is recognised on the phone`.

### Task 5: The flow

**Files:** Create in `magnifier-core/…/core/reading/`: `Ports.kt`, `ReadingState.kt`, `ReadingFlow.kt`; `ReadingFlowTest.kt`, `ReadingFakes.kt`.

**Interfaces — Consumes:** `PageCleaner`, `LanguageGuess`, `SpokenPart`. **Produces:**

```kotlin
interface PageReader { fun read(onResult: (PageResult) -> Unit); fun cancel() }      // takes the photo and recognises it
sealed interface PageResult { data class Part(val lines: List<PageLine>, val last: Boolean) : PageResult; data object NoModel : PageResult; data object NoPhoto : PageResult; data object Failed : PageResult }
interface Speaker { fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech }
interface Speech { fun say(text: String); fun end(); fun stop() }                    // onEnd comes exactly once, never from inside begin, say, end or stop
enum class SpeechEnd { FINISHED, STOPPED, NO_VOICE, NO_ENGINE, FAILED }

data class ReadingState(val stage: Stage, val text: String, val language: ReadingLanguage, val chosen: ReadingLanguage?, val voice: VoiceNote?)
enum class Stage { AIMING, RECOGNISING, SPEAKING, READY, NOTHING_FOUND, NO_MODEL, NO_PHOTO, FAILED }
enum class VoiceNote { MISSING, NO_ENGINE, FAILED }

interface ReadingActions { fun capture(); fun readAgain(); fun stop(); fun choose(language: ReadingLanguage?); fun newPhoto(); fun voicesChanged(); fun leave() }
class ReadingFlow(reader: PageReader, cleaner: PageCleaner, speaker: Speaker, show: (ReadingState) -> Unit) : ReadingActions
```

- [ ] **Step 1: Tests:** `speaksTheFirstSentenceBeforeThePageIsRead`; `everySentenceIsSaidOnceAndInOrder`; `secondCaptureWhileRecognisingIsIgnored`; `resultAfterLeavingIsSilent`; `resultOfAnOldPhotoIsIgnored`; `endOfAnOldSpeechIsIgnored`; `noVoiceKeepsTheTextAndShowsMissing`; `voicesChangedTriesAgainOnlyWhenMissing`; `choosingALanguageStopsAndReadsInItFromTheStart`; `choosingWhileRecognisingAlsoSaysWhatComesLater`; `languageStaysAsDecidedByTheFirstPartWithLetters`; `newPhotoForgetsTheChoice`; `stopWhileRecognisingLeavesThePageSilentButShown`; `readAgainSaysTheWholeText`; `emptyPageIsNothingFound`; `failureInTheMiddleKeepsTheTextAlreadyShown`.
- [ ] **Step 2:** See them fail; implement. Each photo and each speech has a number; answers with an old number are dropped.
- [ ] **Step 3:** Tests pass, iOS compiles. Commit `feat: a page is read aloud while it is being recognised`.

### Task 6: English and French voices of the phone, with the hint

**Files:** Create `magnifier/…/voice/TtsEngine.kt`, `PhoneVoice.kt`, `VoiceChoice.kt`, `VoiceByLanguage.kt`, `VoiceDownload.kt`; tests. Modify the manifest: `<queries>` with `android.intent.action.TTS_SERVICE`.

**Interfaces — Consumes:** `Speaker`, `Speech`, `SpeechEnd`, `TaskQueue`. **Produces:**

```kotlin
data class OfferedVoice(val name: String, val language: String, val needsNetwork: Boolean, val installed: Boolean, val quality: Int)
object VoiceChoice { fun best(voices: List<OfferedVoice>, language: ReadingLanguage): OfferedVoice? }
interface TtsEngine {                                                    // a thin wrapper of TextToSpeech
    val longest: Int
    fun voices(): List<OfferedVoice>
    fun speak(text: String, voice: OfferedVoice, id: String): Boolean    // joins the queue
    fun stop(); fun close()
}
class PhoneVoice(open: (onReady: (TtsEngine?) -> Unit, onDone: (id: String, ok: Boolean) -> Unit) -> Unit, main: TaskQueue) : Speaker, AutoCloseable
class VoiceByLanguage(bulgarian: Speaker, others: Speaker) : Speaker
class VoiceDownload(context: Context) { fun intent(): Intent? }          // null when nothing can open
```

- [ ] **Step 1: Tests:** a voice that needs the network is never chosen; one with the feature `notInstalled` is never chosen; the best quality wins, and the name decides between equals; no voice gives `NO_VOICE` and the engine is not asked to speak; an engine that does not start gives `NO_ENGINE`; text said before the engine is ready is said when it is; text over `longest` is cut at sentences, then at spaces, and nothing is lost; `FINISHED` comes once, after `end()` and the last piece; `stop` gives one `STOPPED` and nothing after it; a new speech after `stop` is not ended by late news of the old one; the list of voices is asked for again at each `begin`.
- [ ] **Step 2:** See them fail; implement. The engine is opened on first use. `VoiceDownload` tries `TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA`, then `com.android.settings.TTS_SETTINGS`.
- [ ] **Step 3:** Tests pass. Commit `feat: English and French are read by the voices of the phone`.

### Task 7: Bulgarian text to sounds

A port of the owner's own code from the Глас БГ extension: `js/g2p/normalize.js`, `text.js`, `lexicon.js`, `g2p_bg.js`, `js/stress.js`, and `aloneText`, `pieces` and the pauses of `js/worker.js`. The largest task; `normalize.js` becomes several files by kind (numbers, dates, units, abbreviations, Latin words).

**Files:** Create `magnifier-core/…/core/voice/` (normaliser and its parts, `StressInput.kt`, `BulgarianPhonemes.kt`, `SpeechPieces.kt`); `tools/voice-golden.mjs`; the golden data in `magnifier-core/src/jvmTest/resources/voice/` and `GoldenSentencesTest.kt` in `jvmTest`.

**Interfaces — Produces:**

```kotlin
class VoiceData(val acronyms: Map<String, String>, val numberStress: Map<String, Int>, val latinWords: Map<String, String>, val stressPieces: List<String>, val symbols: List<String>)
class BulgarianNormalizer(data: VoiceData) { fun normalize(text: String): String }
class StressBatch(/* ids, tokWord, chars, vpos, vmask, cap and their sizes, as in stress.js */)
class StressInput(data: VoiceData) { fun prepare(text: String): StressText }          // StressText: batches to ask, null where nothing is unknown
interface StressText { val batches: List<StressBatch?>; fun apply(choices: List<IntArray?>): String }   // the chosen vowel of each word
class BulgarianPhonemes(data: VoiceData) { fun ids(stressed: String): LongArray }      // starts with 0
data class SpeechPiece(val text: String, val pauseAfter: Float)
object SpeechPieces { fun of(stressed: String): List<SpeechPiece> }
```

  The types of the maps follow the JSON files if they differ from the above.

- [ ] **Step 1:** `voice-golden.mjs <folder of the extension>` runs the original code and writes, for at least 200 sentences written for this test, the normalised text, the choices of the stress model, the stressed text, the pieces with their pauses and the ids. Include doses ("0,5 mg", "2 х 1 табл."), dates, prices, phone numbers, abbreviations, Latin words, capitals, empty and mark-only text. Only the entries of the dictionaries that these sentences touch go into the repository, and the script checks that the result with them is the same as with the whole files.
- [ ] **Step 2:** Golden tests: every stage equals the original for every sentence. Pauses: `.` 0.65 s, `?` and `!` 0.8, `…` 1.05, otherwise 0.65; pieces under 20 characters join the next. See them fail.
- [ ] **Step 3:** Port. No rule is improved here: a difference from the original is an error. Common Kotlin has no Unicode decomposition: the few Cyrillic letters that need it get a table.
- [ ] **Step 4:** All golden sentences pass on JVM; iOS compiles. Commit `feat: Bulgarian text becomes sounds`.

### Task 8: The Bulgarian voice

**Files:** Create `magnifier-core/…/core/voice/SoundShape.kt`; `magnifier/…/voice/BulgarianVoice.kt`, `VoiceModel.kt`, `VoiceFiles.kt`, `PcmPlayer.kt`; tests, device test `VoiceModelTest.kt`. Modify `tools/fetch-magnifier.sh`, `.gitignore`, `NOTICE.md` (bgmtts2, MIT, © 2026 Mony Dochev).

**Interfaces — Consumes:** `LoadedOnce`, `OnnxFile`, task 7, `Speaker`. **Produces:**

```kotlin
interface SentenceVoice { fun pieces(text: String): List<SpeechPiece>; fun sound(piece: SpeechPiece): FloatArray }    // 24 kHz, mono, with the pause at the end
class VoiceModel(stress: OrtSession, text: OrtSession, decoder: OrtSession, data: VoiceData) : SentenceVoice
object SoundShape { fun frames(durations: FloatArray, ids: LongArray, symbols: List<String>): IntArray; fun finish(wave: FloatArray, pause: Float): FloatArray }
interface PcmPlayer { fun play(samples: FloatArray, onPlayed: () -> Unit); fun stop() }
class BulgarianVoice(voice: LoadedOnce<SentenceVoice>, player: PcmPlayer) : Speaker
```

- [ ] **Step 1: Tests with fakes:** the first piece plays before the second is made; at most one piece is made ahead; pieces of two `say` calls play in order; `stop` lets nothing more play and gives one `STOPPED`; a model that does not load gives `FAILED`; `FINISHED` comes once, after `end()` and the last sound. `SoundShape`: values recorded from the original for three made-up inputs.
- [ ] **Step 2:** See them fail; implement. Text model: `tokens`, `voice` → `dur`, `h`, `t_en`. Decoder: `h`, `t_en`, `aln`, `voice`, masks of ones where it has them → `wav`. Durations are rounded on the running sum, half to even, at least 1, the first at most 4, a space between two words without a mark at most 1. Then the last 50 samples off, silence trimmed to 60 ms at 0.01 of the peak, de-esser 6 dB from 4500 Hz (0.35), +5.1 dB for the voice `woman`, peak at most 0.97. Values and order as in `worker.js`.
- [ ] **Step 3:** The player asks for short audio focus and stops when it loses it.
- [ ] **Step 4:** The files script copies the voice from the folder of the extension into `assets/voice/`, with SHA-256 of each file.
- [ ] **Step 5:** Device test: three sentences have the length of the original within 1 % and are not silent; compiled now, run with permission. The owner listens and compares. Commit `feat: Bulgarian is read by its own voice`.

### Task 9: Camera, automatic capture and torch

**The rules need no download. The camera waits for the owner's yes to CameraX 1.7.0** (`camera-core`, `camera-camera2`, `camera-lifecycle` from Google Maven, with what they bring).

**Files:** Create `magnifier-core/…/core/reading/CaptureTrigger.kt`, `TorchPolicy.kt`; `magnifier/…/camera/CameraControl.kt`, `MagnifierCamera.kt`, `FrameMeter.kt`, `magnifier/…/ocr/CameraPageReader.kt`; tests. Modify the manifest: `CAMERA`, camera `required="false"`, removal of `ACCESS_NETWORK_STATE` if a library brings it.

**Interfaces — Consumes:** `PageReader`, `PageRecogniser`, `LoadedOnce`. **Produces:**

```kotlin
data class FrameLook(val timeMs: Long, val sharpness: Float, val movement: Float, val light: Float)
class CaptureTrigger(stillForMs: Long = 600) { fun onFrame(look: FrameLook): Boolean; fun again() }
class TorchPolicy(darkForMs: Long = 500) { fun onFrame(look: FrameLook): Boolean; fun setByHand(on: Boolean); fun reset() }
interface CameraControl { fun zoomBy(factor: Float); fun focusAt(x: Float, y: Float); fun torch(on: Boolean); fun take(onPhotos: (List<Bitmap>) -> Unit); fun close() }
class CameraPageReader(camera: CameraControl, models: LoadedOnce<PageRecogniser>, main: TaskQueue, onPhoto: (Bitmap) -> Unit) : PageReader
```

- [ ] **Step 1: Tests:** capture comes once after 600 ms sharp and still; one blurred frame starts the count again; no second capture before `again()`; the torch comes on after 500 ms of darkness, not after one dark frame; it stays on although it is bright now; off by hand wins until `reset()`; frames that come late or in the wrong order do not break it. Reader: no photo gives `NoPhoto`; parts arrive on main in order; after `cancel` nothing arrives and the work stops.
- [ ] **Step 2:** The two rules and `CameraPageReader`; commit `feat: rules for capture and light`.
- [ ] **Step 3:** `FrameMeter` works on the camera thread on a reduced grey picture and sends at most 10 looks a second. `light` joins the brightness of the picture with exposure time and sensitivity.
- [ ] **Step 4:** `MagnifierCamera`: preview on a surface of our own (no `camera-view`), analysis and capture; 2x on opening, limited to what the camera has. With the torch on, `take` gives two photos, with and without it. No flash means no torch button.
- [ ] **Step 5:** Commit `feat: the magnifier sees, lights and captures by itself`.

### Task 10: The screen

**Files:** Create `magnifier/…/Magnifier.kt`, `ui/MagnifierView.kt`, `ui/VoiceHint.kt`, `layout/activity_magnifier.xml` and its landscape form, icons; tests, device test `MagnifierScreenTest`. Modify `MagnifierActivity.kt`, the three `strings.xml`.

- [ ] **Step 1: Tests:** each `ReadingState` shows the right texts and buttons; `MISSING` shows the hint and `Get the voice`; with no screen to open there is only the text; a refused camera explains and leads to the settings; an interrupted question about the camera is not a refusal; rotation keeps the photo and the text and does not read again.
- [ ] **Step 2: Texts (en):** `Torch`, `Capture`, `Read again`, `Stop`, `New photo`, `Auto`, `No text found. Move closer and hold still.`, `There is no offline %s voice on this phone.`, `Get the voice`, `This phone has no speech engine.` Bulgarian and French say the same.
- [ ] **Step 3:** Implement. The three large buttons are at least 64 dp, the text at least 22 sp and follows the size chosen in the phone. `onResume` calls `voicesChanged()`; `onStop` calls `leave()` and releases the camera, but not when the screen is only being rotated.
- [ ] **Step 4:** Commit `feat: a magnifier that reads aloud`.

### Task 11: Documents and check on the phone

Replaced by Task 6 of [the joined plan](2026-12-30-joined-app.md).

**Files:** Modify `README.md`, `NOTICE.md`, `docs/architecture.md`, `docs/device-check.md`.

- [ ] **Step 1:** README: what it does, the size, that photos stay in memory, that English and French text goes to the speech engine of the phone, that doses must be checked. NOTICE: PaddleOCR (Apache-2.0), bgmtts2 (MIT), ONNX Runtime (MIT), CameraX (Apache-2.0), the word list if there is one.
- [ ] **Step 2:** Ask the owner before installing. Then measure time and memory, and check by hand: 5–10 real items (leaflet with columns, box, blister, letter) in BG, EN and FR; darkness; shiny foil; removal of the English voice and its return through the hint; the trackpad beside it as before.
- [ ] **Step 3:** Record the results honestly: words right, seconds, megabytes, what failed. The photos stay out of the repository.
- [ ] **Step 4:** All tests, then commit `docs: the magnifier`.

## Order

1 to 8 and the rules of 9 need nothing more from the owner. Then the owner's yes to CameraX: 9, 10. The installation needs a yes too: 11. The word list is asked for separately and only fills `WordList`. Sending to the computer gets its own plan when the applications are joined.
