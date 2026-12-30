# LoudLens inside the trackpad application

Approved by the owner on 2026-12-30.

## Intent

One application instead of two. The owner reads a printed page (cooking recipes above all) with the
phone, hears it, and can send the same text to the computer as if it were typed.

## What the person sees

- A button named **LoudLens** (the same in English, Bulgarian and French) beside the buttons of the
  arrows, the numbers and the letters, in both orientations. It is not a panel: it opens the magnifier
  full screen. Back returns to the trackpad. The link to the computer is not broken by either.
- The magnifier is as designed in `2026-12-30-magnifier-design.md`, in the language chosen in the
  settings of the application. The camera permission is asked for only when LoudLens is opened.
- Under the read text there is a button **Send** („Изпрати“, « Envoyer »). It types the whole visible
  text, with its line breaks, where the cursor of the computer is.
- While it types, the button is **Stop** („Спри“, « Arrêter »). A stop takes effect within about three
  seconds, and leaves the computer in its usual language. By calculation 1000 characters take about
  half a minute; it is not measured.
- With no computer connected, or while the page is still being recognised, the button is disabled and
  says why.
- After "New photo" a text on its way goes on, and **Stop** is over the picture of the camera.
- What has no key is not lost in silence: fractions and typographic marks are written with plain ones
  („½“ as „1/2“, „1½“ as „1 1/2“, „–“ as „-“); any other character without a key is skipped, and the
  skipped ones are shown when the typing ends.
- No lost mark joins two amounts. On a layout without them a bracket becomes a comma („1 (200 г) масло“
  as „1, 200 г, масло“), a star between amounts the letter „х“, „[...]“ becomes „...“, and any other
  skipped mark between two numbers leaves a comma.
- Leaving the application, or closing LoudLens, stops the typing. Turning the phone does not.

## How the text is typed

It goes through the same typist as dictation. The text is cut into pieces: each is in one alphabet, so
that the language of the computer is switched as for dictation, and is at most 100 characters, cut at a
space or a line break. The next piece is given only when the last one is typed; a stop gives no more. A
computer whose owner switches the language by hand gets the text in the language it is in, as dictation
does. A lost link ends the sending; nothing is resumed by itself.

When it ends, dictation is told that something else was typed: its next text goes on after it, and its
undo does not take the page back. The text is never logged or stored.

## Approaches

1. **One application, the magnifier a module of its own (chosen).** The magnifier knows only a port,
   "send this text"; the trackpad knows only that a screen can be opened. Each can be tested alone, and
   the separate application could be made again. Costs a host interface and prefixed resource names.
2. **Two applications that talk to each other.** Nothing to join, but the text would cross between
   applications, two must be installed, and the link stops when the trackpad is not in front.
3. **Everything in one module.** The least wiring, and the camera, the reading and the Bluetooth would
   soon know each other.

For the stop, cutting a batch inside the output was considered. It stops at once, but adds a second way
to end a batch in the most delicate class of the application. Pieces need nothing new there.

## Limits

- No `INTERNET` and no `ACCESS_NETWORK_STATE` in the joined manifest.
- About 340 MB to install.
- Not known until tried on the phone: whether dictation and reading fit in memory together, and whether
  the two native libraries live in one process. Checked first, before the button is polished.
- The separate magnifier application stays on the phone until the owner says otherwise.
- Not included: choosing a part of the text, sending while it is read aloud line by line, the phone's
  own keyboard.
