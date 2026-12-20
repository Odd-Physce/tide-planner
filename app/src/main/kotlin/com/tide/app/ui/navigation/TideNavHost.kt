package com.tide.app.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tide.app.R
import com.tide.app.core.designsystem.FrostedIconButton
import com.tide.app.core.designsystem.MonochromeTaskRow
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelSheet
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.PixelSnackbar
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.ui.capture.BottomQuickCaptureStack
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.time.DateTimeFormatters
import com.tide.app.auth.ProfileScreen
import com.tide.app.reminders.RemindersDiagnosticsScreen
import com.tide.app.reminders.ReminderScheduler
import com.tide.app.ui.calendar.CalendarScreen
import com.tide.app.ui.calendar.CalendarViewModel
import com.tide.app.ui.editor.ItemEditSheet
import com.tide.app.ui.notes.NoteEditorScreen
import com.tide.app.ui.notes.NotesScreen
import com.tide.app.ui.notes.NotesViewModel
import com.tide.app.ui.settings.SettingsScreen
import com.tide.app.ui.settings.SettingsViewModel
import com.tide.app.ui.tasks.ListDetailScreen
import com.tide.app.ui.tasks.SPECIAL_LIST_INBOX
import com.tide.app.ui.tasks.TasksHomeScreen
import com.tide.app.ui.tasks.TasksViewModel
import com.tide.app.ui.week.WEEK_CENTER_PAGE
import com.tide.app.ui.week.WEEK_TOTAL_PAGES
import com.tide.app.ui.week.WeekScreen
import com.tide.app.ui.week.WeekViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class MainSection(val label: String) {
    WEEK("Week"),
    TASKS("Tasks"),
    CALENDAR("Calendar"),
    NOTES("Notes"),
}

object TideRoutes {
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val REMINDERS_DIAGNOSTICS = "reminders_diagnostics"
    const val LIST_DETAIL = "list_detail/{listId}"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    fun listDetail(listId: Long) = "list_detail/$listId"
    fun noteEditor(noteId: Long) = "note_editor/$noteId"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TideAppShell(
    widthSizeClass: WindowWidthSizeClass,
    initialOpenDate: LocalDate? = null,
    initialOpenCapture: Boolean = false,
    onConsumeLaunchIntent: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    val colors = TideThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val weekViewModel: WeekViewModel = hiltViewModel()
    val tasksViewModel: TasksViewModel = hiltViewModel()
    val calendarViewModel: CalendarViewModel = hiltViewModel()
    val notesViewModel: NotesViewModel = hiltViewModel()
    val settingsViewModel: SettingsViewModel = hiltViewModel()

    val weekState by weekViewModel.uiState.collectAsStateWithLifecycle()
    val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
    val calendarState by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val notesState by notesViewModel.uiState.collectAsStateWithLifecycle()

    var currentSectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentSection = MainSection.entries[currentSectionIndex]

    var showWeekPicker by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TideItem?>(null) }

    val weekPagerState = rememberPagerState(
        initialPage = WEEK_CENTER_PAGE,
        pageCount = { WEEK_TOTAL_PAGES },
    )

    val isMedium = widthSizeClass == WindowWidthSizeClass.Medium
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded
    val horizontalMargin = TideSpacing.horizontalMargin(widthSizeClass != WindowWidthSizeClass.Compact)

