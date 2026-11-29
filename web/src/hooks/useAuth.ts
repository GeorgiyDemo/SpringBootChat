import { useCallback, useEffect, useRef, useState } from "react";
import { api, ApiError, clearTokens, getAccessToken, hasRefreshToken, setTokens } from "../api";
import type { AuthResponse, Session } from "../types";

export function useAuth() {
  const [session, setSession] = useState<Session | null>(null);
  const [restoring, setRestoring] = useState(true);
  const sessionVersion = useRef(0);

  useEffect(() => {
    const token = getAccessToken();
    if (!token && !hasRefreshToken()) {
      setRestoring(false);
      return;
    }

    let cancelled = false;
    api
      .me(token ?? undefined)
      .then((user) => {
        const currentToken = getAccessToken();
        if (!cancelled && currentToken) {
          setSession({ token: currentToken, user });
        }
      })
      .catch((error) => {
        if (
          !cancelled &&
          error instanceof ApiError &&
          (error.status === 401 || error.status === 403)
        ) {
          clearTokens();
        }
      })
      .finally(() => {
        if (!cancelled) {
          setRestoring(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  const applySession = useCallback((response: AuthResponse) => {
    sessionVersion.current += 1;
    setTokens(response);
    setSession({ token: response.token, user: response.user });
  }, []);

  const login = useCallback(
    async (loginValue: string, password: string) => {
      applySession(await api.login(loginValue, password));
    },
    [applySession],
  );

  const register = useCallback(
    async (name: string, loginValue: string, password: string, masterKey: string) => {
      applySession(await api.register(name, loginValue, password, masterKey));
    },
    [applySession],
  );

  const clearSession = useCallback(() => {
    sessionVersion.current += 1;
    clearTokens();
    localStorage.removeItem("sbc.room");
    setSession(null);
  }, []);

  const logout = useCallback(() => {
    if (!getAccessToken() && !hasRefreshToken()) {
      clearSession();
      return;
    }

    const version = sessionVersion.current + 1;
    sessionVersion.current = version;
    setSession(null);
    localStorage.removeItem("sbc.room");

    void api
      .logout()
      .catch(() => undefined)
      .finally(() => {
        if (sessionVersion.current === version) {
          clearTokens();
        }
      });
  }, [clearSession]);

  return {
    session,
    restoring,
    login,
    register,
    logout,
    handleUnauthorized: clearSession,
  };
}
