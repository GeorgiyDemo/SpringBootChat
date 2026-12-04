import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { api, ApiError } from "../api";
import type { ConnectionStatus, LongPollUpdate, Message, Room, Session, User } from "../types";
import { useLongPoll } from "./useLongPoll";

const ROOM_KEY = "sbc.room";
const PAGE_SIZE = 50;

interface UseChatOptions {
  session: Session;
  onUnauthorized: () => void;
  onError: (message: string) => void;
}

function mergeMessages(...groups: Message[][]): Message[] {
  const byId = new Map<string, Message>();
  for (const group of groups) {
    for (const message of group) {
      byId.set(message.id, message);
    }
  }
  return [...byId.values()].sort((left, right) => left.timeCreated - right.timeCreated);
}

function clearUnread(current: Record<string, number>, roomId: string): Record<string, number> {
  if (!(roomId in current)) {
    return current;
  }
  const next = { ...current };
  delete next[roomId];
  return next;
}

export function useChat({ session, onUnauthorized, onError }: UseChatOptions) {
  const [rooms, setRooms] = useState<Room[]>([]);
  const [roomsReady, setRoomsReady] = useState(false);
  const [roomsLoading, setRoomsLoading] = useState(true);
  const [selectedRoomId, setSelectedRoomId] = useState<string | null>(() =>
    localStorage.getItem(ROOM_KEY),
  );
  const [messagesByRoom, setMessagesByRoom] = useState<Record<string, Message[]>>({});
  const [messagesLoading, setMessagesLoading] = useState(false);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const [hasMoreByRoom, setHasMoreByRoom] = useState<Record<string, boolean>>({});
  const [members, setMembers] = useState<User[]>([]);
  const [membersLoading, setMembersLoading] = useState(false);
  const [membersError, setMembersError] = useState<string | null>(null);
  const [unread, setUnread] = useState<Record<string, number>>({});
  const [connection, setConnection] = useState<ConnectionStatus>("connecting");
  const [sending, setSending] = useState(false);
  const [roomsError, setRoomsError] = useState<string | null>(null);
  const [messagesError, setMessagesError] = useState<string | null>(null);

  const roomsRef = useRef<Room[]>([]);
  const selectedRoomIdRef = useRef<string | null>(selectedRoomId);
  const loadedRoomsRef = useRef<Set<string>>(new Set());
  const knownMessageIdsRef = useRef<Set<string>>(new Set());
  const refreshingRoomsRef = useRef(false);
  const sendingRef = useRef(false);
  const loadingOlderRef = useRef(false);

  useEffect(() => {
    roomsRef.current = rooms;
  }, [rooms]);

  useEffect(() => {
    selectedRoomIdRef.current = selectedRoomId;
  }, [selectedRoomId]);

  useEffect(() => {
    if (selectedRoomId) {
      localStorage.setItem(ROOM_KEY, selectedRoomId);
    } else {
      localStorage.removeItem(ROOM_KEY);
    }
  }, [selectedRoomId]);

  const selectedRoom = useMemo(
    () => rooms.find((room) => room.id === selectedRoomId) ?? null,
    [rooms, selectedRoomId],
  );

  const messages = useMemo(
    () => (selectedRoomId ? (messagesByRoom[selectedRoomId] ?? []) : []),
    [messagesByRoom, selectedRoomId],
  );

  const hasMore = useMemo(
    () => (selectedRoomId ? (hasMoreByRoom[selectedRoomId] ?? false) : false),
    [hasMoreByRoom, selectedRoomId],
  );

  const sortedRooms = useMemo(
    () =>
      [...rooms].sort(
        (left, right) =>
          (right.lastMessageAt ?? right.timeCreated) - (left.lastMessageAt ?? left.timeCreated),
      ),
    [rooms],
  );

  const handleError = useCallback(
    (error: unknown, fallback: string) => {
      if (error instanceof ApiError && error.status === 401) {
        onUnauthorized();
        return;
      }
      if (error instanceof TypeError) {
        onError("Нет соединения с сервером");
        return;
      }
      if (error instanceof DOMException && error.name === "TimeoutError") {
        onError("Сервер не ответил вовремя");
        return;
      }
      onError(error instanceof Error ? error.message : fallback);
    },
    [onError, onUnauthorized],
  );

  const runMutation = useCallback(
    async <T>(action: () => Promise<T>, fallback: string): Promise<T> => {
      try {
        return await action();
      } catch (error) {
        handleError(error, fallback);
        throw error;
      }
    },
    [handleError],
  );

  const refreshRooms = useCallback(async () => {
    if (refreshingRoomsRef.current) {
      return;
    }
    refreshingRoomsRef.current = true;
    setRoomsError(null);
    try {
      const nextRooms = await api.listRooms(session.token);
      setRooms(nextRooms);
      setSelectedRoomId((current) => {
        if (current && nextRooms.some((room) => room.id === current)) {
          return current;
        }
        return nextRooms[0]?.id ?? null;
      });
    } catch (error) {
      setRoomsError("Не удалось загрузить список чатов");
      handleError(error, "Не удалось загрузить список чатов");
    } finally {
      refreshingRoomsRef.current = false;
      setRoomsLoading(false);
      setRoomsReady(true);
    }
  }, [session.token, handleError]);

  useEffect(() => {
    void refreshRooms();
  }, [refreshRooms]);

  useEffect(() => {
    const onFocus = () => {
      if (!document.hidden) {
        void refreshRooms();
      }
    };
    window.addEventListener("focus", onFocus);
    return () => window.removeEventListener("focus", onFocus);
  }, [refreshRooms]);

  useEffect(() => {
    const timer = window.setInterval(() => {
      if (!document.hidden) {
        void refreshRooms();
      }
    }, 60_000);
    return () => window.clearInterval(timer);
  }, [refreshRooms]);

  const selectRoom = useCallback((roomId: string | null) => {
    setSelectedRoomId(roomId);
    if (roomId) {
      setUnread((current) => clearUnread(current, roomId));
    }
  }, []);

  const loadMessages = useCallback(
    async (roomId: string) => {
      if (!loadedRoomsRef.current.has(roomId)) {
        setMessagesLoading(true);
      }
      setMessagesError(null);

      try {
        const history = await api.history(session.token, roomId, undefined, PAGE_SIZE);
        loadedRoomsRef.current.add(roomId);
        history.forEach((message) => knownMessageIdsRef.current.add(message.id));
        setMessagesByRoom((current) => ({
          ...current,
          [roomId]: mergeMessages(current[roomId] ?? [], history),
        }));
        setHasMoreByRoom((current) => ({ ...current, [roomId]: history.length >= PAGE_SIZE }));
      } catch (error) {
        setMessagesError("Не удалось загрузить историю сообщений");
        handleError(error, "Не удалось загрузить сообщения");
      } finally {
        if (selectedRoomIdRef.current === roomId) {
          setMessagesLoading(false);
        }
      }
    },
    [session.token, handleError],
  );

  useEffect(() => {
    if (!roomsReady || !selectedRoomId) {
      return;
    }
    setMembers([]);
    setUnread((current) => clearUnread(current, selectedRoomId));
    setMessagesError(null);
    void loadMessages(selectedRoomId);
  }, [roomsReady, selectedRoomId, loadMessages]);

  useEffect(() => {
    const onVisibilityChange = () => {
      const roomId = selectedRoomIdRef.current;
      if (!document.hidden && roomId) {
        setUnread((current) => clearUnread(current, roomId));
      }
    };
    document.addEventListener("visibilitychange", onVisibilityChange);
    return () => document.removeEventListener("visibilitychange", onVisibilityChange);
  }, []);

  const loadMembers = useCallback(
    async (roomId: string) => {
      setMembersLoading(true);
      setMembersError(null);
      try {
        const nextMembers = await api.listMembers(session.token, roomId);
        if (selectedRoomIdRef.current === roomId) {
          setMembers(nextMembers);
        }
      } catch (error) {
        setMembersError("Не удалось загрузить участников");
        handleError(error, "Не удалось загрузить участников");
      } finally {
        if (selectedRoomIdRef.current === roomId) {
          setMembersLoading(false);
        }
      }
    },
    [session.token, handleError],
  );

  const createRoom = useCallback(
    async (name: string, memberIds: string[]) => {
      const room = await runMutation(
        () => api.createRoom(session.token, name, memberIds),
        "Не удалось создать комнату",
      );
      setRooms((current) => [room, ...current]);
      setMessagesByRoom((current) => ({ ...current, [room.id]: [] }));
      setHasMoreByRoom((current) => ({ ...current, [room.id]: false }));
      loadedRoomsRef.current.add(room.id);
      selectRoom(room.id);
      return room;
    },
    [session.token, selectRoom, runMutation],
  );

  const deleteRoom = useCallback(
    async (roomId: string) => {
      await runMutation(() => api.deleteRoom(session.token, roomId), "Не удалось удалить комнату");
      const remaining = roomsRef.current.filter((room) => room.id !== roomId);
      setRooms((current) => current.filter((room) => room.id !== roomId));
      setMessagesByRoom((current) => {
        const next = { ...current };
        delete next[roomId];
        return next;
      });
      setHasMoreByRoom((current) => {
        const next = { ...current };
        delete next[roomId];
        return next;
      });
      loadedRoomsRef.current.delete(roomId);

      if (selectedRoomIdRef.current === roomId) {
        selectRoom(remaining[0]?.id ?? null);
      }
    },
    [session.token, selectRoom, runMutation],
  );

  const addMember = useCallback(
    async (roomId: string, userId: string) => {
      const updated = await runMutation(
        () => api.addMember(session.token, roomId, userId),
        "Не удалось добавить участника",
      );
      setRooms((current) => current.map((room) => (room.id === updated.id ? updated : room)));
      await loadMembers(roomId);
    },
    [session.token, loadMembers, runMutation],
  );

  const removeMember = useCallback(
    async (roomId: string, userId: string) => {
      const updated = await runMutation(
        () => api.removeMember(session.token, roomId, userId),
        "Не удалось удалить участника",
      );
      setRooms((current) => current.map((room) => (room.id === updated.id ? updated : room)));
      await loadMembers(roomId);
    },
    [session.token, loadMembers, runMutation],
  );

  const sendMessage = useCallback(
    async (text: string) => {
      const roomId = selectedRoomIdRef.current;
      if (!roomId || sendingRef.current) {
        return;
      }

      sendingRef.current = true;
      setSending(true);
      try {
        const message = await api.sendMessage(session.token, roomId, text);
        knownMessageIdsRef.current.add(message.id);
        setMessagesByRoom((current) => ({
          ...current,
          [roomId]: mergeMessages(current[roomId] ?? [], [message]),
        }));
        setRooms((current) =>
          current.map((room) =>
            room.id === roomId && message.timeCreated >= (room.lastMessageAt ?? 0)
              ? {
                  ...room,
                  lastMessageAt: message.timeCreated,
                  lastMessageText: message.text,
                  lastMessageUserName: message.userName,
                }
              : room,
          ),
        );
      } catch (error) {
        handleError(error, "Не удалось отправить сообщение");
        throw error;
      } finally {
        sendingRef.current = false;
        setSending(false);
      }
    },
    [session.token, handleError],
  );

  const deleteMessage = useCallback(
    async (messageId: string) => {
      await runMutation(
        () => api.deleteMessage(session.token, messageId),
        "Не удалось удалить сообщение",
      );
      knownMessageIdsRef.current.delete(messageId);
      setMessagesByRoom((current) => {
        const next: Record<string, Message[]> = {};
        for (const [roomId, list] of Object.entries(current)) {
          next[roomId] = list.filter((message) => message.id !== messageId);
        }
        return next;
      });
      await refreshRooms();
    },
    [session.token, refreshRooms, runMutation],
  );

  const loadOlder = useCallback(async () => {
    const roomId = selectedRoomIdRef.current;
    if (!roomId || !hasMore || loadingOlderRef.current) {
      return;
    }
    const oldest = messagesByRoom[roomId]?.[0];
    if (!oldest) {
      return;
    }

    loadingOlderRef.current = true;
    setLoadingOlder(true);
    try {
      const older = await api.history(session.token, roomId, oldest.timeCreated, PAGE_SIZE);
      older.forEach((message) => knownMessageIdsRef.current.add(message.id));
      setMessagesByRoom((current) => ({
        ...current,
        [roomId]: mergeMessages(older, current[roomId] ?? []),
      }));
      setHasMoreByRoom((current) => ({ ...current, [roomId]: older.length >= PAGE_SIZE }));
    } catch (error) {
      handleError(error, "Не удалось загрузить историю");
    } finally {
      loadingOlderRef.current = false;
      setLoadingOlder(false);
    }
  }, [session.token, hasMore, messagesByRoom, handleError]);

  const reloadMessages = useCallback(() => {
    const roomId = selectedRoomIdRef.current;
    if (roomId) {
      void loadMessages(roomId);
    }
  }, [loadMessages]);

  const handleUpdates = useCallback(
    (update: LongPollUpdate) => {
      let needsRoomsRefresh = false;
      const removedRoomIds = new Set<string>();
      let addedToRoom = false;

      for (const event of update.roomEvents) {
        if (event.type === "MEMBER_ADDED") {
          addedToRoom = true;
        } else {
          removedRoomIds.add(event.roomId);
        }
      }

      if (removedRoomIds.size > 0) {
        const nextRoomId =
          selectedRoomIdRef.current && removedRoomIds.has(selectedRoomIdRef.current)
            ? (roomsRef.current.find((room) => !removedRoomIds.has(room.id))?.id ?? null)
            : selectedRoomIdRef.current;

        setRooms((current) => current.filter((room) => !removedRoomIds.has(room.id)));
        setMessagesByRoom((current) => {
          const next = { ...current };
          removedRoomIds.forEach((roomId) => delete next[roomId]);
          return next;
        });
        setHasMoreByRoom((current) => {
          const next = { ...current };
          removedRoomIds.forEach((roomId) => delete next[roomId]);
          return next;
        });
        setUnread((current) => {
          const next = { ...current };
          removedRoomIds.forEach((roomId) => delete next[roomId]);
          return next;
        });

        if (nextRoomId !== selectedRoomIdRef.current) {
          selectRoom(nextRoomId);
        }
      }

      if (addedToRoom) {
        needsRoomsRefresh = true;
      }

      const deletedIds = new Set(update.deletedMessageIds);
      if (deletedIds.size > 0) {
        deletedIds.forEach((id) => knownMessageIdsRef.current.delete(id));
        setMessagesByRoom((current) => {
          let changed = false;
          const next = { ...current };
          for (const [roomId, list] of Object.entries(next)) {
            const filtered = list.filter((message) => !deletedIds.has(message.id));
            if (filtered.length !== list.length) {
              next[roomId] = filtered;
              changed = true;
            }
          }
          return changed ? next : current;
        });
        needsRoomsRefresh = true;
      }

      const messagesByRoomUpdate = new Map<string, Message[]>();
      for (const message of update.messages) {
        if (knownMessageIdsRef.current.has(message.id)) {
          continue;
        }
        knownMessageIdsRef.current.add(message.id);

        if (removedRoomIds.has(message.roomId)) {
          continue;
        }

        if (!roomsRef.current.some((room) => room.id === message.roomId)) {
          needsRoomsRefresh = true;
          continue;
        }

        const list = messagesByRoomUpdate.get(message.roomId) ?? [];
        list.push(message);
        messagesByRoomUpdate.set(message.roomId, list);
      }

      if (messagesByRoomUpdate.size > 0) {
        setMessagesByRoom((current) => {
          const next = { ...current };
          for (const [roomId, list] of messagesByRoomUpdate) {
            if (loadedRoomsRef.current.has(roomId) || selectedRoomIdRef.current === roomId) {
              next[roomId] = mergeMessages(next[roomId] ?? [], list);
            }
          }
          return next;
        });

        setRooms((current) =>
          current.map((room) => {
            const list = messagesByRoomUpdate.get(room.id);
            if (!list) {
              return room;
            }
            const latest = list.reduce((left, right) =>
              left.timeCreated >= right.timeCreated ? left : right,
            );
            if (latest.timeCreated < (room.lastMessageAt ?? 0)) {
              return room;
            }
            return {
              ...room,
              lastMessageAt: latest.timeCreated,
              lastMessageText: latest.text,
              lastMessageUserName: latest.userName,
            };
          }),
        );

        setUnread((current) => {
          let next = current;
          for (const [roomId, list] of messagesByRoomUpdate) {
            const unreadCount = list.filter((message) => message.userId !== session.user.id).length;
            const isSelected = selectedRoomIdRef.current === roomId;
            if (unreadCount > 0 && (!isSelected || document.hidden)) {
              next = { ...next, [roomId]: (next[roomId] ?? 0) + unreadCount };
            }
          }
          return next;
        });
      }

      if (needsRoomsRefresh) {
        void refreshRooms();
      }
    },
    [refreshRooms, session.user.id, selectRoom],
  );

  useLongPoll({
    token: session.token,
    enabled: roomsReady,
    onUpdate: handleUpdates,
    onUnauthorized,
    onStatus: setConnection,
  });

  return {
    rooms: sortedRooms,
    roomsLoading,
    roomsError,
    selectedRoomId,
    selectedRoom,
    messages,
    messagesLoading,
    messagesError,
    loadingOlder,
    hasMore,
    members,
    membersLoading,
    membersError,
    unread,
    connection,
    sending,
    selectRoom,
    createRoom,
    deleteRoom,
    loadMembers,
    addMember,
    removeMember,
    sendMessage,
    deleteMessage,
    loadOlder,
    reloadMessages,
    refreshRooms,
  };
}
