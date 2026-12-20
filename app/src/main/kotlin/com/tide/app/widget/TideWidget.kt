package com.tide.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.text.FontFamily
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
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
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tide.app.MainActivity
import com.tide.app.core.designsystem.ThemeMode
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.time.DateTimeFormatters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

const val EXTRA_OPEN_DATE_ISO = "com.tide.app.EXTRA_OPEN_DATE_ISO"
const val EXTRA_OPEN_CAPTURE = "com.tide.app.EXTRA_OPEN_CAPTURE"
const val EXTRA_OPEN_NOTE_ID = "com.tide.app.EXTRA_OPEN_NOTE_ID"

private val ItemIdKey = ActionParameters.Key<Long>("item_id")

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TideWidgetEntryPoint {
    fun itemRepository(): com.tide.app.data.repository.ItemRepository
    fun noteRepository(): com.tide.app.data.repository.NoteRepository
}

@Singleton
class TideWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun requestUpdate() {
        scope.launch { updateAllNow() }
    }

    suspend fun updateAllNow() {
        runCatching { TideWidget().updateAll(context) }
        runCatching { TideTodayWidget().updateAll(context) }
        runCatching { TideNextUpWidget().updateAll(context) }
        runCatching { TideAddWidget().updateAll(context) }
        runCatching { TideCalendarMiniWidget().updateAll(context) }
        runCatching { TideNotesWidget().updateAll(context) }
    }
}

class ToggleWidgetItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val itemId = parameters[ItemIdKey] ?: return
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val item = ep.itemRepository().getById(itemId) ?: return
        ep.itemRepository().toggleComplete(item)
        // toggleComplete cancels stale alarm & triggers TideWidgetUpdater.requestUpdate()
        TideTodayWidget().update(context, glanceId)
        TideWidget().updateAll(context)
        TideNextUpWidget().updateAll(context)
        TideCalendarMiniWidget().updateAll(context)
    }
}

private data class WidgetPalette(
    val bg: ColorProvider,
    val ink: ColorProvider,
    val secondary: ColorProvider,
    val hairline: ColorProvider,
    val accent: ColorProvider,
    val onAccent: ColorProvider,
    val bgArgb: Int,
    val inkArgb: Int,
    val accentArgb: Int,
    val borderArgb: Int,
)

// Soft Pixel Periwinkle palette tokens for Glance widgets (no dynamic color)
private fun widgetPaletteFor(mode: ThemeMode): WidgetPalette = when (mode) {
    ThemeMode.LIGHT -> WidgetPalette(
        bg = ColorProvider(Color(0xFFFFFFFF)),
        ink = ColorProvider(Color(0xFF1B1A2E)),
        secondary = ColorProvider(Color(0xFF565470)),
        hairline = ColorProvider(Color(0xFFD5D3E6)),
        accent = ColorProvider(Color(0xFF5B63E6)),
        onAccent = ColorProvider(Color(0xFFFFFFFF)),
        bgArgb = 0xFFFFFFFF.toInt(),
        inkArgb = 0xFF1B1A2E.toInt(),
        accentArgb = 0xFF5B63E6.toInt(),
        borderArgb = 0xFF1B1A2E.toInt(),
    )
    ThemeMode.DARK -> WidgetPalette(
        bg = ColorProvider(Color(0xFF181729)),
        ink = ColorProvider(Color(0xFFECEBFA)),
        secondary = ColorProvider(Color(0xFFA7A5C4)),
        hairline = ColorProvider(Color(0xFF343252)),
        accent = ColorProvider(Color(0xFF9AA2FF)),
        onAccent = ColorProvider(Color(0xFF0F0E1A)),
        bgArgb = 0xFF181729.toInt(),
        inkArgb = 0xFFECEBFA.toInt(),
        accentArgb = 0xFF9AA2FF.toInt(),
        borderArgb = 0xFFECEBFA.toInt(),
    )
    ThemeMode.SYSTEM -> WidgetPalette(
        bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF181729)),
        ink = ColorProvider(day = Color(0xFF1B1A2E), night = Color(0xFFECEBFA)),
        secondary = ColorProvider(day = Color(0xFF565470), night = Color(0xFFA7A5C4)),
        hairline = ColorProvider(day = Color(0xFFD5D3E6), night = Color(0xFF343252)),
        accent = ColorProvider(day = Color(0xFF5B63E6), night = Color(0xFF9AA2FF)),
        onAccent = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0F0E1A)),
        bgArgb = 0xFFFFFFFF.toInt(),
        inkArgb = 0xFF1B1A2E.toInt(),
        accentArgb = 0xFF5B63E6.toInt(),
        borderArgb = 0xFF1B1A2E.toInt(),
    )
}

