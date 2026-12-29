package com.flightdecker.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class FlightCardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { FlightWidgetHelper.updateFullCard(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val widgetId = intent.getIntExtra(FlightWidgetHelper.EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (intent.action) {
            FlightWidgetHelper.ACTION_NEXT_FLIGHT -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    FlightWidgetHelper.cycleNextFlight(context, widgetId)
                }
            }
            FlightWidgetHelper.ACTION_REFRESH -> {
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val pending = goAsync()
                    Thread {
                        try {
                            FlightWidgetHelper.refreshWidgetFlight(context.applicationContext, widgetId)
                        } finally {
                            pending.finish()
                        }
                    }.start()
                }
            }
        }
    }
}
