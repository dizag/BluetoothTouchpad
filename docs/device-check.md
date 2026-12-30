# Checks on the phones

| Phone | Android | `bluetooth.profile.hid.device.enabled` | `HidDeviceService` in `dumpsys` | Result |
|---|---|---|---|---|
| Pixel 10 Pro XL (arm64-v8a) | 17 (API 37) | `true` | works | Pass, 2026-12-29 |
| Moto G100 | – | – | – | Not yet checked |

This shows that the profile is turned on in the phone. Whether a computer accepts it as a mouse and keyboard is proven in task 3.

## Registration as a HID device (task 3)

| Phone | `registersWithinFiveSeconds()` | Notes |
|---|---|---|
| Pixel 10 Pro XL, Android 17 | Pass, 2026-12-29 | `registerApp` is accepted and the connection reaches “Waiting”. Run with the screen locked. |
| Moto G100 | – | Not yet checked. “Unsupported” is also a valid result. |

## With a real computer (task 3, step 7)

| Phone and computer | Pairing | Cursor | Connection after hiding and returning |
|---|---|---|---|
| Pixel 10 Pro XL → Mac | Pass, 2026-12-29 | The test button moves it | Not yet checked |

macOS shows a keyboard identification window, because the phone also presents itself as a keyboard. It can be skipped.

## Automatic connection on cold start (task 4b)

2026-12-29, Pixel 10 Pro XL → Mac.

| Check | Result |
|---|---|
| Temporary trial: `connect()` from the phone to the paired Mac | Pass: `CONNECTED` about 60 ms after `connect()`; the cursor receives reports. |
| The final version calls `connect()` to the Mac on opening | Pass: about 0.15 s after opening. |
| The final version reaches `CONNECTED` after a cold start | **Not yet observed.** There is no measured time from opening to `CONNECTED`. |
| The saved computer is used on the next start | **Not yet observed on the phone** (covered by the JVM tests). |

Why it has not been observed: the Mac refuses every incoming HID connection from the phone (`Incoming connection refused: STATUS 530`). The likely cause, which is not confirmed: the app was force-stopped during the handshake (the Mac accepted the control channel, PSM 17, and the interrupt channel, PSM 19, did not arrive). The moment of the stop was not recorded.

How to finish it: on the Mac, in the Bluetooth settings, press “Disconnect” for the phone (not “Forget”) or turn Bluetooth off and on; then close the app completely and open it again. Expected: the connected state without pressing anything. Open it once more, to check the saved computer too.

## Two-finger scrolling and inertia (task 6)

Open checks: none of them has yet been tried on a phone with a computer. A computer without a saved profile is treated as a Mac.

| Check | Expected | Result |
|---|---|---|
| Vertical scrolling on a Mac with “Natural scrolling” on | The content follows the fingers. | Open |
| Horizontal scrolling on a Mac | The content follows the fingers. | Open |
| Inertia | A fast swipe continues and fades out naturally; fingers that stopped before lifting give no inertia. | Open |
| Tap during inertia | Stops at once, without a click (also with a two-finger tap). | Open |
| Scrolling versus pinching | Each gesture is recognised and does not turn into the other. A pinch with a still thumb, and at an angle, should not scroll: scrolling needs both fingers to travel 8 dp in one direction. | Open |
| Stray horizontal movement | Vertical scrolling does not move the content sideways (there is no axis lock). | Open |
| Fine steps on a Mac (plan, task 6, step 5) | Comparison of the descriptor with `fineScroll` and without it, with a new pairing for each; whether the Mac turns on the fine mode and which is smoother is written in `docs/latency.md`. The owner's choice becomes the default. For now the registered descriptor has `fineScroll = true`. | Open |
| Slow scrolling on a Mac paired again, “Smooth scrolling” on | The page follows slow fingers without jumps and does not race with fast ones; `HIDScrollResolution` on the Mac is 83230720 (1270). Reconnecting without a new pairing leaves it at 589824 (9), checked on 2026-12-30. | Works (2026-12-30, Pixel 10 Pro XL with a Mac) |
| Scrolling on Windows and Linux with the declared resolution | As before: the wheel’s physical range changes nothing there. | Open |

