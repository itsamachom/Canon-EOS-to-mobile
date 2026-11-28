# Verification — 0.6.0-prototype

- Host protocol/parser plus 2,000 malformed cases; movie gating, EVF ownership, no-shutter/exposure-write readout, format recovery, bounded latest mailbox, JPEG bounds and original peaking tests.
- New signed-UYVY synthetic tests: exact profile, per-pixel Y, chroma signs/order, header/size/packing/output bounds. Replayed both private real REC responses through the monitor/EOS path and compared every converted ARGB pixel against an independent integer reference via CRC. Scene/colour order inspected locally. Exact counts in BUILD_INFO.
- Readout tests: StorageInfo uint64/free-byte offsets and unknown values, focus/WB unknown semantics, coarse Canon battery enum (not literal %), adjustable density affecting selected detail count.
- APK compilation/inspection: native PreviewCodec/CameraFields, no WebView/gallery/assets, landscape/versionCode 9 and signer continuity. Archive and checksums verified at packaging.

Not tested on an Android device/emulator: native Popup/toggles/prefs/grid/dilation, Surface transitions, live USB REC, storage polling, active EOS value refresh and phone FPS/latency. Decoder replay validates these two captures only. Unknown profiles and unavailable ML telemetry are not claimed supported. User captures/images are excluded from publication.
