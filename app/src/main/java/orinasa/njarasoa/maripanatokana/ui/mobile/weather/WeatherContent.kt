// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.ui.mobile.weather

import androidx.compose.foundation.layout.PaddingValues
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.chart.ChartViewMode
import orinasa.njarasoa.maripanatokana.ui.common.components.rememberPopupLocale
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.FontPicker
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.LanguageFlagButton
import android.content.Intent
import orinasa.njarasoa.maripanatokana.domain.model.precipIconCode
import orinasa.njarasoa.maripanatokana.domain.model.ThermalIndices
import orinasa.njarasoa.maripanatokana.domain.model.greatCircleKm
import orinasa.njarasoa.maripanatokana.domain.model.isDaytime
import orinasa.njarasoa.maripanatokana.domain.model.FetchError
import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.core.net.toUri
import android.graphics.Canvas
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import orinasa.njarasoa.maripanatokana.domain.model.ActivityIndices
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.ActivitiesCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.CompletableDeferred
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import orinasa.njarasoa.maripanatokana.BuildConfig
import orinasa.njarasoa.maripanatokana.MainActivity
import orinasa.njarasoa.maripanatokana.R
import orinasa.njarasoa.maripanatokana.data.location.PlusCode
import orinasa.njarasoa.maripanatokana.data.repository.PLACE_SUMMARY_MAX_AGE_MS
import orinasa.njarasoa.maripanatokana.data.repository.PlaceWeatherSummary
import orinasa.njarasoa.maripanatokana.data.remote.wmoDescriptionRes
import orinasa.njarasoa.maripanatokana.data.remote.wmoEmoji
import orinasa.njarasoa.maripanatokana.domain.model.AqiStandard
import orinasa.njarasoa.maripanatokana.domain.model.DailyForecast
import orinasa.njarasoa.maripanatokana.domain.model.HourlyAirQuality
import orinasa.njarasoa.maripanatokana.domain.model.PrecipOutlook
import orinasa.njarasoa.maripanatokana.domain.model.dailyAirQuality
import orinasa.njarasoa.maripanatokana.domain.model.aqiDialPosition
import orinasa.njarasoa.maripanatokana.domain.model.uvDialPosition
import orinasa.njarasoa.maripanatokana.domain.model.AirQualityIndex
import orinasa.njarasoa.maripanatokana.domain.model.HourlyForecast
import orinasa.njarasoa.maripanatokana.domain.model.PRESSURE_TREND_HOUR_INDEX
import orinasa.njarasoa.maripanatokana.domain.model.PressureTrend
import orinasa.njarasoa.maripanatokana.domain.model.Temperature
import orinasa.njarasoa.maripanatokana.domain.model.WeatherData
import orinasa.njarasoa.maripanatokana.domain.model.WeatherSource
import orinasa.njarasoa.maripanatokana.domain.model.pressureTrend
import orinasa.njarasoa.maripanatokana.domain.model.WindSpeed
import orinasa.njarasoa.maripanatokana.domain.model.showWindArrow
import orinasa.njarasoa.maripanatokana.domain.model.localDate
import orinasa.njarasoa.maripanatokana.domain.model.SeaConditions
import orinasa.njarasoa.maripanatokana.domain.model.Tides
import orinasa.njarasoa.maripanatokana.domain.model.metersToFeet
import orinasa.njarasoa.maripanatokana.domain.model.nextTides
import orinasa.njarasoa.maripanatokana.domain.model.DailyNormals
import orinasa.njarasoa.maripanatokana.domain.model.ForecastChange
import orinasa.njarasoa.maripanatokana.domain.model.Precipitation
import orinasa.njarasoa.maripanatokana.domain.model.normalFor
import orinasa.njarasoa.maripanatokana.domain.model.NORMAL_DELTA_MIN_C
import orinasa.njarasoa.maripanatokana.domain.model.isUpChange
import orinasa.njarasoa.maripanatokana.domain.model.Pressure
import orinasa.njarasoa.maripanatokana.ui.theme.DarkNavyColorInt
import orinasa.njarasoa.maripanatokana.ui.theme.LocalBodyFont
import orinasa.njarasoa.maripanatokana.ui.theme.SkyBlue
import orinasa.njarasoa.maripanatokana.ui.theme.DewAmber
import orinasa.njarasoa.maripanatokana.ui.theme.HeatOrange
import orinasa.njarasoa.maripanatokana.ui.theme.ChillBlue
import orinasa.njarasoa.maripanatokana.ui.theme.temperatureColor
import orinasa.njarasoa.maripanatokana.domain.model.TemperatureTrend
import orinasa.njarasoa.maripanatokana.domain.model.temperatureTrend
import androidx.compose.ui.graphics.lerp
import orinasa.njarasoa.maripanatokana.domain.model.uvLevel
import orinasa.njarasoa.maripanatokana.ui.theme.Hairline
import orinasa.njarasoa.maripanatokana.ui.theme.HeroGradientBottom
import orinasa.njarasoa.maripanatokana.ui.theme.HeroGradientTop
import orinasa.njarasoa.maripanatokana.ui.theme.SectionSurface
import orinasa.njarasoa.maripanatokana.ui.theme.TileSurface
import orinasa.njarasoa.maripanatokana.ui.theme.TileSurfaceHighlight
import orinasa.njarasoa.maripanatokana.ui.theme.LocalBodyFontFeatures
import orinasa.njarasoa.maripanatokana.ui.theme.LocalDisplayFont
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.AirQualityDetailDialog
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.AqiTierBadge
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.TierPill
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.ChartScrub
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.DailyTemperatureChart
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.ForecastTabs
import orinasa.njarasoa.maripanatokana.ui.common.components.WeatherIcon
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.LevelBar
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.OverviewChart
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.OverviewStyle
import orinasa.njarasoa.maripanatokana.ui.common.components.colorsFor
import orinasa.njarasoa.maripanatokana.domain.model.AqiTier
import orinasa.njarasoa.maripanatokana.ui.theme.AppDarkPrimary
import orinasa.njarasoa.maripanatokana.ui.chart.ChartStyle
import orinasa.njarasoa.maripanatokana.ui.chart.chartDaylight
import orinasa.njarasoa.maripanatokana.ui.chart.chartMidnights
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.SecondScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.border
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.Gauge
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.SunArc
import orinasa.njarasoa.maripanatokana.ui.common.components.MoonPhaseIcon
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.SkyArc
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.CompassDial
import orinasa.njarasoa.maripanatokana.ui.common.components.drawMoon
import orinasa.njarasoa.maripanatokana.domain.model.Moon
import orinasa.njarasoa.maripanatokana.domain.model.Seasons
import kotlin.math.abs
import kotlin.math.roundToInt
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.TemperatureRangeBar
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.WindCompass
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.TemperatureChart
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.UvTierBadge
import orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.WeatherAlertBanner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import orinasa.njarasoa.maripanatokana.ui.common.latitudeText
import orinasa.njarasoa.maripanatokana.ui.common.appDateFormat
import orinasa.njarasoa.maripanatokana.ui.common.clockFormat
import orinasa.njarasoa.maripanatokana.ui.common.clockPattern
import orinasa.njarasoa.maripanatokana.ui.common.hourLabelPattern
import orinasa.njarasoa.maripanatokana.ui.common.uses24HourClock

internal enum class ForecastDisplayMode {
    Temperature,
    Wind,
    Precipitation,
    Pressure,
    Humidity,
    AirQuality,
    Uv,
    HeatIndex,
    WindChill,
}

/**
 * The tab of a forecast card, kept in the settings file, so that the card opens on the tab that was last used.
 * [key] tells the hourly card from the daily card. The web has the same in preferences.ts.
 */
@Composable
internal fun rememberSavedForecastMode(key: String): MutableState<ForecastDisplayMode> {
    val prefs = LocalContext.current.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
    val state = remember(key) {
        mutableStateOf(
            prefs.getString(key, null)
                ?.let { runCatching { ForecastDisplayMode.valueOf(it) }.getOrNull() }
                ?: ForecastDisplayMode.Temperature
        )
    }
    LaunchedEffect(state.value) { prefs.edit().putString(key, state.value.name).apply() }
    return state
}

