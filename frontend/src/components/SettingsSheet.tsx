import { Ionicons } from "@expo/vector-icons";
import Constants from "expo-constants";
import { useEffect, useState } from "react";
import { Linking, Modal, Platform, Pressable, StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { SETTINGS } from "@/constants/testIds";
import { APP_DISPLAY_NAME } from "@/src/config/app";
import { BRAND_MOTION } from "@/src/config/brand";
import type { NotificationPermissionState } from "@/src/planner/notifications";
import type { ThemePreference } from "@/src/theme";
import { fonts, makeStyles, useTheme, useThemeSettings } from "@/src/theme";
import { storage } from "@/src/utils/storage";

type Props = {
  visible: boolean;
  weekStartsOn: 0 | 1;
  permissionState: NotificationPermissionState;
  onClose: () => void;
  onWeekStartChange: (value: 0 | 1) => void;
  onRequestNotifications: () => void;
};

export function SettingsSheet({
  visible,
  weekStartsOn,
  permissionState,
  onClose,
  onWeekStartChange,
  onRequestNotifications,
}: Props) {
  const styles = useStyles();
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const { preference, setPreference } = useThemeSettings();
  const [replayOnResume, setReplayOnResume] = useState<boolean>(
    BRAND_MOTION.defaultReplayOnResume,
  );

  useEffect(() => {
    if (!visible) return;
    let active = true;
    void storage
      .getItem<boolean>(
        BRAND_MOTION.replayOnResumeStorageKey,
        BRAND_MOTION.defaultReplayOnResume,
      )
      .then((saved) => {
        if (active && typeof saved === "boolean") setReplayOnResume(saved);
      });
    return () => {
      active = false;
    };
  }, [visible]);

  const toggleReplayOnResume = () => {
    const next = !replayOnResume;
    setReplayOnResume(next);
    void storage.setItem(BRAND_MOTION.replayOnResumeStorageKey, next);
  };

  const options: { value: ThemePreference; label: string }[] = [
    { value: "light", label: "Light" },
    { value: "dark", label: "Dark" },
    { value: "system", label: "System" },
  ];

  const notificationCaption = permissionState.unsupported
    ? "Available in the Android app"
    : permissionState.granted
      ? "Enabled on this device"
      : permissionState.canAskAgain
        ? "Tap to allow reminders"
        : "Blocked in Android settings";

  const showOpenSettings =
    Platform.OS !== "web" && !permissionState.granted && !permissionState.canAskAgain;

  const appVersion = Constants.expoConfig?.version ?? "1.0.0";

  return (
    <Modal
      visible={visible}
      transparent
      statusBarTranslucent
      navigationBarTranslucent
      animationType="fade"
      onRequestClose={onClose}
    >
      <View testID={SETTINGS.modal} style={styles.overlay}>
        <Pressable
          style={styles.backdrop}
          onPress={onClose}
          accessibilityLabel="Close settings"
        />
        <View style={[styles.sheet, { paddingBottom: Math.max(insets.bottom, 16) + 12 }]}>
          <View style={styles.handle} />
          <View style={styles.header}>
            <View>
              <Text style={styles.kicker}>PREFERENCES</Text>
              <Text style={styles.heading}>Settings</Text>
            </View>
            <Pressable
              testID={SETTINGS.close}
              onPress={onClose}
              accessibilityRole="button"
              accessibilityLabel="Close settings"
              style={({ pressed }) => [styles.closeButton, pressed && styles.pressed]}
            >
              <Ionicons name="close" size={20} color={colors.onSurfaceSecondary} />
            </Pressable>
          </View>

          <Text style={styles.sectionLabel}>APPEARANCE</Text>
          <View style={styles.segmented}>
            {options.map((option) => (
              <Pressable
                testID={SETTINGS.themeOption(option.value)}
                key={option.value}
                onPress={() => setPreference(option.value)}
                accessibilityRole="radio"
                accessibilityLabel={`Theme: ${option.label}`}
                accessibilityState={{ selected: preference === option.value }}
                style={[
                  styles.segment,
                  preference === option.value && styles.segmentActive,
                ]}
              >
                <Text
                  style={[
                    styles.segmentText,
                    preference === option.value && styles.segmentTextActive,
                  ]}
                >
                  {option.label}
                </Text>
              </Pressable>
            ))}
          </View>

          <Text style={styles.sectionLabel}>FIRST DAY OF WEEK</Text>
          <View style={styles.segmented}>
            {[
              { value: 1 as const, label: "Monday" },
              { value: 0 as const, label: "Sunday" },
            ].map((option) => (
              <Pressable
                testID={SETTINGS.weekStartOption(option.label)}
                key={option.label}
                onPress={() => onWeekStartChange(option.value)}
                accessibilityRole="radio"
                accessibilityLabel={`First day of week: ${option.label}`}
                accessibilityState={{ selected: weekStartsOn === option.value }}
                style={[
                  styles.segment,
                  weekStartsOn === option.value && styles.segmentActive,
                ]}
              >
                <Text
                  style={[
                    styles.segmentText,
                    weekStartsOn === option.value && styles.segmentTextActive,
                  ]}
                >
                  {option.label}
                </Text>
              </Pressable>
            ))}
          </View>

          <Text style={styles.sectionLabel}>REMINDERS</Text>
          <Pressable
            testID={SETTINGS.notificationsRow}
            onPress={showOpenSettings ? () => void Linking.openSettings() : onRequestNotifications}
            accessibilityRole="button"
            accessibilityLabel={`Local notifications: ${notificationCaption}`}
            style={({ pressed }) => [styles.settingRow, pressed && styles.pressed]}
          >
            <View style={styles.settingIcon}>
              <Ionicons
                name="notifications-outline"
                size={18}
                color={colors.onSurfaceSecondary}
              />
            </View>
            <View style={styles.settingCopy}>
              <Text style={styles.settingTitle}>Local notifications</Text>
              <Text style={styles.settingCaption}>{notificationCaption}</Text>
            </View>
            <Ionicons
              name={permissionState.granted ? "checkmark-circle" : "chevron-forward"}
              size={19}
              color={permissionState.granted ? colors.success : colors.muted}
            />
          </Pressable>

          {showOpenSettings ? (
            <Pressable
              testID={SETTINGS.openSystemSettings}
              onPress={() => void Linking.openSettings()}
              accessibilityRole="button"
              accessibilityLabel="Open Android notification settings"
              style={({ pressed }) => [styles.systemSettingsButton, pressed && styles.pressed]}
            >
              <Text style={styles.systemSettingsText}>Open system settings</Text>
            </Pressable>
          ) : null}

          <Pressable
            testID={SETTINGS.replayMotionToggle}
            onPress={toggleReplayOnResume}
            accessibilityRole="switch"
            accessibilityLabel="Replay opening sequence on app resume"
            accessibilityState={{ checked: replayOnResume }}
            style={({ pressed }) => [styles.settingRow, pressed && styles.pressed]}
          >
            <View style={styles.settingIcon}>
              <Ionicons
                name="sparkles-outline"
                size={18}
                color={colors.onSurfaceSecondary}
              />
            </View>
            <View style={styles.settingCopy}>
              <Text style={styles.settingTitle}>Opening motion on resume</Text>
              <Text style={styles.settingCaption}>
                {replayOnResume ? "Replays after leaving the app" : "Cold launch only"}
              </Text>
            </View>
            <Ionicons
              name={replayOnResume ? "checkmark-circle" : "ellipse-outline"}
              size={19}
              color={replayOnResume ? colors.accentText : colors.muted}
            />
          </Pressable>

          <Text testID={SETTINGS.version} style={styles.footer}>
            {APP_DISPLAY_NAME} {appVersion} · Stored privately on this device.
          </Text>
        </View>
      </View>
    </Modal>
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
    paddingHorizontal: 24,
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
    marginBottom: 24,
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
    fontSize: 25,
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
  sectionLabel: {
    color: colors.muted,
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 1.3,
    marginBottom: 10,
  },
  segmented: {
    flexDirection: "row",
    gap: 8,
    marginBottom: 22,
  },
  segment: {
    minHeight: 44,
    flex: 1,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  segmentActive: {
    backgroundColor: colors.brandTertiary,
    borderColor: colors.brandSecondary,
  },
  segmentText: {
    color: colors.onSurfaceSecondary,
    fontSize: 13,
    fontWeight: "500",
  },
  segmentTextActive: {
    color: colors.onBrandTertiary,
  },
  settingRow: {
    minHeight: 56,
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
    borderTopWidth: 1,
    borderTopColor: colors.divider,
    paddingTop: 12,
  },
  settingIcon: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.surfaceSecondary,
    alignItems: "center",
    justifyContent: "center",
  },
  settingCopy: {
    flex: 1,
  },
  settingTitle: {
    color: colors.onSurface,
    fontSize: 15,
    fontWeight: "500",
  },
  settingCaption: {
    color: colors.muted,
    fontSize: 12,
    fontWeight: "400",
    marginTop: 2,
  },
  systemSettingsButton: {
    marginTop: 12,
    minHeight: 44,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  systemSettingsText: {
    color: colors.accentText,
    fontSize: 13,
    fontWeight: "500",
  },
  footer: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 18,
    textAlign: "center",
    marginTop: 24,
    fontWeight: "400",
  },
  pressed: {
    opacity: 0.58,
  },
}));
