import { cn } from "../lib/format";
import type { ConnectionStatus } from "../types";

interface ConnectionBadgeProps {
  status: ConnectionStatus;
  compact?: boolean;
}

const statusConfig: Record<
  ConnectionStatus,
  { label: string; dot: string; text: string; pulse?: boolean }
> = {
  online: {
    label: "В сети",
    dot: "bg-emerald-500",
    text: "text-emerald-600 dark:text-emerald-400",
  },
  connecting: {
    label: "Подключение",
    dot: "bg-amber-500",
    text: "text-amber-600 dark:text-amber-400",
    pulse: true,
  },
  offline: {
    label: "Нет связи",
    dot: "bg-rose-500",
    text: "text-rose-600 dark:text-rose-400",
    pulse: true,
  },
};

export function ConnectionBadge({ status, compact }: ConnectionBadgeProps) {
  const config = statusConfig[status];

  return (
    <span
      className={cn("inline-flex items-center gap-1.5 text-xs font-medium", config.text)}
      title={config.label}
      aria-label={config.label}
      role="status"
    >
      <span className="relative flex h-2 w-2">
        {config.pulse ? (
          <span
            className={cn(
              "absolute inline-flex h-full w-full animate-ping rounded-full opacity-60",
              config.dot,
            )}
          />
        ) : null}
        <span className={cn("relative inline-flex h-2 w-2 rounded-full", config.dot)} />
      </span>
      {compact ? null : <span>{config.label}</span>}
    </span>
  );
}
