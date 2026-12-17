#!/usr/bin/env python3
"""Penyesuaian runtime untuk Android. Jalankan sekali, setelah patch.py."""
import pathlib
import sys

root = pathlib.Path(sys.argv[1])


def sub(file, old, new):
    p = root / file
    s = p.read_text()
    assert old in s, f"teks tidak ketemu di {file}: {old}"
    p.write_text(s.replace(old, new, 1))


# bionic tidak punya ucontext: context switch AArch64 sendiri
pf = root / "runtime/src/platform.cpp"
s = pf.read_text()
a = s.index("struct Fiber {\n\tucontext_t uc;")
b = s.index("void platform_set_thread_name", a)
fiber = r'''#ifdef __aarch64__
extern "C" void hmh_switch(void **save_sp, void *load_sp);
asm(R"(
.text
.global hmh_switch
.hidden hmh_switch
hmh_switch:
  sub sp, sp, #160
  stp x19, x20, [sp, #0]
  stp x21, x22, [sp, #16]
  stp x23, x24, [sp, #32]
  stp x25, x26, [sp, #48]
  stp x27, x28, [sp, #64]
  stp x29, x30, [sp, #80]
  stp d8, d9, [sp, #96]
  stp d10, d11, [sp, #112]
  stp d12, d13, [sp, #128]
  stp d14, d15, [sp, #144]
  mov x9, sp
  str x9, [x0]
  mov sp, x1
  ldp x19, x20, [sp, #0]
  ldp x21, x22, [sp, #16]
  ldp x23, x24, [sp, #32]
  ldp x25, x26, [sp, #48]
  ldp x27, x28, [sp, #64]
  ldp x29, x30, [sp, #80]
  ldp d8, d9, [sp, #96]
  ldp d10, d11, [sp, #112]
  ldp d12, d13, [sp, #128]
  ldp d14, d15, [sp, #144]
  add sp, sp, #160
  ret
)");
struct Fiber { void *sp = nullptr; void *stack = nullptr; size_t stackSize = 0; };
Fiber *fiber_init_thread() { return new Fiber(); }
Fiber *fiber_create(void (*fn)(), size_t stackSize) {
	Fiber *f = new Fiber();
	f->stack = mmap(nullptr, stackSize, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
	if (f->stack == MAP_FAILED) { perror("mmap fiber stack"); exit(1); }
	f->stackSize = stackSize;
	uintptr_t top = ((uintptr_t)f->stack + stackSize) & ~(uintptr_t)15;
	void **regs = (void **)(top - 160);   // mmap: sudah nol
	regs[11] = (void *)fn;                // x30
	f->sp = regs;
	return f;
}
void fiber_destroy(Fiber *f) { if (!f) return; if (f->stack) munmap(f->stack, f->stackSize); delete f; }
void fiber_switch(Fiber *from, Fiber *to) { hmh_switch(&from->sp, to->sp); }
'''
s = s[:a] + fiber + "#else\n" + s[a:b] + "#endif\n\n" + s[b:]
s = s.replace("#include <ucontext.h>", "#ifndef __aarch64__\n#include <ucontext.h>\n#endif")
pf.write_text(s)

mn = "runtime/src/main.cpp"
sub(mn, '#include "kernel.h"', '#ifdef __ANDROID__\n#include <SDL2/SDL.h>\n#include <unistd.h>\n#endif\n#include "kernel.h"')
sub(mn, "\tplatform_init();\n\tbool headless", """#ifdef __ANDROID__
	if (chdir(SDL_AndroidGetExternalStoragePath()) != 0) return 1;
#endif
	platform_init();
	bool headless""")
sub(mn, 'settings_load("hmh.ini");', """settings_load("hmh.ini");
#ifdef __ANDROID__
	SDL_SetHint(SDL_HINT_ORIENTATIONS, "LandscapeLeft LandscapeRight");
	g_settings.fullscreen = true;
#endif""")
