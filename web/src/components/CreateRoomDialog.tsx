import { Check, Loader2, Search, UserPlus, X } from "lucide-react";
import { useEffect, useState } from "react";
import { api, ApiError } from "../api";
import type { User } from "../types";
import { cn } from "../lib/format";
import { Avatar } from "./Avatar";
import { Modal } from "./Modal";
import { Button } from "./ui/Button";
import { Input } from "./ui/Input";

interface CreateRoomDialogProps {
  open: boolean;
  token: string;
  onClose: () => void;
  onCreate: (name: string, memberIds: string[]) => Promise<void>;
}

export function CreateRoomDialog({ open, token, onClose, onCreate }: CreateRoomDialogProps) {
  const [name, setName] = useState("");
  const [search, setSearch] = useState("");
  const [results, setResults] = useState<User[]>([]);
  const [selected, setSelected] = useState<User[]>([]);
  const [searching, setSearching] = useState(false);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [nameError, setNameError] = useState<string | null>(null);

  useEffect(() => {
    if (open) {
      setName("");
      setSearch("");
      setResults([]);
      setSelected([]);
      setError(null);
      setNameError(null);
    }
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }

    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      setSearching(true);
      api
        .searchUsers(token, search, controller.signal)
        .then((users) => {
          if (!controller.signal.aborted) {
            setResults(users);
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
  }, [open, search, token]);

  const toggleUser = (user: User) => {
    setSelected((current) =>
      current.some((item) => item.id === user.id)
        ? current.filter((item) => item.id !== user.id)
        : [...current, user],
    );
  };

  const handleCreate = async () => {
    if (creating) {
      return;
    }
    const trimmedName = name.trim();
    if (trimmedName.length < 2) {
      setNameError("Название должно содержать минимум 2 символа");
      return;
    }

    setCreating(true);
    setError(null);
    setNameError(null);
    try {
      await onCreate(
        trimmedName,
        selected.map((user) => user.id),
      );
      onClose();
    } catch (exception) {
      if (exception instanceof ApiError) {
        setError(exception.message);
        setNameError(exception.fields?.name ?? null);
      } else {
        setError("Не удалось создать комнату");
      }
    } finally {
      setCreating(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Новый чат"
      description="Создайте комнату и пригласите участников. Можно оставить её личной."
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Отмена
          </Button>
          <Button type="submit" form="create-room-form" disabled={creating}>
            {creating ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <UserPlus className="h-4 w-4" />
            )}
            Создать
          </Button>
        </>
      }
    >
      <form
        id="create-room-form"
        onSubmit={(event) => {
          event.preventDefault();
          void handleCreate();
        }}
        className="space-y-5"
      >
        {error ? (
          <p
            className="rounded-xl bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:bg-rose-500/10 dark:text-rose-300"
            role="alert"
          >
            {error}
          </p>
        ) : null}

        <Input
          label="Название комнаты"
          placeholder="Например, «Команда проекта»"
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={nameError ?? undefined}
          maxLength={80}
          autoFocus
        />

        {selected.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            {selected.map((user) => (
              <span
                key={user.id}
                className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 py-1 pl-1 pr-2 text-xs font-medium text-indigo-700 dark:bg-indigo-500/15 dark:text-indigo-300"
              >
                <Avatar name={user.name} seed={user.id} size="sm" className="h-6 w-6 text-[9px]" />
                {user.name}
                <button
                  type="button"
                  onClick={() => toggleUser(user)}
                  className="rounded-full p-0.5 hover:bg-indigo-100 dark:hover:bg-indigo-500/20"
                  aria-label={`Убрать ${user.name}`}
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            ))}
          </div>
        ) : null}

        <div className="space-y-2">
          <label
            htmlFor="room-member-search"
            className="block text-sm font-medium text-slate-700 dark:text-slate-300"
          >
            Участники
          </label>
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              id="room-member-search"
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === "Enter") {
                  event.preventDefault();
                }
              }}
              placeholder="Найти пользователя по нику"
              className="h-11 w-full rounded-xl border border-slate-200 bg-white pl-10 pr-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-500 focus:ring-4 focus:ring-indigo-500/10 dark:border-slate-700 dark:bg-slate-900 dark:placeholder:text-slate-500"
            />
          </div>

          <div className="scrollbar-thin max-h-52 overflow-y-auto rounded-xl border border-slate-200 dark:border-slate-700">
            {searching && results.length === 0 ? (
              <div className="flex items-center justify-center gap-2 px-4 py-8 text-sm text-slate-500 dark:text-slate-400">
                <Loader2 className="h-4 w-4 animate-spin" />
                Ищем пользователей...
              </div>
            ) : results.length === 0 ? (
              <p className="px-4 py-8 text-center text-sm text-slate-500 dark:text-slate-400">
                Никого не нашли
              </p>
            ) : (
              <ul className="divide-y divide-slate-100 dark:divide-slate-800">
                {results.map((user) => {
                  const isSelected = selected.some((item) => item.id === user.id);
                  return (
                    <li key={user.id}>
                      <button
                        type="button"
                        onClick={() => toggleUser(user)}
                        aria-pressed={isSelected}
                        className="flex w-full items-center gap-3 px-3 py-2.5 text-left transition hover:bg-slate-50 dark:hover:bg-slate-800/60"
                      >
                        <Avatar name={user.name} seed={user.id} size="md" />
                        <span className="min-w-0 flex-1 truncate text-sm font-medium">
                          {user.name}
                        </span>
                        <span
                          className={cn(
                            "flex h-5 w-5 items-center justify-center rounded-md border transition",
                            isSelected
                              ? "border-indigo-600 bg-indigo-600 text-white"
                              : "border-slate-300 dark:border-slate-600",
                          )}
                        >
                          {isSelected ? <Check className="h-3.5 w-3.5" /> : null}
                        </span>
                      </button>
                    </li>
                  );
                })}
              </ul>
            )}
          </div>
        </div>
      </form>
    </Modal>
  );
}
