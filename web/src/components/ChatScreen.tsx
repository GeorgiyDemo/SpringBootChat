import { AlertCircle, Loader2, Menu, MessageSquarePlus, MessagesSquare } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { useChat } from "../hooks/useChat";
import type { Theme } from "../hooks/useTheme";
import type { Session } from "../types";
import { ChatHeader } from "./ChatHeader";
import { Composer } from "./Composer";
import { CreateRoomDialog } from "./CreateRoomDialog";
import { MembersDialog } from "./MembersDialog";
import { MessageList } from "./MessageList";
import { ProfileDialog } from "./ProfileDialog";
import { Sidebar } from "./Sidebar";
import { Button } from "./ui/Button";
import { useToast } from "./toast/ToastContext";

interface ChatScreenProps {
  session: Session;
  theme: Theme;
  onToggleTheme: () => void;
  onLogout: () => void;
  onUnauthorized: () => void;
}

export function ChatScreen({
  session,
  theme,
  onToggleTheme,
  onLogout,
  onUnauthorized,
}: ChatScreenProps) {
  const { toast } = useToast();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [roomSearch, setRoomSearch] = useState("");
  const [createOpen, setCreateOpen] = useState(false);
  const [membersOpen, setMembersOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  useEffect(() => {
    if (!sidebarOpen) {
      return;
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setSidebarOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [sidebarOpen]);

  const handleError = useCallback(
    (message: string) => {
      toast(message, "error");
    },
    [toast],
  );

  const handleUnauthorized = useCallback(() => {
    toast("Сессия истекла. Войдите заново.", "info");
    onUnauthorized();
  }, [onUnauthorized, toast]);

  const {
    rooms,
    roomsLoading,
    roomsError,
    selectedRoomId,
    selectedRoom,
    messages,
    messagesLoading,
    messagesError,
    loadingOlder,
    hasMore,
    members,
    membersLoading,
    membersError,
    unread,
    connection,
    sending,
    selectRoom,
    createRoom,
    deleteRoom,
    loadMembers,
    addMember,
    removeMember,
    sendMessage,
    deleteMessage,
    loadOlder,
    reloadMessages,
    refreshRooms,
  } = useChat({ session, onUnauthorized: handleUnauthorized, onError: handleError });

  const handleSelectRoom = (roomId: string) => {
    selectRoom(roomId);
    setSidebarOpen(false);
  };

  const handleCreateRoom = async (name: string, memberIds: string[]) => {
    await createRoom(name, memberIds);
    toast("Чат создан", "success");
  };

  const handleDeleteRoom = async (roomId: string) => {
    await deleteRoom(roomId);
    toast("Комната удалена", "info");
  };

  const handleAddMember = async (roomId: string, userId: string) => {
    await addMember(roomId, userId);
    toast("Участник добавлен", "success");
  };

  const handleRemoveMember = async (roomId: string, userId: string) => {
    await removeMember(roomId, userId);
    toast("Участник удалён", "info");
  };

  const handleDeleteMessage = useCallback(
    async (messageId: string) => {
      try {
        await deleteMessage(messageId);
        toast("Сообщение удалено", "info");
      } catch (exception) {
        toast(
          exception instanceof Error ? exception.message : "Не удалось удалить сообщение",
          "error",
        );
      }
    },
    [deleteMessage, toast],
  );

  const sidebarProps = {
    currentUser: session.user,
    rooms,
    selectedRoomId,
    unread,
    loading: roomsLoading,
    search: roomSearch,
    onSearchChange: setRoomSearch,
    onSelectRoom: handleSelectRoom,
    onNewChat: () => {
      setCreateOpen(true);
      setSidebarOpen(false);
    },
    onOpenProfile: () => {
      setProfileOpen(true);
      setSidebarOpen(false);
    },
    onLogout: () => {
      toast("Вы вышли из аккаунта", "info");
      onLogout();
    },
    connection,
    theme,
    onToggleTheme,
  };

  return (
    <div className="flex h-dvh overflow-hidden bg-slate-100 dark:bg-slate-950">
      <aside className="hidden w-80 shrink-0 border-r border-slate-200 dark:border-slate-800 lg:block">
        <Sidebar {...sidebarProps} />
      </aside>

      {sidebarOpen ? (
        <div
          className="fixed inset-0 z-40 lg:hidden"
          role="dialog"
          aria-modal="true"
          aria-label="Список чатов"
        >
          <button
            type="button"
            className="absolute inset-0 bg-slate-950/50 backdrop-blur-sm"
            onClick={() => setSidebarOpen(false)}
            aria-label="Закрыть список чатов"
          />
          <div className="absolute inset-y-0 left-0 w-[min(20rem,85vw)] border-r border-slate-200 bg-slate-50 shadow-2xl animate-fade-in dark:border-slate-800 dark:bg-slate-900">
            <Sidebar {...sidebarProps} onCloseMobile={() => setSidebarOpen(false)} />
          </div>
        </div>
      ) : null}

      <main className="flex min-w-0 flex-1 flex-col">
        {selectedRoom ? (
          <>
            <ChatHeader
              room={selectedRoom}
              connection={connection}
              onOpenMembers={() => setMembersOpen(true)}
              onOpenSidebar={() => setSidebarOpen(true)}
            />
            <MessageList
              room={selectedRoom}
              currentUser={session.user}
              messages={messages}
              loading={messagesLoading}
              error={messagesError}
              loadingOlder={loadingOlder}
              hasMore={hasMore}
              onLoadOlder={loadOlder}
              onRetry={reloadMessages}
              onDeleteMessage={handleDeleteMessage}
            />
            <Composer key={selectedRoom.id} onSend={sendMessage} sending={sending} />
          </>
        ) : (
          <div className="flex h-full flex-col">
            <div className="flex h-16 shrink-0 items-center gap-3 border-b border-slate-200 px-3 dark:border-slate-800 sm:px-5 lg:hidden">
              <Button
                variant="ghost"
                size="icon"
                onClick={() => setSidebarOpen(true)}
                aria-label="Открыть список чатов"
                aria-haspopup="dialog"
              >
                <Menu className="h-5 w-5" />
              </Button>
              <p className="text-sm font-semibold">SpringBootChat</p>
            </div>

            <div className="flex flex-1 flex-col items-center justify-center px-6 text-center">
              {roomsError ? (
                <>
                  <span className="flex h-20 w-20 items-center justify-center rounded-3xl bg-rose-50 text-rose-500 shadow-sm ring-1 ring-rose-200 dark:bg-rose-500/10 dark:ring-rose-500/20">
                    <AlertCircle className="h-9 w-9" />
                  </span>
                  <h2 className="mt-5 text-xl font-semibold">Не удалось загрузить чаты</h2>
                  <p className="mt-2 max-w-sm text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                    {roomsError}
                  </p>
                  <Button className="mt-6" onClick={() => void refreshRooms()}>
                    Повторить
                  </Button>
                </>
              ) : roomsLoading ? (
                <>
                  <Loader2 className="h-8 w-8 animate-spin text-indigo-500" />
                  <p className="mt-3 text-sm text-slate-500 dark:text-slate-400">
                    Загружаем чаты...
                  </p>
                </>
              ) : (
                <>
                  <span className="flex h-20 w-20 items-center justify-center rounded-3xl bg-white text-indigo-500 shadow-sm ring-1 ring-slate-200 dark:bg-slate-900 dark:ring-slate-800">
                    <MessagesSquare className="h-9 w-9" />
                  </span>
                  <h2 className="mt-5 text-xl font-semibold">
                    {rooms.length === 0 ? "Начните первый чат" : "Выберите чат"}
                  </h2>
                  <p className="mt-2 max-w-sm text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                    {rooms.length === 0
                      ? "Создайте комнату, пригласите друзей или коллег — и начните общение."
                      : "Слева список ваших комнат. Выберите одну, чтобы продолжить."}
                  </p>
                  <Button className="mt-6" onClick={() => setCreateOpen(true)}>
                    <MessageSquarePlus className="h-4 w-4" />
                    Новый чат
                  </Button>
                </>
              )}
            </div>
          </div>
        )}
      </main>

      <CreateRoomDialog
        open={createOpen}
        token={session.token}
        onClose={() => setCreateOpen(false)}
        onCreate={handleCreateRoom}
      />

      {selectedRoom ? (
        <MembersDialog
          open={membersOpen}
          room={selectedRoom}
          currentUser={session.user}
          token={session.token}
          members={members}
          loading={membersLoading}
          error={membersError}
          onClose={() => setMembersOpen(false)}
          onLoad={loadMembers}
          onAdd={handleAddMember}
          onRemove={handleRemoveMember}
          onDeleteRoom={handleDeleteRoom}
        />
      ) : null}

      <ProfileDialog
        open={profileOpen}
        user={session.user}
        theme={theme}
        onClose={() => setProfileOpen(false)}
        onToggleTheme={onToggleTheme}
        onLogout={() => {
          toast("Вы вышли из аккаунта", "info");
          onLogout();
        }}
      />
    </div>
  );
}
