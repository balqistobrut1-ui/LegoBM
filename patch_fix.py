#!/usr/bin/env python3
"""Perbaikan audio, grafis Android, dan pemasangan cheat. Jalankan setelah patch_android.py."""
import pathlib
import shutil
import sys

root = pathlib.Path(sys.argv[1])
here = pathlib.Path(__file__).resolve().parent


def sub(file, old, new):
    p = root / file
    s = p.read_text()
    assert old in s, f"teks tidak ketemu di {file}: {old}"
    p.write_text(s.replace(old, new, 1))


# --- musik: sceAtracGetAtracID + sceAtracSetData ---
au = "runtime/src/hle_audio.cpp"
sub(au, "u32 size, const char *what) {", "u32 size, const char *what, int want = -1) {")
sub(au, "int id = -1;\n\tfor", "int id = want;\n\tif (want < 0) for")
sub(au, "\tRET(id);\n}", "\tRET(want < 0 ? id : 0);\n}")
sub(au, "HLE(sceAtrac3plus, sceAtracReleaseAtracID) {", """HLE(sceAtrac3plus, sceAtracGetAtracID) {
	for (int i = 0; i < 6; i++)
		if (!s_atrac[i].used) { s_atrac[i].used = true; RET(i); return; }
	RET(ATRAC_NO_ID);
}
HLE(sceAtrac3plus, sceAtracSetData) {
	if (!atrac_get(ARG(0))) { RET(ATRAC_BAD_ID); return; }
	int id = (int)ARG(0);
	atrac_set_data(c, ARG(1), ARG(2), ARG(2), "AtracSetData", id);
	s_atrac[id].used = true;
}

HLE(sceAtrac3plus, sceAtracReleaseAtracID) {""")

# --- Android hanya boleh satu window: konteks GE pakai EGL pbuffer ---
ge = "runtime/src/ge_gl.cpp"
p = root / ge
s = p.read_text()
s = s.replace("static bool g_emulateDepthClamp;", """static bool g_emulateDepthClamp;
#ifdef HMH_EGL
#include <EGL/egl.h>
#include <EGL/eglext.h>
static EGLDisplay s_dpy;
static EGLSurface s_geSurf;
static EGLContext s_geEgl;
#endif
#ifdef __ANDROID__
#include <SDL2/SDL_syswm.h>
#endif""", 1)
s = s.replace("if (SDL_GL_MakeCurrent(g_geWin, g_geCtx) != 0) {", """#ifdef HMH_EGL
	if (!eglMakeCurrent(s_dpy, s_geSurf, s_geSurf, s_geEgl)) {
#else
	if (SDL_GL_MakeCurrent(g_geWin, g_geCtx) != 0) {
#endif""", 1)
a = s.index('\tg_geWin = SDL_CreateWindow("hmh-ge"')
b = s.index("\tSDL_GL_MakeCurrent(win, nullptr);", a)
egl = """#ifdef HMH_EGL
	s_dpy = eglGetCurrentDisplay();
	const EGLint want[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
	                       EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_NONE};
	const EGLint ver[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE}, one[] = {EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE};
	EGLConfig cfg;
	EGLint n = 0;
	if (!eglChooseConfig(s_dpy, want, &cfg, 1, &n) || n < 1) { rt_log_error("GL: no EGL config"); return false; }
	s_geEgl = eglCreateContext(s_dpy, cfg, eglGetCurrentContext(), ver);
	s_geSurf = eglCreatePbufferSurface(s_dpy, cfg, one);
	if (s_geEgl == EGL_NO_CONTEXT || s_geSurf == EGL_NO_SURFACE) {
		rt_log_error("GL: cannot create the GE context: EGL %x", eglGetError());
		return false;
	}
#else
"""
s = s[:a] + egl + s[a:b] + "#endif\n" + s[b:]
# surface Android dibuat ulang setelah app ke background
s = s.replace("\t\t\tSDL_GL_SwapWindow(g_win);", """#ifdef __ANDROID__
			{
				static void *last;
				SDL_SysWMinfo wm;
				SDL_VERSION(&wm.version);
				void *now = SDL_GetWindowWMInfo(g_win, &wm) ? (void *)wm.info.android.surface : nullptr;
				if (now && now != last) {
					SDL_GL_MakeCurrent(g_win, nullptr);
					SDL_GL_MakeCurrent(g_win, g_presentCtx);
					last = now;
				}
			}
#endif
			SDL_GL_SwapWindow(g_win);""", 1)
p.write_text(s)
sub("CMakeLists.txt", "add_compile_definitions(HMH_GLES)", """add_compile_definitions(HMH_GLES)
  if(HMH_EGL)
    add_compile_definitions(HMH_EGL)
    link_libraries(EGL)
  endif()""")

# --- sensor sidik jari terbaca sebagai gamepad ---
hd = "runtime/src/hle_display.cpp"
sub(hd, "if (!SDL_IsGameController(index)) return;", """if (!SDL_IsGameController(index)) return;
	if (const char *nm = SDL_GameControllerNameForIndex(index))
		if (strstr(nm, "uinput") || strstr(nm, "fpc")) return;""")

# --- cheat: dipanggil tiap vblank ---
shutil.copy(here / "native/cheats.cpp", root / "runtime/src/cheats.cpp")
sub(hd, "void display_on_vblank() {\n\ts_vcount++;", "void cheats_tick();\nvoid display_on_vblank() {\n\ts_vcount++;\n\tcheats_tick();")
sub("CMakeLists.txt", "runtime/src/platform.cpp\n", "runtime/src/platform.cpp\n  runtime/src/cheats.cpp\n")

# --- Android: resolusi internal 2x supaya ringan di GPU kelas menengah ---
mn = root / "runtime/src/main.cpp"
mn.write_text(mn.read_text().replace("g_settings.fullscreen = true;", "g_settings.fullscreen = true;\n\tg_settings.renderScale = 2;"))

# --- musik putus: GetRemainFrame harus melaporkan sisa di buffer, bukan sisa lagu ---
p = root / au
s = p.read_text()
a = s.index("HLE(sceAtrac3plus, sceAtracGetRemainFrame) {")
b = s.index("\n}\n", a) + 3
s = s[:a] + """HLE(sceAtrac3plus, sceAtracGetRemainFrame) {
	Atrac *a = atrac_get(ARG(0));
	if (!a) { RET(ATRAC_BAD_ID); return; }
	if (ARG(1)) SW(ARG(1), (u32)remain_frames(*a));
	RET(0);
}
""" + s[b:]
p.write_text(s)
