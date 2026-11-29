import { Crown, Loader2, Search, Trash2, UserMinus, UserPlus } from "lucide-react";
import { useEffect, useState } from "react";
import { api } from "../api";
import type { Room, User } from "../types";
import { membersLabel } from "../lib/format";
import { Avatar } from "./Avatar";
import { ConfirmDialog } from "./ConfirmDialog";
import { Modal } from "./Modal";
import { Button } from "./ui/Button";

interface MembersDialogProps {
  open: boolean;
  room: Room;
  currentUser: User;
  token: string;
  members: User[];
  loading: boolean;
  error?: string | null;
  onClose: () => void;
  onLoad: (roomId: string) => Promise<void>;
  onAdd: (roomId: string, userId: string) => Promise<void>;
  onRemove: (roomId: string, userId: string) => Promise<void>;
  onDeleteRoom: (roomId: string) => Promise<void>;
}

export function MembersDialog({
  open,
  room,
  currentUser,
  token,
  members,
  loading,
  error: loadError,
  onClose,
  onLoad,
  onAdd,
  onRemove,
  onDeleteRoom,
}: MembersDialogProps) {
  const isCreator = room.creatorId === currentUser.id;
  const [search, setSearch] = useState("");
  const [results, setResults] = useState<User[]>([]);
  const [searching, setSearching] = useState(false);
  const [addLoadingId, setAddLoadingId] = useState<string | null>(null);
  const [removeTarget, setRemoveTarget] = useState<User | null>(null);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) {
      return;
    }
    setSearch("");
    setResults([]);
    setError(null);
    void onLoad(room.id);
  }, [open, room.id, onLoad]);

  useEffect(() => {
    if (!open || !isCreator) {
      return;
    }

    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      setSearching(true);
      api
        .searchUsers(token, search, controller.signal)
        .then((users) => {
          if (!controller.signal.aborted) {
            setResults(users.filter((user) => !room.users.includes(user.id)));
          }
        })
        .catch((exception) => {
          if (exception instanceof DOMException && exception.name === "AbortError") {
            return;
          }
          if (!controller.signal.aborted) {
            setError(
              exception instanceof Error ? exception.message : "Не удалось найти пользователей",
            );
          }
        })
        .finally(() => {
          if (!controller.signal.aborted) {
            setSearching(false);
          }
        });
    }, 250);

    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [open, isCreator, search, token, room.users]);

  const handleAdd = async (user: User) => {
    setAddLoadingId(user.id);
    setError(null);
    try {
      await onAdd(room.id, user.id);
      setSearch("");
      setResults([]);
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : "Не удалось добавить участника");
    } finally {
      setAddLoadingId(null);
    }
  };

  const handleRemove = async (user: User) => {
    setError(null);
    try {
      await onRemove(room.id, user.id);
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : "Не удалось удалить участника");
    }
  };

  const handleDeleteRoom = async () => {
    setError(null);
    try {
      await onDeleteRoom(room.id);
      onClose();
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : "Не удалось удалить комнату");
    }
  };

  return (
    <>
      <Modal
        open={open}
        onClose={onClose}
        title="Участники"
        description={membersLabel(room.users.length)}
        footer={
          <Button variant="secondary" onClick={onClose}>
            Закрыть
          </Button>
        }
      >
        <div className="space-y-5">
          {error ? (
            <p className="rounded-xl bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:bg-rose-500/10 dark:text-rose-300">
              {error}
            </p>
          ) : null}

          {loadError ? (
            <p
              role="alert"
              className="rounded-xl bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:bg-rose-500/10 dark:text-rose-300"
            >
              {loadError}
            </p>
          ) : null}

          {loading ? (
            <div className="flex items-center justify-center gap-2 py-10 text-sm text-slate-500 dark:text-slate-400">
              <Loader2 className="h-4 w-4 animate-spin" />
              Загружаем участников...
            </div>
          ) : members.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500 dark:text-slate-400">
              В комнате пока нет участников.
            </p>
          ) : (
            <ul className="divide-y divide-slate-100 dark:divide-slate-800">
              {members.map((member) => {
                const isRoomCreator = member.id === room.creatorId;
                return (
                  <li key={member.id} className="flex items-center gap-3 py-3">
                    <Avatar name={member.name} seed={member.id} size="lg" />
                    <div className="min-w-0 flex-1">
                      <p className="flex items-center gap-1.5 truncate text-sm font-medium">
                        {member.name}
                        {isRoomCreator ? (
                          <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-1.5 py-0.5 text-[10px] font-medium text-amber-700 dark:bg-amber-500/10 dark:text-amber-400">
                            <Crown className="h-3 w-3" />
                            создатель
                          </span>
                        ) : null}
                      </p>
                      <p className="text-xs text-slate-500 dark:text-slate-400">
                        {member.id === currentUser.id ? "Это вы" : "Участник чата"}
                      </p>
                    </div>

                    {isCreator && !isRoomCreator ? (
                      <Button
                        variant="ghost"
                        size="icon"
                        onClick={() => setRemoveTarget(member)}
                        aria-label={`Удалить ${member.name} из комнаты`}
                        className="text-slate-400 hover:text-rose-600 dark:hover:text-rose-400"
                      >
                        <UserMinus className="h-4 w-4" />
                      </Button>
                    ) : null}
                  </li>
                );
              })}
            </ul>
          )}

          {isCreator ? (
            <div className="space-y-2 border-t border-slate-100 pt-4 dark:border-slate-800">
              <p className="flex items-center gap-1.5 text-sm font-medium">
                <UserPlus className="h-4 w-4 text-indigo-500" />
                Добавить участника
              </p>
              <div className="relative">
                <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  type="search"
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Найти пользователя по нику"
                  aria-label="Найти пользователя для добавления"
                  className="h-10 w-full rounded-xl border border-slate-200 bg-white pl-10 pr-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-500 focus:ring-4 focus:ring-indigo-500/10 dark:border-slate-700 dark:bg-slate-900 dark:placeholder:text-slate-500"
                />
              </div>

              <div className="scrollbar-thin max-h-40 overflow-y-auto rounded-xl border border-slate-200 dark:border-slate-700">
                {searching && results.length === 0 ? (
                  <div className="flex items-center justify-center gap-2 px-4 py-6 text-sm text-slate-500 dark:text-slate-400">
                    <Loader2 className="h-4 w-4 animate-spin" />
                    Ищем...
                  </div>
                ) : results.length === 0 ? (
                  <p className="px-4 py-6 text-center text-sm text-slate-500 dark:text-slate-400">
                    {search ? "Никого не нашли" : "Все найденные пользователи уже в комнате"}
                  </p>
                ) : (
                  <ul className="divide-y divide-slate-100 dark:divide-slate-800">
                    {results.map((user) => (
                      <li key={user.id}>
                        <button
                          type="button"
                          onClick={() => void handleAdd(user)}
                          disabled={addLoadingId !== null}
                          className="flex w-full items-center gap-3 px-3 py-2.5 text-left transition hover:bg-slate-50 disabled:opacity-60 dark:hover:bg-slate-800/60"
                        >
                          <Avatar name={user.name} seed={user.id} size="md" />
                          <span className="min-w-0 flex-1 truncate text-sm font-medium">
                            {user.name}
                          </span>
                          {addLoadingId === user.id ? (
                            <Loader2 className="h-4 w-4 animate-spin text-indigo-500" />
                          ) : (
                            <UserPlus className="h-4 w-4 text-slate-400" />
                          )}
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          ) : null}

          {isCreator ? (
            <div className="rounded-xl border border-rose-200 bg-rose-50/60 p-3 dark:border-rose-500/20 dark:bg-rose-500/5">
              <p className="text-sm font-medium text-rose-800 dark:text-rose-300">
                Удалить комнату
              </p>
              <p className="mt-1 text-xs leading-relaxed text-rose-700/80 dark:text-rose-300/70">
                Комната и вся история сообщений будут удалены без возможности восстановления.
              </p>
              <Button
                variant="danger"
                size="sm"
                className="mt-3"
                onClick={() => setDeleteOpen(true)}
              >
                <Trash2 className="h-4 w-4" />
                Удалить комнату
              </Button>
            </div>
          ) : null}
        </div>
      </Modal>

      <ConfirmDialog
        open={Boolean(removeTarget)}
        title="Удалить участника?"
        description={
          removeTarget ? `${removeTarget.name} потеряет доступ к комнате «${room.name}».` : ""
        }
        confirmLabel="Удалить"
        danger
        onConfirm={() => {
          if (removeTarget) {
            void handleRemove(removeTarget);
          }
        }}
        onClose={() => setRemoveTarget(null)}
      />

      <ConfirmDialog
        open={deleteOpen}
        title="Удалить комнату?"
        description={`Комната «${room.name}» и все её сообщения будут удалены навсегда.`}
        confirmLabel="Удалить комнату"
        danger
        onConfirm={() => void handleDeleteRoom()}
        onClose={() => setDeleteOpen(false)}
      />
    </>
  );
}
