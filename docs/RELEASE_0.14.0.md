# 0.14.0-prototype — fixed non-overlapping docks and actual focus magnification

User screenshots showed percentage crops being reduced into a small inset, long left panel backgrounds and collisions between camera image, tool drawers, scope and inset.

- Removed inset percentage-area mode. Default on first upgrade is true 2x linear magnification relative to main display; optional 4x. Window fits the fixed left dock (normally up to 112dp wide), subject to non-overlapping vertical space. Source preview detail is not increased.
- Compact left single column: HDMI / start-stop / display / A/B. A/B text is shortened, single-line, with current state in accessibility description. Left background is bounded to the actual 168dp button group.
- Right six actions: Peaking, Zebra, main zoom, scope, grid, focus inset. Two columns automatically on short landscapes.
- Video fits entirely inside a center viewport with fixed docks outside it. Scope and inset receive separate slots below left buttons. The same MonitorLayout snapshot is shared by Android view layout and renderer, avoiding two inconsistent coordinate calculations. Insufficient height suppresses an auxiliary slot rather than covering another view. Main video size is stable when scope/inset is toggled.
- Removed hide button, tap-to-hide, countdown/auto-hide state and floating menu action. Controls stay visible during video, REC changes, missing signal and settings. Themes retained; only panel/backdrop colors change.
- No Canon USB work or native transport changes. Auto A/B remains experimental; this release makes no new claim about REC detection, HDMI dropouts or camera buttons.

VersionCode 19; same package and signer. Host geometry/analysis/native/APK/archive checks passed, and model-based synthetic layout diagrams inspected. Not physically tested on Android/emulator/600D/Capture. See TEST_RESULTS.md and VIDEO_VALIDATION_TH.md.