## Profiles and system commands (task 7)

Open checks: none of them has yet been tried on a phone with a computer. A combination that does not work is changed in `CommandTable`.

| Check | Expected | Result |
|---|---|---|
| Three fingers left and right on a Mac, with a Latin and with a Bulgarian layout | Left goes to the desktop on the right, right to the one on the left; one per gesture. | Open |
| Three fingers up on a Mac, with a Latin and with a Bulgarian layout | Mission Control. | Open |
| Three fingers down on a Mac, with a Latin and with a Bulgarian layout | The desktop is shown (F11). | Open |
| Pinch on a Mac, with a Latin and with a Bulgarian layout | Spreading zooms in (Cmd+=), pinching zooms out (Cmd+-); one step per threshold. | Open |
| First connection to a computer without a profile | A dialog appears with the computer's name and with Mac, “Phonetic (traditional)” and “By hand” preselected. Win+Space is shown as Cmd+Space while Mac is selected. | Open |
| “Save” | The dialog closes, the choice applies at once and is not asked again, also after a restart. | Open |
| Closing without saving (“Not now” or “back”) | The mouse works as for a Mac; it is not asked again until the next connection. | Open |
| Rotation while the dialog is open | One dialog remains with the choice made, and it scrolls in landscape. | Open |
| Dialog appearing during a touch | No stuck button and the cursor does not keep moving on its own. | Open |
| Connection lost or settings opened while the dialog is shown | The dialog disappears; it is not shown over the settings. | Open |

## Dictation: punctuation, language and undo (task 9)

Open checks: none of them has yet been tried on a phone with a computer. They are checked with a dictation or with “Test text”.

| Check | Expected | Result |
|---|---|---|
| The test text (`Layouts.PROBE`) in TextEdit on a Mac with BDS | Comes out exactly as written. | Open |
| The test text in TextEdit with “Phonetic (traditional)” | Comes out exactly as written. | Open |
| The test text in TextEdit with the new phonetic layout | Comes out exactly as written. | Open |
| A sentence when the Mac is in English and switching is chosen | Switches to Bulgarian, types and returns to English. | Open |
| The pause after switching (120 ms) | The first letters do not come out in Latin script. If they do, the pause is increased and the value is written here. | Open |
| The letter “ѝ” | “ѝ” comes out, not another character. | Open |
| “New line” in a chat | `Shift+Enter` makes a new line and does not send the message. | Open |
| Undo of the last dictation | Deletes exactly what was typed, not one character more. | Open |
| Typing again in the other language | The Latin letters are deleted and the same text comes out in Bulgarian. | Open |

## Microphone and recognition (task 10)

Open checks: nothing from this task has been run on a phone. Before the build, `tools/fetch-speech.sh <Bulgarian model folder> <shared model folder>` puts in place the library and the models, which are not in git.

The recording for `recognisesKnownPhrase()` is still missing: the owner records “добър ден” (Bulgarian for “good day”; WAV, 16 kHz, mono, 16 bit) and puts it at `app/src/androidTest/assets/dobar_den_16k.wav`. While it is missing, the test is skipped.

| Check | Expected | Result |
|---|---|---|
| `./gradlew :app:connectedDebugAndroidTest` (`silenceGivesEmpty()`, `noInternetPermission()`) | They pass. | Open |
| `recognisesKnownPhrase()` with the owner's recording | Passes with “добър ден”. | Open |
| Silence threshold (−46 dBFS, `QuietCheck`), after task 11 | A quiet room types nothing; quiet speech close to the phone is not lost. | Open |
| Very short hold with speech, after task 11 | The app does not crash. | Open |
| End of the sentence when the button is released, after task 11 | The last word is not cut off. | Open |
| Recognition time for 5 s of speech, after task 11 | Written in `docs/latency.md`. | Open |

`silenceGivesEmpty()` alone does not prove that the model loads: the silent recording does not reach it, and with a model that is not loaded the answer is again empty. Loading is checked by `SherpaEngineTest`.

| Check | Expected | Result |
|---|---|---|
| `everyModelTranscribesSoundAndAVeryShortPiece()` | Each model loads and accepts a sound and a very short piece without an error. | Open |

