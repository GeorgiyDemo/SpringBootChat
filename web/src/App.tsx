import { Loader2, MessageSquare } from "lucide-react";
import { AuthScreen } from "./components/AuthScreen";
import { ChatScreen } from "./components/ChatScreen";
import { ToastProvider } from "./components/toast/ToastProvider";
import { useAuth } from "./hooks/useAuth";
import { useTheme } from "./hooks/useTheme";

function SplashScreen() {
  return (
    <div className="flex min-h-dvh flex-col items-center justify-center gap-4 bg-slate-950 text-white">
      <span className="flex h-16 w-16 items-center justify-center rounded-3xl bg-indigo-600 shadow-2xl shadow-indigo-600/30">
        <MessageSquare className="h-8 w-8" />
      </span>
      <div className="flex items-center gap-2 text-sm text-slate-400">
        <Loader2 className="h-4 w-4 animate-spin" />
        Загружаем SpringBootChat...
      </div>
    </div>
  );
}

export default function App() {
  const { session, restoring, login, register, logout, handleUnauthorized } = useAuth();
  const { theme, toggleTheme } = useTheme();

  if (restoring) {
    return <SplashScreen />;
  }

  return (
    <ToastProvider>
      {session ? (
        <ChatScreen
          session={session}
          theme={theme}
          onToggleTheme={toggleTheme}
          onLogout={logout}
          onUnauthorized={handleUnauthorized}
        />
      ) : (
        <AuthScreen
          onLogin={login}
          onRegister={register}
          theme={theme}
          onToggleTheme={toggleTheme}
        />
      )}
    </ToastProvider>
  );
}
