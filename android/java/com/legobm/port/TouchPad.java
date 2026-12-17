package com.legobm.port;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashSet;
import java.util.Set;
import org.libsdl.app.SDLActivity;

/** Kontrol sentuh: mengirim tombol keyboard yang sudah dipahami runtime. */
public class TouchPad extends View {
    // label, x (fraksi lebar), y (fraksi tinggi), radius (fraksi tinggi), keycode
    private static final Object[][] B = {
        {"✕", .89f, .84f, .085f, KeyEvent.KEYCODE_Z}, {"○", .95f, .70f, .085f, KeyEvent.KEYCODE_X},
        {"□", .83f, .70f, .085f, KeyEvent.KEYCODE_A}, {"△", .89f, .56f, .085f, KeyEvent.KEYCODE_S},
        {"L", .07f, .10f, .07f, KeyEvent.KEYCODE_Q}, {"R", .93f, .10f, .07f, KeyEvent.KEYCODE_E},
        {"SELECT", .40f, .93f, .055f, KeyEvent.KEYCODE_DEL}, {"START", .60f, .93f, .055f, KeyEvent.KEYCODE_ENTER},
        {"▲", .26f, .66f, .05f, KeyEvent.KEYCODE_DPAD_UP}, {"▼", .26f, .90f, .05f, KeyEvent.KEYCODE_DPAD_DOWN},
        {"◀", .21f, .78f, .05f, KeyEvent.KEYCODE_DPAD_LEFT}, {"▶", .31f, .78f, .05f, KeyEvent.KEYCODE_DPAD_RIGHT},
    };
    private static final float SX = .10f, SY = .70f, SR = .16f;   // joystick
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Set<Integer> held = new HashSet<>();

    public TouchPad(Context c) { super(c); p.setTextAlign(Paint.Align.CENTER); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        p.setColor(0x33ffffff);
        c.drawCircle(SX * w, SY * h, SR * h, p);
        for (Object[] b : B) {
            float x = (float) b[1] * w, y = (float) b[2] * h, r = (float) b[3] * h;
            p.setColor(held.contains((int) b[4]) ? 0x88ffd200 : 0x33ffffff);
            c.drawCircle(x, y, r, p);
            p.setColor(0xccffffff);
            p.setTextSize(((String) b[0]).length() > 1 ? r * .55f : r);
            c.drawText((String) b[0], x, y + r * .3f, p);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float w = getWidth(), h = getHeight();
        int action = e.getActionMasked();
        Set<Integer> now = new HashSet<>();
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (action == MotionEvent.ACTION_CANCEL) break;
            if (i == e.getActionIndex() && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP)) continue;
            float x = e.getX(i), y = e.getY(i);
            float dx = x - SX * w, dy = y - SY * h, d = (float) Math.hypot(dx, dy);
            if (d < SR * h * 1.3f) {
                float t = SR * h * .3f;
                if (dx < -t) now.add(KeyEvent.KEYCODE_J);
                if (dx > t) now.add(KeyEvent.KEYCODE_L);
                if (dy < -t) now.add(KeyEvent.KEYCODE_I);
                if (dy > t) now.add(KeyEvent.KEYCODE_K);
                continue;
            }
            for (Object[] b : B)
                if (Math.hypot(x - (float) b[1] * w, y - (float) b[2] * h) < (float) b[3] * h * 1.15f) now.add((int) b[4]);
        }
        for (int k : now) if (!held.contains(k)) SDLActivity.onNativeKeyDown(k);
        for (int k : held) if (!now.contains(k)) SDLActivity.onNativeKeyUp(k);
        held = now;
        invalidate();
        return true;
    }
}
