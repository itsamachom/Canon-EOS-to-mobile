#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
NDK="${NDK_ROOT:-${TOOLCHAIN:-$PWD/build/toolchain}/android-ndk-r27c}"
LLVM="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
[[ -x "$LLVM/clang++" ]] || { echo 'Set NDK_ROOT to Android NDK r27c or run tools/setup-ndk.py' >&2; exit 1; }
for item in 'arm64-v8a:aarch64-linux-android' 'armeabi-v7a:armv7a-linux-androideabi' 'x86_64:x86_64-linux-android'; do
    ABI="${item%%:*}"; TARGET="${item#*:}"; mkdir -p "build/native/$ABI"
    "$LLVM/${TARGET}26-clang++" -std=c++17 -O2 -fPIC -shared -fvisibility=hidden -static-libstdc++ -Wall -Wextra -Werror -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,relro,-z,now -Wl,--no-undefined app/src/main/cpp/uvc_transport.cpp -o "build/native/$ABI/libuvc_transport.so"
    "$LLVM/llvm-strip" --strip-unneeded "build/native/$ABI/libuvc_transport.so"
done
