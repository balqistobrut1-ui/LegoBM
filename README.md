# LegoBM

Port native LEGO Batman: The Videogame (PSP, ULUS-10380) lewat **static recompilation**: kode MIPS game diterjemahkan ke C++ lalu di-compile. Bukan PPSSPP.

Repo ini tidak berisi ISO, aset, atau kode hasil recompile. Semua itu dibuat lokal dari dump game milikmu dan jangan di-commit.

## Status

| Bagian | Status |
|---|---|
| Recompile BOOT.BIN | 8308 fungsi, 0 instruksi gagal |
| Build Linux (OpenGL / OpenGL ES) | Jalan: menu utama, New Game, cutscene intro |
| APK arm64 | Berhasil di-build, **belum dites di HP** |
| Kontrol sentuh dasar | Ada, belum dites |
| Gameplay level, audio, save/load, background/resume | Belum dites |
| Menu cheat, ESP | Belum |

Basis: [half-minute-hero-psp-recomp](https://github.com/highcmd/half-minute-hero-psp-recomp) (GPL-3.0-or-later), dengan komponen dari PPSSPP.

Lihat [BUILDING.md](BUILDING.md).