internal val LocalScale = staticCompositionLocalOf { 1f }
internal fun Float.s(scale: Float) = (this * scale).sp
internal fun Int.sd(scale: Float) = (this * scale).dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WeatherContent(
    data: WeatherData,
    metricPrimary: Boolean,
    fontName: String,
    fontIndex: Int,
    currentFlag: String,
    localizeDigits: (String) -> String,
    osTimeFormat: java.text.DateFormat,
    onToggleUnits: () -> Unit,
    onCycleFont: () -> Unit,
    onSelectFont: (Int) -> Unit,
    onCycleLanguage: () -> Unit,
    onSelectLanguage: (Int) -> Unit,
    onRefresh: () -> Unit,
    onLocationLongClicked: (() -> Unit)? = null, // set for a favorite: opens its rename dialog
    onPlaceListOpened: () -> Unit = {}, // the list of places opened: loads again the places whose weather is old
    onRenameLocation: ((Int) -> Unit)? = null, // opens the rename dialog of the favorite at this index of locationNames
    onManageLocationsClicked: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenChartView: (ChartViewMode) -> Unit = {},
    weatherSource: WeatherSource = WeatherSource.OPEN_METEO,
    isSavedLocation: Boolean = false,
    onGoToCurrentLocation: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    locationIndex: Int = 0,
    locationNames: List<String?> = emptyList(), // list order; null = current (GPS) location
    locationCoordinates: List<Pair<Double, Double>?> = emptyList(), // same order as locationNames; null when not known
    locationSummaries: List<PlaceWeatherSummary?> = emptyList(), // same order as locationNames; cached weather when recent
    onSelectLocation: (Int) -> Unit = {},
    hasLocationOverride: Boolean = false,
    previewLat: Double? = null,
    previewLon: Double? = null,
    refreshFailed: Boolean = false,
    refreshError: FetchError? = null,
    lastKnownFixTime: Long? = null, // time of an old device fix behind the shown GPS weather
    advancedMode: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
) {
    val context = LocalContext.current
    val appLocale = LocalConfiguration.current.locales[0]
    // Remembered: a SimpleDateFormat is costly to make again on each recomposition
    val dateFormat = remember(appLocale) { appDateFormat("EEE d MMM", appLocale) }
    val uses24 = uses24HourClock(context)
    val screenTimeFormat = remember(appLocale, uses24) { clockFormat(clockPattern(uses24), appLocale) }
    // Sunrise and sunset in the place's own time, like the hourly cards and its clock
    val timeFormat = remember(data.utcOffsetSeconds, appLocale, uses24) {
        clockFormat(clockPattern(uses24), appLocale).apply { timeZone = buildLocationTimeZone(data.utcOffsetSeconds) }
    }
    val displayFont = LocalDisplayFont.current
    val bodyFont = LocalBodyFont.current

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val scale = when {
        screenWidthDp >= 400 -> 1f
        screenWidthDp >= 320 -> 0.8f
        else -> 0.7f
    }

    // Switching to a new location goes back to the top.
    val locationKey = "${data.locationName}|${data.locationSubtext}"
    var alertsExpanded by rememberSaveable(locationKey) { mutableStateOf(false) }
    var lastLocationKey by rememberSaveable { mutableStateOf(locationKey) }
    LaunchedEffect(locationKey) {
        if (locationKey != lastLocationKey) {
            lastLocationKey = locationKey
            scrollState.scrollTo(0)
        }
    }

    // Coordinates of the location being shown; dev override wins, cached GPS only for old cached data
    val (displayLat, displayLon) = if (previewLat != null && previewLon != null) {
        previewLat to previewLon
    } else if (data.latitude != null && data.longitude != null) {
        data.latitude to data.longitude
    } else {
        remember(context) {
            val prefs = context.getSharedPreferences("private_prefs", android.content.Context.MODE_PRIVATE)
            prefs.getFloat("lat", 0f).toDouble() to prefs.getFloat("lon", 0f).toDouble()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalScale provides scale) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.sd(scale))
    ) {
        // Fixed header: full-width location block (captured into share images) with the action
        // buttons overlaid on the name line (not captured); only the name shrinks to make room.
        val headerGraphicsLayer = rememberGraphicsLayer()
        // Local script by default; resets for each location
        var showRoman by remember(data.latitude, data.longitude, data.locationName) { mutableStateOf(false) }
        val locationName = if (showRoman) data.romanName ?: data.locationName else data.locationName
        val locationSubtext = if (showRoman && data.romanName != null) data.romanSubtext else data.locationSubtext
        var headerActionsWidth by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        // The list of places opens from the name or the arrow before it, when there is a favorite
        val hasLocationList = locationNames.size > 1
        var pickerOpen by remember { mutableStateOf(false) }
        // A scroll opens the header and shows the footer; 5 s without a scroll folds the header to one line
        // and hides the footer (rules in IdleChrome)
        val chrome = rememberIdleChrome(scrollState)
        val headerCollapsed = !chrome.headerBig
        val chromeMs = if (rememberReduceMotion()) 0 else 250
        // 0 = footer in view, 1 = below the screen edge
        val footerShift by animateFloatAsState(if (chrome.footerVisible) 0f else 1f, tween(chromeMs), label = "footerShift")
        var footerHeight by remember { mutableIntStateOf(0) }
        // The header is outside the scrolling column: when its height changes, the page scrolls by the same
        // amount (below the top of the page), so the content on screen does not move
        var headerHeight by remember { mutableIntStateOf(0) }
        var headerGrowth by remember { mutableIntStateOf(0) }
        val nameSize by animateFloatAsState(if (headerCollapsed) 20f else 30f, tween(chromeMs), label = "nameSize")
        val isRemote = isRemoteTimezone(data.utcOffsetSeconds)
        val updatedText = stringResource(R.string.updated_time, localizeDigits(
            if (android.text.format.DateUtils.isToday(data.timestamp)) screenTimeFormat.format(Date(data.timestamp))
            else "${dateFormat.format(Date(data.timestamp))}, ${screenTimeFormat.format(Date(data.timestamp))}"
        ))
        val refreshFailedText = stringResource(R.string.refresh_failed, localizeDigits(screenTimeFormat.format(Date(data.timestamp)))) +
            (refreshError?.let { " \u00B7 " + stringResource(it.messageResId) } ?: "")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged {
                    if (headerHeight != 0) headerGrowth += it.height - headerHeight
                    headerHeight = it.height
                }
                .padding(top = 16.sd(scale)),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    headerGraphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(headerGraphicsLayer)
                },
        ) {
            Column(
                // A tap on the name opens the list of places; holding a favorite's name renames it
                modifier = if (hasLocationList || onLocationLongClicked != null) {
                    Modifier.combinedClickable(
                        onClick = { if (hasLocationList) pickerOpen = true },
                        onClickLabel = if (hasLocationList) stringResource(R.string.cd_location_list) else null,
                        onLongClick = onLocationLongClicked?.let { rename ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                rename()
                            }
                        },
                        onLongClickLabel = onLocationLongClicked?.let { stringResource(R.string.rename_title) },
                    )
                } else Modifier
            ) {
                HeaderNameLine(
                    // As tall as the action buttons, so the name stays in line with them when the header folds
                    modifier = Modifier.padding(end = with(density) { headerActionsWidth.toDp() }).heightIn(min = 40.dp),
                    name = {
                        Text(
                            text = locationName,
                            fontSize = nameSize.s(scale),
                            lineHeight = (nameSize * 1.2f).s(scale),
                            fontWeight = FontWeight.Bold,
                            fontFamily = displayFont,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    },
                    // Discreet switch between the local script and Latin letters
                    trailing = if (data.romanName != null) { {
                        TouchTarget(
                            Modifier.clip(CircleShape).clickable(role = Role.Button) { showRoman = !showRoman },
                            modifier = Modifier.padding(start = 6.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_translate),
                                contentDescription = stringResource(R.string.cd_roman_name),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (showRoman) 0.85f else 0.45f),
                                modifier = Modifier.padding(4.dp).size(18.dp),
                            )
                        }
                    } } else null,
                    // Folded: the place's time moves up from the second line
                    optional = if (isRemote && headerCollapsed) { {
                        LocalTimeChip(data.utcOffsetSeconds, appLocale, localizeDigits, Modifier.padding(start = 8.dp))
                    } } else null,
                )
                val plusCode = remember(displayLat, displayLon) { PlusCode.encode(displayLat, displayLon) }
                val decimalCoordinates = formatDecimalCoordinates(displayLat, displayLon)
                // The second line always shows: the region and country, or else the coordinates
                // (the Plus Code when the name itself is already the coordinates)
                val secondLine = locationSubtext
                    ?: if (isCoordinatesName(locationName)) plusCode else decimalCoordinates
                AnimatedVisibility(!headerCollapsed, enter = expandVertically(tween(chromeMs)), exit = shrinkVertically(tween(chromeMs))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LocationDetails(
                        place = listOfNotNull(locationName.takeUnless { isCoordinatesName(it) }, locationSubtext).joinToString(", ").ifBlank { null },
                        coordinates = decimalCoordinates,
                        coordinatesShown = "${formatDMS(displayLat, "N", "S")}  ${formatDMS(displayLon, "E", "W")}",
                        plusCode = plusCode,
                        lat = displayLat,
                        lon = displayLon,
                    )
                    Text(
                        text = secondLine,
                        fontSize = 14f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isRemote) {
                        Spacer(modifier = Modifier.width(8.dp))
                        LocalTimeChip(data.utcOffsetSeconds, appLocale, localizeDigits)
                    }
                }
                }
                // The device fix is old: tell when it was taken, in the format of the "Updated" line
                if (lastKnownFixTime != null) {
                    AnimatedVisibility(!headerCollapsed, enter = expandVertically(tween(chromeMs)), exit = shrinkVertically(tween(chromeMs))) {
                        val fixTime = Date(lastKnownFixTime)
                        Text(
                            text = stringResource(R.string.last_known_location) + " · " + localizeDigits(
                                if (android.text.format.DateUtils.isToday(lastKnownFixTime)) screenTimeFormat.format(fixTime)
                                else "${dateFormat.format(fixTime)}, ${screenTimeFormat.format(fixTime)}"
                            ),
                            fontSize = 13f.s(scale),
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // Folded: no "Updated" line; the refresh button in the actions has the data age as its label
            AnimatedVisibility(!headerCollapsed, enter = expandVertically(tween(chromeMs)), exit = shrinkVertically(tween(chromeMs))) {
            Column {
            Spacer(modifier = Modifier.height(6.sd(scale)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TouchTarget(
                    Modifier.clickable(
                        onClick = onRefresh,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.cd_refresh),
                    ),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The fetch time is the phone's; marked as such when the place keeps another time
                    if (isRemoteTimezone(data.utcOffsetSeconds)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_device_phone),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            modifier = Modifier.size(13.sd(scale)),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = updatedText,
                        fontSize = 13f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(13.sd(scale)),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    )
                }
                }
            }
            if (refreshFailed) {
                TouchTarget(Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.cd_refresh)) { onRefresh() }) {
                    Text(
                        text = refreshFailedText,
                        fontSize = 13f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            }
            }
        }

            // The arrow before the name, in the margin outside the share image
            if (hasLocationList) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        // A 48 dp hit area centred in the margin and on the 40 dp name line; it goes a little over the name,
                        // which opens the same list
                        .offset(x = -(12.sd(scale)) - 24.dp, y = (-4).dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.cd_location_list)) { pickerOpen = true },
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.cd_location_list),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp),
                    )
                    val popupLocale = rememberPopupLocale()
                    LaunchedEffect(pickerOpen) { if (pickerOpen) onPlaceListOpened() }
                    DropdownMenu(
                        expanded = pickerOpen,
                        onDismissRequest = { pickerOpen = false },
                        containerColor = Color(0xFF1A1565), // same as the location dialog
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
                    ) {
                    popupLocale.Provide {
                            // A search preview isn't in the list, so nothing is marked as current then
                            val currentIndex = if (hasLocationOverride) -1 else locationIndex
                            // The distances from the place on screen: the current location first, then the favorites nearest first
                            val distancesKm = locationCoordinates.map { c -> c?.let { greatCircleKm(displayLat, displayLon, it.first, it.second) } }
                            val order = listOf(0) + (1 until locationNames.size).sortedBy { distancesKm.getOrNull(it) ?: Double.MAX_VALUE }
                            order.forEach { i ->
                                val name = locationNames[i]
                                DropdownMenuItem(
                                    text = {
                                        // The distance in parentheses, in the main unit then the other; none for the place on screen
                                        val distance = distancesKm.getOrNull(i)?.takeIf { i != currentIndex }?.let { km ->
                                            val kmText = "${km.roundToInt()} km"
                                            val miText = "${(km / 1.609344).roundToInt()} mi"
                                            localizeDigits(if (metricPrimary) "$kmText · $miText" else "$miText · $kmText")
                                        }
                                        val nowMs = System.currentTimeMillis()
                                        val summary = locationSummaries.getOrNull(i)?.takeIf { nowMs - it.timestamp < PLACE_SUMMARY_MAX_AGE_MS }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = (name ?: stringResource(R.string.current_location)) + (distance?.let { " ($it)" } ?: ""),
                                                fontFamily = bodyFont,
                                                fontWeight = if (i == currentIndex) FontWeight.Bold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (i == currentIndex) 1f else 0.85f),
                                            )
                                            if (summary != null) {
                                                val (tempP, tempS) = summary.temperature.displayDual(metricPrimary)
                                                val ageMin = (nowMs - summary.timestamp).coerceAtLeast(0L) / 60_000L
                                                val ageText = if (ageMin == 0L) {
                                                    stringResource(R.string.place_weather_age_now)
                                                } else if (ageMin >= 60 && ageMin % 60 == 0L) {
                                                    stringResource(R.string.place_weather_age_whole_hours, localizeDigits("${ageMin / 60}"))
                                                } else if (ageMin >= 60) {
                                                    stringResource(R.string.place_weather_age_hours, localizeDigits("${ageMin / 60}"), localizeDigits("${ageMin % 60}"))
                                                } else {
                                                    stringResource(R.string.place_weather_age_minutes, localizeDigits("$ageMin"))
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    WeatherIcon(summary.weatherCode, night = summary.isNight, size = 18.dp)
                                                    Text(
                                                        text = localizeDigits("$tempP · $tempS"),
                                                        fontSize = 12.sp,
                                                        fontFamily = bodyFont,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                                        style = TextStyle(textDirection = TextDirection.Ltr),
                                                    )
                                                    Text(
                                                        text = "· $ageText",
                                                        fontSize = 12.sp,
                                                        fontFamily = bodyFont,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (name == null) Icons.Default.LocationOn else Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    // A favorite's name can change: the same dialog as holding the name on screen
                                    trailingIcon = if (name != null && onRenameLocation != null) {
                                        {
                                            IconButton(onClick = {
                                                pickerOpen = false
                                                onRenameLocation(i)
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = stringResource(R.string.rename_title),
                                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    } else null,
                                    onClick = {
                                        pickerOpen = false
                                        onSelectLocation(i)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Header actions: 48 dp buttons, centred on the 40 dp name line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-4).dp)
                    .onSizeChanged { headerActionsWidth = it.width },
            ) {
                // Folded: the refresh button takes the place of the "Updated" line, with its text as the label
                if (headerCollapsed) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefresh, role = Role.Button, onClickLabel = stringResource(R.string.cd_refresh)),
                    ) {
                        // A failed refresh: the error colour and text of the "refresh failed" line it replaces
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (refreshFailed) "$updatedText \u00B7 $refreshFailedText" else updatedText,
                            tint = if (refreshFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                // Folded at another place: the current-location button takes the place of search,
                // as the one tap back; no favourite button, so the name keeps its room
                if (!headerCollapsed || !(isSavedLocation || hasLocationOverride)) {
                    HeaderAction(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.cd_manage_locations),
                        onClick = onManageLocationsClicked,
                    )
                }
                if (isSavedLocation || hasLocationOverride) {
                    if (!headerCollapsed) {
                        HeaderAction(
                            imageVector = if (isSavedLocation) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isSavedLocation) R.string.cd_remove_favorite else R.string.cd_add_favorite
                            ),
                            onClick = onToggleFavorite,
                        )
                    }
                    HeaderAction(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = stringResource(R.string.cd_go_to_current_location),
                        onClick = onGoToCurrentLocation,
                    )
                }
                // Folded: no settings button; a scroll opens the header again
                if (!headerCollapsed) {
                    HeaderAction(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        onClick = onOpenSettings,
                    )
                }
            }
        }

        // The glance, then one card per kind of data, in one free-scrolling column
        // Only when rain falls within the nowcast's two hours: a dry nowcast just repeats the main card's rain line
        val nowcastNow = System.currentTimeMillis()
        val showNowcast = weatherSource == WeatherSource.OPEN_METEO && data.minutelyForecast.any {
            it.time in (nowcastNow - 15 * 60 * 1000L)..(nowcastNow + 2 * 3600 * 1000L) && it.precipitation.mm > 0.05
        }
        val cards = buildList<@Composable () -> Unit> {
            add {
                Column {
                    WeatherAlertBanner(
                        alerts = data.alerts,
                        localizeDigits = localizeDigits,
                        expanded = alertsExpanded,
                        onToggle = { alertsExpanded = !alertsExpanded },
                    )
                    if (advancedMode && data.failedAlertSources.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.alert_sources_unavailable, data.failedAlertSources.joinToString(", ")),
                            fontSize = 11f.s(scale),
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                    // Hero Card
                    val graphicsLayer = rememberGraphicsLayer()
                    val coroutineScope = rememberCoroutineScope()
                    val heroShape = RoundedCornerShape(28.dp)
                    // The copyright line is only in the share image, under the card
                    val textMeasurer = rememberTextMeasurer()
                    val copyrightStyle = TextStyle(fontSize = 9f.s(scale), lineHeight = 11f.s(scale), fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
                    Box {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    val copyright = textMeasurer.measure("© Orinasa Njarasoa", copyrightStyle)
                                    val gap = 8.dp.toPx()
                                    val cardWidth = size.width
                                    val cardHeight = size.height
                                    graphicsLayer.record(size = IntSize(cardWidth.roundToInt(), (cardHeight + gap + copyright.size.height).roundToInt())) {
                                        this@drawWithContent.drawContent()
                                        drawText(copyright, topLeft = Offset((cardWidth - copyright.size.width) / 2, cardHeight + gap))
                                    }
                                    drawContent()
                                }
                                .background(Brush.verticalGradient(listOf(HeroGradientTop, HeroGradientBottom)), heroShape)
                                .border(1.dp, Hairline, heroShape)
                                .padding(horizontal = 24.sd(scale))
                                .padding(top = 20.sd(scale), bottom = 8.sd(scale)),
                        ) {
                            // Condition line
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // No screen reader text: the description is next to it
                                WeatherIcon(data.weatherCode, night = !isDaytime(data.timestamp, data.sunrise * 1000, data.sunset * 1000), size = 64.sd(scale),
                                    modifier = Modifier.clearAndSetSemantics {})
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(wmoDescriptionRes(data.weatherCode)),
                                    fontSize = 16f.s(scale),
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // Rain or snow coming: its own line under the condition
                            glanceOutlookText(data, localizeDigits)?.let {
                                Text(
                                    text = it,
                                    fontSize = 14f.s(scale),
                                    fontFamily = bodyFont,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                )
                            }

                            val (tempPrimary, tempSecondary) = data.temperature.displayDualMixed(metricPrimary)
                            val (maxP, maxS) = data.tempMax.displayDual(metricPrimary)
                            val (minP, minS) = data.tempMin.displayDual(metricPrimary)
                            // Air quality only when it is not good, with both indices as on the air quality card
                            val aqi = data.airQuality?.takeIf { it.primaryTier != AqiTier.GOOD }
                            // The UV index only when it is moderate or higher; it is null or low at night
                            val heroUv = data.uvIndex?.takeIf { uvLevel(it) > 0 }
                            // The heat index or the wind chill, only when one applies
                            val heroHeat = ThermalIndices.heatIndex(data.temperature, data.humidity)
                            val heroFelt = heroHeat ?: ThermalIndices.windChill(data.temperature, data.windSpeed)
                            val heroFeltLabel = stringResource(if (heroHeat != null) R.string.detail_heat_index else R.string.detail_wind_chill)
                            HeroTemperatureLayout(
                                temperature = {
                                    Box(modifier = Modifier.padding(top = 8.sd(scale))) {
                                        TemperatureWithChip(
                                            digitsSize = 80f.s(scale),
                                            secondary = localizeDigits(tempSecondary),
                                            secondaryScale = 0.32f,
                                            chip = { TemperatureTrendChip(data, metricPrimary, localizeDigits, onToggleUnits) },
                                        ) {
                                            DualUnitText(
                                                primary = localizeDigits(tempPrimary),
                                                secondary = localizeDigits(tempSecondary),
                                                primarySize = 80f.s(scale),
                                                secondaryScale = 0.32f,
                                                onClick = onToggleUnits,
                                            )
                                        }
                                    }
                                },
                                range = {
                                    val feltColor = when {
                                        heroHeat != null -> HeatOrange
                                        heroFelt != null -> ChillBlue
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    }
                                    // How fast bare skin freezes at this wind chill (Environment Canada's bands), wrapped to the width of the values
                                    UnderAtSameWidth(under = {
                                        heroFelt?.takeIf { heroHeat == null }?.let { ThermalIndices.frostbiteMinutes(it) }?.let { (low, high) ->
                                            Text(
                                                text = localizeDigits(
                                                    if (low == 0) stringResource(R.string.frostbite_under_minutes, "$high")
                                                    else stringResource(R.string.frostbite_minutes, "$low\u2060\u2013\u2060$high")
                                                ),
                                                fontSize = 12f.s(scale),
                                                lineHeight = 15f.s(scale),
                                                fontFamily = bodyFont,
                                                color = feltColor,
                                            )
                                        }
                                    }) {
                                    Column(modifier = Modifier.padding(top = 8.sd(scale)), verticalArrangement = Arrangement.spacedBy(8.sd(scale))) {
                                        DualUnitText(
                                            primary = localizeDigits("\u2193$minP \u2191$maxP"),
                                            secondary = localizeDigits("\u2193$minS \u2191$maxS"),
                                            onClick = onToggleUnits,
                                        )
                                        // Today's high against the normal, across the space up to the side column
                                        HighVsNormal(data, metricPrimary, localizeDigits, onToggleUnits)
                                        // How the temperature feels, next to it: the heat index or the wind chill when one applies, else feels like
                                        val (feltP, feltS) = (heroFelt ?: data.feelsLike).displayDual(metricPrimary)
                                        Column {
                                            Text(
                                                text = if (heroFelt != null) heroFeltLabel else stringResource(R.string.feels_like),
                                                fontSize = 12f.s(scale),
                                                fontFamily = bodyFont,
                                                color = feltColor,
                                            )
                                            // A thermometer with a plus for the heat index, with a minus for the wind chill, as tall as the two numbers
                                            Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                                                if (heroFelt != null) {
                                                    Icon(
                                                        painter = painterResource(if (heroHeat != null) R.drawable.ic_heat else R.drawable.ic_cold),
                                                        contentDescription = null,
                                                        tint = feltColor,
                                                        modifier = Modifier.fillMaxHeight().aspectRatio(1f).padding(end = 4.dp),
                                                    )
                                                }
                                                DualUnitText(primary = localizeDigits(feltP), secondary = localizeDigits(feltS), primarySize = 15f.s(scale), onClick = onToggleUnits)
                                            }
                                        }
                                    }
                                    }
                                },
                                side = if (aqi == null && heroUv == null) null else {
                                    {
                                        // Air quality first, the UV index under it
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (aqi != null) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            aqi.let {
                                                val (aqiP, aqiS) = it.displayDual()
                                                val usLabel = stringResource(R.string.air_quality_us_aqi)
                                                val euLabel = stringResource(R.string.air_quality_eu_aqi)
                                                val european = it.primaryStandard == AqiStandard.EUROPEAN
                                                DualUnitText(
                                                    primary = localizeDigits(aqiP.toString()),
                                                    secondary = localizeDigits(aqiS.toString()),
                                                    primaryUnit = if (european) euLabel else usLabel,
                                                    secondaryUnit = if (european) usLabel else euLabel,
                                                    primarySize = 14f.s(scale),
                                                    horizontalAlignment = Alignment.End,
                                                )
                                                AqiTierBadge(
                                                    tier = it.primaryTier,
                                                    label = stringArrayResource(R.array.aqi_tier_labels)[it.primaryTier.ordinal],
                                                    fontSize = 11.sp,
                                                    singleLine = true,
                                                )
                                            }
                                        }
                                        if (heroUv != null) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            // A short "UV" on screen, because the full name does not fit on one line in all languages.
                                            // Screen readers read the full name. Same style as the air quality value and its unit.
                                            val uvColor = MaterialTheme.colorScheme.onSurface
                                            val uvValue = localizeDigits("%.1f".format(Locale.US, heroUv))
                                            val uvName = stringResource(R.string.detail_uv_index)
                                            Text(
                                                text = buildAnnotatedString {
                                                    // LTR isolate so RTL locales keep "UV 6.2" in this order
                                                    append('\u2066')
                                                    withStyle(SpanStyle(fontSize = 14f.s(scale) * 0.55f, color = uvColor.copy(alpha = 0.7f))) {
                                                        append("UV")
                                                    }
                                                    withStyle(SpanStyle(fontSize = 14f.s(scale), fontWeight = FontWeight.Bold, color = uvColor)) {
                                                        append(" $uvValue")
                                                    }
                                                    append('\u2069')
                                                },
                                                fontFamily = LocalDisplayFont.current,
                                                style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current),
                                                maxLines = 1,
                                                modifier = Modifier.clearAndSetSemantics { contentDescription = "$uvName $uvValue" },
                                            )
                                            UvTierBadge(
                                                uvIndex = heroUv,
                                                label = stringArrayResource(R.array.uv_labels)[uvLevel(heroUv)],
                                                fontSize = 11.sp,
                                                singleLine = true,
                                            )
                                        }
                                        }
                                    }
                                },
                            )
                            NextHoursStrip(data, metricPrimary, localizeDigits, onToggleUnits)
                        }
                        // The 36 dp circle in a 48 dp hit area
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    coroutineScope.launch {
                                        val header = headerGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                        val content = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                        shareCardBitmap(context, combineBitmaps(header, content))
                                    }
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).background(TileSurface, CircleShape),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_share),
                                    contentDescription = "${stringResource(R.string.cd_share)}: $locationName",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                }
            }
            if (data.hourlyForecast.isNotEmpty()) add {
                val hourlyMode = rememberSavedForecastMode("forecast_tab_hourly")
                SectionCard(stringResource(R.string.section_hourly_forecast), headerGraphicsLayer, shareCopy = true,
                    action = { ChartViewButton { onOpenChartView(ChartViewMode.HOURLY) } }) {
                    if (showNowcast) {
                        Text(
                            text = stringResource(R.string.section_nowcast),
                            fontSize = 14f.s(scale),
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).semantics { heading() },
                        )
                        orinasa.njarasoa.maripanatokana.ui.mobile.weather.components.NowcastCard(
                            items = data.minutelyForecast,
                            isMetricPrimary = metricPrimary,
                            utcOffsetSeconds = data.utcOffsetSeconds,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    HourlyForecastRow(data.hourlyForecast, metricPrimary, data.dailySunrise, data.dailySunset, localizeDigits, onToggleUnits, data.utcOffsetSeconds,
                        hourlyAirQuality = data.hourlyAirQuality.takeIf { data.airQuality != null }.orEmpty(),
                        aqiStandard = data.airQuality?.primaryStandard ?: AqiStandard.US, modeState = hourlyMode)
                }
            }
            if (data.dailyForecast.isNotEmpty()) add {
                val dailyMode = rememberSavedForecastMode("forecast_tab_daily")
                SectionCard(stringResource(R.string.section_this_week), headerGraphicsLayer, shareCopy = true,
                    action = { ChartViewButton { onOpenChartView(ChartViewMode.DAILY) } }) {
                    ForecastChangesBlock(data.forecastChanges, metricPrimary, localizeDigits)
                    DailyForecastList(data.dailyForecast, metricPrimary, localizeDigits, onToggleUnits, data.utcOffsetSeconds,
                        hourlyAirQuality = data.hourlyAirQuality.takeIf { data.airQuality != null }.orEmpty(),
                        aqiStandard = data.airQuality?.primaryStandard ?: AqiStandard.US, modeState = dailyMode,
                        normals = data.normals)
                }
            }
            add {
                SectionCard(stringResource(R.string.section_current_conditions), headerGraphicsLayer, bare = true) {
                    DetailsContent(data, metricPrimary, timeFormat, localizeDigits, onToggleUnits, DetailsPart.NOW)
                }
            }
            add {
                SectionCard(stringResource(R.string.section_sun_air), headerGraphicsLayer, bare = true) {
                    DetailsContent(data, metricPrimary, timeFormat, localizeDigits, onToggleUnits, DetailsPart.SKY)
                }
            }
            if (data.sea != null) add {
                SectionCard(stringResource(R.string.section_sea), headerGraphicsLayer, bare = true) {
                    DetailsContent(data, metricPrimary, timeFormat, localizeDigits, onToggleUnits, DetailsPart.SEA)
                }
            }
            add {
                SectionCard(stringResource(R.string.section_activities), headerGraphicsLayer, bare = true) {
                    // Day or night now, not at the fetch time: the data can be some hours old
                    val isDay = isDaytime(System.currentTimeMillis() / 1000, data.sunrise, data.sunset)
                    val activityIndices = remember(data, isDay) { ActivityIndices.fromWeatherData(data, isDay) }
                    ActivitiesCard(indices = activityIndices)
                }
            }
        }
        // The footer floats over the bottom of the content, down to the screen edge
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Applied here because the scroll range is known after the column is measured
                .onSizeChanged {
                    if (headerGrowth != 0 && scrollState.value > 0) scrollState.dispatchRawDelta(headerGrowth.toFloat())
                    headerGrowth = 0
                }
                // Soft fade where content scrolls under the fixed header, and under the footer while it is in view.
                // The offscreen layer lets the content fade over the Blue Marble image (a plain overlay shows a band).
                // Keep it unless profiling on a low-end device shows jank during scroll.
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black,
                            endY = 16.dp.toPx(),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                    if (footerShift < 1f) {
                        val footerTop = size.height - footerHeight
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                1f to Color.Black.copy(alpha = footerShift),
                                startY = footerTop - 16.dp.toPx(),
                                endY = footerTop,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                }
                .verticalScroll(scrollState)
                // The footer's space stays at the bottom at all times, so the content does not move when it slides
                .padding(top = 16.sd(scale), bottom = 16.sd(scale) + with(density) { footerHeight.toDp() }),
            verticalArrangement = Arrangement.spacedBy(12.sd(scale)),
        ) {
            cards.forEach { it() }
        }

        // Fixed footer. It slides down below the screen edge when hidden
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { footerHeight = it.height }
                    .graphicsLayer { translationY = size.height * footerShift }
                    // Hidden: not for screen readers
                    .then(if (chrome.footerVisible) Modifier else Modifier.clearAndSetSemantics {})
                    .navigationBarsPadding()
                    .padding(top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Font icon + name: a tap shows the next font; holding it lists them
                var fontPickerOpen by remember { mutableStateOf(false) }
                val haptic = LocalHapticFeedback.current
                Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                TouchTarget(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .combinedClickable(
                            onClick = onCycleFont,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cd_change_font),
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                fontPickerOpen = true
                            },
                            onLongClickLabel = stringResource(R.string.cd_show_all),
                        ),
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_font),
                        contentDescription = stringResource(R.string.cd_change_font),
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = fontName.substringBefore(" + "),
                        fontSize = 11f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 1,
                    )
                }
                }
                // A visible way to the list that holding the pill opens
                ShowAllChevron(onClick = { fontPickerOpen = true })
                }
                if (fontPickerOpen) FontPicker(fontIndex, onSelectFont, onDismiss = { fontPickerOpen = false })
                }
                // "Help" and "About" (which credits the data sources) + version, centered between the font and
                // the flag; they wrap rather than push the flag off the screen
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        listOf(R.string.help_title to onOpenHelp, R.string.about_title to onOpenAbout).forEachIndexed { i, (label, open) ->
                            if (i > 0) Text(" \u00B7 ", fontSize = 10f.s(scale), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                            TouchTarget(Modifier.clickable(onClick = open, role = Role.Button)) {
                                Text(
                                    text = stringResource(label),
                                    fontSize = 10f.s(scale),
                                    lineHeight = 13f.s(scale),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        fontSize = 9f.s(scale),
                        lineHeight = 12f.s(scale),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                    )
                }
                // Language flag
                LanguageFlagButton(
                    flag = currentFlag,
                    fontSize = 16f.s(scale),
                    padding = PaddingValues(start = 10.dp, end = 2.dp, top = 3.dp, bottom = 3.dp),
                    onCycleLanguage = onCycleLanguage,
                    onSelectLanguage = onSelectLanguage,
                    alpha = 0.7f,
                    footer = true,
                )
            }
        }
        } // end Box(content, footer)
    }
    } // end CompositionLocalProvider(LocalScale)
    } // end Box
}

/**
 * The header and footer state of the main page, from its scrolls (finger, fling, mouse wheel, keyboard).
 * Only a scroll opens them. Dialogs, menus and sheets take the window focus, so they stop the fold.
 * With TalkBack, the header stays big and the footer stays in view.
 */
