package com.example.wellness.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.wellness.R
import com.example.wellness.app.data.preferences.SharedPrefManager
import com.example.wellness.app.ui.activities.MainActivity
import com.example.wellness.app.utils.WorkManagerHelper

class MyWellnessWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_ADD_WATER = "ACTION_ADD_WATER"
        const val ACTION_OPEN_APP = "ACTION_OPEN_APP"
        const val EXTRA_WATER_AMOUNT = "EXTRA_WATER_AMOUNT"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, MyWellnessWidgetProvider::class.java)
            )
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_layout)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {

        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_ADD_WATER -> {
                val amount = intent.getIntExtra(EXTRA_WATER_AMOUNT, 250)
                addWaterFromWidget(context, amount)
            }
            ACTION_OPEN_APP -> {
                openAppFromWidget(context)
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {

                val appWidgetManager = AppWidgetManager.getInstance(context)
                val appWidgetIds = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, MyWellnessWidgetProvider::class.java)
                )
                onUpdate(context, appWidgetManager, appWidgetIds)
            }
            Intent.ACTION_TIME_TICK -> {

                updateAllWidgets(context)
            }
        }
    }

    override fun onEnabled(context: Context) {

        super.onEnabled(context)
        android.util.Log.d("WellnessWidget", "Widget enabled")
    }

    override fun onDisabled(context: Context) {

        super.onDisabled(context)
        android.util.Log.d("WellnessWidget", "Widget disabled")
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val sharedPrefManager = SharedPrefManager(context)
        val todayWater = sharedPrefManager.getTodayWaterIntake()
        val dailyGoal = sharedPrefManager.getWaterGoalWithDefault()
        val progress = if (dailyGoal > 0) {
            (todayWater.amount.toFloat() / dailyGoal * 100).toInt()
        } else {
            0
        }

        // remoteViews
        val views = RemoteViews(context.packageName, R.layout.widget_water_tracker)

        // water data
        views.setTextViewText(R.id.widget_water_amount, "${todayWater.amount} ml")
        views.setTextViewText(R.id.widget_water_goal, "/ $dailyGoal ml")
        views.setTextViewText(R.id.widget_progress_text, "$progress%")

        // progress bar
        views.setProgressBar(R.id.widget_water_progress, 100, progress, false)

        // click intents
        setClickIntents(context, views)

        // widget
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun setClickIntents(context: Context, views: RemoteViews) {

        val appIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_water_tab", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            0,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_layout, appPendingIntent)

        //  250ml button
        val add250Intent = Intent(context, MyWellnessWidgetProvider::class.java).apply {
            action = ACTION_ADD_WATER
            putExtra(EXTRA_WATER_AMOUNT, 250)
        }
        val add250PendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            add250Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_add_250, add250PendingIntent)

        //  500ml button
        val add500Intent = Intent(context, MyWellnessWidgetProvider::class.java).apply {
            action = ACTION_ADD_WATER
            putExtra(EXTRA_WATER_AMOUNT, 500)
        }
        val add500PendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            add500Intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_add_500, add500PendingIntent)

        // Refresh button
        val refreshIntent = Intent(context, MyWellnessWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            3,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent)
    }

    private fun addWaterFromWidget(context: Context, amount: Int) {
        val sharedPrefManager = SharedPrefManager(context)
        val workManagerHelper = WorkManagerHelper(context)

        val todayWater = sharedPrefManager.getTodayWaterIntake()
        val newAmount = todayWater.amount + amount
        val dailyGoal = sharedPrefManager.getWaterGoalWithDefault()


        val updatedWaterIntake = todayWater.copy(amount = newAmount)
        sharedPrefManager.saveWaterIntake(updatedWaterIntake)


        val message = workManagerHelper.getSmartHydrationMessage(newAmount, dailyGoal)
        workManagerHelper.updateHydrationNotificationMessage(message)


        android.widget.Toast.makeText(
            context,
            "💧 $amount ml added!",
            android.widget.Toast.LENGTH_SHORT
        ).show()


        updateAllWidgets(context)


        val updateIntent = Intent("WATER_INTAKE_UPDATED").apply {
            putExtra("current_amount", newAmount)
            putExtra("daily_goal", dailyGoal)
        }
        context.sendBroadcast(updateIntent)

        android.util.Log.d("WellnessWidget", "Added $amount ml from widget. Total: $newAmount ml")
    }

    private fun openAppFromWidget(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_water_tab", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }

    private fun updateAllWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, MyWellnessWidgetProvider::class.java)
        )
        onUpdate(context, appWidgetManager, appWidgetIds)
    }
}