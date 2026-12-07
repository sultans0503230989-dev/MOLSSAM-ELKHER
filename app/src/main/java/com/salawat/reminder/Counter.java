package com.salawat.reminder;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 101: العدّاد المشترك — كل ضغطة بتتجمّع على الجهاز وبعدين تتبعت للـWorker في دفعة واحدة.
 *
 * القواعد اللي بنمشي عليها:
 *  - مفيش أي حاجة بتستنى الشبكة على الـUI thread، ومفيش أي exception بيطلع بره الكلاس.
 *  - الضغطات بتتخزن في SharedPreferences، فلو البرنامج اتقفل أو النت قطع مفيش ضغطة بتضيع.
 *  - الدفعة بتتبعت كل 20 ثانية (أو فورًا لما الصفحة تتقفل / البرنامج يروح للخلفية).
 *  - لو الطلب فشل: محاولتين وبعدين استنى شوية. 6 دفعات فاشلة ورا بعض = بنسيبها (مش بنلف للأبد).
 *  - سقف الـWorker 5000 لكل ذكر في الطلب الواحد، فبنبعت اللي في السقف والباقي في الدفعة اللي بعدها.
 */
public final class Counter {

    /** عنوان العدّاد (Cloudflare Worker على حساب أحمد). */
    public static final String BASE = "https://mosbaha-counter.ka20202014.workers.dev";

    /** المفاتيح الخمسة اللي العدّاد بيعرفها. */
    public static final String[] KEYS = {"salawat", "subhan", "hamd", "tahlil", "takbir"};

    static final String PF = "counter";
    static final String K_PEND = "pend";     // {"salawat":3,...} ضغطات لسه مااتبعتتش
    static final String K_FAILS = "fails";    // دفعات فاشلة ورا بعض
    static final String K_LAST = "last";      // وقت آخر نجاح

    static final long BATCH_MS = 20000L;      // كل قد إيه بنبعت الدفعة
    static final int TRIES = 2;               // محاولتين للطلب الواحد
    static final int GIVE_UP = 6;             // بعد كده بنسيب الدفعة
    static final int MAX_PER_REQ = 5000;      // سقف الـWorker لكل ذكر في الطلب
    static final int MAX_PER_KEY = 20000;     // سقف التخزين المحلي لكل ذكر
    static final int TIMEOUT = 8000;          // مهلة الاتصال والقراءة (ملي ثانية)

    static final Object LOCK = new Object();
    static final ExecutorService EX = Executors.newSingleThreadExecutor();   // الإرسال
    static volatile Handler H;

    /** الـHandler بيتعمل أول مرة بس (وعلى الـmain looper مهما كان اللي نادى). */
    static Handler h() {
        Handler x = H;
        if (x == null) {
            synchronized (LOCK) {
                if (H == null) H = new Handler(Looper.getMainLooper());
                x = H;
            }
        }
        return x;
    }
    static boolean flushing = false;
    static boolean scheduled = false;

    private Counter() { }

