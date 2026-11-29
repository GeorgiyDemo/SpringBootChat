import { Menu, Users } from "lucide-react";
import type { ConnectionStatus, Room } from "../types";
import { membersLabel } from "../lib/format";
import { Avatar } from "./Avatar";
import { ConnectionBadge } from "./ConnectionBadge";
import { Button } from "./ui/Button";

interface ChatHeaderProps {
  room: Room;
  connection: ConnectionStatus;
  onOpenMembers: () => void;
  onOpenSidebar: () => void;
}

export function ChatHeader({ room, connection, onOpenMembers, onOpenSidebar }: ChatHeaderProps) {
  return (
    <header className="flex h-16 shrink-0 items-center gap-3 border-b border-slate-200 bg-white/80 px-3 backdrop-blur dark:border-slate-800 dark:bg-slate-900/70 sm:px-5">
      <Button
        variant="ghost"
        size="icon"
        onClick={onOpenSidebar}
        className="lg:hidden"
        aria-label="Открыть список чатов"
        aria-haspopup="dialog"
      >
        <Menu className="h-5 w-5" />
      </Button>

      <Avatar name={room.name} seed={room.id} size="lg" />

      <div className="min-w-0 flex-1">
        <h1 className="truncate text-sm font-semibold sm:text-base">{room.name}</h1>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          {membersLabel(room.users.length)}
        </p>
      </div>

      <ConnectionBadge status={connection} compact />

      <Button variant="secondary" size="sm" onClick={onOpenMembers} aria-label="Участники">
        <Users className="h-4 w-4" />
        <span className="hidden sm:inline">Участники</span>
      </Button>
    </header>
  );
}
