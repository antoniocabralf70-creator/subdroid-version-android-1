#!/usr/bin/env bash
# Compila o Box64 REAL (https://github.com/ptitSeb/box64) com o NDK para arm64-v8a e o empacota como
# libbox64.so em native/src/main/jniLibs/arm64-v8a (o Android só permite executar binários
# presentes em nativeLibraryDir). EXPERIMENTAL: ver docs/LIMITATIONS.md.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
NDK="${ANDROID_NDK_HOME:-$SDK/ndk/26.1.10909125}"
OUT="$ROOT/native/src/main/jniLibs/arm64-v8a"
WORK="${RUNNER_TEMP:-/tmp}/box64-build"
BOX64_REF="${BOX64_REF:-main}"

[ -d "$NDK" ] || { echo "NDK não encontrado em $NDK"; exit 1; }
rm -rf "$WORK"; mkdir -p "$WORK" "$OUT"
git clone --depth 1 --branch "$BOX64_REF" https://github.com/ptitSeb/box64.git "$WORK/src"
cmake -S "$WORK/src" -B "$WORK/build" \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
  -DANDROID=1 -DARM_DYNAREC=ON -DCMAKE_BUILD_TYPE=Release
cmake --build "$WORK/build" -j"$(nproc)"
cp "$WORK/build/box64" "$OUT/libbox64.so"
echo "Box64 ($(git -C "$WORK/src" rev-parse --short HEAD)) copiado para $OUT/libbox64.so"
