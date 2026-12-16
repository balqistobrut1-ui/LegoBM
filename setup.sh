#!/usr/bin/env bash
# Recompile LEGO Batman PSP (ULUS-10380) dari ISO milikmu. Saat ini: build Linux.
set -euo pipefail
ISO="$(realpath "${1:?pakai: bash setup.sh /path/LegoBatman.iso}")"
HERE="$(cd "$(dirname "$0")" && pwd)"
W="$HERE/work"
if [ ! -d "$W" ]; then
  git clone https://github.com/highcmd/half-minute-hero-psp-recomp "$W"
  git -C "$W" checkout -q 001835f02b64e88b65dda0f42c3efcd3c8ac55cb
  curl -fsSLo "$W/runtime/vfpu/shim/sse2neon.h" https://raw.githubusercontent.com/DLTcollab/sse2neon/v1.8.0/sse2neon.h
  python3 "$HERE/patch.py" "$W"
fi
python3 -m pip install -q --break-system-packages -r "$W/requirements.txt" pycdlib
mkdir -p "$W/extracted/PSP_GAME/SYSDIR" "$W/iso"
ln -sf "$ISO" "$W/iso/lbm.iso"
python3 - "$ISO" "$W/extracted/PSP_GAME/SYSDIR/BOOT.BIN" <<'PY'
import sys, pycdlib
c = pycdlib.PyCdlib()
c.open(sys.argv[1])
c.get_file_from_iso(sys.argv[2], iso_path='/PSP_GAME/SYSDIR/BOOT.BIN')
c.close()
PY
cd "$W"
python3 tools/analyze.py
python3 tools/recomp.py
cmake -S . -B build/lbm -DCMAKE_BUILD_TYPE=Release -DCMAKE_CXX_FLAGS_RELEASE=-DNDEBUG -DHMH_NATIVE_ARCH=OFF
cmake --build build/lbm -j"$(nproc)"
echo "Jalankan: cd $W && build/lbm/hmh --iso iso/lbm.iso"
