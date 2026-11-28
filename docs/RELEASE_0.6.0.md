# 0.6.0-prototype — verified 600D REC decoder and display options

- Decode the user's two real recording responses: type 9, 691,232-byte payload, 32-byte header (0x10000422, 720x480, zero crop, 720x480, packing 0x00020003), signed UYVY/full-range luminance. RGB conversion is original integer BT.601-style code. Other headers/sizes/packing remain rejected, not guessed from length alone.
- Native renderer switches between existing JPEG and the verified signed-UYVY profile with reused RGB/Bitmap buffers. Single pending latest-frame mailbox and fixed 12 fps target retained.
- Added Display popup: Peaking Small/Medium/Large (default Medium), 0.5/1/2/3% density, off/3x3/4x4 grid, per-field HUD toggles. Preferences persist. Expanded peaking is produced in the analysis buffer and rendered once per frame.
- Read-only camera HUD: Movie, shutter/aperture/ISO/EV, WB, focus mode, lens name, coarse battery enum, SD free bytes. Poll one EOS read property at most every 250 ms (full cycle about 2s), without shutter/AF/REC/exposure writes. Query storage about every 10s only when enabled and advertised. Old valid numbers are not retained as pretend-current values after camera reports unavailable.
- Top clock is explicitly the PHONE clock. Lens name is not current focal length. Receive/display FPS is not movie-record FPS. Battery codes are coarse levels, not literal percentage values. Storage is actual StorageInfo free bytes, not bitrate extrapolation; stale readings show age.
- Unknown/unreported fields display a no-data explanation. Actual Auto ISO/shutter absent from Canon PTP, current focal length, ML temperature, movie FPS/file name and exact ML screen overlay still require an ML-side telemetry/screen sender. This release does not implement it or claim those values.

## Evidence and limits

Two private user captures replayed through EOS parser and decoder. Every converted pixel matched an independent integer reference (per-image CRC). Images were viewed locally for scene/colour order validation. Private captures/reconstructed images are NOT in GitHub, release/source archives or screenshots.

Pure Java host tests and signed APK inspection pass. No Android device/emulator runtime, live USB REC transition, Popup, storage query or new phone performance measurement has been performed. Replay success establishes decoder behaviour on these two captures, not all camera modes/firmware or physical FPS. No ML firmware changes in this release.
