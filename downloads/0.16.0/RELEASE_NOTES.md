# 0.16.0-prototype — larger initial view and beginner framing

- Left reserved dock reduced 120→64dp, retaining three 48dp touch actions with padding. Complete-frame default fit never loses picture size versus 0.15; height-limited images may remain the same size. Menus remain fixed and opaque popup behavior is retained.
- Framing menu now has only See entire image / Enlarge / Reset. Enlarge offers live 100–200% steps of 5%, with cropping warnings in the panel and picture. Panning is bounded to the source. Return-to-fit restores all source pixels; reset also centers the point, preserving advanced aspect profiles. New input starts at 100%. No camera-side changes or automatic removal of HDMI-embedded borders.
- Aspect/height/A-B/calibration moved to Settings -> Advanced. Focus/exposure/grid and About preserved.
- Scope and focus inset use only actual unused margins; insufficient space suppresses the inset rather than shrinking or covering the main frame. Focus help explains this. Inset pauses during main-image enlargement.
- To keep changing margins synchronized, scope moves from a separate Android View into the video renderer alongside the inset. Cached scope bitmap rebuilds on new <=5Hz analysis, resize or theme change, then composites cheaply with the same frame/layout snapshot. Cache ownership/recycling stays on renderer thread. No extra USB input or decoder.

VersionCode 21, same package/signer, unchanged native UVC. 8,182 host geometry assertions plus synthetic analysis/classifier/native/APK/signature/archive checks; labelled model diagrams only. No physical Android/emulator/600D/Capture, cache timing/performance or real UI touch testing.
