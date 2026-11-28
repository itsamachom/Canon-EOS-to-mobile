# Verification — 0.7.0-prototype

- Protocol/parser plus 2,000 malformed cases; updated all-mode monitor controller tests for missing/invalid modes, every numeric mode 0..22, Video↔M restart/clear, start-time mode race, no dial/shutter/REC/exposure writes, EVF ownership and format recovery.
- Signed-UYVY/JPEG decoder retained; both private real REC captures replayed with all converted ARGB pixels matching independent reference CRCs. Private image fixtures excluded from publication.
- Camera mode label and pure layout tests: six landscape size/density combinations, positive picture bounds/aspect, space for side rails and footer, no UI rectangle intersecting the picture. These are geometry tests, NOT Android screenshot/UI tests.
- APK inspection checks new native layout/icon/controller classes, no WebView/gallery/assets, landscape/versionCode 10 and signer continuity. Installer/source archives and their checksums verified at packaging.

Not tested: real Android/emulator redesigned UI, accessibility/font extremes, Surface resize/Canvas lifecycle, physical mode switching, live USB camera performance. User confirmed REC preview in 0.6.0, not the new layout or every camera mode in 0.7.0. No hard real-time/FPS or video-remaining-time claim. Camera unavailable values and ML telemetry remain explicitly unavailable.
