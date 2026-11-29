# 0.11.1-prototype — maximum picture area

Video now uses the entire safe landscape viewport with contain-fit, without permanent 104dp/58dp rail reservations. Source aspect/A-B correction remains active, no automatic crop or fill-stretch. Embedded HDMI black bars are retained.

Tools are temporary translucent drawers, do not resize video and auto-hide after five seconds of inactivity while live video is displayed. Tap the unzoomed image or the always-accessible bottom-right menu button to toggle. The menu button remains usable when magnified. No auto-hide while a dialog holds focus or TalkBack touch exploration is enabled. On signal loss tools reappear.

Enabled Histogram/Waveform remains in a small bottom-left floating window, can be disabled from the scope menu and does not reserve picture area. Drawers/buttons/scopes can cover a small part of the image while visible; hide/disable them for unobstructed viewing.

No camera commands or native USB changes. versionCode 16; same app ID and signer as prior prototypes. Geometry/analysis/native/APK/signature/archive checks are host verification, not physical Android, 600D, Capture or emulator tests. No new claim about REC behavior, HDMI stability, focus accuracy or latency.