    static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences(PF, Context.MODE_PRIVATE);
    }

    /* ======================= الإضافة ======================= */

    /** +n للذكر اللي اسمه كذا. لو الاسم مش من الخمسة، مفيش حاجة بتتسجل. */
    public static void addDhikr(Context c, String dhikr, int n) {
        try { add(c, keyFor(dhikr), n); } catch (Throwable t) { }
    }

    /** +n لمفتاح معروف (salawat / subhan / hamd / tahlil / takbir). */
    public static void add(Context c, String key, int n) {
        try {
            if (c == null || key == null || n <= 0) return;
            synchronized (LOCK) {
                JSONObject o = pend(c);
                int cur = o.optInt(key, 0);
                if (cur >= MAX_PER_KEY) return;
                int add = Math.min(n, MAX_PER_KEY - cur);
                o.put(key, cur + add);
                p(c).edit().putString(K_PEND, o.toString()).apply();
            }
            schedule(c);
        } catch (Throwable t) { }
    }

    /** اسم الذكر ← مفتاح العدّاد. بندوّر على الجذر بعد ما نشيل التشكيل وأشكال الألف. */
    public static String keyFor(String dhikr) {
        String t = norm(dhikr);
        if (t.length() == 0) return null;
        if (t.contains("لا اله الا")) return "tahlil";
        if (t.contains("صل")) return "salawat";
        if (t.contains("الله اكبر")) return "takbir";
        if (t.contains("سبحان")) return "subhan";
        if (t.contains("الحمد")) return "hamd";
        return null;
    }

    /** توحيد شكل النص العربي: من غير تشكيل ولا تطويل، وألف/ياء/تاء موحّدة، ومسافة واحدة. */
    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x064B && ch <= 0x0652) continue;          // التشكيل
            if (ch == 0x0670 || ch == 0x0640) continue;          // ألف خنجرية / تطويل
            if (ch == 0x0623 || ch == 0x0625 || ch == 0x0622 || ch == 0x0671) ch = 0x0627; // أ إ آ ٱ → ا
            else if (ch == 0x0649) ch = 0x064A;                  // ى → ي
            else if (ch == 0x0629) ch = 0x0647;                  // ة → ه
            else if (ch == 0x0624) ch = 0x0648;                  // ؤ → و
            else if (ch == 0x0626) ch = 0x064A;                  // ئ → ي
            if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' || ch == 0x00A0) {
                if (b.length() > 0 && b.charAt(b.length() - 1) != ' ') b.append(' ');
                continue;
            }
            b.append(ch);
        }
        return b.toString().trim();
    }

    /* ======================= الإرسال ======================= */

    /** بنجهّز دفعة بعد 20 ثانية (مرة واحدة بس، مش لكل ضغطة). */
    static void schedule(final Context c) {
        synchronized (LOCK) {
            if (scheduled) return;
            scheduled = true;
        }
        final Context app = c.getApplicationContext();
        h().postDelayed(new Runnable() {
            public void run() {
                synchronized (LOCK) { scheduled = false; }
                flush(app, 0L);
            }
        }, BATCH_MS);
    }

    /** يبعت اللي متجمّع حالًا (لما الصفحة تتقفل أو البرنامج يروح للخلفية). */
    public static void flushNow(Context c) {
        try { if (c != null) flush(c, 0L); } catch (Throwable t) { }
    }

    /** أول تشغيل: لو فيه ضغطات متخزنة من مرة فاتت، بنبعتها. */
    public static void resume(Context c) {
        try {
            if (c == null) return;
            if (pend(c).length() == 0) return;
            schedule(c);
        } catch (Throwable t) { }
    }

    static void flush(final Context c, long delay) {
        final Context app = c.getApplicationContext();
        if (delay > 0L) {
            h().postDelayed(new Runnable() {
                public void run() { flush(app, 0L); }
            }, delay);
            return;
        }
        synchronized (LOCK) {
            if (flushing) return;
            if (pend(app).length() == 0) return;
            flushing = true;
        }
        EX.execute(new Runnable() {
            public void run() {
                JSONObject sent = null;
                boolean ok = false;
                try {
                    synchronized (LOCK) { sent = take(app); }
                    if (sent != null && sent.length() > 0) ok = post(app, sent);
                } catch (Throwable t) {
                    ok = false;
                } finally {
                    int fails;
                    synchronized (LOCK) {
                        flushing = false;
                        if (ok && sent != null) sub(app, sent);
                        fails = p(app).getInt(K_FAILS, 0);
                        if (ok) {
                            p(app).edit().putInt(K_FAILS, 0).putLong(K_LAST, System.currentTimeMillis()).apply();
                        } else {
                            fails++;
                            if (fails >= GIVE_UP) {
                                /* بلاش نلف للأبد: بنسيب الدفعة دي */
                                p(app).edit().putString(K_PEND, "{}").putInt(K_FAILS, 0).apply();
                                fails = 0;
                            } else {
                                p(app).edit().putInt(K_FAILS, fails).apply();
                            }
                        }
                    }
                    /* فيه لسه حاجة مستنية؟ نبعت تاني — بعد 20 ثانية، أو بعد انتظار أطول لو فشلنا */
                    boolean left;
                    synchronized (LOCK) { left = pend(app).length() > 0; }
                    if (left && fails > 0) flush(app, Math.min(30000L * fails, 300000L));
                    else if (left) flush(app, BATCH_MS);
                }
            }
        });
    }

    /** الضغطات المتجمّعة — نسخة للسقف اللي الـWorker بيقبله في الطلب الواحد. */
    static JSONObject take(Context c) {
        JSONObject out = new JSONObject();
        try {
            JSONObject o = pend(c);
            for (String k : KEYS) {
                int v = o.optInt(k, 0);
                if (v > 0) out.put(k, Math.min(v, MAX_PER_REQ));
            }
        } catch (Throwable t) { }
        return out;
    }

    /** بنشيل من المتجمّع اللي اتبعت فعلًا (والباقي بيفضل للدفعة اللي بعدها). */
    static void sub(Context c, JSONObject sent) {
        try {
            JSONObject o = pend(c);
            for (String k : KEYS) {
                int s = sent.optInt(k, 0);
                if (s <= 0) continue;
                int v = o.optInt(k, 0) - s;
                if (v <= 0) o.remove(k); else o.put(k, v);
            }
            p(c).edit().putString(K_PEND, o.toString()).apply();
        } catch (Throwable t) { }
    }

    static JSONObject pend(Context c) {
        try {
            String raw = p(c).getString(K_PEND, "");
            if (raw != null && raw.length() > 1) return new JSONObject(raw);
        } catch (Throwable t) { }
        return new JSONObject();
    }

    /* ======================= الشبكة ======================= */

    static boolean post(Context c, JSONObject body) {
        for (int i = 0; i < TRIES; i++) {
            HttpURLConnection cn = null;
            try {
                cn = (HttpURLConnection) new URL(BASE + "/add").openConnection();
                cn.setConnectTimeout(TIMEOUT);
                cn.setReadTimeout(TIMEOUT);
                cn.setRequestMethod("POST");
                cn.setDoOutput(true);
                cn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                cn.setRequestProperty("Accept", "application/json");
                byte[] b = body.toString().getBytes("UTF-8");
                cn.setFixedLengthStreamingMode(b.length);
                OutputStream os = cn.getOutputStream();
                os.write(b);
                os.flush();
                os.close();
                int code = cn.getResponseCode();
                drain(cn.getInputStream());
                if (code >= 200 && code < 300) return true;
            } catch (Throwable t) {
                /* النت قطع أو السيرفر مش رادّ — بنحاول تاني بعد لحظة */
            } finally {
                try { if (cn != null) cn.disconnect(); } catch (Throwable t) { }
            }
            if (i + 1 < TRIES) {
                try { Thread.sleep(2000L); } catch (Throwable t) { }
            }
        }
        return false;
    }

    static String drain(InputStream in) {
        if (in == null) return "";
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int k;
            while ((k = in.read(buf)) > 0) bo.write(buf, 0, k);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }
}
