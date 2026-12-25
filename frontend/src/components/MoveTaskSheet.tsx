import { Ionicons } from "@expo/vector-icons";
import { addDays, format } from "date-fns";
import { useMemo, useState } from "react";
import { Modal, Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { MOVE_SHEET } from "@/constants/testIds";
import {
  dateKey,
  getWeekDays,
  getWeekMonthLabel,
  moveWeek,
  parseDateKey,
} from "@/src/planner/date-utils";
import type { Task } from "@/src/planner/types";
import { fonts, makeStyles, useTheme } from "@/src/theme";

type Props = {
  visible: boolean;
  task?: Task;
  weekStartsOn: 0 | 1;
  onClose: () => void;
  onMove: (date: string) => void;
  onEdit: (task: Task) => void;
  onDelete: (task: Task) => void;
};

export function MoveTaskSheet({
  visible,
  task,
  weekStartsOn,
  onClose,
  onMove,
  onEdit,
  onDelete,
}: Props) {
  return (
    <Modal
      visible={visible}
      transparent
      statusBarTranslucent
      navigationBarTranslucent
      animationType="fade"
      onRequestClose={onClose}
    >
      {visible && task ? (
        <MoveTaskSheetContent
          key={task.id}
          task={task}
          weekStartsOn={weekStartsOn}
          onClose={onClose}
          onMove={onMove}
          onEdit={onEdit}
          onDelete={onDelete}
        />
      ) : null}
    </Modal>
  );
}

function MoveTaskSheetContent({
  task,
  weekStartsOn,
  onClose,
  onMove,
  onEdit,
  onDelete,
}: Omit<Props, "visible" | "task"> & { task: Task }) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const [anchor, setAnchor] = useState(() => parseDateKey(task.date));

  const pickerDays = useMemo(
    () => getWeekDays(anchor, weekStartsOn),
    [anchor, weekStartsOn],
  );

  const monthLabel = useMemo(() => getWeekMonthLabel(pickerDays), [pickerDays]);

  const todayKey = dateKey(new Date());
  const tomorrowKey = dateKey(addDays(new Date(), 1));
  const nextWeekKey = dateKey(addDays(parseDateKey(task.date), 7));

  return (
    <View testID={MOVE_SHEET.modal} style={styles.overlay}>
      <Pressable
        style={styles.backdrop}
        onPress={onClose}
        accessibilityLabel="Close task actions"
      />
      <View style={[styles.sheet, { paddingBottom: Math.max(insets.bottom, 16) + 8 }]}>
        <View style={styles.handle} />
        <View style={styles.header}>
          <View style={styles.headerCopy}>
            <Text style={styles.kicker}>TASK ACTIONS</Text>
            <Text style={styles.heading} numberOfLines={2}>
              {task.title}
            </Text>
          </View>
          <Pressable
            testID={MOVE_SHEET.close}
            onPress={onClose}
            accessibilityRole="button"
            accessibilityLabel="Close task actions"
            style={({ pressed }) => [styles.closeButton, pressed && styles.pressed]}
          >
            <Ionicons name="close" size={20} color={colors.onSurfaceSecondary} />
          </Pressable>
        </View>

        <View style={styles.quickRow}>
          <Pressable
            testID={MOVE_SHEET.quickToday}
            onPress={() => onMove(todayKey)}
            accessibilityRole="button"
            accessibilityLabel="Move task to today"
            style={({ pressed }) => [
              styles.quickChip,
              task.date === todayKey && styles.quickChipActive,
              pressed && styles.pressed,
            ]}
          >
            <Text
              style={[
                styles.quickText,
                task.date === todayKey && styles.quickTextActive,
              ]}
            >
              Today
            </Text>
          </Pressable>
          <Pressable
            testID={MOVE_SHEET.quickTomorrow}
            onPress={() => onMove(tomorrowKey)}
            accessibilityRole="button"
            accessibilityLabel="Move task to tomorrow"
            style={({ pressed }) => [
              styles.quickChip,
              task.date === tomorrowKey && styles.quickChipActive,
              pressed && styles.pressed,
            ]}
          >
            <Text
              style={[
                styles.quickText,
                task.date === tomorrowKey && styles.quickTextActive,
              ]}
            >
              Tomorrow
            </Text>
          </Pressable>
          <Pressable
            testID={MOVE_SHEET.quickNextWeek}
            onPress={() => onMove(nextWeekKey)}
            accessibilityRole="button"
            accessibilityLabel="Move task forward one week"
            style={({ pressed }) => [styles.quickChip, pressed && styles.pressed]}
          >
            <Text style={styles.quickText}>+1 week</Text>
          </Pressable>
        </View>

        <View style={styles.weekBar}>
          <Text style={styles.label}>{monthLabel.toUpperCase()}</Text>
          <View style={styles.weekArrows}>
            <Pressable
              testID={MOVE_SHEET.prevWeek}
              onPress={() => setAnchor((value) => moveWeek(value, -1))}
              accessibilityRole="button"
              accessibilityLabel="Show previous week"
              style={({ pressed }) => [styles.arrowButton, pressed && styles.pressed]}
            >
              <Ionicons name="chevron-back" size={17} color={colors.onSurfaceSecondary} />
            </Pressable>
            <Pressable
              testID={MOVE_SHEET.nextWeek}
              onPress={() => setAnchor((value) => moveWeek(value, 1))}
              accessibilityRole="button"
              accessibilityLabel="Show next week"
              style={({ pressed }) => [styles.arrowButton, pressed && styles.pressed]}
            >
              <Ionicons name="chevron-forward" size={17} color={colors.onSurfaceSecondary} />
            </Pressable>
          </View>
        </View>

        <View style={styles.dayRow}>
          {pickerDays.map((day) => {
            const key = dateKey(day);
            const selected = key === task.date;
            return (
              <Pressable
                testID={MOVE_SHEET.dayOption(key)}
                key={key}
                onPress={() => onMove(key)}
                accessibilityRole="button"
                accessibilityState={{ selected }}
                accessibilityLabel={`Move to ${format(day, "EEEE, MMMM d")}`}
                style={({ pressed }) => [
                  styles.dayButton,
                  selected && styles.dayButtonSelected,
                  pressed && styles.pressed,
                ]}
              >
                <Text style={[styles.dayName, selected && styles.selectedText]}>
                  {format(day, "EEE").slice(0, 3)}
                </Text>
                <Text style={[styles.dayNumber, selected && styles.selectedText]}>
                  {format(day, "d")}
                </Text>
              </Pressable>
            );
          })}
        </View>

        <View style={styles.actionDivider} />
        <View style={styles.actionRow}>
          <Pressable
            testID={MOVE_SHEET.editButton}
            onPress={() => onEdit(task)}
            accessibilityRole="button"
            accessibilityLabel={`Edit ${task.title}`}
            style={({ pressed }) => [styles.actionButton, pressed && styles.pressed]}
          >
            <Ionicons name="create-outline" size={17} color={colors.onSurfaceSecondary} />
            <Text style={styles.editText}>Edit</Text>
          </Pressable>
          <View style={styles.actionVerticalRule} />
          <Pressable
            testID={MOVE_SHEET.deleteButton}
            onPress={() => onDelete(task)}
            accessibilityRole="button"
            accessibilityLabel={`Delete ${task.title}`}
            style={({ pressed }) => [styles.actionButton, pressed && styles.pressed]}
          >
            <Ionicons name="trash-outline" size={17} color={colors.error} />
            <Text style={styles.deleteText}>Delete</Text>
          </Pressable>
        </View>
      </View>
    </View>
  );
}

