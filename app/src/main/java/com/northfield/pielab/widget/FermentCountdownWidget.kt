package com.northfield.pielab.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.pielab.MainActivity
import com.northfield.pielab.R
import com.northfield.pielab.data.local.PieLabPreferencesRepository
import kotlin.math.max

class FermentCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val prefs = PieLabPreferencesRepository(context).getSnapshot()
        val nowMs = System.currentTimeMillis()
        val remainingMs = prefs.activeFermentTargetEpochMs - nowMs
        val statusText =
            when {
                prefs.activeFermentTargetEpochMs <= 0L -> context.getString(R.string.widget_no_active)
                remainingMs <= 0L -> context.getString(R.string.widget_ready_now)
                else -> {
                    val totalMinutes = max(1L, remainingMs / 60_000L)
                    val hours = (totalMinutes / 60L).toInt()
                    val mins = (totalMinutes % 60L).toInt()
                    context.getString(R.string.widget_remaining_fmt, hours, mins)
                }
            }
        val titleText = prefs.activeFermentLabel.ifBlank { context.getString(R.string.widget_title) }
        val tapText = context.getString(R.string.widget_tap_open)

        provideContent {
            GlanceTheme {
                WidgetBody(
                    title = titleText,
                    status = statusText,
                    subtitle = tapText,
                )
            }
        }
    }
}

@Composable
private fun WidgetBody(
    title: String,
    status: String,
    subtitle: String,
) {
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(16.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style =
                TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = status,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = subtitle,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            maxLines = 1,
        )
    }
}

class FermentCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FermentCountdownWidget()
}
