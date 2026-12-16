package app.template.extension;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.view.KeyEvent;
import java.text.SimpleDateFormat;
import java.util.*;

public class TimeLimit extends ContentProvider implements Application.ActivityLifecycleCallbacks {
    // Change these two numbers to set your limits.
    private static final int WEEKDAY_MINUTES = 60;
    private static final int WEEKEND_MINUTES = 120;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Activity screen;
    private AlertDialog dialog;
    private long last;

    @Override
    public boolean onCreate() {
        final Context app = getContext().getApplicationContext();
        ((Application) app).registerActivityLifecycleCallbacks(this);
        last = SystemClock.elapsedRealtime();
        handler.post(new Runnable() {
            @Override public void run() {
                tick(app);
                handler.postDelayed(this, 1000);
            }
        });
        return true;
    }

    private void tick(Context app) {
        long now = SystemClock.elapsedRealtime();
        long passed = Math.min(now - last, 2000);
        last = now;

        SharedPreferences prefs = app.getSharedPreferences("time_limit", Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        long used = today.equals(prefs.getString("day", "")) ? prefs.getLong("used", 0) : 0;

        AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        ActivityManager.RunningAppProcessInfo info = new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(info);
        boolean watching = audio.isMusicActive()
                && info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE;
        if (watching) used += passed;
        prefs.edit().putString("day", today).putLong("used", used).apply();

        int d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        boolean weekend = d == Calendar.SATURDAY || d == Calendar.SUNDAY;
        long limit = (weekend ? WEEKEND_MINUTES : WEEKDAY_MINUTES) * 60000L;

        if (used < limit) {
            if (dialog != null) { dialog.dismiss(); dialog = null; }
            return;
        }
        if (audio.isMusicActive() && info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE) {
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
        }
        if (screen != null && !screen.isFinishing() && (dialog == null || !dialog.isShowing())) {
            dialog = new AlertDialog.Builder(screen)
                    .setTitle("Done for today")
                    .setMessage("You've used your YouTube time. See you tomorrow!")
                    .setCancelable(false)
                    .setPositiveButton("Close", (x, y) -> screen.moveTaskToBack(true))
                    .show();
        }
    }

    @Override public void onActivityResumed(Activity a) { screen = a; }
    @Override public void onActivityPaused(Activity a) {
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (screen == a) screen = null;
    }
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityStarted(Activity a) {}
    @Override public void onActivityStopped(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
