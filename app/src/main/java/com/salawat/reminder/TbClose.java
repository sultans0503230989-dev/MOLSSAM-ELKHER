package com.salawat.reminder;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** زر الإغلاق ✕ على المسبحة العايمة: رسمة بس، اللمس بيتحسب في الخدمة. */
public class TbClose extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint x = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TbClose(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(d * 1.5f);
        ring.setColor(0xFFE8C46A);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xF20E1420);
        x.setStyle(Paint.Style.STROKE);
        x.setStrokeWidth(d * 1.7f);
        x.setStrokeCap(Paint.Cap.ROUND);
        x.setColor(0xFFF2CBA4);
        setClickable(true);   // 46: الزرار بيمسك ضغطته بنفسه، مش بالحساب في الخدمة
        setFocusable(false);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f - ring.getStrokeWidth();
        cv.drawCircle(w / 2f, h / 2f, r, fill);
        cv.drawCircle(w / 2f, h / 2f, r, ring);
        float a = r * 0.40f;
        cv.drawLine(w / 2f - a, h / 2f - a, w / 2f + a, h / 2f + a, x);
        cv.drawLine(w / 2f + a, h / 2f - a, w / 2f - a, h / 2f + a, x);
    }
}
