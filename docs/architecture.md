# Architecture

One page on how the code is put together, why, and what is not good enough yet. The full reasoning is in the
[design](superpowers/specs/2026-12-29-bluetooth-trackpad-design.md). LoudLens, the magnifier that reads a printed page
aloud, has [its own section](#loudlens) below.

## The shape

```mermaid
flowchart LR
    subgraph app["app (Android)"]
        UI[Views]
        MIC[Microphone]
        ASR[Speech models]
        BT[Bluetooth HID]
        ST[Storage]
        SK[Skin]
    end
    subgraph core["core (pure Kotlin)"]
        G[Gestures and motion]
        D[Dictation]
        T[Text and typing]
        O[Output queue]
    end
    UI --> G --> O
    UI --> D --> T --> O
    MIC --> D
    ASR --> D
    O --> BT
    ST --> T
    UI -.-> SK
    MIC -.-> SK
    ST -.-> SK
```

- `core` holds the main logic: what a touch on the pad means, what a text becomes, what is sent and when. It uses no
  Android and no Java classes and also compiles for iOS, which proves it.
- `app` holds the adapters: Bluetooth, microphone, speech recognition, storage and the views, with the decisions that
  belong to them, such as when to reconnect and what a touch on the text field means. It depends on `core`, never the
  reverse. They meet at small interfaces such as `HidLink`, `Recorder`, `SpeechRecognizer`, `ProfileStore`
  and `Scheduler`.
- [`App.kt`](../app/src/main/kotlin/io/github/dizag/trackpad/App.kt) is the composition root, the place where the main
  parts are created and connected. There is no dependency injection framework: the wiring fits in one readable file.

## Two paths

**A touch.** `TrackpadView` → `Session` → `GestureRecognizer` → `PointerRouter` → acceleration, scrolling or a
shortcut → `Output` → Bluetooth.

**A dictation.** Talk button → `DictationFlow` → `Recorder` → `SpeechRecognizer` → `Delivery` → `TextComposer` →
`Typist` → `Output` → Bluetooth.

Both end in one queue, `Output`, which alone decides the order and the pace. The text of a page from LoudLens goes the
same way, through `Typist`.

## The skin, a side branch

The skin is the look of the trackpad, which can be turned off: a grid with a wave around each finger, quiet until touched,
and the voice while you talk. It listens to both paths and is part of neither. `core`, the Bluetooth code and the key
panels do not refer to it.

| Part | What it does |
|---|---|
| `Skin` | Puts the parts together. `App.kt` wraps the touch input and the microphone source with it, and `MainActivity` hosts the surface |
| `WatchedTouchInput` | Decorates `TouchInput`: passes the touch on first, then leaves the newest places of the fingers in `LatestTouch` |
| `WatchedPcmSource` | Decorates `PcmSource`: gives the recorder its sound unchanged and leaves a copy of the newest piece in `LatestSound`, in memory |
| `SkinLooks` | Decides what to show from the settings, `MotionAllowed` and earlier failures |
| `MotionAllowed` | Says whether battery saver and the system animations allow motion. It asks again at each `Signal`, and tells only a changed answer |
| `SkinSurface`, `SkinThreads`, `FrameLoop` | A surface under `TrackpadView`, drawn by a low-priority thread of its own, at most 60 frames a second, asleep while nothing moves |
| `SkinLayer` | One thing drawn: the plate, the grid or the voice |
| `VoicePart` | One part of the voice: the equaliser, the parts of the second or the trace of the voice so far. They show what `VoiceState` holds, which follows `LatestSound` |
| `TurningPart` | Turns another part of the voice. It turns the two rings, by the angles that `VoiceTurn` works out. They change direction when `NewWord` finds a new word in the loudness |

- **No shared lock.** The paths write a value and wake the drawing thread; they never wait for a frame. The app's own
  code makes the screen's thread wait only as under “The one wait”. Android may draw the surface on the render thread that the app's views
  share; whether drawing the skin slows the views through it is not measured yet.
- **Off.** With the plain background and the voice off, and also in battery saver or with system animations off,
  there is no skin thread, no surface and no copy of the sound. The touch decorator stays and does a few operations per
  touch.
- **Back again.** Battery saver switches the system animations off too, and they return a little after it ends. From
  Android 13 the system tells of the animations, so a change of them is also noticed while the app is shown. Before that
  the app looks once more a second after a change of battery saver, and otherwise when it is opened again.
- **On.** It costs one more thread and a surface, and a copy of each piece of sound of a recording made with the voice
  on. Processor, graphics and battery use are not measured.
- **Errors.** The first error while the drawing thread is started, prepares or draws, or inside the two decorators, turns
  the skin off until the app's process starts again. Only its kind is logged, and the trackpad and the dictation go on.
  An error of a drawing thread already told to stop is ignored, since its surface may be gone. The skin's other code on
  the screen's thread is not guarded this way.
- **The one wait.** When the surface goes away (leaving the app, turning the phone, or the skin going off, as in battery
  saver), drawing on it must have stopped. The screen's thread waits for the frame in progress, and the app's own wait
  is at most 250 ms.

## Decisions and what they cost

| Decision | Why | Cost |
|---|---|---|
| All `core` logic on one thread; views reach it through proxies that post to it, such as `CoreTouchInput` | No locks in the logic, and tests that run in virtual time | Nothing slow may run there |
| One output queue, paced at one report per 12 ms; button changes do not wait | Bluetooth takes one report in about 11 ms; sending faster builds up lag | Movement in between is added up, not sent step by step |
| The down and up of every key, typed or touched, are handed over together | On a slow link a gap between them makes the computer repeat the letter | What follows waits for both. The phone repeats a touched key, so the computer’s own repeat settings do not apply |
| Time only through `Scheduler` | Holds, retries and inertia are tested without waiting | One more parameter in the constructors |
| Plain Android views | Full control over touch events and latency | More drawing code by hand |
| The phone is a standard mouse and keyboard | Nothing to install on the computer | It cannot see the computer's language, cursor or text, so the user has to say how the computer is set up |

`FreshLinkRadio` deserves a mention. When the computer opens the radio link before the app is registered, Android lets
that link sleep for up to 0.75 s, and the computer repeats whichever key was down. No public call changes this on a
living link, so the app drops an inherited link once and makes a new one.

## LoudLens

```mermaid
flowchart LR
    app --> core
    app --> magnifier
    app --> shared
    magnifier --> mcore[magnifier-core]
    magnifier --> shared
    mcore --> shared
```

An arrow means “depends on”. `magnifier-core` holds the logic without Android or Java classes: finding and reading the
lines of a page, cleaning its text, the flow from a photo to a voice, and the Bulgarian text-to-sound rules. It compiles
for iOS too. `magnifier` holds the adapters (camera, ONNX networks, sound, the phone's voices) and one screen,
`MagnifierActivity`. Neither knows of Bluetooth, keys or layouts, and `core` knows nothing of the camera. `shared` holds
what both sides need: `TaskQueue`, `Observed`, `LoadedOnce`, `Attempt` and, for the JVM, `ThreadQueue`.

The two sides meet at two ports, and `App` implements the one and provides the other:

- `MagnifierHost` (in `magnifier`): what the magnifier needs from the application around it, which is its long-lived
  parts, the outlet and the chosen language.
- `TextOutlet` (in `magnifier-core`): where the text of a page can be sent. It takes `send` and `stop` and tells an
  `OutletState`. `PageOutlet` in `app` implements it over `PageTyping` in `core`.

**A page sent.** Send button → `PageSending` → `TextOutlet` → `PageTyping` → `PieceRun` → `Typist` → `Output` →
Bluetooth.

- `PageTyping` writes fractions and typographic marks in plain ones, puts other marks for those that keep two amounts
  apart and have no key (`KeylessMarks`; which have one is asked through the port `ComputerKeys`), and cuts the text
  into pieces. A piece is of one alphabet, so that the computer's language is switched as for dictation, and of at most
  100 characters, cut at a space or a line break where there is one.
- `PieceRun` gives the next piece only when the last one is typed. A stop gives no more, so the piece on its way still
  ends and `Output` needs nothing new. A lost link abandons the run, and nothing is resumed.
- When a text is over, `TextOutside` is told that something was typed: the next dictation goes on after it, and its
  undo does not take the page back.

The models of LoudLens are loaded when it is first opened and stay while the app's process lives.

## Speech recognition

The speech models run on the phone. The app has no internet permission, and the sound stays in memory.

- **Behind an interface.** `core` knows only `SpeechRecognizer`. The library is touched in one class, `SherpaEngine`.
- **Routing by the user, not by a guess.** The button says the language, and `LanguageRecognizer` picks the model.
- **Memory.** The Bulgarian model loads at the start; the larger English and French one loads when first used.
- **A gate before the model.** `QuietCheck` stops near-silence, from which a model may still make up words.
- **Order.** `Delivery` types the texts in the order they were spoken, whenever each result arrives.
- **Failure.** A model that does not load or fails gives an answer, not a crash. Logs carry the kind of the error, never
  the words.
- **Undo.** The text is typed without a preview, so a swipe takes the last one back. It is refused once something
  done on the phone may have moved the caret. The computer's own mouse and keyboard are not seen, so after using them a
  swipe can delete other text.

## Tests

The tests check behaviour through hand-written fakes and virtual time, without a mocking library. The tests of `shared`,
`core` and `magnifier-core` run on every push to `main`. The tests of `magnifier` and `app` need files that are not in
git (libraries, models), so they run only on a machine that has them.

## How it was built

The code was written with an AI coding agent (Claude Code), directed by the owner, who set the requirements, chose
between the options and tried the builds on a real phone. The process was: a design, a
[plan](superpowers/plans/2026-12-29-bluetooth-trackpad.md) split into tasks, tests first, and a separate review of each
task by an agent that had not written it. Problems seen only on the device were measured first, in logs from the phone
and the computer, and then fixed.

## Known limits

- Tried on one phone (Pixel 10 Pro XL) with one Mac. Windows, Linux and older Android versions are untested.
- The renewal in `FreshLinkRadio` is covered by tests but has not yet been seen to run on a phone.
- The Android Bluetooth adapter, the wiring in `App.kt` and most of the views have no automatic tests without a phone.
- The same holds for the skin's surface and drawing. The skin runs on the Pixel, but its delay, frame rate and battery use
  have not been measured.
- The small computer profiles are read and written on the core thread.
- LoudLens was a separate app first: its automated tests with made pages passed on the Pixel, and the app opened.
  Reading a real printed page, sound from the speaker, the torch, memory while reading and enlarging the photo are not
  confirmed.
- LoudLens inside this app opens on the Pixel and returns to the trackpad. Whether dictation and reading fit in memory together, and
  whether the two native libraries live in one process, is not known. Sending a page has not been tried on a computer.
- A fresh copy builds `shared`, `core` and `magnifier-core` only; `magnifier` and `app` need the files described in the [README](../README.md#building-from-source).
