import { useEffect, useRef } from "react";
import { api, ApiError } from "../api";
import type { ConnectionStatus, LongPollUpdate } from "../types";

interface UseLongPollOptions {
  token: string | null;
  enabled: boolean;
  onUpdate: (update: LongPollUpdate) => void;
  onUnauthorized: () => void;
  onStatus: (status: ConnectionStatus) => void;
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export function useLongPoll({
  token,
  enabled,
  onUpdate,
  onUnauthorized,
  onStatus,
}: UseLongPollOptions) {
  const callbacksRef = useRef({ onUpdate, onUnauthorized, onStatus });

  useEffect(() => {
    callbacksRef.current = { onUpdate, onUnauthorized, onStatus };
  });

  useEffect(() => {
    if (!token || !enabled) {
      return;
    }

    let cancelled = false;
    let controller: AbortController | null = null;
    let ts = 0;
    let backoff = 1000;

    const run = async () => {
      callbacksRef.current.onStatus("connecting");

      while (!cancelled) {
        controller = new AbortController();
        try {
          const response = await api.longPoll(token, ts, controller.signal);
          if (cancelled) {
            return;
          }
          ts = response.ts;
          backoff = 1000;
          callbacksRef.current.onStatus("online");

          const deletedMessageIds = response.deletedMessageIds ?? [];
          const roomEvents = response.roomEvents ?? [];
          if (
            response.messages.length > 0 ||
            deletedMessageIds.length > 0 ||
            roomEvents.length > 0
          ) {
            callbacksRef.current.onUpdate({
              messages: response.messages,
              deletedMessageIds,
              roomEvents,
            });
          }
        } catch (error) {
          if (cancelled) {
            return;
          }
          if (error instanceof DOMException && error.name === "AbortError") {
            return;
          }
          if (error instanceof ApiError && error.status === 401) {
            callbacksRef.current.onUnauthorized();
            return;
          }
          if (
            error instanceof ApiError &&
            error.status >= 400 &&
            error.status < 500 &&
            error.status !== 408 &&
            error.status !== 429
          ) {
            callbacksRef.current.onStatus("offline");
            return;
          }

          callbacksRef.current.onStatus("connecting");
          await sleep(backoff * (0.5 + Math.random()));
          backoff = Math.min(backoff * 2, 15000);
        }
      }
    };

    void run();

    return () => {
      cancelled = true;
      controller?.abort();
    };
  }, [token, enabled]);
}
