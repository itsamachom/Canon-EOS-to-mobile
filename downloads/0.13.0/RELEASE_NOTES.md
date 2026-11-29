# 0.13.0-prototype — wider focus region and softer two-sided controls

- Focus inset can show 5/10/20/30% of the full corrected frame area (default 10%). Larger percentage shows a wider region with less magnification. The square crop stays inside source bounds and preserves display geometry. Legacy fixed 2x/4x mode is selectable. Physical inset still uses only unused viewport space and never shrinks/overlaps main video.
- Left 2x2 actions: start/stop, display settings, grid, focus inset. Right four actions: Peaking, Zebra, full-frame zoom, scopes. Default diagnostic text is hidden. Scroll containers remain for small screens or explicitly expanded debug text.
- Rounded soft button surfaces, pressed/focused/active borders, theme-colored selected controls and rounded popups. Mint/Ocean/Lavender/Amber palettes; 0/40/65/85/100% panel opacity; black/charcoal/navy/slate empty-viewport backgrounds. Decoded camera colors are unchanged.
- Direct Canon USB was assessed against archived session/cleanup/codec code, judged medium/high complexity due to previous camera-control failures and required physical validation. Not restored in this UI release; see USB_REINTRODUCTION_TH.md. No placeholder connection switch.
- Auto A/B remains experimental as in 0.12.0; requires calibration and may misclassify scene/ML graphics. Native UVC unchanged. VersionCode 18 and same signer.

906 host geometry assertions plus analysis/classifier/native/APK/signature/archive verification. No physical Android/emulator/600D/Capture test, themed dialog screenshots, optical accuracy or actual latency testing.