@Composable
private fun rememberIdleChrome(scrollState: ScrollState): IdleChrome {
    var chrome by remember { mutableStateOf(IdleChrome.start(SystemClock.uptimeMillis())) }
    // The time starts again at the end of a scroll, which is the last moment of the scroll
    val scrolling = scrollState.isScrollInProgress
    LaunchedEffect(scrolling) { chrome = chrome.scrollStarted(SystemClock.uptimeMillis()) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) { chrome = chrome.dialogOpen(!windowFocused, SystemClock.uptimeMillis()) }
    val touchExploration = rememberTouchExploration()
    LaunchedEffect(touchExploration) { chrome = chrome.a11yLock(touchExploration, SystemClock.uptimeMillis()) }
    LaunchedEffect(chrome, scrolling) {
        if (scrolling) return@LaunchedEffect
        val wait = chrome.msUntilFold(SystemClock.uptimeMillis()) ?: return@LaunchedEffect
        delay(wait)
        chrome = chrome.tick(SystemClock.uptimeMillis())
    }
    return chrome
}

/** True while TalkBack (touch exploration) is on. */
@Composable
private fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var enabled by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}

/** True when the system setting "remove animations" is on (animator duration scale 0). */
@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * A small down arrow after a footer pill (font, language): a tap opens the same list as holding the pill.
 * Twin: the show-all buttons in web/src/lib/components/Footer.svelte
 */
@Composable
internal fun ShowAllChevron(onClick: () -> Unit, alpha: Float = 0.7f) {
    TouchTarget(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick)) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_show_all),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            modifier = Modifier.padding(end = 6.dp).size(12.dp),
        )
    }
}

/** The place's own time in a small chip, after the region line (or after the name in the folded header). */
@Composable
private fun LocalTimeChip(utcOffsetSeconds: Int, appLocale: Locale, localizeDigits: (String) -> String, modifier: Modifier = Modifier) {
    val time = localizeDigits(formatLocationCurrentTime(utcOffsetSeconds, appLocale, uses24HourClock(LocalContext.current)))
    Text(
        text = "\uD83D\uDD53 $time",
        fontSize = 12f.s(LocalScale.current),
        fontFamily = LocalDisplayFont.current,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        maxLines = 1,
        modifier = modifier
            // Screen readers read the time only, not the clock emoji
            .clearAndSetSemantics { text = AnnotatedString(time) }
            .background(TileSurface, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * The name line of the header. The name takes the free width first (one line, cut with "…"), after it comes
 * [trailing], then [optional] only when it fits in full in the width that is left; else [optional] does not show.
 * Twin: the .name-row in web/src/lib/components/WeatherScreen.svelte
 */
@Composable
private fun HeaderNameLine(
    name: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
    optional: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(name, trailing ?: {}, optional ?: {}), modifier = modifier) { (nameM, trailingM, optionalM), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val after = trailingM.map { it.measure(loose) }
        val afterWidth = after.sumOf { it.width }
        val namePlaceable = nameM.map { it.measure(loose.copy(maxWidth = maxOf(0, constraints.maxWidth - afterWidth))) }
        val used = afterWidth + namePlaceable.sumOf { it.width }
        val extra = optionalM.map { it.measure(loose.copy(maxWidth = Constraints.Infinity)) }
            .takeIf { o -> used + o.sumOf { it.width } <= constraints.maxWidth }.orEmpty()
        val row = namePlaceable + after + extra
        val w = maxOf(constraints.minWidth, row.sumOf { it.width })
        val h = maxOf(constraints.minHeight, row.maxOfOrNull { it.height } ?: 0)
        layout(w, h) {
            // Start to end, centred down the line; placeRelative turns the order in Arabic
            var x = 0
            row.forEach { p ->
                p.placeRelative(x, (h - p.height) / 2)
                x += p.width
            }
        }
    }
}

/**
 * Gives a small control a hit area of at least 48 x 48 dp but keeps its own layout size: the extra room goes
 * over its neighbours. [clickModifier] (the click, and a clip for the ripple) goes on the hit area; [content] is
 * the visible control, in the middle of it.
 */
@Composable
internal fun TouchTarget(clickModifier: Modifier, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(
        content = { Box(clickModifier, contentAlignment = Alignment.Center) { content() } },
        modifier = modifier,
    ) { measurables, constraints ->
        val target = measurables.first()
        val min = 48.dp.roundToPx()
        // The control's own size, from its intrinsic size
        val w = target.maxIntrinsicWidth(constraints.maxHeight).coerceIn(constraints.minWidth, constraints.maxWidth)
        val h = target.maxIntrinsicHeight(w).coerceIn(constraints.minHeight, constraints.maxHeight)
        val placeable = target.measure(Constraints.fixed(maxOf(w, min), maxOf(h, min)))
        layout(w, h) { placeable.place((w - placeable.width) / 2, (h - placeable.height) / 2) }
    }
}

@Composable
private fun HeaderAction(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Shared glass surface for section cards and tiles. */
internal fun Modifier.glass(
    color: Color = TileSurface,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
): Modifier = this
    .background(color, shape)
    .border(1.dp, Hairline, shape)

@Composable
internal fun DualUnitText(
    primary: String,
    secondary: String,
    primarySize: TextUnit = 16f.s(LocalScale.current),
    color: Color = Color.Unspecified,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    onClick: (() -> Unit)? = null,
    primaryUnit: String? = null,
    secondaryUnit: String? = null,
    secondaryScale: Float = 0.75f,
    secondaryAlpha: Float = 0.55f,
) {
    val displayFont = LocalDisplayFont.current
    val fontFeatures = LocalBodyFontFeatures.current
    val resolvedColor = if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurface
    // A value that wraps keeps its lines centred when the value is
    val textAlign = if (horizontalAlignment == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Unspecified
    Column(
        horizontalAlignment = horizontalAlignment,
        modifier = if (onClick != null) Modifier.clickable(
            onClick = onClick,
            role = Role.Button,
            onClickLabel = stringResource(R.string.cd_toggle_units)
        ) else Modifier
    ) {
        Text(
            text = buildAnnotatedString {
                // LTR isolate so RTL locales (Arabic) keep "16.1°C" in number-then-unit order.
                append('\u2066')
                withStyle(SpanStyle(fontSize = primarySize, fontWeight = FontWeight.Bold, fontFamily = displayFont, color = resolvedColor)) {
                    append(primary)
                }
                if (primaryUnit != null) {
                    withStyle(SpanStyle(fontSize = primarySize * 0.55f, fontWeight = FontWeight.Normal, fontFamily = displayFont, color = resolvedColor.copy(alpha = 0.7f))) {
                        append(" $primaryUnit")
                    }
                }
                append('\u2069')
            },
            style = TextStyle(fontFeatureSettings = fontFeatures, textAlign = textAlign),
        )
        Text(
            text = buildAnnotatedString {
                append('\u2066')
                withStyle(SpanStyle(fontSize = primarySize * secondaryScale, fontWeight = FontWeight.Normal, fontFamily = displayFont, color = resolvedColor.copy(alpha = secondaryAlpha))) {
                    append(secondary)
                }
                if (secondaryUnit != null) {
                    withStyle(SpanStyle(fontSize = primarySize * 0.55f, fontWeight = FontWeight.Normal, fontFamily = displayFont, color = resolvedColor.copy(alpha = 0.45f))) {
                        append(" $secondaryUnit")
                    }
                }
                append('\u2069')
            },
            style = TextStyle(fontFeatureSettings = fontFeatures, textAlign = textAlign),
        )
    }
}

@Composable
internal fun HeroStatDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .width(1.dp)
            .background(Hairline)
    )
}

/** A card of weather data, always open, with a title and a share button. */
@Composable
internal fun SectionCard(
    title: String,
    headerGraphicsLayer: GraphicsLayer,
    // No surface of its own, for sections whose tiles are already cards
    bare: Boolean = false,
    // The share image shows a copy of the content with every item (rows that scroll sideways wrap)
    shareCopy: Boolean = false,
    // A button in the header before the share button, for example the chart view button
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val bodyFont = LocalBodyFont.current
    val graphicsLayer = rememberGraphicsLayer()
    val wideLayer = rememberGraphicsLayer()
    // Set while the hidden share copy is drawn for a share image
    var wideDrawn by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val scale = LocalScale.current

    val sectionShape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (bare) Modifier else Modifier.glass(SectionSurface, sectionShape))
            .clip(sectionShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // The 48 dp share button takes 2 dp more each side than a 44 dp row: the padding is 2 dp less
                .padding(start = if (bare) 4.dp else 16.dp, end = if (bare) 0.dp else 2.dp, top = 4.dp, bottom = 4.dp)
                // Large text: the title can take two lines
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 17f.s(scale),
                fontWeight = FontWeight.Bold,
                fontFamily = bodyFont,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            action?.invoke()
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        val header = headerGraphicsLayer.toImageBitmap().asAndroidBitmap()
                        val layer = if (shareCopy) {
                            val drawn = CompletableDeferred<Unit>()
                            wideDrawn = drawn
                            drawn.await()
                            wideLayer
                        } else graphicsLayer
                        val content = layer.toImageBitmap().asAndroidBitmap()
                        wideDrawn = null
                        shareCardBitmap(context, combineBitmaps(header, content))
                    }
                },
                // No container: 48 dp looks the same as 36 dp, only the hit area grows
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = "${stringResource(R.string.cd_share)}: $title",
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(start = if (bare) 0.dp else 12.dp, end = if (bare) 0.dp else 12.dp, bottom = 12.dp)
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                }
        ) {
            content()
        }
        // The hidden share copy: it takes no room and is drawn only into wideLayer
        wideDrawn?.let { drawn ->
            Box(Modifier.layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                layout(0, 0) { placeable.place(0, 0) }
            }) {
                Column(
                    modifier = Modifier
                        .padding(start = if (bare) 0.dp else 12.dp, end = if (bare) 0.dp else 12.dp, bottom = 12.dp)
                        .width(IntrinsicSize.Max)
                        .drawWithContent {
                            wideLayer.record { this@drawWithContent.drawContent() }
                            drawn.complete(Unit)
                        }
                ) {
                    CompositionLocalProvider(LocalShareCopy provides true) { content() }
                }
            }
        }
    }
}

/** The button that opens the chart view, in the header of the hourly and 10-day cards. 48 dp, as the share button. */
@Composable
private fun ChartViewButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chart),
            contentDescription = stringResource(R.string.chart_view_open),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Items a line in a share image: at most [max], and the lines as even as possible. */
internal fun shareItemsPerLine(count: Int, max: Int): Int {
    val lines = (count + max - 1) / max
    return if (lines <= 1) count.coerceAtLeast(1) else (count + lines - 1) / lines
}

/** True in the hidden copy of a card that is drawn for a share image: rows wrap, only the selected tab shows. */
internal val LocalShareCopy = staticCompositionLocalOf { false }

/** The text on rain or snow coming in the next 24 hours; null when they stay dry. */
@Composable
private fun glanceOutlookText(data: WeatherData, localizeDigits: (String) -> String): String? {
    val outlook = remember(data.hourlyForecast, data.minutelyForecast) { PrecipOutlook.from(data.hourlyForecast, data.minutelyForecast) }
        ?.takeIf { it.kind != PrecipOutlook.Kind.DRY } ?: return null
    // A time with minutes: the minutely forecast gives times between the full hours
    val appLocale = LocalConfiguration.current.locales[0]
    val uses24 = uses24HourClock(LocalContext.current)
    val hourFormat = remember(data.utcOffsetSeconds, appLocale, uses24) {
        clockFormat(clockPattern(uses24), appLocale).apply { timeZone = buildLocationTimeZone(data.utcOffsetSeconds) }
    }
    val time = outlook.time?.let { localizeDigits(hourFormat.format(Date(it))) }.orEmpty()
    return when (outlook.kind) {
        PrecipOutlook.Kind.STARTS -> stringResource(if (outlook.snow) R.string.outlook_snow_from else R.string.outlook_rain_from, time)
        PrecipOutlook.Kind.STOPS -> stringResource(if (outlook.snow) R.string.outlook_snow_until else R.string.outlook_rain_until, time)
        PrecipOutlook.Kind.ALL_DAY -> stringResource(if (outlook.snow) R.string.outlook_snow_all_day else R.string.outlook_rain_all_day)
        PrecipOutlook.Kind.DRY -> null
    }
}

/** [content] with [under] below it. [under] wraps to [content]'s width, so it does not make the column wider. */
@Composable
private fun UnderAtSameWidth(under: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(contents = listOf(content, under)) { (main, below), constraints ->
        val top = main.map { it.measure(constraints) }
        val width = top.maxOfOrNull { it.width } ?: 0
        val bottom = below.map { it.measure(Constraints(maxWidth = width)) }
        layout(width, (top + bottom).sumOf { it.height }) {
            var y = 0
            (top + bottom).forEach { it.place(0, y); y += it.height }
        }
    }
}

/**
 * The big temperature across the card, the high/low lines under it, and [side] at the end edge.
 * The side column sits beside the high/low lines and rises beside the °F line when it needs to,
 * but never up beside the big digits; the layout grows when the side column is taller.
 */
@Composable
private fun HeroTemperatureLayout(
    temperature: @Composable () -> Unit,
    range: @Composable () -> Unit,
    side: (@Composable () -> Unit)?,
) {
    Layout(
        content = {
            temperature()
            range()
            side?.invoke()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val temp = measurables[0].measure(loose)
        val gap = 16.dp.roundToPx()
        // The range's own width, without lines that wrap to the space they get (the normal line has no intrinsic width)
        val rangeOwnWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(constraints.maxWidth)
        val sidePlaceable = measurables.getOrNull(2)?.measure(
            loose.copy(maxWidth = (constraints.maxWidth - rangeOwnWidth - gap).coerceAtLeast(0))
        )
        // The range then gets all the width up to the side column (the full width without one)
        val rangeMaxWidth = sidePlaceable?.let { (constraints.maxWidth - it.width - gap).coerceAtLeast(rangeOwnWidth) } ?: constraints.maxWidth
        val rangePlaceable = measurables[1].measure(loose.copy(maxWidth = rangeMaxWidth))
        val rangeBottom = temp.height + rangePlaceable.height
        // The side column may start just under the baseline of the big digits
        val digitsBaseline = temp[FirstBaseline]
        val sideMinTop = if (digitsBaseline == AlignmentLine.Unspecified) temp.height else digitsBaseline + 4.dp.roundToPx()
        val sideTop = sidePlaceable?.let { maxOf(sideMinTop, rangeBottom - it.height) } ?: 0
        val height = maxOf(rangeBottom, sidePlaceable?.let { sideTop + it.height } ?: 0)
        layout(constraints.maxWidth, height) {
            temp.placeRelative(0, 0)
            rangePlaceable.placeRelative(0, temp.height)
            sidePlaceable?.placeRelative(constraints.maxWidth - sidePlaceable.width, sideTop)
        }
    }
}

/**
 * [temperature] (a [DualUnitText] with [secondary] under the digits) with [chip] at its end side,
 * centred on the big digits of size [digitsSize]. When the line has no space for the chip, the chip goes
 * at the end of the [secondary] line, so it never overflows and does not add a line.
 * The layout keeps the first baseline of [temperature], so the side column of the hero does not move.
 */
@Composable
private fun TemperatureWithChip(
    digitsSize: TextUnit,
    secondary: String,
    secondaryScale: Float,
    chip: @Composable () -> Unit,
    temperature: @Composable () -> Unit,
) {
    // The width of the secondary line, with the same style as in DualUnitText
    val textMeasurer = rememberTextMeasurer()
    val secondaryStyle = TextStyle(fontSize = digitsSize * secondaryScale, fontFamily = LocalDisplayFont.current,
        fontFeatureSettings = LocalBodyFontFeatures.current)
    Layout(contents = listOf(temperature, chip)) { (temps, chips), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val temp = temps.first().measure(loose)
        val gap = 8.dp.roundToPx()
        val chipPlaceable = chips.firstOrNull()?.measure(loose)
        val beside = chipPlaceable == null || temp.width + gap + chipPlaceable.width <= loose.maxWidth
        val baseline = temp[FirstBaseline]
        val lastBaseline = temp[LastBaseline]
        val known = baseline != AlignmentLine.Unspecified && lastBaseline != AlignmentLine.Unspecified
        // The middle of a line of digits: its baseline less half the digit height (about 0.7 em)
        val chipX: Int
        val chipY: Int
        if (chipPlaceable == null || !known) {
            chipX = temp.width + gap
            chipY = if (chipPlaceable == null) 0 else (temp.height - chipPlaceable.height) / 2
        } else if (beside) {
            chipX = temp.width + gap
            chipY = baseline - (digitsSize.toPx() * 0.35f).roundToInt() - chipPlaceable.height / 2
        } else {
            chipX = textMeasurer.measure(secondary, secondaryStyle).size.width + gap
            val middle = lastBaseline - (digitsSize.toPx() * secondaryScale * 0.35f).roundToInt()
            // Not higher than just under the big digits
            chipY = maxOf(middle - chipPlaceable.height / 2, baseline + 4.dp.roundToPx())
        }
        // Moves the content down when the chip goes above the digits
        val shift = (-chipY).coerceAtLeast(0)
        val width = maxOf(temp.width, chipPlaceable?.let { chipX + it.width } ?: 0).coerceAtMost(loose.maxWidth)
        val height = maxOf(temp.height, chipPlaceable?.let { chipY + it.height } ?: 0) + shift
        val lines: Map<AlignmentLine, Int> = if (baseline == AlignmentLine.Unspecified) emptyMap() else mapOf(FirstBaseline to baseline + shift)
        layout(width, height, lines) {
            temp.placeRelative(0, shift)
            chipPlaceable?.placeRelative(chipX, chipY + shift)
        }
    }
}

/**
 * A chip with the largest change of temperature in the next 6 hours: the arrow and the difference in the
 * primary unit, the difference in the other unit, then the hour. Nothing when the change is small.
 */
@Composable
private fun TemperatureTrendChip(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    // Compared with the current clock time, so cached data shows only the hours still to come
    val trend = temperatureTrend(data.temperature, data.hourlyForecast) ?: return
    val up = trend.direction == TemperatureTrend.Direction.UP
    val appLocale = LocalConfiguration.current.locales[0]
    val uses24 = uses24HourClock(LocalContext.current)
    val hourFormat = remember(data.utcOffsetSeconds, appLocale, uses24) {
        clockFormat(hourLabelPattern(uses24, data.utcOffsetSeconds % 3600 == 0), appLocale).apply { timeZone = buildLocationTimeZone(data.utcOffsetSeconds) }
    }
    val scale = LocalScale.current
    val time = localizeDigits(hourFormat.format(Date(trend.time)))
    // Each unit's difference comes from the exact difference, so the two units agree
    val exactC = abs(trend.temperature.celsius - data.temperature.celsius)
    val deltaC = exactC.roundToInt()
    val deltaF = (exactC * 9 / 5).roundToInt()
    val (deltaP, deltaS) = if (metricPrimary) (deltaC to "°C") to (deltaF to "°F") else (deltaF to "°F") to (deltaC to "°C")
    val description = stringResource(
        if (up) R.string.temp_trend_rise else R.string.temp_trend_fall,
        localizeDigits("${deltaP.first} ${deltaP.second} (${deltaS.first} ${deltaS.second})"),
        time,
    )
    val toggleLabel = stringResource(R.string.cd_toggle_units)
    // A tint of the colour, with the text in a lighter shade of it for a contrast of 4.5:1 or more (as in TierPill)
    val accent = if (up) HeatOrange else ChillBlue
    val textColor = lerp(accent, Color.White, 0.5f)
    val displayFont = LocalDisplayFont.current
    val fontFeatures = LocalBodyFontFeatures.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            // As tall as the web chip (3.2rem)
            .heightIn(min = 51.sd(scale))
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.2f))
            .clickable(role = Role.Button, onClickLabel = toggleLabel, onClick = onToggleUnits)
            // One element for screen readers, read as one sentence
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = toggleLabel) { onToggleUnits(); true }
            }
            .padding(horizontal = 8.sd(scale)),
    ) {
        val style = TextStyle(fontFamily = displayFont, fontFeatureSettings = fontFeatures, color = textColor)
        // LTR isolate so RTL locales keep the arrow before the number
        Text(
            text = localizeDigits("\u2066${if (up) "\u2191" else "\u2193"}${deltaP.first}${deltaP.second}\u2069"),
            style = style.copy(fontSize = 14f.s(scale), lineHeight = 17f.s(scale), fontWeight = FontWeight.Bold),
        )
        Text(
            text = localizeDigits("\u2066${deltaS.first}${deltaS.second}\u2069"),
            style = style.copy(fontSize = 11f.s(scale), lineHeight = 13f.s(scale)),
        )
        Text(
            text = time,
            style = style.copy(fontSize = 11f.s(scale), lineHeight = 13f.s(scale)),
        )
    }
}

/**
 * Today's forecast high against the normal high, when they differ by 2 °C or more: "High 4 °C (7 °F) above normal",
 * in a light shade of the heat colour above and of the chill colour below. A tap swaps the units.
 */
