# The phone as a Bluetooth trackpad and voice keyboard: design

Date: 2026-12-29. Status: approved and implemented; the checks on a phone are in `docs/device-check.md`.

Marks: **[O]** decided by the owner, **[P]** a proposal the owner may change.

## Why

The owner has used their phone (Moto G100, Ready For) as a trackpad and liked that it is fully
responsive and has two-finger gestures. They want the same for any computer with Bluetooth, with no program on the computer,
plus text entry by speaking in Bulgarian.

## Goals

1. The cursor must feel immediate. This is the most important quality. [O]
2. A trackpad with gestures like Apple's. [O]
3. Dictation that is switched on by hand; the text is entered as if from a keyboard. [O]
   The trackpad can easily be swapped for a keyboard with only arrows, Ctrl and Shift, or with only numbers. [O]
   Later also for a whole keyboard with letters, only with the phone sideways. [O]
4. Works with Mac, Windows and Linux without installing anything there. [O]
5. Works on mid-range Android phones. [O]
6. The core should also be usable for a later iPhone version. [O: the version; P: the way]

## What is not in the first version

- iPhone (a separate project, see below).
- A helper program on the computer.
- Windows Precision Touchpad mode.
- Controlling a monitor connected to the phone itself (DeX / Ready For).

## What would count as failure

- The cursor lags or jumps, even if everything else works.
- You have to look at the phone for normal work.
- The microphone turns on by accident, or audio leaves the phone.

## Constraints

- The public class `BluetoothHidDevice` exists since Android 9 (API 28).
- **Minimum version: Android 10 (API 29); main target and tests: Android 12 and up.** [P] According to data from
  April 2026, API 29 covers about 91% of devices. From Android 12 the Bluetooth permissions are different
  (`BLUETOOTH_CONNECT`), so both cases are tested.
- The version **does not guarantee** support: the manufacturer may have turned the profile off. There are reports of such
  Motorola, OnePlus and Xiaomi models. The application cannot turn it on. It checks on first
  launch and says clearly if the phone will not do.
- Registration requires the application to be in the foreground. It works only while it is open on the screen and
  restores the connection on return.
- A Bluetooth keyboard sends key numbers, not letters. The letter depends on the computer's layout.
  The phone cannot read which layout is active.

## Approaches

| Approach | For | Against |
|---|---|---|
| **A. Kotlin with a shared core (Kotlin Multiplatform), a separate screen for each system** | direct access to touches and Bluetooth; the logic is written once | the iPhone screen is built separately |
| B. Flutter for both systems | one shared screen | an extra layer between the finger and Bluetooth; HID and the model are still separate code for each system |
| C. Two entirely separate applications | simplest start | gestures, layouts and language logic are written twice |

**Choice: A** [P, the owner left the technical choice to the implementer]. Responsiveness is goal number one, and
what the two systems share is the logic, not the screen.

## Screen

```
portrait                              landscape
┌─────────────────────────────┐      ┌─────────┬─────────────────────┐
│ mic │   БГ  │   EN  │   FR  │      │ mic gear│ ╭─────────────────╮ │
│ last text…                  │      │   БГ    │ │                 │ │
├─────────────────────────────┤      │   EN    │ │    trackpad     │ │
│ ╭─────────────────────────╮ │      │   FR    │ │                 │ │
│ │        trackpad         │ │      │←→123 ABC│ │                 │ │
│ ╰─────────────────────────╯ │      │ text…   │ ╰─────────────────╯ │
├─────────────────────────────┤      └─────────┴─────────────────────┘
│  ←→   │  123  │  ABC  │gear │
└─────────────────────────────┘
```

- Phone upright: the strip is at the top, in two rows, and a row with the panels and the settings is at the bottom.
  Sideways: a column on the left holds all of it, and the panel takes the rest. [O]
- A microphone icon, then three talk buttons: БГ (Bulgarian), EN, FR. They are the largest in the strip. [O]
- A small gear opens the settings. [O]
- Three buttons, upright in the row at the bottom and sideways above the field: arrows, numbers and letters. See “Arrows and numbers” and “Letters”. [P]
- The trackpad is a dark plate with rounded corners and a rim, so that you can see where the finger moves. The background is its own only. [O]
- A short tap on the field sends `Enter`. [O]
- Rotation redraws the screen; the chosen panel and the connection stay. Nothing stays pressed on the computer, and the
  lights of the modifiers go off. A recording ends as if the button were let go: what was said is typed. [P]
