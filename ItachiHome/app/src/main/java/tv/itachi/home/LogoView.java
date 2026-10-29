package tv.itachi.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;
import java.util.Locale;

/** White vector symbols / wordmarks, drawn without an icon background or bitmap box. */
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
            text(canvas, "JioHotstar", 32, 11);
        } else if (pkg.equals("com.sonyliv")) {
            text(canvas, "SONY", 22, -7); text(canvas, "LIV", 42, 32);
        } else if (pkg.equals("com.graymatrix.did")) {
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
            canvas.drawCircle(0, 0, 36, paint); paint.setStyle(Paint.Style.FILL);
            text(canvas, "ZEE5", 21, 8);
        } else {
            // Unknown app icons often include an opaque square. A monogram keeps the no-box design.
            String[] words = label.trim().split("\\s+");
            String initials = words[0].isEmpty() ? "?" : words[0].substring(0, 1);
            if (words.length > 1) initials += words[words.length - 1].substring(0, 1);
            text(canvas, initials.toUpperCase(Locale.ROOT), 46, 16);
        }
        canvas.restore();
    }
    private void text(Canvas canvas, String value, float size, float y) {
        paint.setTextSize(size); canvas.drawText(value, 0, y, paint);
    }
}
