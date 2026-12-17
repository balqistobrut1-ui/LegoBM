package com.legobm.port;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.io.*;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity implements Runnable, View.OnClickListener, CompoundButton.OnCheckedChangeListener {
    // urutan = bit di cheats.txt (lihat native/cheats.cpp)
    private static final String[] CHEATS = {"Stud total 999.999.999", "Stud level 999.999.999", "Buka semua karakter",
        "Buka semua kendaraan", "Buka semua suit", "Buka semua Extras", "Potongan attract suit penuh"};
    private final Switch[] switches = new Switch[CHEATS.length];
    private ScrollView menu;
    private Button reset, close;

    @Override protected String[] getLibraries() { return new String[] {"SDL2", "main"}; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        addContentView(new TouchPad(this, this), new ViewGroup.LayoutParams(-1, -1));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(40, 30, 40, 30);
        list.addView(text("CHEAT MENU", 22, 0xffffcc22));
        int saved = load();
        for (int i = 0; i < CHEATS.length; i++) {
            Switch s = new Switch(this);
            s.setText(CHEATS[i]);
            s.setTextColor(0xffffffff);
            s.setPadding(0, 18, 0, 18);
            s.setChecked((saved >> i & 1) != 0);
            s.setOnCheckedChangeListener(this);
            switches[i] = s;
            list.addView(s);
        }
        list.addView(text("Invincibility, pengali stud, Stud Magnet, dan detektor Minikit/Red Brick: nyalakan "
            + "\"Buka semua Extras\", lalu aktifkan di menu Pause > Extras.\nCheat buka/unlock bisa ikut tersimpan di save.", 13, 0xffaaaaaa));
        reset = button("Matikan semua");
        close = button("Tutup");
        list.addView(reset);
        list.addView(close);
        menu = new ScrollView(this);
        menu.setBackgroundColor(0xee0a0e18);
        menu.addView(list);
        menu.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(getResources().getDisplayMetrics().widthPixels / 2, -1);
        lp.gravity = Gravity.CENTER;
        addContentView(menu, lp);
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, 10, 0, 10);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(this);
        return b;
    }

    /** Dipanggil tombol ☰. */
    @Override public void run() { menu.setVisibility(menu.getVisibility() == View.GONE ? View.VISIBLE : View.GONE); }

    @Override public void onClick(View v) {
        if (v == close) menu.setVisibility(View.GONE);
        else for (Switch s : switches) s.setChecked(false);
    }

    @Override public void onCheckedChanged(CompoundButton b, boolean on) {
        int bits = 0;
        for (int i = 0; i < switches.length; i++) if (switches[i] != null && switches[i].isChecked()) bits |= 1 << i;
        try (FileWriter f = new FileWriter(new File(getExternalFilesDir(null), "cheats.txt"))) {
            f.write(Integer.toString(bits));
        } catch (IOException ignored) { }
    }

    private int load() {
        try (BufferedReader r = new BufferedReader(new FileReader(new File(getExternalFilesDir(null), "cheats.txt")))) {
            return Integer.parseInt(r.readLine().trim());
        } catch (Exception e) { return 0; }
    }
}
