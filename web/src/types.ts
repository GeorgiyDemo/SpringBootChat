export interface User {
  id: string;
  name: string;
  timeCreated: number;
}

export interface AuthResponse {
  token: string;
  refreshToken: string;
  expiresAt: number;
  user: User;
}

export interface Room {
  id: string;
  name: string;
  creatorId: string;
  users: string[];
  timeCreated: number;
  lastMessageAt?: number | null;
  lastMessageText?: string | null;
  lastMessageUserName?: string | null;
}

export interface Message {
  id: string;
  roomId: string;
  userId: string;
  userName: string;
  text: string;
  timeCreated: number;
}

export type RoomEventType = "ROOM_DELETED" | "MEMBER_ADDED" | "MEMBER_REMOVED";

export interface RoomEvent {
  type: RoomEventType;
  roomId: string;
  roomName?: string;
}

export interface LongPollResponse {
  messages: Message[];
  deletedMessageIds?: string[];
  roomEvents?: RoomEvent[];
  ts: number;
}

export interface LongPollUpdate {
  messages: Message[];
  deletedMessageIds: string[];
  roomEvents: RoomEvent[];
}

export interface ApiErrorPayload {
  code?: string;
  message?: string;
  fields?: Record<string, string>;
}

export type ConnectionStatus = "connecting" | "online" | "offline";

export interface Session {
  token: string;
  user: User;
}
