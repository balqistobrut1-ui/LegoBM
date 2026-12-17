// Cheat engine LEGO Batman US (ULUS-10380). Alamat dari daftar CWCheat publik.
// Bit aktif dibaca dari "cheats.txt" (ditulis menu in-game).
#include <cstdio>
#include <cstring>
#include "kernel.h"

static void poke(u32 addr, u32 val, int bytes) {
	if (gvalid(addr)) memcpy(gptr(addr), &val, bytes);
}

void cheats_tick() {
	static unsigned flags, frame;
	if (frame++ % 30 == 0) {
		unsigned v = 0;
		if (FILE *f = fopen("cheats.txt", "r")) {
			if (fscanf(f, "%u", &v) != 1) v = 0;
			fclose(f);
		}
		if (v != flags) rt_log(LOG_RT, "cheats: %02x", v);
		flags = v;
	}
	if (!flags || rt_time_us() < 15000000) return;   // tunggu data game siap
	static const u16 chars[] = {0x3EB4,0x3EB5,0x3EB6,0x3EB8,0x3EB9,0x3EBB,0x3EBC,0x3EBD,0x3EBE,0x3EBF,0x3EC0,0x3EC1,0x3EC2,0x3EC3,
		0x3EC4,0x3EC5,0x3EC6,0x3EC7,0x3EC8,0x3EC9,0x3ECA,0x3ECC,0x3ECD,0x3ECE,0x3ECF,0x3ED5,0x3EDD,0x3EDF,0x3EE1,0x3EE4,0x3EE6,0x3EE7,
		0x3EE8,0x3EEA,0x3EEB,0x3EEC,0x3EED,0x3EEE,0x3EEF,0x3EF1,0x3EF4,0x3EF6,0x3EF7,0x3EF8,0x3EFA,0x3EFD,0x3EFE};
	static const u16 cars[] = {0x3F52,0x3F74,0x3F7A,0x3F7F,0x3F81,0x3F85,0x3F86,0x3FB5,0x3FC1,0x3FC3,0x3FC4,0x3FC6,0x3FCA,0x3FCC,
		0x3FCD,0x3FCE,0x3FCF,0x3FD0,0x3FD1,0x3FD2,0x3FD3,0x3FD5,0x3FD6};
	if (flags & 1) poke(0x08D63DC0, 999999999, 4);                 // stud total
	if (flags & 2) poke(0x08BC2000, 999999999, 4);                 // stud level
	if (flags & 4) for (u16 a : chars) poke(0x08D60000 + a, 3, 1);
	if (flags & 8) for (u16 a : cars) poke(0x08D60000 + a, 3, 1);
	if (flags & 16) poke(0x08D63FFC, 0xFF, 1);                     // suit
	if (flags & 32) { poke(0x08D63D88, ~0u, 4); poke(0x08D63DA8, ~0u, 4); }  // extras
	if (flags & 64) poke(0x08D6EC94, 99, 1);                       // potongan attract suit
}