@Composable
private fun HighVsNormal(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val normals = data.normals ?: return
    val today = data.dailyForecast.firstOrNull() ?: return
    val normal = normalFor(normals, localDate(today.date, data.utcOffsetSeconds)) ?: return
    val exactC = today.tempMax.celsius - normal.high
    if (!exactC.isFinite() || abs(exactC) < NORMAL_DELTA_MIN_C) return
    val above = exactC > 0
    // Each unit's difference comes from the exact difference, so the two units agree
    val deltaC = abs(exactC).roundToInt()
    val deltaF = (abs(exactC) * 9 / 5).roundToInt()
    // No-break spaces, so the line never breaks inside "4 °C (7 °F)"
    val (deltaP, deltaS) = if (metricPrimary) "$deltaC\u00A0°C" to "$deltaF\u00A0°F" else "$deltaF\u00A0°F" to "$deltaC\u00A0°C"
    val res = if (above) R.string.high_vs_normal_above else R.string.high_vs_normal_below
    val description = stringResource(res, localizeDigits("$deltaP ($deltaS)"))
    // The sentence around the difference, so the difference can have its own style
    val marker = "\uE000"
    val parts = stringResource(res, marker).split(marker)
    val toggleLabel = stringResource(R.string.cd_toggle_units)
    // A light shade of the colour, for a contrast of 4.5:1 or more (as in the trend chip)
    val color = lerp(if (above) HeatOrange else ChillBlue, Color.White, 0.5f)
    val scale = LocalScale.current
    val size = 12f.s(scale)
    val displayFont = LocalDisplayFont.current
    // No intrinsic width: the line wraps to the width the hero gives the range column, and does not widen it
    Layout(content = {
    Text(
        text = buildAnnotatedString {
            append(parts[0])
            // LTR isolate so RTL locales keep "4 °C (7 °F)" in this order
            append('\u2066')
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontFamily = displayFont)) { append(localizeDigits(deltaP)) }
            withStyle(SpanStyle(fontSize = size * 0.8f, fontFamily = displayFont)) { append(localizeDigits("\u00A0($deltaS)")) }
            append('\u2069')
            append(parts.getOrElse(1) { "" })
        },
        fontSize = size,
        lineHeight = 15f.s(scale),
        fontFamily = LocalBodyFont.current,
        color = color,
        style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current),
        modifier = Modifier
            .padding(top = 2.dp)
            .clickable(role = Role.Button, onClickLabel = toggleLabel, onClick = onToggleUnits)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = toggleLabel) { onToggleUnits(); true }
            },
    )
    }, measurePolicy = NoIntrinsicWidthPolicy)
}

/** Measures its one child as it is, but reports no intrinsic width, so a parent sized by intrinsics does not grow for it. */
private object NoIntrinsicWidthPolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeable = measurables.first().measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) =
        measurables.first().minIntrinsicHeight(width)
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) =
        measurables.first().maxIntrinsicHeight(width)
}

/** Half a day at a glance: the first forecast hour and every 4 hours after it, up to 12 hours later. */
@Composable
private fun NextHoursStrip(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val hours = listOf(0, 4, 8, 12).mapNotNull { data.hourlyForecast.getOrNull(it) }
    if (hours.isEmpty()) return
    val appLocale = LocalConfiguration.current.locales[0]
    val uses24 = uses24HourClock(LocalContext.current)
    val hourFormat = remember(data.utcOffsetSeconds, appLocale, uses24) {
        clockFormat(hourLabelPattern(uses24, data.utcOffsetSeconds % 3600 == 0), appLocale).apply { timeZone = buildLocationTimeZone(data.utcOffsetSeconds) }
    }
    val scale = LocalScale.current
    val bodyFont = LocalBodyFont.current
    Row(
        modifier = Modifier
            .padding(top = 16.sd(scale))
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(TileSurface, RoundedCornerShape(16.dp))
            .padding(vertical = 12.sd(scale)),
    ) {
        hours.forEachIndexed { i, hour ->
            if (i > 0) HeroStatDivider()
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = localizeDigits(hourFormat.format(Date(hour.time))),
                    fontSize = 12f.s(scale),
                    fontFamily = bodyFont,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                )
                // The phone's own time too when the place is in another time zone, as in the hourly cards
                if (isRemoteTimezone(data.utcOffsetSeconds)) {
                    DeviceTime(localizeDigits(formatHourInDeviceTime(hour.time, uses24, appLocale)))
                }
                val dayIdx = data.dailySunrise.indexOfLast { it <= hour.time }.coerceAtLeast(0)
                val isNight = !isDaytime(hour.time, data.dailySunrise.getOrElse(dayIdx) { 0L }, data.dailySunset.getOrElse(dayIdx) { 0L })
                WeatherIcon(hour.weatherCode, night = isNight, size = 40.sd(scale))
                // A drop and the chance of rain from 30 %; every hour keeps the space, so the 4 slots stay the same height
                val rainLikely = hour.precipProbability >= 30
                val chanceText = stringResource(R.string.precip_chance, localizeDigits("%d%%".format(Locale.US, hour.precipProbability)))
                Box(modifier = Modifier.clearAndSetSemantics { if (rainLikely) contentDescription = chanceText }) {
                    PrecipChance(hour.precipProbability, show = rainLikely, fontSize = 11f.s(scale), fontFamily = bodyFont,
                        fontFeatures = LocalBodyFontFeatures.current, localizeDigits = localizeDigits)
                }
                val (tP, tS) = hour.temperature.displayDual(metricPrimary)
                // The temperature in a pill of its colour on the temperature scale; a tap on the pill changes the units
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(temperatureColor(hour.temperature.celsius))
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.cd_toggle_units), onClick = onToggleUnits)
                        .padding(horizontal = 10.sd(scale), vertical = 2.sd(scale)),
                ) {
                    DualUnitText(
                        primary = localizeDigits(tP),
                        secondary = localizeDigits(tS),
                        primarySize = 15f.s(scale),
                        // Dark text on the light colours of the scale, both units at full opacity
                        color = Color(0xFF1A1A1A),
                        secondaryAlpha = 1f,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HourlyForecastRow(
    forecasts: List<HourlyForecast>, metricPrimary: Boolean, dailySunrise: List<Long>, dailySunset: List<Long>, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, utcOffsetSeconds: Int = 0,
    // Hourly air quality for its tab; the tab is left out without it
    hourlyAirQuality: List<HourlyAirQuality> = emptyList(),
    aqiStandard: AqiStandard = AqiStandard.US,
    // The selected tab; the caller keeps it, so the share image shows the same tab
    modeState: MutableState<ForecastDisplayMode> = remember { mutableStateOf(ForecastDisplayMode.Temperature) },
) {
    val appLocale = LocalConfiguration.current.locales[0]
    val uses24 = uses24HourClock(LocalContext.current)
    val locationHourFormat = remember(utcOffsetSeconds, appLocale, uses24) {
        clockFormat(hourLabelPattern(uses24, utcOffsetSeconds % 3600 == 0), appLocale).apply { timeZone = buildLocationTimeZone(utcOffsetSeconds) }
    }
    val bodyFont = LocalBodyFont.current
    val fontFeatures = LocalBodyFontFeatures.current
    val scale = LocalScale.current
    var chosenMode by modeState
    // In the share image: the items wrap in rows, no scroll
    val wide = LocalShareCopy.current
    val isRemote = isRemoteTimezone(utcOffsetSeconds)

    val scrollState = rememberScrollState()
    val itemWidth = 80.sd(scale)
    val itemSpacing = 12.sd(scale)
    val density = LocalDensity.current
    val totalScrollWidthPx = with(density) {
        (itemWidth * forecasts.size + itemSpacing * (forecasts.size - 1)).toPx()
    }

    // Each hour's heat index and wind chill; each tab shows only when one hour has it
    val heatByItem = remember(forecasts) { forecasts.map { ThermalIndices.heatIndex(it.temperature, it.humidity) } }
    val chillByItem = remember(forecasts) { forecasts.map { ThermalIndices.windChill(it.temperature, it.windSpeed) } }
    // A tab kept from another place may be missing here: show Temperature, and keep the choice
    val displayMode = when {
        chosenMode == ForecastDisplayMode.HeatIndex && heatByItem.none { it != null } -> ForecastDisplayMode.Temperature
        chosenMode == ForecastDisplayMode.WindChill && chillByItem.none { it != null } -> ForecastDisplayMode.Temperature
        chosenMode == ForecastDisplayMode.AirQuality && hourlyAirQuality.isEmpty() -> ForecastDisplayMode.Temperature
        else -> chosenMode
    }
    // For the charts: the night hours, with the rule of the chart view, and the first hour of each new day at the place
    val nightByItem = remember(forecasts, dailySunrise, dailySunset) { chartDaylight(forecasts.map { it.time }, dailySunrise, dailySunset) }
    val midnights = remember(forecasts, utcOffsetSeconds) { chartMidnights(forecasts.map { it.time }, utcOffsetSeconds) }

    Column(modifier = Modifier.fillMaxWidth()) {
        ForecastTabs(
            tabs = listOfNotNull(
                ForecastDisplayMode.Temperature to stringResource(R.string.tab_conditions),
                if (heatByItem.any { it != null }) ForecastDisplayMode.HeatIndex to stringResource(R.string.detail_heat_index) else null,
                if (chillByItem.any { it != null }) ForecastDisplayMode.WindChill to stringResource(R.string.detail_wind_chill) else null,
                ForecastDisplayMode.Precipitation to stringResource(R.string.detail_precipitation),
                ForecastDisplayMode.Wind to stringResource(R.string.detail_wind),
                ForecastDisplayMode.Pressure to stringResource(R.string.detail_pressure),
                ForecastDisplayMode.Humidity to stringResource(R.string.detail_humidity),
                ForecastDisplayMode.Uv to stringResource(R.string.detail_uv_index),
                if (hourlyAirQuality.isNotEmpty()) ForecastDisplayMode.AirQuality to stringResource(R.string.detail_air_quality) else null,
            ),
            selected = displayMode,
            onSelect = { chosenMode = it },
        )
        val uvLabels = stringArrayResource(R.array.uv_labels)
        // Each hour's air quality, matched by time; null when missing
        val aqByHour = remember(forecasts, hourlyAirQuality) {
            forecasts.map { f -> hourlyAirQuality.firstOrNull { kotlin.math.abs(it.time - f.time) <= 30 * 60 * 1000L } }
        }
        val usAqiLabel = stringResource(R.string.air_quality_us_aqi)
        val euAqiLabel = stringResource(R.string.air_quality_eu_aqi)
        val aqiTierLabels = stringArrayResource(R.array.aqi_tier_labels)
        val european = aqiStandard == AqiStandard.EUROPEAN
        fun aqDual(aq: HourlyAirQuality) =
            if (european) aq.europeanValue to aq.usValue else aq.usValue to aq.europeanValue
        val cards: @Composable () -> Unit = {
            forecasts.forEachIndexed { index, item ->
                Card(
                    modifier = Modifier.width(itemWidth),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (item === forecasts.first()) TileSurface else Color.Transparent),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.sd(scale)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = localizeDigits(locationHourFormat.format(Date(item.time))),
                            fontSize = 12f.s(scale),
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            style = TextStyle(fontFeatureSettings = fontFeatures),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isRemote) {
                            // The phone's time centred under the place's; the phone icon hangs off its side
                            DeviceTime(localizeDigits(formatHourInDeviceTime(item.time, uses24, appLocale)), modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val dayIdx = dailySunrise.indexOfLast { it <= item.time }.coerceAtLeast(0)
                        val sr = dailySunrise.getOrElse(dayIdx) { 0L }
                        val ss = dailySunset.getOrElse(dayIdx) { 0L }
                        WeatherIcon(item.weatherCode, night = !isDaytime(item.time, sr, ss), size = 44.sd(scale))
                        
                        Spacer(modifier = Modifier.height(4.dp))

                        HourlyCardValue(item, displayMode, heatByItem[index], chillByItem[index], aqByHour[index], aqiStandard, metricPrimary, localizeDigits, onToggleUnits)

                        Spacer(modifier = Modifier.height(4.dp))
                        PrecipChance(
                            percent = item.precipProbability,
                            show = displayMode == ForecastDisplayMode.Temperature || displayMode == ForecastDisplayMode.Precipitation,
                            fontSize = 11f.s(scale),
                            fontFamily = bodyFont,
                            fontFeatures = fontFeatures,
                            localizeDigits = localizeDigits,
                        )
                    }
                }
            }
        }
        if (wide) {
            // 6 items a line, so that chat apps do not shrink the image much
            val perLine = shareItemsPerLine(forecasts.size, 6)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                maxItemsInEachRow = perLine,
                // 1 dp more: the rounded card widths can add up to more than the rounded total
                modifier = Modifier.width(itemWidth * perLine + itemSpacing * (perLine - 1) + 1.dp).padding(vertical = 8.dp),
            ) { cards() }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                modifier = Modifier.horizontalScroll(scrollState).padding(vertical = 8.dp),
            ) { cards() }
        }

        ChartScrub(forecasts.size, itemWidth, itemSpacing, totalScrollWidthPx, scrollState,
            label = { localizeDigits(locationHourFormat.format(Date(forecasts[it].time))) }) { selected ->
        if (displayMode == ForecastDisplayMode.Temperature) {
            TemperatureChart(
                forecasts = forecasts,
                localizeDigits = localizeDigits,
                metricPrimary = metricPrimary,
                itemWidth = itemWidth,
                spacing = itemSpacing,
                scrollOffset = scrollState.value.toFloat(),
                totalScrollWidth = totalScrollWidthPx,
                // 8 dp more than the other charts, for the dew point line on the same scale
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.sd(scale))
                    .padding(bottom = 8.dp),
                utcOffsetSeconds = utcOffsetSeconds,
                night = nightByItem,
                selected = selected,
            )
        } else {
            // The same kind of chart under the cards for every other tab
            fun dual(pair: Pair<String, String>?) = pair?.let { localizeDigits("${it.first} · ${it.second}") }
            fun <T> extremes(values: List<Double?>, item: (Int) -> T) =
                values.withIndex().filter { it.value != null }.let { v -> v.maxByOrNull { it.value!! }?.index?.let(item) to v.minByOrNull { it.value!! }?.index?.let(item) }
            val chartModifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            run {
                when (displayMode) {
                    ForecastDisplayMode.Wind -> {
                        val values = forecasts.map { if (metricPrimary) it.windSpeed.metersPerSecond else it.windSpeed.mph }
                        val (hi, lo) = extremes(values) { forecasts[it].windSpeed.displayDual(metricPrimary) }
                        // The gusts as a dashed line on the same scale, when the source gives them
                        val gusts = forecasts.map { f -> f.windGust?.let { if (metricPrimary) it.metersPerSecond else it.mph } }.takeIf { g -> g.any { it != null } }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), fromZero = true, color = ChartStyle.wind, highLabel = dual(hi), lowLabel = dual(lo),
                            secondValues = gusts, secondColor = ChartStyle.gust, secondScale = SecondScale.SHARED,
                            secondWidth = ChartStyle.thinLineWidth, secondDashed = true, secondKey = stringResource(R.string.detail_wind_gust),
                            minSpan = if (metricPrimary) 5.0 else 10.0, night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.Precipitation -> {
                        val values = forecasts.map { it.precipitation.mm }
                        val (hi, _) = extremes(values) { forecasts[it].precipitation.displayDual(metricPrimary) }
                        // The chance of rain as a thin line on 0-100 % over the bars
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), style = OverviewStyle.BARS, color = ChartStyle.precipitation, highLabel = dual(hi), emptyLabel = stringResource(R.string.no_precip),
                            secondValues = forecasts.map { it.precipProbability.toDouble() }, secondColor = ChartStyle.chance, secondScale = SecondScale.PERCENT,
                            secondWidth = ChartStyle.chanceWidth, secondKey = stringResource(R.string.precip_chance, "%"),
                            minSpan = 1.0, night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.Pressure -> {
                        val values = forecasts.map { if (metricPrimary) it.pressure.hPa else it.pressure.inHg }
                        val (hi, lo) = extremes(values) { forecasts[it].pressure.displayDual(metricPrimary) }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), color = ChartStyle.pressure, highLabel = dual(hi), lowLabel = dual(lo),
                            minSpan = if (metricPrimary) 4.0 else 0.12, night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.Humidity -> {
                        val values = forecasts.map { it.humidity?.toDouble() }
                        val (hi, lo) = extremes(values) { localizeDigits("${forecasts[it].humidity}%") }
                        val dews = forecasts.map { f -> f.dewPoint?.takeIf { it.celsius.isFinite() }?.let { if (metricPrimary) it.celsius else it.fahrenheit } }
                        val (dewHi, dewLo) = extremes(dews) { forecasts[it].dewPoint?.displayDual(metricPrimary) }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), color = ChartStyle.humidity, highLabel = hi, lowLabel = lo,
                            legend = listOf(ChartStyle.humidity to stringResource(R.string.detail_humidity), DewAmber to stringResource(R.string.detail_dewpoint)),
                            secondValues = dews, secondColor = DewAmber, secondHighLabel = dual(dewHi), secondLowLabel = dual(dewLo),
                            minSpan = 10.0, night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.Uv -> {
                        val values = forecasts.map { it.uvIndex }
                        val (hi, lo) = extremes(values) { localizeDigits("UV %.1f".format(Locale.US, forecasts[it].uvIndex)) }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), fromZero = true,
                            pointColors = values.map { uv -> uv?.let { colorsFor(it).background } ?: Color.Transparent },
                            highLabel = hi, lowLabel = lo,
                            legend = listOf(1.0, 4.0, 7.0, 9.0, 11.0).mapIndexed { k, sample -> colorsFor(sample).background to uvLabels[k] },
                            night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.AirQuality -> {
                        val values = aqByHour.map { aq -> aq?.let { aqDual(it).first.toDouble() } }
                        val (hi, lo) = extremes(values) { i ->
                            aqByHour[i]?.let { aq -> aqDual(aq).let { (p, s) -> "$p ${if (european) euAqiLabel else usAqiLabel} · $s ${if (european) usAqiLabel else euAqiLabel}" } }
                        }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), fromZero = true,
                            pointColors = aqByHour.map { aq -> aq?.let { colorsFor(it.tier(aqiStandard)).background } ?: Color.Transparent },
                            highLabel = hi?.let(localizeDigits), lowLabel = lo?.let(localizeDigits),
                            legend = AqiTier.entries.map { colorsFor(it).background to aqiTierLabels[it.ordinal] },
                            night = nightByItem, midnights = midnights, selected = selected)
                    }
                    ForecastDisplayMode.HeatIndex, ForecastDisplayMode.WindChill -> {
                        val felt = if (displayMode == ForecastDisplayMode.HeatIndex) heatByItem else chillByItem
                        val values = felt.map { t -> t?.let { if (metricPrimary) it.celsius else it.fahrenheit } }
                        val (hi, lo) = extremes(values) { felt[it]?.displayDual(metricPrimary) }
                        OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                            height = 48.sd(scale), color = if (displayMode == ForecastDisplayMode.HeatIndex) HeatOrange else ChillBlue,
                            highLabel = dual(hi), lowLabel = dual(lo), freezingAt = if (metricPrimary) 0.0 else 32.0,
                            minSpan = if (metricPrimary) 5.0 else 9.0, night = nightByItem, midnights = midnights, selected = selected)
                    }
                    else -> {}
                }
            }
        }
        }
    }
}

