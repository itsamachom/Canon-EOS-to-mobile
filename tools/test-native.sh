#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/native-tests
JAVA_TEST_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
g++ -std=c++17 -g -O1 -fsanitize=address,undefined -fno-omit-frame-pointer tests/uvc_frame_test.cpp -o build/native-tests/uvc-frame-test
ASAN_OPTIONS="${ASAN_OPTIONS:+$ASAN_OPTIONS:}detect_leaks=0" build/native-tests/uvc-frame-test | tee build/native-frame-tests.txt
mkdir -p build/native-tests/include
if [[ ! -f "$JAVA_TEST_HOME/include/jni.h" ]]; then
    cp "${NDK_ROOT:-${TOOLCHAIN:-$PWD/build/toolchain}/android-ndk-r27c}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include/jni.h" build/native-tests/include/
fi
g++ -std=c++17 -O2 -fPIC -shared -Ibuild/native-tests/include -I"$JAVA_TEST_HOME/include" -I"$JAVA_TEST_HOME/include/linux" app/src/main/cpp/uvc_transport.cpp -o build/native-tests/libuvc_transport.so
java -Djava.library.path=build/native-tests -cp build/tests art.photoui.companion.NativeTransportTest | tee build/native-jni-tests.txt
