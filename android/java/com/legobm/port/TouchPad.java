package com.legobm.port;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashSet;
import java.util.Set;
import org.libsdl.app.SDLActivity;

/** Kontrol sentuh. PSP hanya punya L dan R: L2/R2 menggandakan L1/R1. */
public class TouchPad extends View {
    private static class Btn {
        final String label; final float x, y, r; final int color, key; final boolean pill;
        Btn(String label, float x, float y, float r, int color, int key, boolean pill) {
            this.label = label; this.x = x; this.y = y; this.r = r; this.color = color; this.key = key; this.pill = pill;
        }
    }
    private static final int GOLD = 0xffffcc22;
    // x = fraksi lebar, y dan r = fraksi tinggi
    private static final Btn[] B = {
        new Btn("✕", .875f, .84f, .082f, 0xff6fa8ff, KeyEvent.KEYCODE_Z, false),
        new Btn("○", .945f, .68f, .082f, 0xffff6b6b, KeyEvent.KEYCODE_X, false),
        new Btn("□", .805f, .68f, .082f, 0xffff8fd0, KeyEvent.KEYCODE_A, false),
        new Btn("△", .875f, .52f, .082f, 0xff5fe0a8, KeyEvent.KEYCODE_S, false),
        new Btn("L2", .065f, .09f, .055f, GOLD, KeyEvent.KEYCODE_Q, true),
        new Btn("L1", .065f, .23f, .055f, GOLD, KeyEvent.KEYCODE_Q, true),
        new Btn("R2", .935f, .09f, .055f, GOLD, KeyEvent.KEYCODE_E, true),
        new Btn("R1", .935f, .23f, .055f, GOLD, KeyEvent.KEYCODE_E, true),
        new Btn("SELECT", .42f, .93f, .042f, 0xffdddddd, KeyEvent.KEYCODE_DEL, true),
        new Btn("START", .58f, .93f, .042f, 0xffdddddd, KeyEvent.KEYCODE_ENTER, true),
    };
    private static final float SX = .13f, SY = .72f, SR = .17f;   // analog
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Runnable openMenu;
    private Set<Integer> held = new HashSet<>();
    private float knobX, knobY;

    public TouchPad(Context c, Runnable openMenu) {
        super(c);
        this.openMenu = openMenu;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
    }

    private void disc(Canvas c, float x, float y, float r, int inner, int outer) {
        p.setShader(new RadialGradient(x, y - r * .35f, r * 1.4f, inner, outer, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    private void ring(Canvas c, float x, float y, float r, int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.FILL);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), sx = SX * w, sy = SY * h, sr = SR * h;
        disc(c, sx, sy, sr, 0x33202838, 0x88080b12);
        ring(c, sx, sy, sr, 0x99ffcc22, h * .006f);
        ring(c, sx, sy, sr * .62f, 0x33ffffff, h * .003f);
        float kx = sx + knobX, ky = sy + knobY;
        disc(c, kx, ky, sr * .48f, 0xee4a5266, 0xee12151f);
        ring(c, kx, ky, sr * .48f, GOLD, h * .007f);
        ring(c, kx, ky, sr * .25f, 0x55ffffff, h * .004f);
        for (Btn b : B) {
            float x = b.x * w, y = b.y * h, r = b.r * h;
            boolean down = held.contains(b.key);
            if (b.pill) {
                box.set(x - r * 1.8f, y - r, x + r * 1.8f, y + r);
                p.setColor(down ? 0xccffcc22 : 0x99101420);
                c.drawRoundRect(box, r, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * .004f);
                p.setColor((b.color & 0x00ffffff) | 0xaa000000);
                c.drawRoundRect(box, r, r, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(down ? 0xff101420 : b.color);
                p.setTextSize(r * .95f);
                c.drawText(b.label, x, y + r * .34f, p);
            } else {
                disc(c, x, y, r, down ? 0xee3a4256 : 0x99303848, down ? b.color : 0xaa080b12);
                ring(c, x, y, r, (b.color & 0x00ffffff) | 0xcc000000, h * .007f);
                p.setColor(b.color);
                p.setTextSize(r * 1.15f);
                c.drawText(b.label, x, y + r * .4f, p);
            }
        }
        box.set(w * .5f - h * .08f, h * .02f, w * .5f + h * .08f, h * .12f);
        p.setColor(0xaa101420);
        c.drawRoundRect(box, h * .025f, h * .025f, p);
        p.setColor(GOLD);
        for (int i = 0; i < 3; i++) c.drawRect(w * .5f - h * .04f, h * (.04f + i * .025f), w * .5f + h * .04f, h * (.049f + i * .025f), p);
    }

    private void press(Set<Integer> now) {
        for (int k : now) if (!held.contains(k)) SDLActivity.onNativeKeyDown(k);
        for (int k : held) if (!now.contains(k)) SDLActivity.onNativeKeyUp(k);
        held = now;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float w = getWidth(), h = getHeight(), sr = SR * h;
        int action = e.getActionMasked();
        if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN)) {
            float x = e.getX(e.getActionIndex()), y = e.getY(e.getActionIndex());
            if (Math.abs(x - w * .5f) < h * .11f && y < h * .15f) {
                knobX = knobY = 0;
                press(new HashSet<Integer>());
                openMenu.run();
                return true;
            }
        }
        Set<Integer> now = new HashSet<>();
        knobX = knobY = 0;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (action == MotionEvent.ACTION_CANCEL) break;
            if (i == e.getActionIndex() && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP)) continue;
            float x = e.getX(i), y = e.getY(i);
            float dx = x - SX * w, dy = y - SY * h, d = (float) Math.hypot(dx, dy);
            if (x < w * .35f && y > h * .42f) {
                float k = d > sr * .75f ? sr * .75f / d : 1;
                knobX = dx * k; knobY = dy * k;
                float t = sr * .28f;   // analog + d-pad (untuk navigasi menu)
                if (dx < -t) { now.add(KeyEvent.KEYCODE_J); now.add(KeyEvent.KEYCODE_DPAD_LEFT); }
                if (dx > t) { now.add(KeyEvent.KEYCODE_L); now.add(KeyEvent.KEYCODE_DPAD_RIGHT); }
                if (dy < -t) { now.add(KeyEvent.KEYCODE_I); now.add(KeyEvent.KEYCODE_DPAD_UP); }
                if (dy > t) { now.add(KeyEvent.KEYCODE_K); now.add(KeyEvent.KEYCODE_DPAD_DOWN); }
                continue;
            }
            for (Btn b : B) {
                float bx = x - b.x * w, by = y - b.y * h, r = b.r * h;
                if (b.pill ? Math.abs(bx) < r * 2 && Math.abs(by) < r * 1.2f : Math.hypot(bx, by) < r * 1.15f) now.add(b.key);
            }
        }
        press(now);
        return true;
    }
}
