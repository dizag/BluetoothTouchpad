# Magnifier that reads aloud and types: design

Status: approved by the owner on 2026-12-30, together with the plan.

## Intent

Small print (leaflets, packages, letters) should be read by the phone, not by tired eyes. The owner points
the phone at a text; the app finds it, shows it large and reads it aloud without being asked. The same text
can be sent to the computer as if typed on a keyboard, so the phone is also a scanner for text.

## Goals

- Bulgarian, English and French print is recognised on the phone, with no network.
- Reading aloud starts by itself after recognition.
- Zoom and light are handled for the user: 2x on opening, the torch comes on in the dark.
- The recognised text goes to the connected computer when the user asks for it.
- A missing English or French voice is said plainly, with a button that leads to where it is downloaded.

## Non-goals

Handwriting, translation, saving photos or texts, explaining medicines or doses, barcodes, choosing among many
voices, Cyrillic languages other than Bulgarian.

## What would make it a failure

- It reads a dose wrongly and sounds certain. So the photo always stays next to the text, digits are never
  "corrected", and the screen says that a dose must be checked against the package.
- A page starts typing into the computer without being asked.
- The trackpad gets slower or its look changes because of the magnifier.
- The app gains the internet permission.

## What is seen

A new button on the strip opens the magnifier, a screen of its own. It works without a computer.

1. **Aiming.** The camera fills the screen. Pinch zooms, a tap focuses. Three large buttons: torch, capture,
   read again. When the picture is sharp and still, it is captured by itself; the button does it at once.
2. **Reading.** The frozen photo above, the text in large letters below. The voice starts by itself.
   Read again becomes Stop while it speaks.
3. **After.** `Send to computer`, a language choice (Auto, BG, EN, FR), and `New photo`.

Landscape puts the photo at the left and the text at the right. All strings are in English, Bulgarian and French.

**Hint for a missing voice.** The text is still shown and can still be sent. In place of the sound:
"There is no offline English voice on this phone." with the button `Get the voice`. It opens the voice
download of the phone's speech engine, or its speech settings if there is no such screen. With no speech engine at
all the line says so and there is no button. Coming back checks again, and the hint goes by itself.

**Sending.** `Send to computer` types the text shown. While it types, the button is `Cancel` and progress is shown,
because one key takes about 12 ms and a full page takes tens of seconds. With no computer the button is disabled and
a line says why. Characters with no key are listed at the end, as dictation does.

## Constraints

- No `INTERNET` and no `ACCESS_NETWORK_STATE` in the merged manifest. A library may bring the second; it is removed.
- The camera permission is asked on the first opening of the magnifier, not at the start of the app.
- Photos and texts live in memory only. They are not logged and not written to files.
- English and French text is handed to the speech engine of the phone, which is another application. Only voices
  marked as working offline and already installed are used. The README says this.
- Android 10 and later, `arm64-v8a`. SOLID and DRY: the magnifier does not know the trackpad, the strip only opens it.
- The APK grows by about 50 MB from 243 MB, and by 15 to 20 MB more if a second ONNX Runtime is needed (estimates).
- Every download (library or model) needs the owner's yes, with name, source and size.

## Approaches

**Recognition**

| Way | For | Against |
|---|---|---|
| **PaddleOCR PP-OCRv5, two ONNX files, 12.7 MB (chosen)** | measured on real photos; one model for Bulgarian and Latin letters; offline | line finding and straightening is our code |
| ML Kit | ready library | no Cyrillic |
| Tesseract | old and known | the owner's bad experience; rejected |

Measured on 43 photos of book pages: 92 % of the words right (median) with straightening, hyphen joining and a word
list. The references have some errors of their own. Real packages, English, French and speed on a phone are not
measured. The aim is 98 % on flat, sharp print.

**Voice**

| Way | For | Against |
|---|---|---|
| **Bulgarian: the owner's bgmtts2, in the app; English and French: voices of the phone (chosen)** | the good Bulgarian voice is always there; no added size for the other two | English and French depend on what is on the phone, hence the hint |
| Voices of the phone for all | smallest | Bulgarian voice differs by phone or is missing |
| Own models for all | same everywhere | more size, licences and work |

**Typing**

| Way | For | Against |
|---|---|---|
| **A page sender beside dictation, over the same `Typist` (chosen)** | one way to the computer, layouts and language switching reused; dictation untouched | text is cut into pieces to allow cancelling |
| Through dictation | nothing new | dictation lower-cases words and turns the word "точка" into a sign, so a page would be damaged |

## How it behaves

**Recognition.** The photo is reduced to a long side of 1600 px, lines are found, each is straightened along its own curve
and recognised. Four rotations are tried if the first is weak. Lines under 0.5 confidence are dropped.

**Cleaning.** Lines are joined into paragraphs and words split by a hyphen are joined. In Cyrillic words, "ь" not before "о" and "ы"
become "ъ". A word is corrected from a word list only if it is unknown, exactly one listed word is one typical
confusion away, and it is written in small letters only. Words with digits, capitals or Latin letters are never changed: those are
doses and names of medicines.

**Language.** Bulgarian if most letters are Cyrillic, otherwise French or English by common words and accents. English when unsure.
The choice on the screen wins until the next photo. The whole text is read by one voice.

**Automatic capture.** After the picture has been sharp and still for 0.6 s. Once per aiming.

**Automatic torch.** On after 0.5 s of darkness, judged by the brightness of the picture together with exposure time and
sensitivity. It stays on until the text is read, so it does not blink. Turned off by hand, it stays off until the
magnifier is opened again. With the torch on, a second frame without it is taken, and the more confident reading wins: shiny
packages reflect the light.

**Typing.** The text is split where Cyrillic and Latin letters change, then into pieces of at most 120 characters at spaces. Each
piece is typed in its language after the previous one is done. Cancel stops after the current piece. A lost link stops
everything, and nothing is typed later or on another computer. New lines are the ones chosen in the settings. A page cannot be taken back with
the undo of dictation; dictation afterwards starts as after any other typed text.

**Leaving the screen** stops the voice, the camera and the torch. Typing goes on while the app is seen, and stops with the link when it is hidden, as now.

## Calls made here, to be corrected by the owner

Bulgarian speaks with bgmtts2, although "built-in voices" could have meant all three. The voice is `woman`. Sending is always by a
button. The language is chosen for the whole text when reading, but by runs when typing.

## Left to the builder

Names inside the modules, exact look of the buttons within the existing styles, thresholds of sharpness and darkness (tuned on the phone).
