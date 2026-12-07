package com.salawat.reminder;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

import org.json.JSONArray;

import java.util.ArrayList;

/** الحالة المشتركة للمسبحة العايمة: العدّاد، قائمة الأذكار، السكين، التشغيل. */
public class Tasbih {
    public static final String P = "tasbih";
    public static final String SKIN_GREEN = "green", SKIN_CREAM = "cream", SKIN_NAVY = "navy",
            SKIN_BLACK = "black", SKIN_GOLD = "gold", SKIN_WHITE = "white";

    static SharedPreferences p(Context c) { return c.getSharedPreferences(P, Context.MODE_PRIVATE); }

    /** الذكر الحالي في العايمة، وقائمة الأذكار هي نفسها اللي هتستخدمها إدارة الأذكار. */
    public static ArrayList<String> list(Context c) {
        ArrayList<String> out = new ArrayList<>();
        String raw = p(c).getString("adk", "");
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                String s = a.optString(i, "").trim();
                if (s.length() > 0) out.add(s);
            }
        } catch (Exception ignored) { }
        if (out.isEmpty()) {
            out.add("سبحان الله");
            out.add("الحمد لله");
            out.add("لا إله إلا الله");
            out.add("الله أكبر");
        }
        return out;
    }

    public static void setList(Context c, ArrayList<String> items) {
        JSONArray a = new JSONArray();
        for (String s : items) if (s != null && s.trim().length() > 0) a.put(s.trim());
        p(c).edit().putString("adk", a.toString()).apply();
    }

    public static int idx(Context c) {
        ArrayList<String> l = list(c);
        int i = p(c).getInt("idx", 0);
        return (i % l.size() + l.size()) % l.size();
    }

    public static void idx(Context c, int i) { p(c).edit().putInt("idx", i).apply(); }

    public static int count(Context c) { return p(c).getInt("count", 0); }

    public static void count(Context c, int v) { p(c).edit().putInt("count", Math.max(0, v)).apply(); }

    public static String skin(Context c) {
        String s = p(c).getString("skin", SKIN_GREEN);
        return ok(s) ? s : SKIN_GREEN;
    }

    static boolean ok(String s) {
        return SKIN_GREEN.equals(s) || SKIN_CREAM.equals(s) || SKIN_NAVY.equals(s)
                || SKIN_BLACK.equals(s) || SKIN_GOLD.equals(s) || SKIN_WHITE.equals(s);
    }

    public static void skin(Context c, String s) {
        if (!ok(s)) s = SKIN_GREEN;
        p(c).edit().putString("skin", s).apply();
    }

    public static boolean on(Context c) { return p(c).getBoolean("on", false); }

    public static void on(Context c, boolean v) { p(c).edit().putBoolean("on", v).apply(); }

    /** الحالة الكاملة (قائمة + عدّاد كل ذكر + المختار) — نفس شكل الصفحة. */
    public static TbState load(Context c) {
        TbState s = new TbState();
        s.list.addAll(list(c));
        String raw = p(c).getString("counts", "");
        try {
            org.json.JSONObject o = new org.json.JSONObject(raw.length() == 0 ? "{}" : raw);
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                s.counts.put(k, Integer.valueOf(Math.max(0, o.optInt(k, 0))));
            }
        } catch (Exception ignored) { }
        // توافق مع النسخ القديمة: العدّاد القديم كان رقم واحد للذكر الحالي
        int old = p(c).getInt("count", 0);
        if (s.counts.isEmpty() && old > 0) s.setCount(s.cur(), old);
        s.setIdx(p(c).getInt("idx", 0));
        return s;
    }

    public static void store(Context c, TbState s) {
        org.json.JSONObject o = new org.json.JSONObject();
        try {
            for (java.util.Map.Entry<String, Integer> e : s.counts.entrySet())
                o.put(e.getKey(), e.getValue().intValue());
        } catch (Exception ignored) { }
        p(c).edit().putString("counts", o.toString())
                .putInt("idx", s.idx)
                .putInt("count", s.curCount())
                .apply();
    }

    public static boolean canDraw(Context c) {
        try { return Settings.canDrawOverlays(c); } catch (Exception e) { return false; }
    }

    public static void start(Context c) {
        if (!on(c) || !canDraw(c)) return;
        try { c.startForegroundService(new Intent(c, TasbihService.class)); } catch (Exception e) {
            try { c.startService(new Intent(c, TasbihService.class)); } catch (Exception ignored) { }
        }
    }

    public static void stop(Context c) {
        try { c.stopService(new Intent(c, TasbihService.class)); } catch (Exception ignored) { }
    }

    public static int res(String skin) {
        if (SKIN_CREAM.equals(skin)) return R.drawable.tasbih_cream;
        if (SKIN_NAVY.equals(skin)) return R.drawable.tasbih_navy;
        if (SKIN_BLACK.equals(skin)) return R.drawable.tasbih_black;
        if (SKIN_GOLD.equals(skin)) return R.drawable.tasbih_gold;
        if (SKIN_WHITE.equals(skin)) return R.drawable.tasbih_white;
        return R.drawable.tasbih_green;
    }
}
