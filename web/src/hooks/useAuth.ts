import { useCallback, useEffect, useState } from "react";
import { api, ApiError } from "../api";
import type { Session } from "../types";

const TOKEN_KEY = "sbc.token";

export function useAuth() {
  const [session, setSession] = useState<Session | null>(null);
  const [restoring, setRestoring] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem(TOKEN_KEY);
    if (!token) {
      setRestoring(false);
      return;
    }

    let cancelled = false;
    api
      .me(token)
      .then((user) => {
        if (!cancelled) {
          setSession({ token, user });
        }
      })
      .catch((error) => {
        if (!cancelled && error instanceof ApiError && error.status === 401) {
          localStorage.removeItem(TOKEN_KEY);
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

  const applySession = useCallback((token: string, user: Session["user"]) => {
    localStorage.setItem(TOKEN_KEY, token);
    setSession({ token, user });
  }, []);

  const clearSession = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem("sbc.room");
    setSession(null);
  }, []);

  const login = useCallback(
    async (loginValue: string, password: string) => {
      const response = await api.login(loginValue, password);
      applySession(response.token, response.user);
    },
    [applySession],
  );

  const register = useCallback(
    async (name: string, loginValue: string, password: string, masterKey: string) => {
      const response = await api.register(name, loginValue, password, masterKey);
      applySession(response.token, response.user);
    },
    [applySession],
  );

  const logout = useCallback(() => {
    const token = session?.token;
    clearSession();
    if (token) {
      void api.logout(token).catch(() => undefined);
    }
  }, [session?.token, clearSession]);

  return {
    session,
    restoring,
    login,
    register,
    logout,
    handleUnauthorized: clearSession,
  };
}
