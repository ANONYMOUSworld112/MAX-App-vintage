package com.example.services.recording

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.core.common.MaxConstants
import com.example.features.capture.QuickCaptureActivity

class MaxCaptureWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val captureIntent = Intent(context, QuickCaptureActivity::class.java).apply {
            action = MaxConstants.ACTION_QUICK_CAPTURE
            putExtra(MaxConstants.EXTRA_LAUNCH_ROUTE, "WIDGET")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val capturePi = PendingIntent.getActivity(
            context,
            301,
            captureIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val askIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MaxConstants.EXTRA_NAVIGATE_TO, MaxConstants.NAV_TARGET_ASSISTANT)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val askPi = PendingIntent.getActivity(
            context,
            302,
            askIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.max_capture_widget)
            views.setOnClickPendingIntent(R.id.widget_capture_btn, capturePi)
            views.setOnClickPendingIntent(R.id.widget_ask_btn, askPi)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