@Composable
internal fun DailyForecastList(
    forecasts: List<DailyForecast>, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, utcOffsetSeconds: Int,
    // Hourly air quality, summed up per day for its tab; the tab is left out without it
    hourlyAirQuality: List<HourlyAirQuality> = emptyList(),
    aqiStandard: AqiStandard = AqiStandard.US,
    modeState: MutableState<ForecastDisplayMode> = remember { mutableStateOf(ForecastDisplayMode.Temperature) },
    // The place's normal temperatures, for the normal lines on the temperature chart
    normals: DailyNormals? = null,
) {
    val appLocale = LocalConfiguration.current.locales[0]
    // Day names in the place's time zone: item.date is local midnight at the place, so the device time zone
    // can show the wrong day (for example, for an advanced-mode location far from the device).
    val locationTimeZone = remember(utcOffsetSeconds) { buildLocationTimeZone(utcOffsetSeconds) }
    val dayFormat = remember(appLocale, locationTimeZone) { appDateFormat("EEE", appLocale).apply { timeZone = locationTimeZone } }
    val dayMonthFormat = remember(appLocale, locationTimeZone) { SimpleDateFormat("d MMM", appLocale).apply { timeZone = locationTimeZone } }
    val bodyFont = LocalBodyFont.current
    val fontFeatures = LocalBodyFontFeatures.current
    val scale = LocalScale.current
    var chosenMode by modeState
    // In the share image: the items wrap in rows, no scroll
    val wide = LocalShareCopy.current

    val scrollState = rememberScrollState()
    val itemWidth = 96.sd(scale)
    val itemSpacing = 12.sd(scale)
    val density = LocalDensity.current
    val totalScrollWidthPx = with(density) {
        (itemWidth * forecasts.size + itemSpacing * (forecasts.size - 1)).toPx()
    }

    val normalByDay = remember(forecasts, normals, utcOffsetSeconds) {
        normals?.let { n -> forecasts.map { normalFor(n, localDate(it.date, utcOffsetSeconds)) } }.orEmpty()
    }
    val aqByDay = remember(forecasts, hourlyAirQuality, aqiStandard) {
        dailyAirQuality(forecasts.map { it.date }, hourlyAirQuality, aqiStandard)
    }
    val usAqiLabel = stringResource(R.string.air_quality_us_aqi)
    val euAqiLabel = stringResource(R.string.air_quality_eu_aqi)
    val aqiTierLabels = stringArrayResource(R.array.aqi_tier_labels)
    val european = aqiStandard == AqiStandard.EUROPEAN
    val uvLabels = stringArrayResource(R.array.uv_labels)

    // Each day's low-to-high bar is placed on one scale shared by the whole week
    val weekLow = forecasts.map { it.tempMin.celsius }.filter { it.isFinite() }.minOrNull() ?: 0.0
    val weekHigh = forecasts.map { it.tempMax.celsius }.filter { it.isFinite() }.maxOrNull() ?: 0.0
    fun barFraction(celsius: Double): Float =
        if (weekHigh > weekLow && celsius.isFinite()) ((celsius - weekLow) / (weekHigh - weekLow)).toFloat() else 0.5f

    // Each day's heat index and wind chill; each tab shows only when one day has it
    val heatByItem = remember(forecasts) { forecasts.map { ThermalIndices.heatIndex(it) } }
    val chillByItem = remember(forecasts) { forecasts.map { ThermalIndices.windChill(it) } }
    // A tab kept from another place may be missing here: show Temperature, and keep the choice
    val displayMode = when {
        chosenMode == ForecastDisplayMode.HeatIndex && heatByItem.none { it != null } -> ForecastDisplayMode.Temperature
        chosenMode == ForecastDisplayMode.WindChill && chillByItem.none { it != null } -> ForecastDisplayMode.Temperature
        chosenMode == ForecastDisplayMode.AirQuality && hourlyAirQuality.isEmpty() -> ForecastDisplayMode.Temperature
        else -> chosenMode
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        ForecastTabs(
            tabs = listOfNotNull(
                ForecastDisplayMode.Temperature to stringResource(R.string.tab_conditions),
                if (heatByItem.any { it != null }) ForecastDisplayMode.HeatIndex to stringResource(R.string.detail_heat_index) else null,
                if (chillByItem.any { it != null }) ForecastDisplayMode.WindChill to stringResource(R.string.detail_wind_chill) else null,
                ForecastDisplayMode.Precipitation to stringResource(R.string.detail_precipitation),
                ForecastDisplayMode.Wind to stringResource(R.string.detail_wind),
                ForecastDisplayMode.Pressure to stringResource(R.string.detail_pressure),
                ForecastDisplayMode.Humidity to stringResource(R.string.detail_humidity),
                ForecastDisplayMode.Uv to stringResource(R.string.detail_uv_index),
                if (hourlyAirQuality.isNotEmpty()) ForecastDisplayMode.AirQuality to stringResource(R.string.detail_air_quality) else null,
            ),
            selected = displayMode,
            onSelect = { chosenMode = it },
        )
        val cards: @Composable () -> Unit = {
        forecasts.forEach { item ->
            // Keyed by date, so Compose keeps each card when the list changes
            androidx.compose.runtime.key(item.date) {
                Card(
                    modifier = Modifier.width(itemWidth),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (item === forecasts.first()) TileSurface else Color.Transparent),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.sd(scale)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = dayFormat.format(Date(item.date)),
                            fontSize = 12f.s(scale),
                            fontWeight = FontWeight.Medium,
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = localizeDigits(dayMonthFormat.format(Date(item.date))),
                            fontSize = 9f.s(scale),
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        WeatherIcon(item.weatherCode, size = 44.sd(scale))
                        Spacer(modifier = Modifier.height(4.dp))
                        val i = forecasts.indexOf(item)
                        DailyCardValue(item, displayMode, heatByItem[i], chillByItem[i], aqByDay.getOrNull(i), aqiStandard,
                            barFraction(item.tempMin.celsius), barFraction(item.tempMax.celsius), metricPrimary, localizeDigits, onToggleUnits)
                        Spacer(modifier = Modifier.height(4.dp))
                        PrecipChance(
                            percent = item.precipProbability,
                            show = displayMode == ForecastDisplayMode.Temperature || displayMode == ForecastDisplayMode.Precipitation,
                            fontSize = 11f.s(scale),
                            fontFamily = bodyFont,
                            fontFeatures = fontFeatures,
                            localizeDigits = localizeDigits,
                        )
                        if (displayMode == ForecastDisplayMode.Temperature) {
                            // Kept even when empty so the cards stay the same height
                            Box(modifier = Modifier.height(28.sd(scale)), contentAlignment = Alignment.Center) {
                                item.nightWeatherCode?.let { WeatherIcon(it, night = true, size = 36.sd(scale)) }
                            }
                        }
                    }
                }
            }
        }
        }
        if (wide) {
            // 5 items a line, so that chat apps do not shrink the image much
            val perLine = shareItemsPerLine(forecasts.size, 5)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                maxItemsInEachRow = perLine,
                // 1 dp more: the rounded card widths can add up to more than the rounded total
                modifier = Modifier.width(itemWidth * perLine + itemSpacing * (perLine - 1) + 1.dp).padding(vertical = 8.dp),
            ) { cards() }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                modifier = Modifier.horizontalScroll(scrollState).padding(vertical = 8.dp),
            ) { cards() }
        }

        ChartScrub(forecasts.size, itemWidth, itemSpacing, totalScrollWidthPx, scrollState,
            label = { localizeDigits("${dayFormat.format(Date(forecasts[it].date))} ${dayMonthFormat.format(Date(forecasts[it].date))}") }) { selected ->
        if (displayMode == ForecastDisplayMode.Temperature) {
            DailyTemperatureChart(
                forecasts = forecasts,
                localizeDigits = localizeDigits,
                metricPrimary = metricPrimary,
                itemWidth = itemWidth,
                spacing = itemSpacing,
                scrollOffset = scrollState.value.toFloat(),
                totalScrollWidth = totalScrollWidthPx,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.sd(scale))
                    .padding(bottom = 8.dp),
                normals = normalByDay,
                selected = selected,
            )
        } else {
            // The same kind of chart under the cards for every other tab
            fun dual(pair: Pair<String, String>?) = pair?.let { localizeDigits("${it.first} · ${it.second}") }
            fun <T> extremes(values: List<Double?>, item: (Int) -> T) =
                values.withIndex().filter { it.value != null }.let { v -> v.maxByOrNull { it.value!! }?.index?.let(item) to v.minByOrNull { it.value!! }?.index?.let(item) }
            val chartModifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            when (displayMode) {
                ForecastDisplayMode.Wind -> {
                    val values = forecasts.map { if (metricPrimary) it.windSpeed.metersPerSecond else it.windSpeed.mph }
                    val (hi, lo) = extremes(values) { forecasts[it].windSpeed.displayDual(metricPrimary) }
                    // No gust line: the daily forecast has no gusts
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), fromZero = true, color = ChartStyle.wind, highLabel = dual(hi), lowLabel = dual(lo),
                        minSpan = if (metricPrimary) 5.0 else 10.0, selected = selected)
                }
                ForecastDisplayMode.Pressure -> {
                    // The day's mean, a reading whose trend from day to day matters, so a line
                    val values = forecasts.map { f -> f.pressure?.takeIf { it.hPa.isFinite() }?.let { if (metricPrimary) it.hPa else it.inHg } }
                    val (hi, lo) = extremes(values) { forecasts[it].pressure?.displayDual(metricPrimary) }
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), color = ChartStyle.pressure, highLabel = dual(hi), lowLabel = dual(lo),
                        minSpan = if (metricPrimary) 4.0 else 0.12, selected = selected)
                }
                ForecastDisplayMode.Precipitation -> {
                    val values = forecasts.map { it.precipitation.mm }
                    val (hi, _) = extremes(values) { forecasts[it].precipitation.displayDual(metricPrimary) }
                    // The chance of rain as a thin line on 0-100 % over the bars
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), style = OverviewStyle.BARS, color = ChartStyle.precipitation, highLabel = dual(hi), emptyLabel = stringResource(R.string.no_precip),
                        secondValues = forecasts.map { it.precipProbability.toDouble() }, secondColor = ChartStyle.chance, secondScale = SecondScale.PERCENT,
                        secondWidth = ChartStyle.chanceWidth, secondKey = stringResource(R.string.precip_chance, "%"),
                        minSpan = 1.0, selected = selected)
                }
                ForecastDisplayMode.AirQuality -> {
                    val values = aqByDay.map { it?.first?.toDouble() }
                    val (hi, lo) = extremes(values) { i ->
                        aqByDay[i]?.let { (p, s) -> localizeDigits("$p ${if (european) euAqiLabel else usAqiLabel} · $s ${if (european) usAqiLabel else euAqiLabel}") }
                    }
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), fromZero = true,
                        pointColors = aqByDay.map { aq -> aq?.let { colorsFor(AirQualityIndex.tierFor(it.first, aqiStandard)).background } ?: Color.Transparent },
                        highLabel = hi, lowLabel = lo,
                        legend = AqiTier.entries.map { colorsFor(it).background to aqiTierLabels[it.ordinal] }, selected = selected)
                }
                ForecastDisplayMode.Humidity -> {
                    val values = forecasts.map { it.humidity?.toDouble() }
                    val (hi, lo) = extremes(values) { localizeDigits("${forecasts[it].humidity}%") }
                    val dews = forecasts.map { f -> f.dewPoint?.takeIf { it.celsius.isFinite() }?.let { if (metricPrimary) it.celsius else it.fahrenheit } }
                    val (dewHi, dewLo) = extremes(dews) { forecasts[it].dewPoint?.displayDual(metricPrimary) }
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), color = ChartStyle.humidity, highLabel = hi, lowLabel = lo,
                        legend = listOf(ChartStyle.humidity to stringResource(R.string.detail_humidity), DewAmber to stringResource(R.string.detail_dewpoint)),
                        secondValues = dews, secondColor = DewAmber, secondHighLabel = dual(dewHi), secondLowLabel = dual(dewLo),
                        minSpan = 10.0, selected = selected)
                }
                ForecastDisplayMode.Uv -> {
                    val values = forecasts.map { it.uvIndexMax }
                    val (hi, lo) = extremes(values) { localizeDigits("UV %.1f".format(Locale.US, forecasts[it].uvIndexMax)) }
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), fromZero = true,
                        pointColors = values.map { colorsFor(it).background },
                        highLabel = hi, lowLabel = lo,
                        legend = listOf(1.0, 4.0, 7.0, 9.0, 11.0).mapIndexed { k, sample -> colorsFor(sample).background to uvLabels[k] }, selected = selected)
                }
                ForecastDisplayMode.HeatIndex, ForecastDisplayMode.WindChill -> {
                    val felt = if (displayMode == ForecastDisplayMode.HeatIndex) heatByItem else chillByItem
                    val values = felt.map { t -> t?.let { if (metricPrimary) it.celsius else it.fahrenheit } }
                    val (hi, lo) = extremes(values) { felt[it]?.displayDual(metricPrimary) }
                    OverviewChart(values, itemWidth, itemSpacing, scrollState.value.toFloat(), totalScrollWidthPx, chartModifier,
                        height = 48.sd(scale), color = if (displayMode == ForecastDisplayMode.HeatIndex) HeatOrange else ChillBlue,
                        highLabel = dual(hi), lowLabel = dual(lo), freezingAt = if (metricPrimary) 0.0 else 32.0,
                        minSpan = if (metricPrimary) 5.0 else 9.0, selected = selected)
                }
                else -> {}
            }
        }
        }
    }
}

/**
 * What changed in the next days' forecast since yesterday: a title and up to 4 lines, each with a small marker in
 * the warm accent (warmer, more rain, stronger wind) or the cool accent. Nothing when there is no change.
 */
@Composable
private fun ForecastChangesBlock(changes: List<ForecastChange>, metricPrimary: Boolean, localizeDigits: (String) -> String) {
    if (changes.isEmpty()) return
    val appLocale = LocalConfiguration.current.locales[0]
    // The ISO dates are read and written in UTC, so the day does not move. The full day name, with a capital: it starts the line
    val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val dayFormat = remember(appLocale) { appDateFormat("EEEE", appLocale).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    val scale = LocalScale.current
    val bodyFont = LocalBodyFont.current
    fun dual(pair: Pair<String, String>) = localizeDigits("${pair.first} (${pair.second})")
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.forecast_changes_title),
            fontSize = 14f.s(scale),
            fontWeight = FontWeight.SemiBold,
            fontFamily = bodyFont,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 2.dp).semantics { heading() },
        )
        changes.forEach { change ->
            val day = try { isoFormat.parse(change.date)?.let { dayFormat.format(it).replaceFirstChar { c -> c.titlecase(appLocale) } } } catch (_: Exception) { null } ?: change.date
            val text = when (change.kind) {
                ForecastChange.Kind.HIGH_WARMER, ForecastChange.Kind.HIGH_COOLER -> {
                    // Each unit's difference comes from the exact difference, so the two units agree
                    val deltaC = abs(change.value).roundToInt()
                    val deltaF = (abs(change.value) * 9 / 5).roundToInt()
                    val delta = dual(if (metricPrimary) "$deltaC °C" to "$deltaF °F" else "$deltaF °F" to "$deltaC °C")
                    stringResource(if (change.kind == ForecastChange.Kind.HIGH_WARMER) R.string.change_high_warmer else R.string.change_high_cooler, day, delta)
                }
                ForecastChange.Kind.RAIN_NOW -> stringResource(R.string.change_rain_now, day, dual(Precipitation.fromMm(change.value).displayDual(metricPrimary)))
                ForecastChange.Kind.DRY_NOW -> stringResource(R.string.change_dry_now, day)
                ForecastChange.Kind.RAIN_MORE -> stringResource(R.string.change_rain_more, day, dual(Precipitation.fromMm(change.value).displayDual(metricPrimary)))
                ForecastChange.Kind.RAIN_LESS -> stringResource(R.string.change_rain_less, day, dual(Precipitation.fromMm(change.value).displayDual(metricPrimary)))
                ForecastChange.Kind.WIND_STRONGER, ForecastChange.Kind.WIND_WEAKER -> stringResource(
                    if (change.kind == ForecastChange.Kind.WIND_STRONGER) R.string.change_wind_stronger else R.string.change_wind_weaker,
                    day, dual(WindSpeed.fromMetersPerSecond(change.value / 3.6).displayDual(metricPrimary)),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUpChange(change)) "\u25B2" else "\u25BC",
                    fontSize = 9f.s(scale),
                    color = if (isUpChange(change)) HeatOrange else ChillBlue,
                    modifier = Modifier.padding(end = 6.dp).clearAndSetSemantics {},
                )
                Text(
                    text = text,
                    fontSize = 13f.s(scale),
                    fontFamily = bodyFont,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current),
                )
            }
        }
    }
}

/** A forecast card's heat index or wind chill in both units; "--" for an item where it does not apply. */
/** A value in both units on a forecast card, the primary one [size] big; a tap swaps the units. */
@Composable
private fun CardDualValue(
    dual: Pair<String, String>, size: TextUnit, localizeDigits: (String) -> String, onToggleUnits: () -> Unit,
    color: Color = Color.Unspecified,
) {
    DualUnitText(
        primary = localizeDigits(dual.first),
        secondary = localizeDigits(dual.second),
        primarySize = size,
        color = color,
        horizontalAlignment = Alignment.CenterHorizontally,
        onClick = onToggleUnits,
    )
}

