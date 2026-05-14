import { useEffect, useRef, useCallback } from 'react';

interface UseIdleTimeoutOptions {
  timeout?: number;
  warningTime?: number;
  onTimeout: () => void;
  onWarning?: () => void;
}

export function useIdleTimeout({
  timeout = 15 * 60 * 1000,
  warningTime = 13 * 60 * 1000,
  onTimeout,
  onWarning,
}: UseIdleTimeoutOptions): void {
  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const warningRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const clearTimers = useCallback(() => {
    if (timeoutRef.current) clearTimeout(timeoutRef.current);
    if (warningRef.current) clearTimeout(warningRef.current);
  }, []);

  const resetTimers = useCallback(() => {
    clearTimers();

    if (onWarning) {
      warningRef.current = setTimeout(onWarning, warningTime);
    }

    timeoutRef.current = setTimeout(onTimeout, timeout);
  }, [clearTimers, onTimeout, onWarning, timeout, warningTime]);

  useEffect(() => {
    const events: (keyof WindowEventMap)[] = [
      'mousemove',
      'mousedown',
      'keydown',
      'scroll',
      'touchstart',
    ];

    const handleActivity = () => resetTimers();

    events.forEach((event) => window.addEventListener(event, handleActivity));
    resetTimers();

    return () => {
      events.forEach((event) => window.removeEventListener(event, handleActivity));
      clearTimers();
    };
  }, [resetTimers, clearTimers]);
}
