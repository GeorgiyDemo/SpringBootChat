import { Inbox, LogOut, MessageSquare, Moon, Plus, Search, Settings, Sun, X } from "lucide-react";
import type { ConnectionStatus, Room, User } from "../types";
import type { Theme } from "../hooks/useTheme";
import { cn, formatRoomTime, pluralizeRu, truncate } from "../lib/format";
import { Avatar } from "./Avatar";
import { ConnectionBadge } from "./ConnectionBadge";
import { Button } from "./ui/Button";

interface SidebarProps {
  currentUser: User;
  rooms: Room[];
  selectedRoomId: string | null;
  unread: Record<string, number>;
  loading: boolean;
  search: string;
  onSearchChange: (value: string) => void;
  onSelectRoom: (roomId: string) => void;
  onNewChat: () => void;
  onOpenProfile: () => void;
  onLogout: () => void;
  connection: ConnectionStatus;
  theme: Theme;
  onToggleTheme: () => void;
  onCloseMobile?: () => void;
}

export function Sidebar({
  currentUser,
  rooms,
  selectedRoomId,
  unread,
  loading,
  search,
  onSearchChange,
  onSelectRoom,
  onNewChat,
  onOpenProfile,
  onLogout,
  connection,
  theme,
  onToggleTheme,
  onCloseMobile,
}: SidebarProps) {
  const normalizedSearch = search.trim().toLowerCase();
  const filteredRooms = normalizedSearch
    ? rooms.filter((room) => room.name.toLowerCase().includes(normalizedSearch))
    : rooms;

  return (
    <div className="flex h-full w-full flex-col bg-slate-50/90 dark:bg-slate-900/80">
      <div className="flex items-center justify-between gap-3 px-4 pb-2 pt-4">
        <div className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-sm shadow-indigo-600/30">
            <MessageSquare className="h-5 w-5" />
          </span>
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold">SpringBootChat</p>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">long polling chat</p>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <Button
            variant="ghost"
            size="icon"
            onClick={onToggleTheme}
            aria-label={theme === "dark" ? "Светлая тема" : "Тёмная тема"}
          >
            {theme === "dark" ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
          </Button>
          {onCloseMobile ? (
            <Button variant="ghost" size="icon" onClick={onCloseMobile} aria-label="Закрыть меню">
              <X className="h-4 w-4" />
            </Button>
          ) : null}
        </div>
      </div>

      <div className="space-y-3 px-4 py-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={search}
            onChange={(event) => onSearchChange(event.target.value)}
            placeholder="Поиск по чатам"
            aria-label="Поиск по чатам"
            className="h-10 w-full rounded-xl border border-slate-200 bg-white pl-9 pr-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-500 focus:ring-4 focus:ring-indigo-500/10 dark:border-slate-700 dark:bg-slate-800/80 dark:placeholder:text-slate-500"
          />
        </div>

        <Button onClick={onNewChat} className="w-full">
          <Plus className="h-4 w-4" />
          Новый чат
        </Button>
      </div>

      <div className="scrollbar-thin min-h-0 flex-1 overflow-y-auto px-2 pb-2">
        {loading ? (
          <div className="space-y-1 px-2">
            {Array.from({ length: 5 }).map((_, index) => (
              <div key={index} className="flex items-center gap-3 rounded-xl p-2.5">
                <div className="h-10 w-10 animate-pulse rounded-2xl bg-slate-200 dark:bg-slate-800" />
                <div className="min-w-0 flex-1 space-y-2">
                  <div className="h-3 w-2/3 animate-pulse rounded bg-slate-200 dark:bg-slate-800" />
                  <div className="h-3 w-full animate-pulse rounded bg-slate-200 dark:bg-slate-800" />
                </div>
              </div>
            ))}
          </div>
        ) : filteredRooms.length === 0 ? (
          <div className="flex flex-col items-center px-6 py-12 text-center">
            <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-slate-400 ring-1 ring-slate-200 dark:bg-slate-800 dark:ring-slate-700">
              <Inbox className="h-6 w-6" />
            </span>
            <p className="mt-3 text-sm font-medium">
              {normalizedSearch ? "Ничего не найдено" : "Пока нет чатов"}
            </p>
            <p className="mt-1 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
              {normalizedSearch
                ? "Попробуйте изменить запрос."
                : "Создайте комнату и пригласите участников."}
            </p>
          </div>
        ) : (
          <ul className="space-y-1">
            {filteredRooms.map((room) => {
              const selected = room.id === selectedRoomId;
              const unreadCount = unread[room.id] ?? 0;
              const preview = room.lastMessageText
                ? `${room.lastMessageUserName ? `${room.lastMessageUserName}: ` : ""}${room.lastMessageText}`
                : "Сообщений пока нет";

              return (
                <li key={room.id}>
                  <button
                    type="button"
                    onClick={() => onSelectRoom(room.id)}
                    aria-current={selected ? "page" : undefined}
                    className={cn(
                      "flex w-full items-start gap-3 rounded-xl p-2.5 text-left transition",
                      selected
                        ? "bg-white shadow-sm ring-1 ring-slate-200 dark:bg-slate-800 dark:ring-slate-700"
                        : "hover:bg-white/70 dark:hover:bg-slate-800/60",
                    )}
                  >
                    <Avatar name={room.name} seed={room.id} size="lg" />

                    <span className="min-w-0 flex-1">
                      <span className="flex items-baseline justify-between gap-2">
                        <span className="truncate text-sm font-medium">{room.name}</span>
                        <span className="shrink-0 text-[10px] text-slate-400">
                          {formatRoomTime(room.lastMessageAt ?? room.timeCreated)}
                        </span>
                      </span>
                      <span className="mt-0.5 flex items-center justify-between gap-2">
                        <span
                          className={cn(
                            "truncate text-xs",
                            unreadCount > 0
                              ? "font-medium text-slate-700 dark:text-slate-200"
                              : "text-slate-500 dark:text-slate-400",
                          )}
                        >
                          {truncate(preview, 48)}
                        </span>
                        {unreadCount > 0 ? (
                          <span className="flex h-5 min-w-5 shrink-0 items-center justify-center rounded-full bg-indigo-600 px-1.5 text-[10px] font-semibold text-white">
                            {unreadCount > 99 ? "99+" : unreadCount}
                          </span>
                        ) : null}
                      </span>
                    </span>
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      <div className="border-t border-slate-200 p-3 dark:border-slate-800">
        <div className="mb-2 flex items-center justify-between px-1">
          <ConnectionBadge status={connection} />
          <span className="text-[10px] text-slate-400">
            {rooms.length} {pluralizeRu(rooms.length, "чат", "чата", "чатов")}
          </span>
        </div>

        <div className="flex items-center gap-2 rounded-xl bg-white p-2 ring-1 ring-slate-200 dark:bg-slate-800/80 dark:ring-slate-700">
          <Avatar name={currentUser.name} seed={currentUser.id} size="md" online />
          <button
            type="button"
            onClick={onOpenProfile}
            className="min-w-0 flex-1 text-left"
            aria-label="Открыть профиль"
          >
            <span className="block truncate text-sm font-medium">{currentUser.name}</span>
            <span className="block text-[11px] text-slate-500 dark:text-slate-400">Профиль</span>
          </button>
          <Button
            variant="ghost"
            size="icon"
            onClick={onOpenProfile}
            aria-label="Настройки профиля"
          >
            <Settings className="h-4 w-4" />
          </Button>
          <Button
            variant="ghost"
            size="icon"
            onClick={onLogout}
            aria-label="Выйти из аккаунта"
            className="text-slate-400 hover:text-rose-600 dark:hover:text-rose-400"
          >
            <LogOut className="h-4 w-4" />
          </Button>
        </div>
      </div>
    </div>
  );
}
