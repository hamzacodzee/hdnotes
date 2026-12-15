package com.hd.notes.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.hd.notes.R

open class BaseTestWidgetProvider(private val label: String) : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_native_test).apply {
                setTextViewText(R.id.widget_test_title, label)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

class TestWidget01Provider : BaseTestWidgetProvider("T01: 4x2 Native")
class TestWidget02Provider : BaseTestWidgetProvider("T02: 4x1 Native")
class TestWidget03Provider : BaseTestWidgetProvider("T03: 3x2 Native")
class TestWidget04Provider : BaseTestWidgetProvider("T04: 2x2 Fixed")
class TestWidget05Provider : BaseTestWidgetProvider("T05: 4x2 Fixed")
class TestWidget06Provider : BaseTestWidgetProvider("T06: 2x2 + Preview")
class TestWidget07Provider : BaseTestWidgetProvider("T07: 4x2 + Preview")
class TestWidget08Provider : BaseTestWidgetProvider("T08: 2x2 + ConfigOpt")
class TestWidget09Provider : BaseTestWidgetProvider("T09: 2x2 + Bounds")

class TestWidget10GlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteWidget()
}

