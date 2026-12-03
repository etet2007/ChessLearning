#!/bin/bash
set -euo pipefail
TASK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TASK_NDK="${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the Android NDK r28 directory}"
case "$(uname -s)-$(uname -m)" in
  Darwin-*) host_tag=darwin-x86_64 ;;
  Linux-x86_64) host_tag=linux-x86_64 ;;
  *) echo "Use macOS or x86_64 Linux with Android NDK r28." >&2; exit 1 ;;
esac
export PATH="$TASK_NDK/toolchains/llvm/prebuilt/$host_tag/bin:$PATH"
cd "$TASK_ROOT/third_party/stockfish/src"
make net
for abi in arm64-v8a x86_64; do
  if [ "$abi" = arm64-v8a ]; then arch=armv8; compiler=aarch64-linux-android26-clang++; else arch=x86-64; compiler=x86_64-linux-android26-clang++; fi
  make objclean
  make -j4 build KERNEL=Linux ARCH="$arch" COMP=ndk COMPCXX="$compiler" EXTRALDFLAGS=-Wl,-z,max-page-size=16384
  mkdir -p "$TASK_ROOT/app/src/main/jniLibs/$abi"
  llvm-strip stockfish
  cp stockfish "$TASK_ROOT/app/src/main/jniLibs/$abi/libstockfish.so"
done
make objclean
