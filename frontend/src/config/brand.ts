export const BRAND_COLORS = {
  cobalt: "#2457F5",
  cobaltOnDark: "#7EA0FF",
  lightBackground: "#FFFFFF",
  lightForeground: "#111111",
  lightRule: "#E5E5E5",
  lightMuted: "#666666",
  darkBackground: "#000000",
  darkForeground: "#FFFFFF",
  darkRule: "#262626",
  darkMuted: "#9A9A9A",
} as const;

export const BRAND_MOTION = {
  /** Crisp, tactile full opening sequence length in milliseconds (~3.85s) */
  totalDurationMs: 3850,
  /** Timestamp (seconds) when the live date drum locks onto TODAY for haptic tick */
  lockTickSec: 2.08,
  /** Short accessible fade used when system reduced-motion is enabled */
  reducedMotionDurationMs: 260,
  /** Default setting for replaying the opening on genuine background resume */
  defaultReplayOnResume: false,
  /** Minimum time in true background state before considering a resume genuine */
  minBackgroundMsForResume: 1200,
  /** Storage key for the configurable resume-replay preference */
  replayOnResumeStorageKey: "paperweek_replay_motion_on_resume",
} as const;
