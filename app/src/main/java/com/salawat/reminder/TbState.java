package com.salawat.reminder;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * حالة المسبحة المشتركة بين العايمة والصفحة: قائمة الأذكار، عدّاد كل ذكر، والذكر المختار.
 * منطق خالص من غير أندرويد، عشان يبقى قابل للاختبار على الـJVM.
 * العدادات متخزنة باسم الذكر زي ما الصفحة بتعمل بالظبط.
 */
public class TbState {
    public final ArrayList<String> list = new ArrayList<String>();
    public final HashMap<String, Integer> counts = new HashMap<String, Integer>();
    public int idx = 0;

    public String cur() { return (idx >= 0 && idx < list.size()) ? list.get(idx) : ""; }

    public int curCount() {
        Integer v = counts.get(cur());
        return v == null ? 0 : v.intValue();
    }

    public int total() {
        int t = 0;
        for (Integer v : counts.values()) if (v != null) t += v.intValue();
        return t;
    }

    /** +1 للذكر المختار. */
    public void bump() {
        String k = cur();
        if (k.length() == 0) return;
        counts.put(k, Integer.valueOf(curCount() + 1));
    }

    /** تصفير عدّاد الذكر المختار بس (الإجمالي بيتأثر لأنه مجموع العدادات). */
    public void reset() {
        String k = cur();
        if (k.length() == 0) return;
        counts.put(k, Integer.valueOf(0));
    }

    public void resetAll() { counts.clear(); }

    /** الذكر اللي بعده. */
    public void next() {
        if (!list.isEmpty()) idx = (idx + 1) % list.size();
    }

    public void setIdx(int i) {
        if (list.isEmpty()) { idx = 0; return; }
        int n = list.size();
        idx = ((i % n) + n) % n;
    }

    public void setCount(String k, int v) {
        if (k == null || k.length() == 0) return;
        counts.put(k, Integer.valueOf(Math.max(0, v)));
    }

    public void clamp() { setIdx(idx); }
}