- The field is at most two lines upright and four sideways, with smaller letters for a long text: the last recognised text or a short message (“heard nothing”, “no connection”). It serves
  for checking; normal work does not depend on it. [O]
- Under the strip there is only one panel: trackpad, arrows, numbers or letters. Dark background, the screen does not sleep,
  works upright and sideways; the letters only sideways. [P]
- Holding the field also opens the settings. [P]
- System edge gestures are suppressed as far as Android allows. [P]
- A touch belongs to the zone where it started, until the finger is lifted. [P]

## Gestures

| Gesture | Result |
|---|---|
| Moving with one finger | cursor with acceleration |
| Short tap | left click |
| Two quick taps | double click |
| Short tap with two fingers | right click |
| Hold (~0.3 s, vibration) and release | right click |
| Hold and move | drag with the left button |
| Tap, a second touch at once and movement | drag; in text selects whole words (a setting, on by default) |
| Short tap with three fingers | middle click |
| Two fingers together | vertical and horizontal scroll with inertia |
| Touch during inertia | stops it, without a click |
| Pinch | zoom |
| Three fingers left/right | adjacent desktop (setting: back/forward) |
| Three fingers up / down | window overview / show the desktop |

- A recognised gesture does not change until the fingers are lifted.
- The click is sent at once, without waiting for a second tap. In “tap, a second touch and movement” the first
  click has already been sent, and the second press turns it into a double click with a drag: that is how whole words are selected. [P]
- Movement and scroll are accumulated and sent at most once every 12 ms, the first one at once. The link accepts about
  89 messages per second, while the screen produces up to 240; without accumulating, they pile up and the cursor lags. Keys
  keep the same rhythm and alternate with the movement. When text is being entered, the press and release of a key
  go out together, and the pause comes after them: if the link stalls between the two, the computer repeats the letter. Only
  clicks do not wait. [P]
- A click made while text is being entered waits for the end of the text, and the movement after it waits with it:
  that way no text is lost and the click lands where it is aimed.
- A hold counts only if the finger has not moved since the touch itself. After movement has started, stopping in
  place does not switch on dragging. Hold-to-drag can be turned off; then a hold is only a right click. [P]
- While dragging, lifting the finger briefly does not release the button, so that you can continue from the other end.
- On a lost connection, when the application is hidden or a touch is cancelled, all buttons and keys are released.
- Pinch and three fingers go through key combinations according to the computer's profile and work in steps, not
  smoothly. Profiles: Mac, Windows, Linux GNOME, Linux KDE. Every combination can be changed. [P]
- Visible left and right buttons at the bottom edge: a setting, off by default. [P]
- Scroll settings: speed, inertia, direction. By default the content follows the fingers.
- Fine scroll steps are requested through the HID Resolution Multiplier. Windows and Linux support it. For macOS
  there are reports that it does not work well, so there it is compared with frequent whole steps. macOS accelerates the wheel on its own: for steps rarer than about 8 per second
  it barely moves the page, and above that it moves equally for each one. So on a Mac the moving fingers give those
  first steps at once, and their speed only adds to them.
- One such step moves the page of a Mac by about 60 to 100 points at once, which shows as jumps when the fingers
  are slow. So the wheel declares a resolution of 1270 units per inch, and macOS then scrolls a small part of a step
  for each unit. A Mac keeps the description it got when it was paired: reconnecting to
  the new version did not change it. The phone cannot ask which one it has, so each computer
  has the setting “Smooth scrolling”, on by default. A Mac paired with an older version races until it is paired
  again or the setting is turned off.

## Arrows and numbers

The two panels were requested by the owner [O]; the details are [P].

