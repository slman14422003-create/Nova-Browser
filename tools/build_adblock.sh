#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_LATEST_HOME:-}}"
if [ -z "$NDK" ]; then
  NDK="$(ls -d "$ANDROID_HOME"/ndk/* | sort -V | tail -1)"
fi
BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"

rustup update stable --no-self-update
rustup target add --toolchain stable aarch64-linux-android armv7-linux-androideabi

export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$BIN/aarch64-linux-android31-clang"
export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER="$BIN/armv7a-linux-androideabi31-clang"
export CC_aarch64_linux_android="$CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER"
export CC_armv7_linux_androideabi="$CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER"
export AR_aarch64_linux_android="$BIN/llvm-ar"
export AR_armv7_linux_androideabi="$BIN/llvm-ar"
export RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"

build() {
  cargo +stable build --release --manifest-path "$ROOT/rust/nova-adblock/Cargo.toml" --target "$1"
  mkdir -p "$ROOT/app/src/main/jniLibs/$2"
  cp "$ROOT/rust/nova-adblock/target/$1/release/libnova_adblock.so" "$ROOT/app/src/main/jniLibs/$2/"
}

build aarch64-linux-android arm64-v8a
build armv7-linux-androideabi armeabi-v7a

mkdir -p "$ROOT/app/src/main/assets/filters"
fetch() {
  curl -fsSL --retry 3 --max-time 90 -o "$ROOT/app/src/main/assets/filters/$1" "$2"
}
fetch easylist.txt https://easylist.to/easylist/easylist.txt
fetch easyprivacy.txt https://easylist.to/easylist/easyprivacy.txt
fetch liste_ar.txt https://easylist-downloads.adblockplus.org/Liste_AR.txt
