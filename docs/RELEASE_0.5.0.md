# 0.5.0-prototype — native movie-only monitor

- One landscape native Activity, SurfaceView with hardware Canvas, and a dedicated JPEG decoder/render thread. Removed WebView, JS, local asset routes, media gallery/export, demo, capture/exposure controls, navigation, grid and digital zoom. Previous sources remain in historical release ZIPs/Git.
- A separate USB worker polls EOS mode events approximately every 200 ms between transactions, requests frames only when AEMode D105 reports Movie (20/0x0014), clears pending/in-flight generations on mode exit, and resumes on reentry. Unknown mode fails closed. A blocked USB transaction can delay detection; this is not instantaneous switching or a hard 200 ms guarantee.
- Fixed user-selected 12 fps acquisition target retained, accounting for work elapsed. Latest-only bounded mailbox holds at most one pending JPEG plus one in-flight renderer; no Base64, disk, DOM, browser frame acknowledgements or per-frame UI posts.
- Reuse mutable bitmap storage when compatible and prefer RGB565 preview. Optional peaking/histogram are OFF by default; analysis buffers allocate lazily and are reused. Histogram alone is <=5 Hz; enabled peaking follows each decoded frame. Helpers are original downsampled-JPEG analysis, not RAW/ML overlays.
- UI statistics update at 2 Hz. Received JPEG responses and submitted Surface draws are counters, not unique sensor frames/physical display scans. USB/decode/draw/receipt-to-submit timings are not motion-to-photon latency.
- Keep prior conservative EVF ownership restoration. Never send shutter, REC, AE mode or exposure writes; no firmware/card/file operations. Pause/disconnect clears preview; transport failure requires explicit reconnect. Known non-JPEG formats halt frame reads until mode reentry.
- Same application ID and prototype signer, versionCode 6, label 600D Video Monitor. Source/APK/Thai instructions/checksums are included.

## Evidence boundary

Java host tests cover protocol/fuzz, mode gates/transitions, REC state, no still-frame requests, EVF cleanup, stale/format recovery, latest-frame invalidation, bounds and optional analysis. APK inspection checks compiled native classes, absence of WebView/gallery/assets, landscape/version and signer continuity.

**Not tested on real Android, an emulator, or a 600D.** There are no new Android UI screenshots or hardware speed claims. No guaranteed 12 fps, latency reduction in ms, orientation/lifecycle/USB compatibility or continuous REC monitoring is claimed. Some 600D movie formats may not supply supported JPEG segments. A native rewrite removes known software stages but cannot remove the camera's JPEG/USB delay or guarantee true real-time operation.
