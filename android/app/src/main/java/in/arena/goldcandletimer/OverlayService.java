package in.arena.goldcandletimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class OverlayService extends Service {
    private static final String CHANNEL = "gold_timer_widget";
    private static final String ACTION_STOP = "in.arena.goldcandletimer.STOP";
    private static final int GOLD = Color.rgb(233, 196, 106);
    private static final int[] INTERVALS = {60, 300, 3600};
    private static final String[] LABELS = {"1M", "5M", "1H"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private LinearLayout widget;
    private TimerDial[] dials;
    private long[] lastBoundary = {-1, -1, -1};

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateDials();
            handler.postDelayed(this, 150L);
        }
    };

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(41, buildNotification());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createWidget();
        handler.post(ticker);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    private void createWidget() {
        widget = new LinearLayout(this);
        widget.setOrientation(LinearLayout.HORIZONTAL);
        widget.setGravity(Gravity.CENTER_VERTICAL);
        widget.setPadding(dp(6), dp(4), dp(6), dp(4));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(232, 18, 20, 24));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.argb(190, 233, 196, 106));
        widget.setBackground(bg);
        widget.setElevation(dp(8));

        TextView handle = new TextView(this);
        handle.setText("⠿");
        handle.setTextColor(GOLD);
        handle.setTextSize(16);
        handle.setGravity(Gravity.CENTER);
        widget.addView(handle, new LinearLayout.LayoutParams(dp(18), dp(46)));
        installDrag(handle);

        dials = new TimerDial[3];
        for (int i = 0; i < 3; i++) {
            dials[i] = new TimerDial(this, LABELS[i]);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(50), dp(50));
            p.leftMargin = dp(2);
            p.rightMargin = dp(1);
            widget.addView(dials[i], p);
        }

        TextView gear = new TextView(this);
        gear.setText("⚙");
        gear.setTextColor(GOLD);
        gear.setTextSize(16);
        gear.setGravity(Gravity.CENTER);
        widget.addView(gear, new LinearLayout.LayoutParams(dp(22), dp(46)));
        gear.setOnClickListener(v -> {
            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(open);
        });

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        int x = prefs.getInt("overlay_x", dp(12));
        int y = prefs.getInt("overlay_y", Math.max(dp(30), getResources().getDisplayMetrics().heightPixels / 4));
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        layoutParams = new WindowManager.LayoutParams(dp(224), dp(68), type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.RIGHT;
        layoutParams.x = x;
        layoutParams.y = y;
        try { windowManager.addView(widget, layoutParams); }
        catch (RuntimeException e) { stopSelf(); }
    }

    private void installDrag(View handle) {
        final int[] start = new int[2];
        final float[] down = new float[2];
        handle.setOnTouchListener((view, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = layoutParams.x;
                    start[1] = layoutParams.y;
                    down[0] = event.getRawX();
                    down[1] = event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    layoutParams.x = Math.max(0, start[0] + Math.round(down[0] - event.getRawX()));
                    layoutParams.y = Math.max(0, start[1] + Math.round(event.getRawY() - down[1]));
                    try { windowManager.updateViewLayout(widget, layoutParams); } catch (RuntimeException ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit()
                            .putInt("overlay_x", layoutParams.x).putInt("overlay_y", layoutParams.y).apply();
                    return true;
            }
            return false;
        });
    }

    private void updateDials() {
        if (dials == null) return;
        long now = System.currentTimeMillis();
        int offset = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getInt(MainActivity.OFFSET, 0);
        long chartNow = now + offset * 1000L;
        for (int i = 0; i < INTERVALS.length; i++) {
            long iv = INTERVALS[i] * 1000L;
            long mod = Math.floorMod(chartNow, iv);
            long remaining = mod == 0 ? iv : iv - mod;
            long boundary = Math.floorDiv(chartNow, iv);
            boolean flash = lastBoundary[i] != -1 && boundary > lastBoundary[i];
            if (flash) dials[i].flashUntil = now + 700;
            lastBoundary[i] = boundary;
            int seconds = (int) ((remaining + 999) / 1000);
            dials[i].setTimer(seconds, (float) remaining / iv, dials[i].flashUntil > now);
        }
    }

    private Notification buildNotification() {
        Intent stop = new Intent(this, OverlayService.class).setAction(ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stopPending = PendingIntent.getService(this, 42, stop, flags);
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPending = PendingIntent.getActivity(this, 43, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Gold Candle Timer is running")
                .setContentText("Tap to sync settings, or use Stop to close the floating widget.")
                .setContentIntent(openPending)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending);
        return b.build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "Gold Candle Timer", NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Keeps the floating candle countdown active over the chart.");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(ticker);
        if (widget != null && windowManager != null) {
            try { windowManager.removeView(widget); } catch (RuntimeException ignored) {}
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private static final class TimerDial extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String label;
        private String digits = "--:--";
        private float progress = 1f;
        private boolean flash;
        private long flashUntil;
        private float density;

        TimerDial(OverlayService context, String label) {
            super(context);
            this.label = label;
            density = context.getResources().getDisplayMetrics().density;
        }

        void setTimer(int seconds, float progress, boolean flash) {
            int mins = seconds / 60, secs = seconds % 60;
            String next = String.format(Locale.US, "%d:%02d", mins, secs);
            if (!next.equals(digits) || this.progress != progress || this.flash != flash) {
                digits = next;
                this.progress = progress;
                this.flash = flash;
                invalidate();
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float radius = Math.min(cx, cy) - 4f * density;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.2f * density);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(Color.argb(75, 255, 255, 255));
            canvas.drawCircle(cx, cy, radius, paint);
            paint.setColor(flash ? Color.WHITE : GOLD);
            canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius,
                    -90f, -360f * Math.max(0f, Math.min(1f, progress)), false, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            paint.setColor(Color.rgb(206, 207, 210));
            paint.setTextSize(8f * density);
            canvas.drawText(label, cx, cy - 2f * density, paint);
            paint.setColor(flash ? GOLD : Color.WHITE);
            paint.setTextSize(11.5f * density);
            canvas.drawText(digits, cx, cy + 12f * density, paint);
        }
    }
}
