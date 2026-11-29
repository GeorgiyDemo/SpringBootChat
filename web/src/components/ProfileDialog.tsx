import { ExternalLink, LogOut, Moon, ShieldCheck, Sun } from "lucide-react";
import type { Theme } from "../hooks/useTheme";
import type { User } from "../types";
import { cn, formatMemberSince } from "../lib/format";
import { Avatar } from "./Avatar";
import { Modal } from "./Modal";
import { Button } from "./ui/Button";

interface ProfileDialogProps {
  open: boolean;
  user: User;
  theme: Theme;
  onClose: () => void;
  onToggleTheme: () => void;
  onLogout: () => void;
}

export function ProfileDialog({
  open,
  user,
  theme,
  onClose,
  onToggleTheme,
  onLogout,
}: ProfileDialogProps) {
  const apiBase =
    import.meta.env.VITE_API_URL ?? (import.meta.env.DEV ? "http://localhost:8080" : "");

  return (
    <Modal open={open} onClose={onClose} title="Профиль" size="sm">
      <div className="space-y-5">
        <div className="flex flex-col items-center text-center">
          <Avatar name={user.name} seed={user.id} size="xl" online />
          <h3 className="mt-3 text-lg font-semibold">{user.name}</h3>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            В чате с {formatMemberSince(user.timeCreated)}
          </p>
        </div>

        <div className="space-y-2">
          <button
            type="button"
            role="switch"
            aria-checked={theme === "dark"}
            onClick={onToggleTheme}
            className="flex w-full items-center justify-between rounded-xl border border-slate-200 p-3 text-left transition hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800/60"
          >
            <span className="flex items-center gap-2 text-sm font-medium">
              {theme === "dark" ? (
                <Moon className="h-4 w-4 text-indigo-400" />
              ) : (
                <Sun className="h-4 w-4 text-amber-500" />
              )}
              Тёмная тема
            </span>
            <span
              className={cn(
                "flex h-6 w-11 items-center rounded-full p-0.5 transition",
                theme === "dark" ? "bg-indigo-600" : "bg-slate-300",
              )}
            >
              <span
                className={cn(
                  "block h-5 w-5 rounded-full bg-white shadow-sm transition",
                  theme === "dark" ? "translate-x-5" : "translate-x-0",
                )}
              />
            </span>
          </button>

          <a
            href={`${apiBase}/swagger-ui.html`}
            target="_blank"
            rel="noreferrer"
            className="flex w-full items-center justify-between rounded-xl border border-slate-200 p-3 text-sm font-medium transition hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-800/60"
          >
            <span className="flex items-center gap-2">
              <ShieldCheck className="h-4 w-4 text-emerald-500" />
              API-документация
            </span>
            <ExternalLink className="h-4 w-4 text-slate-400" />
          </a>

          <div className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-sm dark:border-slate-700">
            <span className="text-slate-500 dark:text-slate-400">Версия клиента</span>
            <span className="font-mono text-xs text-slate-500 dark:text-slate-400">2.0.0</span>
          </div>
        </div>

        <Button
          variant="danger"
          className="w-full"
          onClick={() => {
            onLogout();
            onClose();
          }}
        >
          <LogOut className="h-4 w-4" />
          Выйти из аккаунта
        </Button>
      </div>
    </Modal>
  );
}
