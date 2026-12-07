package com.salawat.reminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Matrix;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;

/**
 * المسبحة العايمة: نافذة عايمة فوق باقي التطبيقات.
 * الصورة الأصلية بتاعته بتترسم زي ما هي (مفيش قص للملف)، والنافذة على قد الجهاز بس.
 * العدّاد والذكر بيتحطوا فوق شاشة الجهاز ويغطوا المطبوع فيها.
 */
public class TasbihService extends Service {

    static final String CH = "tasbih_float";
    static final String TB = "com.salawat.reminder.TB";   // إشعار بين العايمة والصفحة
    static final int NID = 9;

    // مكان الجهاز جوه الصورة الأصلية 2752×1536 (مقاس من قناة الشفافية)
    static final float BX0 = 0.361f, BY0 = 0.101f, BX1 = 0.641f, BY1 = 0.897f;
    // دايرة الشاشة السودة في الصورة اللي بيتغطى نصها المطبوع (مقيسة على الصورة الأصلية)
    // مقاسة على الصورة الأصلية 2752×1536 (نفس نظام BX/BY): دايرة الشاشة السودة كاملة
    static final float TX0 = 0.3979f, TY0 = 0.1634f, TX1 = 0.6017f, TY1 = 0.5348f;
    // نِسَب جوه صندوق الجهاز
    static final float PX0 = (TX0 - BX0) / (BX1 - BX0), PX1 = (TX1 - BX0) / (BX1 - BX0);
    static final float PY0 = (TY0 - BY0) / (BY1 - BY0), PY1 = (TY1 - BY0) / (BY1 - BY0);
    static final float CY = 0.2475f;  // سنتر العدّاد
    static final float DY = 0.401f;   // سنتر الذكر
    static final float BTN_Y = 0.700f, BTN_R = 0.160f;
    static final float RST_CX = 0.863f;   // سنتر زرار التصفير الصغير: على حرف الشاشة من ناحية اليمين
    static final float RST_CY = 0.313f;   // سنتره رأسياً (نسبة من ارتفاع النافذة)
    static final int RST_VIS = 26;        // قطر الدايره الظاهرة بالـdp
    static final int RST_HIT = 34;        // قطر مساحة اللمس بالـdp (مش أقل من 32)
    /* 42: زر الإغلاق ✕ اتنقل على الناحية التانية (الشمال) — زرار التصفير فضل مكانه على اليمين */
    static final float CLS_CX = 0.137f;   // سنتر زر الإغلاق ✕: على حرف النافذة من ناحية الشمال
    static final float CLS_CY = 0.145f;   // فوق التصفير، بره منطقة النص المطبوع
    static final int CLS_VIS = 26;        // قطر زر الإغلاق بالـdp
    static final int CLS_HIT = 40;        // مساحة لمسه بالـdp
    // مقاس النافذة من عرض شاشة الجهاز
    static final float WIN_FRAC = 0.34f;
    static final int WIN_MIN_DP = 88, WIN_MAX_DP = 132;

    WindowManager wm;
    WindowManager.LayoutParams lp;
    FrameLayout root;
    TbFace face;
    TbState st;
    String skin;
    boolean dragging, moved;
    float downX, downY;
    int startX, startY;
    long downAt;
    final Handler h = new Handler(Looper.getMainLooper());
    static TasbihService INST;
    static volatile boolean APP_FG;

    /** التطبيق نفسه في المقدمة: نخفي النافذة العايمة عشان متغطيش الكروت ولا القراءة. */
    public static void appFg(Context c, boolean f) {
        APP_FG = f;
        final TasbihService s = INST;
        if (s != null) s.h.post(new Runnable() { public void run() { s.applyVis(); } });
    }

