export type Task = {
  id: string;
  title: string;
  notes?: string;
  date: string;
  completed: boolean;
  reminderAt?: string;
  notificationId?: string;
  createdAt: string;
  updatedAt: string;
};

export type TaskDraft = {
  title: string;
  notes?: string;
  date: string;
  reminderTime?: string;
};

export type PlannerSettings = {
  weekStartsOn: 0 | 1;
  notificationsEnabled: boolean;
  showCompleted: boolean;
};

export const defaultPlannerSettings: PlannerSettings = {
  weekStartsOn: 1,
  notificationsEnabled: false,
  showCompleted: true,
};

export const makeId = () => `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;
