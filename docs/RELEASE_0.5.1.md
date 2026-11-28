# 0.5.1-prototype — read-only exposure HUD and REC format recovery

- Restore a read-only Shutter/aperture/ISO/EV HUD (D102/D101/D103/D104). Request missing values at initialization when EOS 9127 is supported; update from normal events, not property writes. Unknown is —, Auto ISO stays Auto. No exposure controls restored.
- Search subsequent bounded EOS segments when an earlier candidate is empty/non-JPEG. A valid JPEG in a later 1/9/11 segment can be displayed; malformed lengths still fail. Empty transition blobs do not permanently disable streaming.
- Missing JPEG no longer tears down EVF/output or permanently stops monitoring until mode reentry. Keep the existing session, back off format reads to about 1 Hz, and resume normal rate when JPEG returns. Normal Movie gates/pause/unplug protection remain.
- Add segment type:length diagnostic summary without image bytes. Native Surface pipeline, fixed 12 fps target, optional helpers off by default, and original no-REC/exposure-write restrictions retained.
- VersionCode 7 and same signing certificate. Runtime support still limited to 600D/T3i/Kiss X5, not M50/Olympus.

## What this does NOT establish

The user observed “Live View type 9 is not JPEG” when starting REC. This release does **not** implement a decoder for unknown type-9 payload or establish its pixel layout. A type ID alone does not prove RAW/YUV or allow safe decoding. If the camera supplies only unsupported payload throughout REC, this release will still have no live image during that period; it can recover when JPEG returns. Host tests of mixed segments/recovery are synthetic and do not prove the real device sends those cases.

Host tests and APK inspection pass. No real Android, emulator, 600D, M50 or E-M10 III validation; no new physical FPS/latency or REC compatibility claim. See TEST_RESULTS and CAMERA_COMPATIBILITY_TH.
