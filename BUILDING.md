# Build (Linux)

Butuh: git, curl, python3 + pip, g++, cmake, pkg-config, SDL2 dev, FFmpeg dev (libavcodec, libavutil, libswscale).

```bash
sudo apt install git curl g++ cmake pkg-config python3-pip libsdl2-dev libavcodec-dev libavutil-dev libswscale-dev
bash setup.sh /path/LegoBatman.iso
```

## Varian OpenGL ES (renderer yang dipakai Android)

Setelah `setup.sh` (butuh libgles-dev dan libegl-dev):

```bash
cd work
cmake -S . -B build/es -DHMH_GLES=ON -DCMAKE_BUILD_TYPE=Release -DHMH_NATIVE_ARCH=OFF
cmake --build build/es
build/es/hmh --iso iso/lbm.iso
```

Build Android belum tersedia.