## Dictation: the bar and the button (task 11)

Open checks: nothing from this task has been run on a phone (`./gradlew :app:installDebug`).

| Check | Expected | Result |
|---|---|---|
| Dictation on a Mac while the other hand moves the cursor (plan, step 6) | The text is typed after release; the cursor does not stop and the fingers in the two places do not interfere. | Open |
| Undo by swiping left on the field | Deletes exactly the last dictation; the field shows “deleted”. | Open |
| Fixing the language by swiping right | The Latin letters are deleted and the same text comes out in Bulgarian. | Open |
| Dictation in a chat with “нов ред” (new line) | A new line, without the message being sent. | Open |
| Holding the field (500 ms) | The settings open; “Enter” is not sent. | Open |
| Swipe on the field started from the right edge of the screen | Does not trigger “back”. | Open |
| Finger slid off “БГ” | Recording continues until the finger is lifted. | Open |
| First press of “БГ” | Asks for the microphone and records nothing; after allowing it, the next press records. | Open |
| Microphone refused | The field shows “allow the microphone in the phone’s settings”. | Open |
| Vibrations | One short when ready to listen, two for “heard nothing”, one long when there is no connection. | Open |
| The bar in portrait and landscape | Not under the camera; the button and the field are whole; long text ends with an ellipsis. | Open |
| Turning the phone while speaking, talk button held | The microphone stops at the turn and what was said until then is typed; it does not start again by itself. | Open |
| Talk button held and speaking upright, then “ABC” with another finger; from the letters the same with “←→”, rotation off | As in the row above. | Open |
| Home screen while speaking, talk button held, from the letters too | The microphone stops and nothing is typed. | Open |
| Screen turning off while speaking | The microphone stops and what was said is not typed after returning. | Open |
| Notifications pulled down while text is being typed | Typing runs to the end, without repeated or stuck letters. | Open |
| Click and movement right after a dictation of about 100 characters, while the text is still being typed | Nothing of the text is lost; the click lands where it is aimed, and the cursor waits until the end of the text. The measured pause is written here (by calculation up to about 1.6 s). | Open |

## Panels with arrows and numbers (task 12)

Open checks: the two panels and switching between them, on the phone connected to a Mac and to Windows.

| Check | Expected | Result |
|---|---|---|
| Held arrow | The computer's cursor moves continuously while the finger is on the key | Open |
| Shift and arrow | The text is selected | Open |
| ⌥ and left or right arrow on a Mac | The cursor jumps one word at a time | Open |
| Numbers, comma and point in a table with an English layout on the computer | Exactly the pressed characters appear | Open |
| Numbers, comma and point in a table with a Bulgarian layout on the computer | Exactly the pressed characters appear | Open |
| One press on Shift | The button lights up under the finger and stays lit, and the following arrows select; the next press turns it off | Open |
| Shift held for a few seconds, then lifted | It stays lit; only the next press turns it off | Open |
| Shift and ⌥ (Ctrl) both on, then arrows | The text is selected word by word; each goes off on its own | Open |
| Two hands at once: Shift under one finger and arrows under another | Both fingers work; after lifting only the lit Shift stays pressed | Open |
| Shift lit and an arrow held, then Copy with another finger | The arrow stops, Shift goes off, the selected text is copied and stays selected | Open |
| Shift, an arrow, a number, Copy and Paste with no computer connected | No button stays lit after the finger is lifted and nothing vibrates; after connecting all of them work | Open |
| “Shift” and the word button beside the other keys | The labels are in the middle of the keys, as on the arrows | Open |
| Shift with TalkBack | It is read as checked or not checked, and a double tap switches it; so is the word button, and no other key | Open |
| Copy and Paste on a Mac, on Windows and on Linux | The selected text is copied and appears at the cursor | Open |
| Text selected with Shift on, then Copy, then Paste | Shift goes off with Copy; Paste is an ordinary paste, not “Paste and Match Style” | Open |
| Paste held for a few seconds | The text is pasted once | Open |
| Text selected with Shift on, then Del, then Paste, on a Mac, on Windows and on Linux | Shift goes off with Del; the selected text is deleted and Paste gives what was copied before | Open |
| Del, an arrow and “⌫” held for a few seconds, then lifted | They repeat after about a third of a second and stop at once | Open |
| Del on the arrows, upright and with the phone on its side | It is above Shift, or beside Paste; the up arrow is as tall as Del and Shift together | Open |
| Dictation, then Copy, then a swipe left on the field | The dictation is deleted | Open |
| Dictation, then Paste, then a swipe left on the field | Nothing is deleted; the field says that the cursor has moved | Open |
| Copy, Paste and Del in Bulgarian, English and French, on a 360 dp wide phone and in landscape | The labels are whole and the buttons are easy to hit | Open |
| Switching panels while a finger is still on the touchpad | The cursor does not move and there is no click; a new touch works at once | Open |
| Switching panels while a finger is still on a key | The key is released and does not repeat | Open |
| The БГ, EN and FR buttons with touchpad, arrows and numbers | Dictation works the same with all three | Open |
| БГ held, then a second finger or palm on the button | Recording stops when the first finger is lifted, and does not stop earlier | Open |
| Vibration on keys and modifiers | One short tick on press, nothing on release | Open |
| The label of the word button with a Mac and with Windows connected | ⌥ for Mac, Ctrl for Windows | Open |
| The two panels with the phone in portrait | All keys are visible and easy to hit | Open |
| The two panels with the phone in landscape | All keys are visible; the chosen panel stays after rotation | Open |
| Swiping inwards from the side edges over the panels | The phone does not go back; the key under the finger is pressed | Open |