```
Arrows                           Numbers
┌────────┬─────────────────┐     ┌────┬────┬────┬────┐
│  Del   │                 │     │ ⌫  │ /  │ *  │ −  │
├────────┤       ↑         │     │ 7  │ 8  │ 9  │ +  │
│ Shift  │                 │     │ 4  │ 5  │ 6  │ ,  │
├────────┼─────────────────┤     │ 1  │ 2  │ 3  │ .  │
│ Ctrl   │   ←   ↓   →     │     │    0    │  Enter  │
├────────┴───┬─────────────┤     └─────────┴─────────┘
│    Copy    │    Paste    │
└────────────┴─────────────┘
```

- **Switching:** one tap on its button opens the panel, a second brings the trackpad back. You can go from arrows to numbers
  directly. The application opens with the trackpad, also after it was hidden. The talk buttons work with all the panels.
- On switching, all pressed buttons and keys are released and scroll inertia stops.
- **Holding a key** repeats it, as on a real keyboard. The phone does the repeating: a computer would go on until the release
  arrives, which is too late on a slow link. Caps Lock alone is sent once, because each time turns it over.
- **Ctrl and Shift** are switches [O]: one press turns them on (the button is lit) and the next turns them off, however long
  the finger stays. Arrows do not turn them off. Leaving the panel, turning the screen, hiding the application, a lost link,
  the start of a recording, typing a text, Copy, Paste and Del do.
- **Copy and Paste** [O] send the computer's own shortcut: `Cmd+C` and `Cmd+V` on a Mac, `Ctrl+C` and `Ctrl+V` on Windows
  and Linux, whatever the word button sends. Once for each press, without repeating. A held arrow is let go of and
  Ctrl and Shift are turned off first, so that they do not change the shortcut. For dictation, Paste is like an arrow; Copy changes nothing.
- **Del** deletes the selected text or what is after the cursor. It is above Shift, or beside Paste with the phone sideways.
  Ctrl and Shift are turned off first, and turning one on while Del is held ends its repeating: with Shift, Windows and Linux
  would cut the text and lose what was copied. A held arrow goes on with the switch, so that it selects.
- **Ctrl on a Mac:** there `Ctrl+←/→` switches the desktop, and moving by words is with `Option`. So on a Mac the button by
  default sends `Option` and shows “⌥”. With no computer connected the label stays as for the last one.
  For each computer you can choose `Ctrl`, `Option` or `Cmd`.
- **The digits** are sent as the top row of the keyboard, not as the numeric keypad. Otherwise, with Num Lock off in
  Windows and Linux, arrows would come out instead of numbers. There is both a comma and a point, because the decimal mark differs.
- A short vibration on every press, so it can be felt without looking. A setting, on by default.
- With no computer connected, or while text is being typed, a press on these panels does nothing and there is no
  vibration. The key may show the colour of the finger on it, but it does not stay lit.
- After a key from these panels other than Copy, the swipes for undoing dictation are disabled. After a number the next dictation
  starts with a space and a lowercase letter; after an arrow or `Enter` it starts as after a click.

## Letters

A keyboard with letters, only with the phone sideways, was requested by the owner [O]; the details are [P].

