package app.everley.lifaos.web;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * 計時器、冷靜箱、遠征與每日提醒的系統鬧鐘。
 * 網頁那邊每次存檔都會送來「現在應該存在的鬧鐘清單」，這裡負責對齊：多的取消、少的補上。
 * 清單存在 SharedPreferences，重開機或更新 App 後由 BootReceiver 重新排程。
 */
final class Alarms {
    static final String ACTION = "app.everley.lifaos.web.ALARM";
    static final String CHANNEL = "lifa_main";
    private static final String PREFS = "lifa";
    private static final String KEY = "alarms";
    private static final long DAY = 24L * 60 * 60 * 1000;

    private Alarms() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static JSONArray stored(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void store(Context c, JSONArray a) {
        prefs(c).edit().putString(KEY, a.toString()).apply();
    }

    private static PendingIntent pending(Context c, String id, String title, String body, boolean repeat, int flags) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION);
        i.setData(Uri.parse("lifa://alarm/" + Uri.encode(id)));
        if (title != null) {
            i.putExtra("id", id);
            i.putExtra("title", title);
            i.putExtra("body", body);
            i.putExtra("repeat", repeat);
        }
        return PendingIntent.getBroadcast(c, id.hashCode(), i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean canExact(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
    }

    private static void schedule(Context c, JSONObject o) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        String id = o.optString("id");
        long at = o.optLong("at");
        PendingIntent pi = pending(c, id, o.optString("title"), o.optString("body"), o.optBoolean("repeat"), PendingIntent.FLAG_UPDATE_CURRENT);
        try {
            if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    private static void cancel(Context c, String id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(c, id, null, null, false, PendingIntent.FLAG_NO_CREATE);
        if (pi != null) {
            if (am != null) am.cancel(pi);
            pi.cancel();
        }
    }

    /** 用網頁送來的清單取代目前所有鬧鐘。 */
    static synchronized void sync(Context c, String json) {
        JSONArray next;
        try {
            next = new JSONArray(json);
        } catch (Exception e) {
            return;
        }
        Set<String> keep = new HashSet<>();
        for (int i = 0; i < next.length(); i++) {
            JSONObject o = next.optJSONObject(i);
            if (o != null) keep.add(o.optString("id"));
        }
        JSONArray old = stored(c);
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o != null && !keep.contains(o.optString("id"))) cancel(c, o.optString("id"));
        }
        for (int i = 0; i < next.length(); i++) {
            JSONObject o = next.optJSONObject(i);
            if (o != null && !o.optString("id").isEmpty()) schedule(c, o);
        }
        store(c, next);
    }

    /** 重開機或更新後：每日提醒往後推到下一次，已過期的一次性提醒就不再補發。 */
    static synchronized void rescheduleAll(Context c) {
        JSONArray old = stored(c), next = new JSONArray();
        long now = System.currentTimeMillis();
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o == null) continue;
            long at = o.optLong("at");
            if (o.optBoolean("repeat")) {
                while (at <= now) at += DAY;
                try {
                    o.put("at", at);
                } catch (Exception ignored) {
                }
            } else if (at <= now) continue;
            schedule(c, o);
            next.put(o);
        }
        store(c, next);
    }

    /** 鬧鐘響了：每日提醒排到明天，一次性提醒從清單移除。 */
    static synchronized void fired(Context c, String id, boolean repeat) {
        JSONArray old = stored(c), next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject o = old.optJSONObject(i);
            if (o == null) continue;
            if (o.optString("id").equals(id)) {
                if (!repeat) continue;
                long at = o.optLong("at");
                long now = System.currentTimeMillis();
                while (at <= now) at += DAY;
                try {
                    o.put("at", at);
                } catch (Exception ignored) {
                }
                schedule(c, o);
            }
            next.put(o);
        }
        store(c, next);
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Lifa 提醒", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("計時器、冷靜箱、遠征與每日提醒");
        nm.createNotificationChannel(ch);
    }

    @SuppressWarnings("deprecation")
    static void post(Context c, String id, String title, String body) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat_lifa)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setColor(0xFF3CC7B5)
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (Build.VERSION.SDK_INT < 26) b.setDefaults(Notification.DEFAULT_ALL);
        try {
            nm.notify(id.hashCode(), b.build());
        } catch (SecurityException ignored) {
        }
    }
}
