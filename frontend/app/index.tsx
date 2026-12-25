import { Ionicons } from "@expo/vector-icons";
import * as Haptics from "expo-haptics";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  ActivityIndicator,
  AppState,
  Platform,
  Pressable,
  ScrollView,
  Text,
  View,
} from "react-native";
import Animated, { FadeIn } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { PLANNER } from "@/constants/testIds";
import { CalendarPickerModal } from "@/src/components/CalendarPickerModal";
import { DaySection } from "@/src/components/DaySection";
import { MoveTaskSheet } from "@/src/components/MoveTaskSheet";
import { PlannerHeader } from "@/src/components/PlannerHeader";
import { SettingsSheet } from "@/src/components/SettingsSheet";
import { TaskEditorModal } from "@/src/components/TaskEditorModal";
import { ToastBar } from "@/src/components/ToastBar";
import {
  dateKey,
  getWeekDays,
  getWeekMonthLabel,
  getWeekStart,
  makeReminderIso,
  moveWeek,
  parseDateKey,
  sameDay,
} from "@/src/planner/date-utils";
import {
  cancelTaskReminder,
  getNotificationPermissionState,
  reconcileScheduledReminders,
  requestNotificationAccess,
  scheduleTaskReminder,
  type NotificationPermissionState,
} from "@/src/planner/notifications";
import {
  loadPlannerSettings,
  loadTasks,
  savePlannerSettings,
  saveTasks,
} from "@/src/planner/storage";
import {
  defaultPlannerSettings,
  makeId,
  type PlannerSettings,
  type Task,
  type TaskDraft,
} from "@/src/planner/types";
import { makeStyles, useTheme } from "@/src/theme";

type ToastState = {
  message: string;
  actionLabel?: string;
  undoTask?: Task;
};

const defaultPermission: NotificationPermissionState = {
  granted: false,
  canAskAgain: true,
  unsupported: Platform.OS === "web",
};

