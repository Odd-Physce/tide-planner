import { addDays, format } from "date-fns";
import * as Haptics from "expo-haptics";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  AccessibilityInfo,
  AppState,
  Pressable,
  StyleSheet,
  Text,
  useWindowDimensions,
  View,
} from "react-native";
import Animated, {
  cancelAnimation,
  Easing,
  runOnJS,
  useAnimatedStyle,
  useSharedValue,
  withTiming,
  type SharedValue,
} from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";

import { APP_DISPLAY_NAME } from "@/src/config/app";
import { BRAND_COLORS, BRAND_MOTION } from "@/src/config/brand";
import { shouldSuppressResumeAnimation } from "@/src/planner/resumeGuard";
import { fonts, useTheme } from "@/src/theme";
import { storage } from "@/src/utils/storage";

const TOTAL_SECONDS = BRAND_MOTION.totalDurationMs / 1000;
const DAY_COUNT = 7;

// --- Worklet easing helpers ---
const clamp01 = (v: number) => {
  "worklet";
  return v < 0 ? 0 : v > 1 ? 1 : v;
};

const seg = (t: number, start: number, end: number) => {
  "worklet";
  if (end <= start) return t >= end ? 1 : 0;
  return clamp01((t - start) / (end - start));
};

const easeOutCubic = (v: number) => {
  "worklet";
  const t = clamp01(v);
  return 1 - Math.pow(1 - t, 3);
};

const easeOutQuart = (v: number) => {
  "worklet";
  const t = clamp01(v);
  return 1 - Math.pow(1 - t, 4);
};

const easeOutExpo = (v: number) => {
  "worklet";
  const t = clamp01(v);
  return t >= 1 ? 1 : 1 - Math.pow(2, -10 * t);
};

const easeInOutCubic = (v: number) => {
  "worklet";
  const t = clamp01(v);
  return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
};

type DayTickProps = {
  index: number;
  isToday: boolean;
  dialSize: number;
  timeline: SharedValue<number>;
  color: string;
};

function DayTick({ index, isToday, dialSize, timeline, color }: DayTickProps) {
  // Position evenly around the perimeter, index 0 at 12 o'clock (-90°)
  const angleDeg = -90 + (index * 360) / DAY_COUNT;
  const angleRad = (angleDeg * Math.PI) / 180;
  const radius = dialSize * 0.5 + 14;
  const tickW = isToday ? 16 : 9;
  const tickH = isToday ? 3.5 : 2;
  const start = 0.48 + index * 0.065;

  const animatedStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const p = easeOutCubic(seg(t, start, start + 0.34));
    const slide = (1 - p) * -7;
    return {
      opacity: isToday ? p : p * 0.42,
      transform: [
        { translateX: Math.cos(angleRad) * (radius + slide) },
        { translateY: Math.sin(angleRad) * (radius + slide) },
        { rotate: `${angleDeg}deg` },
        { scaleX: 0.4 + 0.6 * p },
      ],
    };
  });

  return (
    <Animated.View
      style={[
        {
          position: "absolute",
          width: tickW,
          height: tickH,
          borderRadius: tickH / 2,
          backgroundColor: color,
        },
        animatedStyle,
      ]}
    />
  );
}

type Props = {
  ready: boolean;
};

/**
 * "The Focal Week" — crisp, tactile Swiss-watch opening sequence (~3.85s).
 * Zero external sprites, zero fake 3D, 100% GPU-composited native geometry & typography:
 *
 *   0.00–0.60s  Horizon           (razor-thin line slices across center)
 *   0.30–1.45s  Optical bezel     (7 day ticks awaken; cobalt jewel orbits to TODAY)
 *   0.85–2.25s  Live date drum    (real odometer rolls to today's date + haptic tick)
 *   2.25–3.05s  Wordmark lockup   (dial lifts; editorial serif name rises via mask)
 *   3.05–3.85s  Loupe reveal      (aperture expands cleanly into the live planner)
 */
