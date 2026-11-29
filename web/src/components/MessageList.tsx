import { AlertCircle, ArrowDown, Loader2, MessageSquareDashed, Trash2 } from "lucide-react";
import { memo, useCallback, useLayoutEffect, useRef, useState } from "react";
import type { Message, Room, User } from "../types";
import { cn, formatDay, formatTime, isSameDay } from "../lib/format";
import { Avatar } from "./Avatar";
import { Button } from "./ui/Button";

interface MessageListProps {
  room: Room;
  currentUser: User;
  messages: Message[];
  loading: boolean;
  error?: string | null;
  loadingOlder: boolean;
  hasMore: boolean;
  onLoadOlder: () => Promise<void>;
  onRetry: () => void;
  onDeleteMessage: (messageId: string) => Promise<void>;
}

const GROUP_WINDOW_MS = 5 * 60 * 1000;

export const MessageList = memo(function MessageList({
  room,
  currentUser,
  messages,
  loading,
  error,
  loadingOlder,
  hasMore,
  onLoadOlder,
  onRetry,
  onDeleteMessage,
}: MessageListProps) {
  const scrollRef = useRef<HTMLDivElement>(null);
  const atBottomRef = useRef(true);
  const previousRoomRef = useRef(room.id);
  const previousLengthRef = useRef(0);
  const previousFirstIdRef = useRef<string | undefined>(undefined);
  const previousScrollHeightRef = useRef(0);
  const previousScrollTopRef = useRef(0);
  const [atBottom, setAtBottom] = useState(true);

  const scrollToBottom = useCallback((smooth = false) => {
    const element = scrollRef.current;
    if (!element) {
      return;
    }
    element.scrollTo({ top: element.scrollHeight, behavior: smooth ? "smooth" : "auto" });
    atBottomRef.current = true;
    setAtBottom(true);
  }, []);

  useLayoutEffect(() => {
    if (previousRoomRef.current !== room.id) {
      previousRoomRef.current = room.id;
      previousLengthRef.current = 0;
      previousFirstIdRef.current = undefined;
      scrollToBottom(false);
    }
  }, [room.id, scrollToBottom]);

  useLayoutEffect(() => {
    const element = scrollRef.current;
    if (!element) {
      return;
    }

    const grew = messages.length > previousLengthRef.current;
    const firstId = messages[0]?.id;
    const firstChanged = firstId !== previousFirstIdRef.current;
    const lastMessage = messages[messages.length - 1];
    const ownLastMessage = lastMessage?.userId === currentUser.id;

    if (grew && firstChanged && !atBottomRef.current) {
      const addedHeight = element.scrollHeight - previousScrollHeightRef.current;
      element.scrollTop = previousScrollTopRef.current + Math.max(0, addedHeight);
    } else if (grew && (atBottomRef.current || ownLastMessage)) {
      scrollToBottom(false);
    }

    previousLengthRef.current = messages.length;
    previousFirstIdRef.current = firstId;
    previousScrollHeightRef.current = element.scrollHeight;
    previousScrollTopRef.current = element.scrollTop;
  }, [messages, currentUser.id, scrollToBottom]);

  const handleScroll = () => {
    const element = scrollRef.current;
    if (!element) {
      return;
    }
    const distance = element.scrollHeight - element.scrollTop - element.clientHeight;
    const nextAtBottom = distance < 100;
    atBottomRef.current = nextAtBottom;
    setAtBottom(nextAtBottom);
    previousScrollHeightRef.current = element.scrollHeight;
    previousScrollTopRef.current = element.scrollTop;
  };

  return (
    <div className="relative flex min-h-0 flex-1 flex-col bg-slate-50 dark:bg-slate-950">
      <div
        ref={scrollRef}
        onScroll={handleScroll}
        role="log"
        aria-live="polite"
        aria-relevant="additions"
        aria-label="Сообщения"
        tabIndex={0}
        className="scrollbar-thin flex-1 overflow-y-auto px-3 py-5 outline-none sm:px-6"
      >
        {error && messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center px-6 text-center">
            <span className="flex h-16 w-16 items-center justify-center rounded-3xl bg-rose-50 text-rose-500 shadow-sm ring-1 ring-rose-200 dark:bg-rose-500/10 dark:ring-rose-500/20">
              <AlertCircle className="h-7 w-7" />
            </span>
            <h2 className="mt-4 text-base font-semibold">Не удалось загрузить сообщения</h2>
            <p className="mt-1 max-w-xs text-sm leading-relaxed text-slate-500 dark:text-slate-400">
              {error}
            </p>
            <Button variant="secondary" size="sm" className="mt-4" onClick={onRetry}>
              Повторить
            </Button>
          </div>
        ) : loading && messages.length === 0 ? (
          <div className="mx-auto max-w-3xl space-y-5">
            {Array.from({ length: 4 }).map((_, index) => (
              <div
                key={index}
                className={cn("flex gap-2.5", index % 2 === 0 ? "" : "flex-row-reverse")}
              >
                <div className="h-9 w-9 animate-pulse rounded-2xl bg-slate-200 dark:bg-slate-800" />
                <div className="h-16 w-2/3 animate-pulse rounded-2xl bg-slate-200 dark:bg-slate-800" />
              </div>
            ))}
          </div>
        ) : messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center px-6 text-center">
            <span className="flex h-16 w-16 items-center justify-center rounded-3xl bg-white text-slate-400 shadow-sm ring-1 ring-slate-200 dark:bg-slate-900 dark:ring-slate-800">
              <MessageSquareDashed className="h-7 w-7" />
            </span>
            <h2 className="mt-4 text-base font-semibold">Пока тихо</h2>
            <p className="mt-1 max-w-xs text-sm leading-relaxed text-slate-500 dark:text-slate-400">
              Напишите первое сообщение в комнате «{room.name}».
            </p>
          </div>
        ) : (
          <div className="mx-auto flex min-h-full max-w-3xl flex-col justify-end">
            <div>
              {hasMore ? (
                <div className="mb-5 flex justify-center">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => void onLoadOlder()}
                    disabled={loadingOlder}
                  >
                    {loadingOlder ? <Loader2 className="h-4 w-4 animate-spin" /> : null}
                    Загрузить ещё
                  </Button>
                </div>
              ) : null}

              <div className="space-y-1">
                {messages.map((message, index) => {
                  const previous = messages[index - 1];
                  const showDay =
                    !previous || !isSameDay(previous.timeCreated, message.timeCreated);
                  const isOwn = message.userId === currentUser.id;
                  const isGroupStart =
                    showDay ||
                    !previous ||
                    previous.userId !== message.userId ||
                    message.timeCreated - previous.timeCreated > GROUP_WINDOW_MS;
                  const canDelete = isOwn || room.creatorId === currentUser.id;
                  const isDayChanged = showDay;

                  return (
                    <div key={message.id}>
                      {isDayChanged ? (
                        <div className="my-5 flex items-center gap-3">
                          <span className="h-px flex-1 bg-slate-200 dark:bg-slate-800" />
                          <span className="text-[11px] font-medium uppercase tracking-wide text-slate-400">
                            {formatDay(message.timeCreated)}
                          </span>
                          <span className="h-px flex-1 bg-slate-200 dark:bg-slate-800" />
                        </div>
                      ) : null}

                      <div
                        className={cn(
                          "group flex items-end gap-2.5",
                          isGroupStart ? "mt-3" : "mt-0.5",
                          isOwn ? "flex-row-reverse" : "",
                        )}
                      >
                        <div className="w-9 shrink-0">
                          {isGroupStart && !isOwn ? (
                            <Avatar name={message.userName} seed={message.userId} size="md" />
                          ) : null}
                        </div>

                        <div
                          className={cn(
                            "flex max-w-[min(42rem,85%)] flex-col",
                            isOwn ? "items-end" : "items-start",
                          )}
                        >
                          {isGroupStart && !isOwn ? (
                            <div className="mb-1 flex items-baseline gap-2">
                              <span className="text-xs font-semibold text-slate-700 dark:text-slate-200">
                                {message.userName}
                              </span>
                              <span className="text-[11px] text-slate-400">
                                {formatTime(message.timeCreated)}
                              </span>
                            </div>
                          ) : null}

                          <div className={cn("flex items-center gap-1.5", isOwn ? "flex-row" : "")}>
                            {isOwn && canDelete ? (
                              <button
                                type="button"
                                onClick={() => void onDeleteMessage(message.id)}
                                className="rounded-lg p-1 text-slate-400 opacity-60 transition hover:bg-rose-50 hover:text-rose-600 focus-visible:opacity-100 dark:hover:bg-rose-500/10 dark:hover:text-rose-400 sm:opacity-0 sm:group-hover:opacity-100"
                                aria-label="Удалить сообщение"
                                title="Удалить сообщение"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </button>
                            ) : null}

                            <div
                              title={new Date(message.timeCreated).toLocaleString("ru-RU")}
                              className={cn(
                                "whitespace-pre-wrap break-words px-4 py-2.5 text-sm leading-relaxed shadow-sm",
                                isOwn
                                  ? "rounded-2xl rounded-br-md bg-indigo-600 text-white shadow-indigo-600/20"
                                  : "rounded-2xl rounded-bl-md bg-white text-slate-800 ring-1 ring-slate-200 dark:bg-slate-800 dark:text-slate-100 dark:ring-slate-700",
                              )}
                            >
                              {message.text}
                            </div>

                            {!isOwn && canDelete ? (
                              <button
                                type="button"
                                onClick={() => void onDeleteMessage(message.id)}
                                className="rounded-lg p-1 text-slate-400 opacity-60 transition hover:bg-rose-50 hover:text-rose-600 focus-visible:opacity-100 dark:hover:bg-rose-500/10 dark:hover:text-rose-400 sm:opacity-0 sm:group-hover:opacity-100"
                                aria-label="Удалить сообщение"
                                title="Удалить сообщение"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </button>
                            ) : null}
                          </div>

                          {isOwn && isGroupStart ? (
                            <span className="mt-1 text-[11px] text-slate-400">
                              {formatTime(message.timeCreated)}
                            </span>
                          ) : null}
                        </div>

                        {isOwn ? <div className="w-9 shrink-0" /> : null}
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        )}
      </div>

      {!atBottom && messages.length > 0 ? (
        <button
          type="button"
          onClick={() => scrollToBottom(true)}
          className="absolute bottom-4 left-1/2 flex -translate-x-1/2 items-center gap-1.5 rounded-full bg-white px-3 py-1.5 text-xs font-medium text-slate-700 shadow-lg ring-1 ring-slate-200 transition hover:bg-slate-50 dark:bg-slate-800 dark:text-slate-200 dark:ring-slate-700 dark:hover:bg-slate-700"
        >
          <ArrowDown className="h-3.5 w-3.5" />
          Вниз
        </button>
      ) : null}
    </div>
  );
});
