// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import orinasa.njarasoa.maripanatokana.MainActivity
import orinasa.njarasoa.maripanatokana.R
import orinasa.njarasoa.maripanatokana.data.remote.wmoDescriptionRes
import orinasa.njarasoa.maripanatokana.ui.common.components.weatherIconRes
import orinasa.njarasoa.maripanatokana.domain.model.WeatherData
import orinasa.njarasoa.maripanatokana.domain.model.isDaytime
import orinasa.njarasoa.maripanatokana.widget.theme.WidgetColorProviders
import orinasa.njarasoa.maripanatokana.ui.common.clockFormat
import orinasa.njarasoa.maripanatokana.ui.common.clockPattern
import orinasa.njarasoa.maripanatokana.ui.common.uses24HourClock
import java.util.Date

class WeatherWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetWeatherFetcher.render(context)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val metricPrimary = prefs.getBoolean("metric_primary", true)
        val hasCachedLocation = context.getSharedPreferences("private_prefs", Context.MODE_PRIVATE).getFloat("lat", Float.MIN_VALUE) != Float.MIN_VALUE

        provideContent {
            GlanceTheme {
                if (data != null) {
                    WeatherWidgetContent(data, metricPrimary)
                } else {
                    WidgetError(hasCachedLocation)
                }
            }
        }
    }
}

@Composable
internal fun WidgetError(hasCachedLocation: Boolean = false) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(widgetImage(context, R.drawable.widget_background))
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = context.getString(
                if (hasCachedLocation) R.string.widget_tap_to_refresh
                else R.string.widget_open_app
            ),
            style = TextStyle(
                color = WidgetColorProviders.onSurfaceVariant,
                fontSize = 12.sp,
            ),
        )
    }
}

@SuppressLint("LocalContextConfigurationRead")
@Composable
private fun WeatherWidgetContent(data: WeatherData, metricPrimary: Boolean) {
        val baseContext = LocalContext.current
        val context = remember(baseContext) {
            val prefs = baseContext.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val localeIndex = prefs.getInt("locale_index", 0).coerceIn(orinasa.njarasoa.maripanatokana.ui.common.supportedLocales.indices)
            val locale = java.util.Locale.forLanguageTag(orinasa.njarasoa.maripanatokana.ui.common.supportedLocales[localeIndex].tag)
            val config = android.content.res.Configuration(baseContext.resources.configuration)
            config.setLocale(locale)
            baseContext.createConfigurationContext(config)
        }
    // 24-hour or 12-hour as the device; the AM/PM marker in the app language
    // The refresh time is in the phone's time zone now. A long-lived process can keep the zone of an earlier place
    java.util.TimeZone.setDefault(null)
    val timeFormat = remember(context) { clockFormat(clockPattern(uses24HourClock(context)), context.resources.configuration.locales[0]) }
    val refreshTime = timeFormat.format(Date(data.timestamp))
    val (tempPrimary, tempSecondary) = data.temperature.displayDual(metricPrimary)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(widgetImage(context, R.drawable.widget_background))
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // -- Top row: "Today in {city}" + refresh time --
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(R.string.widget_now_in, data.locationName),
                    style = TextStyle(
                        color = WidgetColorProviders.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                if (data.alerts.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = "\u26A0\uFE0F ${data.alerts.size}",
                        style = TextStyle(
                            color = androidx.glance.color.ColorProvider(androidx.compose.ui.graphics.Color(0xFFFF4444), androidx.compose.ui.graphics.Color(0xFFFF4444)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = GlanceModifier
                        .clickable(actionRunCallback<RefreshActionCallback>())
                        // A wider area to tap: the padding is part of it. No vertical padding, so nothing else moves
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    Text(
                        text = refreshTime,
                        style = TextStyle(
                            color = WidgetColorProviders.onSurfaceVariant,
                            fontSize = 12.sp,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Image(
                        provider = widgetImage(context, R.drawable.ic_refresh),
                        contentDescription = context.getString(R.string.cd_refresh),
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = androidx.glance.ColorFilter.tint(WidgetColorProviders.onSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(2.dp))

            // -- Bottom row: dual-unit temp + description --
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ltr(tempPrimary),
                    style = TextStyle(
                        color = WidgetColorProviders.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = ltr(tempSecondary),
                    style = TextStyle(
                        color = WidgetColorProviders.onSurfaceVariant,
                        fontSize = 14.sp,
                    ),
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Image(
                    provider = widgetImage(context, weatherIconRes(data.weatherCode, night = !isDaytime(data.timestamp, data.sunrise * 1000, data.sunset * 1000))),
                    contentDescription = null,
                    modifier = GlanceModifier.size(24.dp),
                )
                Spacer(modifier = GlanceModifier.width(2.dp))
                Text(
                    text = context.getString(wmoDescriptionRes(data.weatherCode)),
                    style = TextStyle(
                        color = WidgetColorProviders.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
