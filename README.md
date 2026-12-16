# LegoBM

Port native LEGO Batman: The Videogame (PSP, ULUS-10380) lewat **static recompilation**: kode MIPS game diterjemahkan ke C++ lalu di-compile. Bukan PPSSPP. Target akhir: APK Android.

Repo ini tidak berisi ISO, aset, atau kode hasil recompile. Semua itu dibuat lokal dari dump game milikmu dan jangan di-commit.

## Status (16 Des 2026)

| Bagian | Status |
|---|---|
| Recompile BOOT.BIN | 8308 fungsi, 0 instruksi gagal |
| Build Linux x86-64 | Jalan: menu utama, New Game, cutscene intro |
| Renderer OpenGL ES 3.0 | Jalan di Linux/Mesa sampai cutscene, belum dites di GPU HP |
| Compile ARM64 (kode game + runtime) | Lolos compile (sebelum perubahan GLES), belum di-link atau dites di HP |
| Gameplay level, audio, save/load | Belum dites |
| Proyek Android, APK | Belum ada (butuh Android NDK) |
| Kontrol sentuh, menu cheat, ESP | Belum |

Basis: [half-minute-hero-psp-recomp](https://github.com/highcmd/half-minute-hero-psp-recomp) (GPL-3.0-or-later), dengan komponen dari PPSSPP.

Lihat [BUILDING.md](BUILDING.md).
