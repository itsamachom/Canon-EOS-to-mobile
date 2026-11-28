# Verification — 0.5.1-prototype

- Java PTP/parser and 2,000 malformed input cases; movie gates/unknown mode, automatic reentry, EVF ownership/cleanup and no REC/mode/exposure writes.
- REC recovery: synthetic non-JPEG then later JPEG in one response, empty transition then valid image, bounded 1 Hz retry without new EVF writes, JPEG recovery without reconnect/mode change, and malformed later segment bounds.
- Exposure: known shutter/aperture/ISO/EV labels, negative EV, missing/unknown codes and Auto ISO without invented measured values. Retains latest-only mailbox, JPEG bounds and optional-analysis tests. Counts in BUILD_INFO.
- APK structure: native classes and read-only ExposureReadout, no WebView/bridge/gallery assets, landscape/versionCode 7, no broad permissions and matching public signer. Source/APK/checksums checked when packaging.

**Evidence limits:** no Android UI/emulator/real camera test; actual REC type-9 bytes have not been decoded or validated. Synthetic recovery tests do not prove that 600D supplies another JPEG during REC. Unknown non-JPEG remains unsupported; no hardware FPS, latency or continuous REC-monitoring claim. Current model allowlist remains 600D only.
