package com.legobm.port;

import android.content.Context;
import android.content.SharedPreferences;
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

/** Kontrol sentuh yang bisa digeser dan diperbesar satu per satu. PSP hanya punya L dan R: L2/R2 = L1/R1. */
public class TouchPad extends View {
    private static final int ANALOG = 0, ROUND = 1, PILL = 2, MENU = 3;
    private static final int GOLD = 0xffffcc22;
    private static class El {
        final String id, label; final int type, key, color; final float x, y, r;
        float cx, cy, scale = 1;
        El(String id, String label, int type, float x, float y, float r, int color, int key) {
            this.id = id; this.label = label; this.type = type; this.x = x; this.y = y; this.r = r; this.color = color; this.key = key;
            cx = x; cy = y;
        }
    }
    // x = fraksi lebar, y dan r = fraksi tinggi
    private final El[] E = {
        new El("analog", "", ANALOG, .13f, .72f, .17f, GOLD, 0),
        new El("x", "✕", ROUND, .875f, .84f, .082f, 0xff6fa8ff, KeyEvent.KEYCODE_Z),
        new El("o", "○", ROUND, .945f, .68f, .082f, 0xffff6b6b, KeyEvent.KEYCODE_X),
        new El("sq", "□", ROUND, .805f, .68f, .082f, 0xffff8fd0, KeyEvent.KEYCODE_A),
        new El("tri", "△", ROUND, .875f, .52f, .082f, 0xff5fe0a8, KeyEvent.KEYCODE_S),
        new El("l2", "L2", PILL, .065f, .09f, .055f, GOLD, KeyEvent.KEYCODE_Q),
        new El("l1", "L1", PILL, .065f, .23f, .055f, GOLD, KeyEvent.KEYCODE_Q),
        new El("r2", "R2", PILL, .935f, .09f, .055f, GOLD, KeyEvent.KEYCODE_E),
        new El("r1", "R1", PILL, .935f, .23f, .055f, GOLD, KeyEvent.KEYCODE_E),
        new El("sel", "SELECT", PILL, .42f, .93f, .042f, 0xffdddddd, KeyEvent.KEYCODE_DEL),
        new El("start", "START", PILL, .58f, .93f, .042f, 0xffdddddd, KeyEvent.KEYCODE_ENTER),
        new El("menu", "", MENU, .5f, .07f, .05f, GOLD, 0),
    };
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Runnable openMenu;
    private final SharedPreferences prefs;
    private Set<Integer> held = new HashSet<>();
    private float knobX, knobY;
    private boolean edit;
    private int sel = -1;
    private int alphaPct;

    public TouchPad(Context c, Runnable openMenu) {
        super(c);
        this.openMenu = openMenu;
        prefs = c.getSharedPreferences("pad", Context.MODE_PRIVATE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        for (El e : E) {
            e.cx = prefs.getFloat(e.id + "x", e.x);
            e.cy = prefs.getFloat(e.id + "y", e.y);
            e.scale = prefs.getFloat(e.id + "s", 1);
        }
        alphaPct = prefs.getInt("alpha", 100);
    }

    public void setEditMode(boolean on) { edit = on; sel = -1; invalidate(); }
    public boolean isEdit() { return edit; }
    public int getAlphaPct() { return alphaPct; }
    public void setAlphaPct(int a) { alphaPct = a; prefs.edit().putInt("alpha", a).apply(); invalidate(); }

    /** Ubah ukuran tombol yang dipilih. */
    public void scaleSelected(float f) {
        if (sel < 0) return;
        E[sel].scale = Math.max(.5f, Math.min(2f, E[sel].scale * f));
        save(E[sel]);
        invalidate();
    }

    public void resetLayout() {
        for (El e : E) { e.cx = e.x; e.cy = e.y; e.scale = 1; save(e); }
        invalidate();
    }

    private void save(El e) { prefs.edit().putFloat(e.id + "x", e.cx).putFloat(e.id + "y", e.cy).putFloat(e.id + "s", e.scale).apply(); }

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
        float w = getWidth(), h = getHeight();
        c.saveLayerAlpha(0, 0, w, h, alphaPct * 255 / 100);
        for (int i = 0; i < E.length; i++) {
            El b = E[i];
            float x = b.cx * w, y = b.cy * h, r = b.r * h * b.scale;
            boolean down = held.contains(b.key) && b.key != 0;
            if (b.type == ANALOG) {
                disc(c, x, y, r, 0x33202838, 0x88080b12);
                ring(c, x, y, r, 0x99ffcc22, h * .006f);
                ring(c, x, y, r * .62f, 0x33ffffff, h * .003f);
                float kx = x + knobX * b.scale, ky = y + knobY * b.scale;
                disc(c, kx, ky, r * .48f, 0xee4a5266, 0xee12151f);
                ring(c, kx, ky, r * .48f, GOLD, h * .007f);
                ring(c, kx, ky, r * .25f, 0x55ffffff, h * .004f);
            } else if (b.type == PILL) {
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
            } else if (b.type == ROUND) {
                disc(c, x, y, r, down ? 0xee3a4256 : 0x99303848, down ? b.color : 0xaa080b12);
                ring(c, x, y, r, (b.color & 0x00ffffff) | 0xcc000000, h * .007f);
                p.setColor(b.color);
                p.setTextSize(r * 1.15f);
                c.drawText(b.label, x, y + r * .4f, p);
            } else {
                box.set(x - r * 1.6f, y - r, x + r * 1.6f, y + r);
                p.setColor(0xaa101420);
                c.drawRoundRect(box, r * .5f, r * .5f, p);
                p.setColor(GOLD);
                for (int k = 0; k < 3; k++) c.drawRect(x - r * .8f, y - r * .55f + k * r * .5f, x + r * .8f, y - r * .55f + k * r * .5f + r * .18f, p);
            }
            if (edit) ring(c, x, y, Math.max(r, b.type == PILL ? r * 1.8f : r) * 1.1f, i == sel ? 0xffffffff : 0x55ffffff, h * .005f);
        }
        c.restore();
    }

