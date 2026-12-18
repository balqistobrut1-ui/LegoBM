#!/usr/bin/env python3
"""Pembatas frame, audio, pengaturan dan opsi layar. Jalankan setelah patch_fix.py."""
import pathlib
import sys

root = pathlib.Path(sys.argv[1])
hd = "runtime/src/hle_display.cpp"
au = "runtime/src/hle_audio.cpp"
mn = "runtime/src/main.cpp"
ge = "runtime/src/ge_gl.cpp"


def sub(file, old, new):
    p = root / file
    s = p.read_text()
    assert old in s, f"teks tidak ketemu di {file}: {old}"
    p.write_text(s.replace(old, new, 1))


# --- pembatas frame: sceDisplayWaitVblankStartCB tadinya kosong, game jalan tanpa rem di menu ---
sub(hd, "HLE(sceDisplay, sceDisplayWaitVblankStart) {", """static u32 s_lastFrameV;
void frame_limit() {   // loop utama game dikunci maks 30 FPS (2 vblank per frame)
	while ((int)(s_vcount - s_lastFrameV) < 2) kernel_wait(WAIT_VBLANK, 0, 0, true);
	s_lastFrameV = s_vcount;
}
HLE(sceDisplay, sceDisplayWaitVblankStartCB) { frame_limit(); RET(0); }

HLE(sceDisplay, sceDisplayWaitVblankStart) {""")
sub("runtime/src/kernel_thread.cpp", "HLE(ThreadManForUser, sceKernelDelayThreadCB) {", """void frame_limit();
HLE(ThreadManForUser, sceKernelDelayThreadCB) {
	if (c->r[31] >= 0x896CEE4 && c->r[31] <= 0x896CF90) { frame_limit(); RET(0); return; }""")

# --- audio: cadangan lebih besar supaya tidak putus-putus saat frame berat ---
sub(au, "LATENCY = 2048;", "LATENCY = 3072;")
sub(au, "s_read_frame < now - 4096 || s_read_frame > now + 4096", "s_read_frame < now - 8192 || s_read_frame > now + 8192")
sub(au, "want.samples = 1024;", "want.samples = 512;")

# --- Android: log minimal, prioritas thread, pengaturan dari file, layar penuh opsional ---
sub(mn, "g_settings.renderScale = 2;", """g_settings.renderScale = 2;
	{ extern void settings_from_file(int *); settings_from_file(&g_settings.renderScale); }
	SDL_SetThreadPriority(SDL_THREAD_PRIORITY_TIME_CRITICAL);""")
sub(mn, "if (chdir(SDL_AndroidGetExternalStoragePath()) != 0) return 1;", "if (chdir(SDL_AndroidGetExternalStoragePath()) != 0) return 1;\n\tsetenv(\"HMH_LOG\", \"rt\", 0);")
sub(ge, "glViewport((dw - vw) / 2, (dh - vh) / 2, vw, vh);", "{ if (hmh_stretch()) { vw = dw; vh = dh; } }\n\t\t\tglViewport((dw - vw) / 2, (dh - vh) / 2, vw, vh);")
sub(ge, "static bool g_emulateDepthClamp;", 'extern "C" bool hmh_stretch();\nstatic bool g_emulateDepthClamp;')