    LaunchedEffect(initialOpenDate, initialOpenCapture) {
        if (initialOpenDate != null) {
            currentSectionIndex = 0
            val targetWeekStart = DateTimeFormatters.startOfWeek(initialOpenDate, weekState.weekStartDay)
            val weeksDiff = ChronoUnit.WEEKS.between(weekState.currentWeekStart, targetWeekStart).toInt()
            weekPagerState.scrollToPage((WEEK_CENTER_PAGE + weeksDiff).coerceIn(0, WEEK_TOTAL_PAGES - 1))
            weekViewModel.selectAndExpand(initialOpenDate)
            onConsumeLaunchIntent()
        } else if (initialOpenCapture) {
            editingItem = TideItem(title = "", dueDate = weekState.today, isAllDay = true)
            onConsumeLaunchIntent()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.exportBackup(uri) { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short) }
            }
        }
    }

    fun showUndoSnackbar(message: String, onUndo: () -> Unit) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    fun jumpToWeekOfDate(date: LocalDate) {
        currentSectionIndex = 0
        val targetStart = DateTimeFormatters.startOfWeek(date, weekState.weekStartDay)
        val delta = ChronoUnit.WEEKS.between(weekState.currentWeekStart, targetStart).toInt()
        weekViewModel.selectAndExpand(date)
        scope.launch {
            weekPagerState.animateScrollToPage((WEEK_CENTER_PAGE + delta).coerceIn(0, WEEK_TOTAL_PAGES - 1))
        }
    }

    val visibleWeekStart = weekState.currentWeekStart.plusWeeks((weekPagerState.currentPage - WEEK_CENTER_PAGE).toLong())
    val visibleWeekNumber = weekState.weekNumberFor(visibleWeekStart)
    val visibleWeekRange = DateTimeFormatters.formatWeekRange(visibleWeekStart)

    val topTitle = when (currentSection) {
        MainSection.WEEK -> "Week $visibleWeekNumber"
        MainSection.TASKS -> "Tasks"
        MainSection.CALENDAR -> "Calendar"
        MainSection.NOTES -> "Notes"
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val isOnMain = backStackEntry?.destination?.route == TideRoutes.MAIN || backStackEntry == null

    NavHost(
        navController = navController,
        startDestination = TideRoutes.MAIN,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable(TideRoutes.MAIN) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val constrainedModifier = if (isMedium) {
                        Modifier.widthIn(max = TideSpacing.maxCenteredWidth).fillMaxSize()
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Scaffold(
                        modifier = constrainedModifier,
                        containerColor = colors.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            // REAL 56dp + statusBars + displayCutout top bar (NEVER draws under status bar!)
                            val topInsets = WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.background)
                                    .windowInsetsPadding(topInsets),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = TideSpacing.topBarHeight)
                                        .padding(horizontal = horizontalMargin),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(
                                                enabled = currentSection == MainSection.WEEK,
                                                role = Role.Button,
                                            ) { showWeekPicker = true }
                                            .semantics {
                                                if (currentSection == MainSection.WEEK) {
                                                    contentDescription = "Open week picker"
                                                }
                                            }
                                            .padding(vertical = TideSpacing.s8),
                                    ) {
                                        Text(
                                            text = topTitle,
                                            style = MaterialTheme.typography.displaySmall,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (currentSection == MainSection.WEEK) {
                                            Text(
                                                text = visibleWeekRange,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    Box {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (currentSection == MainSection.NOTES) {
                                                FrostedIconButton(
                                                    iconRes = R.drawable.ic_tide_plus,
                                                    pixelIcon = PixelIconName.PLUS,
                                                    contentDescription = "New note",
                                                    onClick = { navController.navigate(TideRoutes.noteEditor(0L)) },
                                                )
                                            }
                                            FrostedIconButton(
                                                iconRes = R.drawable.ic_tide_more,
                                                pixelIcon = PixelIconName.MORE,
                                                contentDescription = stringResource(R.string.cd_more_options),
                                                onClick = { showOverflowMenu = true },
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showOverflowMenu,
                                            onDismissRequest = { showOverflowMenu = false },
                                            containerColor = colors.surface,
                                            shape = PixelSmallShape,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Search", color = colors.ink) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showSearchDialog = true
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Settings", color = colors.ink) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    navController.navigate(TideRoutes.SETTINGS)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Export", color = colors.ink) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    exportLauncher.launch("tide-backup-${LocalDate.now()}.json")
                                                },
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                            }
                        },
                        snackbarHost = {
                            SnackbarHost(snackbarHostState) { data ->
                                PixelSnackbar(snackbarData = data)
                            }
                        },
                        bottomBar = {
                            BottomQuickCaptureStack(
                                navLabels = MainSection.entries.map { it.label },
                                selectedNavIndex = currentSectionIndex,
                                onSelectNav = { currentSectionIndex = it },
                                onLongPressWeek = {
                                    currentSectionIndex = 0
                                    weekViewModel.selectAndExpand(weekState.today)
                                    scope.launch { weekPagerState.animateScrollToPage(WEEK_CENTER_PAGE) }
                                },
                                showCaptureField = currentSection != MainSection.NOTES,
                                timeFormatPref = weekState.settings.timeFormat,
                                horizontalMargin = horizontalMargin,
                                onCommitItems = { newItems ->
                                    weekViewModel.saveItemsWithIds(newItems) { savedIds ->
                                        val first = newItems.first()
                                        val label = if (newItems.size > 1) {
                                            "Added ${newItems.size} items"
                                        } else {
                                            val datePart = first.dueDate?.let {
                                                DateTimeFormatters.formatDayRowCompact(it)
                                            } ?: "Inbox"
                                            "Added to $datePart"
                                        }
                                        showUndoSnackbar(label) {
                                            weekViewModel.softDeleteIds(savedIds)
                                        }
                                    }
                                },
                                onCommitNote = { note ->
                                    notesViewModel.saveNote(note)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Saved note", duration = SnackbarDuration.Short)
                                    }
                                },
                                onOpenFullEditor = { draftItem -> editingItem = draftItem },
                            )
                        },
                    ) { innerPadding ->
                        val listContentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding() + TideSpacing.s16,
                        )
                        AnimatedContent(
                            targetState = currentSection,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "mainSection",
                            modifier = Modifier.fillMaxSize(),
                        ) { section ->
                            when (section) {
                                MainSection.WEEK -> WeekScreen(
                                    state = weekState,
                                    pagerState = weekPagerState,
                                    contentPadding = listContentPadding,
                                    horizontalMargin = horizontalMargin,
                                    onToggleDay = weekViewModel::toggleDay,
                                    onToggleComplete = weekViewModel::toggleComplete,
                                    onEditItem = { editingItem = it },
                                    onCommitInlineItem = weekViewModel::saveItem,
                                    onCommitInlineNote = weekViewModel::saveNote,
                                    onRescheduleItem = weekViewModel::rescheduleItem,
                                    onDeleteItem = { item ->
                                        weekViewModel.deleteItem(item) { id ->
                                            showUndoSnackbar("Deleted \"${item.title}\"") {
                                                weekViewModel.restoreItem(id)
                                            }
                                        }
                                    },
                                    onOpenNote = { id -> navController.navigate(TideRoutes.noteEditor(id)) },
                                )

                                MainSection.TASKS -> TasksHomeScreen(
                                    state = tasksState,
                                    contentPadding = listContentPadding,
                                    horizontalMargin = horizontalMargin,
                                    onOpenList = { listId -> navController.navigate(TideRoutes.listDetail(listId)) },
                                    onCreateList = { name ->
                                        tasksViewModel.createList(name) { err ->
                                            scope.launch { snackbarHostState.showSnackbar(err) }
                                        }
                                    },
                                )

                                MainSection.CALENDAR -> CalendarScreen(
                                    state = calendarState,
                                    contentPadding = listContentPadding,
                                    horizontalMargin = horizontalMargin,
                                    onSetMode = calendarViewModel::setMode,
                                    onStepMonth = calendarViewModel::stepMonth,
                                    onOpenDateInWeek = ::jumpToWeekOfDate,
                                    onSlotTap = { date, hour ->
                                        editingItem = TideItem(
                                            title = "",
                                            dueDate = date,
                                            dueTime = LocalTime.of(hour, 0),
                                            isAllDay = false,
                                        )
                                    },
                                    onEditItem = { editingItem = it },
                                )

                                MainSection.NOTES -> NotesScreen(
                                    contentPadding = listContentPadding,
                                    horizontalMargin = horizontalMargin,
                                    onOpenNote = { id -> navController.navigate(TideRoutes.noteEditor(id)) },
                                    onShowUndoSnackbar = ::showUndoSnackbar,
                                    viewModel = notesViewModel,
                                )
                            }
                        }
                    }
                }

                // Expanded (tablet / desktop / Chromebook) two-pane editor on the right
                if (isExpanded && isOnMain) {
                    VerticalDivider(color = colors.hairline)
                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxHeight()
                            .background(colors.surface)
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center,
                    ) {
                        val item = editingItem
                        if (item != null) {
                            ItemEditSheet(
                                initialItem = item,
                                availableLists = weekState.lists,
                                timeFormatPref = weekState.settings.timeFormat,
                                isInlinePane = true,
                                onDismiss = { editingItem = null },
                                onSave = weekViewModel::saveItem,
                                onDelete = { deleted ->
                                    weekViewModel.deleteItem(deleted) { id ->
                                        showUndoSnackbar("Deleted \"${deleted.title}\"") {
                                            weekViewModel.restoreItem(id)
                                        }
                                    }
                                },
                            )
                        } else {
                            Text(
                                text = "Select a reminder to edit, or tap + to add one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
            }
        }

        composable(
            route = TideRoutes.LIST_DETAIL,
            arguments = listOf(navArgument("listId") { type = NavType.LongType }),
        ) { entry ->
            val listId = entry.arguments?.getLong("listId") ?: SPECIAL_LIST_INBOX
            ListDetailScreen(
                listId = listId,
                state = tasksState,
                horizontalMargin = horizontalMargin,
                onBack = { navController.popBackStack() },
                onToggleComplete = tasksViewModel::toggleComplete,
                onEditItem = { editingItem = it },
                onCommitItem = tasksViewModel::saveItem,
                onCommitNote = tasksViewModel::saveNote,
                onRenameList = tasksViewModel::renameList,
                onDeleteList = { id -> tasksViewModel.deleteList(id) },
                onClearCompleted = {
                    if (listId == -2L) {
                        tasksViewModel.clearAllCompleted { ids ->
                            showUndoSnackbar("Cleared ${ids.size} completed") {
                                tasksViewModel.restoreDeletedBatch(ids)
                            }
                        }
                    } else {
                        tasksViewModel.clearCompletedInList(if (listId == SPECIAL_LIST_INBOX) null else listId) { ids ->
                            showUndoSnackbar("Cleared ${ids.size} completed") {
                                tasksViewModel.restoreDeletedBatch(ids)
                            }
                        }
                    }
                },
            )
        }

        composable(TideRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenAccount = { navController.navigate(TideRoutes.PROFILE) },
                onOpenDiagnostics = { navController.navigate(TideRoutes.REMINDERS_DIAGNOSTICS) },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short) }
                },
            )
        }

        composable(TideRoutes.PROFILE) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short) }
                },
            )
        }

        composable(TideRoutes.REMINDERS_DIAGNOSTICS) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            RemindersDiagnosticsScreen(
                onBack = { navController.popBackStack() },
                onScheduleTest = { secs -> ReminderScheduler(ctx).scheduleTestReminder(secs) },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short) }
                },
            )
        }

        composable(
            route = TideRoutes.NOTE_EDITOR,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
        ) {
            NoteEditorScreen(
                onBack = { navController.popBackStack() },
                onDeleted = { _ ->
                    scope.launch { snackbarHostState.showSnackbar("Note deleted", duration = SnackbarDuration.Short) }
                },
            )
        }
    }

    // Modal edit sheet on Compact & Medium
    if (!isExpanded && editingItem != null) {
        ItemEditSheet(
            initialItem = editingItem!!,
            availableLists = weekState.lists,
            timeFormatPref = weekState.settings.timeFormat,
            onDismiss = { editingItem = null },
            onSave = weekViewModel::saveItem,
            onDelete = { item ->
                weekViewModel.deleteItem(item) { id ->
                    showUndoSnackbar("Deleted \"${item.title}\"") {
                        weekViewModel.restoreItem(id)
                    }
                }
            },
        )
    }

    // Compact Week Picker PixelSheet opened by tapping the Week header title
    if (showWeekPicker) {
        PixelSheet(onDismissRequest = { showWeekPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TideSpacing.s24, vertical = TideSpacing.s12),
            ) {
                Text(
                    text = "Jump to week",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    modifier = Modifier.padding(bottom = TideSpacing.s8),
                )
                HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                for (offset in -2..5) {
                    val start = weekState.currentWeekStart.plusWeeks(offset.toLong())
                    val wk = weekState.weekNumberFor(start)
                    val isCurrent = offset == 0
                    val isVisible = start == visibleWeekStart
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TideSpacing.minRowHeight)
                            .clickable {
                                showWeekPicker = false
                                scope.launch {
                                    weekPagerState.animateScrollToPage(
                                        (WEEK_CENTER_PAGE + offset).coerceIn(0, WEEK_TOTAL_PAGES - 1)
                                    )
                                }
                            }
                            .padding(vertical = TideSpacing.s12),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isCurrent) "Week $wk  (This week)" else "Week $wk",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isVisible) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isVisible) colors.accent else colors.ink,
                        )
                        Text(
                            text = DateTimeFormatters.formatWeekRange(start),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                    HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                }
                Spacer(modifier = Modifier.heightIn(min = TideSpacing.s16))
            }
        }
    }

    if (showSearchDialog) {
        SearchOverlayDialog(
            items = weekState.allItems,
            notes = notesState.notes,
            horizontalMargin = horizontalMargin,
            onDismiss = { showSearchDialog = false },
            onSelectItem = { item ->
                showSearchDialog = false
                editingItem = item
            },
            onSelectNote = { note ->
                showSearchDialog = false
                navController.navigate(TideRoutes.noteEditor(note.id))
            },
            onToggleItem = weekViewModel::toggleComplete,
        )
    }
}

