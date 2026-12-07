package com.salawat.reminder;

import java.util.Calendar;
import java.util.Map;
import java.util.TreeMap;

/**
 * اختيار نافذة ساعة الاستجابة (العصر ← المغرب) من مواقيت الصلاة المحسوبة.
 * منطق خالص من غير أندرويد عشان يبقى قابل للاختبار على الـJVM.
 */
public class IstWin {

    /** أنواع الصلوات في المصفوفة اللي بتيجي من الصفحة */
    public static final int ASR = 0, MAGHRIB = 1;

    /** أيام ساعة الاستجابة — الأربعاء والجمعة. غيّر الأرقام هنا وبس لو الأيام اتغيرت. */
    public static final int[] DAYS = {Calendar.WEDNESDAY, Calendar.FRIDAY};

    /**
     * @param e صفوف {الوقت بالمللي ثانية, النوع} للصلوات المتاحة (أيام قدام)
     * @param notBefore ميقبلش نافذة بدايتها قبل الوقت ده
     * @return {العصر, المغرب} لأقرب أربعاء/جمعة، أو null لو مفيش
     */
    public static long[] pick(long[][] e, long notBefore) { return pickIn(e, notBefore, DAYS); }

    /** نفس الاختيار لكن ليوم واحد بس (الأربعاء لوحدها أو الجمعة لوحدها) — لعدّادين منفصلين في القايمة */
    public static long[] pickOn(long[][] e, long notBefore, int dow) { return pickIn(e, notBefore, new int[]{dow}); }

    static long[] pickIn(long[][] e, long notBefore, int[] want) {
        TreeMap<Long, long[]> days = new TreeMap<Long, long[]>();
        if (e != null) {
            for (long[] row : e) {
                if (row == null || row.length < 2) continue;
                long t = row[0];
                long d0 = dayStart(t);
                long[] v = days.get(Long.valueOf(d0));
                if (v == null) { v = new long[]{0, 0}; days.put(Long.valueOf(d0), v); }
                if (row[1] == ASR) v[0] = t;
                else if (row[1] == MAGHRIB) v[1] = t;
            }
        }
        for (Map.Entry<Long, long[]> en : days.entrySet()) {
            long asr = en.getValue()[0], mag = en.getValue()[1];
            if (asr <= 0 || mag <= 0 || mag <= asr) continue;
            Calendar cc = Calendar.getInstance();
            cc.setTimeInMillis(en.getKey().longValue());
            int dow = cc.get(Calendar.DAY_OF_WEEK);
            boolean ok = false;
            for (int d : want) if (d == dow) ok = true;
            if (!ok) continue;
            if (asr < notBefore) continue;
            return new long[]{asr, mag};
        }
        return null;
    }

    /** وسط الساعة */
    public static long mid(long[] w) { return w[0] + (w[1] - w[0]) / 2; }

    /** متوسط طول الساعة من الأزواج المتاحة (بين 30 و180 دقيقة)، وإلا 90 دقيقة */
    public static long length(long[][] e) {
        if (e == null) return 90 * 60000L;
        long sum = 0; int n = 0;
        for (long[] a : e) {
            if (a == null || a.length < 2 || a[1] != ASR) continue;
            for (long[] b : e) {
                if (b == null || b.length < 2 || b[1] != MAGHRIB) continue;
                long d = b[0] - a[0];
                if (d > 0 && d <= 6 * 3600000L) { sum += d; n++; break; }
            }
        }
        if (n == 0) return 90 * 60000L;
        long v = sum / n;
        if (v < 30 * 60000L) v = 30 * 60000L;
        if (v > 180 * 60000L) v = 180 * 60000L;
        return v;
    }

    static long dayStart(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
