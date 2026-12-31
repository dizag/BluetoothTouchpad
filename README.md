# LoudTouch

<img src="docs/logo.svg" width="96" alt="The logo: a cursor with a wave of hexagons around its tip">

LoudTouch turns an Android phone into a wireless touchpad and voice keyboard for a computer, a TV or any similar device.
It works over Bluetooth and needs nothing installed on the other side, which sees the phone as an ordinary mouse with a
keyboard.

**[Download LoudTouch 0.6 for Android](https://github.com/dizag/BluetoothTouchpad/releases/download/v0.6/loudtouch-0.6.apk)** (APK, 335 MB)

<img src="marketing/loudtouch-post-en.png" width="540" alt="A picture made for the announcement: a cursor on a wave of hexagons, keys, the circle shown while you speak, and a recipe turned into text and read aloud">

## What it can do

- **Touchpad:** cursor, clicks, dragging, scrolling, zoom and three-finger gestures.
- **Dictation:** hold a button and speak Bulgarian, English or French; the computer gets the text as typed keys.
- **Keyboard:** panels with arrows, numbers and letters, with buttons for copy, paste and delete.
- **LoudLens:** photograph a cooking recipe, hear it read aloud or send its text to the computer.
- **Private:** speech and print are recognised on the phone. The app has no internet permission.
- **Yours to set:** speeds, gestures and look, and separate settings for each Mac, Windows or Linux computer. The
  interface is in English, Bulgarian or French, upright or sideways.

You need a phone with Android 10 or newer and a 64-bit ARM processor (arm64). The phone manufacturer may
have turned off the Bluetooth role the app needs. In that case the app says so on the screen.

## Installing on the phone

1. On the phone, download [loudtouch-0.6.apk](https://github.com/dizag/BluetoothTouchpad/releases/download/v0.6/loudtouch-0.6.apk),
   the newest version. All versions are on the [releases](https://github.com/dizag/BluetoothTouchpad/releases) page.
2. Open the downloaded file. If Android asks, allow the browser to install apps.
3. Press “Install” and open “LoudTouch”. The file is about 335 MB, because everything that recognises
   speech and print is inside.

Up to version 0.4 the app was called “Touchpad” and had no [LoudLens](#loudlens).

A newer version is installed over the old one in the same way, and the settings are kept. If Android refuses because of
a different signature, the installed version was built on another computer: it has to be removed first, and the
settings go with it.

## Language of the app

The app is in English until you choose another language: the gear → “Language” → “English”, “Български”
(Bulgarian) or “Français”. The names below are from the English interface.

## How to use it, in short

1. Connect the phone to the computer ([First connection](#first-connection)). This is done once.
2. Keep the app open and move your finger on the screen. A short tap is a click, two fingers scroll
   ([Gestures](#gestures)).
3. For text: hold “БГ” (Bulgarian), “EN” or “FR”, wait for the vibration, say it and release. Until you set up
   language switching, first switch the language on the computer itself ([Dictation](#dictation)).
4. For arrows, numbers or a whole keyboard: the “←→”, “123” and “ABC” buttons at the bottom
   ([Arrows, numbers and letters](#arrows-numbers-and-letters)).
5. Settings open from the gear ([Settings](#settings)).
6. To hear a recipe: the “LoudLens” button ([LoudLens](#loudlens)).

## Where the project stands

Early version. It has been used on a Pixel 10 Pro XL with a Mac: pairing, cursor, scrolling, settings and dictation in
Bulgarian work. The other gestures and the panels have not yet been checked one by one.
It also works with one television, a Philips OLED with Android TV: connecting, scrolling and going back.

**Not yet tried:** Moto G100, phones with Android 10 or 11, computers with Windows and Linux,
televisions other than that one.

Details: [checks on the phone](docs/device-check.md) and [acceptance sheet](docs/acceptance.md).

LoudLens was a separate app first. There its automated tests with made pages passed on the Pixel, and the app opened.
Not confirmed yet: reading a real printed page, sound from the speaker, the torch, memory while reading and enlarging
the photo. Inside this app it opens on the Pixel and sends its text to a computer.

## First connection

1. Add a Bulgarian keyboard layout on the computer.
2. Turn on Bluetooth on the phone and on the computer and open “LoudTouch”.
3. Press “New computer” (at the bottom). On Android 12 and up, allow “Nearby devices”. Then
   allow the phone to be visible (2 minutes).
4. In the computer's Bluetooth settings, choose the phone and confirm the pairing. A Mac may show
   a keyboard identification window; it can be skipped.
5. The app asks about the computer (“New computer: …”):
   - “System”: Mac, Windows, Linux (GNOME), Linux (KDE) or Android TV;
   - “Bulgarian layout”: which Bulgarian layout the computer uses;
   - “How the computer switches language”: “By hand” means that you switch the language yourself before dictating.

   Press “Save”. With “Not now” the computer is treated as a Mac and the question comes again at the next connection.
6. If the computer usually types in Bulgarian or is in Bulgarian right now, say so: the gear
   → “Computers” → the computer → “Usual language” and “The computer is now in”.
7. Check the layout with “Test text” (see “Dictation”).

While a computer is connected, the bottom bar with the “New computer” button is not shown.
Another computer is added from “Computers”.

The app keeps the connection only while it is open on the screen. If the connection is lost or the computer does not
answer, the app retries on its own: after 1, 2, 5, 10 and 20 seconds, then every 30. When you return to the
screen it retries at once. It tries the last connected or chosen computer, and if there is none, the only
paired one. While the phone is visible to a new computer, it does not look for another.

To choose a computer yourself, open “Computers”. For a saved computer, press its name and then
“Connect”. Paired computers that have no settings yet are below the saved ones, each with “Connect” and its
name; after connecting, the app asks about the system and the layout.

A television paired with the phone is listed there too, and works as a computer would if it takes a Bluetooth mouse and
keyboard. The app does not connect to it by itself until you have connected it once.
Set its “System” to “Android TV”: taken for a Mac, it scrolls far too fast and the wrong way.
It has a scrolling speed of its own under “Scrolling”, separate from that of the computers.
On a television three fingers to the right always go back, like the Back button of the remote control.

## Gestures

### Touchpad

| Gesture | Result |
|---|---|
| Moving one finger | moves the cursor (fast movement goes further) |
| Short tap | left click |
| Two quick taps | double click |
| Hold (about 0.3 s, until the vibration) and lift | right click |
| Hold and move | drag with the left button; you can lift the finger for a moment and continue (“Hold to drag”, on by default) |
| Tap, a second touch at once and move | drag; in text selects whole words (“Tap, then drag”, on by default) |
| Short tap with two fingers | right click |
| Short tap with three fingers | middle click |
| Two fingers in one direction | scroll; the content follows the fingers |
| Tap while scrolling continues by inertia | stops it, without a click |
| Two fingers moving apart or together | zoom in or out, in steps |
| Three fingers to the left | the desktop on the right (with “Back and forward”: forward) |
| Three fingers to the right | the desktop on the left (with “Back and forward”: back) |
| Three fingers up | all windows |
| Three fingers down | shows the desktop |

Three fingers and zoom send key combinations according to the computer's system. Each one can be
changed in “Keys for the gestures”.

### How to select text

- **Whole words:** tap the word, touch the same place again at once and, without lifting, slide.
- **To the letter:** put the cursor at the start, hold still until the vibration and slide.
- **With the visible buttons:** hold the left button with one finger and move with another (“Visible left and right buttons”).

### The text field

| Gesture | Result |
|---|---|
| Short tap | “Enter” on the computer |
| Swipe left | deletes the last dictation |
| Swipe right | deletes it and types it again, assuming the computer was in the other language. With “By hand” the app does not change the language: first switch it to Bulgarian on the computer itself (not with the phone's touchpad), then swipe |
| Hold (half a second) | opens the settings |

The two swipes do nothing if the cursor position may have changed after the dictation (for example a click,
an arrow, a number, a letter or “Paste” from the phone).

The app does not see the computer's own mouse and keyboard. If you clicked or typed with them after the
dictation, do not swipe on the field: other text will be deleted.

## Arrows, numbers and letters

At the bottom of the screen, the “←→” button shows the arrows, “123” shows the numbers and “ABC” shows a keyboard. Pressing the
lit button again brings back the touchpad; you can go from one panel straight to another. The talk buttons work with all of them.

- **Arrows:** the four arrows, “Shift” and a button for moving by words (“⌥” for Mac, “Ctrl” for the others;
  changed from “The word button beside the arrows sends”). “Shift” and this button are switches: one press turns
  them on and they stay lit, the next turns them off. Below are “Copy” and “Paste”, which press Cmd+C and Cmd+V on a Mac,
  Ctrl+C and Ctrl+V on the others. “Del” deletes the selected text or what is after the cursor; it is above “Shift”, or
  beside “Paste” with the phone on its side. These three turn the two switches off first.
- **Numbers:** digits, “⌫”, “/”, “*”, “−”, “+”, comma, point and “Enter”.
- **Letters:** a whole keyboard, only with the phone on its side. The screen turns by itself, even if rotation is turned
  off on the phone; when you leave the keyboard, the phone decides again.

On the keyboard with letters:

- “Shift”, “Ctrl”, “⌥” and “⌘” (“Alt” and “Win” or “Super” for the others) work for one key: tap “Shift”, then a letter.
  A second tap turns it off. Hold it to use it with several keys, for example “⌘” with “Tab” pressed a few times.
- A modifier alone does nothing on the computer. For the Start menu press “Ctrl” and “Esc”.
- The labels are those of an American keyboard. What is typed follows the language and the layout set on the computer.
  If you switch the language there with this keyboard, the app does not notice it.

An arrow, “Del”, a letter or a key of the numbers repeats while the finger is on it; the phone does the repeating.
The arrows, “⌫” and “Del” start repeating sooner than the rest. “Copy”, “Paste” and “Caps Lock” are sent once for each
press. “Del” stops when a switch is pressed, and a letter when the modifier held with it is lifted.

## Dictation

1. Hold the button for the language you will speak: “БГ” (Bulgarian), “EN” or “FR”. Wait for the vibration and “listening”, then speak.
2. Release. The text is typed on the computer at once, without a preview. One recording is at most 60 seconds.

- **The computer's language.** If “Computers” has a choice of how the computer switches language, the app switches it
  before the text and switches it back afterwards, in both directions. With “By hand” you switch it. With “Straight to
  Bulgarian (recommended)”, “EN” and “FR” also need a “Combination for going back”; without it the language is not changed.
- For “EN” and “FR” the computer's other layout has to be the American one (“U.S.” or “ABC” on a Mac).
- English numbers are written in digits: “twenty-five” gives “25”. Below ten they stay words inside a sentence.
- French letters with accents (“é”, “ç”) come out on a Mac. On Windows and Linux they come out without the accent.
- The first press only asks for the microphone permission.
- With “БГ”: the spoken words “точка” (full stop), “запетая” (comma), “въпросителен знак” (question mark),
  “удивителен знак” (exclamation mark) and “нов ред” (new line) become characters (the setting
  “Spoken punctuation in Bulgarian”). With “EN” and “FR” punctuation is added automatically,
  but on a television without the full stop at the end.
- Recognition happens on the phone. The app has no internet permission, and the sound is not recorded to a
  file.
- If the screen turns while you hold the button, the recording ends there and what you said is typed.
- App hidden or connection dropped: whatever was not finished is not typed after you return.

### Test text: which layout is right

Turn on Bulgarian on the computer, open an empty document and in the settings choose “Test text” →
“Type the three variants”. Three numbered lines appear. The right line is the one that looks exactly like this
after the number:

```
чшщъьѝюяжв йцф ЧШЩ .,?!
```

Press its number in the app and the layout is saved for this computer.

### A Mac types “§” instead of “ч”

A Mac usually registers the phone as a European keyboard and swaps two keys. The app expects this and puts them back
in place. If you still get “§”, open “Computers” → the computer and flip the “European
keyboard” setting. The same switch is also in “Test text”. In the new phonetic layout this happens with “ю”.

## Settings

| Screen | What is configured |
|---|---|
| “Touch” | “Cursor speed” (all movement), “Cursor acceleration” (only faster movements), “Hold to drag”, “Tap, then drag”, “Visible left and right buttons”, “Three fingers sideways”, “Vibrate on key press” |
| “Scrolling” | “Scrolling speed”, “Inertia”, “Reverse direction”; “Smooth scrolling” while a Mac is connected; “Scrolling speed on the television” while an Android TV is connected |
| “Dictation” | “Spoken punctuation in Bulgarian”; “New line” as “Shift+Enter” or “Enter” |
| “Look” | “Trackpad background”: “Plain”, “Hexagons” (default), “Triangles”; “Show the voice while talking” (on by default). Neither is drawn in battery saver or when system animations are off |
| “Language” | the language of the app: English, Български, Français |
| “Computers” | list, “New computer”; for each: “Connect”, “System”, languages, “Bulgarian layout”, “European keyboard” and “Smooth scrolling” (Mac only), language switching, the word button, “Keys for the gestures”, “Forget the computer” |
| “Test text” | layout check on the connected computer |

## LoudLens

New in version 0.5. Not all of it has been tried on a phone: see [Where the project stands](#where-the-project-stands).

LoudLens reads a printed page aloud, above all a cooking recipe. The “LoudLens” button is beside the “←→”, “123” and
“ABC” buttons. It opens the camera on the whole screen; the arrow in the top corner, or “Back” of the phone, returns to
the touchpad, and the connection to the computer stays. No computer is needed to read. The first time LoudLens is
opened, Android asks for the camera. Some messages in it call it “the magnifier”.

### Take a photo and hear it

1. Point the phone at the text and hold still. The photo is taken by itself when the picture is sharp and still;
   “Capture” takes it at once. Two fingers zoom the camera, a tap focuses. The torch comes on in the dark, and “Torch”
   turns it on or off.
2. The photo stays on the screen with the recognised text beside or below it. Reading starts by itself, and the rest of
   a long page appears while it is read. “Stop” silences it, “Read again” starts from the beginning.
3. “Auto”, “BG”, “EN” and “FR” choose the voice for this page. “New photo” goes back to the camera.

To enlarge the photo, move two fingers apart on it (up to 8 times). One finger moves it. A double tap enlarges it
3 times, or shows it whole again.

Recognition can be wrong. Compare amounts and units with the photo. A line that could not be read has “[...]” in its
place; the screen says how many there are, and the voice says once that there are some.

### Which voice reads

| Language of the page | Voice |
|---|---|
| Bulgarian | a voice that is inside the app |
| English, French | a voice of the phone's speech engine, which is another app; the text is handed to it. Only an installed voice marked as working offline is used |

One voice reads the whole page. If the phone has no such English or French voice, the text is shown and a message says
so, with the button “Get the voice” if the phone has a screen for that.

### Send the text to the computer

Connect the computer, put its cursor where the text is to go, and press “Send”. It types the whole text that is shown,
with its line breaks. The button is disabled, and says why, with no computer connected and until the whole page is
recognised.

- While it types, the button is “Stop”. Stopping takes up to about three seconds (by calculation, not measured).
- The computer's language is handled as for [dictation](#dictation): with “By hand” you switch it yourself.
- Fractions and typographic marks are typed as plain ones (“½” as “1/2”). French letters with accents come out as for
  [dictation](#dictation): without the accent on Windows and Linux (“é” as “e”), and on a Mac too while Caps Lock is on.
  A character with no key and no plain form is skipped, and the skipped ones are shown when the typing ends.
- Where the layout has no key for a mark that keeps two amounts apart, another mark is typed: on BDS “1 (200 г) масло”
  comes out as “1, 200 г, масло”, “2 * 3” as “2 х 3” and “[...]” as “...”.
- Closing LoudLens or leaving the app stops the typing. Turning the phone does not, and neither does “New photo”:
  “Stop” is then shown over the picture of the camera.

### What happens to photos and texts

The app keeps them in memory only. It does not write them to files or logs, and it has no internet permission. The text
leaves the app in two cases: “Send” types it on your computer, and English or French text goes to the phone's speech
engine. The phone keeps no picture of LoudLens for the list of recent apps. On Android 10 to 12 this also means that no
screenshot of it can be taken.

## Building from source

You need JDK 21 and the Android SDK (platform 37.2, build tools 37.0.0). The path to the SDK is set with the variable
`ANDROID_HOME` or with `sdk.dir` in `local.properties`.

**The app does not build without the two scripts below; the tests of `shared`, `core` and `magnifier-core` run without
them.** The speech library and the two speech models are not in git:

```sh
tools/fetch-speech.sh <folder with the Bulgarian model> <folder with the shared model for English and French>
```

The script downloads the library from GitHub and **copies** the models from the given folders. It does not download the models
themselves; where they come from is written in [NOTICE.md](NOTICE.md). The four files needed for each are listed in
[the script](tools/fetch-speech.sh).

LoudLens has models of its own, which are not in git either. The second script downloads the networks that read print
from Hugging Face and copies the Bulgarian voice from a clone of another repository. That clone needs Git LFS, or its
`scripts/prepare-assets.sh`:

```sh
tools/fetch-magnifier.sh <folder "extension" of a clone of https://github.com/dizag/ChromeAddonTalkBG>
```

```sh
# tests without a phone
./gradlew :shared:jvmTest :core:jvmTest :magnifier-core:jvmTest :magnifier:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleDebug                     # debug APK
./gradlew :app:installDebug                      # installs on a phone connected by cable
```

## How the code is divided

| Module | What is in it |
|---|---|
| `shared` | what both sides need, without Android: a queue of a thread, a value that is observed, something loaded once |
| `core` | the logic without Android: gestures, movement, commands per system, layouts, typing, the course of a dictation, panels, profiles and settings |
| `app` | everything for Android: Bluetooth, microphone, recognition model, screens, saving the settings |
| `magnifier-core` | the logic of LoudLens without Android: finding and recognising lines, the text of a page, reading it, the Bulgarian voice |
| `magnifier` | the LoudLens screen: camera, the networks that read print, voices. It knows nothing of the trackpad |

How the parts fit together, on one page: [architecture](docs/architecture.md).
The decisions and the reasons for them: [design](docs/superpowers/specs/2026-12-29-bluetooth-trackpad-design.md).
Measuring speed: [docs/latency.md](docs/latency.md).

## Licences of the embedded parts

They are listed in [NOTICE.md](NOTICE.md), together with what has not yet been verified about them. The notice and the
licence texts in [licenses](licenses) are also inside the APK.