@Composable
private fun SearchOverlayDialog(
    items: List<TideItem>,
    notes: List<TideNote>,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    onDismiss: () -> Unit,
    onSelectItem: (TideItem) -> Unit,
    onSelectNote: (TideNote) -> Unit,
    onToggleItem: (TideItem) -> Unit,
) {
    val colors = TideThemeTokens.colors
    var query by rememberSaveable { mutableStateOf("") }
    val matchingItems = remember(query, items) {
        if (query.isBlank()) emptyList()
        else items.filter { it.title.contains(query, ignoreCase = true) || it.notes.contains(query, ignoreCase = true) }
    }
    val matchingNotes = remember(query, notes) {
        if (query.isBlank()) emptyList()
        else notes.filter { it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TideSpacing.topBarHeight)
                    .padding(horizontal = TideSpacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TideBackIcon(onClick = onDismiss)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.weight(1f).padding(horizontal = TideSpacing.s8),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("Search reminders and notes", style = MaterialTheme.typography.titleMedium, color = colors.ghostText)
                        }
                        inner()
                    },
                )
            }
            HorizontalDivider(color = colors.hairline)

            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (matchingItems.isNotEmpty()) {
                    item(key = "s_items_hdr") {
                        Text(
                            text = "Reminders",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                        )
                    }
                    items(matchingItems, key = { "si_${it.id}" }) { item ->
                        MonochromeTaskRow(
                            title = item.title,
                            checked = item.completed,
                            onToggle = { onToggleItem(item) },
                            onClick = { onSelectItem(item) },
                            horizontalMargin = horizontalMargin,
                            subtitleParts = listOfNotNull(item.dueDate?.let { DateTimeFormatters.formatCompactDueDate(it) }),
                            priority = item.priority,
                        )
                    }
                }
                if (matchingNotes.isNotEmpty()) {
                    item(key = "s_notes_hdr") {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                        )
                    }
                    items(matchingNotes, key = { "sn_${it.id}" }) { note ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.background)
                                .clickable { onSelectNote(note) }
                                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
                        ) {
                            Text(
                                text = note.title.ifBlank { "Untitled" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (note.body.isNotBlank()) {
                                Text(
                                    text = note.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        HorizontalDivider(color = colors.hairline)
                    }
                }
            }
        }
    }
}
