package radial;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

public final class GlassFx {
    public static void apply(final Activity a) {
        final View root = a.getWindow().getDecorView();
        // TabUi membuat tampilannya belakangan, jadi dicek beberapa kali
        for (int ms : new int[]{100, 500, 1500, 3000})
            root.postDelayed(new Runnable() { public void run() { scan(root); } }, ms);
    }

    static void scan(View v) {
        Drawable bg = v.getBackground();
        if (bg != null && bg.getClass().getName().equals("radial.TabUi$Trapezoid"))
            v.setBackground(new Glass(v, true));
        if (v instanceof LinearLayout && isRail((LinearLayout) v) && !(bg instanceof Glass))
            rail((LinearLayout) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) scan(g.getChildAt(i));
        }
    }

    static boolean isRail(LinearLayout l) {
        if (l.getOrientation() != LinearLayout.VERTICAL || l.getChildCount() < 2) return false;
        if (!(l.getParent() instanceof View) || ((View) l.getParent()).getId() != android.R.id.content) return false;
        for (int i = 0; i < l.getChildCount(); i++)
            if (!(l.getChildAt(i) instanceof ImageView)) return false;
        return true;
    }

    static void rail(final LinearLayout l) {
        final Glass glass = new Glass(l, false);
        l.setBackground(glass);
        l.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            View last;
            public boolean onPreDraw() {
                View sel = null;
                for (int i = 0; i < l.getChildCount(); i++) {
                    View c = l.getChildAt(i);
                    Drawable b = c.getBackground();
                    if (b != null) { sel = c; c.setBackground(null); } // lingkaran lama dari TabUi
                }
                if (sel != null && sel != last && sel.getHeight() > 0) {
                    glass.moveTo(sel.getTop(), sel.getBottom(), last != null);
                    last = sel;
                }
                return true;
            }
        });
    }

    static final class Glass extends Drawable {
        final View host;
        final boolean button;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float d;
        float top, bottom;
        ValueAnimator anim;

        Glass(View host, boolean button) {
            this.host = host;
            this.button = button;
            d = host.getResources().getDisplayMetrics().density;
        }

        void moveTo(final float t, final float b, boolean animate) {
            if (anim != null) anim.cancel();
            if (!animate) { top = t; bottom = b; invalidateSelf(); return; }
            final float t0 = top, b0 = bottom;
            anim = ValueAnimator.ofFloat(0f, 1f).setDuration(450);
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator va) {
                    float x = (Float) va.getAnimatedValue();
                    float fast = new DecelerateInterpolator(2f).getInterpolation(x);
                    float slow = x * x * (3 - 2 * x);
                    boolean down = t > t0;
                    // tepi depan lebih cepat dari tepi belakang = efek cairan meregang
                    top = t0 + (t - t0) * (down ? slow : fast);
                    bottom = b0 + (b - b0) * (down ? fast : slow);
                    invalidateSelf();
                }
            });
            anim.start();
        }

        void pane(Canvas c, RectF r, float rad, int hi, int lo) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom, hi, lo, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
            // kilau tipis di bagian atas
            p.setShader(new LinearGradient(r.left, r.top, r.left, r.centerY(), 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(r.left + 3 * d, r.top + 2 * d, r.right - 3 * d, r.centerY()), rad, rad, p);
            // garis tepi kaca
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * d);
            p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    new int[]{0xCCFFFFFF, 0x22FFFFFF, 0x9980F0FF}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
        }

        public void draw(Canvas c) {
            RectF r = new RectF(getBounds());
            r.inset(d, d);
            if (button) {
                pane(c, r, r.height() / 2, 0x9940C8D8, 0x66105060);
                return;
            }
            pane(c, r, r.width() / 2, 0x40FFFFFF, 0x2610202A);
            if (bottom > top) {
                float side = 4 * d;
                RectF s = new RectF(r.left + side, top, r.right - side, bottom);
                pane(c, s, s.width() / 2, 0xCC50D0E0, 0x88207080);
            }
        }

        public void setAlpha(int a) { p.setAlpha(a); }
        public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