export default function Index() {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const [tasks, setTasks] = useState<Task[]>([]);
  const [settings, setSettings] = useState<PlannerSettings>(defaultPlannerSettings);
  const [permissionState, setPermissionState] =
    useState<NotificationPermissionState>(defaultPermission);
  const [weekAnchor, setWeekAnchor] = useState(() => new Date());
  const [editorVisible, setEditorVisible] = useState(false);
  const [settingsVisible, setSettingsVisible] = useState(false);
  const [calendarVisible, setCalendarVisible] = useState(false);
  const [moveVisible, setMoveVisible] = useState(false);
  const [editingTask, setEditingTask] = useState<Task | undefined>();
  const [taskForMove, setTaskForMove] = useState<Task | undefined>();
  const [editorDate, setEditorDate] = useState(() => new Date());
  const [loading, setLoading] = useState(true);
  const [toast, setToast] = useState<ToastState | null>(null);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const tasksRef = useRef<Task[]>([]);

  useEffect(() => {
    tasksRef.current = tasks;
  }, [tasks]);

  const clearToast = useCallback(() => {
    if (toastTimer.current) {
      clearTimeout(toastTimer.current);
      toastTimer.current = null;
    }
    setToast(null);
  }, []);

  const showToast = useCallback(
    (next: ToastState, durationMs = 4200) => {
      if (toastTimer.current) clearTimeout(toastTimer.current);
      setToast(next);
      toastTimer.current = setTimeout(() => {
        setToast(null);
        toastTimer.current = null;
      }, durationMs);
    },
    [],
  );

  useEffect(() => {
    return () => {
      if (toastTimer.current) clearTimeout(toastTimer.current);
    };
  }, []);

  const refreshPermissionState = useCallback(async () => {
    const status = await getNotificationPermissionState();
    setPermissionState(status);
    return status;
  }, []);

  useEffect(() => {
    let active = true;
    void Promise.all([
      loadTasks(),
      loadPlannerSettings(),
      getNotificationPermissionState(),
    ]).then(async ([savedTasks, savedSettings, permission]) => {
      if (!active) return;
      setSettings(savedSettings);
      setPermissionState(permission);
      setTasks(savedTasks);
      setLoading(false);

      if (Platform.OS !== "web" && permission.granted && savedTasks.length > 0) {
        const reconciled = await reconcileScheduledReminders(savedTasks);
        if (active && reconciled !== savedTasks) {
          setTasks(reconciled);
          await saveTasks(reconciled);
        }
      }
    });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    const subscription = AppState.addEventListener("change", (nextState) => {
      if (nextState !== "active") return;
      void refreshPermissionState().then(async (permission) => {
        if (Platform.OS !== "web" && permission.granted && tasksRef.current.length > 0) {
          const reconciled = await reconcileScheduledReminders(tasksRef.current);
          if (reconciled !== tasksRef.current) {
            setTasks(reconciled);
            await saveTasks(reconciled);
          }
        }
      });
    });
    return () => subscription.remove();
  }, [refreshPermissionState]);

  const weekDays = useMemo(
    () => getWeekDays(weekAnchor, settings.weekStartsOn),
    [settings.weekStartsOn, weekAnchor],
  );
  const weekStart = weekDays[0];
  const weekKey = dateKey(weekStart);
  const todayWeekStart = getWeekStart(new Date(), settings.weekStartsOn);
  const isCurrentWeek = sameDay(weekStart, todayWeekStart);
  const monthLabel = useMemo(() => getWeekMonthLabel(weekDays), [weekDays]);

  const weekDateKeys = useMemo(
    () => new Set(weekDays.map((day) => dateKey(day))),
    [weekDays],
  );

  const taskDateSet = useMemo(
    () => new Set(tasks.filter((task) => !task.completed).map((task) => task.date)),
    [tasks],
  );

  const weekTasks = useMemo(
    () => tasks.filter((task) => weekDateKeys.has(task.date)),
    [tasks, weekDateKeys],
  );

  const hasCompletedInWeek = useMemo(
    () => weekTasks.some((task) => task.completed),
    [weekTasks],
  );

  const updateSettings = async (next: PlannerSettings) => {
    setSettings(next);
    await savePlannerSettings(next);
  };

  const openNewTask = (date?: Date) => {
    const target = date ?? (isCurrentWeek ? new Date() : weekDays[0]);
    setEditingTask(undefined);
    setEditorDate(target);
    setEditorVisible(true);
  };

  const openEditTask = (task: Task) => {
    setEditingTask(task);
    setEditorDate(parseDateKey(task.date));
    setEditorVisible(true);
  };

  const saveTask = async (draft: TaskDraft) => {
    const reminderAt = makeReminderIso(draft.date, draft.reminderTime);
    if (draft.reminderTime && !reminderAt) {
      showToast({ message: "Use 24-hour time, for example 09:30." });
      return;
    }

    if (editingTask?.notificationId) {
      await cancelTaskReminder(editingTask.notificationId);
    }

    const now = new Date().toISOString();
    const baseTask: Task = editingTask
      ? {
          ...editingTask,
          title: draft.title,
          notes: draft.notes,
          date: draft.date,
          reminderAt,
          notificationId: undefined,
          updatedAt: now,
        }
      : {
          id: makeId(),
          title: draft.title,
          notes: draft.notes,
          date: draft.date,
          completed: false,
          reminderAt,
          createdAt: now,
          updatedAt: now,
        };

    let notificationId: string | undefined;
    let reminderDeniedNotice = false;

    if (baseTask.reminderAt && !baseTask.completed && Platform.OS !== "web") {
      const isFuture = new Date(baseTask.reminderAt).getTime() > Date.now();
      if (isFuture) {
        const permission = await requestNotificationAccess();
        setPermissionState(permission);
        if (permission.granted) {
          notificationId = await scheduleTaskReminder(baseTask);
        } else {
          reminderDeniedNotice = true;
        }
      }
    }

    const savedTask = { ...baseTask, notificationId };
    const nextTasks = editingTask
      ? tasks.map((task) => (task.id === editingTask.id ? savedTask : task))
      : [...tasks, savedTask];
    setTasks(nextTasks);
    await saveTasks(nextTasks);
    setEditorVisible(false);
    setEditingTask(undefined);
    await Haptics.selectionAsync().catch(() => undefined);

    if (reminderDeniedNotice) {
      showToast({
        message: "Task saved. Enable notifications in Settings for reminders.",
      });
    }
  };

  const toggleTask = async (task: Task) => {
    let notificationId = task.notificationId;
    if (task.completed && task.reminderAt) {
      notificationId = await scheduleTaskReminder({
        ...task,
        completed: false,
        notificationId: undefined,
      });
    } else if (!task.completed && task.notificationId) {
      await cancelTaskReminder(task.notificationId);
      notificationId = undefined;
    }

    const nextTasks = tasks.map((item) =>
      item.id === task.id
        ? {
            ...item,
            completed: !item.completed,
            notificationId,
            updatedAt: new Date().toISOString(),
          }
        : item,
    );
    setTasks(nextTasks);
    await saveTasks(nextTasks);
    await Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light).catch(() => undefined);
  };

  const deleteTask = async (task: Task) => {
    await cancelTaskReminder(task.notificationId);
    const nextTasks = tasks.filter((item) => item.id !== task.id);
    setTasks(nextTasks);
    await saveTasks(nextTasks);
    setEditorVisible(false);
    setEditingTask(undefined);
    setMoveVisible(false);
    setTaskForMove(undefined);
    await Haptics.selectionAsync().catch(() => undefined);
    showToast(
      {
        message: "Task removed.",
        actionLabel: "Undo",
        undoTask: { ...task, notificationId: undefined },
      },
      5000,
    );
  };

  const undoDelete = async () => {
    if (!toast?.undoTask) return;
    const restored = toast.undoTask;
    clearToast();
    const notificationId =
      restored.reminderAt && !restored.completed
        ? await scheduleTaskReminder(restored)
        : undefined;
    const nextTasks = [...tasksRef.current, { ...restored, notificationId }];
    setTasks(nextTasks);
    await saveTasks(nextTasks);
    await Haptics.selectionAsync().catch(() => undefined);
  };

  const moveTask = async (date: string) => {
    if (!taskForMove) return;
    if (taskForMove.date === date) {
      setMoveVisible(false);
      setTaskForMove(undefined);
      return;
    }
    if (taskForMove.notificationId) {
      await cancelTaskReminder(taskForMove.notificationId);
    }

    const reminderAt = taskForMove.reminderAt
      ? makeReminderIso(
          date,
          `${String(new Date(taskForMove.reminderAt).getHours()).padStart(2, "0")}:${String(
            new Date(taskForMove.reminderAt).getMinutes(),
          ).padStart(2, "0")}`,
        )
      : undefined;

    const moved: Task = {
      ...taskForMove,
      date,
      reminderAt,
      notificationId: undefined,
      updatedAt: new Date().toISOString(),
    };
    const reminderInPast =
      Boolean(moved.reminderAt) && new Date(moved.reminderAt!).getTime() <= Date.now();
    const notificationId =
      moved.reminderAt && !moved.completed && !reminderInPast
        ? await scheduleTaskReminder(moved)
        : undefined;
    const nextTasks = tasks.map((task) =>
      task.id === moved.id ? { ...moved, notificationId } : task,
    );
    setTasks(nextTasks);
    await saveTasks(nextTasks);
    setMoveVisible(false);
    setTaskForMove(undefined);
    await Haptics.selectionAsync().catch(() => undefined);

    if (!weekDateKeys.has(date)) {
      setWeekAnchor(parseDateKey(date));
    }
    if (reminderInPast) {
      showToast({
        message: "Task moved. Its reminder time has already passed.",
      });
    }
  };

  const openMove = (task: Task) => {
    setTaskForMove(task);
    setMoveVisible(true);
  };

  const requestNotifications = async () => {
    if (Platform.OS === "web") {
      showToast({
        message: "Local notifications fire when running the Android app.",
      });
      return;
    }
    const status = await requestNotificationAccess();
    setPermissionState(status);
    await updateSettings({ ...settings, notificationsEnabled: status.granted });
    if (status.granted) {
      const reconciled = await reconcileScheduledReminders(tasksRef.current);
      if (reconciled !== tasksRef.current) {
        setTasks(reconciled);
        await saveTasks(reconciled);
      }
      showToast({ message: "Reminders enabled." });
    } else if (!status.canAskAgain) {
      showToast({ message: "Open Android settings to allow notifications." });
    }
  };

  if (loading) {
    return (
      <View testID={PLANNER.loading} style={styles.loading}>
        <ActivityIndicator color={colors.brandPrimary} />
        <Text style={styles.loadingText}>Opening your week…</Text>
      </View>
    );
  }

  return (
    <View testID={PLANNER.screen} style={styles.root}>
      <ScrollView
        showsVerticalScrollIndicator={false}
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={{
          paddingTop: insets.top + 12,
          paddingBottom: insets.bottom + 116,
        }}
      >
        <View style={styles.content}>
          <PlannerHeader
            monthLabel={monthLabel}
            isCurrentWeek={isCurrentWeek}
            hasCompletedTasks={hasCompletedInWeek}
            showCompleted={settings.showCompleted}
            onPrevious={() => setWeekAnchor((value) => moveWeek(value, -1))}
            onNext={() => setWeekAnchor((value) => moveWeek(value, 1))}
            onToday={() => setWeekAnchor(new Date())}
            onOpenCalendar={() => setCalendarVisible(true)}
            onToggleCompleted={() =>
              void updateSettings({
                ...settings,
                showCompleted: !settings.showCompleted,
              })
            }
            onSettings={() => setSettingsVisible(true)}
          />

          <Animated.View key={weekKey} entering={FadeIn.duration(180)}>
            {weekTasks.length === 0 ? (
              <View testID={PLANNER.emptyState} style={styles.weekNote}>
                <Ionicons
                  name="leaf-outline"
                  size={16}
                  color={colors.brandSecondary}
                />
                <Text style={styles.weekNoteText}>
                  Your week is clear. Tap any day to add a task.
                </Text>
              </View>
            ) : null}

            {weekDays.map((day) => {
              const key = dateKey(day);
              const allDayTasks = tasks
                .filter((task) => task.date === key)
                .sort(
                  (left, right) => Number(left.completed) - Number(right.completed),
                );
              const visibleTasks = settings.showCompleted
                ? allDayTasks
                : allDayTasks.filter((task) => !task.completed);
              const hiddenCompletedCount = allDayTasks.length - visibleTasks.length;

              return (
                <DaySection
                  key={key}
                  day={day}
                  tasks={visibleTasks}
                  hiddenCompletedCount={hiddenCompletedCount}
                  onAdd={() => openNewTask(day)}
                  onToggle={(task) => void toggleTask(task)}
                  onEdit={openEditTask}
                  onMore={openMove}
                  onShowCompleted={() =>
                    void updateSettings({ ...settings, showCompleted: true })
                  }
                />
              );
            })}
          </Animated.View>

          <Text style={styles.footer}>Everything stays privately on this device.</Text>
        </View>
      </ScrollView>

      {toast ? (
        <ToastBar
          message={toast.message}
          actionLabel={toast.actionLabel}
          bottomOffset={insets.bottom + 82}
          onAction={() => void undoDelete()}
          onDismiss={clearToast}
        />
      ) : null}

      <Pressable
        testID={PLANNER.fab}
        onPress={() => openNewTask()}
        accessibilityRole="button"
        accessibilityLabel="Add a task"
        style={({ pressed }) => [
          styles.fab,
          { bottom: insets.bottom + 18 },
          pressed && styles.fabPressed,
        ]}
      >
        <Ionicons name="add" size={20} color={colors.onBrandPrimary} />
        <Text style={styles.fabText}>Add task</Text>
      </Pressable>

      <TaskEditorModal
        visible={editorVisible}
        task={editingTask}
        selectedDate={editorDate}
        weekDays={weekDays}
        notificationsEnabled={permissionState.granted}
        onClose={() => {
          setEditorVisible(false);
          setEditingTask(undefined);
        }}
        onSave={(draft) => void saveTask(draft)}
        onDelete={(task) => void deleteTask(task)}
      />

      <MoveTaskSheet
        visible={moveVisible}
        task={taskForMove}
        weekStartsOn={settings.weekStartsOn}
        onClose={() => {
          setMoveVisible(false);
          setTaskForMove(undefined);
        }}
        onMove={(date) => void moveTask(date)}
        onEdit={(task) => {
          setMoveVisible(false);
          setTaskForMove(undefined);
          openEditTask(task);
        }}
        onDelete={(task) => void deleteTask(task)}
      />

      <CalendarPickerModal
        visible={calendarVisible}
        anchorDate={weekAnchor}
        weekStartsOn={settings.weekStartsOn}
        taskDateSet={taskDateSet}
        onClose={() => setCalendarVisible(false)}
        onSelectDate={(selected) => {
          setWeekAnchor(selected);
          setCalendarVisible(false);
        }}
      />

      <SettingsSheet
        visible={settingsVisible}
        weekStartsOn={settings.weekStartsOn}
        permissionState={permissionState}
        onClose={() => setSettingsVisible(false)}
        onWeekStartChange={(weekStartsOn) =>
          void updateSettings({ ...settings, weekStartsOn })
        }
        onRequestNotifications={() => void requestNotifications()}
      />
    </View>
  );
}

