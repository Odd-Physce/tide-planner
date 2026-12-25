import { isRunningInExpoGo } from "expo";
import * as Notifications from "expo-notifications";
import { AndroidImportance } from "expo-notifications";
import { Platform } from "react-native";

import { APP_DISPLAY_NAME } from "@/src/config/app";
import { suppressNextResumeAnimation } from "./resumeGuard";
import type { Task } from "./types";

let configured = false;
let preparePromise: Promise<void> | null = null;

export type NotificationPermissionState = {
  granted: boolean;
  canAskAgain: boolean;
  unsupported: boolean;
};

export async function prepareNotifications(): Promise<void> {
  if (Platform.OS === "web" || configured) return;
  if (preparePromise) return preparePromise;

  preparePromise = (async () => {
    try {
      Notifications.setNotificationHandler({
        handleNotification: async () => ({
          shouldShowAlert: true,
          shouldPlaySound: true,
          shouldSetBadge: false,
          shouldShowBanner: true,
          shouldShowList: true,
        }),
      });

      if (Platform.OS === "android") {
        // Omit `sound` so Android uses the system default notification URI
        // instead of searching for a bundled custom sound named "default".
        await Notifications.setNotificationChannelAsync("reminders", {
          name: "Task reminders",
          importance: AndroidImportance.DEFAULT,
          description: "Gentle local reminders for your weekly tasks.",
        });
      }
      configured = true;
    } catch (error) {
      // Expo Go on newer Android SDKs can reject channel setup; keep the app usable.
      if (!isRunningInExpoGo()) {
        console.warn("[notifications] prepareNotifications failed:", error);
      }
      configured = true;
    } finally {
      preparePromise = null;
    }
  })();

  return preparePromise;
}

export async function getNotificationPermissionState(): Promise<NotificationPermissionState> {
  if (Platform.OS === "web") {
    return { granted: false, canAskAgain: false, unsupported: true };
  }
  await prepareNotifications();
  try {
    const current = await Notifications.getPermissionsAsync();
    return {
      granted: current.granted,
      canAskAgain: current.canAskAgain,
      unsupported: false,
    };
  } catch {
    return { granted: false, canAskAgain: false, unsupported: true };
  }
}

export async function requestNotificationAccess(): Promise<NotificationPermissionState> {
  if (Platform.OS === "web") {
    return { granted: false, canAskAgain: false, unsupported: true };
  }
  await prepareNotifications();
  try {
    const current = await Notifications.getPermissionsAsync();
    if (current.granted) {
      return { granted: true, canAskAgain: current.canAskAgain, unsupported: false };
    }
    if (!current.canAskAgain) {
      return { granted: false, canAskAgain: false, unsupported: false };
    }
    suppressNextResumeAnimation();
    const requested = await Notifications.requestPermissionsAsync();
    return {
      granted: requested.granted,
      canAskAgain: requested.canAskAgain,
      unsupported: false,
    };
  } catch {
    return { granted: false, canAskAgain: false, unsupported: true };
  }
}

export async function scheduleTaskReminder(task: Task): Promise<string | undefined> {
  if (Platform.OS === "web" || !task.reminderAt || task.completed) return undefined;
  const triggerDate = new Date(task.reminderAt);
  if (Number.isNaN(triggerDate.getTime()) || triggerDate.getTime() <= Date.now()) {
    return undefined;
  }
  const permission = await getNotificationPermissionState();
  if (!permission.granted) return undefined;

  try {
    return await Notifications.scheduleNotificationAsync({
      content: {
        title: APP_DISPLAY_NAME,
        body: task.title,
        data: { taskId: task.id, date: task.date },
      },
      trigger: {
        type: Notifications.SchedulableTriggerInputTypes.DATE,
        date: triggerDate,
        channelId: "reminders",
      },
    });
  } catch {
    return undefined;
  }
}

export async function cancelTaskReminder(notificationId?: string) {
  if (Platform.OS === "web" || !notificationId) return;
  try {
    await Notifications.cancelScheduledNotificationAsync(notificationId);
  } catch {
    // Ignore stale notification ids removed by the OS.
  }
}

/**
 * Reconciles persisted upcoming task reminders with the OS scheduler.
 * Helps recover after timezone changes, app restores, or permission changes.
 */
export async function reconcileScheduledReminders(tasks: Task[]): Promise<Task[]> {
  if (Platform.OS === "web") return tasks;
  const permission = await getNotificationPermissionState();
  if (!permission.granted) return tasks;

  let scheduled: Notifications.NotificationRequest[] = [];
  try {
    scheduled = await Notifications.getAllScheduledNotificationsAsync();
  } catch {
    return tasks;
  }
  const scheduledIds = new Set(scheduled.map((item) => item.identifier));

  let changed = false;
  const updated: Task[] = [];

  for (const task of tasks) {
    const hasFutureReminder =
      !task.completed &&
      Boolean(task.reminderAt) &&
      new Date(task.reminderAt!).getTime() > Date.now();

    if (hasFutureReminder && (!task.notificationId || !scheduledIds.has(task.notificationId))) {
      const nextId = await scheduleTaskReminder(task);
      if (nextId !== task.notificationId) {
        changed = true;
        updated.push({ ...task, notificationId: nextId });
        continue;
      }
    }

    if (!hasFutureReminder && task.notificationId && scheduledIds.has(task.notificationId)) {
      await cancelTaskReminder(task.notificationId);
      changed = true;
      updated.push({ ...task, notificationId: undefined });
      continue;
    }

    updated.push(task);
  }

  return changed ? updated : tasks;
}