@Composable
private fun PixelWidgetTitle(
    context: Context,
    text: String,
    p: WidgetPalette,
    sizeSp: Float = 14f,
    useAccent: Boolean = false,
) {
    val bmp = PixelWidgetBitmaps.renderPixelText(
        context = context,
        text = text,
        colorArgb = if (useAccent) p.accentArgb else p.inkArgb,
        textSizeSp = sizeSp,
    )
    if (bmp != null) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = text,
            modifier = GlanceModifier.height((sizeSp + 4f).dp),
        )
    } else {
        Text(
            text = text,
            style = TextStyle(
                color = if (useAccent) p.accent else p.ink,
                fontSize = sizeSp.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            ),
            maxLines = 1,
        )
    }
}

private fun loadConfig(context: Context, id: GlanceId): WidgetConfig = runCatching {
    val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
    WidgetConfigStore.load(context, widgetId)
}.getOrDefault(WidgetConfig())

private fun openDateIntent(context: Context, date: LocalDate) =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_DATE_ISO, date.toString())
    }

// ---------------------------------------------------------------------------
// 1. WEEK CARDS WIDGET (2x3 and 4x2)
// ---------------------------------------------------------------------------
class TideWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(180.dp, 220.dp), DpSize(280.dp, 150.dp))
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cfg = loadConfig(context, id)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val today = LocalDate.now()
        val weekStart = DateTimeFormatters.startOfWeek(today, DayOfWeek.MONDAY)
        val items = ep.itemRepository().getBetweenDatesSnapshot(weekStart, weekStart.plusDays(6))
            .filter { (cfg.showCompleted || !it.completed) && (cfg.listId == null || it.listId == cfg.listId) }
        val byDate = items.groupBy { it.dueDate!! }
        val p = widgetPaletteFor(cfg.themeMode)

        provideContent {
            val weekend = byDate[weekStart.plusDays(5)].orEmpty() + byDate[weekStart.plusDays(6)].orEmpty()
            Column(modifier = GlanceModifier.fillMaxSize().padding(4.dp)) {
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    WeekDayCard(context, "Mon", weekStart, byDate[weekStart].orEmpty(), p, GlanceModifier.defaultWeight())
                    Spacer(GlanceModifier.width(6.dp))
                    WeekDayCard(context, "Tue", weekStart.plusDays(1), byDate[weekStart.plusDays(1)].orEmpty(), p, GlanceModifier.defaultWeight())
                }
                Spacer(GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    WeekDayCard(context, "Wed", weekStart.plusDays(2), byDate[weekStart.plusDays(2)].orEmpty(), p, GlanceModifier.defaultWeight())
                    Spacer(GlanceModifier.width(6.dp))
                    WeekDayCard(context, "Thu", weekStart.plusDays(3), byDate[weekStart.plusDays(3)].orEmpty(), p, GlanceModifier.defaultWeight())
                }
                Spacer(GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    WeekDayCard(context, "Fri", weekStart.plusDays(4), byDate[weekStart.plusDays(4)].orEmpty(), p, GlanceModifier.defaultWeight())
                    Spacer(GlanceModifier.width(6.dp))
                    WeekDayCard(context, "Sat & Sun", weekStart.plusDays(5), weekend, p, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun WeekDayCard(
    context: Context,
    label: String,
    date: LocalDate,
    items: List<TideItem>,
    p: WidgetPalette,
    modifier: GlanceModifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                ImageProvider(
                    PixelWidgetBitmaps.renderNotchedCard(
                        widthPx = 220,
                        heightPx = 120,
                        fillArgb = p.bgArgb,
                        borderArgb = p.borderArgb,
                        notchPx = 10,
                        borderPx = 4,
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(actionStartActivity(openDateIntent(context, date))),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PixelWidgetTitle(context, label, p, sizeSp = 12f)
            Spacer(GlanceModifier.defaultWeight())
            if (items.isNotEmpty()) {
                Text(
                    items.size.toString(),
                    style = TextStyle(color = p.secondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                )
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        if (items.isEmpty()) {
            Text(
                "nothing planned",
                style = TextStyle(color = p.secondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace),
            )
        } else {
            items.take(3).forEach { item ->
                Text(
                    "■ ${item.title}",
                    style = TextStyle(color = p.ink, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                    maxLines = 1,
                )
            }
            if (items.size > 3) {
                Text(
                    "+${items.size - 3} more",
                    style = TextStyle(color = p.secondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                )
            }
        }
    }
}

class TideWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideWidget()
}

// ---------------------------------------------------------------------------
// 2. TODAY WIDGET (2x2, 4x2, 4x4) with tappable checkboxes
// ---------------------------------------------------------------------------
class TideTodayWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(140.dp, 140.dp), DpSize(260.dp, 140.dp), DpSize(260.dp, 260.dp))
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cfg = loadConfig(context, id)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val today = LocalDate.now()
        val items = ep.itemRepository().getByDateSnapshot(today)
            .filter { (cfg.showCompleted || !it.completed) && (cfg.listId == null || it.listId == cfg.listId) }
        val p = widgetPaletteFor(cfg.themeMode)
        val header = DateTimeFormatters.formatDayRowCompact(today)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(
                            PixelWidgetBitmaps.renderNotchedCard(
                                widthPx = 320,
                                heightPx = 320,
                                fillArgb = p.bgArgb,
                                borderArgb = p.borderArgb,
                                notchPx = 12,
                                borderPx = 4,
                            )
                        )
                    )
                    .padding(14.dp),
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openDateIntent(context, today))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PixelWidgetTitle(context, header, p, sizeSp = 14f)
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        "${items.count { !it.completed }}",
                        style = TextStyle(
                            color = p.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                if (items.isEmpty()) {
                    Text(
                        "nothing planned",
                        style = TextStyle(color = p.secondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    )
                } else {
                    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                        items(items, itemId = { it.id }) { item ->
                            Row(
                                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Notched pixel square checkbox (2dp look, no circle)
                                Box(
                                    modifier = GlanceModifier
                                        .size(18.dp)
                                        .background(if (item.completed) p.accent else p.hairline)
                                        .clickable(actionRunCallback<ToggleWidgetItemAction>(actionParametersOf(ItemIdKey to item.id))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (item.completed) {
                                        Text("✓", style = TextStyle(color = p.onAccent, fontSize = 10.sp))
                                    }
                                }
                                Spacer(GlanceModifier.width(8.dp))
                                Text(
                                    text = item.title,
                                    style = TextStyle(
                                        color = if (item.completed) p.secondary else p.ink,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openDateIntent(context, today))),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class TideTodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideTodayWidget()
}

// ---------------------------------------------------------------------------
// 3. NEXT UP WIDGET (single next item in large type + check circle + time)
// ---------------------------------------------------------------------------
class TideNextUpWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cfg = loadConfig(context, id)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val today = LocalDate.now()
        val next = ep.itemRepository().getBetweenDatesSnapshot(today, today.plusDays(14))
            .firstOrNull { !it.completed && (cfg.listId == null || it.listId == cfg.listId) }
        val p = widgetPaletteFor(cfg.themeMode)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(
                            PixelWidgetBitmaps.renderNotchedCard(
                                widthPx = 280,
                                heightPx = 140,
                                fillArgb = p.bgArgb,
                                borderArgb = p.borderArgb,
                                notchPx = 10,
                                borderPx = 4,
                            )
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("NEXT UP", style = TextStyle(color = p.secondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace))
                Spacer(GlanceModifier.height(6.dp))
                if (next == null) {
                    Text("nothing planned", style = TextStyle(color = p.secondary, fontSize = 14.sp, fontFamily = FontFamily.Monospace))
                } else {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = GlanceModifier
                                .size(22.dp)
                                .background(p.hairline)
                                .clickable(actionRunCallback<ToggleWidgetItemAction>(actionParametersOf(ItemIdKey to next.id))),
                        ) {}
                        Spacer(GlanceModifier.width(10.dp))
                        Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openDateIntent(context, next.dueDate ?: today)))) {
                            PixelWidgetTitle(context, next.title, p, sizeSp = 16f)
                            val sub = listOfNotNull(
                                next.dueDate?.let { DateTimeFormatters.formatShortDate(it, today) },
                                next.dueTime?.let { DateTimeFormatters.formatCompactTime(it, false) },
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(sub, style = TextStyle(color = p.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }
        }
    }
}

class TideNextUpWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideNextUpWidget()
}

// ---------------------------------------------------------------------------
// 4. QUICK ADD WIDGET (pill opening straight to capture field)
// ---------------------------------------------------------------------------
class TideAddWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CAPTURE, true)
        }
        val p = widgetPaletteFor(ThemeMode.SYSTEM)
        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(
                            PixelWidgetBitmaps.renderNotchedCard(
                                widthPx = 220,
                                heightPx = 88,
                                fillArgb = p.accentArgb,
                                borderArgb = p.borderArgb,
                                notchPx = 10,
                                borderPx = 4,
                            )
                        )
                    )
                    .clickable(actionStartActivity(intent))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "> + ADD",
                    style = TextStyle(
                        color = p.onAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }
    }
}

class TideAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideAddWidget()
}

