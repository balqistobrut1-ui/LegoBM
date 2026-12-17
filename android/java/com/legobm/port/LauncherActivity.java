package com.legobm.port;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import java.io.*;

public class LauncherActivity extends Activity implements View.OnClickListener, Runnable {
    private Button main, log, change;
    private Intent picked;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xff091420);
        try (InputStream in = getAssets().open("logo.jpg")) {
            ImageView logo = new ImageView(this);
            logo.setImageBitmap(BitmapFactory.decodeStream(in));
            box.addView(logo, new LinearLayout.LayoutParams(-1, 0, 1));
        } catch (IOException ignored) { }
        main = button(box, "");
        change = button(box, "Ganti ISO");
        log = button(box, "Salin log terakhir");
        refresh();
        setContentView(box);
    }

    private Button button(LinearLayout box, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(this);
        box.addView(b, new LinearLayout.LayoutParams(-2, -2));
        return b;
    }

    private void refresh() {
        main.setText(isGameIso(iso()) ? "MAIN" : "Pilih ISO LEGO Batman PSP (disalin sekali, ±1,1 GB)");
    }

    /** True kalau ISO berisi PSP_GAME/USRDIR/GAME.DAT. */
    private static boolean isGameIso(File f) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            byte[] pvd = new byte[2048];
            r.seek(16 * 2048);
            r.readFully(pvd);
            if (!new String(pvd, 1, 5, "US-ASCII").equals("CD001")) return false;
            int lba = le(pvd, 158), size = le(pvd, 166);
            for (String want : new String[] {"PSP_GAME", "USRDIR", "GAME.DAT"}) {
                if (size <= 0 || size > 1 << 20 && !want.equals("GAME.DAT")) return false;
                byte[] dir = new byte[size];
                r.seek(lba * 2048L);
                r.readFully(dir);
                boolean found = false;
                for (int off = 0; off + 33 < size && !found; ) {
                    int len = dir[off] & 255;
                    if (len == 0) { off = (off / 2048 + 1) * 2048; continue; }
                    String name = new String(dir, off + 33, dir[off + 32] & 255, "US-ASCII").split(";")[0];
                    if (name.equalsIgnoreCase(want)) { lba = le(dir, off + 2); size = le(dir, off + 10); found = true; }
                    off += len;
                }
                if (!found) return false;
            }
            return true;
        } catch (Exception e) { return false; }
    }

    private static int le(byte[] b, int o) {
        return (b[o] & 255) | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24;
    }

    private File iso() { return new File(getExternalFilesDir(null), "game.iso"); }

    @Override public void onClick(View v) {
        if (v == log) copyLog();
        else if (v == main && isGameIso(iso())) play();
        else startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null) return;
        picked = data;
        main.setEnabled(false);
        new Thread(this).start();
    }

    private void status(final String text, final boolean enabled) {
        runOnUiThread(new Runnable() {
            @Override public void run() { main.setText(text); main.setEnabled(enabled); }
        });
    }

    /** Menyalin ISO di thread terpisah. */
    @Override public void run() {
        File tmp = new File(getExternalFilesDir(null), "game.tmp");
        try (InputStream in = getContentResolver().openInputStream(picked.getData());
             OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[1 << 20];
            long total = 0, shown = 0;
            for (int n; (n = in.read(buf)) > 0; ) {
                out.write(buf, 0, n);
                total += n;
                if (total - shown >= 50000000) { shown = total; status("Menyalin... " + total / 1000000 + " MB", false); }
            }
            if (!isGameIso(tmp)) throw new IOException("bukan ISO LEGO Batman PSP, ekstrak dulu .iso-nya");
            if (!tmp.renameTo(iso())) throw new IOException("gagal menyimpan");
            status("MAIN", true);
        } catch (IOException e) {
            tmp.delete();
            status("Gagal: " + e.getMessage() + " (ketuk untuk ulang)", true);
        }
    }

    private void play() {
        File dir = getExternalFilesDir(null);
        try {
            unpack("image.bin", dir);
            new File(dir, "assets/vfpu").mkdirs();
            for (String f : getAssets().list("vfpu")) unpack("vfpu/" + f, new File(dir, "assets"));
        } catch (IOException e) { status("Gagal: " + e.getMessage(), true); return; }
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

    private void unpack(String name, File dir) throws IOException {
        try (InputStream in = getAssets().open(name); OutputStream out = new FileOutputStream(new File(dir, name))) {
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        }
    }

    private void copyLog() {
        File f = new File(getExternalFilesDir(null), "hmh.log");
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            byte[] tail = new byte[(int) Math.min(r.length(), 20000)];
            r.seek(r.length() - tail.length);
            r.readFully(tail);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("log", new String(tail, "UTF-8")));
            log.setText("Log tersalin");
        } catch (IOException e) { log.setText("Belum ada log"); }
    }
}