const useStyles = makeStyles((colors) => ({
  root: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  loading: {
    flex: 1,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    gap: 12,
  },
  loadingText: {
    color: colors.muted,
    fontSize: 14,
    fontWeight: "400",
  },
  content: {
    width: "100%",
    maxWidth: 680,
    alignSelf: "center",
    paddingHorizontal: 20,
  },
  weekNote: {
    flexDirection: "row",
    gap: 9,
    alignItems: "center",
    marginTop: 20,
    paddingVertical: 12,
    paddingHorizontal: 14,
    borderLeftWidth: 2,
    borderLeftColor: colors.brandSecondary,
    backgroundColor: colors.surfaceSecondary,
    borderTopRightRadius: 8,
    borderBottomRightRadius: 8,
  },
  weekNoteText: {
    flex: 1,
    color: colors.onSurfaceSecondary,
    fontSize: 13,
    lineHeight: 19,
    fontWeight: "400",
  },
  footer: {
    color: colors.muted,
    fontSize: 12,
    textAlign: "center",
    marginTop: 30,
    fontWeight: "400",
  },
  fab: {
    position: "absolute",
    right: 20,
    minHeight: 50,
    borderRadius: 25,
    paddingHorizontal: 18,
    flexDirection: "row",
    alignItems: "center",
    gap: 7,
    backgroundColor: colors.brandPrimary,
  },
  fabText: {
    color: colors.onBrandPrimary,
    fontSize: 14,
    fontWeight: "500",
  },
  fabPressed: {
    opacity: 0.78,
    transform: [{ scale: 0.98 }],
  },
}));
