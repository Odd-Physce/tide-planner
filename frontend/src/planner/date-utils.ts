import {
  addDays,
  addMonths,
  addWeeks,
  endOfMonth,
  endOfWeek,
  format,
  isSameDay,
  isSameMonth,
  isToday,
  startOfMonth,
  startOfWeek,
} from "date-fns";

export const dateKey = (date: Date) => format(date, "yyyy-MM-dd");

export const parseDateKey = (key: string): Date => {
  const parsed = new Date(`${key}T12:00:00`);
  return Number.isNaN(parsed.getTime()) ? new Date() : parsed;
};

export const getWeekStart = (date: Date, weekStartsOn: 0 | 1) =>
  startOfWeek(date, { weekStartsOn });

export const getWeekDays = (date: Date, weekStartsOn: 0 | 1) => {
  const start = getWeekStart(date, weekStartsOn);
  return Array.from({ length: 7 }, (_, index) => addDays(start, index));
};

export const getMonthGridDays = (monthDate: Date, weekStartsOn: 0 | 1) => {
  const firstOfMonth = startOfMonth(monthDate);
  const lastOfMonth = endOfMonth(monthDate);
  const gridStart = startOfWeek(firstOfMonth, { weekStartsOn });
  const gridEnd = endOfWeek(lastOfMonth, { weekStartsOn });
  const days: Date[] = [];
  let cursor = gridStart;
  while (cursor <= gridEnd) {
    days.push(cursor);
    cursor = addDays(cursor, 1);
  }
  return days;
};

export const moveWeek = (date: Date, direction: -1 | 1) => addWeeks(date, direction);
export const moveMonth = (date: Date, direction: -1 | 1) => addMonths(date, direction);

export const isCurrentDay = (date: Date) => isToday(date);
export const sameDay = (left: Date, right: Date) => isSameDay(left, right);
export const sameMonth = (left: Date, right: Date) => isSameMonth(left, right);

export const getWeekMonthLabel = (weekDays: Date[]) => {
  const first = weekDays[0];
  const last = weekDays[6];
  if (!first || !last) return format(new Date(), "MMMM yyyy");
  if (first.getMonth() === last.getMonth() && first.getFullYear() === last.getFullYear()) {
    return format(first, "MMMM yyyy");
  }
  if (first.getFullYear() === last.getFullYear()) {
    return `${format(first, "MMM")} – ${format(last, "MMM yyyy")}`;
  }
  return `${format(first, "MMM yyyy")} – ${format(last, "MMM yyyy")}`;
};

export const formatReminder = (iso?: string) => {
  if (!iso) return "";
  const parsed = new Date(iso);
  return Number.isNaN(parsed.getTime()) ? "" : format(parsed, "h:mm a");
};

export const isValidTimeString = (value: string) =>
  /^([01]\d|2[0-3]):[0-5]\d$/.test(value.trim());

export const makeReminderIso = (date: string, time?: string): string | undefined => {
  if (!time) return undefined;
  const trimmed = time.trim();
  if (!isValidTimeString(trimmed)) return undefined;
  const [hours, minutes] = trimmed.split(":").map(Number);
  const base = parseDateKey(date);
  base.setHours(hours, minutes, 0, 0);
  return Number.isNaN(base.getTime()) ? undefined : base.toISOString();
};
