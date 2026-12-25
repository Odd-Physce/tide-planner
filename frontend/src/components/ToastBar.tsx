import { Ionicons } from "@expo/vector-icons";
import { Pressable, Text, View } from "react-native";
import Animated, { FadeInDown, FadeOutDown } from "react-native-reanimated";

import { PLANNER } from "@/constants/testIds";
import { makeStyles, useTheme } from "@/src/theme";

type Props = {
  message: string;
  actionLabel?: string;
  bottomOffset: number;
  onAction?: () => void;
  onDismiss: () => void;
};

export function ToastBar({ message, actionLabel, bottomOffset, onAction, onDismiss }: Props) {
  const styles = useStyles();
  const { colors } = useTheme();

  return (
    <Animated.View
      entering={FadeInDown.duration(180)}
      exiting={FadeOutDown.duration(160)}
      testID={PLANNER.undoToast}
      style={[styles.wrap, { bottom: bottomOffset }]}
    >
      <View style={styles.bar}>
        <Text style={styles.message} numberOfLines={2}>
          {message}
        </Text>
        <View style={styles.actions}>
          {actionLabel && onAction ? (
            <Pressable
              testID={PLANNER.undoButton}
              onPress={onAction}
              accessibilityRole="button"
              accessibilityLabel={actionLabel}
              style={({ pressed }) => [styles.actionButton, pressed && styles.pressed]}
            >
              <Text style={styles.actionText}>{actionLabel}</Text>
            </Pressable>
          ) : null}
          <Pressable
            testID={PLANNER.toastDismiss}
            onPress={onDismiss}
            accessibilityRole="button"
            accessibilityLabel="Dismiss message"
            hitSlop={8}
            style={({ pressed }) => [styles.dismissButton, pressed && styles.pressed]}
          >
            <Ionicons name="close" size={16} color={colors.onSurfaceInverse} />
          </Pressable>
        </View>
      </View>
    </Animated.View>
  );
}

const useStyles = makeStyles((colors) => ({
  wrap: {
    position: "absolute",
    left: 20,
    right: 20,
    alignItems: "center",
  },
  bar: {
    width: "100%",
    maxWidth: 520,
    minHeight: 48,
    borderRadius: 12,
    backgroundColor: colors.surfaceInverse,
    paddingHorizontal: 14,
    paddingVertical: 10,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 12,
  },
  message: {
    flex: 1,
    color: colors.onSurfaceInverse,
    fontSize: 13,
    lineHeight: 18,
    fontWeight: "400",
  },
  actions: {
    flexDirection: "row",
    alignItems: "center",
    gap: 6,
  },
  actionButton: {
    minHeight: 32,
    paddingHorizontal: 10,
    justifyContent: "center",
  },
  actionText: {
    color: colors.accentOnInverse,
    fontSize: 13,
    fontWeight: "500",
  },
  dismissButton: {
    width: 28,
    height: 28,
    alignItems: "center",
    justifyContent: "center",
  },
  pressed: {
    opacity: 0.65,
  },
}));
