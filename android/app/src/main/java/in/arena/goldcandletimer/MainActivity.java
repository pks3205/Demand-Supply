package in.arena.goldcandletimer;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    static final String PREFS = "gold_timer";
    static final String OFFSET = "offset_seconds";
    private static final int GOLD = Color.rgb(233, 196, 106);
    private EditText brokerTime;
    private TextView status;
    private TextView offsetLabel;
    private boolean startAfterPermission = false;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(16, 18, 22));
        getWindow().setNavigationBarColor(Color.rgb(16, 18, 22));
        buildScreen();
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(16, 18, 22));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(26), dp(22), dp(28));
        scroll.addView(page);

        TextView title = text("GOLD CANDLE TIMER", 21, GOLD);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);
        TextView subtitle = text("1M  ·  5M  ·  1H   |   floating chart widget", 13, Color.LTGRAY);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = dp(7);
        page.addView(subtitle, subLp);

        TextView info = text("Chart ke server clock se sync karo. Widget MatchTrader ke upar floating rahega; pehli baar Android ki ‘Display over other apps’ permission allow karni hogi.", 14, Color.rgb(205, 207, 212));
        info.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(-1, -2);
        infoLp.topMargin = dp(22);
        page.addView(info, infoLp);

        TextView clockLabel = text("GOLD / BROKER CHART TIME", 11, GOLD);
        clockLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, -2);
        labelLp.topMargin = dp(26);
        page.addView(clockLabel, labelLp);

        brokerTime = new EditText(this);
        brokerTime.setSingleLine(true);
        brokerTime.setHint("HH:MM:SS   e.g. 14:32:10");
        brokerTime.setTextColor(Color.WHITE);
        brokerTime.setHintTextColor(Color.GRAY);
        brokerTime.setTextSize(16);
        brokerTime.setInputType(android.text.InputType.TYPE_CLASS_DATETIME | android.text.InputType.TYPE_DATETIME_VARIATION_TIME);
        brokerTime.setPadding(dp(12), dp(10), dp(12), dp(10));
        brokerTime.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(-1, -2);
        inputLp.topMargin = dp(8);
        page.addView(brokerTime, inputLp);

        Button sync = button("SYNC TO CHART TIME");
        LinearLayout.LayoutParams syncLp = new LinearLayout.LayoutParams(-1, dp(48));
        syncLp.topMargin = dp(10);
        page.addView(sync, syncLp);
        sync.setOnClickListener(v -> syncClock());

        LinearLayout nudgeRow = new LinearLayout(this);
        nudgeRow.setGravity(Gravity.CENTER_VERTICAL);
        nudgeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams nudgeLp = new LinearLayout.LayoutParams(-1, dp(46));
        nudgeLp.topMargin = dp(8);
        page.addView(nudgeRow, nudgeLp);
        offsetLabel = text("Offset: " + getOffsetMinutes() + " min", 13, Color.WHITE);
        nudgeRow.addView(offsetLabel, new LinearLayout.LayoutParams(0, -2, 1));
        addSmallButton(nudgeRow, "−30m", -1800);
        addSmallButton(nudgeRow, "−1m", -60);
        addSmallButton(nudgeRow, "+1m", 60);
        addSmallButton(nudgeRow, "+30m", 1800);

        status = text("Saved offset is used after closing and reopening the app.", 12, Color.LTGRAY);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = dp(8);
        page.addView(status, statusLp);

        Button start = button("START FLOATING TIMER");
        LinearLayout.LayoutParams startLp = new LinearLayout.LayoutParams(-1, dp(54));
        startLp.topMargin = dp(26);
        page.addView(start, startLp);
        start.setOnClickListener(v -> startOverlay());

        Button stop = button("STOP FLOATING TIMER");
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(-1, dp(48));
        stopLp.topMargin = dp(8);
        page.addView(stop, stopLp);
        stop.setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));

        TextView foot = text("Drag the widget to move it. Tap ⚙ on the widget to return here. No internet connection is needed.", 12, Color.GRAY);
        foot.setGravity(Gravity.CENTER);
        foot.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(-1, -2);
        footLp.topMargin = dp(22);
        page.addView(foot, footLp);

        setContentView(scroll);
        updateOffsetLabel(offsetLabel);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.rgb(28, 23, 10));
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        return b;
    }

    private void addSmallButton(LinearLayout row, String label, int delta) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(10);
        b.setTextColor(GOLD);
        b.setPadding(dp(2), 0, dp(2), 0);
        b.setMinWidth(dp(42));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42, 43, 46)));
        row.addView(b, new LinearLayout.LayoutParams(dp(44), dp(38)));
        b.setOnClickListener(v -> {
            SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
            p.edit().putInt(OFFSET, p.getInt(OFFSET, 0) + delta).apply();
            updateOffsetLabel((TextView) row.getChildAt(0));
        });
    }

    private int getOffsetMinutes() {
        return Math.round(getSharedPreferences(PREFS, MODE_PRIVATE).getInt(OFFSET, 0) / 60f);
    }

    private void updateOffsetLabel(TextView v) { v.setText("Offset: " + getOffsetMinutes() + " min"); }

    private void syncClock() {
        Matcher m = Pattern.compile("^(\\d{1,2}):(\\d{2})(?::(\\d{2}))?$").matcher(brokerTime.getText().toString().trim());
        if (!m.matches()) { status.setText("Time HH:MM:SS format me daalein."); return; }
        int h = Integer.parseInt(m.group(1)), min = Integer.parseInt(m.group(2));
        int sec = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
        if (h > 23 || min > 59 || sec > 59) { status.setText("Time range sahi nahi hai."); return; }
        Calendar now = Calendar.getInstance();
        Calendar target = (Calendar) now.clone();
        target.set(Calendar.HOUR_OF_DAY, h); target.set(Calendar.MINUTE, min);
        target.set(Calendar.SECOND, sec); target.set(Calendar.MILLISECOND, 0);
        long diff = Math.round((target.getTimeInMillis() - now.getTimeInMillis()) / 1000.0);
        if (diff > 43200) diff -= 86400;
        if (diff < -43200) diff += 86400;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(OFFSET, (int) diff).apply();
        status.setText(String.format(Locale.US, "Synced. Broker offset: %+.1f min", diff / 60.0));
        updateOffsetLabel(offsetLabel);
    }

    private void startOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startAfterPermission = true;
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(permission);
            return;
        }
        Intent service = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
        status.setText("Floating timer started. Is app ko background me kar sakte hain.");
    }

    @Override protected void onResume() {
        super.onResume();
        if (startAfterPermission && (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this))) {
            startAfterPermission = false;
            startOverlay();
        }
    }
}
