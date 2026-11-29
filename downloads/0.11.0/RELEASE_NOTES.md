# 0.11.0-prototype — HDMI video tools and full-frame profiles

- Manual A/B display profiles: default A native, B 4:3, each with independent aspect and 75–150% height adjustment. All non-zoom rendering remains contain-fit; no automatic crop, scene-bar detection or REC guessing. Switching profiles returns 1x. Camera-side crop or missing source content cannot be restored. A 4:3 correction is a starting point, not a verified 600D-wide preset.
- Focus magnifier 2x/4x with tap/drag position, visible ZOOM warning, full-frame return and reset on new connection. Magnification does not add detail.
- Optional Zebra at 70/80/90/95/100% of decoded preview luminance. Histogram or luma Waveform in left rail, refreshed at most 5 Hz; preview levels only, not calibrated IRE/RAW or sensor clipping. Analysis includes camera/ML overlays, stays full-frame while zoomed.
- Per-pixel detail sampling replaces sparse 2x3 sampling for Peaking; same bounded 720x480 analysis, adaptive threshold and broad-edge suppression. Existing user size preferences preserved; new-install default 1x1. Optical accuracy and phone performance still require validation.
- Categorized display/tools and connection/debug menus; compact side information, scrollable icon rail, long-press tool settings. No controls overlay the image apart from enabled guides/assist marks and explicit zoom warning.
- HDMI/UVC transport unchanged; still no Canon PTP, camera commands, phone recording/audio, photo workflow, fake REC or invented exposure metadata. versionCode 15, same app ID and prototype signer.

## Origin of ideas

[FeedWatch](https://github.com/daubli/FeedWatch) documents Android UVC peaking, Zebra, Waveform, guides and separate diagnostics. [OpenPocketCine](https://github.com/erik-sutton95/OpenPocketCine) documents monitor tools for DJI. These are feature references, not evidence of 600D compatibility. Added code is an independent implementation of standard image-analysis mathematics; no code/assets/dependencies copied from those apps or Magic Lantern. Existing native runtime terms remain in NATIVE_NOTICES.txt.

## Evidence and limits

See TEST_RESULTS.md and VIDEO_VALIDATION_TH.md. Host tests cover geometry, full-frame/zoom bounds, waveform mapping and Zebra thresholds; signed APK inspected with unchanged native transport. No physical Android/emulator/600D/Capture test was performed. No guarantee of frame rate, latency, button recovery, HDMI stability, full source field of view or automatic REC correction.
