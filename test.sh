#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/tests
java -jar "${ECJ_JAR:-${TOOLCHAIN:-$PWD/build/toolchain}/ecj.jar}" -1.8 -encoding UTF-8 -d build/tests app/src/main/java/art/photoui/companion/Ptp.java app/src/main/java/art/photoui/companion/CameraFields.java app/src/main/java/art/photoui/companion/EosCamera.java app/src/main/java/art/photoui/companion/RecSample.java app/src/main/java/art/photoui/companion/JpegBounds.java app/src/main/java/art/photoui/companion/PreviewCodec.java app/src/main/java/art/photoui/companion/FrameSlot.java app/src/main/java/art/photoui/companion/ExposureReadout.java app/src/main/java/art/photoui/companion/MonitorAnalysis.java app/src/main/java/art/photoui/companion/MovieMonitor.java tests/MovieMonitorTest.java tests/PreviewCodecTest.java tests/PtpTest.java
java -cp build/tests art.photoui.companion.PtpTest | tee build/ptp-tests.txt
java -cp build/tests art.photoui.companion.MovieMonitorTest | tee build/movie-tests.txt

java -cp build/tests art.photoui.companion.PreviewCodecTest "$@" | tee build/codec-tests.txt
