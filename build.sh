#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-/root/android-sdk}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
NDK="${ANDROID_NDK_HOME:-$SDK/ndk/26.3.11579264}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
ENGINE="${RIME_ENGINE_DIR:-../rime-physics-engine}"
OUT=build
APK_NAME=RimeBreakout3D.apk
NDK_TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
export ANDROID_NDK_HOME="$NDK"

rm -rf "$OUT/classes" "$OUT/dex" "$OUT/gen" "$OUT/res.zip" "$OUT/base.apk" "$OUT/unaligned.apk" "$OUT/aligned.apk" "$OUT/native"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/gen" "$OUT/native/arm64-v8a" "$OUT/native/x86_64"

find app/src/main/java -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -classpath "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt"

"$BT/d8" --release --lib "$PLATFORM" --min-api 24 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

# 交叉编译 Rust 游戏核心（librime_game.so，含物理内核与 C JNI 桥）
( cd core-rs && \
  CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_TC/bin/aarch64-linux-android24-clang" cargo build --release --target aarch64-linux-android && \
  CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$NDK_TC/bin/x86_64-linux-android24-clang" cargo build --release --target x86_64-linux-android )

"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLATFORM" --manifest app/src/main/AndroidManifest.xml -R "$OUT/res.zip" --auto-add-overlay -A app/src/main/assets --java "$OUT/gen" --min-sdk-version 24 --target-sdk-version 34 --version-code 55 --version-name 6.6.1

VK_FLAGS="-O2 -fPIC -shared -std=c++17 -static-libstdc++ -Iapp/src/main/cpp app/src/main/cpp/vulkan_renderer.cpp -lvulkan -landroid -llog -lm -Wl,--exclude-libs,ALL -Wl,-s"
"$TC/bin/aarch64-linux-android24-clang++" $VK_FLAGS -o "$OUT/native/arm64-v8a/libgame_vk.so"
"$TC/bin/x86_64-linux-android24-clang++" $VK_FLAGS -o "$OUT/native/x86_64/libgame_vk.so"

python3 - "$OUT" "$ENGINE" <<'PY'
import sys, zipfile, os
out, engine = sys.argv[1], sys.argv[2]
base = os.path.join(out, 'base.apk')
dst = os.path.join(out, 'unaligned.apk')
with zipfile.ZipFile(base, 'r') as zin, zipfile.ZipFile(dst, 'w') as zout:
    for item in zin.infolist():
        data = zin.read(item.filename)
        zi = zipfile.ZipInfo(item.filename, date_time=item.date_time)
        zi.compress_type = item.compress_type
        zi.external_attr = item.external_attr
        zout.writestr(zi, data)
    def add(path, arc):
        zi = zipfile.ZipInfo(arc, date_time=(2026, 1, 1, 0, 0, 0))
        zi.compress_type = zipfile.ZIP_DEFLATED
        zi.external_attr = 0o644 << 16
        with open(path, 'rb') as f:
            zout.writestr(zi, f.read())
    add(os.path.join(out, 'dex', 'classes.dex'), 'classes.dex')
    for abi in ('arm64-v8a', 'x86_64'):
        add(os.path.join(engine, 'build', 'android', abi, 'librime_jni.so'), 'lib/%s/librime_jni.so' % abi)
        rust_triple = 'aarch64-linux-android' if abi == 'arm64-v8a' else 'x86_64-linux-android'
        add(os.path.join('core-rs', 'target', rust_triple, 'release', 'librime_game.so'), 'lib/%s/librime_game.so' % abi)
        add(os.path.join(out, 'native', abi, 'libgame_vk.so'), 'lib/%s/libgame_vk.so' % abi)
PY

"$BT/zipalign" -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

KS="$OUT/release.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias rime -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass rimebreakout -keypass rimebreakout \
    -dname "CN=Rime Breakout 3D, OU=Games, O=Rime, L=Shenzhen, S=Guangdong, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:rimebreakout --key-pass pass:rimebreakout --out "$APK_NAME" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$APK_NAME" | head -4
ls -la "$APK_NAME"
