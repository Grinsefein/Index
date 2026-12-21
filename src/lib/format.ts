import type {Contact} from '../shared/types.ts';

export function getDisplayName(c: Partial<Contact>): string {
  const full = `${c.firstName ?? ''} ${c.lastName ?? ''}`.trim();
  if (full) return full;
  if (c.nickname?.trim()) return c.nickname.trim();
  if (c.organization?.trim()) return c.organization.trim();
  if (c.emails?.[0]?.value) return c.emails[0].value;
  if (c.phones?.[0]?.value) return c.phones[0].value;
  return 'Unnamed contact';
}

export function getInitials(c: Partial<Contact>): string {
  const first = c.firstName?.trim()?.[0] ?? '';
  const last = c.lastName?.trim()?.[0] ?? '';
  if (first || last) return `${first}${last}`.toUpperCase();
  const org = c.organization?.trim()?.[0];
  if (org) return org.toUpperCase();
  return '?';
}

export function normalizePhone(value: string): string {
  return value.replace(/\D/g, '');
}

export function safeTelHref(phone: string): string {
  const cleaned = phone.replace(/[^+\d*#,;]/g, '');
  return cleaned ? `tel:${cleaned}` : '#';
}

export function safeSmsHref(phone: string, body?: string): string {
  const cleaned = phone.replace(/[^+\d]/g, '');
  if (!cleaned) return '#';
  return body ? `sms:${cleaned}?body=${encodeURIComponent(body)}` : `sms:${cleaned}`;
}

export function safeMailtoHref(email: string, subject?: string): string {
  const trimmed = email.trim();
  if (!trimmed || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) return '#';
  return subject ? `mailto:${trimmed}?subject=${encodeURIComponent(subject)}` : `mailto:${trimmed}`;
}

export function safeExternalHref(url: string): string | null {
  try {
    const parsed = new URL(url.trim());
    if (parsed.protocol === 'http:' || parsed.protocol === 'https:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

export function toYMD(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function todayYMD(): string {
  return toYMD(new Date());
}

export function addDaysYMD(ymd: string, days: number): string {
  const [y, m, d] = ymd.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  dt.setDate(dt.getDate() + days);
  return toYMD(dt);
}

export interface ParsedMilestoneDate {
  year: number | null;
  month: number; // 1-12
  day: number; // 1-31
}

export function parseMilestoneDate(raw: string): ParsedMilestoneDate | null {
  if (!raw) return null;
  const full = /^(\d{4})-(\d{2})-(\d{2})$/.exec(raw);
  if (full) {
    return {year: Number(full[1]), month: Number(full[2]), day: Number(full[3])};
  }
  const partial = /^--(\d{2})-(\d{2})$/.exec(raw);
  if (partial) {
    return {year: null, month: Number(partial[1]), day: Number(partial[2])};
  }
  return null;
}

export function formatShortDate(raw: string): string {
  const parsed = parseMilestoneDate(raw);
  if (!parsed) return raw;
  const dt = new Date(parsed.year ?? 2000, parsed.month - 1, parsed.day);
  return dt.toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    ...(parsed.year ? {year: 'numeric'} : {}),
  });
}

export function daysUntilNextOccurrence(raw: string): number | null {
  const parsed = parseMilestoneDate(raw);
  if (!parsed) return null;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  let next = new Date(today.getFullYear(), parsed.month - 1, parsed.day);
  if (next.getTime() < today.getTime()) {
    next = new Date(today.getFullYear() + 1, parsed.month - 1, parsed.day);
  }
  return Math.round((next.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
}

export function turningAge(raw: string, year?: number): number | null {
  const parsed = parseMilestoneDate(raw);
  if (!parsed?.year) return null;
  const targetYear = year ?? new Date().getFullYear();
  const diff = targetYear - parsed.year;
  return diff > 0 && diff < 130 ? diff : null;
}

export function formatRelativeTimestamp(iso: string): string {
  const dt = new Date(iso);
  if (Number.isNaN(dt.getTime())) return '';
  const diffMs = Date.now() - dt.getTime();
  const diffMin = Math.floor(diffMs / 60000);
  if (diffMin < 1) return 'Just now';
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay < 7) return `${diffDay}d ago`;
  return dt.toLocaleDateString(undefined, {month: 'short', day: 'numeric', year: 'numeric'});
}