/** A faint "--" for a value a forecast card does not have. */
@Composable
private fun MissingCardValue() {
    Text(text = "--", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
}

/** A UV index on a forecast card, with its level under it. */
@Composable
private fun UvCardValue(uv: Double, localizeDigits: (String) -> String) {
    Text(
        text = localizeDigits("%.1f".format(Locale.US, uv)),
        fontSize = 15f.s(LocalScale.current),
        fontWeight = FontWeight.Bold,
        fontFamily = LocalDisplayFont.current,
        color = MaterialTheme.colorScheme.onSurface,
    )
    LevelBar(colorsFor(uv).background, stringArrayResource(R.array.uv_labels)[uvTierIndex(uv)])
}

/** An air quality value on a forecast card in both standards ([dual]: primary first), with its level under it. */
@Composable
private fun AirQualityCardValue(dual: Pair<Int, Int>, aqiStandard: AqiStandard, size: TextUnit, localizeDigits: (String) -> String) {
    val usAqiLabel = stringResource(R.string.air_quality_us_aqi)
    val euAqiLabel = stringResource(R.string.air_quality_eu_aqi)
    val european = aqiStandard == AqiStandard.EUROPEAN
    DualUnitText(
        primary = localizeDigits(dual.first.toString()),
        secondary = localizeDigits(dual.second.toString()),
        primarySize = size,
        horizontalAlignment = Alignment.CenterHorizontally,
        primaryUnit = if (european) euAqiLabel else usAqiLabel,
        secondaryUnit = if (european) usAqiLabel else euAqiLabel,
    )
    val tier = AirQualityIndex.tierFor(dual.first, aqiStandard)
    LevelBar(colorsFor(tier).background, stringArrayResource(R.array.aqi_tier_labels)[tier.ordinal])
}

/** The value under an hourly card's icon for the tab [mode]. The web has the same in HourlyForecast.svelte. */
@Composable
private fun HourlyCardValue(
    item: HourlyForecast, mode: ForecastDisplayMode, heat: Temperature?, chill: Temperature?, aq: HourlyAirQuality?,
    aqiStandard: AqiStandard, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit,
) {
    val size = 14f.s(LocalScale.current)
    when (mode) {
        ForecastDisplayMode.Temperature ->
            CardDualValue(item.temperature.displayDual(metricPrimary), size, localizeDigits, onToggleUnits, temperatureColor(item.temperature.celsius))
        ForecastDisplayMode.Wind -> {
CardDualValue(item.windSpeed.displayDual(metricPrimary), size, localizeDigits, onToggleUnits)
            WindDirectionLabel(item.windDirection, visible = showWindArrow(item.windSpeed))
        }
        ForecastDisplayMode.Precipitation -> CardDualValue(item.precipitation.displayDual(metricPrimary), size, localizeDigits, onToggleUnits)
        ForecastDisplayMode.Pressure -> CardDualValue(item.pressure.displayDual(metricPrimary), size, localizeDigits, onToggleUnits)
        ForecastDisplayMode.Humidity -> HumidityDewPoint(item.humidity, item.dewPoint, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.HeatIndex -> FeltValue(heat, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.WindChill -> FeltValue(chill, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.Uv -> item.uvIndex?.let { UvCardValue(it, localizeDigits) } ?: MissingCardValue()
        ForecastDisplayMode.AirQuality -> aq?.let {
            val dual = if (aqiStandard == AqiStandard.EUROPEAN) it.europeanValue to it.usValue else it.usValue to it.europeanValue
            AirQualityCardValue(dual, aqiStandard, size, localizeDigits)
        } ?: MissingCardValue()
    }
}

/**
 * The value under a daily card's icon for the tab [mode]; [low] and [high] place the day's range bar on the
 * week's scale. The web has the same in DailyForecast.svelte.
 */
@Composable
private fun DailyCardValue(
    item: DailyForecast, mode: ForecastDisplayMode, heat: Temperature?, chill: Temperature?, aq: Pair<Int, Int>?,
    aqiStandard: AqiStandard, low: Float, high: Float, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit,
) {
    val scale = LocalScale.current
    val size = 13f.s(scale)
    when (mode) {
        ForecastDisplayMode.Temperature -> {
            CardDualValue(item.tempMax.displayDual(metricPrimary), size, localizeDigits, onToggleUnits, temperatureColor(item.tempMax.celsius))
            TemperatureRangeBar(low = low, high = high, modifier = Modifier.padding(vertical = 4.dp).width(6.dp).height(56.sd(scale)))
            CardDualValue(item.tempMin.displayDual(metricPrimary), size, localizeDigits, onToggleUnits, temperatureColor(item.tempMin.celsius))
        }
        ForecastDisplayMode.Wind -> {
            CardDualValue(item.windSpeed.displayDual(metricPrimary), size, localizeDigits, onToggleUnits)
            WindDirectionLabel(item.windDirection, visible = showWindArrow(item.windSpeed))
        }
        ForecastDisplayMode.Precipitation -> CardDualValue(item.precipitation.displayDual(metricPrimary), size, localizeDigits, onToggleUnits)
        ForecastDisplayMode.Pressure -> item.pressure?.takeIf { it.hPa.isFinite() }
            ?.let { CardDualValue(it.displayDual(metricPrimary), size, localizeDigits, onToggleUnits) } ?: MissingCardValue()
        ForecastDisplayMode.Humidity -> HumidityDewPoint(item.humidity, item.dewPoint, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.HeatIndex -> FeltValue(heat, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.WindChill -> FeltValue(chill, metricPrimary, localizeDigits, onToggleUnits)
        ForecastDisplayMode.Uv -> UvCardValue(item.uvIndexMax, localizeDigits)
        ForecastDisplayMode.AirQuality -> aq?.let { AirQualityCardValue(it, aqiStandard, size, localizeDigits) } ?: MissingCardValue()
    }
}

@Composable
private fun FeltValue(t: Temperature?, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    if (t == null) {
        Text(text = "--", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        return
    }
    val (p, s) = t.displayDual(metricPrimary)
    DualUnitText(
        primary = localizeDigits(p),
        secondary = localizeDigits(s),
        primarySize = 14f.s(LocalScale.current),
        horizontalAlignment = Alignment.CenterHorizontally,
        onClick = onToggleUnits,
    )
}

/** A forecast card's humidity, with the dew point in both units under it. */
@Composable
private fun HumidityDewPoint(humidity: Int?, dewPoint: Temperature?, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val scale = LocalScale.current
    Text(
        text = humidity?.let { localizeDigits("$it%") } ?: "--",
        fontSize = 15f.s(scale),
        fontWeight = FontWeight.Bold,
        fontFamily = LocalDisplayFont.current,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (humidity != null) 1f else 0.5f),
    )
    if (dewPoint != null && dewPoint.celsius.isFinite()) {
        Text(
            text = stringResource(R.string.detail_dewpoint),
            fontSize = 9f.s(scale),
            // Tight lines when a long name (e.g. Malagasy) takes two
            lineHeight = 10f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = 2.dp),
        )
        val (dewP, dewS) = dewPoint.displayDual(metricPrimary)
        DualUnitText(
            primary = localizeDigits(dewP),
            secondary = localizeDigits(dewS),
            primarySize = 12f.s(scale),
            horizontalAlignment = Alignment.CenterHorizontally,
            onClick = onToggleUnits,
        )
    }
}

/** Index into uv_labels: Low, Moderate, High, Very High, Extreme. */
private fun uvTierIndex(uv: Double) = when {
    uv < 3 -> 0
    uv < 6 -> 1
    uv < 8 -> 2
    uv < 11 -> 3
    else -> 4
}

/**
 * A small compass pointing to where the wind (or the sea) comes from, with the direction's short name.
 * When not [visible], the compass is hidden but keeps its space, so the cards stay the same height.
 */
@Composable
private fun WindDirectionLabel(degrees: Int, visible: Boolean = true) {
    val directions = stringArrayResource(R.array.cardinal_directions)
    val scale = LocalScale.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        WindCompass(degrees, size = 18.dp, modifier = if (visible) Modifier else Modifier.alpha(0f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = directions[((degrees % 360 + 360) / 22.5 + 0.5).toInt() % 16],
            fontSize = 11f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
    }
}

/** The phone's own time, small and faint, centred, with a phone icon just to its left outside the centring. */
@Composable
private fun DeviceTime(time: String, modifier: Modifier = Modifier) {
    val scale = LocalScale.current
    val faint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    Box(modifier = modifier) {
        Text(
            text = time,
            fontSize = 9f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current),
        )
        Icon(
            painter = painterResource(R.drawable.ic_device_phone),
            contentDescription = null,
            tint = faint,
            modifier = Modifier
                .align(Alignment.CenterStart)
                // Drawn just before the time, outside it, so the time stays centred; offset mirrors in RTL
                .offset(x = -(10.dp + 4.dp))
                .size(10.dp),
        )
    }
}

internal enum class DetailsPart { NOW, SKY, SEA }

/** NOW: temperature, rain, wind, pressure, humidity; SKY: sun, air quality, UV, visibility; SEA: waves, swell, sea temperature, tide. */
@Composable
internal fun DetailsContent(data: WeatherData, metricPrimary: Boolean, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, part: DetailsPart) {
    Column(verticalArrangement = Arrangement.spacedBy(10.sd(LocalScale.current))) {
        when (part) {
            DetailsPart.NOW -> NowTiles(data, metricPrimary, localizeDigits, onToggleUnits)
            DetailsPart.SKY -> SkyTiles(data, metricPrimary, timeFormat, localizeDigits, onToggleUnits)
            DetailsPart.SEA -> data.sea?.let { SeaTiles(it, metricPrimary, timeFormat, localizeDigits, onToggleUnits) }
        }
    }
}

/** Waves / swell, sea temperature / tide (each tile only with its data), then a short note on the estimate. */
@Composable
private fun SeaTiles(sea: SeaConditions, metricPrimary: Boolean, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val tile = Modifier.fillMaxHeight()
    val tides = nextTides(sea.tideTimes, sea.tideLevels, System.currentTimeMillis())
    val tiles = mutableListOf<@Composable (Modifier) -> Unit>()
    sea.waveHeight?.let { h ->
        tiles += { m -> WaveTile(stringResource(R.string.sea_waves), h, sea.wavePeriod, sea.waveDirection, metricPrimary, localizeDigits, onToggleUnits, m) }
    }
    sea.swellHeight?.let { h ->
        tiles += { m -> WaveTile(stringResource(R.string.sea_swell), h, sea.swellPeriod, sea.swellDirection, metricPrimary, localizeDigits, onToggleUnits, m) }
    }
    sea.seaTemperature?.let { t ->
        val (tP, tS) = t.displayDual(metricPrimary)
        tiles += { m -> DetailCard(localizeDigits(tP), m, title = stringResource(R.string.sea_temperature), secondaryValue = localizeDigits(tS), onToggleUnits = onToggleUnits) }
    }
    if (sea.seaLevel != null || tides.high != null || tides.low != null) {
        tiles += { m -> TideTile(sea.seaLevel, tides, metricPrimary, timeFormat, localizeDigits, onToggleUnits, m) }
    }
    tiles.chunked(2).forEach { row ->
        TileRow { row.forEach { it(tile.weight(1f)) } }
    }
    Text(
        text = stringResource(R.string.sea_note),
        fontSize = 11f.s(LocalScale.current),
        fontFamily = LocalBodyFont.current,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/** A length in metres in both units ("1.2 m", "3.9 ft"), primary first. */
private fun seaHeightDual(meters: Double, metricPrimary: Boolean): Pair<String, String> {
    val m = "%.1f m".format(Locale.US, meters)
    val ft = "%.1f ft".format(Locale.US, metersToFeet(meters))
    return if (metricPrimary) m to ft else ft to m
}

/** Waves or swell: the height in both units, the period, and where they come from (as for the wind). */
@Composable
private fun WaveTile(title: String, height: Double, period: Double?, direction: Int?, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val (hP, hS) = seaHeightDual(height, metricPrimary)
    DetailCard(localizeDigits(hP), modifier, title = title, secondaryValue = localizeDigits(hS), onToggleUnits = onToggleUnits,
        subtitleContent = if (period == null && direction == null) null else { {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                period?.let {
                    Text(
                        text = stringResource(R.string.sea_period, localizeDigits("%d".format(Locale.US, it.roundToInt()))),
                        fontSize = 12f.s(LocalScale.current),
                        fontFamily = LocalBodyFont.current,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
                direction?.let { WindDirectionLabel(it) }
            }
        } })
}

/** The sea level now in both units, and the times of the next high and low tide, the first one on top. */
@Composable
private fun TideTile(level: Double?, tides: Tides, metricPrimary: Boolean, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val levelDual = level?.let { seaHeightDual(it, metricPrimary) }
    DetailCard(levelDual?.let { localizeDigits(it.first) } ?: "--", modifier, title = stringResource(R.string.sea_tide),
        secondaryValue = levelDual?.let { localizeDigits(it.second) },
        onToggleUnits = if (levelDual != null) onToggleUnits else null,
        subtitleContent = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                listOfNotNull(tides.high?.let { it to R.string.tide_high }, tides.low?.let { it to R.string.tide_low })
                    .sortedBy { it.first.time }
                    .forEach { (tide, res) ->
                        Text(
                            text = stringResource(res, localizeDigits(timeFormat.format(Date(tide.time)))),
                            fontSize = 12f.s(LocalScale.current),
                            fontFamily = LocalBodyFont.current,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )
                    }
            }
        })
}

/** Two tiles side by side, as tall as the taller one. */
@Composable
private fun TileRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    CompositionLocalProvider(LocalRowTitles provides remember { RowTitles() }) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.sd(LocalScale.current)),
            content = content,
        )
    }
}

/**
 * The line counts of the tile titles in one row. Each title takes as many lines as the longest one,
 * so the dials under them line up when one title wraps. Twin: web/src/lib/utils/equalRowTitles.ts.
 */
internal class RowTitles {
    val lines = mutableStateMapOf<Any, Int>()
    val maxLines: Int get() = lines.values.maxOrNull() ?: 1
}

internal val LocalRowTitles = staticCompositionLocalOf<RowTitles?> { null }

/** Every tile: the title, one graphic in the middle with the values in it, labels in the bottom row. */
@Composable
private fun NowTiles(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val tile = Modifier.fillMaxHeight()
    TileRow {
        TemperatureTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
        PrecipitationTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
    }
    TileRow {
        WindTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
        GustTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
    }
    TileRow {
        PressureTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
        HumidityTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
    }
}

/** The temperature on a dial between today's low and high, and the heat index or the wind chill when one applies. */
@Composable
private fun TemperatureTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val heatIndex = ThermalIndices.heatIndex(data.temperature, data.humidity)
    val windChill = ThermalIndices.windChill(data.temperature, data.windSpeed)
    val (tempP, tempS) = data.temperature.displayDual(metricPrimary)
    // The plain feels-like temperature is in the hero, so the tile shows only these two
    val felt = heatIndex ?: windChill
    DetailCard(localizeDigits(tempP), modifier,
        title = stringResource(R.string.detail_temperature),
        onToggleUnits = onToggleUnits,
        centerDial = { dialModifier ->
            // Where now is between today's low and high
            val low = data.tempMin.celsius
            val high = data.tempMax.celsius
            val (lowP, lowS) = data.tempMin.displayDual(metricPrimary)
            val (highP, highS) = data.tempMax.displayDual(metricPrimary)
            Gauge(if (high > low) ((data.temperature.celsius - low) / (high - low)).toFloat() else 0.5f, Color(0xFFFFB74D), dialModifier, size = null) {
                DialValue(localizeDigits(tempP), secondary = localizeDigits(tempS))
                DialEnds(dialEnd(lowP, localizeDigits), dialEnd(highP, localizeDigits), dialEnd(lowS, localizeDigits), dialEnd(highS, localizeDigits))
            }
        },
        footer = felt?.let { f -> @Composable {
            val (flP, flS) = f.displayDual(metricPrimary)
            LabeledValue(stringResource(if (heatIndex != null) R.string.detail_heat_index else R.string.detail_wind_chill),
                localizeDigits(flP), secondary = localizeDigits(flS), centered = true,
                labelIcon = if (heatIndex != null) R.drawable.ic_heat else R.drawable.ic_cold,
                labelIconTint = if (heatIndex != null) HeatOrange else ChillBlue, ltr = true)
        } })
}

/** The rain or snow now, and the chance of precipitation in the next hour. */
@Composable
private fun PrecipitationTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val scale = LocalScale.current
    val amount = data.snow ?: data.rain
    val nowSec = System.currentTimeMillis() / 1000
    val iconCode = precipIconCode(data.weatherCode, data.rain != null, data.snow != null)
    // Rain and snow at once: the snow shows, and a line gives the rain
    val rainAlso = data.rain?.takeIf { data.snow != null }?.displayDual(metricPrimary)
    DetailCard(amount?.let { localizeDigits(it.displayDual(metricPrimary).first) } ?: stringResource(R.string.detail_no_precip), modifier,
        title = stringResource(R.string.detail_precipitation),
        onToggleUnits = if (amount != null) onToggleUnits else null,
        centerDial = { dialModifier ->
            Column(dialModifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                WeatherIcon(iconCode, night = !isDaytime(nowSec, data.sunrise, data.sunset), size = 56.sd(scale))
                Spacer(modifier = Modifier.height(6.dp))
                if (amount != null) {
                    val (p, sec) = amount.displayDual(metricPrimary)
                    DialValue(localizeDigits(p), secondary = localizeDigits(sec), fill = false)
                } else {
                    DialValue(stringResource(R.string.detail_no_precip), fill = false)
                }
            }
        },
        // The chance of precipitation in the next hour, as on the forecast cards
        footer = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (rainAlso != null) {
                    Text(
                        stringResource(R.string.precip_rain_also, localizeDigits("${rainAlso.first} · ${rainAlso.second}")),
                        fontSize = 13f.s(scale), fontFamily = LocalBodyFont.current, color = SkyBlue,
                        style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current), textAlign = TextAlign.Center,
                    )
                }
                PrecipChance(data.hourlyForecast.firstOrNull()?.precipProbability ?: 0, true, 13f.s(scale),
                    LocalBodyFont.current, LocalBodyFontFeatures.current, localizeDigits, withLabel = true)
            }
        })
}

/** The wind speed on a compass that shows where it comes from. */
@Composable
private fun WindTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val scale = LocalScale.current
    val directions = stringArrayResource(R.array.cardinal_directions)
    val (windP, windS) = data.windSpeed.displayDual(metricPrimary)
    val dirLabel = data.windDeg?.let { directions[((it % 360 + 360) % 360 * 16 / 360) % 16] }
    DetailCard(localizeDigits(windP), modifier,
        title = stringResource(R.string.detail_wind),
        onToggleUnits = onToggleUnits,
        centerDial = { dialModifier ->
            val (n, u) = splitUnit(windP)
            val value = @Composable { DialValue(localizeDigits(n), u, localizeDigits(windS)) }
            val deg = data.windDeg
            if (deg != null) CompassDial(deg, dialModifier) { value() } else Box(dialModifier) { value() }
        },
        footer = data.windDeg?.let { deg -> @Composable {
            Text(
                text = localizeDigits("$dirLabel (%d°)".format(Locale.US, deg)),
                fontSize = 13f.s(scale),
                fontFamily = LocalBodyFont.current,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } })
}

/** The wind gusts on a dial. */
@Composable
private fun GustTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val gust = data.windGust
    DetailCard(gust?.let { localizeDigits(it.displayDual(metricPrimary).first) } ?: "--", modifier,
        title = stringResource(R.string.detail_wind_gust),
        onToggleUnits = onToggleUnits,
        centerDial = gust?.let { g -> @Composable { dialModifier ->
            val (gP, gS) = g.displayDual(metricPrimary)
            val (n, u) = splitUnit(gP)
            // Gusts rarely pass 30 m/s
            val (lowP, lowS) = WindSpeed.fromMetersPerSecond(0.0).displayDual(metricPrimary)
            val (highP, highS) = WindSpeed.fromMetersPerSecond(30.0).displayDual(metricPrimary)
            Gauge((g.metersPerSecond / 30).toFloat(), Color(0xFF64B5F6), dialModifier, size = null) {
                DialValue(localizeDigits(n), u, localizeDigits(gS))
                DialEnds(dialEnd(lowP, localizeDigits), dialEnd(highP, localizeDigits), dialEnd(lowS, localizeDigits), dialEnd(highS, localizeDigits))
            }
        } })
}

/** The sea-level pressure on a dial, and the 3-hour barometric trend. */
@Composable
private fun PressureTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val (pressP, pressS) = data.pressure.displayDual(metricPrimary)
    val trend = pressureTrend(data.pressure, data.hourlyForecast.getOrNull(PRESSURE_TREND_HOUR_INDEX)?.pressure)
    val trendText = when (trend) {
        PressureTrend.RISING -> "↗ ${stringResource(R.string.pressure_trend_rising)}"
        PressureTrend.STEADY -> "→ ${stringResource(R.string.pressure_trend_steady)}"
        PressureTrend.FALLING -> "↘ ${stringResource(R.string.pressure_trend_falling)}"
        null -> null
    }
    DetailCard(localizeDigits(pressP), modifier,
        title = stringResource(R.string.detail_pressure), secondaryValue = localizeDigits(pressS), onToggleUnits = onToggleUnits,
        centerDial = { dialModifier ->
            // Sea-level pressure rarely leaves 960-1050 hPa
            val (lowP, lowS) = Pressure.fromHPa(960.0).displayDual(metricPrimary)
            val (highP, highS) = Pressure.fromHPa(1050.0).displayDual(metricPrimary)
            Gauge(((data.pressure.hPa - 960) / 90).toFloat(), AppDarkPrimary, dialModifier, size = null) {
                val (n, u) = splitUnit(pressP)
                DialValue(localizeDigits(n), u, localizeDigits(pressS))
                DialEnds(dialEnd(lowP, localizeDigits), dialEnd(highP, localizeDigits), dialEnd(lowS, localizeDigits), dialEnd(highS, localizeDigits))
            }
        },
        footer = trendText?.let { text ->
            @Composable { LabeledValue(stringResource(R.string.detail_pressure_trend), text, centered = true) }
        })
}

/** The humidity on a dial, and the dew point. */
@Composable
private fun HumidityTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val (dewP, dewS) = data.dewPoint.displayDual(metricPrimary)
    val humidity = data.humidity
    DetailCard(humidity?.let { localizeDigits("%d%%".format(Locale.US, it)) } ?: "--", modifier,
        title = stringResource(R.string.detail_humidity),
        onToggleUnits = onToggleUnits,
        centerDial = humidity?.let { h -> @Composable { dialModifier ->
            Gauge(h / 100f, SkyBlue, dialModifier, size = null) {
                DialValue(localizeDigits("%d%%".format(Locale.US, h)))
            }
        } },
        footer = { LabeledValue(stringResource(R.string.detail_dewpoint), localizeDigits(dewP), secondary = localizeDigits(dewS), centered = true, ltr = true) })
}

/**
 * Sun / Moon, declination / air quality, UV / cloud cover, then visibility (without air quality: declination / UV,
 * cloud cover / visibility).
 */
@Composable
private fun SkyTiles(data: WeatherData, metricPrimary: Boolean, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, onToggleUnits: () -> Unit) {
    val tile = Modifier.fillMaxHeight()
    TileRow {
        // The next sunrise (epoch seconds), for the time until it at night; null when the data has none
        val nowMs = System.currentTimeMillis()
        val nextSunrise = (listOf(data.sunrise * 1000) + data.dailySunrise).filter { it > nowMs }.minOrNull()?.div(1000)
        SunTile(data.sunrise, data.sunset, nextSunrise, data.latitude, data.longitude, timeFormat, localizeDigits, tile.weight(1f))
        if (data.latitude != null && data.longitude != null) {
            MoonTile(data.latitude, data.longitude, data.utcOffsetSeconds, timeFormat, localizeDigits, tile.weight(1f))
        }
    }
    val declination: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (data.latitude != null) DeclinationTile(data.latitude, data.utcOffsetSeconds, timeFormat, localizeDigits, tile.weight(1f))
    }
    val aqi = data.airQuality
    if (aqi != null) {
        TileRow {
            declination()
            AirQualityTile(aqi, localizeDigits, tile.weight(1f))
        }
        TileRow {
            UvTile(data, localizeDigits, tile.weight(1f))
            CloudCoverTile(data, localizeDigits, tile.weight(1f))
        }
        TileRow { VisibilityTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f)) }
    } else {
        TileRow {
            declination()
            UvTile(data, localizeDigits, tile.weight(1f))
        }
        TileRow {
            CloudCoverTile(data, localizeDigits, tile.weight(1f))
            VisibilityTile(data, metricPrimary, localizeDigits, onToggleUnits, tile.weight(1f))
        }
    }
}

/** The air quality on a five-level dial; a tap opens its details. */
@Composable
private fun AirQualityTile(aqi: AirQualityIndex, localizeDigits: (String) -> String, modifier: Modifier) {
    var showAirQualityDetail by remember { mutableStateOf(false) }
    val usAqiLabel = stringResource(R.string.air_quality_us_aqi)
    val euAqiLabel = stringResource(R.string.air_quality_eu_aqi)
    val (aqiP, aqiS) = aqi.displayDual()
    val european = aqi.primaryStandard == AqiStandard.EUROPEAN
    DetailCard(localizeDigits(aqiP), modifier,
        title = stringResource(R.string.detail_air_quality),
        secondaryValue = localizeDigits(aqiS),
        unit = if (european) euAqiLabel else usAqiLabel,
        secondaryUnit = if (european) usAqiLabel else euAqiLabel,
        onClick = { showAirQualityDetail = true },
        centerDial = { dialModifier ->
            Gauge(aqiDialPosition(if (european) aqi.europeanValue else aqi.usValue, aqi.primaryStandard), colorsFor(aqi.primaryTier).background,
            segments = AqiTier.entries.map { colorsFor(it).background }, modifier = dialModifier, size = null) {
                DialValue(localizeDigits(aqiP), if (european) euAqiLabel else usAqiLabel,
                    localizeDigits("$aqiS ${if (european) usAqiLabel else euAqiLabel}"),
                    badge = { AqiTierBadge(aqi.primaryTier, stringArrayResource(R.array.aqi_tier_labels)[aqi.primaryTier.ordinal], singleLine = true) })
            }
        })
    if (showAirQualityDetail) {
        AirQualityDetailDialog(
            airQuality = aqi,
            onDismissRequest = { showAirQualityDetail = false },
            localizeDigits = localizeDigits,
        )
    }
}

