# Trackpad skin: design

Status: approved by the owner on 2026-12-30. Amended the same day after a second mockup: the rings
show time and the voice so far, the grid is quiet until touched, and the skin is on by default.

## Intent

The trackpad should feel like a futuristic surface: touching it raises a wave in a grid of lines,
and talking shows the voice. The look must never slow down or delay the real work.

## What is seen

Lines only, no filled shapes, on a nearly black surface.

**The colour.** One family of light blue for everything the skin draws, on `#080C12`: quiet
`#1E4260`, middle `#7DD3FC`, loud `#F0FAFF`, grid at rest `#243648`. The strip and the other
panels keep their own colours.

**The grid.** One connected grid: neighbouring cells share a line. Hexagons have a flat side up
and down. Triangles are the other choice.

**The quiet grid.** Untouched, the grid is not seen at all. A touch shows it smoothly (rate 12 a
second) only around the finger: in full up to 90 dp, just past the top of the wave, then less and less
over the next 120 dp, about five hexagons, until it is gone. So its ends are seen only when the finger is
near them. Where the finger has been it disappears as slowly as the trail below, so it looks as if the
finger changed a surface.

**The wave.** Under the finger the cells keep their size. The ring of cells around it grows and
lights up, the next ring shrinks, and beyond that the grid is still. It follows the finger.
The light goes with it, but the cells it has passed take their size back slowly (rate 1.2 a second), so a
moving finger leaves a trail of shape alone, without colour. After the finger is lifted the shape
settles as slowly. Nothing folds or tears, because only the shared corners move:

- a corner at distance `r` from the finger is pushed straight away from it by
  `1.1 * strength * width * exp(-((r - radius) / width)^2)`, with `width = 0.36 * radius`;
- starting values, taken from the mockup: strength 0.35 (the owner's choice), radius 80 dp, side of a hexagon 14 dp;
- every finger has its own wave and light; fingers close together share one outline.

**The voice.** While the microphone records, the middle of the trackpad shows a round equaliser:
72 lines pointing outwards. Loudness changes a line in three ways at once: its length (2 to 80 dp),
its thickness (1.3 to 2.8 dp) and its colour, from quiet through middle to loud; the strongest
lines also get a faint glow. The scale is a curve (power 1.5), so quiet speech stays low and loud
speech stands out. Lines rise fast and fall more slowly. The grid dims meanwhile. Inside the lines
are two rings, and nothing else:

- **Parts of the second**, radius 63 dp: an arc over a thin quiet circle. During one second it fills
  from nothing to 360°; during the next its start follows in the same direction until it is empty;
  and so on. A full cycle is two seconds.
- **The trace of the voice**, 60 lines from radius 24 dp outwards, one for each second of the
  recording. A line is as long (1.5 to 30 dp) and as bright as the loudest moment of its second, so
  the ring shows what was heard, the pauses, and how much is left: a recording stops by itself
  after 60 seconds. Seconds still to come are short quiet lines.

Both start again with each recording and count its real time, not frames.

**The turning.** Both rings turn slowly while recording, in opposite directions: 0.35 radians a
second, the trace at 0.8 of that. When a new word starts after a pause, or the sound suddenly gets
louder, both change direction: they slow down and turn back, without a jump, at most twice a
second. A word is recognised by loudness only, and one steady rise is never two words. Nothing marks
where the rings start. The 72 lines do not turn.

## Settings

A screen "Look" in the settings, in English, Bulgarian and French:

- Background: plain, hexagons (the default), triangles.
- Show the voice while talking: on (the default) or off.

What a user has already chosen stays.

The numbers above live in one configuration class and are not settings.

## Goals

- The path from touch to Bluetooth and the path from microphone to text never wait for the skin.
- With everything off, no thread, no surface and no extra work.
- Drawing stops when nothing moves, so a trackpad at rest costs nothing.

## Not included

Waves that run outwards after a touch, colour themes, animation on the arrows and numbers panels,
and any change to how the cursor moves.

## Approaches

1. **A surface with its own thread (chosen).** The skin draws on a `SurfaceView` under the
   transparent `TrackpadView`, from a low-priority thread. A slow frame delays only the skin.
   It costs one more thread and care when the surface goes away.
2. **Drawing in the view.** Simpler, but it runs on the thread that receives the touches, so a
   heavy frame would delay the cursor. This breaks the owner's main condition.
3. **A shader on the GPU.** The lightest for the processor, but the convenient kind needs
   Android 13 and the app supports Android 10.

The owner asked for the animation to be called when something is sent over Bluetooth. It is
started by the touch itself instead: the link carries only movements, not where the finger is,
and it is the part most sensitive to delay.

For the middle ring a gauge of the present loudness was considered; the owner chose the trace,
because the 72 lines already show the present loudness. A ring of 60 seconds was tried and dropped:
the trace already has one line for each second.

## Parts

| Part | Its only job |
|------|--------------|
| `LatestTouch` | Holds the newest finger position. Writing never waits; reading takes the newest and skips the rest. |
| `LatestSound` | The same for the last 20 ms of sound, in memory only. |
| `TouchInput` decorator | Hands the touch to the computer first, then writes the position. |
| `PcmSource` decorator | Gives the recorder its sound unchanged, then copies it to `LatestSound`. Opening and closing the source turn the voice on and off, so the skin knows nothing of dictation. |
| `Grid` (hexagons, triangles) | Makes corners and shared lines for a size. A new pattern is a new implementation. |
| `Wave` | Moves the corners. Pure arithmetic, tested without Android. |
| `VoiceBands` | Turns sound into 72 band heights. Pure arithmetic. |
| `GridLight` | How clearly each corner is seen, from where the finger is and was. Pure arithmetic. |
| `VoiceTrace` | The loudest moment of each second. Pure arithmetic. |
| `NewWord` | When a new word starts, by the loudness. Pure arithmetic. |
| `VoiceTurn` | How far the rings have turned, and which way they go. Pure arithmetic. |
| `SkinLayer` (grid, voice) | Draws itself on a canvas. Layers do not know each other. |
| `SkinSurface` | The surface and its thread: starts, stops, limits to 60 frames a second. |
| `SkinSettings` | The two choices, stored apart from the pointer settings. |

`core`, the Bluetooth code and the other panels do not refer to the skin. The composition root
connects it. An error inside the skin turns the skin off and is logged; the trackpad goes on.

One wait cannot be avoided: when the surface is taken away (leaving the app, turning the phone),
Android requires drawing on it to have stopped first. That is at most the frame in progress, and
it does not happen while the finger moves on the trackpad.

In battery saver the skin is not drawn and the plain background is shown. The same holds when
animations are switched off in the system.

## Checks

- Unit tests: the grid brightens, fades and comes to rest; the arc fills and empties without a jump;
  a second recording starts with an empty trace; steady speech does not keep changing the direction;
  neighbouring cells share lines; the cells under the finger keep their size; the wave
  never folds the grid; silence gives flat bands; the newest value wins; a skin that throws or
  hangs does not stop touches or recording.
- On the phone: delay from touch to send with the skin off and on, on the Pixel and on the
  Moto G100. If the skin makes it measurably worse, it is not released.
- Battery: compared over the same length of use with the skin off and on.

## Left to the builder

How fast the wave settles, and the split of the sound into bands.
