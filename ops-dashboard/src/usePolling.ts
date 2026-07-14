import { useEffect, useRef, useState } from 'react';

/**
 * Polls an async loader on an interval (default 2s) and returns the latest data,
 * a loading flag and any error. Ignores results after unmount.
 */
export function usePolling<T>(loader: () => Promise<T>, intervalMs = 2000) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const loaderRef = useRef(loader);
  loaderRef.current = loader;

  useEffect(() => {
    let active = true;
    const tick = async () => {
      try {
        const result = await loaderRef.current();
        if (active) {
          setData(result);
          setError(null);
        }
      } catch (e) {
        if (active) setError(e instanceof Error ? e.message : String(e));
      }
    };
    void tick();
    const id = setInterval(() => void tick(), intervalMs);
    return () => {
      active = false;
      clearInterval(id);
    };
  }, [intervalMs]);

  return { data, error };
}
