import Constants from "expo-constants";

/**
 * Single central display-name configuration for PaperWeek.
 * To rename the app, update `expo.name` in `frontend/app.json` (and the fallback below).
 * Do NOT change the Android package name, application ID, or storage keys when renaming.
 */
export const APP_DISPLAY_NAME =
  Constants.expoConfig?.name?.trim() || "PaperWeek";