// ---------------------------------------------------------------------------
// 5. CALENDAR MINI WIDGET (current month grid, today highlighted, single dot)
// ---------------------------------------------------------------------------
class TideCalendarMiniWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cfg = loadConfig(context, id)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val datesWithItems = ep.itemRepository().getBetweenDatesSnapshot(ym.atDay(1), ym.atEndOfMonth())
            .filter { !it.completed && (cfg.listId == null || it.listId == cfg.listId) }
            .mapNotNull { it.dueDate }
            .toSet()
        val p = widgetPaletteFor(cfg.themeMode)

        provideContent {
            val firstDay = ym.atDay(1)
            val leadingBlanks = (7 + firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value) % 7
            val totalDays = ym.lengthOfMonth()
            val rows = ((leadingBlanks + totalDays + 6) / 7)

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(
                            PixelWidgetBitmaps.renderNotchedCard(
                                widthPx = 280,
                                heightPx = 280,
                                fillArgb = p.bgArgb,
                                borderArgb = p.borderArgb,
                                notchPx = 12,
                                borderPx = 4,
                            )
                        )
                    )
                    .padding(12.dp),
            ) {
                PixelWidgetTitle(context, DateTimeFormatters.formatMonthYear(ym), p, sizeSp = 13f)
                Spacer(GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(d, style = TextStyle(color = p.secondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace), modifier = GlanceModifier.defaultWeight())
                    }
                }
                for (r in 0 until rows) {
                    Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        for (c in 0..6) {
                            val dayNum = r * 7 + c - leadingBlanks + 1
                            if (dayNum in 1..totalDays) {
                                val date = ym.atDay(dayNum)
                                val isToday = date == today
                                val hasItem = date in datesWithItems
                                Column(
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .clickable(actionStartActivity(openDateIntent(context, date))),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = TextStyle(
                                            color = if (isToday) p.accent else p.ink,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (isToday || hasItem) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                    )
                                    if (hasItem) {
                                        Box(modifier = GlanceModifier.size(4.dp).background(p.accent)) {}
                                    }
                                }
                            } else {
                                Spacer(GlanceModifier.defaultWeight())
                            }
                        }
                    }
                }
            }
        }
    }
}

class TideCalendarMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideCalendarMiniWidget()
}

// ---------------------------------------------------------------------------
// 6. NOTES WIDGET (pinned notes, 1-3 depending on size)
// ---------------------------------------------------------------------------
class TideNotesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(160.dp, 120.dp), DpSize(240.dp, 180.dp))
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cfg = loadConfig(context, id)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, TideWidgetEntryPoint::class.java)
        val pinned = ep.noteRepository().getAllSnapshot()
            .sortedWith(compareByDescending<TideNote> { it.pinned }.thenByDescending { it.updatedAt })
            .take(3)
        val p = widgetPaletteFor(cfg.themeMode)

        provideContent {
            val size = LocalSize.current
            val count = if (size.height >= 160.dp) 3 else 1
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(
                            PixelWidgetBitmaps.renderNotchedCard(
                                widthPx = 280,
                                heightPx = 200,
                                fillArgb = p.bgArgb,
                                borderArgb = p.borderArgb,
                                notchPx = 10,
                                borderPx = 4,
                            )
                        )
                    )
                    .padding(14.dp),
            ) {
                PixelWidgetTitle(context, "NOTES", p, sizeSp = 13f)
                Spacer(GlanceModifier.height(6.dp))
                if (pinned.isEmpty()) {
                    Text("nothing planned", style = TextStyle(color = p.secondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace))
                } else {
                    pinned.take(count).forEach { note ->
                        val intent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(EXTRA_OPEN_NOTE_ID, note.id)
                        }
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(actionStartActivity(intent)),
                        ) {
                            Text(
                                note.title.ifBlank { "Untitled" },
                                style = TextStyle(color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                                maxLines = 1,
                            )
                            if (note.body.isNotBlank()) {
                                Text(
                                    note.body,
                                    style = TextStyle(color = p.secondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class TideNotesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TideNotesWidget()
}