## Panel with letters

Open checks: the keyboard on the phone connected to a Mac, to Windows and to Linux.

| Check | Expected | Result |
|---|---|---|
| “ABC” with the phone upright, with rotation on and with rotation off | The screen turns sideways and the keyboard is shown; for a moment there may be a note to turn the phone. The connection stays. | Open |
| The phone turned to the other side with the letters shown | The screen follows it, the letters stay, nothing stays pressed | Open |
| The lit “ABC” again, “←→” or “123”, with rotation off and the phone upright | The screen is upright again with the panel chosen | Open |
| Settings from the letters and back | The settings turn as the phone says; after them the letters are shown again | Open |
| The phone's home screen from the letters and back | The touchpad is shown, turned as the phone says | Open |
| Settings from the letters, then the phone's home screen, then the app and back from the settings | The touchpad is shown | Open |
| A Windows or Linux computer that is disconnected while the letters or the arrows are shown | The labels stay “Alt”, “Win” or “Super”, “Ctrl” | Open |
| Letters in a split screen that is taller than wide | The note to turn the phone is shown instead of the keys | Open |
| All keys, with an English layout on the computer | The characters on the keys appear; Esc, Tab, Caps Lock, Enter, ⌫, Del and the arrows work | Open |
| The letters with a Bulgarian and a French layout on the computer | The letters of that layout appear | Open |
| A letter, ⌫ and an arrow held | They repeat until the finger is lifted | Open |
| Fast typing with two thumbs, the next key before the previous is lifted | No letter is lost, doubled or out of order | Open |
| Shift tapped, then two letters | Only the first is a capital; the light goes off with it | Open |
| Shift held under one finger, several letters with another | All are capitals; after lifting Shift the next is small | Open |
| Shift tapped twice | It lights up, then goes off; the next letter is small | Open |
| ⌘ held, Tab three times on a Mac; Alt held on Windows and Linux | The window list stays open and moves on; lifting the finger chooses | Open |
| ⌘+C, ⌘+V, ⌘+Z on a Mac, Ctrl with the same on the others | The commands work | Open |
| Alt or Win tapped twice on Windows | No menu opens | Open |
| Ctrl, then Esc on Windows | The Start menu opens | Open |
| Shift tapped or a key held, then “БГ” held and nothing said | The light goes off and the key is released when the recording starts | Open |
| Shift tapped, then “БГ”, “EN” or “FR” | Shift goes off and the dictated text is not changed by it | Open |
| Dictation, then a letter, then a swipe left on the field | Nothing is deleted; the field says that the cursor has moved | Open |
| A word typed, dictation; a word and a space typed, dictation | There is one space before the dictated text in both | Open |
| Shift lit, then another panel, home screen, settings or a lost connection | It is off and not pressed on the computer | Open |
| A key held while the notifications are pulled down | The key is released; a modifier under a finger goes off | Open |
| Letters and modifiers with no computer connected | No button stays lit after the finger is lifted and nothing vibrates | Open |
| The labels with a Mac, Windows and Linux connected | ⌥ and ⌘; Alt and Win; Alt and Super | Open |
| The keyboard with TalkBack | Signs are read with words; ⌥ and ⌘ as “Option” and “Command”; only the modifiers are read as checked or not | Open |
| The keyboard on a 360 dp wide phone turned sideways, and with the largest font | Every key can be hit and its label can be recognised | Open |
| The strip upright on a 360 dp wide phone, also with the largest font | “←→”, “123” and “ABC” are whole and easy to hit; the longest messages in the field can be read | Open |
| Touchpad, arrows and numbers, upright and sideways | They look and work as before the letters were added | Open |