```
┌─────┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬─────┐
│ Esc │ 1 │ 2 │ 3 │ 4 │ 5 │ 6 │ 7 │ 8 │ 9 │ 0 │ - │ = │  ⌫  │
│ Tab  │ Q │ W │ E │ R │ T │ Y │ U │ I │ O │ P │ [ │ ]       │
│ Caps  │ A │ S │ D │ F │ G │ H │ J │ K │ L │ ; │ ' │ Enter  │
│ Shift   │ Z │ X │ C │ V │ B │ N │ M │ , │ . │ / │ ↑ │ Del  │
│ Ctrl │ ⌥ │ ⌘ │ ` │        Space        │ \ │ ← │ ↓ │ →     │
└──────┴───┴───┴───┴─────────────────────┴───┴───┴───┴───────┘
```

- **Orientation:** choosing the letters asks the system to lay the screen sideways, also when rotation is off. Leaving them
  gives the orientation back. On a screen that stays upright (split screen, some tablets) there is a note instead of the keys.
- **Keys** are sent when they are touched, and the phone repeats the latest while it stays so, as on the arrows. A key that
  went with a modifier under a finger stops repeating when that finger is lifted.
- **Modifiers** last for one key: a tap turns one on, the next key or a second tap turns it off. Under a finger one stays
  on for any number of keys. They are apart from the switches of the arrows, which last until the next press.
- A modifier goes to the computer only together with a key. Alone, Alt or Win would open a menu after a tap that was
  thought better of. The Start menu opens with `Ctrl+Esc`.
- **The labels** are those of an American keyboard, and the modifiers are named as on the computer in force,
  or the last one while none is connected. What comes out
  follows the layout of the computer; the panel does not switch the language, and does not know if its keys switched it.
- **Dictation** goes on from what was typed: after a letter with a space, after a space without one, after an arrow as after
  a click. Its undo is disabled by any key that changes the text or the cursor. No modifier gets into dictated text.
- What is typed is never written to a file or logged.
- Leaving the panel, turning the screen, hiding the application, a lost link and the start of a recording let go of
  everything, and the lights go off.

## Dictation

- You hold the button, a vibration when the microphone is ready, you speak, you let go. The text is entered at once, without preview. [O]
- The microphone starts after ~0.2 s of holding; on silence nothing is entered. [P]
- Three buttons, one per language. The button determines the model and the language the computer is switched to. [O]
- English and French share a model (NeMo FastConformer en/de/es/fr, int8, about 138 MB). It adds the
  punctuation marks itself and wants half a second of silence around the speech. [O]
- Bulgarian model: `preslaff/bulgarian-asr-zipformer`, int8, about 74 MB, Apache-2.0, through sherpa-onnx. [O]
- The model recognises a whole phrase, after the button is released, not word by word.
- The models are inside the application itself. It does not ask for internet permission, and the audio is not recorded. [P]
- The model's vocabulary has no capital letters or punctuation marks. So the spoken “точка” (full stop), “запетая” (comma),
  “въпросителен знак” (question mark), “удивителен знак” (exclamation mark) and “нов ред” (new line) become marks, and a sentence starts with a capital letter.
  A setting, on by default. [P]
- “нов ред” (new line) sends `Shift+Enter`, because `Enter` sends the message in many chats, and that cannot be undone.
  Setting: `Enter`. [P]
- A space is put before the next dictation, not after the previous one, and none is put before a punctuation mark.
  A capital letter follows the end of a sentence, a new line and the first dictation after a click. [P]
- Vibrations: one short = listening; two = heard nothing; one long = no connection. The field repeats the same in words,
  but it is not the only signal. [P]
- With “БГ” foreign words come out in Cyrillic. Accepted for the first version.
- Swipe on the field to the left: deletes the last dictation. To the right: deletes it, switches the language and enters
  it again. Both are disabled after a click or other input from the phone, because the cursor position is no longer
  certain. [P]
- Known limitation: if the program on the computer corrects the text itself or the cursor was moved with another
  mouse, the deletion may hit the wrong characters.

## Language and layout

The settings are separate for each computer. [P]

1. **Switching** [O: it should be a setting]: `Win+Space`, `Alt+Shift`, `Ctrl+Shift`, `Ctrl+Space`, `Caps Lock`,
   an own combination, a separate combination straight to Bulgarian, or by hand.
   Most combinations only jump to the next language, and the phone does not see which one is active. So for each
   computer the usual language (English by default) and a guess of the current one are kept. The fix with a
   swipe to the right flips the guess. A separate combination straight to Bulgarian is the most reliable and
   the settings recommend it. [P]
2. **Layout**: BDS (Bulgarian standard) or phonetic. There is more than one phonetic layout, so the application types a test text
   in several variants and the user points to the right one. [P]
   A Mac may have recorded the phone as a European keyboard. Then it swaps two keys and instead of “ч” (or
   “ю” in the new phonetic) “§” comes out. The phone does not see this, so each Mac has a setting
   “European keyboard”, on by default, which swaps them back on the way out to the computer.
3. **Order during dictation**: switch to the button's language if the computer is on the other one, type, switch back. With “by hand” there is no switching. [P]

4. **Latin script**: a US layout is expected. On a Mac accents are typed with dead keys (`Option`), elsewhere
   the letters come out without the accent. [P]
5. **Application language**: English, Bulgarian or French, from the settings; English by default,
   regardless of the phone's language. The name “Touchpad” is not translated. [O, the name: P]

The owner uses phonetic. [O]

## Computers and connecting

[P] for the whole section.

- Pairing is done from the computer's Bluetooth settings while the application is open and the phone is visible.
- On first connection the user chooses the system, layout and switching. They are remembered for this computer.
- One computer is active. On opening, the application connects to the last one; another is chosen from the settings.
- A radio link that the computer opened before the application registered is not used: the phone puts it to sleep for up to
  0.75 s and letters repeat. The application drops it and connects again; until then it shows “connecting”. If within 2 s
  the link does not drop (another service holds it), it is used as it is, at most one attempt for it.

## Parts

Each part has one responsibility and sees the others only through a small interface (SOLID).

| Part | Responsibility | Does not know about |
|---|---|---|
| Gestures (core) | touches → intents (“click”, “scroll”) | Bluetooth, screen |
| Motion (core) | acceleration and inertia | gestures, Bluetooth |
| Commands by system (core) | intent → combination for Mac/Windows/Linux | touches |
| Layouts (core) | text → keys | speech, Bluetooth |
| Typing (core) | switching, writing, undo, fix | where the text comes from |
| Marks (core) | spoken marks and capital letters | the model |
| Output (core) | one queue to the computer; remembers pressed buttons and keys, releases them on disconnect; does not let a gesture's combination slip into dictated text | gestures, speech, Bluetooth |
| Session (core) | connects the parts and follows the lifecycle; no logic of its own | the parts' details |
| HID link (Android) | registration, connecting, sending | gestures, speech |
| Microphone (Android) | recording while requested | the model |
| Recognition (Android) | audio → text | keyboard, screen |
| Profiles (model and interface in the core, storage in Android) | settings for each computer | how they are used |
| Key panels (core) | pressed panel key → key to the output; Ctrl and Shift as switches; copy and paste; letters with modifiers for one key | screen, Bluetooth |
| Strip, trackpad, arrows, numbers, letters, settings (Android) | separate views; a new panel is added without touching the others | each other |

Two connections go through small interfaces: “Gestures” only ask whether inertia is running, and “Typing” receives a
neutral event “the cursor position may have changed”, without knowing about clicks.

The core is pure Kotlin without Android dependencies and is tested without a phone.

## Verification

- The core: automated tests with recorded touches, layouts and undo scenarios.
- Responsiveness inside the phone: from the touch time reported by Android to the hand-off to Bluetooth, with
  per-frame event batching turned off. Guideline: under 10 ms in 95% of cases. [P]
- End-to-end responsiveness: slow-motion video that captures the finger and the cursor together. It is recorded as a number, but
  the owner decides after a few minutes of real work. [P]
- Dictation: 30 sentences of free speech; errors and the time from release to the first letter are measured.
- Real devices: at least one mid-range Android phone with a Mac; Windows and Linux when available.

## Order of work

0. **Phone check**: whether it has the HID profile. If “no”, another phone is chosen.
   The main one is the Pixel 10 Pro, the second the Moto G100. [O]
1. **Cursor and click** on a real computer. Responsiveness is measured. If it is not good, the cause is sought and it is
   compared with a second phone before deciding whether to continue.
2. The remaining gestures and the per-system profiles.
3. Keyboard: layouts, switching, test text.
4. Dictation.
5. Arrows and numbers.
6. Settings and finishing.

## iPhone later

iOS officially does not allow an application to present itself as a Bluetooth mouse. There are unofficial projects that
get around the check, but Apple does not support this and it may stop working at any time. The realistic routes are a helper
program on the computer or a small external Bluetooth device. The core is used in both cases; only the link
changes. This is decided in a separate design.

## Left to the implementer

The exact gesture thresholds, the acceleration curve, the HID descriptor, the look of the settings and the name.

## Sources

- https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice
- https://mobilityarena.com/android-p-bluetooth-hid-device-profile/
- https://joycondroid.gitbook.io/joycondroid/compatibility
- https://developer.apple.com/forums/thread/725238
- https://ploopyco.github.io/knob/appendices/macos
