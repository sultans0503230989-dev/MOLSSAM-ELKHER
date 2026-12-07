package com.salawat.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/**
 * المهام: تنبيه بيكتبه المستخدم لنفسه في يوم وساعة، مرة واحدة أو كل يوم.
 * التخزين في SharedPreferences والتذكير بالـAlarmManager، ونفس شكل إشعارات البرنامج.
 */
public class Tasks {

    static SharedPreferences P(Context c) { return c.getSharedPreferences("tasks", Context.MODE_PRIVATE); }

    static JSONArray all(Context c) {
        try { return new JSONArray(P(c).getString("l", "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    static void store(Context c, JSONArray a) { P(c).edit().putString("l", a.toString()).apply(); }

    static JSONObject find(Context c, String id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return o;
        }
        return null;
    }

    static int rc(String id) {
        int h = id.hashCode(); if (h < 0) h = -h;
        return 5000 + (h % 4000);
    }

    static PendingIntent pi(Context c, String id) {
        Intent i = new Intent(c, Alarm.class).setAction("TASK").putExtra("id", id)
                .setData(android.net.Uri.parse("salawat://task/" + id));
        return PendingIntent.getBroadcast(c, rc(id), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void cancel(Context c, String id) {
        try { c.getSystemService(AlarmManager.class).cancel(pi(c, id)); } catch (Throwable t) { }
    }

    /** الوقت الجاي للمهمة بالملي ثانية، أو -1 لو ملهاش وقت جاي. */
    static long nextAt(JSONObject o) {
        try {
            String d = o.optString("d", "");
            int t = o.optInt("t", -1);
            if (t < 0) return -1;
            String[] ps = d.split("-");
            if (ps.length != 3) return -1;
            Calendar now = Calendar.getInstance();
            Calendar cc = (Calendar) now.clone();
            cc.set(Calendar.YEAR, Integer.parseInt(ps[0]));
            cc.set(Calendar.MONTH, Integer.parseInt(ps[1]) - 1);
            cc.set(Calendar.DAY_OF_MONTH, Integer.parseInt(ps[2]));
            cc.set(Calendar.HOUR_OF_DAY, t / 60);
            cc.set(Calendar.MINUTE, t % 60);
            cc.set(Calendar.SECOND, 0);
            cc.set(Calendar.MILLISECOND, 0);
            if ("daily".equals(o.optString("r", "once"))) {
                if (cc.getTimeInMillis() <= now.getTimeInMillis() + 1000L) cc.add(Calendar.DAY_OF_YEAR, 1);
            } else if (cc.getTimeInMillis() <= now.getTimeInMillis() + 1000L) {
                return -1;
            }
            return cc.getTimeInMillis();
        } catch (Exception e) { return -1; }
    }

    static void schedule(Context c, JSONObject o) {
        try {
            String id = o.optString("id");
            if (id.length() == 0) return;
            cancel(c, id);
            if (!o.optBoolean("on", true)) return;
            long t = nextAt(o);
            if (t < 0) return;
            AlarmManager am = c.getSystemService(AlarmManager.class);
            PendingIntent p = pi(c, id);
            try {
                if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            }
        } catch (Throwable t) { }
    }

    static void scheduleAll(Context c) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null) schedule(c, o);
        }
    }

    /** وقت التنبيه: الإشعار بشكله المعتاد، والمهمة اليومية تفضل شغالة. */
    static void fire(Context c, String id) {
        JSONObject o = find(c, id);
        if (o == null || !o.optBoolean("on", true)) return;
        String x = o.optString("x", "").trim();
        if (x.length() == 0) x = "تذكير";
        Sched.notify(c, 20, "task", "تذكير", x, -1);
        if ("daily".equals(o.optString("r", "once"))) {
            schedule(c, o);
        } else {
            try {
                o.put("on", false);
                JSONArray a = all(c);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject e = a.optJSONObject(i);
                    if (e != null && id.equals(e.optString("id"))) a.put(i, o);
                }
                store(c, a);
            } catch (Exception e) { }
        }
    }
}
