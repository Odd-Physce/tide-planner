import { storage } from "@/src/utils/storage";

import { defaultPlannerSettings, type PlannerSettings, type Task } from "./types";

const TASKS_KEY = "paperweek_tasks_v1";
const SETTINGS_KEY = "paperweek_settings_v1";

function isValidTask(value: unknown): value is Task {
  if (!value || typeof value !== "object") return false;
  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.id === "string" &&
    typeof candidate.title === "string" &&
    typeof candidate.date === "string" &&
    typeof candidate.completed === "boolean" &&
    typeof candidate.createdAt === "string" &&
    typeof candidate.updatedAt === "string"
  );
}

export async function loadTasks(): Promise<Task[]> {
  const raw = await storage.getItem(TASKS_KEY, "");
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw) as unknown;
    return Array.isArray(parsed) ? parsed.filter(isValidTask) : [];
  } catch {
    return [];
  }
}

export async function saveTasks(tasks: Task[]) {
  return storage.setItem(TASKS_KEY, JSON.stringify(tasks));
}

export async function loadPlannerSettings(): Promise<PlannerSettings> {
  const raw = await storage.getItem(SETTINGS_KEY, "");
  if (!raw) return defaultPlannerSettings;
  try {
    const parsed = JSON.parse(raw) as Partial<PlannerSettings>;
    return {
      weekStartsOn: parsed.weekStartsOn === 0 ? 0 : 1,
      notificationsEnabled: parsed.notificationsEnabled === true,
      showCompleted: parsed.showCompleted !== false,
    };
  } catch {
    return defaultPlannerSettings;
  }
}

export async function savePlannerSettings(settings: PlannerSettings) {
  return storage.setItem(SETTINGS_KEY, JSON.stringify(settings));
}
