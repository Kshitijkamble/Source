package tv.itachi.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Seconds roll vertically for 300 ms. The clock is idle for the rest of each second. */
final class RollingClock extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SimpleDateFormat time = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat date = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());
    private String minutes = "", day = "";
    private int second, previous;
    private long rollStart;
    private boolean active;
    private final Runnable tick = () -> {
        update();
        if (active) postTick();
    };

    RollingClock(Context context) { super(context); setContentDescription("Clock"); }
    void setActive(boolean value) {
        active = value; removeCallbacks(tick);
        if (value) { update(); postTick(); }
    }
    private void postTick() { postDelayed(tick, 1000 - System.currentTimeMillis() % 1000); }
    private void update() {
        long now = System.currentTimeMillis();
        int next = (int) ((now / 1000) % 60);
        previous = second; second = next;
        rollStart = SystemClock.uptimeMillis();
        Date value = new Date(now); minutes = time.format(value); day = date.format(value);
        setContentDescription(minutes + ":" + String.format(Locale.ROOT, "%02d", second) + ", " + day);
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save(); canvas.scale(getWidth() / 410f, getHeight() / 125f);
        paint.setColor(Color.WHITE); paint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        paint.setTextSize(61); canvas.drawText(minutes, 0, 68, paint);
        float start = paint.measureText(minutes) + 12;
        float progress = SceneMath.clamp((SystemClock.uptimeMillis() - rollStart) / 300f, 0, 1);
        float eased = 1 - (float) Math.pow(1 - progress, 3);
        paint.setTextSize(30); paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        canvas.save(); canvas.clipRect(start, 29, start + 75, 75);
        if (progress < 1 && previous != second) {
            canvas.drawText(String.format(Locale.ROOT, "%02d", previous), start, 65 - eased * 46, paint);
            canvas.drawText(String.format(Locale.ROOT, "%02d", second), start, 65 + (1 - eased) * 46, paint);
        } else canvas.drawText(String.format(Locale.ROOT, "%02d", second), start, 65, paint);
        canvas.restore();
        paint.setTextSize(16); paint.setColor(0xDDFFFFFF); canvas.drawText(day, 2, 105, paint);
        canvas.restore();
        if (active && progress < 1) postInvalidateDelayed(33);
    }
}
