package tv.itachi.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One decoded wallpaper, small iris patches and a radial spotlight. No video or blur. */
final class SceneView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final Random random = new Random();
    private final Path lid = new Path();
    private final RectF iris = new RectF();
    private final Shader spotlight = new RadialGradient(0, 0, 245,
            new int[]{0x55E62B36, 0x19D5142A, Color.TRANSPARENT},
            new float[]{0, .48f, 1}, Shader.TileMode.CLAMP);
    private Bitmap wallpaper;
    private int current = -1, requested = -1;
    private boolean active;
    private float targetX = 150, targetY = 570, spotX = 150, spotY = 570;
    private float eyeX, eyeY;
    private long blinkStart = -1000, spinStart = -2000;
    private float zoom = 1;
    private final float[][] eyes = {
        {520, 323, 28, 800, 323, 27, 79, 34},
        {380, 363, 46, 951, 356, 45, 97, 49},
        {238, 306, 59, 1007, 307, 59, 119, 60}
    };
    private final Runnable blinkTask = () -> {
        if (!active) return;
        blinkStart = SystemClock.uptimeMillis();
        invalidate();
        scheduleBlink();
    };

    SceneView(Context context) { super(context); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

    void setActive(boolean value) {
        active = value;
        handler.removeCallbacks(blinkTask);
        if (value) { scheduleBlink(); invalidate(); }
    }

    private void scheduleBlink() { handler.postDelayed(blinkTask, 4500 + random.nextInt(6500)); }

    void load(int index) {
        if (requested == index) return;
        requested = index;
        loader.execute(() -> {
            Bitmap rotated = null;
            try (InputStream input = getContext().getAssets().open("wallpaper" + (index + 1) + ".jpg")) {
                Bitmap original = BitmapFactory.decodeStream(input);
                if (original == null) throw new java.io.IOException("Invalid wallpaper");
                Matrix matrix = new Matrix();
                matrix.postRotate(-90);
                rotated = Bitmap.createBitmap(original, 0, 0, original.getWidth(), original.getHeight(), matrix, true);
                if (rotated != original) original.recycle();
            } catch (java.io.IOException | RuntimeException error) {
                android.util.Log.e("ItachiHome", "Wallpaper could not be loaded", error);
            }
            Bitmap result = rotated;
            handler.post(() -> {
                if (requested != index) return;
                wallpaper = result;
                current = index;
                invalidate();
            });
        });
    }

    void focus(float x, float y) {
        targetX = x * 1280 / Math.max(1, getWidth());
        targetY = y * 720 / Math.max(1, getHeight());
        invalidate();
    }

    void wakeSpin() { spinStart = SystemClock.uptimeMillis(); invalidate(); }
    void setLaunchZoom(float value) { zoom = value; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.scale(getWidth() / 1280f, getHeight() / 720f);
        canvas.drawColor(Color.BLACK);
        float dx = targetX - spotX, dy = targetY - spotY;
        spotX += dx * .22f; spotY += dy * .22f;
        float wantedX = SceneMath.clamp((targetX - 640) / 640, -1, 1);
        float wantedY = SceneMath.clamp((targetY - 340) / 360, -1, 1);
        eyeX += (wantedX - eyeX) * .2f;
        eyeY += (wantedY - eyeY) * .2f;
        long now = SystemClock.uptimeMillis();
        float blink = SceneMath.blink(now - blinkStart);
        long spinTime = now - spinStart;
        float spin = spinTime >= 0 && spinTime < 1100
                ? 720 * (1 - (float) Math.pow(1 - spinTime / 1100f, 3)) : 0;
        if (wallpaper != null) {
            canvas.save();
            canvas.scale(zoom, zoom, 640, 360);
            float scale = Math.max(1280f / wallpaper.getWidth(), 720f / wallpaper.getHeight());
            float left = (1280 - wallpaper.getWidth() * scale) / 2;
            float top = (720 - wallpaper.getHeight() * scale) / 2;
            canvas.translate(left, top);
            canvas.scale(scale, scale);
            paint.setColor(Color.WHITE); paint.setAlpha(255); paint.setShader(null);
            canvas.drawBitmap(wallpaper, 0, 0, paint);
            float ratio = wallpaper.getWidth() / 1308f;
            float[] e = eyes[Math.max(0, current)];
            for (int i = 0; i < 2; i++) {
                float cx = e[i * 3] * ratio, cy = e[i * 3 + 1] * ratio;
                float r = e[i * 3 + 2] * ratio;
                // Sample only the original iris; a small displacement leaves the eyelids in place.
                canvas.save();
                iris.set(cx - r, cy - r, cx + r, cy + r);
                lid.reset(); lid.addOval(iris, Path.Direction.CW); canvas.clipPath(lid);
                canvas.translate(eyeX * r * .1f, eyeY * r * .06f);
                if (spin != 0) canvas.rotate(spin, cx, cy);
                canvas.drawBitmap(wallpaper, 0, 0, paint);
                canvas.restore();
                if (blink > 0) {
                    float w = e[6] * ratio, h = e[7] * ratio;
                    int sampleX = Math.round(SceneMath.clamp(cx, 0, wallpaper.getWidth() - 1));
                    int sampleY = Math.round(SceneMath.clamp(cy - h - 9, 0, wallpaper.getHeight() - 1));
                    paint.setColor(wallpaper.getPixel(sampleX, sampleY));
                    lid.reset();
                    lid.moveTo(cx - w, cy);
                    lid.quadTo(cx, cy - h * 2, cx + w, cy);
                    lid.quadTo(cx, cy - h * 2 * (1 - blink), cx - w, cy);
                    canvas.drawPath(lid, paint);
                    lid.reset(); lid.moveTo(cx - w, cy);
                    lid.quadTo(cx, cy + h * 2, cx + w, cy);
                    lid.quadTo(cx, cy + h * 2 * (1 - blink), cx - w, cy);
                    canvas.drawPath(lid, paint);
                    if (blink > .65f) {
                        paint.setColor(0xDD181219); paint.setStrokeWidth(1.5f * ratio);
                        paint.setStyle(Paint.Style.STROKE);
                        lid.reset(); lid.moveTo(cx - w, cy);
                        lid.quadTo(cx, cy + h * .12f, cx + w, cy);
                        canvas.drawPath(lid, paint); paint.setStyle(Paint.Style.FILL);
                    }
                    paint.setColor(Color.WHITE);
                }
            }
            canvas.restore();
        }
        // Darken the artwork for legibility while retaining the full-screen illustration.
        paint.setShader(null); paint.setColor(0x60000000);
        canvas.drawRect(0, 0, 1280, 720, paint);
        paint.setColor(Color.WHITE);
        paint.setShader(spotlight);
        canvas.save(); canvas.translate(spotX, spotY);
        canvas.drawCircle(0, 0, 245, paint); canvas.restore();
        paint.setShader(null);
        canvas.restore();
        boolean moving = Math.abs(dx) + Math.abs(dy) > 1
                || Math.abs(wantedX - eyeX) + Math.abs(wantedY - eyeY) > .01;
        if (active && (moving || blink > 0 || (spinTime >= 0 && spinTime < 1100))) postInvalidateDelayed(33);
    }

    void dispose() {
        active = false; requested = -1;
        handler.removeCallbacksAndMessages(null);
        loader.shutdownNow();
    }
}