/** The UV index on the same five-level dial as air quality. */
@Composable
private fun UvTile(data: WeatherData, localizeDigits: (String) -> String, modifier: Modifier) {
    val uvLabels = stringArrayResource(R.array.uv_labels)
    val currentUv = data.uvIndex
    val uvLabelText = when {
        currentUv == null -> ""
        currentUv < 3 -> uvLabels[0]
        currentUv < 6 -> uvLabels[1]
        currentUv < 8 -> uvLabels[2]
        currentUv < 11 -> uvLabels[3]
        else -> uvLabels[4]
    }
    DetailCard(currentUv?.let { localizeDigits("%.1f".format(Locale.US, it)) } ?: "--", modifier,
        title = stringResource(R.string.detail_uv_index),
        centerDial = currentUv?.let { uv -> @Composable { dialModifier ->
            // Same five-level dial as air quality, the dot at the reading's place in its level
            Gauge(uvDialPosition(uv), colorsFor(uv).background, dialModifier, size = null,
                segments = listOf(1.0, 4.0, 7.0, 9.0, 11.0).map { colorsFor(it).background }) {
                DialValue(localizeDigits("%.1f".format(Locale.US, uv)),
                    badge = { TierPill(uvLabelText, colorsFor(uv).background, colorsFor(uv).text, singleLine = true) })
            }
        } })
}

/** The visibility on a log-scale dial. */
@Composable
private fun VisibilityTile(data: WeatherData, metricPrimary: Boolean, localizeDigits: (String) -> String, onToggleUnits: () -> Unit, modifier: Modifier) {
    val visibility = data.visibility
    val km = stringResource(R.string.visibility_km)
    val mi = stringResource(R.string.visibility_mi)
    DetailCard(
        visibility?.let { localizeDigits(if (metricPrimary) km.format(Locale.US, it / 1000.0) else mi.format(Locale.US, it / 1609.34)) } ?: "--",
        modifier,
        title = stringResource(R.string.detail_visibility),
        onToggleUnits = onToggleUnits,
        centerDial = visibility?.let { v -> @Composable { dialModifier ->
            val primary = if (metricPrimary) km.format(Locale.US, v / 1000.0) else mi.format(Locale.US, v / 1609.34)
            val secondary = if (metricPrimary) mi.format(Locale.US, v / 1609.34) else km.format(Locale.US, v / 1000.0)
            val (n, u) = splitUnit(primary)
            // On a log scale, 100 m to 20 km: each step down matters more than one up
            val f = (kotlin.math.log10(v.coerceAtLeast(100) / 100.0) / kotlin.math.log10(200.0)).toFloat()
            fun ends(meters: Double) = if (metricPrimary) km.format(Locale.US, meters / 1000.0) to mi.format(Locale.US, meters / 1609.34)
                else mi.format(Locale.US, meters / 1609.34) to km.format(Locale.US, meters / 1000.0)
            val (lowP, lowS) = ends(100.0)
            val (highP, highS) = ends(20_000.0)
            Gauge(f, Color(0xFF80DEEA), dialModifier, size = null) {
                DialValue(localizeDigits(n), u, localizeDigits(secondary))
                DialEnds(dialEnd(lowP, localizeDigits), dialEnd(highP, localizeDigits), dialEnd(lowS, localizeDigits), dialEnd(highS, localizeDigits))
            }
        } },
    )
}

/** The cloud cover on a dial. */
@Composable
private fun CloudCoverTile(data: WeatherData, localizeDigits: (String) -> String, modifier: Modifier) {
    val cover = data.cloudCover
    DetailCard(cover?.let { localizeDigits("%d%%".format(Locale.US, it)) } ?: "--", modifier,
        title = stringResource(R.string.detail_cloud_cover),
        centerDial = cover?.let { c -> @Composable { dialModifier ->
            Gauge(c / 100f, Color(0xFFB0BEC5), dialModifier, size = null) {
                DialValue(localizeDigits("%d%%".format(Locale.US, c)))
                // A percentage: the same in both unit systems, so one line
                DialEnds(localizeDigits("0%"), localizeDigits("100%"))
            }
        } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailCard(
    value: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    secondaryValue: String? = null,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    onToggleUnits: (() -> Unit)? = null,
    unit: String? = null,
    secondaryUnit: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    // A small graphic in the top corner; the value may run under it
    cornerContent: (@Composable () -> Unit)? = null,
    // A dial under the values, e.g. the wind compass
    dialContent: (@Composable () -> Unit)? = null,
    // Fills the tile from the bottom up to this fraction, like a water level
    fillFraction: Float? = null,
    onClick: (() -> Unit)? = null,
    // A dial with the reading in it, in the middle of the card; it gets the modifier that sizes it. Replaces the value
    centerDial: (@Composable (dialModifier: Modifier) -> Unit)? = null,
    // The card's bottom row, full width: e.g. a label with its value at the start, as on the sun tile
    footer: (@Composable () -> Unit)? = null,
) {
    val bodyFont = LocalBodyFont.current
    val fontFeatures = LocalBodyFontFeatures.current
    val scale = LocalScale.current
    val shape = RoundedCornerShape(16.dp)
    Card(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawBehind {
                fillFraction?.let { f ->
                    val h = size.height * f.coerceIn(0f, 1f)
                    val top = size.height - h
                    drawRect(
                        Brush.verticalGradient(listOf(SkyBlue.copy(alpha = 0f), SkyBlue.copy(alpha = 0.1f), SkyBlue.copy(alpha = 0.2f)), startY = top, endY = size.height),
                        topLeft = Offset(0f, top), size = Size(size.width, h),
                    )
                }
            },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = TileSurface)
    ) {
        // Fills the tile's height, so the values are centred in the whole tile, even beside a taller one
        Box(modifier = Modifier.fillMaxHeight()) {
        cornerContent?.let {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) { it() }
        }
        Column(modifier = Modifier.fillMaxHeight().fillMaxWidth().padding(16.sd(scale))) {
            if (title != null) {
                // The title wraps to two lines; a title still cut short shows in full while held
                var titleCut by remember(title) { mutableStateOf(false) }
                val rowTitles = LocalRowTitles.current
                val titleKey = remember { Any() }
                DisposableEffect(rowTitles) { onDispose { rowTitles?.lines?.remove(titleKey) } }
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(title) } },
                    state = rememberTooltipState(),
                    enableUserInput = titleCut,
                ) {
                    Text(
                        text = title,
                        fontSize = 13f.s(scale),
                        // Two lines close together, as on the web
                        lineHeight = 17f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 2,
                        // As many lines as the longest title in the row (minLines adds height, not lines)
                        minLines = (rowTitles?.maxLines ?: 1).coerceIn(1, 2),
                        onTextLayout = {
                            titleCut = it.hasVisualOverflow
                            rowTitles?.lines?.set(titleKey, it.lineCount)
                        },
                        // Clear of the corner graphic
                        modifier = if (cornerContent != null) Modifier.padding(end = 34.dp) else Modifier,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            // The values: centred across and down the space under the title. A dial sits right under
            // the title instead, so the dials of two tiles side by side line up whatever their bottom rows
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (centerDial != null) Arrangement.Top else Arrangement.Center,
            ) {
                if (centerDial != null) {
                    // As wide as the card allows, up to 132 dp, and square. No BoxWithConstraints: the tile
                    // rows measure intrinsic heights, which it does not support. heightIn comes first: the intrinsic
                    // height of a full-width tile is otherwise its full width
                    centerDial(
                        Modifier.heightIn(max = 132.dp).widthIn(max = 132.dp).fillMaxWidth().aspectRatio(1f)
                            .then(if (onToggleUnits != null) Modifier.clickable(onClick = onToggleUnits) else Modifier)
                    )
                } else if (secondaryValue != null) {
                    DualUnitText(
                        primary = value,
                        secondary = secondaryValue,
                        primarySize = 20f.s(scale),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        onClick = onToggleUnits,
                        primaryUnit = unit,
                        secondaryUnit = secondaryUnit,
                    )
                } else {
                    Text(
                        text = value,
                        fontSize = 20f.s(scale),
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalDisplayFont.current,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFeatureSettings = fontFeatures),
                    )
                }
                if (subtitleContent != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    subtitleContent()
                }
                subtitle?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        fontSize = 12f.s(scale),
                        fontFamily = bodyFont,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                    )
                }
                dialContent?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    it()
                }
                // Under a dial, the bottom row sits in the middle of the space that is left
                if (centerDial != null) footer?.let {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) { it() }
                }
                trailingContent?.invoke()
            }
            if (centerDial == null) footer?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() }
            }
        }
        }
    }
}

/**
 * A small label with its value under it (and the other unit under that), at the start or the end of a
 * card's bottom row (like sunrise and sunset), or in its middle.
 */
@Composable
private fun LabeledValue(
    label: String,
    value: String,
    end: Boolean = false,
    secondary: String? = null,
    centered: Boolean = false,
    // An icon beside the value, as tall as the value and the other unit, in its colour
    labelIcon: Int? = null,
    labelIconTint: Color = Color.Unspecified,
    // A number with its unit: keep the unit after the number in Arabic ("١٦°C", not "C°١٦")
    ltr: Boolean = false,
) {
    val scale = LocalScale.current
    val direction = if (ltr) TextDirection.Ltr else TextDirection.Unspecified
    val textAlign = when {
        centered -> TextAlign.Center
        end -> TextAlign.End
        else -> TextAlign.Start
    }
    Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else if (end) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            fontSize = 11f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
        )
        // The icon beside the value and the other unit, as tall as both
        Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            labelIcon?.let {
                Icon(painter = painterResource(it), contentDescription = null, tint = labelIconTint, modifier = Modifier.fillMaxHeight().aspectRatio(1f).padding(end = 4.dp))
            }
            Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else if (end) Alignment.End else Alignment.Start) {
                Text(
                    text = value,
                    fontSize = 15f.s(scale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = textAlign,
                    style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current, textDirection = direction),
                )
                // The other unit under the value, smaller
                secondary?.let {
                    Text(
                        text = it,
                        fontSize = 12f.s(scale),
                        fontFamily = LocalDisplayFont.current,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = textAlign,
                        style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current, textDirection = direction),
                    )
                }
            }
        }
    }
}

/** "2.9 m/s" -> ("2.9", "m/s"): the number for the middle of a dial and its unit under it. */
private fun splitUnit(text: String): Pair<String, String> = text.substringBeforeLast(' ') to text.substringAfterLast(' ')

/**
 * A reading in the middle of a dial: the value, its unit, and the same reading in the other unit.
 * [badge] sits in the open bottom of the ring.
 */
@Composable
private fun DialValue(value: String, unit: String? = null, secondary: String? = null, badge: (@Composable () -> Unit)? = null, fill: Boolean = true) {
    val scale = LocalScale.current
    // [fill]: take the whole dial, to centre in it; false: only the text's own size
    Box(if (fill) Modifier.fillMaxSize() else Modifier) {
    badge?.let { Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)) { it() } }
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 22f.s(scale),
            lineHeight = 24f.s(scale),
            fontWeight = FontWeight.Bold,
            fontFamily = LocalDisplayFont.current,
            color = MaterialTheme.colorScheme.onSurface,
            // Ltr: keep the unit after the number in Arabic ("١٦°C", not "C°١٦"), as on the web
            style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current, textDirection = TextDirection.Ltr),
        )
        unit?.let {
            Text(
                text = it,
                fontSize = 10f.s(scale),
                lineHeight = 11f.s(scale),
                fontFamily = LocalBodyFont.current,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
        secondary?.let {
            Text(
                text = it,
                fontSize = 12f.s(scale),
                lineHeight = 14f.s(scale),
                fontFamily = LocalDisplayFont.current,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                style = TextStyle(fontFeatureSettings = LocalBodyFontFeatures.current, textDirection = TextDirection.Ltr),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
    }
}

/**
 * The lowest and highest values of a [Gauge], small, just under the two ends of its arc: the primary unit
 * with the secondary unit under it (numbers only: the unit is in the middle of the dial).
 * Put it in the Gauge's content, next to the [DialValue].
 * Twin: web/src/lib/components/DialEnds.svelte
 */
@Composable
private fun DialEnds(min: String, max: String, minSecondary: String? = null, maxSecondary: String? = null) {
    val scale = LocalScale.current
    val bodyFont = LocalBodyFont.current
    @Composable
    fun End(primary: String, secondary: String?) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Ltr: keep "%" after the number in Arabic, as in the dial's value
            Text(
                text = primary,
                fontSize = 10f.s(scale),
                lineHeight = 11f.s(scale),
                fontFamily = bodyFont,
                color = Color.White.copy(alpha = 0.6f),
                style = TextStyle(textDirection = TextDirection.Ltr),
            )
            secondary?.let {
                Text(
                    text = it,
                    fontSize = 9f.s(scale),
                    lineHeight = 10f.s(scale),
                    fontFamily = bodyFont,
                    color = Color.White.copy(alpha = 0.5f),
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
            }
        }
    }
    Layout(
        content = {
            End(min, minSecondary)
            End(max, maxSecondary)
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val (low, high) = measurables.map { it.measure(Constraints()) }
        layout(w, h) {
            // The same ring as in Gauge: inset and stroke 4 k, ends at 135° and 45° (bottom left and bottom right)
            val k = minOf(minOf(w, h) / 48f, 1.6f * density)
            val r = (w - 8 * k) / 2
            val dx = r * 0.7071f
            // Twin: dialEndTop in web/src/lib/components/Gauge.svelte
            // 2 dp under the knob (radius 4.5 k + half its 2.5 k stroke) when it is at an end of the arc
            val dialEndTop = h / 2f + r * 0.7071f + 5.75f * k + 2.dp.toPx()
            // The arc does not turn in Arabic, so the lowest value stays at the bottom left
            listOf(low to w / 2f - dx, high to w / 2f + dx).forEach { (p, x) ->
                p.place(
                    (x - p.width / 2f).roundToInt().coerceIn(0, maxOf(0, w - p.width)),
                    // May pass the dial's bottom on a small dial: the tile's padding under it takes the rest
                    dialEndTop.roundToInt(),
                )
            }
        }
    }
}

/** A dial end value: the number of [text] ("30.0 m/s" -> "30"), without a trailing ".0", in local digits. */
private fun dialEnd(text: String, localizeDigits: (String) -> String) =
    localizeDigits(splitUnit(text).first.removeSuffix(".0"))

@Composable
private fun SunTile(sunrise: Long, sunset: Long, nextSunrise: Long?, latitude: Double?, longitude: Double?, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, modifier: Modifier) {
    val bodyFont = LocalBodyFont.current
    val scale = LocalScale.current
    val density = LocalDensity.current
    var titleHeight by remember { mutableIntStateOf(0) }
    Column(
        modifier = modifier.background(TileSurface, RoundedCornerShape(16.dp)).padding(16.sd(scale)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_sun),
            fontSize = 13f.s(scale),
            fontFamily = bodyFont,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.onSizeChanged { titleHeight = it.height },
        )
        val midnightSun = isMidnightSun(sunrise, sunset)
        val polar = isPolarNight(sunrise, sunset) || midnightSun
        // Then the tile shows the first and last day of that period in place of the arc's times
        val appLocale = LocalConfiguration.current.locales[0]
        val dayMonthFormat = remember(appLocale, timeFormat) { SimpleDateFormat("d MMM", appLocale).apply { timeZone = timeFormat.timeZone } }
        val period = if (polar && latitude != null) remember(latitude, midnightSun) { Moon.polarPeriod(System.currentTimeMillis(), latitude, midnightSun) } else null
        // The arc right under the title, then the times, so the sun's and moon's arcs and times line up;
        // in a polar night or midnight sun, its text and dates in the middle of the tile
        Column(
            // A bottom space as tall as the title puts the polar block in the middle of the whole tile
            modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = if (polar) with(density) { titleHeight.toDp() } + 6.dp else 0.dp),
            verticalArrangement = if (polar) Arrangement.spacedBy(12.dp, Alignment.CenterVertically) else Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SunArcWithLength(sunrise, sunset, localizeDigits)
            val noonMs = (sunrise + sunset) / 2 * 1000
            val daylightDelta = if (!polar && latitude != null && longitude != null) {
                remember(noonMs, latitude, longitude) { Moon.daylightDeltaSeconds(noonMs, latitude, longitude) }
            } else 0L
            if (daylightDelta != 0L) DaylightDelta(daylightDelta, localizeDigits)
            // At night (not in a polar night or midnight sun): the time until the sun rises
            val nowSec = System.currentTimeMillis() / 1000
            if (!polar && nextSunrise != null && (nowSec < sunrise || nowSec > sunset)) RisesIn(nextSunrise - nowSec, localizeDigits)
            SunTimes(sunTimes(sunrise, sunset, period, timeFormat, dayMonthFormat), centered = polar, localizeDigits)
            val twilight = if (!polar && latitude != null && longitude != null) {
                remember(noonMs, latitude, longitude) { Moon.civilTwilight(noonMs, latitude, longitude) }
            } else null
            if (twilight?.rise != null && twilight.set != null) {
                SunTimes(
                    listOf(
                        R.string.detail_first_light to timeFormat.format(Date(twilight.rise)),
                        R.string.detail_last_light to timeFormat.format(Date(twilight.set)),
                    ),
                    centered = false,
                    localizeDigits = localizeDigits,
                )
            }
            // In a midnight sun, where the sun is now: it goes round the sky, so its direction changes all day
            if (midnightSun && latitude != null && longitude != null) SunAzimuth(latitude, longitude, localizeDigits)
            // At the bottom, centred: the noon sun from overhead today, and in a year
            if (latitude != null) {
                Spacer(modifier = Modifier.weight(1f))
                NoonFromOverhead(latitude, sunrise, sunset, localizeDigits)
            }
        }
    }
}

