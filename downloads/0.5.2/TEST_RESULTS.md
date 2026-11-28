# Verification — 0.5.2-prototype

Java host: PTP/parser + 2,000 malformed cases; previous Movie gate, EVF ownership, exposure readout, format-recovery, frame-mailbox and JPEG bounds tests retained. New tests exercise sharp vs broad blurred transition, small flat-field noise, thin sparse mask, no sample stored before opt-in, immutable bounded response capture and diagnostic ZIP entry/length round-trip. Exact counts in BUILD_INFO.

APK inspection: native components/RecSample, no WebView/gallery assets, landscape/versionCode 8, no broad permissions, matching signer. Build, archives and checksums verified. Old peaking edge-count test updated to assert sparse rather than thick marks.

**Not tested:** Android/emulator runtime, file picker/save lifecycle, actual exported camera sample, optical focus accuracy, real image decoding during REC, ML screen overlay, actual FPS/latency. Observed type-9 payload length is evidence from the user's screenshot, not a decoded/validated binary sample. No claim that 0.5.2 solves non-JPEG REC display. ML screen transport document is a proposal, not shipped firmware.
