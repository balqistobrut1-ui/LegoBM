#!/usr/bin/env python3
"""Perbaikan runtime yang dibutuhkan LEGO Batman."""
import pathlib
import re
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


def sub(file, old, new, count=1):
    p = root / file
    s = p.read_text()
    assert old in s, f"teks tidak ketemu di {file}: {old}"
    p.write_text(s.replace(old, new, count))


# --- OpenGL ES 3.0 (Android) ---
sub("CMakeLists.txt", "set(CMAKE_CXX_STANDARD 20)",
    "option(HMH_GLES \"Render with OpenGL ES 3.0\" OFF)\nif(ANDROID OR HMH_GLES)\n  add_compile_definitions(HMH_GLES)\nendif()\nset(CMAKE_CXX_STANDARD 20)")
sub("runtime/src/gl_funcs.h", "#include <GL/glcorearb.h>",
    "#ifdef HMH_GLES\n#include <GLES3/gl32.h>\n#include <GLES2/gl2ext.h>\n#else\n#include <GL/glcorearb.h>\n#endif")
# dua fungsi desktop yang dimuat tapi tidak pernah dipakai
for f, pat in (("runtime/src/gl_funcs.h", r".*(glClearDepth\)|glGetTexImage\)).*\n"),
               ("runtime/src/gl_aliases.h", r".*(glClearDepth|glGetTexImage) .*\n")):
    p = root / f
    s = re.sub(pat, "", p.read_text())
    # baris sebelum glGetTexImage jadi baris terakhir macro
    s = s.replace("X(PFNGLFINISHPROC, glFinish) \\\n", "X(PFNGLFINISHPROC, glFinish)\n")
    p.write_text(s)

ge = "runtime/src/ge_gl.cpp"
sub(ge, "const char *GE_VS", """#ifdef HMH_GLES
#define GLSL_VER "#version 300 es\\n"
#define GLSL_PREC "precision highp float;\\nprecision highp int;\\nprecision highp sampler2D;\\n"
#else
#define GLSL_VER "#version 330 core\\n"
#define GLSL_PREC ""
#endif
static bool g_emulateDepthClamp;

const char *GE_VS""")
s = (root / ge).read_text()
s = s.replace('R"(#version 330 core\n', 'GLSL_VER GLSL_PREC R"(')
(root / ge).write_text(s)
sub(ge, "vFog = aFog; }", "vFog = aFog;\n#ifdef EMU_CLAMP\ngl_Position.z = clamp(gl_Position.z, -gl_Position.w, gl_Position.w);\n#endif\n}")
sub(ge, 'GLSL_VER GLSL_PREC R"(layout(location = 0)', 'R"(layout(location = 0)')
sub(ge, 'std::string("#version 330 core\\n") +', 'std::string(GLSL_VER) +')
sub(ge, ': "") + GE_FS;', ''': "") + GLSL_PREC + GE_FS;
#ifdef HMH_GLES
	g_emulateDepthClamp = !has_extension("GL_EXT_depth_clamp");
#endif
	std::string vs = std::string(GLSL_VER) + (g_emulateDepthClamp ? "#define EMU_CLAMP 1\\n" : "") + GLSL_PREC + GE_VS;''')
sub(ge, "G.prog = link(GE_VS, fs);", "G.prog = link(vs.c_str(), fs);")
sub(ge, "glEnable(GL_DEPTH_CLAMP);", "if (!g_emulateDepthClamp) glEnable(0x864F);   // DEPTH_CLAMP")

hd = "runtime/src/hle_display.cpp"
sub(hd, "SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);", """SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
#ifdef HMH_GLES
		SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 0);
		SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
#else""")
sub(hd, "SDL_GL_CONTEXT_PROFILE_CORE);", "SDL_GL_CONTEXT_PROFILE_CORE);\n#endif")
sub(hd, "Half-Minute Hero (recompiled)", "LEGO Batman (recompiled)")
