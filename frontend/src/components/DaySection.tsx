import { Ionicons } from "@expo/vector-icons";
import { format } from "date-fns";
import { Pressable, Text, View } from "react-native";
import Animated, { FadeIn } from "react-native-reanimated";

import { PLANNER } from "@/constants/testIds";
import { dateKey, isCurrentDay } from "@/src/planner/date-utils";
import type { Task } from "@/src/planner/types";
import { makeStyles, useTheme } from "@/src/theme";

import { TaskRow } from "./TaskRow";

type Props = {
  day: Date;
  tasks: Task[];
  hiddenCompletedCount: number;
  onAdd: () => void;
  onToggle: (task: Task) => void;
  onEdit: (task: Task) => void;
  onMore: (task: Task) => void;
  onShowCompleted: () => void;
};

export function DaySection({
  day,
  tasks,
  hiddenCompletedCount,
  onAdd,
  onToggle,
  onEdit,
  onMore,
  onShowCompleted,
}: Props) {
  const styles = useStyles();
  const { colors } = useTheme();
  const today = isCurrentDay(day);
  const key = dateKey(day);

  return (
    <Animated.View
      entering={FadeIn.duration(220)}
      testID={PLANNER.daySection(key)}
      style={styles.section}
    >
      <View style={styles.header}>
        <View style={styles.dayHeading}>
          <View style={[styles.dateBadge, today && styles.dateBadgeToday]}>
            <Text style={[styles.dateNumber, today && styles.dateNumberToday]}>
              {format(day, "d")}
            </Text>
          </View>
          <View style={styles.dayMeta}>
            <View style={styles.weekdayLine}>
              <Text style={[styles.weekday, today && styles.weekdayToday]}>
                {format(day, "EEEE")}
              </Text>
              {today ? <View style={styles.todayDot} /> : null}
            </View>
            <Text style={[styles.dateCaption, today && styles.dateCaptionToday]}>
              {today ? "Today" : format(day, "MMM d")}
            </Text>
          </View>
        </View>
        <Pressable
          onPress={onAdd}
          testID={PLANNER.dayAdd(key)}
          accessibilityRole="button"
          accessibilityLabel={`Add task for ${format(day, "EEEE, MMMM d")}`}
          style={({ pressed }) => [styles.addButton, pressed && styles.pressed]}
        >
          <Ionicons name="add" size={20} color={today ? colors.accentText : colors.muted} />
        </Pressable>
      </View>

      <View style={styles.taskList}>
        {tasks.map((task, index) => (
          <TaskRow
            key={task.id}
            task={task}
            index={index}
            onToggle={() => onToggle(task)}
            onEdit={() => onEdit(task)}
            onMore={() => onMore(task)}
          />
        ))}
        {hiddenCompletedCount > 0 ? (
          <Pressable
            onPress={onShowCompleted}
            accessibilityRole="button"
            accessibilityLabel={`Show ${hiddenCompletedCount} completed ${hiddenCompletedCount === 1 ? "task" : "tasks"}`}
            style={({ pressed }) => [styles.completedHint, pressed && styles.pressed]}
          >
            <Text style={styles.completedHintText}>
              {hiddenCompletedCount} completed hidden
            </Text>
          </Pressable>
        ) : null}
        {tasks.length === 0 && hiddenCompletedCount === 0 ? (
          <Pressable
            testID={PLANNER.dayEmptyAdd(key)}
            onPress={onAdd}
            accessibilityRole="button"
            accessibilityLabel={`Add a task for ${format(day, "EEEE, MMMM d")}`}
            style={({ pressed }) => [styles.emptyAction, pressed && styles.pressed]}
          >
            <Text style={styles.emptyText}>Add a task</Text>
          </Pressable>
        ) : null}
      </View>
      <View style={styles.divider} />
    </Animated.View>
  );
}

const useStyles = makeStyles((colors) => ({
  section: {
    paddingTop: 18,
  },
  header: {
    minHeight: 48,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
  },
  dayHeading: {
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    flex: 1,
    minWidth: 0,
  },
  dateBadge: {
    width: 40,
    height: 40,
    borderRadius: 20,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.border,
  },
  dateBadgeToday: {
    backgroundColor: colors.brandPrimary,
    borderColor: colors.brandPrimary,
  },
  dateNumber: {
    color: colors.onSurfaceSecondary,
    fontSize: 16,
    fontWeight: "500",
  },
  dateNumberToday: {
    color: colors.onBrandPrimary,
  },
  dayMeta: {
    flex: 1,
    minWidth: 0,
  },
  weekdayLine: {
    flexDirection: "row",
    alignItems: "center",
    gap: 7,
  },
  weekday: {
    color: colors.onSurface,
    fontSize: 16,
    lineHeight: 21,
    fontWeight: "500",
  },
  weekdayToday: {
    color: colors.onSurface,
  },
  todayDot: {
    width: 5,
    height: 5,
    borderRadius: 3,
    backgroundColor: colors.brandPrimary,
  },
  dateCaption: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
    marginTop: 1,
  },
  dateCaptionToday: {
    color: colors.accentText,
    fontWeight: "500",
  },
  addButton: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
    marginRight: -8,
  },
  taskList: {
    paddingLeft: 52,
    paddingTop: 2,
    paddingBottom: 6,
  },
  emptyAction: {
    minHeight: 44,
    justifyContent: "center",
    alignSelf: "flex-start",
    paddingRight: 16,
  },
  emptyText: {
    color: colors.muted,
    fontSize: 14,
    fontWeight: "400",
  },
  completedHint: {
    minHeight: 36,
    justifyContent: "center",
    alignSelf: "flex-start",
    paddingRight: 12,
  },
  completedHintText: {
    color: colors.muted,
    fontSize: 12,
    fontWeight: "400",
  },
  divider: {
    height: 1,
    backgroundColor: colors.divider,
    marginTop: 8,
  },
  pressed: {
    opacity: 0.55,
  },
}));
