import { useState } from "react";
import {
  AlertCircle,
  ArrowRight,
  Eye,
  EyeOff,
  KeyRound,
  Loader2,
  Lock,
  Mail,
  MessageSquare,
  Moon,
  Radio,
  ShieldCheck,
  Sparkles,
  Sun,
  UserRound,
  Users,
} from "lucide-react";
import { ApiError } from "../api";
import type { Theme } from "../hooks/useTheme";
import { ResetPasswordDialog } from "./ResetPasswordDialog";
import { Button } from "./ui/Button";
import { Input } from "./ui/Input";
import { useToast } from "./toast/ToastContext";
import { cn } from "../lib/format";

type Mode = "login" | "register";

interface AuthScreenProps {
  onLogin: (login: string, password: string) => Promise<void>;
  onRegister: (name: string, login: string, password: string, masterKey: string) => Promise<void>;
  theme: Theme;
  onToggleTheme: () => void;
}

const features = [
  {
    icon: Radio,
    title: "Long polling",
    text: "Мгновенные обновления без WebSocket-инфраструктуры.",
  },
  {
    icon: Users,
    title: "Комнаты и участники",
    text: "Личные и групповые чаты с управлением доступом.",
  },
  {
    icon: ShieldCheck,
    title: "BCrypt и API-ключи",
    text: "Пароли хранятся в виде хешей, запросы — по Bearer-токену.",
  },
];

