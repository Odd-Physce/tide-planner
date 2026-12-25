import { Ionicons } from "@expo/vector-icons";
import { Pressable, Text, View } from "react-native";
import Animated, {
  FadeInDown,
  useAnimatedStyle,
  useSharedValue,
  withSequence,
  withSpring,
} from "react-native-reanimated";

import { PLANNER } from "@/constants/testIds";
import { formatReminder } from "@/src/planner/date-utils";
import type { Task } from "@/src/planner/types";
import { makeStyles, useTheme } from "@/src/theme";

type Props = {
  task: Task;
  index: number;
  onToggle: () => void;
  onEdit: () => void;
  onMore: () => void;
};

export function TaskRow({ task, index, onToggle, onEdit, onMore }: Props) {
  const styles = useStyles();
  const { colors } = useTheme();
  const scale = useSharedValue(1);

  const checkboxAnimatedStyle = useAnimatedStyle(() => ({
    transform: [{ scale: scale.value }],
  }));

  const handleToggle = () => {
    scale.set(
      withSequence(
        withSpring(0.82, { damping: 15, stiffness: 400 }),
        withSpring(1, { damping: 12, stiffness: 280 }),
      ),
    );
    onToggle();
  };

  return (
    <Animated.View entering={FadeInDown.delay(Math.min(index * 28, 180)).duration(220)}>
      <View style={styles.row}>
        <Pressable
          onPress={handleToggle}
          testID={PLANNER.taskToggle(task.id)}
          accessibilityRole="checkbox"
          accessibilityState={{ checked: task.completed }}
          accessibilityLabel={`${task.completed ? "Reopen" : "Complete"} ${task.title}`}
          hitSlop={6}
          style={styles.checkboxHitTarget}
        >
          <Animated.View
            style={[
              styles.checkbox,
              task.completed && styles.checkboxDone,
              checkboxAnimatedStyle,
            ]}
          >
            {task.completed ? (
              <Ionicons name="checkmark" size={14} color={colors.onBrandPrimary} />
            ) : null}
          </Animated.View>
        </Pressable>

        <Pressable
          onPress={onEdit}
          onLongPress={onMore}
          testID={PLANNER.taskEdit(task.id)}
          delayLongPress={340}
          accessibilityRole="button"
          accessibilityLabel={`Edit ${task.title}`}
          accessibilityHint="Long press for move and delete actions"
          style={({ pressed }) => [styles.taskBody, pressed && styles.bodyPressed]}
        >
          <Text
            style={[styles.title, task.completed && styles.completedTitle]}
            numberOfLines={3}
          >
            {task.title}
          </Text>
          {task.notes || task.reminderAt ? (
            <View style={styles.metaRow}>
              {task.reminderAt ? (
                <View style={styles.reminder}>
                  <Ionicons
                    name="notifications-outline"
                    size={12}
                    color={task.completed ? colors.borderStrong : colors.muted}
                  />
                  <Text
                    style={[
                      styles.reminderText,
                      task.completed && styles.completedMeta,
                    ]}
                  >
                    {formatReminder(task.reminderAt)}
                  </Text>
                </View>
              ) : null}
              {task.notes ? (
                <Text
                  style={[styles.notePreview, task.completed && styles.completedMeta]}
                  numberOfLines={1}
                >
                  {task.notes}
                </Text>
              ) : null}
            </View>
          ) : null}
        </Pressable>

        <Pressable
          onPress={onMore}
          testID={PLANNER.taskMore(task.id)}
          accessibilityRole="button"
          accessibilityLabel={`More actions for ${task.title}`}
          hitSlop={4}
          style={({ pressed }) => [styles.moreButton, pressed && styles.pressed]}
        >
          <Ionicons name="ellipsis-horizontal" size={17} color={colors.muted} />
        </Pressable>
      </View>
    </Animated.View>
  );
}

const useStyles = makeStyles((colors) => ({
  row: {
    minHeight: 48,
    flexDirection: "row",
    alignItems: "flex-start",
    paddingVertical: 2,
  },
  checkboxHitTarget: {
    width: 44,
    height: 44,
    marginLeft: -10,
    alignItems: "center",
    justifyContent: "center",
  },
  checkbox: {
    width: 22,
    height: 22,
    borderRadius: 11,
    borderWidth: 1.4,
    borderColor: colors.borderStrong,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
  },
  checkboxDone: {
    backgroundColor: colors.brandPrimary,
    borderColor: colors.brandPrimary,
  },
  taskBody: {
    flex: 1,
    minHeight: 44,
    justifyContent: "center",
    paddingVertical: 10,
    paddingLeft: 2,
    paddingRight: 6,
  },
  title: {
    color: colors.onSurface,
    fontSize: 16,
    lineHeight: 22,
    fontWeight: "400",
  },
  completedTitle: {
    color: colors.muted,
    textDecorationLine: "line-through",
  },
  metaRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    marginTop: 3,
    flexWrap: "wrap",
  },
  reminder: {
    flexDirection: "row",
    alignItems: "center",
    gap: 4,
  },
  reminderText: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
  },
  notePreview: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: "400",
    flexShrink: 1,
  },
  completedMeta: {
    color: colors.borderStrong,
  },
  moreButton: {
    width: 44,
    height: 44,
    marginRight: -10,
    alignItems: "center",
    justifyContent: "center",
  },
  pressed: {
    opacity: 0.5,
  },
  bodyPressed: {
    opacity: 0.62,
  },
}));