## Settings: touch, scrolling, dictation and visible buttons (task 13a)

Open checks: nothing from this task has been run on a phone. Every setting is checked right after “back”, without closing the app.

| Check | Expected | Result |
|---|---|---|
| `SettingsTest` (`settingsSurviveRestart()`, `openingSettingsKeepsTheLink()`, `hiddenButtonsTakeNoSpace()`) | They pass and the settings on the phone stay as before. | Open |
| Cursor speed and “Reset to 1.0×” | The new speed applies from the next touch. | Open |
| “Cursor acceleration” | A higher value speeds up fast movements; slow precise movement stays the same. | Open |
| “Hold to drag”, off | Holding and moving does not drag; holding and releasing is still a right click. | Open |
| “Tap, then drag”, on and off | On: a tap, a second touch at once and movement drags, and in text selects whole words. The click is immediate in both cases. | Open |
| “Visible left and right buttons” | They appear at the bottom of the touchpad; when off they take no space; they are absent with arrows and numbers. | Open |
| “Three fingers sideways”, both choices | Switching desktops or back and forward, according to the choice. | Open |
| “Vibrate on key press” | Off: the panel keys do not vibrate. | Open |
| “Scrolling speed” | The new speed applies from the next scroll. | Open |
| “Inertia” | Off: scrolling stops when the fingers are lifted. | Open |
| “Smooth scrolling” on the “Scrolling” screen | Seen only while a Mac is connected; the same setting as on the screen of that computer. Nothing jumps while the speed is dragged. | Open |
| “Reverse direction” | The content moves against the fingers. | Open |
| “Spoken punctuation in Bulgarian” | Off: “запетая” (comma) is typed as a word. | Open |
| “New line”: Shift+Enter and Enter | The chosen one is sent. | Open |
| Opening each settings screen with a computer connected | The connection stays; the computer is not paired or connected again. | Open |
| Closing the app completely and opening it again | All settings are kept. | Open |
| Pressing the left and the right button | Left and right click; a held button stays pressed until lifted. | Open |
| Left button held and another finger on the touchpad | It drags; a tap on the touchpad does not release the held button. | Open |
| Button held, then screen turned off, notifications pulled down or connection lost | Nothing stays pressed on the computer; the next press works. | Open |
| The buttons and settings screens with a screen reader | Every button can be pressed; for a setting, the name, state and note are read out. | Open |
| Settings with a large font on a narrow screen (360 dp) | Everything is readable and scrolls, nothing is cut off. | Open |
| Settings and buttons with the phone in landscape | Everything is reachable; the buttons do not get in the way of the touchpad. | Open |

## Settings: computers, computer, test text and bottom bar (task 13b)

