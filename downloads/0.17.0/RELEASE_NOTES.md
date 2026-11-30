# 0.17.0-prototype — Peaking HUD exclusion and distinct popup titles

- Default Peaking source ROI excludes L20/T16/R18/B22 percent to address M50 HUD positions in user screenshots. Focus -> Peaking details offers full-frame clean-HDMI mode, M50-safe margins and four custom 0–40% margins. Coordinates remain source-frame relative through fit/aspect correction/zoom.
- Excluded pixels do not contribute to score histogram/adaptive threshold; 1/2/3px dilation is also clipped to the ROI. Full-frame histogram/waveform and source RGB are unchanged. This is explicit region exclusion, not OCR; scene edges in excluded margins also lose Peaking, and HUD inside the allowed region can still be marked. Camera-baked peaking cannot be undone.
- All application popups use a shared custom, darker opaque title band, bold heading and stronger 2dp lower divider. This includes centered lists and side adjustment panels; base popup remains fully opaque in every palette.
- About now credits itsamachom and shows the approved GitHub project URL, with user-triggered external-browser launch and no added network permission. Installed version is still read from PackageManager. Launcher name not changed; naming suggestions and streaming feasibility are separate from implementation.
- No livestream sender, encoder/audio, direct Canon USB or firmware work in this release. See LIVESTREAM_OPTIONS_TH.md for clean feed versus camera-baked overlay distinction.

VersionCode 22, same package/signer, native UVC unchanged. Host tests include synthetic HUD regression and source/mask invariants plus existing geometry/codec/classifier/native/APK/signature/archive checks. Not physically tested on Android/emulator/M50/600D/Capture or popup/browser runtime.
