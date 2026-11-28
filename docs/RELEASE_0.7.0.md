# 0.7.0-prototype — side rails and preview across camera modes

- Replace full-width video overlays with a dedicated picture rectangle, left/right black rails, and a 34 dp footer below the picture. Controls, mode/info, Histogram and optional diagnostics have separate layout bounds. Grid and Peaking remain intentional image aids.
- Right rail uses scalable vector-drawn power/settings/Peaking/Histogram/grid icons with labels and accessibility descriptions. Left rail shows real camera mode, REC only in Video, SD/battery, Histogram, and optional USB diagnostics.
- Remove phone clock and its menu entry. No recording-remaining time is fabricated from capacity or capture FPS. Diagnostics migrate to OFF by default once on upgrade; users can enable them in Display and long-press to copy.
- Thin footer contains camera values and scrolls horizontally when long. No tall bar on top of the picture, no 600D VIDEO header.
- Allow preview in all camera-reported EOS modes (P/Tv/Av/M/Bulb/scenes/Video). Mode changes clear queued/in-flight picture generations, restore owned EVF state and restart in the new mode without writing mode/shutter/REC/exposure. Unknown/missing mode waits; unknown numeric labels show their code. Physical Live View availability is still camera dependent.
- Retain the signed-UYVY decoder verified on the user's real REC captures and JPEG preview. Fixed 12 fps target, landscape, display preferences and camera-data source limits retained. No ML screen/telemetry sender added.
- Add an INSTALL ZIP containing APK, Thai instructions, release/test notes, build info, license and its own SHA256SUMS. Separate source ZIP and direct APK remain. VersionCode 10, same signer, launcher label 600D Monitor.

## Validation

Host tests cover known/unknown mode names, all reported mode startup, photo↔Video transitions and startup races, EVF ownership, decoder replay on both private REC samples, plus geometry invariants for six landscape size/density combinations (controls/footer do not intersect picture). Signed APK inspected for native classes/version/landscape/signature. ZIP integrity/checksums verified on packaging.

No real Android/emulator validation of the redesigned views or mode switching has been performed. The user confirmed REC preview in 0.6.0; this does not prove every physical camera mode, new layout/Surface lifecycle or phone speed in 0.7.0. No screenshots are presented as device tests.
