import { cn, avatarStyle, initials } from "../lib/format";

type AvatarSize = "sm" | "md" | "lg" | "xl";

interface AvatarProps {
  name: string;
  seed?: string;
  size?: AvatarSize;
  className?: string;
  online?: boolean;
}

const sizes: Record<AvatarSize, string> = {
  sm: "h-7 w-7 text-[10px]",
  md: "h-9 w-9 text-xs",
  lg: "h-11 w-11 text-sm",
  xl: "h-16 w-16 text-lg",
};

export function Avatar({ name, seed, size = "md", className, online }: AvatarProps) {
  return (
    <span className={cn("relative inline-flex shrink-0", sizes[size], className)}>
      <span
        className="flex h-full w-full items-center justify-center rounded-2xl font-semibold text-white shadow-sm"
        style={avatarStyle(seed ?? name)}
        aria-hidden="true"
      >
        {initials(name)}
      </span>
      {online ? (
        <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-white bg-emerald-500 dark:border-slate-900" />
      ) : null}
    </span>
  );
}
