package com.salawat.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 18: زرار «إيقاف الصوت» في إشعار الأذان (وكمان لما يفتح الإشعار نفسه).
 * بيقفل الصوت الحالي أي كان مصدره (أذان التطبيق، أذان المستخدم من ملف، ليلة الجمعة، جرس التنبيه)
 * ويشيل الإشعار، ويرجّع صوت الجهاز اللي كان متزوّد أثناء التشغيل.
 */
public class StopSnd extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        try { Sched.stopAll(c); } catch (Throwable t) { }
        try {
            if (i != null) {
                int id = i.getIntExtra("id", -1);
                if (id >= 0) {
                    android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) nm.cancel(id);
                }
            }
        } catch (Throwable t) { }
    }
}
