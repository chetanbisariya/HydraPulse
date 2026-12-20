package com.chetanbisariya.hydrapulse.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.chetanbisariya.hydrapulse.HydraPulseApplication
import com.chetanbisariya.hydrapulse.MainActivity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType

class HydrationGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HydraPulseApplication
        val repo = app.container.hydrationRepository
        val profile = repo.getProfile()
        val achieved = repo.getTodayEffectiveTotal()
        val target = repo.getTodayTargetMl()
        val percent = if (target > 0) ((achieved * 100) / target).coerceIn(0, 100) else 0
        val achievedText = HydrationCalculator.formatVolume(achieved, profile.unitSystem)
        val targetText = HydrationCalculator.formatVolume(target, profile.unitSystem)
        val quick250Label = "+${HydrationCalculator.formatVolume(250, profile.unitSystem)}"
        val quick500Label = "+${HydrationCalculator.formatVolume(500, profile.unitSystem)}"

        provideContent {
            HydrationWidgetContent(
                achievedText = achievedText,
                targetText = targetText,
                percent = percent,
                quick250Label = quick250Label,
                quick500Label = quick500Label
            )
        }
    }
}

@Composable
private fun HydrationWidgetContent(
    achievedText: String,
    targetText: String,
    percent: Int,
    quick250Label: String,
    quick500Label: String
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF0A2A43))
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HydraPulse",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF7DD3FC)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "$percent%",
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = "$achievedText / $targetText",
            style = TextStyle(
                color = ColorProvider(Color(0xFFE0F2FE)),
                fontSize = 14.sp
            )
        )
        Spacer(modifier = GlanceModifier.height(10.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Button(
                text = quick250Label,
                onClick = actionRunCallback<QuickAdd250Action>()
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Button(
                text = quick500Label,
                onClick = actionRunCallback<QuickAdd500Action>()
            )
        }
    }
}

class QuickAdd250Action : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as HydraPulseApplication
        app.container.hydrationRepository.logDrink(250, BeverageType.WATER, "Glass")
        HydrationGlanceWidget().updateAll(context)
    }
}

class QuickAdd500Action : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as HydraPulseApplication
        app.container.hydrationRepository.logDrink(500, BeverageType.WATER, "Bottle")
        HydrationGlanceWidget().updateAll(context)
    }
}

class HydrationGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HydrationGlanceWidget()
}