    private boolean hit(El b, float x, float y, float w, float h) {
        float bx = x - b.cx * w, by = y - b.cy * h, r = b.r * h * b.scale;
        if (b.type == PILL) return Math.abs(bx) < r * 2 && Math.abs(by) < r * 1.2f;
        if (b.type == MENU) return Math.abs(bx) < r * 1.8f && Math.abs(by) < r * 1.3f;
        return Math.hypot(bx, by) < r * 1.15f;
    }

    private void press(Set<Integer> now) {
        for (int k : now) if (!held.contains(k)) SDLActivity.onNativeKeyDown(k);
        for (int k : held) if (!now.contains(k)) SDLActivity.onNativeKeyUp(k);
        held = now;
        invalidate();
    }

    private boolean editTouch(MotionEvent e, float w, float h) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            sel = -1;
            for (int i = E.length - 1; i >= 0; i--) if (hit(E[i], e.getX(), e.getY(), w, h)) { sel = i; break; }
        } else if (a == MotionEvent.ACTION_MOVE && sel >= 0) {
            E[sel].cx = Math.max(.03f, Math.min(.97f, e.getX() / w));
            E[sel].cy = Math.max(.05f, Math.min(.97f, e.getY() / h));
        } else if (a == MotionEvent.ACTION_UP && sel >= 0) {
            save(E[sel]);
        }
        invalidate();
        return true;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float w = getWidth(), h = getHeight();
        if (edit) return editTouch(e, w, h);
        int action = e.getActionMasked();
        El analog = E[0];
        float sr = analog.r * h * analog.scale;
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (hit(E[E.length - 1], e.getX(e.getActionIndex()), e.getY(e.getActionIndex()), w, h)) {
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
            float dx = x - analog.cx * w, dy = y - analog.cy * h, d = (float) Math.hypot(dx, dy);
            if (d < sr * 1.5f) {
                float k = d > sr * .75f ? sr * .75f / d : 1;
                knobX = dx * k / analog.scale; knobY = dy * k / analog.scale;
                float t = sr * .28f;   // analog + d-pad (untuk navigasi menu)
                if (dx < -t) { now.add(KeyEvent.KEYCODE_J); now.add(KeyEvent.KEYCODE_DPAD_LEFT); }
                if (dx > t) { now.add(KeyEvent.KEYCODE_L); now.add(KeyEvent.KEYCODE_DPAD_RIGHT); }
                if (dy < -t) { now.add(KeyEvent.KEYCODE_I); now.add(KeyEvent.KEYCODE_DPAD_UP); }
                if (dy > t) { now.add(KeyEvent.KEYCODE_K); now.add(KeyEvent.KEYCODE_DPAD_DOWN); }
                continue;
            }
            for (int k = 1; k < E.length - 1; k++) if (hit(E[k], x, y, w, h)) now.add(E[k].key);
        }
        press(now);
        return true;
    }
}
