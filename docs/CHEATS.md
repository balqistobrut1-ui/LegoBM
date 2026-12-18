# Cheat

Diatur lewat tombol ☰ di dalam game (tab Cheat dan ESP). Kode: `native/cheats.cpp`.

Ekstra bawaan game ditulis lewat tabel status 28 byte per entri di `0x08B35C64` (bit 0 = ON). Peta entri cocok dengan tabel nama di image game dan kode CWCheat ULUS-10380.

| Cheat | Status |
|---|---|
| Kebal, hati regenerasi/ekstra, kebal beku, bangun cepat, stud magnet, pengali x2-x10 | Terverifikasi di gameplay (build Linux): pengali jadi x3840, stud tertarik, hati tidak berkurang |
| ESP Minikit / Red Brick (detektor bawaan game) | Terverifikasi: panah muncul di tepi layar |
| Stud total | Terverifikasi (HUD 1.000.000.099 di level) |
| Stud level, karakter, kendaraan, suit, attract suit | Nilai ditulis ke memori, efek belum dites satu per satu |
| Siluet, Beep Beep, Ice Rink, Disguise | Ditulis lewat entri extras, belum dites satu per satu |
| No clip, kamera bebas | NOT IMPLEMENTED: vertex dihitung di CPU runtime, perlu bongkar rendering/posisi pemain |
| ESP musuh/karakter | NOT IMPLEMENTED |