export function OpeningOverlay({ ready }: Props) {
  const { scheme, colors } = useTheme();
  const insets = useSafeAreaInsets();
  const { width, height } = useWindowDimensions();

  const [visible, setVisible] = useState(true);
  const [blocking, setBlocking] = useState(true);
  const [isFullSequence, setIsFullSequence] = useState(true);

  // Snapshot today's real date for the live odometer drum & weekday bezel lock
  const todayInfo = useMemo(() => {
    const now = new Date();
    // Monday-first index (0 = Mon ... 6 = Sun)
    const weekdayIndex = (now.getDay() + 6) % 7;
    const drumDates = [3, 2, 1, 0].map((offset) =>
      format(addDays(now, -offset), "d"),
    );
    const caption = format(now, "EEEE · MMMM").toUpperCase();
    return { weekdayIndex, drumDates, caption };
  }, []);

  const timeline = useSharedValue(0);
  const exitOverrideOpacity = useSharedValue(1);

  const hasPlayedColdRef = useRef(false);
  const reduceMotionRef = useRef(false);
  const backgroundAtRef = useRef<number | null>(null);
  const runIdRef = useRef(0);
  const hapticTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const releaseTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const failsafeTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  // Responsive optical dial proportions (compact phones through tablets)
  const dialSize = Math.round(
    Math.min(Math.max(Math.min(width, height) * 0.44, 152), 204),
  );
  const drumRowHeight = Math.round(dialSize * 0.44);
  const drumFontSize = Math.round(dialSize * 0.37);
  const jewelOrbitRadius = dialSize * 0.5;
  const targetAngleRad =
    ((-90 + (todayInfo.weekdayIndex * 360) / DAY_COUNT) * Math.PI) / 180;
  // Smooth clockwise sweep of at least ~360° ending precisely on today's tick!
  const startAngleRad = -Math.PI * 0.5 - Math.PI * 1.15;
  const endAngleRad =
    targetAngleRad <= startAngleRad + 0.5
      ? targetAngleRad + Math.PI * 2
      : targetAngleRad;

  const clearTimers = useCallback(() => {
    if (hapticTimerRef.current) {
      clearTimeout(hapticTimerRef.current);
      hapticTimerRef.current = null;
    }
    if (releaseTimerRef.current) {
      clearTimeout(releaseTimerRef.current);
      releaseTimerRef.current = null;
    }
    if (failsafeTimerRef.current) {
      clearTimeout(failsafeTimerRef.current);
      failsafeTimerRef.current = null;
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    void AccessibilityInfo.isReduceMotionEnabled()
      .then((enabled) => {
        if (mounted) reduceMotionRef.current = enabled;
      })
      .catch(() => undefined);

    const sub = AccessibilityInfo.addEventListener("reduceMotionChanged", (enabled) => {
      reduceMotionRef.current = enabled;
    });

    return () => {
      mounted = false;
      sub.remove();
      clearTimers();
    };
  }, [clearTimers]);

  const finishSequence = useCallback(
    (runId: number) => {
      if (runId !== runIdRef.current) return;
      clearTimers();
      setBlocking(false);
      setVisible(false);
    },
    [clearTimers],
  );

  const releaseTouch = useCallback((runId: number) => {
    if (runId !== runIdRef.current) return;
    setBlocking(false);
  }, []);

  const handleSkip = useCallback(() => {
    const runId = ++runIdRef.current;
    clearTimers();
    cancelAnimation(timeline);
    cancelAnimation(exitOverrideOpacity);
    setBlocking(false);
    exitOverrideOpacity.set(
      withTiming(
        0,
        { duration: 140, easing: Easing.out(Easing.cubic) },
        (finished) => {
          if (finished) runOnJS(finishSequence)(runId);
        },
      ),
    );
    failsafeTimerRef.current = setTimeout(() => finishSequence(runId), 300);
  }, [clearTimers, exitOverrideOpacity, finishSequence, timeline]);

  const startSequence = useCallback(() => {
    const runId = ++runIdRef.current;
    clearTimers();
    cancelAnimation(timeline);
    cancelAnimation(exitOverrideOpacity);

    const reduced = reduceMotionRef.current;
    exitOverrideOpacity.set(1);

    if (reduced) {
      // Reduced motion: brief calm fade straight into the planner.
      setIsFullSequence(false);
      setVisible(true);
      setBlocking(false);
      timeline.set(2.9 / TOTAL_SECONDS);
      exitOverrideOpacity.set(
        withTiming(
          0,
          {
            duration: BRAND_MOTION.reducedMotionDurationMs,
            easing: Easing.out(Easing.cubic),
          },
          (finished) => {
            if (finished) runOnJS(finishSequence)(runId);
          },
        ),
      );
      failsafeTimerRef.current = setTimeout(
        () => finishSequence(runId),
        BRAND_MOTION.reducedMotionDurationMs + 240,
      );
      return;
    }

    setIsFullSequence(true);
    setVisible(true);
    setBlocking(true);
    timeline.set(0);
    timeline.set(
      withTiming(
        1,
        { duration: BRAND_MOTION.totalDurationMs, easing: Easing.linear },
        (finished) => {
          if (finished) runOnJS(finishSequence)(runId);
        },
      ),
    );

    // Whisper-crisp mechanical tick right as the date drum locks onto TODAY
    hapticTimerRef.current = setTimeout(() => {
      if (runId === runIdRef.current && !reduceMotionRef.current) {
        void Haptics.selectionAsync().catch(() => undefined);
      }
    }, Math.round(BRAND_MOTION.lockTickSec * 1000));

    // Release touch as the loupe opens so the planner feels instantaneous
    releaseTimerRef.current = setTimeout(() => releaseTouch(runId), 3050);
    // Hard failsafe ensures the planner is never blocked
    failsafeTimerRef.current = setTimeout(
      () => finishSequence(runId),
      BRAND_MOTION.totalDurationMs + 500,
    );
  }, [clearTimers, exitOverrideOpacity, finishSequence, releaseTouch, timeline]);

  useEffect(() => {
    if (!ready || hasPlayedColdRef.current) return;
    hasPlayedColdRef.current = true;
    startSequence();
  }, [ready, startSequence]);

  useEffect(() => {
    const subscription = AppState.addEventListener("change", (nextState) => {
      if (nextState === "background") {
        backgroundAtRef.current = Date.now();
        return;
      }
      if (nextState === "active" && backgroundAtRef.current !== null) {
        const elapsed = Date.now() - backgroundAtRef.current;
        backgroundAtRef.current = null;
        if (!hasPlayedColdRef.current) return;
        if (elapsed < BRAND_MOTION.minBackgroundMsForResume) return;
        if (shouldSuppressResumeAnimation()) return;

        void storage
          .getItem<boolean>(
            BRAND_MOTION.replayOnResumeStorageKey,
            BRAND_MOTION.defaultReplayOnResume,
          )
          .then((enabled) => {
            if (enabled === true) startSequence();
          });
      }
    });
    return () => subscription.remove();
  }, [startSequence]);

  // --- Overlay exit fade (Act V: 3.05s - 3.85s) ---
  const overlayStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const exitFade = 1 - easeInOutCubic(seg(t, 3.12, 3.82));
    return {
      opacity: exitFade * exitOverrideOpacity.value,
    };
  });

  // --- Act I: Hairline Horizon Line ---
  const horizonStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const grow = easeOutQuart(seg(t, 0.0, 0.56));
    const melt = 1 - easeInOutCubic(seg(t, 2.15, 2.68));
    return {
      opacity: grow * melt,
      transform: [{ scaleX: grow }],
    };
  });

  // --- Dial container: bloom (0.30-1.0s), lift for wordmark (2.25-2.85s), loupe expand (3.05-3.85s) ---
  const dialGroupStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const bloom = easeOutExpo(seg(t, 0.28, 1.05));
    const lockSettle = Math.sin(seg(t, 2.02, 2.28) * Math.PI) * 0.025;
    const lift = easeInOutCubic(seg(t, 2.22, 2.82));
    const loupe = easeInOutCubic(seg(t, 3.05, 3.85));

    const scale =
      (0.72 + 0.28 * bloom + lockSettle) * (1 - 0.26 * lift) * (1 + 4.4 * loupe);
    const ty = -dialSize * 0.28 * lift * (1 - loupe);

    return {
      opacity: clamp01(bloom * 1.4) * (1 - easeOutCubic(seg(t, 3.3, 3.82))),
      transform: [{ translateY: ty }, { scale }],
    };
  });

  // --- Outer precision bezel ring ---
  const ringStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const p = easeOutExpo(seg(t, 0.3, 1.15));
    return {
      opacity: clamp01(p * 1.25),
      transform: [{ scale: 0.84 + 0.16 * p }],
    };
  });

  // --- Orbiting Cobalt Jewel (sweeps smoothly around bezel, locks onto TODAY!) ---
  const jewelStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const appear = easeOutCubic(seg(t, 0.42, 0.72));
    const orbitP = easeOutExpo(seg(t, 0.42, 2.08));
    const ang = startAngleRad + (endAngleRad - startAngleRad) * orbitP;
    const pulse = 1 + Math.sin(seg(t, 2.04, 2.34) * Math.PI) * 0.28;
    return {
      opacity: appear,
      transform: [
        { translateX: Math.cos(ang) * jewelOrbitRadius },
        { translateY: Math.sin(ang) * jewelOrbitRadius },
        { scale: (0.65 + 0.35 * appear) * pulse },
      ],
    };
  });

  // --- Act III: Live Today Odometer Date Drum ---
  const drumStripStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const roll = easeOutQuart(seg(t, 0.82, 2.08));
    const targetY = -3 * drumRowHeight; // rows: [today-3, today-2, today-1, TODAY]
    return {
      transform: [{ translateY: roll * targetY }],
    };
  });

  const drumFadeStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const appear = easeOutCubic(seg(t, 0.74, 1.05));
    const fadeLoupe = 1 - easeOutCubic(seg(t, 3.05, 3.42));
    return {
      opacity: appear * fadeLoupe,
    };
  });

  // --- Live weekday/month micro-caption ---
  const captionStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const appear = easeOutCubic(seg(t, 1.72, 2.15));
    const exit = 1 - easeOutCubic(seg(t, 2.24, 2.6));
    return {
      opacity: appear * exit,
      transform: [{ translateY: (1 - appear) * 8 }],
    };
  });

  // --- Act IV: Masked Editorial Wordmark Lockup ---
  const wordmarkStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const reveal = easeOutCubic(seg(t, 2.34, 2.95));
    const exit = 1 - easeOutCubic(seg(t, 3.08, 3.48));
    return {
      opacity: reveal * exit,
      letterSpacing: 3.0 - 2.6 * reveal,
      transform: [{ translateY: (1 - reveal) * 28 }],
    };
  });

  const skipStyle = useAnimatedStyle(() => {
    const t = timeline.value * TOTAL_SECONDS;
    const show = easeOutCubic(seg(t, 0.18, 0.45));
    const hide = 1 - easeOutCubic(seg(t, 2.95, 3.25));
    return { opacity: show * hide * exitOverrideOpacity.value };
  });

  if (!visible) return null;

  const isDark = scheme === "dark";
  const canvasBg = isDark ? BRAND_COLORS.darkBackground : BRAND_COLORS.lightBackground;
  const fgColor = isDark ? BRAND_COLORS.darkForeground : BRAND_COLORS.lightForeground;
  const ruleColor = isDark ? BRAND_COLORS.darkRule : BRAND_COLORS.lightRule;
  const mutedColor = isDark ? BRAND_COLORS.darkMuted : BRAND_COLORS.lightMuted;
  const cobalt = BRAND_COLORS.cobalt;

  return (
    <Animated.View
      testID="opening-motion-overlay"
      pointerEvents={blocking ? "auto" : "none"}
      style={[styles.overlay, { backgroundColor: canvasBg }, overlayStyle]}
    >
      {/* Razor-thin horizon line */}
      <Animated.View
        style={[
          styles.horizon,
          { backgroundColor: ruleColor },
          horizonStyle,
        ]}
      />

      {/* Focal Week Astronomical Dial */}
      <Animated.View
        style={[
          styles.dialGroup,
          { width: dialSize, height: dialSize },
          dialGroupStyle,
        ]}
      >
        {/* Crisp monochrome bezel ring */}
        <Animated.View
          style={[
            styles.bezelRing,
            {
              width: dialSize,
              height: dialSize,
              borderRadius: dialSize / 2,
              borderColor: fgColor,
            },
            ringStyle,
          ]}
        />

        {/* 7 calibrated radial day ticks */}
        <View style={styles.tickCenter}>
          {Array.from({ length: DAY_COUNT }, (_, idx) => (
            <DayTick
              key={idx}
              index={idx}
              isToday={idx === todayInfo.weekdayIndex}
              dialSize={dialSize}
              timeline={timeline}
              color={idx === todayInfo.weekdayIndex ? cobalt : fgColor}
            />
          ))}
        </View>

        {/* Orbiting cobalt focal jewel locking onto TODAY */}
        <View style={styles.tickCenter}>
          <Animated.View
            style={[
              styles.jewel,
              { backgroundColor: cobalt, borderColor: canvasBg },
              jewelStyle,
            ]}
          />
        </View>

        {/* Live clipped split-flap date drum inside the aperture */}
        <Animated.View
          style={[
            styles.drumWindow,
            { height: drumRowHeight },
            drumFadeStyle,
          ]}
        >
          <Animated.View style={drumStripStyle}>
            {todayInfo.drumDates.map((num, idx) => (
              <View
                key={`${num}-${idx}`}
                style={[styles.drumRow, { height: drumRowHeight }]}
              >
                <Text
                  style={[
                    styles.drumText,
                    {
                      color: idx === 3 ? fgColor : mutedColor,
                      fontSize: drumFontSize,
                      lineHeight: drumRowHeight,
                    },
                  ]}
                >
                  {num}
                </Text>
              </View>
            ))}
          </Animated.View>
        </Animated.View>
      </Animated.View>

      {/* Quiet live weekday · month whisper beneath dial */}
      <Animated.View
        style={[
          styles.captionWrap,
          { top: height * 0.5 + dialSize * 0.5 + 34 },
          captionStyle,
        ]}
      >
        <Text style={[styles.caption, { color: mutedColor }]}>
          {todayInfo.caption}
        </Text>
      </Animated.View>

      {/* Editorial serif wordmark rising smoothly below lifted dial */}
      <View
        style={[
          styles.wordmarkMask,
          { top: height * 0.5 + dialSize * 0.22 },
        ]}
      >
        <Animated.Text
          testID="opening-wordmark"
          numberOfLines={1}
          adjustsFontSizeToFit
          style={[styles.wordmark, { color: fgColor }, wordmarkStyle]}
        >
          {APP_DISPLAY_NAME}
        </Animated.Text>
      </View>

      {/* Whisper-quiet Skip button */}
      {isFullSequence ? (
        <Animated.View
          style={[
            styles.skipWrap,
            { top: insets.top + 12, right: Math.max(insets.right, 16) },
            skipStyle,
          ]}
        >
          <Pressable
            testID="opening-skip-button"
            onPress={handleSkip}
            accessibilityRole="button"
            accessibilityLabel="Skip opening animation"
            hitSlop={8}
            style={({ pressed }) => [styles.skipButton, pressed && styles.skipPressed]}
          >
            <Text style={[styles.skipText, { color: colors.muted }]}>Skip</Text>
          </Pressable>
        </Animated.View>
      ) : null}
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  overlay: {
    ...StyleSheet.absoluteFill,
    alignItems: "center",
    justifyContent: "center",
    overflow: "hidden",
  },
  horizon: {
    position: "absolute",
    left: 0,
    right: 0,
    height: 1,
  },
  dialGroup: {
    alignItems: "center",
    justifyContent: "center",
  },
  bezelRing: {
    position: "absolute",
    borderWidth: 1.5,
  },
  tickCenter: {
    ...StyleSheet.absoluteFill,
    alignItems: "center",
    justifyContent: "center",
  },
  jewel: {
    width: 12,
    height: 12,
    borderRadius: 6,
    borderWidth: 2,
  },
  drumWindow: {
    overflow: "hidden",
    minWidth: 110,
    alignItems: "center",
  },
  drumRow: {
    alignItems: "center",
    justifyContent: "center",
  },
  drumText: {
    fontFamily: fonts.display,
    fontWeight: "400",
    fontVariant: ["tabular-nums"],
  },
  captionWrap: {
    position: "absolute",
    alignItems: "center",
  },
  caption: {
    fontSize: 11,
    fontWeight: "500",
    letterSpacing: 2.2,
  },
  wordmarkMask: {
    position: "absolute",
    overflow: "hidden",
    paddingHorizontal: 28,
    paddingVertical: 6,
    alignItems: "center",
    justifyContent: "center",
  },
  wordmark: {
    fontFamily: fonts.display,
    fontSize: 30,
    lineHeight: 36,
    fontWeight: "400",
  },
  skipWrap: {
    position: "absolute",
  },
  skipButton: {
    minWidth: 48,
    minHeight: 44,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 12,
  },
  skipPressed: {
    opacity: 0.45,
  },
  skipText: {
    fontSize: 14,
    fontWeight: "500",
    letterSpacing: 0.2,
  },
});
