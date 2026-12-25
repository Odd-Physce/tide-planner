import { Ionicons } from "@expo/vector-icons";
import { format } from "date-fns";
import { useCallback, useEffect, useMemo, useRef, useState, type ComponentRef } from "react";
import {
  Keyboard,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  useWindowDimensions,
  View,
  type KeyboardEvent,
  type LayoutChangeEvent,
} from "react-native";
import Animated, {
  Easing,
  useAnimatedStyle,
  useSharedValue,
  withTiming,
} from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { TASK_EDITOR } from "@/constants/testIds";
import {
  dateKey,
  isValidTimeString,
  makeReminderIso,
  parseDateKey,
  sameDay,
} from "@/src/planner/date-utils";
import type { Task, TaskDraft } from "@/src/planner/types";
import { fonts, makeStyles, useTheme } from "@/src/theme";

const TIME_PRESETS = ["09:00", "13:00", "18:00", "20:00"];

type Props = {
  visible: boolean;
  task?: Task;
  selectedDate: Date;
  weekDays: Date[];
  notificationsEnabled: boolean;
  onClose: () => void;
  onSave: (draft: TaskDraft) => void;
  onDelete?: (task: Task) => void;
};

function getInitialReminderState(task?: Task): { enabled: boolean; time: string } {
  if (task?.reminderAt) {
    const reminder = new Date(task.reminderAt);
    if (!Number.isNaN(reminder.getTime())) {
      return {
        enabled: true,
        time: `${String(reminder.getHours()).padStart(2, "0")}:${String(
          reminder.getMinutes(),
        ).padStart(2, "0")}`,
      };
    }
  }
  return { enabled: false, time: "09:00" };
}

export function TaskEditorModal(props: Props) {
  return (
    <Modal
      visible={props.visible}
      transparent
      statusBarTranslucent
      navigationBarTranslucent
      animationType="none"
      onRequestClose={props.onClose}
    >
      {props.visible ? (
        <TaskEditorContent
          key={props.task?.id ?? `new-${dateKey(props.selectedDate)}`}
          {...props}
        />
      ) : null}
    </Modal>
  );
}