    void applyVis() {
        if (root == null || lp == null) return;
        try {
            boolean attached = root.getParent() != null;
            /* 47: المسبحة تفضل عايمة فوق كل حاجة — حتى فوق تطبيق صلوات الفتوحات نفسه (طلب أحمد).
               قبل كده كنا بنشيل النافذة أول ما أي شاشة من التطبيق تفتح، فكانت بتختفي جوه التطبيق. */
            if (!attached) wm.addView(root, lp);
        } catch (Throwable ignored) { }
    }
    Runnable longPress;
    android.content.BroadcastReceiver rx;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        INST = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        st = Tasbih.load(this);
        skin = Tasbih.skin(this);
        rx = new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, Intent i) {
                if (i == null || !TB.equals(i.getAction())) return;
                st = Tasbih.load(TasbihService.this);   // الصفحة غيّرت حاجة
                if (root != null) paint();
            }
        };
        try {
            android.content.IntentFilter f = new android.content.IntentFilter(TB);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(rx, f, android.content.Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(rx, f);
        } catch (Throwable ignored) { }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // 19: الإغلاق الكامل من إشعار الخدمة
        if (intent != null && "CLOSE".equals(intent.getAction())) { Tasbih.on(this, false); stopSelf(); return START_NOT_STICKY; }
        if (!Tasbih.canDraw(this)) { stopSelf(); return START_NOT_STICKY; }
        fg();
        if (root == null) {
            try { show(); } catch (Throwable t) { root = null; stopSelf(); }
        }
        return START_STICKY;
    }

    void fg() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH, "المسبحة العايمة", NotificationManager.IMPORTANCE_MIN);
                ch.setShowBadge(false);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }
            PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CH) : new Notification.Builder(this);
            b.setSmallIcon(R.drawable.ic_stat_logo)
                    .setContentTitle("المسبحة العايمة")
                    .setContentText("شغالة فوق الشاشة")
                    .setOngoing(true)
                    .setContentIntent(pi);
            // 19: إغلاق كامل للمسبحة العايمة من الإشعار
            PendingIntent cl = PendingIntent.getService(this, 1,
                    new Intent(this, TasbihService.class).setAction("CLOSE"),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat_logo),
                    "إغلاق المسبحة", cl).build());
            startForeground(NID, b.build());
        } catch (Throwable ignored) { }
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    TbReset rst;
    TbClose cls;

    void show() {
        root = new FrameLayout(this);
        root.setClipChildren(true);
        /* 51: اتجاه النافذة ثابت LTR عشان أي حساب جوه النافذة مايتقلبش مع لغة الجهاز */
        root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);
        face = new TbFace(this);
        root.addView(face, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        rst = new TbReset(this);
        root.addView(rst);
        cls = new TbClose(this);
        root.addView(cls);
        /* 46: كل زرار بيمسك ضغطته بنفسه — عشان ضغطة ✕ ماتروحش للجسم وتتحسب عدّ أو سحب */
        rst.setOnClickListener(v -> reset());
        cls.setOnClickListener(v -> close());

        // النافذة على قد شاشة الجهاز: نسبة من العرض وبحد أدنى وأقصى بالـdp
        int sw0 = getResources().getDisplayMetrics().widthPixels;
        int w = Math.round(sw0 * WIN_FRAC);
        w = Math.min(dp(WIN_MAX_DP), Math.max(dp(WIN_MIN_DP), w));
        int ht = Math.round(w * (BY1 - BY0) * 1536f / ((BX1 - BX0) * 2752f));

        lp = new WindowManager.LayoutParams(w, ht,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = Tasbih.p(this).getInt("x", -1);
        lp.y = Tasbih.p(this).getInt("y", -1);
        if (lp.x < 0) lp.x = getResources().getDisplayMetrics().widthPixels - w - dp(10);
        if (lp.y < 0) lp.y = Math.round(getResources().getDisplayMetrics().heightPixels * 0.52f);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        if (lp.x > sw - w) lp.x = Math.max(0, sw - w);
        if (lp.y > sh - ht) lp.y = Math.max(0, sh - ht);

        face.setSkin(Tasbih.res(skin));
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> placeCircles());

        touch();
        wm.addView(root, lp);
        applyVis();
        paint();
    }

    /** حجم زرار الإغلاق/التصفير على قد عرض النافذة. */
    int btnSize(int w) {
        return Math.max(dp(16), Math.min(dp(26), Math.round(w * 0.105f)));
    }

    /** الأزرار على حرف الجهاز، بحجم مناسب للنافذة. */
    void placeCircles() {
        if (root == null) return;
        int w = root.getWidth(), ht = root.getHeight();
        if (w <= 0 || ht <= 0) return;
        int sz = btnSize(w);
        placeCircle(rst, w, ht, RST_CX, RST_CY, sz);
        placeCircle(cls, w, ht, CLS_CX, CLS_CY, sz);
    }

    /** الدايره بتتحط جوه النافذة وبتمنع أي قص عند الحرف. */
    void placeCircle(View v, int w, int ht, float cx, float cy, int size) {
        if (v == null) return;
        android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(size, size);
        /* 51: gravity مطلق (TOP|LEFT) — قبل كده كان START، والواجهة عربي RTL، فالهامش بيتحسب من اليمين
           والزرارين كانوا بيقعدوا فوق بعض على اليمين. دلوقتي leftMargin هو اليسار مهما كان اتجاه الواجهة. */
        p.gravity = Gravity.TOP | Gravity.LEFT;
        int l = Math.round(w * cx - size / 2f);
        int t = Math.round(ht * cy - size / 2f);
        l = Math.max(0, Math.min(l, w - size));
        t = Math.max(0, Math.min(t, ht - size));
        p.leftMargin = l;
        p.topMargin = t;
        v.setLayoutParams(p);
    }

    boolean hitCircle(float x, float y, int w, int ht, float cx, float cy, int hitDp) {
        double dx = x - w * cx, dy = y - ht * cy;
        return Math.hypot(dx, dy) <= dp(hitDp) / 2.0;
    }

    void paint() {
        if (face == null) return;
        st.list.clear();
        st.list.addAll(Tasbih.list(this));
        st.clamp();
        face.setText(String.valueOf(st.curCount()), st.cur());
    }

    void touch() {
        root.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    /* 46: لو اللمسة على ✕ أو التصفير، مانبدأش سحب ولا ضغطة طويلة */
                    if (onCircle(e.getX(), e.getY())) return false;
                    dragging = true; moved = false;
                    downX = e.getRawX(); downY = e.getRawY();
                    startX = lp.x; startY = lp.y; downAt = System.currentTimeMillis();
                    longPress = () -> { if (dragging && !moved) { reset(); dragging = false; } };
                    h.postDelayed(longPress, 650);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging) return true;
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                        moved = true;
                        if (longPress != null) h.removeCallbacks(longPress);
                    }
                    if (moved) {
                        lp.x = startX + Math.round(dx);
                        lp.y = startY + Math.round(dy);
                        try { wm.updateViewLayout(root, lp); } catch (Throwable ignored) { }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (longPress != null) h.removeCallbacks(longPress);
                    dragging = false;
                    if (moved) { clampPos(); save(); return true; }
                    if (System.currentTimeMillis() - downAt >= 650) return true;
                    tap(e.getX(), e.getY());
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    if (longPress != null) h.removeCallbacks(longPress);
                    dragging = false;
                    if (moved) { clampPos(); save(); }
                    return true;
            }
            return false;
        });
    }

    /** هل النقطة جوه دايرة ✕ أو التصفير؟ */
    /** مركز الزرار اللي اترسم فعلاً — من حدوده الحقيقية مش من النسبة. */
    float vcx(View v) { return v == null ? -1f : (v.getLeft() + v.getRight()) / 2f; }
    float vcy(View v) { return v == null ? -1f : (v.getTop() + v.getBottom()) / 2f; }

    /** هل النقطة جوه مساحة لمس الزرار؟ الحساب على مكانه الحقيقي عشان يطابق المرسوم بالظبط. */
    boolean hitView(View v, float x, float y, int hitDp) {
        if (v == null || v.getWidth() <= 0) return false;
        float r = Math.max(dp(hitDp) / 2f, Math.max(v.getWidth(), v.getHeight()) / 2f);
        return Math.hypot(x - vcx(v), y - vcy(v)) <= r;
    }

    boolean onCircle(float x, float y) {
        if (root == null) return false;
        if (root.getWidth() <= 0 || root.getHeight() <= 0) return false;
        return hitView(cls, x, y, CLS_HIT) || hitView(rst, x, y, RST_HIT);
    }

    void tap(float x, float y) {
        int w = root.getWidth(), ht = root.getHeight();
        if (w <= 0 || ht <= 0) return;
        if (hitView(cls, x, y, CLS_HIT)) { close(); return; }
        if (hitView(rst, x, y, RST_HIT)) { reset(); return; }
        double cx = w * 0.5, cy = ht * BTN_Y, r = ht * BTN_R;
        if (Math.hypot(x - cx, y - cy) <= r) { bump(); return; }
        if (y > ht * 0.10 && y < ht * 0.55) next();
    }

    void bump() {
        st.bump();
        Tasbih.store(this, st);
        /* 101: ضغطة المسبحة العايمة بتتحسب في العدّاد المشترك زي ضغطة الصفحة بالظبط */
        Counter.addDhikr(this, st.cur(), 1);
        paint();
        vib(18);
        ping();
    }

    /** تصفير عدّاد الذكر الحالي. الإجمالي في الصفحة بيتأثر لأنه مجموع العدادات. */
    void reset() {
        st.reset();
        Tasbih.store(this, st);
        paint();
        vib(40);
        ping();
    }

    void next() {
        st.next();
        Tasbih.store(this, st);
        paint();
        vib(12);
        ping();
    }

    /** يقول للصفحة إن فيه تغيير عشان تحدّث نفسها لو مفتوحة. */
    void ping() {
        try { sendBroadcast(new Intent(TB).setPackage(getPackageName())); } catch (Throwable ignored) { }
    }

    void vib(int ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26)
                    v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
                else v.vibrate(ms);
            }
        } catch (Throwable ignored) { }
    }

    void save() {
        try { Tasbih.p(this).edit().putInt("x", lp.x).putInt("y", lp.y).apply(); } catch (Throwable ignored) { }
    }

    /** بيمنع النافذة إنها تقعد برة الشاشة. */
    void clampPos() {
        try {
            int sw = getResources().getDisplayMetrics().widthPixels;
            int sh = getResources().getDisplayMetrics().heightPixels;
            int w = root != null && root.getWidth() > 0 ? root.getWidth() : lp.width;
            int ht = root != null && root.getHeight() > 0 ? root.getHeight() : lp.height;
            lp.x = Math.max(0, Math.min(lp.x, sw - w));
            lp.y = Math.max(0, Math.min(lp.y, sh - ht));
            wm.updateViewLayout(root, lp);
        } catch (Throwable ignored) { }
    }

    /** إغلاق المسبحة من النافذة نفسها: بيوقف الخدمة ويحفظ إنها مقفولة. */
    void close() {
        Tasbih.on(this, false);
        ping();
        stopSelf();
    }

    /** تحديث فوري للسكين في المسبحة العايمة الشغالة، من غير إعادة تشغيل الخدمة. */
    public static void restyleAll() {
        final TasbihService s = INST;
        if (s == null) return;
        s.h.post(new Runnable() { public void run() { try { s.restyle(); } catch (Throwable ignored) { } } });
    }

    /** بيتنادى لما سكين التطبيق يتغير. */
    public void restyle() {
        skin = Tasbih.skin(this);
        if (face != null) face.setSkin(Tasbih.res(skin));
        if (root != null) root.post(this::placeCircles);
        paint();
    }

    @Override
    public void onDestroy() {
        try { if (rx != null) unregisterReceiver(rx); } catch (Throwable ignored) { }
        if (root != null) {
            save();
            try { wm.removeView(root); } catch (Throwable ignored) { }
            root = null;
        }
        INST = null;
        super.onDestroy();
    }
}
