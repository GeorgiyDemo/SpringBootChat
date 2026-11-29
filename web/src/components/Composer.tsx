import { Loader2, SendHorizontal } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { cn } from "../lib/format";

interface ComposerProps {
  onSend: (text: string) => Promise<void>;
  sending: boolean;
}

const MAX_LENGTH = 4000;

export function Composer({ onSend, sending }: ComposerProps) {
  const [value, setValue] = useState("");
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    const element = textareaRef.current;
    if (!element) {
      return;
    }
    element.style.height = "0px";
    element.style.height = `${Math.min(element.scrollHeight, 168)}px`;
  }, [value]);

  const submit = async () => {
    const text = value.trim();
    if (!text || sending) {
      return;
    }
    try {
      await onSend(text);
      setValue((current) => (current.trim() === text ? "" : current));
    } catch {
      // Текст остаётся в поле, чтобы можно было повторить отправку.
    }
  };

  return (
    <div className="shrink-0 border-t border-slate-200 bg-white/85 px-3 py-3 backdrop-blur dark:border-slate-800 dark:bg-slate-900/80 sm:px-5">
      <form
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
        className="mx-auto max-w-3xl"
      >
        <div className="flex items-end gap-2 rounded-2xl border border-slate-200 bg-white p-1.5 shadow-sm transition focus-within:border-indigo-500 focus-within:ring-4 focus-within:ring-indigo-500/10 dark:border-slate-700 dark:bg-slate-800">
          <textarea
            ref={textareaRef}
            value={value}
            onChange={(event) => setValue(event.target.value.slice(0, MAX_LENGTH))}
            onKeyDown={(event) => {
              if (event.key === "Enter" && !event.shiftKey && !event.nativeEvent.isComposing) {
                event.preventDefault();
                void submit();
              }
            }}
            rows={1}
            maxLength={MAX_LENGTH}
            enterKeyHint="send"
            placeholder="Написать сообщение..."
            aria-label="Текст сообщения"
            className="max-h-40 min-h-10 flex-1 resize-none bg-transparent px-2.5 py-2 text-sm leading-relaxed text-slate-900 outline-none placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
          />

          <button
            type="submit"
            disabled={!value.trim() || sending}
            aria-label="Отправить сообщение"
            className={cn(
              "mb-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl transition",
              value.trim() && !sending
                ? "bg-indigo-600 text-white shadow-sm shadow-indigo-600/30 hover:bg-indigo-500"
                : "bg-slate-100 text-slate-400 dark:bg-slate-700 dark:text-slate-500",
            )}
          >
            {sending ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <SendHorizontal className="h-4 w-4" />
            )}
          </button>
        </div>

        <div className="mt-1.5 flex items-center justify-between px-1">
          <p className="hidden text-[11px] text-slate-400 sm:block">
            Enter — отправить, Shift+Enter — новая строка
          </p>
          {value.length > MAX_LENGTH - 500 ? (
            <p className="text-[11px] text-slate-400">
              {value.length} / {MAX_LENGTH}
            </p>
          ) : null}
        </div>
      </form>
    </div>
  );
}
