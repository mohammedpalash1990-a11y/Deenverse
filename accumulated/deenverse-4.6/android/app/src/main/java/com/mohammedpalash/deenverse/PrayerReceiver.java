package com.mohammedpalash.deenverse;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class PrayerReceiver extends BroadcastReceiver {
    public static final String KEY_ITEMS = "prayer_alert_items";
    private static final String CHANNEL = "prayer_alerts";

    public static void scheduleAll(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences(DailyHadithReceiver.PREFS, Context.MODE_PRIVATE);
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_ITEMS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long t = o.optLong("t", 0);
                if (t <= System.currentTimeMillis()) continue;
                Intent intent = new Intent(context, PrayerReceiver.class);
                intent.putExtra("name", o.optString("name", "নামাজ"));
                intent.putExtra("advance", o.optInt("advance", 0));
                PendingIntent pi = PendingIntent.getBroadcast(context, 4000 + i, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                try {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
                } catch (Exception e) {
                    am.set(AlarmManager.RTC_WAKEUP, t, pi);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void cancelAll(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < 80; i++) {
            Intent intent = new Intent(context, PrayerReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(context, 4000 + i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.cancel(pi);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            scheduleAll(context);
            return;
        }
        String name = intent.getStringExtra("name");
        int advance = intent.getIntExtra("advance", 0);
        if (name == null) name = "নামাজ";
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, "নামাজের অ্যালার্ট", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("নামাজের সময়ের নোটিফিকেশন");
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String body = advance > 0
                ? name + " নামাজের আর " + advance + " মিনিট বাকি"
                : name + " নামাজের সময় হয়েছে";
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        Notification n = b
                .setSmallIcon(context.getResources().getIdentifier(
                        "ic_launcher", "mipmap", context.getPackageName()))
                .setContentTitle("নামাজের সময় — Deenverse")
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE)
                .build();
        try {
            nm.notify(2000 + (int) (System.currentTimeMillis() % 500), n);
        } catch (SecurityException ignored) {
        }
    }
}
