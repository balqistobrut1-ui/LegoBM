#!/usr/bin/env bash
# Butuh: $NDK, $ANDROID_JAR, $SDL_PREFIX (SDL2 terpasang), $SDL_SRC, $FF_PREFIX; setup.sh sudah dijalankan.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"; W="$HERE/../work"; O="$HERE/out"
grep -q hmh_switch "$W/runtime/src/platform.cpp" || python3 "$HERE/../patch_android.py" "$W"
grep -q cheats_tick "$W/runtime/src/hle_display.cpp" || python3 "$HERE/../patch_fix.py" "$W"
grep -q frame_limit "$W/runtime/src/hle_display.cpp" || python3 "$HERE/../patch_perf.py" "$W"
cmake -S "$HERE" -B "$O/native" -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release -DSDL_PREFIX="$SDL_PREFIX" -DFF_PREFIX="$FF_PREFIX"
cmake --build "$O/native" -j"$(nproc)"
rm -rf "$O/apk" "$O/sdljava" "$O/classes"; mkdir -p "$O/apk/lib/arm64-v8a" "$O/apk/assets" "$O/classes"
cp "$O/native/libmain.so" "$SDL_PREFIX/lib/libSDL2.so" "$O/apk/lib/arm64-v8a/"
"$NDK"/toolchains/llvm/prebuilt/*/bin/llvm-strip "$O"/apk/lib/arm64-v8a/*.so
cp "$W/build/gen/image.bin" "$O/apk/assets/"; cp -r "$W/runtime/assets/vfpu" "$O/apk/assets/"
cp -r "$SDL_SRC/android-project/app/src/main/java" "$O/sdljava"
python3 "$HERE/nolambda.py" "$O/sdljava"
javac -nowarn -encoding utf-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$O/classes" \
  $(find "$O/sdljava" "$HERE/java" -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output="$O/apk/classes.dex" "$O/classes"
# logo pribadi (tidak di-commit): android/logo.jpg
MF="$O/AndroidManifest.xml"; cp "$HERE/AndroidManifest.xml" "$MF"; RES=()
if [ -f "$HERE/logo.jpg" ]; then
  python3 "$HERE/make_icon.py" "$HERE/logo.jpg" "$O"; RES=(-S "$O/res")
else
  sed -i 's# android:icon="@mipmap/ic_launcher"##' "$MF"
fi
aapt package -f -M "$MF" "${RES[@]}" -I "$ANDROID_JAR" -A "$O/apk/assets" -F "$O/unsigned.apk"
(cd "$O/apk" && aapt add "$O/unsigned.apk" classes.dex lib/arm64-v8a/*.so >/dev/null)
zipalign -f 4 "$O/unsigned.apk" "$O/aligned.apk"
[ -f "$HERE/debug.keystore" ] || keytool -genkeypair -keystore "$HERE/debug.keystore" -storepass android -keypass android \
  -alias key -keyalg RSA -validity 10000 -dname CN=LegoBM
apksigner sign --ks "$HERE/debug.keystore" --ks-pass pass:android --out "$O/LegoBM.apk" "$O/aligned.apk"
ls -l "$O/LegoBM.apk"