export function AuthScreen({ onLogin, onRegister, theme, onToggleTheme }: AuthScreenProps) {
  const { toast } = useToast();
  const [mode, setMode] = useState<Mode>("login");
  const [login, setLogin] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [masterKey, setMasterKey] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showMasterKey, setShowMasterKey] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [resetOpen, setResetOpen] = useState(false);

  const switchMode = (nextMode: Mode) => {
    setMode(nextMode);
    setError(null);
    setFieldErrors({});
    setPassword("");
    setMasterKey("");
  };

  const validate = (): boolean => {
    const nextErrors: Record<string, string> = {};
    if (!login.trim()) {
      nextErrors.login = "Укажите e-mail";
    }
    if (!password) {
      nextErrors.password = "Укажите пароль";
    }
    if (mode === "register") {
      if (name.trim().length < 2) {
        nextErrors.name = "Ник должен содержать минимум 2 символа";
      }
      if (password.length < 8) {
        nextErrors.password = "Пароль должен содержать минимум 8 символов";
      }
      if (masterKey.length < 8) {
        nextErrors.masterKey = "Мастер-ключ должен содержать минимум 8 символов";
      }
      if (masterKey && masterKey === password) {
        nextErrors.masterKey = "Пароль и мастер-ключ не должны совпадать";
      }
    }
    setFieldErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setError(null);

    if (!validate()) {
      return;
    }

    setSubmitting(true);
    try {
      if (mode === "login") {
        await onLogin(login.trim(), password);
        toast("С возвращением!", "success");
      } else {
        await onRegister(name.trim(), login.trim(), password, masterKey);
        toast("Аккаунт создан. Добро пожаловать!", "success");
      }
    } catch (exception) {
      if (exception instanceof ApiError) {
        setError(exception.message);
        setFieldErrors(exception.fields ?? {});
      } else {
        setError("Не удалось связаться с сервером");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-dvh bg-slate-100 dark:bg-slate-950">
      <section className="relative hidden w-1/2 overflow-hidden bg-slate-950 lg:flex lg:flex-col lg:justify-between">
        <div className="absolute -left-24 top-1/4 h-96 w-96 rounded-full bg-indigo-600/30 blur-3xl" />
        <div className="absolute -right-20 bottom-0 h-96 w-96 rounded-full bg-fuchsia-600/20 blur-3xl" />
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_1px_1px,rgb(255_255_255_/_0.06)_1px,transparent_0)] [background-size:24px_24px]" />

        <div className="relative z-10 p-10 xl:p-14">
          <div className="flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-white/10 text-white ring-1 ring-white/20">
              <MessageSquare className="h-6 w-6" />
            </span>
            <div>
              <p className="text-lg font-semibold text-white">SpringBootChat</p>
              <p className="text-xs text-slate-400">Long polling chat, переосмысленный</p>
            </div>
          </div>

          <h1 className="mt-16 max-w-lg text-4xl font-semibold leading-tight tracking-tight text-white xl:text-5xl">
            Общение, которое не заставляет ждать.
          </h1>
          <p className="mt-5 max-w-md text-base leading-relaxed text-slate-300">
            Современный веб-клиент для старого доброго чата: комнаты, история сообщений и обновления
            в реальном времени.
          </p>

          <div className="mt-10 space-y-3">
            <div className="max-w-sm rounded-2xl rounded-bl-md bg-white/10 px-4 py-3 text-sm text-slate-100 ring-1 ring-white/10">
              Привет! Готов к новому фронтенду?
            </div>
            <div className="ml-auto max-w-sm rounded-2xl rounded-br-md bg-indigo-500 px-4 py-3 text-sm text-white shadow-lg shadow-indigo-950/40">
              Да, Spring Boot 4 уже поднялся 🚀
            </div>
          </div>
        </div>

        <div className="relative z-10 space-y-4 p-10 xl:p-14">
          {features.map((feature) => (
            <div key={feature.title} className="flex items-start gap-3">
              <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-white/10 text-indigo-300">
                <feature.icon className="h-4 w-4" />
              </span>
              <div>
                <p className="text-sm font-medium text-white">{feature.title}</p>
                <p className="text-xs leading-relaxed text-slate-400">{feature.text}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="relative flex flex-1 items-center justify-center px-4 py-10 sm:px-8">
        <button
          type="button"
          onClick={onToggleTheme}
          className="absolute right-4 top-4 flex h-10 w-10 items-center justify-center rounded-xl text-slate-500 transition hover:bg-white hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-900 dark:hover:text-white"
          aria-label={theme === "dark" ? "Светлая тема" : "Тёмная тема"}
        >
          {theme === "dark" ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
        </button>

        <div className="w-full max-w-md animate-fade-in">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-indigo-600 text-white shadow-lg shadow-indigo-600/30">
              <MessageSquare className="h-6 w-6" />
            </span>
            <div>
              <p className="text-lg font-semibold">SpringBootChat</p>
              <p className="text-xs text-slate-500 dark:text-slate-400">Веб-клиент чата</p>
            </div>
          </div>

          <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-xl shadow-slate-950/5 dark:border-slate-800 dark:bg-slate-900 sm:p-8">
            <div className="mb-6 flex items-start justify-between gap-4">
              <div>
                <h2 className="text-2xl font-semibold tracking-tight">
                  {mode === "login" ? "С возвращением" : "Создать аккаунт"}
                </h2>
                <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
                  {mode === "login"
                    ? "Войдите, чтобы продолжить общение."
                    : "Пара полей — и можно начинать."}
                </p>
              </div>
              <Sparkles className="mt-1 h-5 w-5 text-indigo-500" />
            </div>

            <div className="mb-6 grid grid-cols-2 gap-1 rounded-xl bg-slate-100 p-1 dark:bg-slate-800">
              <button
                type="button"
                onClick={() => switchMode("login")}
                className={cn(
                  "h-9 rounded-lg text-sm font-medium transition",
                  mode === "login"
                    ? "bg-white text-slate-900 shadow-sm dark:bg-slate-700 dark:text-white"
                    : "text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200",
                )}
              >
                Вход
              </button>
              <button
                type="button"
                onClick={() => switchMode("register")}
                className={cn(
                  "h-9 rounded-lg text-sm font-medium transition",
                  mode === "register"
                    ? "bg-white text-slate-900 shadow-sm dark:bg-slate-700 dark:text-white"
                    : "text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200",
                )}
              >
                Регистрация
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              {error ? (
                <div
                  className="flex items-start gap-2 rounded-xl bg-rose-50 px-3 py-2.5 text-sm text-rose-700 dark:bg-rose-500/10 dark:text-rose-300"
                  role="alert"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  <p>{error}</p>
                </div>
              ) : null}

              {mode === "register" ? (
                <Input
                  label="Ник"
                  type="text"
                  autoComplete="nickname"
                  placeholder="Как вас называть?"
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  icon={<UserRound className="h-4 w-4" />}
                  error={fieldErrors.name}
                  maxLength={32}
                />
              ) : null}

              <Input
                label="E-mail"
                type={mode === "register" ? "email" : "text"}
                inputMode="email"
                autoComplete="email"
                placeholder="you@example.com"
                value={login}
                onChange={(event) => setLogin(event.target.value)}
                icon={<Mail className="h-4 w-4" />}
                error={fieldErrors.login}
              />

              <Input
                label="Пароль"
                type={showPassword ? "text" : "password"}
                autoComplete={mode === "login" ? "current-password" : "new-password"}
                placeholder={mode === "login" ? "Ваш пароль" : "Минимум 8 символов"}
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                icon={<Lock className="h-4 w-4" />}
                error={fieldErrors.password}
                rightSlot={
                  <button
                    type="button"
                    onClick={() => setShowPassword((value) => !value)}
                    className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800 dark:hover:text-slate-200"
                    aria-label={showPassword ? "Скрыть пароль" : "Показать пароль"}
                  >
                    {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                }
              />

              {mode === "register" ? (
                <Input
                  label="Мастер-ключ"
                  type={showMasterKey ? "text" : "password"}
                  autoComplete="off"
                  placeholder="Минимум 8 символов"
                  value={masterKey}
                  onChange={(event) => setMasterKey(event.target.value)}
                  icon={<KeyRound className="h-4 w-4" />}
                  error={fieldErrors.masterKey}
                  hint="Нужен для восстановления пароля. Сохраните его в надёжном месте."
                  rightSlot={
                    <button
                      type="button"
                      onClick={() => setShowMasterKey((value) => !value)}
                      className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800 dark:hover:text-slate-200"
                      aria-label={showMasterKey ? "Скрыть мастер-ключ" : "Показать мастер-ключ"}
                    >
                      {showMasterKey ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                    </button>
                  }
                />
              ) : null}

              <Button type="submit" className="h-11 w-full" disabled={submitting}>
                {submitting ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <ArrowRight className="h-4 w-4" />
                )}
                {mode === "login" ? "Войти" : "Зарегистрироваться"}
              </Button>
            </form>

            {mode === "login" ? (
              <button
                type="button"
                onClick={() => setResetOpen(true)}
                className="mt-4 w-full text-center text-sm font-medium text-indigo-600 transition hover:text-indigo-500 dark:text-indigo-400"
              >
                Забыли пароль?
              </button>
            ) : (
              <p className="mt-4 text-center text-xs leading-relaxed text-slate-500 dark:text-slate-400">
                Уже есть аккаунт?{" "}
                <button
                  type="button"
                  onClick={() => switchMode("login")}
                  className="font-medium text-indigo-600 hover:text-indigo-500 dark:text-indigo-400"
                >
                  Войти
                </button>
              </p>
            )}
          </div>

          <p className="mt-6 text-center text-xs text-slate-500 dark:text-slate-400">
            Spring Boot 4 · React 19 · MongoDB · Long polling
          </p>
        </div>
      </section>

      <ResetPasswordDialog
        open={resetOpen}
        initialLogin={login}
        onClose={() => setResetOpen(false)}
        onSuccess={(resetLogin) => {
          setLogin(resetLogin);
          switchMode("login");
        }}
      />
    </div>
  );
}
