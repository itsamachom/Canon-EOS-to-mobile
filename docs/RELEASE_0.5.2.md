# 0.5.2-prototype — sparse detail aid and opt-in REC format sample

- Replace thick first-derivative peaking with original high-frequency gating, directional thinning and sparse strongest-detail selection; 640×480 analysis maximum, filtered mask scaling, buffers reused. Histogram remains JPEG luminance. Helpers off by default. This is not actual ML peaking or an optical focus guarantee.
- Add explicit one-response diagnostic collection, only after confirmation, bounded to 2 MiB. Save a ZIP with segment metadata and the exact viewfinder response through Android's document picker. No auto upload, memory reads, shutter/REC writes or broad storage permission. Opening the picker invokes normal pause/disconnect behaviour.
- User evidence now shows non-JPEG type 9 payload 691,232 bytes. Its arithmetic matches 720×480×2 + 32, but pixel order/header remain unverified. This release still has no decoder for that payload and makes no claim of fixing REC image display.
- Document the two-layer ML YUV + bitmap overlay transport needed for a real rear-screen mirror. No firmware modified or bridge command deployed in this release.
- VersionCode 8, same prototype signer, fixed 12 fps target and read-only exposure HUD retained.

Host tests cover sharp/blurred/noisy synthetic inputs, sparse mask, opt-in-only bounded immutable sample and ZIP round-trip. Actual Android Surface, document picker, saved file and optical focus quality require hardware validation. No achieved REC/FPS/latency claim.
