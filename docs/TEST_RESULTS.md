# Verification — 0.8.0-prototype

- 29 PTP assertions plus 2,000 malformed parser cases.
- Controller/analysis assertions cover all-mode preview and transitions, current mode race, EVF ownership, new still-object auto-yield and old-object baseline, movie-object exclusion, explicit/lifecycle resume policy, no dial/shutter/REC/exposure writes, safe return with unknown/Video/REC state, sparse fine texture, flat/noise/blur rejection and bounded adaptive-threshold movement. Exact count in BUILD_INFO.json.
- 24 codec/readout assertions include two private REC replays with all converted pixels matching independent CRCs, native-Y extraction/histogram and unchanged RGB source input. Private scenes excluded from publication.
- 30 mode/layout assertions: six landscape size/density combinations with asymmetric side rails and no footer; picture preserves 3:2 bounds with no rail overlap. Geometry tests, not Android screenshots.
- Signed APK inspected for native classes, no browser/gallery/assets, landscape, versionCode 11 and signer continuity. Installer/source ZIP CRC and SHA256 checked when packaged.

Not tested: Android/emulator rendering, fonts/accessibility, physical body mirror/menu/Play release and automatic still-review timing, USB reconnection/Surface lifecycle, optical focus accuracy and actual device speed. User confirmed REC preview in earlier versions; this does not validate new 0.8.0 behavior. If the camera still blocks its menus after Return camera, unplug USB; no mirrored Canon/ML playback screen is implemented.
