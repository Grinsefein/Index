import fs from 'fs';
import path from 'path';
import type {Contact, ContactLabel, Interaction, PublicUser, Reminder} from '../src/shared/types.ts';
import type {StoredUser} from './seed.ts';

export interface StoredSession {
  tokenHash: string;
  userId: string;
  createdAt: string;
  expiresAt: string;
}

export interface DatabaseSchema {
  version: number;
  users: StoredUser[];
  sessions: StoredSession[];
  contacts: Contact[];
  labels: ContactLabel[];
  interactions: Interaction[];
  reminders: Reminder[];
  dismissedDuplicateKeys: string[];
}

const DEFAULT_DATA_DIR = path.resolve(process.cwd(), 'data');

function resolveDbPath(): string {
  const defaultPath = path.join(DEFAULT_DATA_DIR, 'contacts-db.json');
  const configured = process.env.DATA_FILE_PATH?.trim();
  if (
    !configured ||
    configured === '""' ||
    configured === "''" ||
    /^MY_/i.test(configured) ||
    /^TODO_/i.test(configured)
  ) {
    return defaultPath;
  }
  const resolved = path.resolve(process.cwd(), configured);
  if (resolved.endsWith('.json')) {
    return resolved;
  }
  try {
    if (fs.existsSync(resolved) && fs.statSync(resolved).isDirectory()) {
      return path.join(resolved, 'contacts-db.json');
    }
  } catch {
    // Fall through to safe default
  }
  console.warn(
    `DATA_FILE_PATH ("${configured}") does not end with .json; using default ${defaultPath}`,
  );
  return defaultPath;
}

function emptyDb(): DatabaseSchema {
  return {
    version: 1,
    users: [],
    sessions: [],
    contacts: [],
    labels: [],
    interactions: [],
    reminders: [],
    dismissedDuplicateKeys: [],
  };
}

export function toPublicUser(user: StoredUser): PublicUser {
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    role: user.role,
    avatarColor: user.avatarColor,
    createdAt: user.createdAt,
  };
}

class JsonDataStore {
  private readonly filePath: string;
  private data: DatabaseSchema;

  constructor() {
    this.filePath = resolveDbPath();
    this.data = this.load();
  }

  private load(): DatabaseSchema {
    try {
      if (!fs.existsSync(this.filePath)) {
        return emptyDb();
      }
      const raw = fs.readFileSync(this.filePath, 'utf-8');
      const parsed = JSON.parse(raw) as Partial<DatabaseSchema>;
      return {
        version: typeof parsed.version === 'number' ? parsed.version : 1,
        users: Array.isArray(parsed.users) ? parsed.users : [],
        sessions: Array.isArray(parsed.sessions) ? parsed.sessions : [],
        contacts: Array.isArray(parsed.contacts) ? parsed.contacts : [],
        labels: Array.isArray(parsed.labels) ? parsed.labels : [],
        interactions: Array.isArray(parsed.interactions) ? parsed.interactions : [],
        reminders: Array.isArray(parsed.reminders) ? parsed.reminders : [],
        dismissedDuplicateKeys: Array.isArray(parsed.dismissedDuplicateKeys)
          ? parsed.dismissedDuplicateKeys
          : [],
      };
    } catch (err) {
      console.error('Failed to read database file, starting fresh:', err);
      return emptyDb();
    }
  }

  read(): DatabaseSchema {
    return this.data;
  }

  save(): void {
    const dir = path.dirname(this.filePath);
    if (!fs.existsSync(dir)) {
      fs.mkdirSync(dir, {recursive: true});
    }
    // Atomic write-to-temp + rename prevents partial/corrupt files
    const tmpPath = `${this.filePath}.${process.pid}.${Date.now()}.tmp`;
    fs.writeFileSync(tmpPath, JSON.stringify(this.data, null, 2), 'utf-8');
    fs.renameSync(tmpPath, this.filePath);
  }

  pruneExpiredSessions(): void {
    const nowMs = Date.now();
    const before = this.data.sessions.length;
    this.data.sessions = this.data.sessions.filter((s) => new Date(s.expiresAt).getTime() > nowMs);
    if (this.data.sessions.length !== before) {
      this.save();
    }
  }

  getAccessibleLabelIds(userId: string): Set<string> {
    const set = new Set<string>();
    for (const label of this.data.labels) {
      if (label.ownerId === userId || (label.isShared && label.memberIds.includes(userId))) {
        set.add(label.id);
      }
    }
    return set;
  }

  canAccessContact(user: StoredUser, contact: Contact): boolean {
    if (contact.ownerId === user.id) return true;
    const accessibleLabels = this.getAccessibleLabelIds(user.id);
    return contact.labelIds.some((lid) => {
      if (!accessibleLabels.has(lid)) return false;
      const lbl = this.data.labels.find((l) => l.id === lid);
      return Boolean(lbl && lbl.isShared && lbl.memberIds.includes(user.id));
    });
  }

  canEditLabel(user: StoredUser, label: ContactLabel): boolean {
    return label.ownerId === user.id || user.role === 'admin';
  }
}

export const store = new JsonDataStore();