| Check | Expected | Result |
|---|---|---|
| Mac, every ready-made combination for switching language (Cmd+Space, Option+Shift, Ctrl+Shift, Ctrl+Space, Caps Lock, by hand) | The dictation comes out in Bulgarian and the language returns | Open |
| Own switching combination | The computer switches language with it; an empty combination is not saved | Open |
| Straight to Bulgarian, with going back and without | The combination for Bulgarian is sent before the text, the one for going back after it | Open |
| Test text on a connected computer | Three numbered lines with “ѝ” appear; the choice saves the layout | Open |
| A Mac that registered the phone as a European keyboard, with “European keyboard” (on by default) | “ч” and “Ч” come out instead of “§” and “±” | Open |
| Test text with Caps Lock on at the computer | The capital letters are where they should be | Open |
| Test text during a dictation and a double press | Refuses with an explanation; the second press does nothing | Open |
| Swiping on the field after the test text | The test text is not deleted like a dictation | Open |
| Choosing between two computers, including an unreachable second one | Connects to the chosen one; on failure the first can be chosen again | Open |
| Forgetting the connected computer and another one | It disappears from the list; the connection stays; the question comes at the next connection | Open |
| Own keys for the gestures and resetting to default | The gesture sends its own keys, then the standard ones again | Open |
| Changing the word button | The label by the arrows changes at once | Open |
| Holding the field, also with a screen reader | The settings open; the swipes work | Open |
| The bottom bar on connecting and disconnecting | Disappears with a connected computer and takes no space; then comes back | Open |
| Bluetooth permission refused permanently | “New computer” explains and opens the app's page | Open |
| Large font | All rows can be read and pressed | Open |
| Landscape screen | Everything is reachable by scrolling; the dialogs fit | Open |
| New computer paired from “Computers” | The screen there asks about its system (“Say what the computer is”); after the answer the computer is in the list | Open |
| Returning to the main screen after that answer | The question is not shown again | Open |
| Connected computer without settings (the question was dismissed or the computer was forgotten), “Test text” screen | The question is offered instead of the test; after the answer the test is available and choosing a layout keeps the system | Open |

## Connection and main screen after the last review

Open checks: none of them has been tried on a phone.

| Check | Expected | Result |
|---|---|---|
| The computer sleeps or turns Bluetooth off, then comes back, with the app on the screen | The connection is restored by itself, within 30 s after the computer is ready; nothing is pressed. | Open |
| Mac right after a restored connection | Accepts it (without “Incoming connection refused”) and the cursor moves. | Open |
| “New computer” while the last computer is unreachable | While the phone is visible, the app does not look for another and pairing succeeds; if declined, the attempts continue. | Open |
| Bluetooth on the phone turned off and on | The connection is restored by itself. | Open |
| A paired computer without settings in “Computers” | There is a “Connect” row with its name; headphones and other devices are not there. Pressing it connects, then the question about the computer appears. | Open |
| “Computers” with the “Nearby devices” permission refused | There are no rows for paired computers without settings; the screen works. | Open |
| Shift lit on the arrows, then settings and back | The modifier is off and not pressed on the computer. | Open |
| Shift lit on the arrows, notifications pulled down and up | The light and what is pressed on the computer match. | Open |
| Arrows or numbers, then the phone's home screen and back | The touchpad is shown. | Open |
| Arrows or numbers, then settings and back, and rotation | The panel stays the same. | Open |

## Version 0.2: three languages, landscape, smoothness

| Check | Expected | Result |
|---|---|---|
| Continuous cursor movement, several minutes | The cursor does not start lagging behind the finger. | Open |
| “БГ”, “EN” and “FR” with language switching set up on a Mac | The text is in the language of the button, then the computer is in the previous language. | Open |
| “FR” with accents on a Mac | “é”, “è”, “ç” come out right, also with Caps Lock on (there they are without the accent). | Open |
| Tapping the field | One “Enter” on the computer. | Open |
| Tap, touch again at once and slide in text | Whole words are selected. | Open |
| Hold until the vibration and slide in text | Selects to the letter. | Open |
| Rotating the phone while connected | The bar moves to the left, the connection and the panel stay, nothing stays pressed. | Open |
| Phone in landscape, camera on the left and on the right | The buttons are whole and easy to hit. | Open |
| Changing the language in the settings | All screens are in the new language at once and after reopening. | Open |
| First opening on a phone set to Bulgarian | The app is in English. | Open |

## The look of the trackpad

