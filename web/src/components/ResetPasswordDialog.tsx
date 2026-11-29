import { useEffect, useState } from "react";
import { Eye, EyeOff, KeyRound, Loader2, Lock, Mail } from "lucide-react";
import { api, ApiError } from "../api";
import { Modal } from "./Modal";
import { Button } from "./ui/Button";
import { Input } from "./ui/Input";
import { useToast } from "./toast/ToastContext";

interface ResetPasswordDialogProps {
  open: boolean;
  initialLogin: string;
  onClose: () => void;
  onSuccess: (login: string) => void;
}

export function ResetPasswordDialog({
  open,
  initialLogin,
  onClose,
  onSuccess,
}: ResetPasswordDialogProps) {
  const { toast } = useToast();
  const [login, setLogin] = useState(initialLogin);
  const [masterKey, setMasterKey] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [showMasterKey, setShowMasterKey] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (open) {
      setLogin(initialLogin);
      setMasterKey("");
      setNewPassword("");
      setError(null);
      setFieldErrors({});
    }
  }, [open, initialLogin]);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setError(null);
    setFieldErrors({});

    if (!login.trim() || !masterKey || !newPassword) {
      setError("Заполните все поля");
      return;
    }
    if (newPassword.length < 8) {
      setFieldErrors({ newPassword: "Пароль должен содержать минимум 8 символов" });
      return;
    }

    setSubmitting(true);
    try {
      await api.resetPassword(login.trim(), masterKey, newPassword);
      toast("Пароль изменён. Войдите с новым паролем.", "success");
      onSuccess(login.trim());
      onClose();
    } catch (exception) {
      if (exception instanceof ApiError) {
        setError(exception.message);
        setFieldErrors(exception.fields ?? {});
      } else {
        setError("Не удалось сменить пароль");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Восстановление пароля"
      description="Понадобится мастер-ключ, который вы указали при регистрации."
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Отмена
          </Button>
          <Button type="submit" form="reset-password-form" disabled={submitting}>
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : null}
            Сменить пароль
          </Button>
        </>
      }
    >
      <form id="reset-password-form" onSubmit={handleSubmit} className="space-y-4">
        {error ? (
          <p
            className="rounded-xl bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:bg-rose-500/10 dark:text-rose-300"
            role="alert"
          >
            {error}
          </p>
        ) : null}

        <Input
          label="E-mail"
          type="email"
          autoComplete="email"
          placeholder="you@example.com"
          value={login}
          onChange={(event) => setLogin(event.target.value)}
          icon={<Mail className="h-4 w-4" />}
          error={fieldErrors.login}
        />

        <Input
          label="Мастер-ключ"
          type={showMasterKey ? "text" : "password"}
          autoComplete="off"
          placeholder="Ключ для восстановления"
          value={masterKey}
          onChange={(event) => setMasterKey(event.target.value)}
          icon={<KeyRound className="h-4 w-4" />}
          error={fieldErrors.masterKey}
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

        <Input
          label="Новый пароль"
          type={showPassword ? "text" : "password"}
          autoComplete="new-password"
          placeholder="Минимум 8 символов"
          value={newPassword}
          onChange={(event) => setNewPassword(event.target.value)}
          icon={<Lock className="h-4 w-4" />}
          error={fieldErrors.newPassword}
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
      </form>
    </Modal>
  );
}
