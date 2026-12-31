package radial;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

public final class GlassFx {
    private static View hooked;

    public static void apply(final Activity a) {
        final View root = a.getWindow().getDecorView();
        if (root == hooked) return;
        hooked = root;
        // diperiksa tiap frame, karena TabUi memasang ulang latar aslinya
        final ViewTreeObserver.OnPreDrawListener fx = new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                status.clear();
                scan(root);
                header(a, root);
                sync(a);
                return true;
            }
        };
        // daftar ulang belakangan supaya jalan SESUDAH listener TabUi
        for (int ms : new int[]{300, 1000, 2500, 5000})
            root.postDelayed(new Runnable() {
                public void run() {
                    ViewTreeObserver o = root.getViewTreeObserver();
                    o.removeOnPreDrawListener(fx);
                    o.addOnPreDrawListener(fx);
                    root.invalidate();
                }
            }, ms);
    }

    private static Glass buttonGlass;

    private static View addSource; // tombol asli "Tambahkan game"
    private static TextView addProxy, gfxProxy;
    private static String game = "", iconFor = "";
    private static android.graphics.drawable.Drawable icon;

    static void sync(final Activity a) {
        if (buttonGlass == null) return;
        View start = buttonGlass.host;
        if (start.getHeight() == 0) return;
        if (addProxy == null || addProxy.getContext() != a) {
            addProxy = side(a, "+ Tambah", true);
            gfxProxy = side(a, "Grafis", false);
            addProxy.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (addSource != null) addSource.performClick(); }
            });
            gfxProxy.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openGrafis(a); }
            });
        }
        if (addSource != null) addSource.setVisibility(View.INVISIBLE);
        int[] st = pos(start), c = pos(a.findViewById(android.R.id.content));
        int h = (int) (start.getHeight() * 0.75f), in = (int) (h * 0.9f), w = (int) (h * 3.6f);
        place(addProxy, w, h, st[0] - c[0] + in - w);
        place(gfxProxy, w, h, st[0] - c[0] + start.getWidth() - in);
        int vis = start.isShown() ? View.VISIBLE : View.GONE;
        addProxy.setVisibility(vis);
        gfxProxy.setVisibility(vis);
    }

    static void place(View v, int w, int h, int x) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp.width != w || lp.height != h) {
            lp.width = w;
            lp.height = h;
            v.setLayoutParams(lp);
        }
        v.setTranslationX(x);
    }

    static TextView side(Activity a, String text, final boolean left) {
        final float d = a.getResources().getDisplayMetrics().density;
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(11);
        t.setTextColor(0xFF15507A);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        // sisi luar miring turun, sisi dalam sejajar dengan miring tombol Mulai
        t.setBackground(new Drawable() {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            public void draw(Canvas c) {
                float w = getBounds().width(), h = getBounds().height(), in = h * 0.9f;
                Path q = new Path();
                q.moveTo(left ? 0 : in, h);
                q.lineTo(left ? in : 0, 0);
                q.lineTo(left ? w : w - in, 0);
                q.lineTo(left ? w - in : w, h);
                p.setPathEffect(new CornerPathEffect(12 * d));
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xB3FFFFFF);
                c.drawPath(q, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f * d);
                p.setColor(0xFFFFFFFF);
                c.drawPath(q, p);
            }
            public void setAlpha(int x) { p.setAlpha(x); }
            public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
            public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        });
        a.addContentView(t, new FrameLayout.LayoutParams(1, 1, Gravity.BOTTOM | Gravity.LEFT));
        return t;
    }

    private static View overlay;

    // panel asli dipinjam dari pengaturan, jadi seekbar dan kode grafiknya tetap sama
    static void openGrafis(final Activity a) {
        if (overlay != null && overlay.getRootView() == a.getWindow().getDecorView()) return;
        final View root = a.getWindow().getDecorView();
        if (showPanel(a)) return;
        // belum dibuat: buka pengaturan sebentar, lalu kembali ke tab utama
        final LinearLayout l = findRail(a);
        if (l == null) return;
        l.getChildAt(l.getChildCount() - 1).performClick();
        root.postDelayed(new Runnable() {
            public void run() {
                boolean ok = showPanel(a);
                l.getChildAt(0).performClick();
                if (!ok) Toast.makeText(a, "Panel grafis tidak ditemukan", Toast.LENGTH_SHORT).show();
            }
        }, 400);
    }

    static LinearLayout findRail(Activity a) {
        ViewGroup c = (ViewGroup) a.findViewById(android.R.id.content);
        for (int i = 0; i < c.getChildCount(); i++) {
            View v = c.getChildAt(i);
            if (v instanceof LinearLayout && isRail((LinearLayout) v)) return (LinearLayout) v;
        }
        return null;
    }

    static boolean showPanel(Activity a) {
        View head = find(a.getWindow().getDecorView(), "texture grafis", false);
        if (head == null) return false;
        View sec = head;
        while (find(sec, "smooth ", true) == null) {
            if (!(sec.getParent() instanceof View)) return false;
            sec = (View) sec.getParent();
        }
        final View panel = sec;
        if (!(panel.getParent() instanceof ViewGroup)) return false;
        final ViewGroup home = (ViewGroup) panel.getParent();
        // daftar daur ulang tidak aman dipinjam isinya
        if (home instanceof AdapterView || home.getClass().getName().contains("Recycler")) return false;
        final int index = home.indexOfChild(panel);
        final ViewGroup.LayoutParams old = panel.getLayoutParams();
        final int visibility = panel.getVisibility();
        float d = a.getResources().getDisplayMetrics().density;

        final FrameLayout shade = new FrameLayout(a);
        shade.setBackgroundColor(0x99000000);
        ScrollView scroll = new ScrollView(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xD9206890);
        g.setStroke((int) d, 0xCCFFFFFF);
        g.setCornerRadius(20 * d);
        scroll.setBackground(g);
        scroll.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));
        scroll.setClickable(true);
        home.removeView(panel);
        panel.setVisibility(View.VISIBLE);
        scroll.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        {
            android.util.DisplayMetrics m = a.getResources().getDisplayMetrics();
            shade.addView(scroll, new FrameLayout.LayoutParams(
                    (int) (m.widthPixels * 0.8f), -2, Gravity.CENTER));
        }
        final ScrollView box = scroll;
        shade.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { // ketuk di luar panel untuk menutup
                box.removeView(panel);
                panel.setVisibility(visibility);
                home.addView(panel, Math.min(index, home.getChildCount()), old);
                ((ViewGroup) shade.getParent()).removeView(shade);
                overlay = null;
            }
        });
        a.addContentView(shade, new FrameLayout.LayoutParams(-1, -1));
        overlay = shade;
        return true;
    }

    static View find(View v, String want, boolean prefix) {
        if (v instanceof TextView) {
            String x = ((TextView) v).getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            if (prefix ? x.startsWith(want) : x.equals(want)) return v;
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View r = find(((ViewGroup) v).getChildAt(i), want, prefix);
                if (r != null) return r;
            }
        return null;
    }

    static View findText(View v, String want) {
        if (v instanceof TextView && v.isShown()
                && ((TextView) v).getText().toString().trim().equalsIgnoreCase(want)) return v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View r = findText(((ViewGroup) v).getChildAt(i), want);
                if (r != null) return r;
            }
        return null;
    }

    // nama game di tengah layar = game yang sedang dipilih
    static void rememberGame(TextView t) {
        if (buttonGlass == null || !buttonGlass.host.isShown()) return;
        int[] p = pos(t);
        View r = t.getRootView();
        if (Math.abs(p[0] + t.getWidth() / 2 - r.getWidth() / 2) < r.getWidth() / 10
                && Math.abs(p[1] + t.getHeight() / 2 - r.getHeight() / 2) < r.getHeight() / 8)
            game = t.getText().toString().trim();
    }

    static android.graphics.drawable.Drawable gameIcon(android.content.Context c) {
        if (game.equals(iconFor)) return icon;
        iconFor = game;
        icon = null;
        android.content.pm.PackageManager pm = c.getPackageManager();
        for (android.content.pm.ApplicationInfo i : pm.getInstalledApplications(0))
            if (game.equalsIgnoreCase(pm.getApplicationLabel(i).toString().trim())) {
                icon = pm.getApplicationIcon(i);
                break;
            }
        return icon;
    }

    // caption "SMOOTH 0 · BLUR 0 · PIXEL 0": view di atasnya adalah kotak preview
    static void grafisPanel(TextView caption) {
        if (!(caption.getParent() instanceof ViewGroup)) return;
        ViewGroup col = (ViewGroup) caption.getParent();
        int i = col.indexOfChild(caption);
        android.graphics.drawable.Drawable pic = gameIcon(caption.getContext());
        if (i > 0 && pic != null) {
            View box = col.getChildAt(i - 1);
            if (box instanceof ImageView) {
                if (((ImageView) box).getDrawable() != pic) ((ImageView) box).setImageDrawable(pic);
            } else if (android.os.Build.VERSION.SDK_INT >= 23 && box.getForeground() != pic) {
                box.setForeground(pic);
            }
        }
        // pindahkan judul "TEXTURE GRAFIS BY REXZZ" ke atas preview dan seekbar
        View row = col;
        if (!(row.getParent() instanceof LinearLayout)) return;
        LinearLayout section = (LinearLayout) row.getParent();
        if (section.getOrientation() != LinearLayout.VERTICAL) {
            row = section;
            if (!(row.getParent() instanceof LinearLayout)) return;
            section = (LinearLayout) row.getParent();
        }
        View head = findText(section, "texture grafis by rexzz");
        if (head == null || head.getParent() != section) return;
        final LinearLayout sec = section;
        final View h = head, r = row;
        if (sec.indexOfChild(h) > sec.indexOfChild(r))
            sec.post(new Runnable() {
                public void run() {
                    if (h.getParent() != sec) return;
                    sec.removeView(h);
                    sec.addView(h, sec.indexOfChild(r));
                }
            });
    }

    private static View title;
    private static TextView brand;
    private static final java.util.ArrayList<View> status = new java.util.ArrayList<View>();

    // judul ke tengah, status mouse/keyboard ke bawah logo G, teks kecil di samping logo
    static void header(Activity a, View root) {
        if (title == null || title.getWidth() == 0 || title.getRootView() != root) return;
        float d = a.getResources().getDisplayMetrics().density;
        int[] t = pos(title);
        ImageView logo = findLogo(root, t);
        moveTo(title, (root.getWidth() - title.getWidth()) / 2, (int) (4 * d));
        if (brand == null || brand.getContext() != a) {
            brand = new TextView(a);
            brand.setText("GGMP BY REXZZ");
            brand.setTextSize(11);
            brand.setTextColor(0xFFFFFFFF);
            brand.setTypeface(Typeface.DEFAULT_BOLD);
            brand.setShadowLayer(4, 0, 1, 0xFF000000);
            a.addContentView(brand, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));
        }
        brand.setVisibility(title.isShown() ? View.VISIBLE : View.GONE);
        if (logo == null) return;
        int[] l = pos(logo);
        moveTo(brand, (int) (l[0] + logo.getWidth() + 8 * d),
                l[1] + (logo.getHeight() - brand.getHeight()) / 2);
        java.util.Collections.sort(status, new java.util.Comparator<View>() {
            public int compare(View x, View y) { return pos(x)[0] - pos(y)[0]; }
        });
        int x = l[0];
        for (View v : status) {
            moveTo(v, x, (int) (l[1] + logo.getHeight() + 8 * d));
            x += v.getWidth() + (int) (8 * d);
        }
    }

    static int[] pos(View v) {
        int[] p = new int[2];
        v.getLocationInWindow(p);
        return p;
    }

    static void moveTo(View v, int x, int y) {
        int[] p = pos(v);
        if (p[0] == x && p[1] == y) return;
        for (ViewParent q = v.getParent(); q instanceof ViewGroup; q = q.getParent()) {
            ((ViewGroup) q).setClipChildren(false);
            ((ViewGroup) q).setClipToPadding(false);
        }
        v.setTranslationX(v.getTranslationX() + x - p[0]);
        v.setTranslationY(v.getTranslationY() + y - p[1]);
    }

    // logo = gambar di pojok kiri atas
    static ImageView findLogo(View v, int[] t) {
        if (v instanceof ImageView && v.isShown() && v.getWidth() > 0 && v.getWidth() < v.getRootView().getWidth() / 8) {
            int[] p = pos(v);
            if (p[0] < v.getRootView().getWidth() / 8 && Math.abs(p[1] - t[1]) < v.getHeight()) return (ImageView) v;
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ImageView r = findLogo(((ViewGroup) v).getChildAt(i), t);
                if (r != null) return r;
            }
        return null;
    }

    // naik sampai ketemu kotak (latar) pembungkus teks
    static View box(View v) {
        while (v.getBackground() == null && v.getParent() instanceof View
                && ((View) v.getParent()).getWidth() < v.getRootView().getWidth() / 2)
            v = (View) v.getParent();
        return v;
    }

    static void scan(View v) {
        if (v instanceof TextView && v.isShown()) {
            String x = ((TextView) v).getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
            rememberGame((TextView) v);
            if (x.startsWith("smooth ") && x.contains("pixel")) grafisPanel((TextView) v);
            if (x.contains("mouse rexzz")) title = box(v);
            if (x.equals("terputus") || x.equals("terhubung") || x.equals("tidak terhubung")) status.add(box(v));
        }
        if (v instanceof TextView && ((TextView) v).getText().toString().replace("+", "").trim()
                .equalsIgnoreCase("tambahkan game")) {
            View b = v;
            while (!b.hasOnClickListeners() && b.getParent() instanceof View) b = (View) b.getParent();
            if (b.hasOnClickListeners()) addSource = b;
        }
        Drawable bg = v.getBackground();
        if (bg != null && bg.getClass().getName().equals("radial.TabUi$Trapezoid"))
            {
            if (buttonGlass == null || buttonGlass.host != v) buttonGlass = new Glass(v, true);
            v.setBackground(buttonGlass);
        }
        if (v.getBackground() instanceof Glass && ((Glass) v.getBackground()).button)
            stickBottom(v);
        if (v instanceof LinearLayout && isRail((LinearLayout) v) && !(bg instanceof Glass))
            rail((LinearLayout) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) scan(g.getChildAt(i));
        }
    }

    static void stickBottom(View v) {
        if (v.getHeight() == 0) return;
        int[] pos = new int[2];
        v.getLocationInWindow(pos);
        int gap = v.getRootView().getHeight() - (pos[1] + v.getHeight());
        if (gap == 0) return;
        for (ViewParent p = v.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ((ViewGroup) p).setClipChildren(false);
            ((ViewGroup) p).setClipToPadding(false);
        }
        v.setTranslationY(v.getTranslationY() + gap);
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
        final View[] current = new View[1];
        for (int i = 0; i < l.getChildCount(); i++)
            l.getChildAt(i).setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) {
                    if (e.getAction() == MotionEvent.ACTION_UP) select(l, glass, current, v);
                    return false; // klik asli tetap jalan
                }
            });
        l.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            View fromTabUi;
            public boolean onPreDraw() {
                View sel = null;
                for (int i = 0; i < l.getChildCount(); i++) {
                    View c = l.getChildAt(i);
                    Drawable b = c.getBackground();
                    if (b == null) continue;
                    // TabUi memberi latar ke SEMUA ikon; yang aktif hanya yang warnanya tidak transparan
                    if (b instanceof android.graphics.drawable.GradientDrawable) {
                        android.content.res.ColorStateList cs =
                                ((android.graphics.drawable.GradientDrawable) b).getColor();
                        if (cs != null && Color.alpha(cs.getDefaultColor()) > 0) sel = c;
                    }
                    c.setBackground(null);
                }
                if (sel != null && sel != fromTabUi && sel.getHeight() > 0) {
                    fromTabUi = sel;
                    select(l, glass, current, sel);
                }
                return true;
            }
        });
    }

    static void select(LinearLayout l, Glass glass, View[] current, View sel) {
        if (current[0] == sel) return;
        for (int i = 0; i < l.getChildCount(); i++) // ikon aktif gelap agar terlihat di putih
            ((ImageView) l.getChildAt(i)).setColorFilter(l.getChildAt(i) == sel ? 0xFF15507A : 0xFFFFFFFF);
        glass.moveTo(sel.getTop(), sel.getBottom(), current[0] != null);
        current[0] = sel;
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
            anim = ValueAnimator.ofFloat(0f, 1f).setDuration(650);
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator va) {
                    float x = (Float) va.getAnimatedValue();
                    float fast = new DecelerateInterpolator(3f).getInterpolation(x);
                    float slow = x * x * x;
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
                    new int[]{0xCCFFFFFF, 0x22FFFFFF, 0x99FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
        }

        // trapesium tanpa garis bawah, menyatu dengan tepi layar
        void trapezoid(Canvas c) {
            float w = getBounds().width(), h = getBounds().height();
            float in = h * 0.9f, k = 14 * d;
            Path path = new Path();
            path.moveTo(0, h);
            path.lineTo(in - k * 0.6f, k * 0.7f);
            path.quadTo(in, 0, in + k, 0);
            path.lineTo(w - in - k, 0);
            path.quadTo(w - in, 0, w - in + k * 0.6f, k * 0.7f);
            path.lineTo(w, h);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xD9FFFFFF, 0x80FFFFFF, 0xA6FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            p.setShader(null);
            p.setColor(0xF2FFFFFF);
            c.drawPath(path, p);
            p.setColor(0xFF000000);
        }

        public void draw(Canvas c) {
            if (button) {
                trapezoid(c);
                return;
            }
            RectF r = new RectF(getBounds());
            r.inset(d, d);
            pane(c, r, r.width() / 2, 0x66FFFFFF, 0x33FFFFFF);
            if (bottom > top) {
                float side = 4 * d;
                RectF s = new RectF(r.left + side, top, r.right - side, bottom);
                pane(c, s, s.width() / 2, 0xF2FFFFFF, 0xB3FFFFFF);
            }
        }

        public void setAlpha(int a) { p.setAlpha(a); }
        public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