function TaskEditorContent({
  task,
  selectedDate,
  weekDays,
  notificationsEnabled,
  onClose,
  onSave,
  onDelete,
}: Props) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const { height: windowHeight } = useWindowDimensions();

  const initialReminder = getInitialReminderState(task);
  const [openedAt] = useState(() => Date.now());
  const [title, setTitle] = useState(() => task?.title ?? "");
  const [notes, setNotes] = useState(() => task?.notes ?? "");
  const [date, setDate] = useState(() => task?.date ?? dateKey(selectedDate));
  const [reminderEnabled, setReminderEnabled] = useState(initialReminder.enabled);
  const [reminderTime, setReminderTime] = useState(initialReminder.time);
  const [timeError, setTimeError] = useState<string | null>(null);

  const [keyboardVisible, setKeyboardVisible] = useState(false);
  const [keyboardBottomInset, setKeyboardBottomInset] = useState(0);
  const [measuredOverlayHeight, setMeasuredOverlayHeight] = useState(0);

  const scrollRef = useRef<ComponentRef<typeof ScrollView>>(null);
  const overlayRef = useRef<ComponentRef<typeof View>>(null);
  const overlayBottomRef = useRef(0);
  const overlayHeightRef = useRef(windowHeight);
  const closingRef = useRef(false);

  // Smooth sheet entrance/exit & keyboard transition values
  const backdropOpacity = useSharedValue(0);
  const sheetTranslateY = useSharedValue(36);
  const animatedKeyboardInset = useSharedValue(0);

  useEffect(() => {
    backdropOpacity.set(
      withTiming(1, { duration: 190, easing: Easing.out(Easing.cubic) }),
    );
    sheetTranslateY.set(
      withTiming(0, { duration: 240, easing: Easing.out(Easing.cubic) }),
    );
  }, [backdropOpacity, sheetTranslateY]);

  const handleClose = useCallback(() => {
    if (closingRef.current) return;
    closingRef.current = true;
    Keyboard.dismiss();
    backdropOpacity.set(
      withTiming(0, { duration: 150, easing: Easing.in(Easing.cubic) }),
    );
    sheetTranslateY.set(
      withTiming(36, { duration: 160, easing: Easing.in(Easing.cubic) }),
    );
    setTimeout(() => {
      onClose();
    }, 155);
  }, [backdropOpacity, onClose, sheetTranslateY]);

  const measureOverlay = useCallback(() => {
    overlayRef.current?.measureInWindow((_x: number, y: number, _w: number, h: number) => {
      if (h > 0) {
        overlayHeightRef.current = h;
        overlayBottomRef.current = y + h;
        setMeasuredOverlayHeight(h);
      }
    });
  }, []);

  const onOverlayLayout = useCallback(
    (event: LayoutChangeEvent) => {
      const h = event.nativeEvent.layout.height;
      if (h > 0) {
        overlayHeightRef.current = h;
        setMeasuredOverlayHeight(h);
      }
      measureOverlay();
    },
    [measureOverlay],
  );

  // Listen to keyboard show/hide and compute exact non-duplicated bottom inset.
  useEffect(() => {
    const showEvent = Platform.OS === "ios" ? "keyboardWillShow" : "keyboardDidShow";
    const hideEvent = Platform.OS === "ios" ? "keyboardWillHide" : "keyboardDidHide";

    const computeNeededInset = (event: KeyboardEvent) => {
      const kbHeight = event.endCoordinates.height;
      const kbScreenY = event.endCoordinates.screenY;

      if (Platform.OS === "ios") {
        return Math.max(0, kbHeight);
      }

      // On Android, a translucent Modal window may or may not shrink when the IME opens.
      // Compare the measured bottom of the overlay against the keyboard top (screenY)
      // so we never double-apply the keyboard height or system bar inset.
      const overlayBottom =
        overlayBottomRef.current > 0
          ? overlayBottomRef.current
          : overlayHeightRef.current;

      if (kbScreenY > 0 && overlayBottom > 0) {
        const overlap = overlayBottom - kbScreenY;
        return overlap > 4 ? Math.ceil(overlap) : 0;
      }
      return Math.max(0, Math.ceil(kbHeight));
    };

    const showSub = Keyboard.addListener(showEvent, (event) => {
      const neededInset = computeNeededInset(event);
      const duration = event.duration && event.duration > 0 ? event.duration : 220;
      setKeyboardVisible(true);
      setKeyboardBottomInset(neededInset);
      animatedKeyboardInset.set(
        withTiming(neededInset, {
          duration,
          easing: Easing.out(Easing.cubic),
        }),
      );
    });

    const hideSub = Keyboard.addListener(hideEvent, (event) => {
      const duration = event.duration && event.duration > 0 ? event.duration : 190;
      setKeyboardVisible(false);
      setKeyboardBottomInset(0);
      animatedKeyboardInset.set(
        withTiming(0, {
          duration,
          easing: Easing.out(Easing.cubic),
        }),
      );
    });

    return () => {
      showSub.remove();
      hideSub.remove();
    };
  }, [animatedKeyboardInset]);

  const backdropStyle = useAnimatedStyle(() => ({
    opacity: backdropOpacity.value,
  }));

  const overlayAnimatedStyle = useAnimatedStyle(() => ({
    paddingBottom: animatedKeyboardInset.value,
  }));

  const sheetAnimatedStyle = useAnimatedStyle(() => ({
    transform: [{ translateY: sheetTranslateY.value }],
  }));

  // Available height inside the modal above the keyboard and below the status bar.
  const effectiveOverlayHeight =
    measuredOverlayHeight > 0 ? measuredOverlayHeight : windowHeight;
  const maxSheetHeight = Math.max(
    180,
    effectiveOverlayHeight - keyboardBottomInset - insets.top - 12,
  );
  // Avoid double bottom inset: when keyboard is open it already covers the nav bar.
  const sheetBottomPadding = keyboardVisible ? 12 : Math.max(insets.bottom, 16);

  const dateChoices = useMemo(() => {
    const selected = parseDateKey(date);
    const hasSelected = weekDays.some((day) => sameDay(day, selected));
    if (hasSelected) return weekDays;
    return [...weekDays, selected].sort((a, b) => a.getTime() - b.getTime());
  }, [date, weekDays]);

  const isReminderInPast = useMemo(() => {
    if (!reminderEnabled || !isValidTimeString(reminderTime)) return false;
    const iso = makeReminderIso(date, reminderTime);
    return iso ? new Date(iso).getTime() <= openedAt : false;
  }, [date, openedAt, reminderEnabled, reminderTime]);

  const handleBackdropPress = () => {
    if (keyboardVisible) {
      Keyboard.dismiss();
      return;
    }
    handleClose();
  };

  const handleReminderToggle = () => {
    setReminderEnabled((prev) => {
      const next = !prev;
      setTimeError(null);
      if (next) {
        setTimeout(() => {
          scrollRef.current?.scrollToEnd({ animated: true });
        }, 90);
      }
      return next;
    });
  };

  const handleTimeFocus = () => {
    setTimeout(() => {
      scrollRef.current?.scrollToEnd({ animated: true });
    }, 120);
  };

  const submit = () => {
    const cleanTitle = title.trim();
    if (!cleanTitle) return;
    if (reminderEnabled && !isValidTimeString(reminderTime)) {
      setTimeError("Use 24-hour time, e.g. 09:30");
      setTimeout(() => {
        scrollRef.current?.scrollToEnd({ animated: true });
      }, 60);
      return;
    }
    setTimeError(null);
    Keyboard.dismiss();
    onSave({
      title: cleanTitle,
      notes: notes.trim() || undefined,
      date,
      reminderTime: reminderEnabled ? reminderTime.trim() : undefined,
    });
  };

  return (
    <Animated.View
      ref={overlayRef}
      onLayout={onOverlayLayout}
      testID={TASK_EDITOR.modal}
      style={[styles.overlay, overlayAnimatedStyle]}
    >
      <Animated.View style={[styles.backdropWrap, backdropStyle]}>
        <Pressable
          style={styles.backdropPress}
          onPress={handleBackdropPress}
          accessibilityLabel={keyboardVisible ? "Dismiss keyboard" : "Close task editor"}
        />
      </Animated.View>

      <Animated.View
        style={[
          styles.sheet,
          { maxHeight: maxSheetHeight, paddingBottom: sheetBottomPadding },
          sheetAnimatedStyle,
        ]}
      >
        {/* Non-input header & handle: tapping dismisses keyboard without closing the sheet */}
        <Pressable onPress={Keyboard.dismiss} accessible={false}>
          <View style={styles.handle} />
          <View style={styles.sheetHeader}>
            <View style={styles.headerCopy}>
              <Text style={styles.kicker}>{task ? "EDIT TASK" : "NEW TASK"}</Text>
              <Text style={styles.heading}>
                {task ? "Update details" : "Add to your week"}
              </Text>
            </View>
            <View style={styles.headerActions}>
              {keyboardVisible ? (
                <Pressable
                  onPress={Keyboard.dismiss}
                  accessibilityRole="button"
                  accessibilityLabel="Dismiss keyboard"
                  style={({ pressed }) => [styles.headerIconButton, pressed && styles.pressed]}
                >
                  <Ionicons
                    name="chevron-down"
                    size={19}
                    color={colors.onSurfaceSecondary}
                  />
                </Pressable>
              ) : null}
              <Pressable
                testID={TASK_EDITOR.close}
                onPress={handleClose}
                accessibilityRole="button"
                accessibilityLabel="Close task editor"
                style={({ pressed }) => [styles.headerIconButton, pressed && styles.pressed]}
              >
                <Ionicons name="close" size={19} color={colors.onSurfaceSecondary} />
              </Pressable>
            </View>
          </View>
        </Pressable>

        {/* Scrollable body — flexShrink lets the sheet hug content when compact
            and smoothly scroll when keyboard/font-scale constrains height */}
        <ScrollView
          ref={scrollRef}
          style={styles.scroll}
          keyboardShouldPersistTaps="handled"
          keyboardDismissMode="on-drag"
          showsVerticalScrollIndicator={false}
          contentContainerStyle={styles.content}
        >
          {/* 1. Title (always first) */}
          <TextInput
            testID={TASK_EDITOR.titleInput}
            value={title}
            onChangeText={setTitle}
            placeholder="Write a simple task"
            placeholderTextColor={colors.muted}
            autoFocus={!task}
            returnKeyType="next"
            blurOnSubmit={false}
            onFocus={() => scrollRef.current?.scrollTo({ y: 0, animated: true })}
            style={styles.input}
            multiline
            maxLength={160}
            textAlignVertical="top"
            accessibilityLabel="Task title"
          />

          {/* 2. Optional note */}
          <TextInput
            testID={TASK_EDITOR.notesInput}
            value={notes}
            onChangeText={setNotes}
            placeholder="Optional note"
            placeholderTextColor={colors.muted}
            style={styles.notesInput}
            multiline
            maxLength={320}
            textAlignVertical="top"
            accessibilityLabel="Optional task note"
          />

          {/* 3. Date selector */}
          <Text style={styles.label}>DAY</Text>
          <ScrollView
            horizontal
            keyboardShouldPersistTaps="handled"
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.dateOptions}
          >
            {dateChoices.map((day) => {
              const key = dateKey(day);
              const selected = key === date;
              return (
                <Pressable
                  testID={TASK_EDITOR.dateOption(key)}
                  key={key}
                  onPress={() => setDate(key)}
                  accessibilityRole="button"
                  accessibilityState={{ selected }}
                  accessibilityLabel={format(day, "EEEE, MMMM d")}
                  style={({ pressed }) => [
                    styles.dateOption,
                    selected && styles.dateOptionSelected,
                    pressed && styles.pressed,
                  ]}
                >
                  <Text
                    style={[
                      styles.dateOptionWeekday,
                      selected && styles.selectedText,
                    ]}
                  >
                    {format(day, "EEE")}
                  </Text>
                  <Text
                    style={[
                      styles.dateOptionNumber,
                      selected && styles.selectedText,
                    ]}
                  >
                    {format(day, "d")}
                  </Text>
                </Pressable>
              );
            })}
          </ScrollView>

          {/* 4. Reminder toggle (details collapsed until enabled) */}
          <View style={styles.reminderRow}>
            <View style={styles.reminderLabel}>
              <Ionicons
                name="notifications-outline"
                size={18}
                color={colors.onSurfaceSecondary}
              />
              <View style={styles.reminderCopy}>
                <Text style={styles.reminderTitle}>Remind me</Text>
                <Text style={styles.reminderCaption}>
                  {Platform.OS === "web"
                    ? "Saved locally; alerts fire on Android"
                    : "A quiet local notification"}
                </Text>
              </View>
            </View>
            <Pressable
              testID={TASK_EDITOR.reminderSwitch}
              onPress={handleReminderToggle}
              accessibilityRole="switch"
              accessibilityLabel="Enable task reminder"
              accessibilityState={{ checked: reminderEnabled }}
              style={[styles.switch, reminderEnabled && styles.switchOn]}
            >
              <View
                style={[
                  styles.switchThumb,
                  reminderEnabled && styles.switchThumbOn,
                ]}
              />
            </Pressable>
          </View>

          {reminderEnabled ? (
            <View style={styles.timeSection}>
              <View style={styles.timeRow}>
                <Text style={styles.label}>TIME</Text>
                <TextInput
                  testID={TASK_EDITOR.reminderTimeInput}
                  value={reminderTime}
                  onChangeText={(value) => {
                    setReminderTime(value);
                    if (timeError) setTimeError(null);
                  }}
                  onFocus={handleTimeFocus}
                  placeholder="09:00"
                  placeholderTextColor={colors.muted}
                  keyboardType="numbers-and-punctuation"
                  maxLength={5}
                  style={[
                    styles.timeInput,
                    Boolean(timeError) && styles.timeInputError,
                  ]}
                  accessibilityLabel="Reminder time in 24-hour format"
                />
                <Text style={styles.timeHint}>24-hour</Text>
              </View>
              <ScrollView
                horizontal
                keyboardShouldPersistTaps="handled"
                showsHorizontalScrollIndicator={false}
                contentContainerStyle={styles.presets}
              >
                {TIME_PRESETS.map((preset) => {
                  const active = reminderTime.trim() === preset;
                  return (
                    <Pressable
                      key={preset}
                      testID={TASK_EDITOR.reminderPreset(preset)}
                      onPress={() => {
                        setReminderTime(preset);
                        setTimeError(null);
                      }}
                      accessibilityRole="button"
                      accessibilityLabel={`Set reminder time to ${preset}`}
                      style={[styles.presetChip, active && styles.presetChipActive]}
                    >
                      <Text
                        style={[
                          styles.presetText,
                          active && styles.presetTextActive,
                        ]}
                      >
                        {preset}
                      </Text>
                    </Pressable>
                  );
                })}
              </ScrollView>
              {timeError ? (
                <Text testID={TASK_EDITOR.reminderError} style={styles.errorText}>
                  {timeError}
                </Text>
              ) : isReminderInPast ? (
                <Text
                  testID={TASK_EDITOR.reminderWarning}
                  style={styles.warningText}
                >
                  This time has passed, so no notification will fire.
                </Text>
              ) : !notificationsEnabled && Platform.OS !== "web" ? (
                <Text
                  testID={TASK_EDITOR.reminderWarning}
                  style={styles.warningText}
                >
                  Notifications are off. You will be asked when saving.
                </Text>
              ) : null}
            </View>
          ) : null}
        </ScrollView>

        {/* Pinned footer — always reachable above the keyboard, never overlaps scroll content */}
        <View style={styles.footerActions}>
          {task && onDelete ? (
            <Pressable
              testID={TASK_EDITOR.deleteButton}
              onPress={() => onDelete(task)}
              accessibilityRole="button"
              accessibilityLabel={`Delete ${task.title}`}
              style={({ pressed }) => [styles.deleteButton, pressed && styles.pressed]}
            >
              <Ionicons name="trash-outline" size={18} color={colors.error} />
            </Pressable>
          ) : null}
          <Pressable
            testID={TASK_EDITOR.saveButton}
            onPress={submit}
            disabled={!title.trim()}
            accessibilityRole="button"
            accessibilityLabel={task ? "Save changes" : "Add task to week"}
            style={({ pressed }) => [
              styles.saveButton,
              !title.trim() && styles.disabled,
              pressed && styles.pressed,
            ]}
          >
            <Text style={styles.saveText}>
              {task ? "Save changes" : "Add task"}
            </Text>
            <Ionicons
              name="arrow-forward"
              size={17}
              color={colors.onBrandPrimary}
            />
          </Pressable>
        </View>
      </Animated.View>
    </Animated.View>
  );
}

