#!/usr/bin/env python3
"""Buat ikon adaptif + gambar launcher dari satu file logo."""
import pathlib, sys
from PIL import Image
src, out = Image.open(sys.argv[1]).convert("RGB"), pathlib.Path(sys.argv[2])
for d in ("res/mipmap-anydpi-v26", "res/mipmap-xxxhdpi", "res/values"):
    (out / d).mkdir(parents=True, exist_ok=True)
bg = src.getpixel((8, 8))
fg = Image.new("RGB", (432, 432), bg)
fg.paste(src.resize((300, 300), Image.LANCZOS), (66, 66))
fg.save(out / "res/mipmap-xxxhdpi/ic_launcher_fg.png")
src.resize((192, 192), Image.LANCZOS).save(out / "res/mipmap-xxxhdpi/ic_launcher.png")
(out / "res/values/colors.xml").write_text('<resources><color name="ic_bg">#%02x%02x%02x</color></resources>\n' % bg)
(out / "res/mipmap-anydpi-v26/ic_launcher.xml").write_text(
    '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">'
    '<background android:drawable="@color/ic_bg"/><foreground android:drawable="@mipmap/ic_launcher_fg"/></adaptive-icon>\n')
src.resize((900, 900), Image.LANCZOS).save(out / "apk/assets/logo.jpg", quality=90)
