const timeFormatter = new Intl.DateTimeFormat("ru-RU", {
  hour: "2-digit",
  minute: "2-digit",
});

const dayFormatter = new Intl.DateTimeFormat("ru-RU", {
  day: "numeric",
  month: "long",
  year: "numeric",
});

const shortDayFormatter = new Intl.DateTimeFormat("ru-RU", {
  day: "numeric",
  month: "short",
});

const memberSinceFormatter = new Intl.DateTimeFormat("ru-RU", {
  month: "long",
  year: "numeric",
});

const roomTimeFormatter = new Intl.DateTimeFormat("ru-RU", {
  day: "2-digit",
  month: "2-digit",
});

export function cn(...classes: Array<string | false | null | undefined>): string {
  return classes.filter(Boolean).join(" ");
}

export function formatTime(timestamp: number): string {
  return timeFormatter.format(new Date(timestamp));
}

export function isSameDay(left: number, right: number): boolean {
  const a = new Date(left);
  const b = new Date(right);
  return (
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate()
  );
}

export function formatDay(timestamp: number): string {
  const now = Date.now();
  const yesterday = now - 24 * 60 * 60 * 1000;

  if (isSameDay(timestamp, now)) {
    return "Сегодня";
  }
  if (isSameDay(timestamp, yesterday)) {
    return "Вчера";
  }
  if (new Date(timestamp).getFullYear() === new Date(now).getFullYear()) {
    return shortDayFormatter.format(new Date(timestamp));
  }
  return dayFormatter.format(new Date(timestamp));
}

export function formatRoomTime(timestamp: number | null | undefined): string {
  if (!timestamp) {
    return "";
  }
  if (isSameDay(timestamp, Date.now())) {
    return formatTime(timestamp);
  }
  return roomTimeFormatter.format(new Date(timestamp));
}

export function formatMemberSince(timestamp: number): string {
  if (!timestamp) {
    return "давно";
  }
  return memberSinceFormatter.format(new Date(timestamp));
}

export function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return "?";
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
}

function hashString(value: string): number {
  let hash = 0;
  for (let index = 0; index < value.length; index += 1) {
    hash = (hash * 31 + value.charCodeAt(index)) | 0;
  }
  return Math.abs(hash);
}

export function avatarStyle(seed: string): { background: string } {
  const hash = hashString(seed || "?");
  const hue = hash % 360;
  const secondHue = (hue + 35) % 360;
  return {
    background: `linear-gradient(135deg, hsl(${hue} 72% 48%), hsl(${secondHue} 76% 38%))`,
  };
}

export function truncate(value: string, maxLength = 60): string {
  const normalized = value.replace(/\s+/g, " ").trim();
  if (normalized.length <= maxLength) {
    return normalized;
  }
  return `${normalized.slice(0, maxLength - 1)}…`;
}

export function pluralizeRu(count: number, one: string, few: string, many: string): string {
  const mod10 = count % 10;
  const mod100 = count % 100;
  if (mod10 === 1 && mod100 !== 11) {
    return one;
  }
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
    return few;
  }
  return many;
}

export function membersLabel(count: number): string {
  return `${count} ${pluralizeRu(count, "участник", "участника", "участников")}`;
}