const useStyles = makeStyles((colors) => ({
  overlay: {
    flex: 1,
    justifyContent: "flex-end",
  },
  backdropWrap: {
    ...StyleSheet.absoluteFill,
    backgroundColor: colors.scrim,
  },
  backdropPress: {
    flex: 1,
  },
  sheet: {
    width: "100%",
    maxWidth: 640,
    alignSelf: "center",
    backgroundColor: colors.surface,
    borderTopLeftRadius: 20,
    borderTopRightRadius: 20,
    paddingHorizontal: 20,
    paddingTop: 10,
    borderTopWidth: 1,
    borderLeftWidth: 1,
    borderRightWidth: 1,
    borderColor: colors.border,
  },
  handle: {
    width: 36,
    height: 4,
    borderRadius: 2,
    backgroundColor: colors.border,
    alignSelf: "center",
    marginBottom: 12,
  },
  sheetHeader: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "flex-start",
    paddingBottom: 6,
  },
  headerCopy: {
    flex: 1,
    paddingRight: 10,
  },
  kicker: {
    color: colors.accentText,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.6,
  },
  heading: {
    color: colors.onSurface,
    fontFamily: fonts.display,
    fontSize: 23,
    lineHeight: 29,
    fontWeight: "400",
    marginTop: 2,
  },
  headerActions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 8,
  },
  headerIconButton: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  scroll: {
    flexShrink: 1,
  },
  content: {
    paddingTop: 4,
    paddingBottom: 14,
  },
  input: {
    color: colors.onSurface,
    fontSize: 19,
    lineHeight: 26,
    minHeight: 54,
    paddingVertical: 12,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderStrong,
    fontWeight: "400",
  },
  notesInput: {
    color: colors.onSurfaceSecondary,
    fontSize: 14,
    lineHeight: 20,
    minHeight: 44,
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: colors.divider,
    marginBottom: 18,
    fontWeight: "400",
  },
  label: {
    color: colors.muted,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.3,
  },
  dateOptions: {
    gap: 8,
    paddingTop: 10,
    paddingBottom: 18,
  },
  dateOption: {
    minWidth: 50,
    minHeight: 56,
    paddingHorizontal: 8,
    paddingVertical: 6,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 10,
    backgroundColor: colors.surface,
    flexShrink: 0,
  },
  dateOptionSelected: {
    backgroundColor: colors.brandPrimary,
    borderColor: colors.brandPrimary,
  },
  dateOptionWeekday: {
    color: colors.muted,
    fontSize: 11,
    fontWeight: "500",
  },
  dateOptionNumber: {
    color: colors.onSurface,
    fontSize: 16,
    fontWeight: "500",
    marginTop: 2,
  },
  selectedText: {
    color: colors.onBrandPrimary,
  },
  reminderRow: {
    minHeight: 54,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    borderTopWidth: 1,
    borderTopColor: colors.divider,
    paddingTop: 14,
    gap: 12,
  },
  reminderLabel: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    flex: 1,
  },
  reminderCopy: {
    flex: 1,
  },
  reminderTitle: {
    color: colors.onSurface,
    fontSize: 15,
    fontWeight: "500",
  },
  reminderCaption: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
    marginTop: 2,
  },
  switch: {
    width: 48,
    height: 28,
    borderRadius: 14,
    backgroundColor: colors.surfaceTertiary,
    justifyContent: "center",
    paddingHorizontal: 3,
    flexShrink: 0,
  },
  switchOn: {
    backgroundColor: colors.brandPrimary,
  },
  switchThumb: {
    width: 22,
    height: 22,
    borderRadius: 11,
    backgroundColor: colors.muted,
  },
  switchThumbOn: {
    backgroundColor: colors.onBrandPrimary,
    alignSelf: "flex-end",
  },
  timeSection: {
    paddingTop: 14,
    gap: 10,
  },
  timeRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    flexWrap: "wrap",
  },
  timeInput: {
    color: colors.onSurface,
    backgroundColor: colors.surfaceSecondary,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: colors.border,
    paddingHorizontal: 12,
    paddingVertical: 8,
    fontSize: 16,
    minWidth: 84,
    minHeight: 44,
    textAlign: "center",
    fontWeight: "500",
  },
  timeInputError: {
    borderColor: colors.error,
  },
  timeHint: {
    color: colors.muted,
    fontSize: 12,
    fontWeight: "400",
  },
  presets: {
    gap: 8,
  },
  presetChip: {
    minHeight: 38,
    paddingHorizontal: 14,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    flexShrink: 0,
  },
  presetChipActive: {
    backgroundColor: colors.brandTertiary,
    borderColor: colors.brandSecondary,
  },
  presetText: {
    color: colors.onSurfaceSecondary,
    fontSize: 13,
    fontWeight: "500",
  },
  presetTextActive: {
    color: colors.onBrandTertiary,
  },
  errorText: {
    color: colors.error,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
  },
  warningText: {
    color: colors.warning,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
  },
  footerActions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    paddingTop: 12,
    borderTopWidth: 1,
    borderTopColor: colors.divider,
    backgroundColor: colors.surface,
  },
  deleteButton: {
    width: 50,
    height: 50,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
  },
  saveButton: {
    flex: 1,
    minHeight: 50,
    borderRadius: 12,
    backgroundColor: colors.brandPrimary,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 8,
    paddingHorizontal: 16,
  },
  saveText: {
    color: colors.onBrandPrimary,
    fontSize: 15,
    fontWeight: "500",
  },
  disabled: {
    opacity: 0.42,
  },
  pressed: {
    opacity: 0.65,
  },
}));
