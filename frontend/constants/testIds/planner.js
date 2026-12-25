export const PLANNER = {
  screen: "weekly-planner",
  loading: "planner-loading",
  header: "planner-header",
  monthTrigger: "month-picker-trigger",
  monthLabel: "month-label",
  settingsButton: "open-settings",
  todayButton: "go-to-today",
  previousWeekButton: "previous-week",
  nextWeekButton: "next-week",
  completedToggle: "toggle-completed-tasks",
  fab: "add-task-button",
  emptyState: "empty-week-note",
  daySection: (date) => `day-section-${date}`,
  dayAdd: (date) => `day-add-${date}`,
  dayEmptyAdd: (date) => `day-empty-add-${date}`,
  taskToggle: (id) => `task-toggle-${id}`,
  taskEdit: (id) => `task-edit-${id}`,
  taskMore: (id) => `task-more-${id}`,
  undoToast: "undo-toast",
  undoButton: "undo-toast-button",
  toastDismiss: "undo-toast-dismiss",
};

export const TASK_EDITOR = {
  modal: "task-editor-modal",
  close: "task-editor-close",
  titleInput: "task-title-input",
  notesInput: "task-notes-input",
  dateOption: (date) => `task-date-${date}`,
  reminderSwitch: "reminder-switch",
  reminderTimeInput: "reminder-time-input",
  reminderPreset: (time) => `reminder-preset-${time}`,
  reminderError: "reminder-error",
  reminderWarning: "reminder-warning",
  deleteButton: "task-editor-delete",
  saveButton: "task-save",
};

export const MOVE_SHEET = {
  modal: "move-task-modal",
  close: "move-task-close",
  prevWeek: "move-task-prev-week",
  nextWeek: "move-task-next-week",
  dayOption: (date) => `move-task-${date}`,
  quickToday: "move-task-quick-today",
  quickTomorrow: "move-task-quick-tomorrow",
  quickNextWeek: "move-task-quick-next-week",
  editButton: "move-task-edit",
  deleteButton: "move-task-delete",
};

export const CALENDAR_PICKER = {
  modal: "calendar-picker-modal",
  close: "calendar-picker-close",
  prevMonth: "calendar-prev-month",
  nextMonth: "calendar-next-month",
  monthTitle: "calendar-month-title",
  dayCell: (date) => `calendar-day-${date}`,
  todayButton: "calendar-go-today",
};

export const SETTINGS = {
  modal: "settings-modal",
  close: "settings-close",
  themeOption: (value) => `settings-theme-${value}`,
  weekStartOption: (label) => `settings-week-start-${label.toLowerCase()}`,
  notificationsRow: "settings-notifications",
  openSystemSettings: "settings-open-system-settings",
  replayMotionToggle: "settings-replay-motion",
  version: "settings-version",
};
