# 0.15.0-prototype — workflow groups, opaque popups and About

- Left workflow actions: connect/disconnect, framing, settings. Right: focus, exposure, grid. Three buttons each, fixed non-overlapping docks retained. Initial presence check reports an attached UVC Capture without opening it; manual connection remains required.
- Focus panel groups Peaking, optional 2x/4x inset and collapsible advanced detail; main-frame zoom is a separate secondary action with return to overview. Exposure panel groups Zebra/threshold and off/Histogram/Waveform. Grid has in-place radio selection. Controls update preview without closing the panel; Done closes it. Panels sit near the right edge and allow pointer interaction with the image outside; this behavior still needs Android validation. Long-press focus/exposure toggles Peaking/Zebra.
- Peaking, Zebra and scope selection are now remembered along with existing settings. New source starts at main-frame 1x; automatic A/B correction no longer forces a zoom reset. USB transport and camera commands unchanged.
- All popups use 100% opaque palette surfaces, independent of toolbar opacity. Native popup theme background/floating-background resources are opaque too. Appearance settings explicitly apply transparency only to toolbars/scopes.
- Settings -> About reads installed versionName/versionCode through PackageManager; public artifact is 0.15.0-prototype (20). Includes native license access. No extra version label consumes monitor space.

Host geometry/analysis/native, APK resources/structure, signature and archive verification only. No physical Android/emulator/600D/Capture test, live UI screenshots, panel touch-through or optical/latency claim.
