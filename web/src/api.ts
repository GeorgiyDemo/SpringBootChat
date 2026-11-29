import type { ApiErrorPayload, AuthResponse, LongPollResponse, Message, Room, User } from "./types";

const API_URL = (import.meta.env.VITE_API_URL ?? "").replace(/\/$/, "");

interface RequestOptions {
  method?: string;
  token?: string | null;
  body?: unknown;
  signal?: AbortSignal;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fields?: Record<string, string>;

  constructor(status: number, payload?: ApiErrorPayload) {
    super(payload?.message ?? "Не удалось выполнить запрос");
    this.name = "ApiError";
    this.status = status;
    this.code = payload?.code ?? "UNKNOWN";
    this.fields = payload?.fields;
  }
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json" };
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  if (options.token) {
    headers.Authorization = `Bearer ${options.token}`;
  }

  const response = await fetch(`${API_URL}${path}`, {
    method: options.method ?? "GET",
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
    signal: options.signal ?? AbortSignal.timeout(20_000),
  });

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  let payload: unknown;
  try {
    payload = text ? JSON.parse(text) : undefined;
  } catch {
    payload = { code: "UNEXPECTED_RESPONSE", message: text || response.statusText };
  }

  if (!response.ok) {
    throw new ApiError(response.status, payload as ApiErrorPayload);
  }
  return payload as T;
}

export const api = {
  login(login: string, password: string): Promise<AuthResponse> {
    return request("/api/auth/login", { method: "POST", body: { login, password } });
  },

  register(
    name: string,
    login: string,
    password: string,
    masterKey: string,
  ): Promise<AuthResponse> {
    return request("/api/auth/register", {
      method: "POST",
      body: { name, login, password, masterKey },
    });
  },

  me(token: string): Promise<User> {
    return request("/api/auth/me", { token });
  },

  logout(token: string): Promise<void> {
    return request("/api/auth/logout", { method: "POST", token });
  },

  resetPassword(login: string, masterKey: string, newPassword: string): Promise<User> {
    return request("/api/auth/password", {
      method: "PUT",
      body: { login, masterKey, newPassword },
    });
  },

  searchUsers(token: string, search: string, signal?: AbortSignal): Promise<User[]> {
    const query = search.trim() ? `?search=${encodeURIComponent(search.trim())}` : "";
    return request(`/api/users${query}`, { token, signal });
  },

  listRooms(token: string): Promise<Room[]> {
    return request("/api/rooms", { token });
  },

  createRoom(token: string, name: string, memberIds: string[]): Promise<Room> {
    return request("/api/rooms", { method: "POST", token, body: { name, memberIds } });
  },

  deleteRoom(token: string, roomId: string): Promise<void> {
    return request(`/api/rooms/${roomId}`, { method: "DELETE", token });
  },

  listMembers(token: string, roomId: string): Promise<User[]> {
    return request(`/api/rooms/${roomId}/members`, { token });
  },

  addMember(token: string, roomId: string, userId: string): Promise<Room> {
    return request(`/api/rooms/${roomId}/members`, {
      method: "POST",
      token,
      body: { userId },
    });
  },

  removeMember(token: string, roomId: string, userId: string): Promise<Room> {
    return request(`/api/rooms/${roomId}/members/${userId}`, { method: "DELETE", token });
  },

  history(
    token: string,
    roomId: string,
    before?: number,
    limit = 50,
    signal?: AbortSignal,
  ): Promise<Message[]> {
    const params = new URLSearchParams({ limit: String(limit) });
    if (before) {
      params.set("before", String(before));
    }
    return request(`/api/rooms/${roomId}/messages?${params.toString()}`, { token, signal });
  },

  sendMessage(token: string, roomId: string, text: string): Promise<Message> {
    return request(`/api/rooms/${roomId}/messages`, {
      method: "POST",
      token,
      body: { text },
    });
  },

  deleteMessage(token: string, messageId: string): Promise<void> {
    return request(`/api/messages/${messageId}`, { method: "DELETE", token });
  },

  longPoll(token: string, ts: number, signal?: AbortSignal): Promise<LongPollResponse> {
    const query = ts > 0 ? `?ts=${ts}` : "";
    return request(`/api/longpoll${query}`, { token, signal });
  },
};
