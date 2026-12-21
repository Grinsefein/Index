import type {
  AuthSessionResponse,
  AuthStatusResponse,
  Contact,
  ContactLabel,
  Interaction,
  InteractionType,
  PublicUser,
  Reminder,
  ReminderRecurrence,
  WorkspaceSnapshot,
} from '../shared/types.ts';

const SNAPSHOT_CACHE_KEY = 'kinbook_offline_snapshot_v1';
const QUEUE_KEY = 'kinbook_pending_queue_v1';

// Auth token is kept strictly in memory (never in localStorage or sessionStorage).
let memoryToken: string | null = null;

export function setAuthToken(token: string | null): void {
  memoryToken = token;
}

export function getAuthToken(): string | null {
  return memoryToken;
}

export interface QueuedMutation {
  id: string;
  method: 'POST' | 'PUT' | 'DELETE';
  path: string;
  body?: unknown;
  createdAt: string;
}

function readQueue(): QueuedMutation[] {
  try {
    const raw = localStorage.getItem(QUEUE_KEY);
    return raw ? (JSON.parse(raw) as QueuedMutation[]) : [];
  } catch {
    return [];
  }
}

function writeQueue(items: QueuedMutation[]): void {
  try {
    localStorage.setItem(QUEUE_KEY, JSON.stringify(items));
  } catch {
    // Ignore storage quota errors
  }
}

export function getPendingQueueCount(): number {
  return readQueue().length;
}

export function cacheSnapshot(snapshot: WorkspaceSnapshot): void {
  try {
    localStorage.setItem(SNAPSHOT_CACHE_KEY, JSON.stringify(snapshot));
  } catch {
    // Ignore quota issues
  }
}

export function readCachedSnapshot(): WorkspaceSnapshot | null {
  try {
    const raw = localStorage.getItem(SNAPSHOT_CACHE_KEY);
    return raw ? (JSON.parse(raw) as WorkspaceSnapshot) : null;
  } catch {
    return null;
  }
}

export function enqueueMutation(method: QueuedMutation['method'], path: string, body?: unknown): void {
  const queue = readQueue();
  queue.push({
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    method,
    path,
    body,
    createdAt: new Date().toISOString(),
  });
  writeQueue(queue);
}

export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (memoryToken) headers.Authorization = `Bearer ${memoryToken}`;

  const res = await fetch(path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const data = (await res.json()) as {error?: string};
      if (data?.error) msg = data.error;
    } catch {
      // Keep default message
    }
    throw new ApiError(msg, res.status);
  }
  return (await res.json()) as T;
}

export async function flushPendingQueue(): Promise<number> {
  const queue = readQueue();
  if (queue.length === 0 || !memoryToken) return 0;
  const remaining: QueuedMutation[] = [];
  let flushed = 0;

  for (const item of queue) {
    try {
      await request(item.method, item.path, item.body);
      flushed++;
    } catch (err) {
      if (err instanceof ApiError && err.status >= 400 && err.status < 500) {
        // Drop invalid client conflict instead of stalling queue forever
        continue;
      }
      remaining.push(item);
    }
  }
  writeQueue(remaining);
  return flushed;
}

export const api = {
  authStatus: () => request<AuthStatusResponse>('GET', '/api/auth/status'),
  setup: (payload: {
    name: string;
    email: string;
    password: string;
    adminPasscode?: string;
    includeDemoData: boolean;
  }) => request<AuthSessionResponse>('POST', '/api/auth/setup', payload),
  login: (payload: {email: string; password: string}) =>
    request<AuthSessionResponse>('POST', '/api/auth/login', payload),
  register: (payload: {name: string; email: string; password: string}) =>
    request<AuthSessionResponse>('POST', '/api/auth/register', payload),
  logout: () => request<{ok: boolean}>('POST', '/api/auth/logout'),

  snapshot: () => request<WorkspaceSnapshot>('GET', '/api/snapshot'),

  addMember: (payload: {name: string; email: string; password: string}) =>
    request<{member: PublicUser}>('POST', '/api/members', payload),

  createContact: (contact: Partial<Contact>) =>
    request<{contact: Contact}>('POST', '/api/contacts', contact),
  updateContact: (id: string, contact: Partial<Contact>) =>
    request<{contact: Contact}>('PUT', `/api/contacts/${encodeURIComponent(id)}`, contact),
  trashContact: (id: string) =>
    request<{contact: Contact}>('POST', `/api/contacts/${encodeURIComponent(id)}/trash`),
  restoreContact: (id: string) =>
    request<{contact: Contact}>('POST', `/api/contacts/${encodeURIComponent(id)}/restore`),
  deleteContact: (id: string) =>
    request<{ok: boolean}>('DELETE', `/api/contacts/${encodeURIComponent(id)}`),
  bulkContacts: (payload: {ids: string[]; action: string; labelId?: string}) =>
    request<{affected: number}>('POST', '/api/contacts/bulk', payload),
  mergeContacts: (payload: {primaryId: string; duplicateIds: string[]; merged: Partial<Contact>}) =>
    request<{contact: Contact; removedIds: string[]}>('POST', '/api/contacts/merge', payload),
  dismissDuplicate: (key: string) =>
    request<{dismissedDuplicateKeys: string[]}>('POST', '/api/duplicates/dismiss', {key}),
  importContacts: (payload: {contacts: Partial<Contact>[]; labelId?: string}) =>
    request<{importedCount: number; contacts: Contact[]}>('POST', '/api/import', payload),

  createLabel: (payload: {name: string; color: string; isShared: boolean; memberIds: string[]}) =>
    request<{label: ContactLabel}>('POST', '/api/labels', payload),
  updateLabel: (id: string, payload: Partial<ContactLabel>) =>
    request<{label: ContactLabel}>('PUT', `/api/labels/${encodeURIComponent(id)}`, payload),
  deleteLabel: (id: string) =>
    request<{ok: boolean}>('DELETE', `/api/labels/${encodeURIComponent(id)}`),

  createInteraction: (payload: {contactId: string; type: InteractionType; summary: string; occurredAt?: string}) =>
    request<{interaction: Interaction}>('POST', '/api/interactions', payload),
  deleteInteraction: (id: string) =>
    request<{ok: boolean}>('DELETE', `/api/interactions/${encodeURIComponent(id)}`),

  createReminder: (payload: {
    contactId: string;
    title: string;
    dueDate: string;
    recurrence: ReminderRecurrence;
  }) => request<{reminder: Reminder}>('POST', '/api/reminders', payload),
  updateReminder: (id: string, payload: Partial<Reminder>) =>
    request<{reminder: Reminder}>('PUT', `/api/reminders/${encodeURIComponent(id)}`, payload),
  deleteReminder: (id: string) =>
    request<{ok: boolean}>('DELETE', `/api/reminders/${encodeURIComponent(id)}`),
};
