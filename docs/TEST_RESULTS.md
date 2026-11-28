# Verification — 0.5.0-prototype

- Java host: PTP container/parser/fragmentation/error paths plus 2,000 malformed parser cases. Removed shutter/media/settings tests together with those implementations; lower test counts do not represent missing claimed coverage.
- Java movie monitor: Movie and unknown/non-Movie guards, mode transition during startup, automatic resume, recording-state reporting with no REC/mode writes, partial startup cleanup, EVF ownership, non-JPEG halt/retry, stale/recovery, frame budget, bounded latest-only mailbox and generation invalidation, JPEG bounds and optional Sobel/luminance analysis. Exact counts in BUILD_INFO.
- APK structure: native Activity/SurfaceView pipeline, absence of WebView/JavaScript bridge/gallery assets, manifest landscape/version, no requested network/storage permission, signer matches public 0.4.0. Archive and SHA256 checks run when packaging.
- Browser tests/screenshots retired because this version has no browser UI. APK compilation/inspection does **not** test Android widgets, Surface/Bitmap behaviour, lifecycle, orientation, USB permissions, transport, REC monitoring or actual performance.

**No physical Android, emulator or camera validation performed.** No measured 12 fps, delay, focus accuracy, power/thermal improvement or end-to-end latency is claimed. Display-submit timing is not physical screen presentation timing. Real hardware testing is the next required validation step; see INSTALL_TH.
