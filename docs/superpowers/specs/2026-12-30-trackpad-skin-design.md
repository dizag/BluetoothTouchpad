# Trackpad skin: design

Status: approved by the owner on 2026-12-30.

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

**The wave.** Under the finger the cells keep their size. The ring of cells around it grows and
lights up, the next ring shrinks, and beyond that the grid is still. It follows the finger and
settles when the finger is lifted. Nothing folds or tears, because only the shared corners move:

- a corner at distance `r` from the finger is pushed straight away from it by
  `1.1 * strength * width * exp(-((r - radius) / width)^2)`, with `width = 0.36 * radius`;
- starting values, taken from the mockup: strength 0.35 (the owner's choice), radius 80 dp, side of a hexagon 14 dp;
- with several fingers there is one wave, in the middle between them.

**The voice.** While the microphone records, the middle of the trackpad shows a round equaliser:
72 lines pointing outwards. Loudness changes a line in three ways at once: its length (2 to 80 dp),
its thickness (1.3 to 2.8 dp) and its colour, from quiet through middle to loud; the strongest
lines also get a faint glow. The scale is a curve (power 1.5), so quiet speech stays low and loud
speech stands out. Lines rise fast and fall more slowly. Inside it are five thin circles, some of
them broken into arcs and turning slowly at different speeds. The grid dims meanwhile.

## Settings

A screen "Look" in the settings, in English, Bulgarian and French:

- Background: plain (as now, the default), hexagons, triangles.
- Show the voice while talking: on or off; off by default.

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

- Unit tests: neighbouring cells share lines; the cells under the finger keep their size; the wave
  never folds the grid; silence gives flat bands; the newest value wins; a skin that throws or
  hangs does not stop touches or recording.
- On the phone: delay from touch to send with the skin off and on, on the Pixel and on the
  Moto G100. If the skin makes it measurably worse, it is not released.
- Battery: compared over the same length of use with the skin off and on.

## Left to the builder

How fast the wave settles, and the split of the sound into bands.
