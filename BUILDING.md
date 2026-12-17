# Build (Linux)

Butuh: git, curl, python3 + pip, g++, cmake, pkg-config, SDL2 dev, FFmpeg dev (libavcodec, libavutil, libswscale).

```bash
bash setup.sh /path/LegoBatman.iso
```

OpenGL ES di Linux: tambah `-DHMH_GLES=ON` pada cmake di `work/`.

# Build APK (arm64)

Jalankan `setup.sh` dulu, lalu siapkan:

- Android NDK (yang dites: r30 build komunitas HomuHomu833; NDK resmi belum dites)
- `android.jar` API 34
- SDL 2.30.9: source + hasil `cmake --install` untuk arm64
- FFmpeg 6.1.2 statis: `--enable-pic --disable-everything --disable-iconv --enable-swscale --enable-decoder=atrac3,atrac3p,h264,aac --enable-parser=h264`
- aapt, apksigner, zipalign, dalvik-exchange, JDK 17

```bash
export NDK=... ANDROID_JAR=... SDL_PREFIX=... SDL_SRC=... FF_PREFIX=...
bash android/build_apk.sh
```

Hasil: `android/out/LegoBM.apk`. APK berisi kode hasil recompile, jangan dibagikan.
