let suppressUntilMs = 0;

/**
 * Call right before opening a temporary system dialog (e.g. notification
 * permission prompt or system settings picker) so returning immediately
 * does not replay the warm-resume opening animation.
 */
export function suppressNextResumeAnimation(durationMs = 8000) {
  suppressUntilMs = Date.now() + durationMs;
}

export function shouldSuppressResumeAnimation(): boolean {
  if (Date.now() < suppressUntilMs) {
    suppressUntilMs = 0;
    return true;
  }
  return false;
}
