import { Component, type ErrorInfo, type ReactNode } from "react";
import { AlertTriangle, MessageSquare } from "lucide-react";

interface ErrorBoundaryProps {
  children: ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
}

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { hasError: false };

  static getDerivedStateFromError(): ErrorBoundaryState {
    return { hasError: true };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo): void {
    console.error("Необработанная ошибка UI", error, errorInfo);
  }

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    return (
      <div className="flex min-h-dvh flex-col items-center justify-center gap-4 bg-slate-100 px-6 text-center dark:bg-slate-950">
        <span className="flex h-16 w-16 items-center justify-center rounded-3xl bg-rose-50 text-rose-500 dark:bg-rose-500/10">
          <AlertTriangle className="h-8 w-8" />
        </span>
        <div>
          <h1 className="text-xl font-semibold">Что-то пошло не так</h1>
          <p className="mt-2 max-w-sm text-sm text-slate-500 dark:text-slate-400">
            Интерфейс столкнулся с неожиданной ошибкой. Перезагрузите страницу — данные не потеряны.
          </p>
        </div>
        <button
          type="button"
          onClick={() => window.location.reload()}
          className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-indigo-500"
        >
          <MessageSquare className="h-4 w-4" />
          Перезагрузить
        </button>
      </div>
    );
  }
}
