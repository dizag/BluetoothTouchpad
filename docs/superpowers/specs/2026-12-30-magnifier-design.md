# Magnifier that reads aloud: design

Status: the first form was approved by the owner on 2026-12-30. After the trial on the phone the owner decided, on the
same day: two recognition models, and **a separate application for now**. This is the design after those decisions.

Since then the magnifier has become LoudLens, a part of the trackpad application: see
[the joined application](2026-12-30-joined-app-design.md). What is said here about a separate application, and about
sending text later, is history.

## Intent

Cooking recipes, with their amounts and kitchen units, should be read by the phone, not by tired eyes. The owner points
the phone at a text; the app finds it, shows it large and reads it aloud without being asked.

## Goals

- Bulgarian, English and French print is recognised on the phone, with no network.
- Reading aloud starts by itself after recognition, before the whole page is ready.
- Zoom and light are handled for the user: 2x on opening, the torch comes on in the dark.
- A missing English or French voice is said plainly, with a button that leads to where it is downloaded.

## Put off until the two applications are joined

Sending the text to the computer as if typed. It needs the Bluetooth keyboard of the trackpad. The parts of the magnifier
are kept free of anything that would make joining hard, and nothing is prepared for it in advance.

## Non-goals

Handwriting, translation, saving photos or texts, explaining what is read, barcodes, choosing among many
voices, Cyrillic languages other than Bulgarian.

## What would make it a failure

- It reads an amount or a unit wrongly and sounds certain. So the photo always stays next to the text, and digits are
  never "corrected".
- The trackpad changes in any way because of the magnifier.
- The app gains the internet permission.

## What is seen

An application of its own: "Magnifier", "Лупа", "Loupe".

1. **Aiming.** The camera fills the screen. Pinch zooms, a tap focuses. Three large buttons: torch, capture,
   read again. When the picture is sharp and still, it is captured by itself; the button does it at once.
2. **Reading.** The frozen photo above, the text in large letters below. The voice starts by itself, and the rest of a long
   page appears while it speaks. Read again becomes Stop while it speaks.
   Two fingers enlarge the photo inside its own place up to 8 times, one finger moves it, and a double tap enlarges it
   3 times or shows it whole again.
3. **After.** A language choice (Auto, BG, EN, FR) and `New photo`.

Landscape puts the photo at the left and the text at the right. All strings are in English, Bulgarian and French.

**Hint for a missing voice.** The text is still shown. In place of the sound:
"There is no offline English voice on this phone." with the button `Get the voice`. It opens the voice
download of the phone's speech engine, or its speech settings if there is no such screen. With no speech engine at
all the line says so and there is no button. Coming back checks again, and the hint goes by itself.

## Constraints

- No `INTERNET` and no `ACCESS_NETWORK_STATE` in the merged manifest. A library may bring the second; it is removed.
- The camera permission is asked on the first opening.
- Photos and texts live in memory only. They are not logged and not written to files.
- English and French text is handed to the speech engine of the phone, which is another application. Only voices
  marked as working offline and already installed are used. The README says this.
- Android 10 and later, `arm64-v8a`. SOLID and DRY.
- The APK is expected to be about 80 MB (estimate, to be measured).
- Every download (library or model) needs the owner's yes, with name, source and size.

## What the trial showed

Pixel 10 Pro XL, made test pages, 38 lines:

| | Result |
|---|---|
| Finding the lines | 365 ms, 493 ms on a warm phone |
| Recognising the page | 2.4 s one line at a time with 4 threads; 1.9 s with six lines at once, one thread each (warm phone) |
| First sentence of Bulgarian speech | 0.6–1.0 s to make |
| Words right with `eslav` | EN 100 %, BG 95.6 %, FR 91.9 % |
| Words right with `latin` (measured on a computer) | EN 100 %, FR 100 %, BG 5.3 % |
| Peak of memory | about 1.3 GB, with the dictation models loaded too |

A whole page misses the aim of voice within 3 s, so the page is read in parts. Real packages, real camera photos, the Moto
G100 and the sound of the voice are not checked yet. The aim is 98 % of words on flat, sharp print.

## Approaches

**Where it lives**

| Way | For | Against |
|---|---|---|
| **Two new modules in this repository, a separate application (chosen by the owner)** | the trackpad cannot be harmed; can be joined later | two or three tiny interfaces exist twice until then |
| Inside the trackpad | one application | 80 MB more in it, and risk while the magnifier is young |

**Recognition**

| Way | For | Against |
|---|---|---|
| **PP-OCRv5: detection, `eslav` and `latin`, three ONNX files, 20.8 MB (chosen by the owner)** | the best result in each language; offline | the right model has to be chosen; line finding and straightening is our code |
| `eslav` alone | 8 MB less | French loses accents, no "œ" |
| ML Kit | ready library | no Cyrillic |
| Tesseract | old and known | the owner's bad experience; rejected |

**Voice**

| Way | For | Against |
|---|---|---|
| **Bulgarian: the owner's bgmtts2, in the app; English and French: voices of the phone (chosen)** | the good Bulgarian voice is always there; no added size for the other two | English and French depend on what is on the phone, hence the hint |
| Voices of the phone for all | smallest | Bulgarian voice differs by phone or is missing |
| Own models for all | same everywhere | more size, licences and work |

## How it behaves

**Recognition.** The photo has a long side of at most 3200 px. Lines are found on a copy of at most 1600 px; each is straightened along its
own curve from the larger one and recognised. The three longest lines are read first with `eslav`. They decide two things:
if they are weak (mean confidence under 0.8) the other three rotations are tried, and if at least half of the letters are Cyrillic the page
stays with `eslav`, otherwise it is read with `latin`. Lines under 0.5 confidence are left out;
unless such a line is only noise, "[...]" stands in its place, the screen tells how many there are and the voice says it once.

**Order.** Columns are read one after the other: a white channel through all lines of a block divides it left and right, a white band
divides it above and below. Within a block lines go top to bottom, then left to right.

**In parts.** The first three lines are given as soon as they are ready, then groups of six. A sentence is spoken when it is complete, the rest at the
end of the page. What has been spoken is never changed by later lines.

**Cleaning.** Lines are joined into paragraphs, but not where two amounts would become one, and words split by a hyphen are joined. In Cyrillic words, "ь" not before "о" and "ы"
become "ъ". A word is corrected from a word list only if it is unknown, exactly one listed word is one typical
confusion away, and it is written in small letters only. Words with digits, capitals or Latin letters are never changed: those are
amounts and names. The application has no word list now, so only letters that no word can have are put right.

**Language.** Bulgarian if most letters are Cyrillic, otherwise French or English by common words and accents. English when unsure.
It is decided from the first part that has letters. The choice on the screen wins until the next photo. The whole text is read by one voice.

**Automatic capture.** After the picture has been sharp and still for 0.6 s. Once per aiming.

**Automatic torch.** On after 0.5 s of darkness, judged by the brightness of the picture together with exposure time and
sensitivity. It stays on until the text is read, so it does not blink. Turned off by hand, it stays off until the
magnifier is opened again. With the torch on, a second frame without it is taken, and the more confident reading wins: shiny
packages reflect the light.

**Leaving the screen** stops the voice, the camera and the torch.

## Known limits

A page that mixes Bulgarian and French is read with one model, so one of the two suffers.

## Calls made here, to be corrected by the owner

The voice is `woman`. The language is chosen for the whole text. The order of columns. Six lines at once.

## Left to the builder

Names inside the modules, exact look of the buttons, thresholds of sharpness and darkness (tuned on the phone).
