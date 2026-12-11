package com.sayanthrock.colorosthemes.lsposed;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Home-screen clock widget honouring the saved clock-style preference. */
public class ClockWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    static RemoteViews buildViews(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                "full_customizer", Context.MODE_PRIVATE);
        String style = prefs.getString("clock_style", "Minimal");
        Date now = new Date();
        String time = new SimpleDateFormat("h:mm", Locale.getDefault()).format(now);
        String date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now);

        RemoteViews views = new RemoteViews(context.getPackageName(),
                R.layout.widget_clock);
        views.setTextViewText(R.id.widget_time, time);
        views.setTextViewText(R.id.widget_date, date + " · " + style);
        if ("Bold".equals(style) || "Digital Glow".equals(style)) {
            views.setTextColor(R.id.widget_time, 0xFFE2B884);
        } else {
            views.setTextColor(R.id.widget_time, 0xFFF6F3EC);
        }
        Intent open = new Intent(context, FullCustomizerActivity.class);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        return views;
    }
}