The look has been used on the Pixel 10 Pro XL, but these checks have not been done one by one. The background and the voice are chosen in “Look”. Delay is in [latency.md](latency.md).

| Check | Expected | Result |
|---|---|---|
| “Hexagons”, upright and sideways | One connected grid inside the plate; under the finger a wave that follows it and settles after lifting. | Open |
| A finger moving over the grid, slowly and fast | The cells behind it stay changed in shape, not in colour, and settle slowly; the cursor on the computer is as quick as without the look. | Open |
| “Triangles”, upright and sideways | The same with triangles. | Open |
| A grid, untouched, then touched, then left alone, indoors and in bright light | Not seen at rest; a touch shows it smoothly only around the finger, and its ends only when the finger is near them; the trail and the place of the last finger fade slowly. | Open |
| “Show the voice while talking”, with a grid and with “Plain” | While a talk button is held, the equaliser is in the middle and the grid dims; after release it goes. Quiet speech stays low, loud speech stands out. | Open |
| The outer ring inside the equaliser, over several seconds of a recording | An arc fills clockwise during one second, while the ring turns slowly; during the next its start follows until it is empty; no jump between them. | Open |
| The inner ring: loud speech, a pause of a few seconds, then loud speech again | One line for each second, clockwise, while the ring turns slowly: long and bright for speech, short for the pause, short and quiet for the seconds to come. | Open |
| Both rings in a recording of 60 seconds, then in one begun right after another | The inner ring is full when the recording stops by itself. The new recording starts with both rings empty. | Open |
| Both rings while recording: silence, a word, a pause, another word, then a suddenly louder sound without a pause | They turn slowly in opposite directions. The first word, the one after the pause and the louder sound each make both slow down and turn back, without a jump. The bars around them do not turn. | Open |
| Both rings when the talk button is let go | They slow down while they fade, without a jump. | Open |
| Both rings in ordinary speech | The direction does not change so often that it disturbs. If it does, the values to tune are `wordJump` and `turnPause` in `SkinConfig`. | Open |
| Turning the phone with a finger on the trackpad | The background is drawn in the new direction; no wave is left over and nothing stays pressed. | Open |
| Turning the phone while recording | The recording ends, what was said is typed and the equaliser is gone; the next press shows it again. | Open |
| Screen locked and unlocked | The background comes back and moves under the finger. | Open |
| To the arrows or the numbers and back | The panels look as before; back on the trackpad the background moves again. | Open |
| Battery saver on, then off, while the trackpad is shown; repeat several times | The plain background at once, then the chosen one again every time: at once from Android 13, within about a second before it. | Open |
| Animations switched off in the system, then back to the app; then on again | The plain background; after switching animations on and returning, the chosen one. | Open |
| Android 13 or later: the same while the app stays shown, for example in split screen with the system settings | The background changes at once, without leaving the app. | Open |
| Leaving the app while the background moves, and returning | No freeze or crash; the background works on return. | Open |
| A first start, with nothing chosen in “Look” | Hexagons, and the voice shown while talking. A choice made before an update stays. | Open |
| Both settings off | The trackpad looks as before. | Open |
| Battery over the same length of use, with the skin off and on (Pixel 10 Pro XL; Moto G100 when at hand) | The difference is written down. | Open |

## LoudLens

LoudLens has been opened from the trackpad on the Pixel 10 Pro XL and left with its arrow. The checks below are open.

| Check | Expected | Result |
|---|---|---|
| A printed recipe in Bulgarian, English and French, upright and sideways | The lines are read in order, with the amounts and units right. | Open |
| Enlarging the photo with two fingers | It grows under the fingers and stays sharp enough to read. | Open |
| Stop while it is reading | The voice stops within about 3 seconds. | Open |
| Sending the page to a computer: letters, numbers and fractions | The computer gets the same text, with nothing repeated or lost. | Open |
| Moving the cursor right after returning to the trackpad | It moves at once; the connection stayed. | Open |
| Dictation after a page has been read, and the other way round | Both work without the app closing. | Open |
| Torch, largest font, TalkBack | The torch lights the page; every button is whole and has a name. | Open |
| A call or pulled-out headphones while reading | Nothing is read aloud over the call. | Open |
