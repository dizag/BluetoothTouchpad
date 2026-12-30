# Responsiveness

Goal: p95 under 10 ms from the touch to handing the report to Bluetooth. Two things are measured: the time inside the phone and the end-to-end time.

## Inside the phone (`LatencyLog`, debug version only)

1. Install the debug version: `./gradlew :app:installDebug`.
2. Connect the phone to the computer over Bluetooth and open “LoudTouch”.
3. On the computer with the cable, run: `$ANDROID_HOME/platform-tools/adb logcat -s TrackpadLatency`
4. Move your finger on the touchpad without a break for 60 seconds. A pause over 1 s starts the count over.
5. After the minute, one line of this form appears:
   `60 s of movement: p50 … ms, p95 … ms, worst … ms, … samples`

What the numbers mean:

- `p50`: half of the movements took at most this long.
- `p95`: 95 out of 100 movements took at most this long. This is what is compared with the goal.
- `worst`: the slowest movement.
- `samples`: how many reports with cursor movement were measured.

The time is counted from the `MotionEvent.eventTime` of the oldest frame whose movement is in the report, until `sendReport` returns. The precision is 1 ms. Values of 200 ms and up are counted as 200 in p50 and p95; `worst` shows the real one. The wait until the finger leaves the 3 dp when it starts moving is not included: the first report is counted from the frame in which the finger left those 3 dp.

| Phone and computer | p50, ms | p95, ms | Worst, ms | Count | Date |
|---|---|---|---|---|---|
| Pixel 10 Pro XL → Mac | | | | | |
| Moto G100 → | | | | | |

### With the skin

**Not measured yet.** The measurement above is made twice on the same phone, 60 s each: with “Look” off (“Plain”, voice
off), then with “Hexagons”. The voice stays on in the second one but nobody talks during it, so it is the grid that is
measured.

Release rule: p95 with the skin is under 10 ms and not measurably worse than with it off.

| Phone and computer | Skin off: p50 / p95 / worst, ms | Hexagons: p50 / p95 / worst, ms | Date |
|---|---|---|---|
| Pixel 10 Pro XL → Mac | not measured | not measured | |
| Moto G100 → | not measured | not measured | |

## End to end (slow motion)

1. Film at 240 frames per second so that both the finger and the cursor are in the frame.
2. Make 10 starts from rest. For each, count the frames from the first movement of the finger to the first movement of the cursor. One frame is 4.17 ms.
3. Write down the average and the worst.
4. Repeat the same with the Mac's trackpad.

| Device | Average, ms | Worst, ms | Date |
|---|---|---|---|
| Pixel 10 Pro XL → Mac | | | |
| Moto G100 → | | | |
| The Mac's trackpad | | | |

## The owner's decision

| Date | Is the responsiveness good enough? | Notes |
|---|---|---|
| | | |

## Speech recognition

The time from releasing the button to the recognised text for 5 s of speech, when the model is already loaded. Measured with a dictation in the app.

| Phone | 5 s of speech, ms | Date |
|---|---|---|
| Pixel 10 Pro XL | | |
| Moto G100 | | |
