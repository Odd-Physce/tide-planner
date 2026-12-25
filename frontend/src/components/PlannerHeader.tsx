import { Ionicons } from "@expo/vector-icons";
import { Pressable, Text, View } from "react-native";

import { PLANNER } from "@/constants/testIds";
import { APP_DISPLAY_NAME } from "@/src/config/app";
import { fonts, makeStyles, useTheme } from "@/src/theme";

type Props = {
  monthLabel: string;
  isCurrentWeek: boolean;
  hasCompletedTasks: boolean;
  showCompleted: boolean;
  onPrevious: () => void;
  onNext: () => void;
  onToday: () => void;
  onOpenCalendar: () => void;
  onToggleCompleted: () => void;
  onSettings: () => void;
};

export function PlannerHeader({
  monthLabel,
  isCurrentWeek,
  hasCompletedTasks,
  showCompleted,
  onPrevious,
  onNext,
  onToday,
  onOpenCalendar,
  onToggleCompleted,
  onSettings,
}: Props) {
  const styles = useStyles();
  const { colors } = useTheme();

  return (
    <View testID={PLANNER.header} style={styles.container}>
      <View style={styles.topLine}>
        <View style={styles.brandBlock}>
          <Text style={styles.eyebrow}>{APP_DISPLAY_NAME.toUpperCase()}</Text>
          <Pressable
            onPress={onOpenCalendar}
            testID={PLANNER.monthTrigger}
            accessibilityRole="button"
            accessibilityLabel={`Open calendar picker, currently ${monthLabel}`}
            style={({ pressed }) => [styles.monthButton, pressed && styles.pressed]}
          >
            <Text
              testID={PLANNER.monthLabel}
              style={styles.month}
              numberOfLines={1}
              adjustsFontSizeToFit
              minimumFontScale={0.75}
            >
              {monthLabel}
            </Text>
            <Ionicons
              name="chevron-down"
              size={18}
              color={colors.muted}
              style={styles.monthChevron}
            />
          </Pressable>
        </View>
        <View style={styles.topActions}>
          {hasCompletedTasks ? (
            <Pressable
              onPress={onToggleCompleted}
              testID={PLANNER.completedToggle}
              accessibilityRole="button"
              accessibilityLabel={showCompleted ? "Hide completed tasks" : "Show completed tasks"}
              style={({ pressed }) => [styles.iconButton, pressed && styles.pressed]}
            >
              <Ionicons
                name={showCompleted ? "eye-outline" : "eye-off-outline"}
                size={20}
                color={colors.onSurfaceSecondary}
              />
            </Pressable>
          ) : null}
          <Pressable
            onPress={onSettings}
            testID={PLANNER.settingsButton}
            accessibilityRole="button"
            accessibilityLabel="Open settings"
            style={({ pressed }) => [styles.iconButton, pressed && styles.pressed]}
          >
            <Ionicons name="options-outline" size={20} color={colors.onSurfaceSecondary} />
          </Pressable>
        </View>
      </View>

      <View style={styles.navigationRow}>
        <Text style={styles.subtitle}>Seven days, one quiet view.</Text>
        <View style={styles.actions}>
          {!isCurrentWeek ? (
            <Pressable
              testID={PLANNER.todayButton}
              onPress={onToday}
              accessibilityRole="button"
              accessibilityLabel="Return to current week"
              style={({ pressed }) => [styles.todayButton, pressed && styles.pressed]}
            >
              <Text style={styles.todayText}>Today</Text>
            </Pressable>
          ) : null}
          <Pressable
            testID={PLANNER.previousWeekButton}
            onPress={onPrevious}
            accessibilityRole="button"
            accessibilityLabel="Previous week"
            style={({ pressed }) => [styles.navButton, pressed && styles.pressed]}
          >
            <Ionicons name="chevron-back" size={19} color={colors.onSurfaceSecondary} />
          </Pressable>
          <Pressable
            testID={PLANNER.nextWeekButton}
            onPress={onNext}
            accessibilityRole="button"
            accessibilityLabel="Next week"
            style={({ pressed }) => [styles.navButton, pressed && styles.pressed]}
          >
            <Ionicons name="chevron-forward" size={19} color={colors.onSurfaceSecondary} />
          </Pressable>
        </View>
      </View>
      <View style={styles.headerRule} />
    </View>
  );
}

const useStyles = makeStyles((colors) => ({
  container: {
    paddingTop: 4,
  },
  topLine: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "flex-start",
    gap: 12,
  },
  brandBlock: {
    flex: 1,
    minWidth: 0,
  },
  eyebrow: {
    color: colors.accentText,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.8,
  },
  monthButton: {
    flexDirection: "row",
    alignItems: "center",
    alignSelf: "flex-start",
    minHeight: 44,
    paddingRight: 6,
    marginTop: 2,
    maxWidth: "100%",
  },
  month: {
    color: colors.onSurface,
    fontFamily: fonts.display,
    fontSize: 28,
    lineHeight: 34,
    fontWeight: "400",
    flexShrink: 1,
  },
  monthChevron: {
    marginLeft: 6,
    marginTop: 3,
  },
  topActions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 8,
    paddingTop: 10,
  },
  iconButton: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.divider,
    backgroundColor: colors.surface,
  },
  navigationRow: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginTop: 8,
    gap: 8,
  },
  subtitle: {
    color: colors.muted,
    fontSize: 13,
    lineHeight: 18,
    fontWeight: "400",
    flexShrink: 1,
  },
  actions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 2,
  },
  todayButton: {
    minHeight: 44,
    justifyContent: "center",
    paddingHorizontal: 10,
  },
  todayText: {
    color: colors.accentText,
    fontSize: 13,
    fontWeight: "500",
  },
  navButton: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
  },
  headerRule: {
    height: 1,
    backgroundColor: colors.border,
    marginTop: 10,
  },
  pressed: {
    opacity: 0.55,
  },
}));
