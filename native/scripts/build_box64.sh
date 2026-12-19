#!/usr/bin/env bash
# Compila o Box64 oficial como ARM64 glibc (cross-compilação) e empacota em
# compatibility/src/main/assets/box64-glibc.tar.xz com as libs glibc necessárias.
# O ELF é patchado para usar o loader/libs em /data/data/com.subdroid.app/files/box64/lib.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="$ROOT/compatibility/src/main/assets"
WORK="${RUNNER_TEMP:-/tmp}/box64-build"
APP_FILES="${APP_FILES:-/data/data/com.subdroid.app/files}"
BOX64_COMMIT="${BOX64_COMMIT:-14bc4749249148a1c83de22016838ef5b3bb5da9}"
SYSROOT="/usr/aarch64-linux-gnu"

if [ -n "${BOX64_SRC:-}" ]; then
  SRC="$BOX64_SRC"; BUILD="$SRC/build"
else
  rm -rf "$WORK"; mkdir -p "$WORK"; SRC="$WORK/src"; BUILD="$WORK/build"
  git init -q "$SRC"
  git -C "$SRC" remote add origin https://github.com/ptitSeb/box64.git
  git -C "$SRC" fetch -q --depth 1 origin "$BOX64_COMMIT"
  git -C "$SRC" checkout -q FETCH_HEAD
fi

cmake -S "$SRC" -B "$BUILD" \
  -DCMAKE_SYSTEM_NAME=Linux -DCMAKE_SYSTEM_PROCESSOR=aarch64 \
  -DCMAKE_C_COMPILER=aarch64-linux-gnu-gcc -DCMAKE_ASM_COMPILER=aarch64-linux-gnu-gcc \
  -DARM64=ON -DARM_DYNAREC=ON -DBAD_SIGNAL=ON -DCMAKE_BUILD_TYPE=Release \
  -DNO_LIB_INSTALL=ON -DNO_CONF_INSTALL=ON
cmake --build "$BUILD" -j"$(nproc)"

STAGE="$WORK/stage"; rm -rf "$STAGE"; mkdir -p "$STAGE/bin" "$STAGE/lib" "$OUT"
cp "$BUILD/box64" "$STAGE/bin/box64"
aarch64-linux-gnu-strip "$STAGE/bin/box64"
for l in ld-linux-aarch64.so.1 libc.so.6 libm.so.6 libdl.so.2 libpthread.so.0 librt.so.1 libresolv.so.2 libutil.so.1 libgcc_s.so.1; do
  cp -L "$SYSROOT/lib/$l" "$STAGE/lib/$l"
done
patchelf --set-interpreter "$APP_FILES/box64/lib/ld-linux-aarch64.so.1" \
         --set-rpath "$APP_FILES/box64/lib" "$STAGE/bin/box64"
tar -C "$STAGE" -cJf "$OUT/box64-glibc.tar.xz" bin lib
echo "box64 -> $OUT/box64-glibc.tar.xz ($(du -h "$OUT/box64-glibc.tar.xz" | cut -f1))"
