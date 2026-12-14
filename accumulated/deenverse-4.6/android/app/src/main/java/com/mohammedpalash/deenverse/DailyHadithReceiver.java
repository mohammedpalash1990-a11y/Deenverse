package com.mohammedpalash.deenverse;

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

import java.util.Calendar;

public class DailyHadithReceiver extends BroadcastReceiver {
    public static final String PREFS = "deenverse";
    public static final String KEY_TEXTS = "daily_texts";
    public static final String KEY_HOUR = "daily_hour";
    public static final String KEY_MINUTE = "daily_minute";
    public static final String KEY_ON = "daily_on";
    private static final String CHANNEL = "daily_hadith";

    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_ON, false)) return;
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            MainActivity.scheduleAlarm(context,
                    prefs.getInt(KEY_HOUR, 7), prefs.getInt(KEY_MINUTE, 0));
            return;
        }
        String text = null;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_TEXTS, "[]"));
            if (arr.length() > 0) {
                int doy = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
                text = arr.optString(doy % arr.length(), null);
            }
        } catch (Exception ignored) {
        }
        if (text == null || text.isEmpty()) {
            text = "আজকের হাদিস পড়তে Deenverse খুলুন।";
        }
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, "দৈনিক হাদিস", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("প্রতিদিন একটি হাদিস");
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        Notification n = b
                .setSmallIcon(context.getResources().getIdentifier(
                        "ic_launcher", "mipmap", context.getPackageName()))
                .setContentTitle("আজকের হাদিস — Deenverse")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        try {
            nm.notify(1001, n);
        } catch (SecurityException ignored) {
        }
        // schedule tomorrow
        int hour = prefs.getInt(KEY_HOUR, 7);
        int minute = prefs.getInt(KEY_MINUTE, 0);
        MainActivity.scheduleAlarm(context, hour, minute);
    }
}
