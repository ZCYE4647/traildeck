package org.traildeck.routebook;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** A decorative cut-paper landscape. Route progress is expressed separately in meters. */
final class Vista extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final LinearGradient sky;
    private final int sun;

    public Vista(Context c) { this(c, false); }

    Vista(Context c, boolean evening) {
        super(c);
        sun = evening ? 0xffe88048 : 0xfff7ab4c;
        sky = new LinearGradient(0, 0, 300, 130, evening ? 0xfff8e3ba : 0xffe2f2dc,
                evening ? 0xfff6c599 : 0xfffadf9e, Shader.TileMode.CLAMP);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void shape(Canvas g, int color, float... points) {
        path.reset();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
        path.close();
        fill(g, color);
    }

    private void fill(Canvas g, int color) {
        paint.setColor(color);
        g.drawPath(path, paint);
    }

    private void tree(Canvas g, float x, float y, float h, int color) {
        g.save();
        g.translate(x, y);
        g.scale(h / 100, h / 100);
        shape(g, color, -2,0, -2,-16, -24,-14, -12,-36, -19,-33, -8,-55, -14,-51, -5,-73, -9,-70,
                0,-100, 10,-70, 6,-73, 15,-51, 9,-55, 20,-33, 12,-36, 25,-14, 2,-16, 2,0);
        g.restore();
    }

    @Override protected void onDraw(Canvas g) {
        super.onDraw(g);
        float w = getWidth(), h = getHeight();
        g.save();
        float artHeight = Math.min(h, Ui.dp(getContext(), 146));
        g.translate(0, h - artHeight);
        g.scale(w / 340f, artHeight / 150f);
        paint.setShader(sky);
        g.drawRect(0, -h, 340, 150, paint);
        paint.setShader(null);
        paint.setColor(0x55fff7cc);
        g.drawCircle(287, 42, 34, paint);
        paint.setColor(sun);
        g.drawCircle(287, 42, 24, paint);
        paint.setColor(0xbafffbe3);
        g.drawRoundRect(245, 42, 281, 45, 2, 2, paint);
        g.drawRoundRect(304, 51, 342, 54, 2, 2, paint);
        shape(g, 0xff90b6a1, 0,88, 42,81, 78,92, 119,74, 145,83, 187,63, 213,76,
                247,51, 258,57, 276,37, 288,56, 314,79, 340,68, 340,150, 0,150);
        shape(g, 0xfffff4d4, 256,59, 276,37, 293,61, 280,54, 276,57, 272,50, 266,55, 264,53);
        shape(g, 0xff609484, 0,86, 46,98, 85,87, 141,102, 180,87, 199,89,
                240,62, 261,77, 276,69, 299,84, 329,61, 340,67, 340,150, 0,150);
        shape(g, 0xff3e7c68, 0,106, 40,99, 90,110, 140,91, 158,91, 212,103,
                240,91, 262,94, 306,74, 340,88, 340,150, 0,150);
        for (int n = 0; n < 18; n++) tree(g, 216 + n * 8, 110 - n * 1.2f, 13 + (n * 7 % 13), 0xff356e59);
        path.reset();
        path.moveTo(0, 113);
        path.cubicTo(100, 135, 132, 90, 206, 103);
        path.cubicTo(253, 114, 284, 102, 340, 90);
        path.lineTo(340,150); path.lineTo(0,150);
        fill(g, 0xffaaca7f);
        path.reset();
        path.moveTo(193,103);
        path.cubicTo(121, 114, 277, 115, 149,150);
        path.lineTo(102,150);
        path.cubicTo(297, 117, 98, 117, 193,103);
        fill(g, 0xffffdfa0);
        paint.setColor(0xff214b3b);
        g.drawRect(192,78,194,104,paint);
        shape(g, 0xffda5d2e, 194,78, 210,82, 194,88);
        path.reset(); path.moveTo(0,104); path.quadTo(45,106,100,123); path.lineTo(151,137);
        path.lineTo(83,150); path.lineTo(0,150);
        fill(g, 0xff386d48);
        for (int n = 0; n < 11; n++) tree(g, n * 9, 110 + n * 1.7f, 20 + (n * 13 % 21), 0xff386d48);
        path.reset(); path.moveTo(340,99); path.quadTo(264,102,193,144); path.lineTo(178,150); path.lineTo(340,150);
        fill(g, 0xff235542);
        tree(g, 316,121,73,0xff235542);
        tree(g, 290,116,43,0xff235542);
        tree(g, 261,126,34,0xff235542);
        tree(g, 30,142,76,0xff164638);
        tree(g, 58,139,48,0xff164638);
        tree(g, 7,130,54,0xff164638);
        shape(g, 0xff164638, 0,123, 104,150, 0,150);
        tree(g, 332,147,88,0xff143e34);
        tree(g, 304,153,55,0xff143e34);
        shape(g, 0xff143e34, 210,150, 340,125, 340,150);
        for (int n = 0; n < 3; n++) {
            float x = 224 + n * 13, y = 32 - (n % 2) * 6 - n * 2;
            shape(g, 0xff44695c, x-5,y-3, x,y-1, x+5,y-3, x,y+1);
        }
        g.restore();
    }
}
