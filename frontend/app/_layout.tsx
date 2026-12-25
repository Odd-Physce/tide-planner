import { QueryClientProvider } from "@tanstack/react-query";
import { Stack } from "expo-router";
import * as SplashScreen from "expo-splash-screen";
import { StatusBar } from "expo-status-bar";
import * as SystemUI from "expo-system-ui";
import { useCallback, useEffect, useRef, useState } from "react";
import { View } from "react-native";
import { GestureHandlerRootView } from "react-native-gesture-handler";
import { KeyboardProvider } from "react-native-keyboard-controller";
import { SafeAreaProvider } from "react-native-safe-area-context";

import { ErrorBoundary } from "@/src/components/error-boundary";
import { OpeningOverlay } from "@/src/components/OpeningOverlay";
import { prepareNotifications } from "@/src/planner/notifications";
import { queryClient } from "@/src/query-client";
import { ThemeProvider, useTheme, useThemeSettings } from "@/src/theme";

// Keep native splash visible until theme preference loads and the first frame lays out,
// ensuring zero white flash in dark mode and a seamless handoff into OpeningOverlay.
void SplashScreen.preventAutoHideAsync().catch(() => undefined);

function AppShell() {
  const { scheme, colors } = useTheme();
  const { ready: themeReady } = useThemeSettings();
  const [laidOut, setLaidOut] = useState(false);
  const splashHiddenRef = useRef(false);

  useEffect(() => {
    void SystemUI.setBackgroundColorAsync(colors.surface).catch(() => undefined);
  }, [colors.surface]);

  useEffect(() => {
    void prepareNotifications().catch(() => undefined);
  }, []);

  const handleLayout = useCallback(() => {
    setLaidOut(true);
  }, []);

  useEffect(() => {
    if (!themeReady || !laidOut || splashHiddenRef.current) return;
    splashHiddenRef.current = true;
    void SplashScreen.hideAsync().catch(() => undefined);
  }, [laidOut, themeReady]);

  return (
    <View
      style={{ flex: 1, backgroundColor: colors.surface }}
      onLayout={handleLayout}
    >
      <StatusBar style={scheme === "dark" ? "light" : "dark"} />
      <Stack
        screenOptions={{
          headerShown: false,
          contentStyle: { backgroundColor: colors.surface },
          animation: "fade",
        }}
      />
      <OpeningOverlay ready={themeReady && laidOut} />
    </View>
  );
}

export default function RootLayout() {
  return (
    <GestureHandlerRootView style={{ flex: 1 }}>
      <SafeAreaProvider>
        <ThemeProvider>
          <ErrorBoundary>
            <QueryClientProvider client={queryClient}>
              <KeyboardProvider>
                <AppShell />
              </KeyboardProvider>
            </QueryClientProvider>
          </ErrorBoundary>
        </ThemeProvider>
      </SafeAreaProvider>
    </GestureHandlerRootView>
  );
}
