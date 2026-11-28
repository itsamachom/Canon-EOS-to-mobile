#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/tests
java -jar "${ECJ_JAR:-${TOOLCHAIN:-$PWD/build/toolchain}/ecj.jar}" -1.8 -encoding UTF-8 -d build/tests app/src/main/java/art/photoui/companion/Ptp.java app/src/main/java/art/photoui/companion/CameraFields.java app/src/main/java/art/photoui/companion/CameraModes.java app/src/main/java/art/photoui/companion/MonitorGeometry.java app/src/main/java/art/photoui/companion/EosCamera.java app/src/main/java/art/photoui/companion/EosSessionCleanup.java app/src/main/java/art/photoui/companion/RecSample.java app/src/main/java/art/photoui/companion/JpegBounds.java app/src/main/java/art/photoui/companion/PreviewCodec.java app/src/main/java/art/photoui/companion/FrameSlot.java app/src/main/java/art/photoui/companion/ExposureReadout.java app/src/main/java/art/photoui/companion/FocusPeaking.java app/src/main/java/art/photoui/companion/PhotoWorkflow.java app/src/main/java/art/photoui/companion/MonitorAnalysis.java app/src/main/java/art/photoui/companion/PreviewMonitor.java app/src/main/java/art/photoui/companion/UvcDescriptors.java app/src/main/java/art/photoui/companion/UvcNegotiation.java app/src/main/java/art/photoui/companion/Yuy2.java app/src/main/java/art/photoui/companion/Mjpeg.java app/src/main/java/art/photoui/companion/UvcNative.java app/src/main/java/art/photoui/companion/HdmiAspect.java app/src/main/java/art/photoui/companion/HdmiSignalGuard.java app/src/main/java/art/photoui/companion/UvcFrameFormat.java tests/UvcTest.java tests/NativeTransportTest.java tests/PreviewMonitorTest.java tests/PreviewCodecTest.java tests/MonitorUiTest.java tests/PtpTest.java
java -cp build/tests art.photoui.companion.PtpTest | tee build/ptp-tests.txt
java -cp build/tests art.photoui.companion.PreviewMonitorTest | tee build/movie-tests.txt

java -cp build/tests art.photoui.companion.PreviewCodecTest "$@" | tee build/codec-tests.txt

java -cp build/tests art.photoui.companion.MonitorUiTest | tee build/layout-tests.txt

java -cp build/tests art.photoui.companion.UvcTest | tee build/uvc-tests.txt
python3 - <<'CHECK'
from PIL import Image,ImageChops
with Image.open('tests/uvc-baseline.jpg') as a,Image.open('build/uvc-repaired.jpg') as b:
    assert ImageChops.difference(a.convert('RGB'),b.convert('RGB')).getbbox() is None
print('PASS: repaired MJPEG decoded by independent host JPEG library')
CHECK
bash tools/test-native.sh
