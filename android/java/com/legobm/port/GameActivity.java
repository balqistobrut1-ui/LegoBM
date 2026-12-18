package com.legobm.port;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.*;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity {
    private static final int GOLD = 0xffffcc22;
    // urutan = karakter di cheats.txt (lihat native/cheats.cpp)
    private static final String[] CHEATS = {
        "Kebal (God Mode)", "Hati regenerasi", "Hati ekstra", "Kebal beku", "Stud magnet (stud ditarik otomatis)",
        "Pengali stud x2", "Pengali stud x4", "Pengali stud x6", "Pengali stud x8", "Pengali stud x10",
        "Bangun cepat", "ESP Minikit (panah)", "ESP Red Brick (panah)", "Stud karakter",
        "Siluet", "Beep Beep", "Ice Rink", "Kumis / Disguise",
        "Stud total 999.999.999", "Stud level 999.999.999", "Buka semua karakter", "Buka semua kendaraan",
        "Buka semua suit", "Potongan attract suit penuh"};
    private static final int[][] TABS = {
        {0, 1, 2, 3, 10, 4, 5, 6, 7, 8, 9, 13, 18, 19, 20, 21, 22, 23, 14, 15, 16, 17},   // Cheat
        {11, 12}};                                                                          // ESP
    private static final String[] TAB_NAMES = {"Cheat", "ESP", "Grafis", "Kontrol", "Info"};

    private final boolean[] on = new boolean[CHEATS.length];
    private TouchPad pad;
    private FrameLayout panel;
    private LinearLayout content, editBar;
    private TextView fps;
    private final Handler handler = new Handler();
    private boolean showFps;
    private int scale = 2;
    private boolean stretch;

    @Override protected String[] getLibraries() { return new String[] {"SDL2", "main"}; }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private File file(String n) { return new File(getExternalFilesDir(null), n); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        loadState();
        pad = new TouchPad(this, new Runnable() { public void run() { toggleMenu(); } });
        addContentView(pad, new ViewGroup.LayoutParams(-1, -1));

        fps = new TextView(this);
        fps.setTextColor(0xff7dff9b);
        fps.setTextSize(12);
        fps.setPadding(dp(110), dp(4), 0, 0);
        fps.setVisibility(View.GONE);
        addContentView(fps, new FrameLayout.LayoutParams(-2, -2));

        editBar = new LinearLayout(this);
        editBar.setGravity(Gravity.CENTER);
        editBar.setBackgroundColor(0xdd0a0e18);
        editBar.addView(label("Seret tombol untuk memindah"));
        editBar.addView(smallButton("−", new Runnable() { public void run() { pad.scaleSelected(.9f); } }));
        editBar.addView(smallButton("+", new Runnable() { public void run() { pad.scaleSelected(1.1f); } }));
        editBar.addView(smallButton("Reset", new Runnable() { public void run() { pad.resetLayout(); } }));
        editBar.addView(smallButton("Selesai", new Runnable() { public void run() { setEdit(false); } }));
        editBar.setVisibility(View.GONE);
        FrameLayout.LayoutParams eb = new FrameLayout.LayoutParams(-2, -2);
        eb.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        addContentView(editBar, eb);

        panel = new FrameLayout(this);
        panel.setBackgroundColor(0xf20a0e18);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(6), dp(6), dp(2));
        TextView title = new TextView(this);
        title.setText("Made by Rizkyy");
        title.setTextColor(GOLD);
        title.setTextSize(20);
        title.setTypeface(null, 1);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(smallButton("✕", new Runnable() { public void run() { panel.setVisibility(View.GONE); } }));
        col.addView(head);
        HorizontalScrollView tabs = new HorizontalScrollView(this);
        LinearLayout tabRow = new LinearLayout(this);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int t = i;
            tabRow.addView(smallButton(TAB_NAMES[i], new Runnable() { public void run() { showTab(t); } }));
        }
        tabs.addView(tabRow);
        col.addView(tabs);
        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(6), dp(14), dp(14));
        sv.addView(content);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        panel.addView(col);
        panel.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(getResources().getDisplayMetrics().widthPixels * 6 / 10, -1);
        lp.gravity = Gravity.CENTER;
        addContentView(panel, lp);
        showTab(0);
    }

    // ---------- komponen UI ----------
    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xffffffff);
        t.setTextSize(14);
        t.setPadding(dp(6), dp(8), dp(6), dp(8));
        return t;
    }

    private void round(View v, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(8));
        v.setBackground(g);
    }

    private Button smallButton(String s, final Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(0xffffffff);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        round(b, 0xff252b3a);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(40));
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private void styleOnOff(Button b, boolean v) {
        b.setText(v ? "ON" : "OFF");
        b.setTextColor(v ? 0xff0a0e18 : 0xffcccccc);
        round(b, v ? 0xff2ecc71 : 0xff3a4250);
    }

    /** Satu baris: nama + tombol ON/OFF. */
    private void row(String name, boolean value, final Runnable flip, final boolean[] state) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = label(name);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        final Button b = new Button(this);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        styleOnOff(b, value);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { state[0] = !state[0]; styleOnOff(b, state[0]); flip.run(); }
        });
        r.addView(b, new LinearLayout.LayoutParams(dp(78), dp(40)));
        content.addView(r);
    }

    private void cheatRow(final int i) {
        final boolean[] st = {on[i]};
        row(CHEATS[i], on[i], new Runnable() { public void run() { on[i] = st[0]; saveCheats(); } }, st);
    }

    private void note(String s) {
        TextView t = label(s);
        t.setTextColor(0xffaab0c0);
        t.setTextSize(12);
        content.addView(t);
    }

    private void head(String s) {
        TextView t = label(s);
        t.setTextColor(GOLD);
        t.setTextSize(15);
        content.addView(t);
    }

    // ---------- tab ----------
    private void showTab(int t) {
        content.removeAllViews();
        if (t < 2) {
            for (int i : TABS[t]) cheatRow(i);
            if (t == 0) note("Aktifkan cheat lalu lanjut main. Semua langsung bekerja, tidak perlu beli di menu Extras.");
            else {
                note("Panah di tepi layar menunjuk arah Minikit / Red Brick terdekat.");
                note("Noclip dan kamera bebas: belum ada.");
            }
        } else if (t == 2) graphicsTab();
        else if (t == 3) controlTab();
        else infoTab();
    }

    private void choice(String name, final int value) {
        final Button b = smallButton(name, new Runnable() { public void run() { scale = value; saveSettings(); showTab(2); } });
        round(b, scale == value ? GOLD : 0xff252b3a);
        b.setTextColor(scale == value ? 0xff0a0e18 : 0xffffffff);
        ((LinearLayout) content.getChildAt(content.getChildCount() - 1)).addView(b);
    }

    private void graphicsTab() {
        head("Resolusi game");
        LinearLayout r = new LinearLayout(this);
        content.addView(r);
        choice("1x Ringan", 1);
        choice("2x Normal", 2);
        choice("3x HD", 3);
        choice("4x Full HD", 4);
        note("Makin tinggi makin tajam tapi makin berat. Kalau lag, turunkan.");
        final boolean[] s1 = {stretch};
        row("Isi seluruh layar (stretch)", stretch, new Runnable() { public void run() { stretch = s1[0]; saveSettings(); } }, s1);
        final boolean[] s2 = {showFps};
        row("Tampilkan FPS", showFps, new Runnable() { public void run() { showFps = s2[0]; fps.setVisibility(showFps ? View.VISIBLE : View.GONE); if (showFps) handler.post(fpsTick); } }, s2);
        note("Resolusi dan stretch berlaku setelah game dibuka ulang.");
        content.addView(smallButton("Keluar dari game", new Runnable() { public void run() { finishAndRemoveTask(); System.exit(0); } }));
    }

    private void controlTab() {
        head("Tombol layar");
        content.addView(smallButton("Atur posisi dan ukuran tombol", new Runnable() { public void run() { setEdit(true); } }));
        content.addView(smallButton("Reset posisi tombol", new Runnable() { public void run() { pad.resetLayout(); } }));
        content.addView(label("Transparansi tombol"));
        SeekBar sb = new SeekBar(this);
        sb.setMax(80);
        sb.setProgress(pad.getAlphaPct() - 20);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { if (u) pad.setAlphaPct(p + 20); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        content.addView(sb);
        note("L2 dan R2 sama dengan L1 dan R1, karena PSP hanya punya tombol L dan R.");
    }

    private void infoTab() {
        head("Cara pakai");
        note("1. Tekan ikon ☰ di tengah atas untuk buka menu ini, tekan ✕ untuk menutup.\n"
            + "2. Di tab Cheat tekan tombol ON/OFF di samping nama cheat. Efeknya langsung di game.\n"
            + "3. Kebal, pengali stud, stud magnet, dan ESP memakai fitur Extras bawaan game, jadi tidak perlu dibeli atau dicari Red Brick-nya.\n"
            + "4. Kalau mau melihat daftar Extras asli: Pause > Extras.\n"
            + "5. Cheat stud dan buka karakter/kendaraan/suit ikut tersimpan di save game. Matikan cheat sebelum save kalau tidak mau.\n"
            + "6. Pengali stud bisa ditumpuk: x2 sampai x10 aktif bersamaan = x3840.\n"
            + "7. Grafis: pilih resolusi, lalu keluar dan buka game lagi.");
    }

    private void setEdit(boolean e) {
        pad.setEditMode(e);
        editBar.setVisibility(e ? View.VISIBLE : View.GONE);
        panel.setVisibility(View.GONE);
    }

    // ---------- simpan / muat ----------
    private void saveCheats() {
        StringBuilder sb = new StringBuilder();
        for (boolean v : on) sb.append(v ? '1' : '0');
        write("cheats.txt", sb.toString());
    }

    private void saveSettings() { write("settings.txt", "scale=" + scale + "\nstretch=" + (stretch ? 1 : 0) + "\n"); }

    private void write(String name, String text) {
        try (FileWriter f = new FileWriter(file(name))) { f.write(text); } catch (IOException ignored) { }
    }

    private String read(String name) {
        try (BufferedReader r = new BufferedReader(new FileReader(file(name)))) {
            StringBuilder sb = new StringBuilder();
            for (String l; (l = r.readLine()) != null; ) sb.append(l).append('\n');
            return sb.toString();
        } catch (IOException e) { return ""; }
    }

    private void loadState() {
        String c = read("cheats.txt").trim();
        for (int i = 0; i < on.length && i < c.length(); i++) on[i] = c.charAt(i) == '1';
        String s = read("settings.txt");
        if (s.contains("scale=")) scale = Math.max(1, Math.min(4, s.charAt(s.indexOf("scale=") + 6) - '0'));
        stretch = s.contains("stretch=1");
    }

    private final Runnable fpsTick = new Runnable() {
        @Override public void run() {
            if (!showFps) return;
            fps.setText("FPS " + read("perf.txt").trim());
            handler.postDelayed(this, 1000);
        }
    };

    public void toggleMenu() { panel.setVisibility(panel.getVisibility() == View.GONE ? View.VISIBLE : View.GONE); }
}
