import { createElement, createContext, useContext, useEffect, useMemo, useState, type PropsWithChildren } from "react";
import { Appearance, Platform, StyleSheet, useColorScheme } from "react-native";

import { storage } from "@/src/utils/storage";

export const fonts = {
  display: Platform.select({
    ios: "Georgia",
    android: "serif",
    default: "Georgia, 'Times New Roman', serif",
  }),
};

export type ColorScheme = "light" | "dark";
export type ThemePreference = ColorScheme | "system";

const light = {
  surface: "#FFFFFF",
  onSurface: "#111111",
  surfaceSecondary: "#F5F5F5",
  onSurfaceSecondary: "#222222",
  surfaceTertiary: "#EBEBEB",
  onSurfaceTertiary: "#404040",
  surfaceInverse: "#111111",
  onSurfaceInverse: "#FFFFFF",
  scrim: "rgba(0, 0, 0, 0.36)",
  muted: "#666666",
  brand: "#2457F5",
  onBrand: "#FFFFFF",
  brandPrimary: "#2457F5",
  onBrandPrimary: "#FFFFFF",
  brandSecondary: "#2457F5",
  onBrandSecondary: "#FFFFFF",
  brandTertiary: "#EBF0FF",
  onBrandTertiary: "#1A42C4",
  accentText: "#2457F5",
  accentOnInverse: "#8AA8FF",
  success: "#1F7A4C",
  onSuccess: "#FFFFFF",
  warning: "#B45309",
  onWarning: "#FFFFFF",
  error: "#C62828",
  onError: "#FFFFFF",
  info: "#2457F5",
  onInfo: "#FFFFFF",
  border: "#E5E5E5",
  borderStrong: "#BDBDBD",
  divider: "#E5E5E5",
};

const dark: ThemeColors = {
  surface: "#000000",
  onSurface: "#FFFFFF",
  surfaceSecondary: "#141414",
  onSurfaceSecondary: "#E8E8E8",
  surfaceTertiary: "#1F1F1F",
  onSurfaceTertiary: "#CCCCCC",
  surfaceInverse: "#FFFFFF",
  onSurfaceInverse: "#000000",
  scrim: "rgba(0, 0, 0, 0.72)",
  muted: "#9A9A9A",
  brand: "#2457F5",
  onBrand: "#FFFFFF",
  brandPrimary: "#2457F5",
  onBrandPrimary: "#FFFFFF",
  brandSecondary: "#6E94FF",
  onBrandSecondary: "#000000",
  brandTertiary: "#131F42",
  onBrandTertiary: "#A8C0FF",
  accentText: "#7EA0FF",
  accentOnInverse: "#2457F5",
  success: "#4ADE80",
  onSuccess: "#000000",
  warning: "#FBBF24",
  onWarning: "#000000",
  error: "#F87171",
  onError: "#000000",
  info: "#7EA0FF",
  onInfo: "#000000",
  border: "#262626",
  borderStrong: "#4A4A4A",
  divider: "#262626",
};

export type ThemeColors = typeof light;
export const defaultScheme = "light" satisfies ColorScheme;
export const defaultPreference = "system" satisfies ThemePreference;
export const themes: { light: ThemeColors; dark: ThemeColors } = { light, dark };

type ThemeContextValue = {
  scheme: ColorScheme;
  preference: ThemePreference;
  colors: ThemeColors;
  ready: boolean;
  setPreference: (preference: ThemePreference) => void;
};

const ThemeContext = createContext<ThemeContextValue>({
  scheme: defaultScheme,
  preference: defaultPreference,
  colors: light,
  ready: false,
  setPreference: () => undefined,
});

export function setColorScheme(scheme: ColorScheme | null) {
  Appearance.setColorScheme?.(scheme ?? "unspecified");
}

export function ThemeProvider({ children }: PropsWithChildren) {
  const system = useColorScheme();
  const [preference, setPreferenceState] = useState<ThemePreference>(defaultPreference);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    void storage
      .getItem<string>("paperweek_theme", defaultPreference)
      .then((saved) => {
        if (saved === "light" || saved === "dark" || saved === "system") {
          setPreferenceState(saved);
        }
      })
      .finally(() => {
        setReady(true);
      });
  }, []);

  const scheme: ColorScheme =
    preference === "system" ? (system === "dark" ? "dark" : "light") : preference;

  useEffect(() => {
    setColorScheme(preference === "system" ? null : preference);
  }, [preference]);

  const setPreference = (next: ThemePreference) => {
    setPreferenceState(next);
    void storage.setItem("paperweek_theme", next);
  };

  const value = useMemo(
    () => ({
      scheme,
      preference,
      colors: themes[scheme],
      ready,
      setPreference,
    }),
    [preference, ready, scheme],
  );

  return createElement(ThemeContext.Provider, { value }, children);
}

export function useTheme(): { scheme: ColorScheme; colors: ThemeColors } {
  const { scheme, colors } = useContext(ThemeContext);
  return { scheme, colors };
}

export function useThemeSettings() {
  return useContext(ThemeContext);
}

export function makeStyles<T extends Record<string, object>>(
  factory: (colors: ThemeColors) => T,
): () => Record<string, any> {
  return function useStyles(): Record<string, any> {
    const { colors } = useTheme();
    return useMemo(() => StyleSheet.create(factory(colors)), [colors]);
  };
}