/** The noon sun from overhead today ("62° S") and in a year, centred. */
@Composable
private fun NoonFromOverhead(latitude: Double, sunrise: Long, sunset: Long, localizeDigits: (String) -> String) {
    val scale = LocalScale.current
    val directions = stringArrayResource(R.array.cardinal_directions)
    fun text(lat: Double) = latitudeText(lat, directions, localizeDigits)
    // Today's solar noon is half way between sunrise and sunset
    val polar = isPolarNight(sunrise, sunset) || isMidnightSun(sunrise, sunset)
    val ms = if (polar) System.currentTimeMillis() else (sunrise + sunset) / 2 * 1000
    val (min, max) = Seasons.noonRange(latitude)
    // An offset to the south is positive, a latitude to the south negative
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.noon_from_overhead),
            fontSize = 11f.s(scale),
            lineHeight = 13f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
        )
        Text(
            text = text(-Seasons.noonOffset(latitude, ms)),
            fontSize = 15f.s(scale),
            fontWeight = FontWeight.Bold,
            fontFamily = LocalDisplayFont.current,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // A long text (Malagasy) wraps
        Text(
            text = stringResource(R.string.noon_range, text(-min), text(-max)),
            fontSize = 11f.s(scale),
            lineHeight = 13f.s(scale),
            fontFamily = LocalBodyFont.current,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The declination (where on Earth the sun is straight overhead) on a dial from 23° S to 23° N, the days until the
 * next solstice or equinox, and its name and date.
 */
@Composable
private fun DeclinationTile(latitude: Double, utcOffsetSeconds: Int, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, modifier: Modifier) {
    val scale = LocalScale.current
    val now = System.currentTimeMillis()
    val around = remember(now / 3_600_000) { Seasons.around(now) }
    val days = Seasons.daysUntil(now, around.next.time, utcOffsetSeconds)
    val appLocale = LocalConfiguration.current.locales[0]
    val dayMonthFormat = remember(appLocale, timeFormat) { SimpleDateFormat("d MMM", appLocale).apply { timeZone = timeFormat.timeZone } }
    val directions = stringArrayResource(R.array.cardinal_directions)
    val dec = Seasons.declination(now)
    val declination = latitudeText(dec, directions, localizeDigits)
    // On the dial from 23° S to 23° N
    val fraction = ((dec + Seasons.MAX_DECLINATION) / (2 * Seasons.MAX_DECLINATION)).toFloat()
    val daysText = if (days == 0) stringResource(R.string.season_today)
        else localizeDigits("$days ${stringResource(if (days == 1) R.string.day_unit_one else R.string.day_unit_other)}")
    val name = stringArrayResource(R.array.season_events)[Seasons.seasonNameIndex(around.next.kind, latitude)]
    DetailCard(declination, modifier,
        title = stringResource(R.string.detail_declination),
        centerDial = { dialModifier ->
            Gauge(fraction, Color(0xFFFFD54F), dialModifier, size = null) {
                DialValue(declination, secondary = daysText)
                DialEnds(latitudeText(-Seasons.MAX_DECLINATION, directions, localizeDigits), latitudeText(Seasons.MAX_DECLINATION, directions, localizeDigits))
            }
        },
        footer = {
            Text(
                // No line break at the dot
                text = "$name\u00a0·\u00a0${localizeDigits(dayMonthFormat.format(Date(around.next.time)))}",
                fontSize = 13f.s(scale),
                lineHeight = 16f.s(scale),
                fontFamily = LocalBodyFont.current,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        })
}

// Polar night (the sun stays down all day) or midnight sun (up all day): no rise or set, as for the moon
private fun isPolarNight(sunrise: Long, sunset: Long) = sunset <= sunrise
private fun isMidnightSun(sunrise: Long, sunset: Long) = sunset - sunrise >= 86_400

/**
 * The sun's arc today with the length of the day in its middle; in a polar night or midnight sun, only its
 * name, larger, as the sun does not cross the horizon.
 */
@Composable
private fun SunArcWithLength(sunrise: Long, sunset: Long, localizeDigits: (String) -> String) {
    val scale = LocalScale.current
    val polarNight = isPolarNight(sunrise, sunset)
    val midnightSun = isMidnightSun(sunrise, sunset)
    val polar = polarNight || midnightSun
    Box(if (polar) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().heightIn(max = 144.dp).aspectRatio(120f / 76f)) {
        // No arc in a polar night or midnight sun: the sun does not cross the horizon
        if (!polar) SunArc(sunrise, sunset, System.currentTimeMillis() / 1000, Modifier.fillMaxSize())
        // The length of the day (hours and minutes) in the middle of the arc, or the polar night or midnight sun
        Text(
            text = when {
                polarNight -> stringResource(R.string.polar_night)
                midnightSun -> stringResource(R.string.midnight_sun)
                else -> localizeDigits(daylightDuration(sunset - sunrise))
            },
            fontSize = (if (polar) 16f else 13f).s(scale),
            fontWeight = FontWeight.Bold,
            fontFamily = LocalDisplayFont.current,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            lineHeight = (if (polar) 19f else 15f).s(scale),
            // Long texts (Malagasy) take more than one line inside the arc
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(if (polar) 1f else 0.6f),
        )
    }
}

/** How much longer or shorter today's daylight is than yesterday's, centred under the sun arc. */
@Composable
private fun DaylightDelta(deltaSeconds: Long, localizeDigits: (String) -> String) {
    val absSec = kotlin.math.abs(deltaSeconds)
    val amount = if (absSec >= 60L) {
        val m = kotlin.math.round(absSec / 60.0).toLong()
        stringResource(if (m == 1L) R.string.daylight_minutes_one else R.string.daylight_minutes_other, "$m")
    } else {
        stringResource(if (absSec == 1L) R.string.daylight_seconds_one else R.string.daylight_seconds_other, "$absSec")
    }
    val resId = if (deltaSeconds > 0L) R.string.daylight_longer else R.string.daylight_shorter
    Text(
        text = stringResource(resId, localizeDigits(amount)),
        fontSize = 11f.s(LocalScale.current),
        lineHeight = 14f.s(LocalScale.current),
        fontFamily = LocalBodyFont.current,
        color = Color.White.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** "Rises in 7 hours 49 minutes", small and centred under the horizon of a sun or moon arc, for [seconds] from now. */
@Composable
private fun RisesIn(seconds: Long, localizeDigits: (String) -> String) {
    val minutes = seconds.coerceAtLeast(0) / 60
    val h = minutes / 60
    val m = minutes % 60
    // The day-length text on one line, with no zero part ("Rises in 31 minutes"), as on the web (CurrentConditions.svelte)
    val duration = when {
        h == 0L -> stringResource(if (m == 1L) R.string.daylight_minutes_one else R.string.daylight_minutes_other, "$m")
        m == 0L -> stringResource(if (h == 1L) R.string.daylight_hours_one else R.string.daylight_hours_other, "$h")
        else -> daylightDuration(seconds).replace('\n', ' ')
    }
    Text(
        // Lower case: the duration is in the middle of a sentence (Malagasy "Hiposaka afaka adiny 7")
        text = stringResource(R.string.rises_in, localizeDigits(duration.replaceFirstChar { it.lowercase() })),
        fontSize = 11f.s(LocalScale.current),
        lineHeight = 14f.s(LocalScale.current),
        fontFamily = LocalBodyFont.current,
        color = Color.White.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The sun tile's two times: sunrise and sunset, or the first and last day of the polar [period] when there is one. */
private fun sunTimes(sunrise: Long, sunset: Long, period: Moon.PolarPeriod?, timeFormat: SimpleDateFormat, dayMonthFormat: SimpleDateFormat): List<Pair<Int, String?>> {
    return if (isPolarNight(sunrise, sunset) || isMidnightSun(sunrise, sunset)) {
        listOf(R.string.polar_since to period?.since?.let { dayMonthFormat.format(Date(it)) }, R.string.polar_until to period?.until?.let { dayMonthFormat.format(Date(it)) })
    } else {
        listOf(R.string.detail_sunrise to timeFormat.format(Date(sunrise * 1000)), R.string.detail_sunset to timeFormat.format(Date(sunset * 1000)))
    }
}

/** The length of a day of [seconds], in hours and minutes. */
@Composable
private fun daylightDuration(seconds: Long): String {
    val minutes = seconds / 60
    val h = minutes / 60
    val m = minutes % 60
    return stringResource(
        R.string.daylight_duration,
        stringResource(if (h == 1L) R.string.daylight_hours_one else R.string.daylight_hours_other, "$h"),
        stringResource(if (m == 1L) R.string.daylight_minutes_one else R.string.daylight_minutes_other, "$m"),
    )
}

/**
 * The sun tile's two times (label to time; null shows "--"): sunrise at the start and sunset at the end, or,
 * [centered], the polar dates side by side when they fit, else one under the other.
 */
@Composable
private fun SunTimes(times: List<Pair<Int, String?>>, centered: Boolean, localizeDigits: (String) -> String) {
    val scale = LocalScale.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (centered) Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally) else Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        times.forEachIndexed { i, (label, time) ->
            Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else if (i == 0) Alignment.Start else Alignment.End) {
                Text(
                    text = stringResource(label),
                    fontSize = 11f.s(scale),
                    fontFamily = LocalBodyFont.current,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
                Text(
                    text = time?.let { localizeDigits(it) } ?: "--",
                    fontSize = 15f.s(scale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Where the sun is now, as a compass direction and degrees. */
@Composable
private fun SunAzimuth(latitude: Double, longitude: Double, localizeDigits: (String) -> String) {
    val directions = stringArrayResource(R.array.cardinal_directions)
    val az = Moon.sunPosition(System.currentTimeMillis(), latitude, longitude).azimuth.roundToInt() % 360
    LabeledValue(stringResource(R.string.detail_azimuth), localizeDigits("${directions[((az * 16 + 180) / 360) % 16]} (%d°)".format(Locale.US, az)), centered = true)
}

/**
 * The moon, laid out like the sun tile: its arc across the sky, the part lit, rise and set today, the date of the next
 * new or full moon, phase and direction.
 */
@Composable
private fun MoonTile(lat: Double, lon: Double, utcOffsetSeconds: Int, timeFormat: SimpleDateFormat, localizeDigits: (String) -> String, modifier: Modifier) {
    val bodyFont = LocalBodyFont.current
    val scale = LocalScale.current
    val now = System.currentTimeMillis()
    // Today at the place, from its midnight
    val offsetMs = utcOffsetSeconds * 1000L
    val dayStart = Math.floorDiv(now + offsetMs, 86_400_000L) * 86_400_000L - offsetMs
    val illumination = remember(now / 60_000) { Moon.illumination(now) }
    val position = remember(now / 60_000, lat, lon) { Moon.position(now, lat, lon) }
    // Yesterday, today and tomorrow: the rise before now and the set after it give the arc
    val days = remember(dayStart, lat, lon) { (-1..1).map { Moon.times(dayStart + it * 86_400_000L, lat, lon) } }
    val today = days[1]
    val arcT = remember(now / 60_000, days) {
        val events = days.flatMap { listOfNotNull(it.rise?.let { r -> r to true }, it.set?.let { st -> st to false }) }.sortedBy { it.first }
        val last = events.lastOrNull { it.first <= now }
        val next = events.firstOrNull { it.first > now && !it.second }
        if (last != null && last.second && next != null) (now - last.first).toFloat() / (next.first - last.first) else -1f
    }
    // While the moon is down, its next rise, when the three days have one
    val nextRise = if (arcT in 0f..1f) null else days.mapNotNull { it.rise }.filter { it > now }.minOrNull()
    val directions = stringArrayResource(R.array.cardinal_directions)
    val phaseNames = stringArrayResource(R.array.moon_phases)
    val southern = lat < 0
    val appLocale = LocalConfiguration.current.locales[0]
    val dayMonthFormat = remember(appLocale, timeFormat) { SimpleDateFormat("d MMM", appLocale).apply { timeZone = timeFormat.timeZone } }
    // The next new or full moon, whichever comes first, and its index in moon_phases
    val nextMoon = remember(now / 3_600_000) { listOf(Moon.nextPhase(now, 0.0) to 0, Moon.nextPhase(now, 0.5) to 4).minBy { it.first } }

    Column(
        modifier = modifier.background(TileSurface, RoundedCornerShape(16.dp)).padding(16.sd(scale)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_moon),
            fontSize = 13f.s(scale),
            fontFamily = bodyFont,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        // The arc right under the title, then the times, so the sun's and moon's arcs and times line up
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().heightIn(max = 144.dp).aspectRatio(120f / 76f)) {
                SkyArc(arcT, Color(0xFFCFC8E8), Modifier.fillMaxSize(), belowHorizon = nextRise?.let { Color(0xFFCFC8E8).copy(alpha = 0.35f) }) {
                    drawMoon(illumination.phase, southern, it, 7.dp.toPx())
                }
                // The phase, in the middle of the arc, where the sun tile shows the length of the day. Its icon only
                // while the moon is down: when it is up, the moon on the arc already shows the phase. Twin: the web moon tile
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.8f),
                ) {
                    if (arcT !in 0f..1f) MoonPhaseIcon(illumination.phase, southern, size = 20.sd(scale))
                    Text(
                        text = phaseNames[Moon.phaseIndex(illumination.phase)],
                        fontSize = 12f.s(scale),
                        lineHeight = 14f.s(scale),
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalDisplayFont.current,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    )
                }
            }
            nextRise?.let { RisesIn((it - now) / 1000, localizeDigits) }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(R.string.detail_moonrise to today.rise, R.string.detail_moonset to today.set).forEachIndexed { i, (label, time) ->
                    if (i == 1) Spacer(modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = if (i == 0) Alignment.Start else Alignment.End) {
                        Text(
                            text = stringResource(label),
                            fontSize = 11f.s(scale),
                            fontFamily = bodyFont,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        )
                        Text(
                            text = time?.let { localizeDigits(timeFormat.format(Date(it))) } ?: "--",
                            fontSize = 15f.s(scale),
                            fontWeight = FontWeight.Bold,
                            fontFamily = LocalDisplayFont.current,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            // The next new or full moon: the name at the start, the date at the end
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = phaseNames[nextMoon.second],
                    fontSize = 11f.s(scale),
                    fontFamily = bodyFont,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                )
                Text(
                    text = localizeDigits(dayMonthFormat.format(Date(nextMoon.first))),
                    fontSize = 13f.s(scale),
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            // The direction as a labelled value, like the times
            val az = position.azimuth.roundToInt() % 360
            // At the start, as on the web
            Box(Modifier.fillMaxWidth()) {
                LabeledValue(stringResource(R.string.detail_azimuth), localizeDigits("${directions[((az * 16 + 180) / 360) % 16]} (%d°)".format(Locale.US, az)))
            }
        }
    }
}

/** Draws [header] over [content] with the app footer. Recycles the software inputs: do not use them after. */
internal suspend fun combineBitmaps(header: Bitmap, content: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    // Hardware bitmaps can't be drawn onto a software canvas; copy only those, then recycle the copies.
    val h = softwareBitmap(header)
    val c = softwareBitmap(content)
    val padding = 24
    // App name, version and site under the content, small and faint
    val density = android.content.res.Resources.getSystem().displayMetrics.density
    val footerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(64, 255, 255, 255)
        textSize = 10 * density
        textAlign = android.graphics.Paint.Align.CENTER
    }
    val lineHeight = footerPaint.fontSpacing
    val footerLines = listOf("maripànaTokana v${BuildConfig.VERSION_NAME}", "https://maripana.njarasoa.org")
    val width = maxOf(h.width, c.width) + padding * 2
    val height = h.height + padding + c.height + padding * 2 + (lineHeight * footerLines.size).toInt()
    val result = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(DarkNavyColorInt)
    canvas.drawBitmap(h, padding.toFloat(), padding.toFloat(), null)
    canvas.drawBitmap(c, padding.toFloat(), (h.height + padding * 2).toFloat(), null)
    val footerTop = h.height + padding * 2 + c.height + padding / 2f
    footerLines.forEachIndexed { i, line ->
        canvas.drawText(line, width / 2f, footerTop + lineHeight * i - footerPaint.ascent(), footerPaint)
    }
    // The callers make the inputs only for this image. Recycle the software copies and the software inputs;
    // hardware inputs are left to the garbage collector.
    h.recycle()
    c.recycle()
    result
}

private fun softwareBitmap(source: Bitmap): Bitmap =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else source

internal suspend fun shareCardBitmap(context: android.content.Context, bitmap: Bitmap) {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_images").also { it.mkdirs() }
        // Prune stale files only; a share target may still be reading a recent one.
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        val file = File(dir, "weather_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // PNG's "eXIf" chunk carries EXIF just like JPEG does; ExifInterface writes it directly.
        val exifDateTime = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date())
        val exif = ExifInterface(file.absolutePath)
        exif.setAttribute(ExifInterface.TAG_DATETIME, exifDateTime)
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDateTime)
        exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, exifDateTime)
        exif.saveAttributes()

        bitmap.recycle()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        // ClipData lets the read grant reach the chooser itself, so it can show the preview
        clipData = android.content.ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

/** True when the place's UTC offset differs from the device's offset now. */
internal fun isRemoteTimezone(utcOffsetSeconds: Int): Boolean {
    val deviceOffsetMs = TimeZone.getDefault().getOffset(System.currentTimeMillis())
    return deviceOffsetMs != utcOffsetSeconds * 1000
}

/** The current time at the place, with the weekday when its date differs from the device's date. */
internal fun formatLocationCurrentTime(utcOffsetSeconds: Int, locale: Locale, uses24: Boolean): String {
    val utcNow = System.currentTimeMillis()
    val locationMs = utcNow + utcOffsetSeconds * 1000L

    val deviceDate = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getDefault() }.format(Date(utcNow))
    val locationDate = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(locationMs))

    // Weekday and time when the dates differ, for example "Mon, 14:30" or "Mon, 2:30 PM"
    val pattern = if (deviceDate != locationDate) "EEE, ${clockPattern(uses24)}" else clockPattern(uses24)
    val format = clockFormat(pattern, locale)
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(locationMs))
}

/** [epochMillis] as an hour label in the device's time zone: the minutes stay when the device is at a :30 or :45 offset. */
internal fun formatHourInDeviceTime(epochMillis: Long, uses24: Boolean, locale: Locale): String {
    val minute = Math.floorMod((epochMillis + TimeZone.getDefault().getOffset(epochMillis)) / 60_000L, 60L)
    // Default timezone for SimpleDateFormat is the device's local timezone
    return clockFormat(hourLabelPattern(uses24, minute == 0L), locale).format(Date(epochMillis))
}

internal fun buildLocationTimeZone(utcOffsetSeconds: Int): TimeZone {
    val sign = if (utcOffsetSeconds >= 0) "+" else "-"
    val absOffset = Math.abs(utcOffsetSeconds)
    val hh = absOffset / 3600
    val mm = (absOffset % 3600) / 60
    return TimeZone.getTimeZone(String.format(Locale.US, "GMT%s%02d:%02d", sign, hh, mm))
}

private fun formatDMS(value: Double, positive: String, negative: String): String {
    val direction = if (value >= 0) positive else negative
    val absolute = Math.abs(value)
    val degrees = absolute.toInt()
    val minutesTotal = (absolute - degrees) * 60
    val minutes = minutesTotal.toInt()
    val seconds = ((minutesTotal - minutes) * 60).toInt()
    return "%d\u00B0%02d'%02d\"%s".format(Locale.US, degrees, minutes, seconds, direction)
}

/** Grid icon beside the coordinates; tapping it shows the point's Plus Code (a grid cell) in a
 * tooltip, holding the icon or the code copies it. */
// Material's water-drop outline, drawn small in front of a chance of precipitation
private val RainDrop: ImageVector = ImageVector.Builder("RainDrop", 24.dp, 24.dp, 24f, 24f)
    .addPath(PathParser().parsePathString("M12 2c-5.33 4.55-8 8.48-8 11.8 0 4.98 3.8 8.2 8 8.2s8-3.22 8-8.2c0-3.32-2.67-7.25-8-11.8z").toNodes(), fill = SolidColor(Color.White))
    .build()

/** A forecast card's chance of precipitation, behind a raindrop; blank space when [show] is off or the chance is zero. */
@Composable
internal fun PrecipChance(
    percent: Int, show: Boolean, fontSize: TextUnit, fontFamily: FontFamily?, fontFeatures: String?, localizeDigits: (String) -> String,
    // "60% chance" in place of the bare "60%", where no column header tells what the percent is
    withLabel: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = with(LocalDensity.current) { (fontSize * 1.3f).toDp() }),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (show && percent > 0) {
            Icon(RainDrop, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(with(LocalDensity.current) { fontSize.toDp() * 0.85f }))
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = localizeDigits("%d%%".format(Locale.US, percent)).let { if (withLabel) stringResource(R.string.precip_chance, it) else it },
                fontSize = fontSize,
                fontFamily = fontFamily,
                color = SkyBlue,
                style = TextStyle(fontFeatureSettings = fontFeatures),
            )
        }
    }
}

/** "-18.8430, 49.1535": the form map apps and search fields accept. */
private fun formatDecimalCoordinates(lat: Double, lon: Double) = "%.4f, %.4f".format(Locale.US, lat, lon)

/** True when the place name is only coordinates, as when the name lookup failed. */
private fun isCoordinatesName(name: String) = Regex("""^-?\d+(\.\d+)?,\s*-?\d+(\.\d+)?$""").matches(name.trim())

/**
 * The grid icon in front of the second header line. A tap opens a menu of three lines: the place,
 * the coordinates and the Plus Code. A tap on a line opens the point in a map app; holding it copies it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocationDetails(
    place: String?,
    coordinates: String,
    coordinatesShown: String,
    plusCode: String,
    lat: Double,
    lon: Double,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val copiedMessage = stringResource(R.string.copied)
    val copyLabel = stringResource(R.string.copy)
    // A tap opens the point in a map app, but not in this app, which also accepts geo: links
    val openInMap = {
        val geo = Intent(Intent.ACTION_VIEW, "geo:$lat,$lon?q=$lat,$lon".toUri())
        val self = arrayOf(android.content.ComponentName(context, MainActivity::class.java))
        context.startActivity(Intent.createChooser(geo, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, self))
    }
    val copy = { text: String ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText(text, text))
        // Android 13+ confirms clipboard writes itself
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            android.widget.Toast.makeText(context, copiedMessage, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    var open by remember { mutableStateOf(false) }
    // One line of the menu: a tap opens the map, holding it copies the value
    @Composable
    fun DetailRow(icon: @Composable () -> Unit, shown: String, value: String, ltr: Boolean) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .heightIn(min = 36.dp)
                .combinedClickable(
                    role = Role.Button,
                    onClick = { open = false; openInMap() },
                    onLongClick = { copy(value) },
                    onLongClickLabel = copyLabel,
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            icon()
            Text(
                shown,
                fontSize = 13.sp,
                fontFamily = LocalBodyFont.current,
                color = Color(0xFF1C1B1F),
                style = LocalTextStyle.current.copy(textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content),
            )
        }
    }
    // A light card, so it stands out from the dark screen
    val iconTint = Color(0xFF1C1B1F).copy(alpha = 0.55f)
    val divider = Color(0xFF1C1B1F).copy(alpha = 0.1f)
    Box(modifier = modifier) {
        TouchTarget(Modifier.clip(CircleShape).clickable(role = Role.Button) { open = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_grid),
                contentDescription = stringResource(R.string.cd_location_details),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier
                    .padding(end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .size(16.dp),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Color(0xFFF3F1F7),
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 8.dp,
        ) {
            place?.let {
                DetailRow({ Icon(Icons.Default.LocationOn, null, tint = iconTint, modifier = Modifier.size(14.dp)) }, it, it, ltr = false)
                HorizontalDivider(color = divider)
            }
            DetailRow({ Icon(painterResource(R.drawable.ic_my_location), null, tint = iconTint, modifier = Modifier.size(14.dp)) }, coordinatesShown, coordinates, ltr = true)
            HorizontalDivider(color = divider)
            DetailRow({ Icon(painterResource(R.drawable.ic_grid), null, tint = iconTint, modifier = Modifier.size(14.dp)) }, "Plus Code  $plusCode", plusCode, ltr = true)
        }
    }
}