const useStyles = makeStyles((colors) => ({
  overlay: {
    flex: 1,
    justifyContent: "flex-end",
  },
  backdrop: {
    ...StyleSheet.absoluteFill,
    backgroundColor: colors.scrim,
  },
  sheet: {
    width: "100%",
    maxWidth: 640,
    alignSelf: "center",
    backgroundColor: colors.surface,
    borderTopLeftRadius: 20,
    borderTopRightRadius: 20,
    paddingHorizontal: 22,
    paddingTop: 12,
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
    marginBottom: 14,
  },
  header: {
    flexDirection: "row",
    alignItems: "flex-start",
    justifyContent: "space-between",
    marginBottom: 18,
  },
  headerCopy: {
    flex: 1,
    paddingRight: 12,
  },
  kicker: {
    color: colors.accentText,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.5,
  },
  heading: {
    color: colors.onSurface,
    fontFamily: fonts.display,
    fontSize: 22,
    lineHeight: 28,
    fontWeight: "400",
    marginTop: 2,
  },
  closeButton: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.divider,
  },
  quickRow: {
    flexDirection: "row",
    gap: 8,
    marginBottom: 18,
  },
  quickChip: {
    minHeight: 38,
    paddingHorizontal: 14,
    borderRadius: 9,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  quickChipActive: {
    backgroundColor: colors.brandTertiary,
    borderColor: colors.brandSecondary,
  },
  quickText: {
    color: colors.onSurfaceSecondary,
    fontSize: 13,
    fontWeight: "500",
  },
  quickTextActive: {
    color: colors.onBrandTertiary,
  },
  weekBar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginBottom: 8,
  },
  label: {
    color: colors.muted,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.2,
  },
  weekArrows: {
    flexDirection: "row",
    alignItems: "center",
    gap: 2,
  },
  arrowButton: {
    width: 36,
    height: 36,
    borderRadius: 18,
    alignItems: "center",
    justifyContent: "center",
  },
  dayRow: {
    flexDirection: "row",
    gap: 5,
  },
  dayButton: {
    flex: 1,
    height: 56,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  dayButtonSelected: {
    backgroundColor: colors.brandPrimary,
    borderColor: colors.brandPrimary,
  },
  dayName: {
    color: colors.muted,
    fontSize: 10,
    fontWeight: "500",
  },
  dayNumber: {
    color: colors.onSurface,
    fontSize: 16,
    fontWeight: "500",
    marginTop: 2,
  },
  selectedText: {
    color: colors.onBrandPrimary,
  },
  actionDivider: {
    height: 1,
    backgroundColor: colors.divider,
    marginTop: 20,
  },
  actionRow: {
    flexDirection: "row",
    alignItems: "center",
    minHeight: 50,
  },
  actionButton: {
    flex: 1,
    minHeight: 48,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 7,
  },
  actionVerticalRule: {
    width: 1,
    height: 22,
    backgroundColor: colors.divider,
  },
  editText: {
    color: colors.onSurfaceSecondary,
    fontSize: 14,
    fontWeight: "500",
  },
  deleteText: {
    color: colors.error,
    fontSize: 14,
    fontWeight: "500",
  },
  pressed: {
    opacity: 0.55,
  },
}));
