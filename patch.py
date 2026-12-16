#!/usr/bin/env python3
"""Perbaikan runtime yang dibutuhkan LEGO Batman."""
import pathlib
import sys

root = pathlib.Path(sys.argv[1])


def before(file, anchor, new):
    p = root / file
    s = p.read_text()
    assert anchor in s, f"anchor tidak ketemu di {file}: {anchor}"
    p.write_text(s.replace(anchor, new + anchor, 1))


before("runtime/src/kernel_thread.cpp", "struct Alarm {", """HLE(ThreadManForUser, sceKernelTryAllocateFpl) {
    auto it = s_fpls.find((int)ARG(0));
    if (it == s_fpls.end()) { RET(SCE_KERNEL_ERROR_UNKNOWN_FPLID); return; }
    RET(fpl_try(it->second, ARG(1)) ? 0 : SCE_KERNEL_ERROR_NO_MEMORY);
}

""")

before("runtime/src/hle_io.cpp", "HLE(IoFileMgrForUser, sceIoReadAsync) {", """HLE(IoFileMgrForUser, sceIoLseekAsync) {
    auto it = s_files.find((int)ARG(0));
    if (it == s_files.end() || !it->second.f) { RET(SCE_ERROR_ERRNO_BAD_FD); return; }
    hle_sceIoLseek(c);
    it->second.asyncResult = (s64)(((u64)c->r[3] << 32) | c->r[2]);
    it->second.asyncPending = true;
    RET(0);
}

""")

# daftar callback Memory Stick: langsung laporkan stick terpasang
before("runtime/src/hle_io.cpp", "case 0x02425818:", """case 0x02415821:
            if (ARG(2) && gvalid(ARG(2))) kernel_notify_callback(LW(ARG(2)), 1);
            RET(0);
            return;
        """)

# build ARM64: intrinsik SSE diterjemahkan ke NEON
(root / "runtime/vfpu/shim/Common/Math/SIMDHeaders.h").write_text("""#pragma once
#ifdef __aarch64__
#include "../../sse2neon.h"
#else
#include <immintrin.h>
#endif
""")
