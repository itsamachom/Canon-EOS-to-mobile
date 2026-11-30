#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
rm -rf build/tests
mkdir -p build/tests
mapfile -t sources < <(find app/src/main/java -name '*.java' ! -name 'MainActivity.java' ! -name 'VideoSurface.java' ! -name 'MonitorScreen.java' ! -name 'MonitorIcon.java' ! -name 'MonitorStyle.java' ! -name 'MonitorToolGrid.java' ! -name 'MonitorHistogram.java' ! -name 'UvcCapture.java' | sort)
java -jar "${ECJ_JAR:-${TOOLCHAIN:-$PWD/build/toolchain}/ecj.jar}" -1.8 -encoding UTF-8 -d build/tests "${sources[@]}" tests/UvcTest.java tests/MonitorUiTest.java tests/NativeTransportTest.java tests/MonitorAnalysisTest.java tests/AutoAspectTest.java tests/PeakingAreaTest.java
java -cp build/tests art.photoui.companion.UvcTest | tee build/uvc-tests.txt
java -cp build/tests art.photoui.companion.MonitorUiTest | tee build/layout-tests.txt
java -cp build/tests art.photoui.companion.MonitorAnalysisTest | tee build/analysis-tests.txt
java -cp build/tests art.photoui.companion.AutoAspectTest | tee -a build/analysis-tests.txt
java -cp build/tests art.photoui.companion.PeakingAreaTest | tee -a build/analysis-tests.txt
python3 - <<'CHECK'
from PIL import Image,ImageChops
with Image.open('tests/uvc-baseline.jpg') as a,Image.open('build/uvc-repaired.jpg') as b:
    assert ImageChops.difference(a.convert('RGB'),b.convert('RGB')).getbbox() is None
print('PASS: repaired MJPEG independently decoded')
CHECK
bash tools/test-native.sh
