package tv.itachi.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;
import java.util.Locale;

/** White symbols without tile backgrounds. App-grid fallbacks are pictograms, never initials. */
final class LogoView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final String pkg, label;
    LogoView(Context context, String pkg, String label) {
        super(context); this.pkg = pkg; this.label = label;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save(); canvas.translate(getWidth() / 2f, getHeight() / 2f);
        float scale = Math.min(getWidth() / 210f, getHeight() / 98f); canvas.scale(scale, scale);
        paint.setColor(Color.WHITE); paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        if (pkg.equals("com.mediatek.wwtv.tvcenter")) {
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4);
            canvas.drawRoundRect(-38, -28, 38, 23, 5, 5, paint);
            canvas.drawLine(-17, 34, 17, 34, paint);
            canvas.drawLine(0, 24, 0, 34, paint);
            canvas.drawLine(-15, -42, 0, -29, paint); canvas.drawLine(15, -42, 0, -29, paint);
        } else if (pkg.equals("com.netflix.ninja")) {
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            text(canvas, "NETFLIX", 42, 14);
        } else if (pkg.equals("com.amazon.amazonvideo.livingroom")) {
            text(canvas, "prime video", 32, 3);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3.5f);
            path.reset(); path.moveTo(-51, 18); path.quadTo(0, 43, 55, 17);
            canvas.drawPath(path, paint);
            path.reset(); path.moveTo(44, 16); path.lineTo(57, 15); path.lineTo(53, 28);
            canvas.drawPath(path, paint);
        } else if (pkg.equals("com.google.android.youtube.tv")) {
            // Outline and play symbol preserve a logo-only silhouette, with no filled tile.
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4);
            canvas.drawRoundRect(-49, -31, 49, 31, 16, 16, paint);
            paint.setStyle(Paint.Style.FILL); path.reset(); path.moveTo(-9, -16);
            path.lineTo(20, 0); path.lineTo(-9, 16); path.close(); canvas.drawPath(path, paint);
        } else if (pkg.equals("in.startv.hotstar")) {
            star(canvas);
        } else if (pkg.equals("com.sonyliv")) {
            play(canvas, -12, 0, 35);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4);
            canvas.drawLine(31, -29, 31, 29, paint);
        } else if (pkg.equals("com.graymatrix.did")) {
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3.5f);
            canvas.drawArc(-43, -43, 43, 43, 38, 284, false, paint);
            canvas.drawArc(-34, -34, 34, 34, 38, 284, false, paint);
            play(canvas, 0, 0, 19);
        } else {
            pictogram(canvas);
        }
        canvas.restore();
    }
    private void text(Canvas canvas, String value, float size, float y) {
        paint.setTextSize(size); canvas.drawText(value, 0, y, paint);
    }

    private void play(Canvas canvas, float cx, float cy, float size) {
        paint.setStyle(Paint.Style.FILL); path.reset();
        path.moveTo(cx - size * .55f, cy - size);
        path.lineTo(cx + size * .9f, cy); path.lineTo(cx - size * .55f, cy + size);
        path.close(); canvas.drawPath(path, paint);
    }

    private void star(Canvas canvas) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            float radius = i % 2 == 0 ? 42 : 18;
            float px = (float) Math.cos(angle) * radius, py = (float) Math.sin(angle) * radius;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close(); canvas.drawPath(path, paint);
    }

    private void pictogram(Canvas canvas) {
        String key = (pkg + " " + label).toLowerCase(Locale.ROOT);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4);
        paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
        if (key.contains("browser") || key.contains("webview")) {
            canvas.drawCircle(0, 0, 37, paint);
            canvas.drawOval(-17, -37, 17, 37, paint);
            canvas.drawLine(-36, 0, 36, 0, paint);
            canvas.drawArc(-34, -23, 34, 17, 8, 164, false, paint);
        } else if (key.contains("nextapp.fx") || key.contains("file") || key.contains("documents")) {
            path.reset(); path.moveTo(-43, 29); path.lineTo(-43, -28);
            path.lineTo(-12, -28); path.lineTo(-2, -17); path.lineTo(43, -17);
            path.lineTo(43, 29); path.close(); canvas.drawPath(path, paint);
            canvas.drawLine(-40, -7, 40, -7, paint);
            if (key.contains("send")) {
                canvas.drawLine(-13, 12, 14, 12, paint);
                canvas.drawLine(6, 4, 14, 12, paint); canvas.drawLine(6, 20, 14, 12, paint);
            }
        } else if (key.contains("game") || key.contains("airconsole") || key.contains("neighbourhood")
                || key.contains("sniper") || key.contains("rubber")) {
            path.reset(); path.moveTo(-27, -23); path.lineTo(27, -23);
            path.cubicTo(40, -23, 51, 25, 39, 29);
            path.cubicTo(30, 33, 21, 15, 14, 14); path.lineTo(-14, 14);
            path.cubicTo(-21, 15, -30, 33, -39, 29);
            path.cubicTo(-51, 25, -40, -23, -27, -23); path.close(); canvas.drawPath(path, paint);
            canvas.drawLine(-30, -5, -12, -5, paint); canvas.drawLine(-21, -14, -21, 4, paint);
            paint.setStyle(Paint.Style.FILL); canvas.drawCircle(20, -8, 3.5f, paint); canvas.drawCircle(29, 1, 3.5f, paint);
        } else if (key.contains("settings")) {
            path.reset();
            for (int i = 0; i < 48; i++) {
                double angle = i * Math.PI / 24;
                float radius = i % 4 < 2 ? 40 : 32;
                float px = (float) Math.cos(angle) * radius, py = (float) Math.sin(angle) * radius;
                if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            path.close(); canvas.drawPath(path, paint); canvas.drawCircle(0, 0, 13, paint);
        } else if (key.contains("cast") || key.contains("mediashell") || key.contains("smartconnect") || key.contains("remote")) {
            path.reset(); path.moveTo(-42, -4); path.lineTo(-42, -29); path.lineTo(42, -29);
            path.lineTo(42, 25); path.lineTo(-1, 25); canvas.drawPath(path, paint);
            for (int radius : new int[]{14, 27, 40}) canvas.drawArc(-46 - radius, 29 - radius,
                    -46 + radius, 29 + radius, 270, 90, false, paint);
            paint.setStyle(Paint.Style.FILL); canvas.drawCircle(-43, 27, 3, paint);
        } else if (key.contains("music") || key.contains("audio")) {
            canvas.drawLine(-13, -29, -13, 23, paint); canvas.drawLine(-13, -29, 29, -37, paint);
            canvas.drawLine(29, -37, 29, 16, paint); canvas.drawLine(-13, -16, 29, -24, paint);
            paint.setStyle(Paint.Style.FILL); canvas.drawOval(-30, 16, -10, 31, paint); canvas.drawOval(12, 9, 32, 24, paint);
        } else if (key.contains("tv") || key.contains("video") || key.contains("ott") || key.contains("pikachu")) {
            canvas.drawRoundRect(-43, -27, 43, 29, 5, 5, paint);
            canvas.drawLine(-42, -12, 42, -12, paint);
            for (int x = -30; x < 40; x += 22) canvas.drawLine(x, -26, x - 11, -13, paint);
            play(canvas, 0, 9, 13);
        } else {
            // A neutral app-grid symbol is preferable to unreadable initials or a filled square icon.
            paint.setStyle(Paint.Style.FILL);
            for (int row = -1; row <= 1; row++) for (int col = -1; col <= 1; col++)
                canvas.drawCircle(col * 24, row * 24, 6, paint);
        }
        paint.setStyle(Paint.Style.FILL); paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStrokeJoin(Paint.Join.MITER);
    }
}
