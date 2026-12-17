package com.legobm.port;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.*;

public class LauncherActivity extends Activity implements View.OnClickListener, Runnable {
    private Button main, log;
    private Intent picked;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        main = new Button(this);
        main.setText(iso().length() > 0 ? "Main" : "Pilih ISO LEGO Batman (disalin sekali, ±1,1 GB)");
        main.setOnClickListener(this);
        box.addView(main);
        log = new Button(this);
        log.setText("Salin log terakhir");
        log.setOnClickListener(this);
        box.addView(log);
        setContentView(box);
    }

    private File iso() { return new File(getExternalFilesDir(null), "game.iso"); }

    @Override public void onClick(View v) {
        if (v == log) copyLog();
        else if (iso().length() > 0) play();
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
            if (total < 1000000 || !tmp.renameTo(iso())) throw new IOException("file tidak valid");
            status("Main", true);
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
