# LegoBM

Port native LEGO Batman: The Videogame (PSP, ULUS-10380) lewat **static recompilation**: kode MIPS game diterjemahkan ke C++ lalu di-compile. Bukan PPSSPP.

Repo ini tidak berisi ISO, aset, atau kode hasil recompile. Semua itu dibuat lokal dari dump game milikmu dan jangan di-commit.

## Status

| Bagian | Status |
|---|---|
| Recompile BOOT.BIN | 8308 fungsi, 0 instruksi gagal |
| Build Linux (OpenGL / OpenGL ES) | Jalan sampai gameplay level |
| APK arm64 (Redmi 12) | Jalan di HP: menu dan gameplay, ada laporan lag dan audio putus yang sedang diperbaiki |
| Pembatas frame 30 FPS, audio buffer lebih besar, -O2/-O3 | Ada di v0.6, belum dites di HP |
| Kontrol sentuh yang bisa digeser, menu cheat bertab, opsi grafis | Ada di v0.6 |
| Cheat via Extras bawaan game | Terverifikasi di build Linux, lihat docs/CHEATS.md |
| No clip, kamera bebas | Belum |

Basis: [half-minute-hero-psp-recomp](https://github.com/highcmd/half-minute-hero-psp-recomp) (GPL-3.0-or-later), dengan komponen dari PPSSPP.

Lihat [BUILDING.md](BUILDING.md).
