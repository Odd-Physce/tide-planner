import { Ionicons } from "@expo/vector-icons";
import { format } from "date-fns";
import { useMemo, useState } from "react";
import { Modal, Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { CALENDAR_PICKER } from "@/constants/testIds";
import {
  dateKey,
  getMonthGridDays,
  getWeekStart,
  isCurrentDay,
  moveMonth,
  sameDay,
  sameMonth,
} from "@/src/planner/date-utils";
import { fonts, makeStyles, useTheme } from "@/src/theme";

type Props = {
  visible: boolean;
  anchorDate: Date;
  weekStartsOn: 0 | 1;
  taskDateSet: Set<string>;
  onClose: () => void;
  onSelectDate: (date: Date) => void;
};

export function CalendarPickerModal(props: Props) {
  return (
    <Modal
      visible={props.visible}
      transparent
      statusBarTranslucent
      navigationBarTranslucent
      animationType="fade"
      onRequestClose={props.onClose}
    >
      {props.visible ? <CalendarPickerContent {...props} /> : null}
    </Modal>
  );
}

function CalendarPickerContent({
  anchorDate,
  weekStartsOn,
  taskDateSet,
  onClose,
  onSelectDate,
}: Props) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const [displayMonth, setDisplayMonth] = useState(() => anchorDate);

  const gridDays = useMemo(
    () => getMonthGridDays(displayMonth, weekStartsOn),
    [displayMonth, weekStartsOn],
  );

  const selectedWeekStart = useMemo(
    () => getWeekStart(anchorDate, weekStartsOn),
    [anchorDate, weekStartsOn],
  );

  const weekdayLabels = useMemo(
    () =>
      weekStartsOn === 1
        ? ["M", "T", "W", "T", "F", "S", "S"]
        : ["S", "M", "T", "W", "T", "F", "S"],
    [weekStartsOn],
  );

  const weeks = useMemo(() => {
    const rows: Date[][] = [];
    for (let i = 0; i < gridDays.length; i += 7) {
      rows.push(gridDays.slice(i, i + 7));
    }
    return rows;
  }, [gridDays]);

  return (
    <View testID={CALENDAR_PICKER.modal} style={styles.overlay}>
      <Pressable
        style={styles.backdrop}
        onPress={onClose}
        accessibilityLabel="Close calendar picker"
      />
      <View style={[styles.sheet, { paddingBottom: Math.max(insets.bottom, 16) + 12 }]}>
        <View style={styles.handle} />
        <View style={styles.header}>
          <Text testID={CALENDAR_PICKER.monthTitle} style={styles.monthTitle}>
            {format(displayMonth, "MMMM yyyy")}
          </Text>
          <View style={styles.navActions}>
            <Pressable
              testID={CALENDAR_PICKER.prevMonth}
              onPress={() => setDisplayMonth((current) => moveMonth(current, -1))}
              accessibilityRole="button"
              accessibilityLabel="Previous month"
              style={({ pressed }) => [styles.navButton, pressed && styles.pressed]}
            >
              <Ionicons name="chevron-back" size={18} color={colors.onSurfaceSecondary} />
            </Pressable>
            <Pressable
              testID={CALENDAR_PICKER.nextMonth}
              onPress={() => setDisplayMonth((current) => moveMonth(current, 1))}
              accessibilityRole="button"
              accessibilityLabel="Next month"
              style={({ pressed }) => [styles.navButton, pressed && styles.pressed]}
            >
              <Ionicons name="chevron-forward" size={18} color={colors.onSurfaceSecondary} />
            </Pressable>
            <Pressable
              testID={CALENDAR_PICKER.close}
              onPress={onClose}
              accessibilityRole="button"
              accessibilityLabel="Close calendar picker"
              style={({ pressed }) => [styles.closeButton, pressed && styles.pressed]}
            >
              <Ionicons name="close" size={19} color={colors.onSurfaceSecondary} />
            </Pressable>
          </View>
        </View>

        <View style={styles.weekdayRow}>
          {weekdayLabels.map((label, idx) => (
            <Text key={`${label}-${idx}`} style={styles.weekdayText}>
              {label}
            </Text>
          ))}
        </View>

        <View style={styles.grid}>
          {weeks.map((week, rowIdx) => {
            const inSelectedWeek = sameDay(
              getWeekStart(week[0], weekStartsOn),
              selectedWeekStart,
            );
            return (
              <View
                key={`week-${rowIdx}`}
                style={[styles.weekRow, inSelectedWeek && styles.weekRowSelected]}
              >
                {week.map((day) => {
                  const key = dateKey(day);
                  const outsideMonth = !sameMonth(day, displayMonth);
                  const today = isCurrentDay(day);
                  const hasTasks = taskDateSet.has(key);
                  return (
                    <Pressable
                      key={key}
                      testID={CALENDAR_PICKER.dayCell(key)}
                      onPress={() => onSelectDate(day)}
                      accessibilityRole="button"
                      accessibilityLabel={`Jump to week of ${format(day, "EEEE, MMMM d, yyyy")}`}
                      style={({ pressed }) => [
                        styles.dayCell,
                        today && styles.dayCellToday,
                        pressed && styles.pressed,
                      ]}
                    >
                      <Text
                        style={[
                          styles.dayText,
                          outsideMonth && styles.dayTextOutside,
                          today && styles.dayTextToday,
                        ]}
                      >
                        {format(day, "d")}
                      </Text>
                      <View
                        style={[
                          styles.taskDot,
                          hasTasks && styles.taskDotVisible,
                          today && hasTasks && styles.taskDotToday,
                        ]}
                      />
                    </Pressable>
                  );
                })}
              </View>
            );
          })}
        </View>

        <Pressable
          testID={CALENDAR_PICKER.todayButton}
          onPress={() => onSelectDate(new Date())}
          accessibilityRole="button"
          accessibilityLabel="Jump to today"
          style={({ pressed }) => [styles.todayButton, pressed && styles.pressed]}
        >
          <Text style={styles.todayText}>Return to today</Text>
        </Pressable>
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
    paddingHorizontal: 20,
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
    alignItems: "center",
    justifyContent: "space-between",
    marginBottom: 18,
    paddingHorizontal: 4,
  },
  monthTitle: {
    color: colors.onSurface,
    fontFamily: fonts.display,
    fontSize: 22,
    fontWeight: "400",
    flexShrink: 1,
  },
  navActions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 2,
  },
  navButton: {
    width: 40,
    height: 40,
    borderRadius: 20,
    alignItems: "center",
    justifyContent: "center",
  },
  closeButton: {
    width: 40,
    height: 40,
    borderRadius: 20,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.divider,
    marginLeft: 6,
  },
  weekdayRow: {
    flexDirection: "row",
    marginBottom: 6,
  },
  weekdayText: {
    flex: 1,
    textAlign: "center",
    color: colors.muted,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 0.6,
  },
  grid: {
    gap: 4,
  },
  weekRow: {
    flexDirection: "row",
    borderRadius: 10,
    paddingVertical: 2,
  },
  weekRowSelected: {
    backgroundColor: colors.surfaceSecondary,
  },
  dayCell: {
    flex: 1,
    height: 44,
    borderRadius: 10,
    alignItems: "center",
    justifyContent: "center",
  },
  dayCellToday: {
    backgroundColor: colors.brandPrimary,
  },
  dayText: {
    color: colors.onSurface,
    fontSize: 14,
    fontWeight: "500",
  },
  dayTextOutside: {
    color: colors.borderStrong,
    fontWeight: "400",
  },
  dayTextToday: {
    color: colors.onBrandPrimary,
  },
  taskDot: {
    width: 4,
    height: 4,
    borderRadius: 2,
    marginTop: 2,
    backgroundColor: "transparent",
  },
  taskDotVisible: {
    backgroundColor: colors.brandPrimary,
  },
  taskDotToday: {
    backgroundColor: colors.onBrandPrimary,
  },
  todayButton: {
    marginTop: 18,
    minHeight: 44,
    borderTopWidth: 1,
    borderTopColor: colors.divider,
    alignItems: "center",
    justifyContent: "center",
  },
  todayText: {
    color: colors.accentText,
    fontSize: 14,
    fontWeight: "500",
  },
  pressed: {
    opacity: 0.55,
  },
}));
