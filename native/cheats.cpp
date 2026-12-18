// Cheat engine LEGO Batman US (ULUS-10380) + pengaturan + FPS.
// Cheat: string '0'/'1' di cheats.txt (satu karakter per cheat, urutan = CHEATS di GameActivity.java).
// Extras bawaan game: tabel status 28 byte/entri di 0x08B35C64, bit 0 = ON.
// Peta entri diverifikasi dari tabel nama di image game dan kode CWCheat publik.
#include <cstdio>
#include <cstring>
#include "kernel.h"

extern u64 g_frames_finished;
static bool g_stretch;
extern "C" bool hmh_stretch() { return g_stretch; }

static void poke(u32 addr, u32 val, int bytes) {
	if (gvalid(addr)) memcpy(gptr(addr), &val, bytes);
}
static void extra(int k, bool on) { poke(0x08B35C64 + 28 * k, on, 1); }

// cheat -> entri extras (-1 = bukan extra)
static const signed char EXTRA[24] = {19, 17, 18, 16, 15, 10, 5, 6, 7, 8, 9, 12, 13, 11, 0, 1, 2, 3, -1, -1, -1, -1, -1, -1};

void cheats_tick() {
	static char cur[32], prev[32];
	static unsigned frame;
	static u64 lastF;
	if (frame % 30 == 0) {
		char b[32] = {};
		if (FILE *f = fopen("cheats.txt", "r")) { if (!fgets(b, sizeof b, f)) b[0] = 0; fclose(f); }
		for (int i = 0; i < 24; i++) cur[i] = b[i] == '1';
	}
	if (frame++ % 60 == 0) {   // FPS game = jumlah frame GE per detik
		if (FILE *f = fopen("perf.txt", "w")) { fprintf(f, "%llu", (unsigned long long)(g_frames_finished - lastF)); fclose(f); }
		lastF = g_frames_finished;
	}
	for (int i = 0; i < 24; i++) {
		if (EXTRA[i] >= 0 && (cur[i] || prev[i])) extra(EXTRA[i], cur[i]);
		prev[i] = cur[i];
	}
	if (rt_time_us() < 15000000) return;   // data save di heap baru siap setelah boot
	static const u16 chars[] = {0x3EB4,0x3EB5,0x3EB6,0x3EB8,0x3EB9,0x3EBB,0x3EBC,0x3EBD,0x3EBE,0x3EBF,0x3EC0,0x3EC1,0x3EC2,0x3EC3,
		0x3EC4,0x3EC5,0x3EC6,0x3EC7,0x3EC8,0x3EC9,0x3ECA,0x3ECC,0x3ECD,0x3ECE,0x3ECF,0x3ED5,0x3EDD,0x3EDF,0x3EE1,0x3EE4,0x3EE6,0x3EE7,
		0x3EE8,0x3EEA,0x3EEB,0x3EEC,0x3EED,0x3EEE,0x3EEF,0x3EF1,0x3EF4,0x3EF6,0x3EF7,0x3EF8,0x3EFA,0x3EFD,0x3EFE};
	static const u16 cars[] = {0x3F52,0x3F74,0x3F7A,0x3F7F,0x3F81,0x3F85,0x3F86,0x3FB5,0x3FC1,0x3FC3,0x3FC4,0x3FC6,0x3FCA,0x3FCC,
		0x3FCD,0x3FCE,0x3FCF,0x3FD0,0x3FD1,0x3FD2,0x3FD3,0x3FD5,0x3FD6};
	if (cur[18]) poke(0x08D63DC0, 999999999, 4);                 // stud total
	if (cur[19]) poke(0x08BC2000, 999999999, 4);                 // stud level
	if (cur[20]) for (u16 a : chars) poke(0x08D60000 + a, 3, 1);
	if (cur[21]) for (u16 a : cars) poke(0x08D60000 + a, 3, 1);
	if (cur[22]) poke(0x08D63FFC, 0xFF, 1);                      // suit
	if (cur[23]) poke(0x08D6EC94, 99, 1);                        // potongan attract suit
}

// settings.txt: scale=N, stretch=0/1 (dibaca saat start)
void settings_from_file(int *scale) {
	if (FILE *f = fopen("settings.txt", "r")) {
		char k[16];
		int v;
		while (fscanf(f, "%15[a-z]=%d\n", k, &v) == 2) {
			if (!strcmp(k, "scale") && v >= 1 && v <= 4) *scale = v;
			if (!strcmp(k, "stretch")) g_stretch = v != 0;
		}
		fclose(f);
	}
}
