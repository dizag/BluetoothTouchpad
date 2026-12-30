# Acceptance sheet

Filled in during the check with a phone and a computer. Everything is **not checked** until someone checks it. In “Result”
write “pass” or exactly what happened. The separate checks for the parts of the app are in
[device-check.md](device-check.md).

## 1. Dictation

30 sentences of free speech, spoken by the owner (not read from the app). Number of wrong words: a wrong,
missing or extra word counts as one (a proposal; if you use another rule, write it down). The time
is from releasing “БГ” (the Bulgarian talk button) to the first letter on the computer, for example measured from video.

**Wrong word rate = all wrong words in the table ÷ all spoken words × 100.** The percentages per sentence
are not averaged.

### Pixel 10 Pro XL

Computer: ______ Date: ______ Status: not checked

| No. | Word count | Wrong words | Time to first letter, s |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |
| 4 | | | |
| 5 | | | |
| 6 | | | |
| 7 | | | |
| 8 | | | |
| 9 | | | |
| 10 | | | |
| 11 | | | |
| 12 | | | |
| 13 | | | |
| 14 | | | |
| 15 | | | |
| 16 | | | |
| 17 | | | |
| 18 | | | |
| 19 | | | |
| 20 | | | |
| 21 | | | |
| 22 | | | |
| 23 | | | |
| 24 | | | |
| 25 | | | |
| 26 | | | |
| 27 | | | |
| 28 | | | |
| 29 | | | |
| 30 | | | |
| **Total** | | | average: |

Wrong word rate: ______ %

### Moto G100

Computer: ______ Date: ______ Status: not checked

| No. | Word count | Wrong words | Time to first letter, s |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |
| 4 | | | |
| 5 | | | |
| 6 | | | |
| 7 | | | |
| 8 | | | |
| 9 | | | |
| 10 | | | |
| 11 | | | |
| 12 | | | |
| 13 | | | |
| 14 | | | |
| 15 | | | |
| 16 | | | |
| 17 | | | |
| 18 | | | |
| 19 | | | |
| 20 | | | |
| 21 | | | |
| 22 | | | |
| 23 | | | |
| 24 | | | |
| 25 | | | |
| 26 | | | |
| 27 | | | |
| 28 | | | |
| 29 | | | |
| 30 | | | |
| **Total** | | | average: |

Wrong word rate: ______ %

## 2. Speed

The way of measuring and the tables for the numbers are in [latency.md](latency.md). Only the conclusion is written here.

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Move your finger for 60 s, without dictation | p95 under 10 ms | | | | not checked |
| Move your finger for 60 s, and with the other hand dictate several long sentences, so that text is being typed during the measurement | p95 under 10 ms | | | | not checked |

## 3. Interruptions on a Mac

Each one three times. After each attempt check on the Mac: the mouse does not drag or select by itself, typing from
the Mac's keyboard does not come out in capitals or as shortcuts, nothing repeats.

| Check | Expected | 1 | 2 | 3 | Phone | Date |
|---|---|---|---|---|---|---|
| Turn Bluetooth off while dragging (write down on which device) | No button or key stays pressed anywhere | not checked | not checked | not checked | | |
| Hide the app while dragging | No button or key stays pressed anywhere | not checked | not checked | not checked | | |
| With “Shift” on (lit) and an arrow held, hide the app | No button or key stays pressed anywhere | not checked | not checked | not checked | | |
| Turn Bluetooth off during a dictation | No button or key stays pressed anywhere; after reconnecting the old text is not typed | not checked | not checked | not checked | | |
| Incoming call (during a drag, a held arrow or a dictation) | No button or key stays pressed anywhere | not checked | not checked | not checked | | |

Computer for all attempts: Mac ______

## 4. Phones

On each phone: pairing, the gestures from the [README](../README.md#gestures), dictation, the two panels, the settings.

### Pixel 10 Pro XL

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing and connecting | The computer accepts the phone; after reopening it connects by itself | | | | not checked |
| Gestures | Every row of the tables in the README works | | | | not checked |
| Dictation | The text comes out in Bulgarian; undo by swiping deletes exactly that text | | | | not checked |
| Panels | The pressed keys come out on the computer | | | | not checked |
| Settings | Every setting takes effect and is kept after closing | | | | not checked |

### Moto G100

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing and connecting | The computer accepts the phone; after reopening it connects by itself | | | | not checked |
| Gestures | Every row of the tables in the README works | | | | not checked |
| Dictation | The text comes out in Bulgarian; undo by swiping deletes exactly that text | | | | not checked |
| Panels | The pressed keys come out on the computer | | | | not checked |
| Settings | Every setting takes effect and is kept after closing | | | | not checked |

### Phone with Android 10 or 11: ______

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing and connecting | The computer accepts the phone; after reopening it connects by itself | | | | not checked |
| Gestures | Every row of the tables in the README works | | | | not checked |
| Dictation | The text comes out in Bulgarian; undo by swiping deletes exactly that text | | | | not checked |
| Panels | The pressed keys come out on the computer | | | | not checked |
| Settings | Every setting takes effect and is kept after closing | | | | not checked |

### Emulator with Android 10 or 11 (only if there is no such phone)

**Only the permissions and the screens** are checked. The Bluetooth connection, the gestures to a computer and dictation do not
count as checked. An arm64 image is needed.

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Permissions: “New computer” and the first press of “БГ” (**emulator**) | The system prompts appear; the app does not crash | | | | not checked |
| Screens: the main one, the two panels, all settings, portrait and landscape (**emulator**) | Everything is visible and reachable | | | | not checked |

## 5. Windows and Linux

Only if there is access. Whatever has not been checked stays “not checked”.

### Windows

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing | The computer accepts the phone as a mouse and keyboard | | | | not checked |
| Two-finger scrolling | Vertical and horizontal; the content follows the fingers | | | | not checked |
| Three fingers in the four directions | Neighbouring desktop left and right, all windows, showing the desktop | | | | not checked |
| “Test text” | One of the three lines comes out exactly; the choice is saved | | | | not checked |

### Linux (GNOME)

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing | The computer accepts the phone as a mouse and keyboard | | | | not checked |
| Two-finger scrolling | Vertical and horizontal; the content follows the fingers | | | | not checked |
| Three fingers in the four directions | Neighbouring desktop left and right, all windows, showing the desktop | | | | not checked |
| “Test text” | One of the three lines comes out exactly; the choice is saved | | | | not checked |

### Linux (KDE)

| Check | Expected | Phone | Computer | Date | Result |
|---|---|---|---|---|---|
| Pairing | The computer accepts the phone as a mouse and keyboard | | | | not checked |
| Two-finger scrolling | Vertical and horizontal; the content follows the fingers | | | | not checked |
| Three fingers in the four directions | Neighbouring desktop left and right, all windows, showing the desktop | | | | not checked |
| “Test text” | One of the three lines comes out exactly; the choice is saved | | | | not checked |

## 6. Full build and tests

> **Warning:** `connectedDebugAndroidTest` **uninstalls the app** from the phone after the tests.
> Its permissions and settings are lost. Run it only after the owner agrees.

You need a phone connected by cable, and the preparation from the [README](../README.md#building-from-source).

```sh
./gradlew :core:jvmTest :core:compileKotlinIosSimulatorArm64 :app:connectedDebugAndroidTest :app:assembleRelease
```

`BUILD SUCCESSFUL` is expected. The release APK is not signed and cannot be installed as it is.

| Phone | Date | Owner's consent | Result |
|---|---|---|---|
| | | | not checked |
