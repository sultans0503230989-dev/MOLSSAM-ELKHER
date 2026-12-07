package com.salawat.reminder;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

/**
 * وش المسبحة العايمة كله في View واحد بيرسم بنفسه: الصورة الأصلية، غطا الشاشة، العدّاد والذكر.
 * مفيش Views فوق بعض ولا setX/LayoutParams، فمفيش حاجة تتزحزح، والنص بيتقص جوه دايرة الشاشة.
 * الصورة الأصلية بتتفكّ زي ما هي (من غير قص للملف) ويترسم منها صندوق الجهاز بس.
 */
public class TbFace extends View {
    private final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint cover = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint cp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint dp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private Bitmap bmp;
    private String count = "0", dhikr = "";
    private final Rect src = new Rect();
    private final RectF dst = new RectF();

    public TbFace(Context c) {
        super(c);
        Typeface tf = Typeface.createFromAsset(c.getAssets(), "fonts/Cairo.ttf");
        Typeface tfd = tf;
        try { tfd = Typeface.createFromAsset(c.getAssets(), "fonts/ScheherazadeNew-Bold.ttf"); } catch (Throwable ignored) { }
        cp.setTypeface(Typeface.create(tf, Typeface.BOLD));
        dp.setTypeface(tfd);
        cp.setColor(0xFFF2CBA4);
        dp.setColor(0xFFF2CBA4);
        cp.setTextAlign(Paint.Align.CENTER);
    }

    public void setSkin(int resId) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            o.inScaled = false;
            Bitmap b = BitmapFactory.decodeResource(getResources(), resId, o);
            if (b != null) bmp = b;
        } catch (Throwable ignored) { }
        invalidate();
    }

    /** الأرقام عربية-هندية زي صفحة المسبحة جوه التطبيق (٠١٢٣…) */
    static String ar(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + (ch - '0')) : ch);
        }
        return b.toString();
    }

    public void setText(String n, String d) {
        count = ar(n);
        dhikr = d == null ? "" : d;
        invalidate();
    }

    /** مركز ونص قطر دايرة الشاشة السودة جوه الـView. */
    static float cx(float w) { return (TasbihService.PX0 + TasbihService.PX1) / 2f * w; }
    static float cy(float h) { return (TasbihService.PY0 + TasbihService.PY1) / 2f * h; }
    static float rad(float w, float h) {
        return Math.min((TasbihService.PX1 - TasbihService.PX0) * w, (TasbihService.PY1 - TasbihService.PY0) * h) / 2f;
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (bmp != null) {
            int iw = bmp.getWidth(), ih = bmp.getHeight();
            src.set(Math.round(TasbihService.BX0 * iw), Math.round(TasbihService.BY0 * ih),
                    Math.round(TasbihService.BX1 * iw), Math.round(TasbihService.BY1 * ih));
            dst.set(0, 0, w, h);
            cv.drawBitmap(bmp, src, dst, img);
        }
        float cx = cx(w), cy = cy(h), r = rad(w, h);
        // غطا الشاشة: بيخفي العدّاد والذكر المطبوعين في الصورة، وبيسيب الحلقة النحاسية
        float rc = r * 0.97f;
        cover.setShader(new RadialGradient(cx, cy - rc * 0.32f, rc * 1.25f,
                new int[]{0xFF4A4A4A, 0xFF2A2A2A, 0xFF101010}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, rc, cover);

        // كل النص بيتقص جوه الدايرة: أي حاجة زيادة مش هتطلع بره الحلقة
        clip.reset();
        clip.addCircle(cx, cy, r * 0.94f, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);

        // العدّاد: سطر واحد
        float boxW = r * 1.45f;
        float cs = h * 0.115f, minC = w * 0.09f;
        cp.setTextSize(cs);
        while (cp.measureText(count) > boxW && cs > minC) { cs *= 0.94f; cp.setTextSize(cs); }
        Paint.FontMetrics fm = cp.getFontMetrics();
        float cBase = h * TasbihService.CY - (fm.ascent + fm.descent) / 2f;
        cv.drawText(count, w / 2f, cBase, cp);

        // الذكر: بيلف لحد 3 سطور جوه عرض أضيق من الدايرة، والخط بيصغر لحد ما يدخل
        // عرض بلوك الذكر = وتر الدايرة عند أوسع حرف من البلوك، فمفيش حرف بيطلع بره الحلقة
        float dw = r * 1.50f;
        float bandC = cy + r * 0.30f, maxH = r * 0.58f;
        float ds = r * 0.34f, minD = r * 0.10f;
        StaticLayout sl = null;
        while (true) {
            dp.setTextSize(ds);
            sl = StaticLayout.Builder.obtain(dhikr, 0, dhikr.length(), dp, Math.round(dw))
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false)
                    .setLineSpacing(0f, 1.1f).build();
            if ((sl.getLineCount() <= 3 && sl.getHeight() <= maxH) || ds <= minD) break;
            ds = Math.max(minD, ds * 0.94f);
        }
        cv.save();
        cv.translate(w / 2f - dw / 2f, bandC - sl.getHeight() / 2f);
        sl.draw(cv);
        cv.restore();
        cv.restore();
    }
}
