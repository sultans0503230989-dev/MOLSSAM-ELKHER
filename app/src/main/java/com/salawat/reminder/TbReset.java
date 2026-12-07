package com.salawat.reminder;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** الزر الصغير اللي على يمين المسبحة العايمة: بيصفّر عدّاد الذكر الحالي. رسمة بس، اللمس بيتحسب في الخدمة. */
public class TbReset extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TbReset(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(d * 1.5f);
        ring.setColor(0xFFE8C46A);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xF20E1420);
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeWidth(d * 1.7f);
        arrow.setStrokeCap(Paint.Cap.ROUND);
        arrow.setColor(0xFFF2CBA4);
        setClickable(true);   // 46: الزرار بيمسك ضغطته بنفسه، مش بالحساب في الخدمة
        setFocusable(false);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f - ring.getStrokeWidth();
        cv.drawCircle(w / 2f, h / 2f, r, fill);
        cv.drawCircle(w / 2f, h / 2f, r, ring);
        float ar = r * 0.56f;
        RectF box = new RectF(w / 2f - ar, h / 2f - ar, w / 2f + ar, h / 2f + ar);
        cv.drawArc(box, -55f, 275f, false, arrow);
        double a = Math.toRadians(-55);
        float ax = w / 2f + ar * (float) Math.cos(a);
        float ay = h / 2f + ar * (float) Math.sin(a);
        Path p = new Path();
        p.moveTo(ax + ar * 0.30f, ay - ar * 0.34f);
        p.lineTo(ax + ar * 0.36f, ay + ar * 0.06f);
        p.lineTo(ax - ar * 0.06f, ay + ar * 0.02f);
        p.close();
        arrow.setStyle(Paint.Style.FILL);
        cv.drawPath(p, arrow);
    }
}
