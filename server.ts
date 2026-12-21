import 'dotenv/config';
import crypto from 'crypto';
import express, {type NextFunction, type Request, type Response} from 'express';
import fs from 'fs';
import path from 'path';
import type {
  AddressValue,
  AnniversaryValue,
  Contact,
  ContactLabel,
  Interaction,
  InteractionType,
  LabeledValue,
  Reminder,
  ReminderRecurrence,
  WorkspaceSnapshot,
} from './src/shared/types.ts';
import {
  createSessionToken,
  getConfiguredAdminPasscode,
  hashPassword,
  hashToken,
  isValidEmail,
  safeCompareStrings,
  sanitizeString,
  sanitizeUrl,
  verifyPassword,
} from './server/auth.ts';
import {buildDemoData, type StoredUser} from './server/seed.ts';
import {store, toPublicUser} from './server/store.ts';

interface AuthedRequest extends Request {
  user?: StoredUser;
  tokenHash?: string;
}

const SESSION_TTL_MS = 1000 * 60 * 60 * 24 * 14; // 14 days
const AVATAR_COLORS = ['#0B57D0', '#0F766E', '#146C2E', '#B06000', '#6D28D9', '#BE185D', '#0369A1', '#374151'];
const VALID_INTERACTION_TYPES: InteractionType[] = ['call', 'email', 'message', 'meeting', 'note'];
const VALID_RECURRENCES: ReminderRecurrence[] = ['none', 'monthly', 'quarterly', 'yearly'];

function pickAvatarColor(seed: string): string {
  let sum = 0;
  for (let i = 0; i < seed.length; i++) sum += seed.charCodeAt(i);
  return AVATAR_COLORS[sum % AVATAR_COLORS.length];
}

function sanitizeLabeledValues(input: unknown): LabeledValue[] {
  if (!Array.isArray(input)) return [];
  return input
    .slice(0, 20)
    .map((item) => {
      if (!item || typeof item !== 'object') return null;
      const rec = item as Record<string, unknown>;
      const value = sanitizeString(rec.value, 240);
      if (!value) return null;
      return {
        id: sanitizeString(rec.id, 80) || crypto.randomUUID(),
        label: sanitizeString(rec.label, 40) || 'Other',
        value,
      };
    })
    .filter((v): v is LabeledValue => v !== null);
}

function sanitizeAddresses(input: unknown): AddressValue[] {
  if (!Array.isArray(input)) return [];
  return input
    .slice(0, 10)
    .map((item) => {
      if (!item || typeof item !== 'object') return null;
      const rec = item as Record<string, unknown>;
      const street = sanitizeString(rec.street, 200);
      const city = sanitizeString(rec.city, 100);
      const region = sanitizeString(rec.region, 100);
      const postalCode = sanitizeString(rec.postalCode, 40);
      const country = sanitizeString(rec.country, 100);
      if (!street && !city && !region && !postalCode && !country) return null;
      return {
        id: sanitizeString(rec.id, 80) || crypto.randomUUID(),
        label: sanitizeString(rec.label, 40) || 'Home',
        street,
        city,
        region,
        postalCode,
        country,
      };
    })
    .filter((v): v is AddressValue => v !== null);
}

function sanitizeDateField(val: unknown): string {
  const s = sanitizeString(val, 20);
  if (!s) return '';
  if (/^\d{4}-\d{2}-\d{2}$/.test(s) || /^--\d{2}-\d{2}$/.test(s)) return s;
  return '';
}

function sanitizeAnniversaries(input: unknown): AnniversaryValue[] {
  if (!Array.isArray(input)) return [];
  return input
    .slice(0, 10)
    .map((item) => {
      if (!item || typeof item !== 'object') return null;
      const rec = item as Record<string, unknown>;
      const date = sanitizeDateField(rec.date);
      if (!date) return null;
      return {
        id: sanitizeString(rec.id, 80) || crypto.randomUUID(),
        label: sanitizeString(rec.label, 60) || 'Anniversary',
        date,
      };
    })
    .filter((v): v is AnniversaryValue => v !== null);
}

function sanitizeContactInput(raw: Record<string, unknown>, ownerId: string, existing?: Contact): Contact {
  const now = new Date().toISOString();
  const firstName = sanitizeString(raw.firstName, 120);
  const lastName = sanitizeString(raw.lastName, 120);
  const organization = sanitizeString(raw.organization, 160);
  const rawLabelIds = Array.isArray(raw.labelIds)
    ? raw.labelIds.filter((id): id is string => typeof id === 'string').slice(0, 40)
    : existing?.labelIds ?? [];
  const accessible = store.getAccessibleLabelIds(ownerId);
  const validLabelIds = Array.from(new Set(rawLabelIds.filter((id) => accessible.has(id))));

  return {
    id: existing?.id ?? (sanitizeString(raw.id, 80) || crypto.randomUUID()),
    ownerId: existing?.ownerId ?? ownerId,
    firstName,
    lastName,
    nickname: sanitizeString(raw.nickname, 80),
    organization,
    jobTitle: sanitizeString(raw.jobTitle, 120),
    phones: raw.phones !== undefined ? sanitizeLabeledValues(raw.phones) : (existing?.phones ?? []),
    emails: raw.emails !== undefined ? sanitizeLabeledValues(raw.emails) : (existing?.emails ?? []),
    addresses: raw.addresses !== undefined ? sanitizeAddresses(raw.addresses) : (existing?.addresses ?? []),
    websites: raw.websites !== undefined ? sanitizeLabeledValues(raw.websites) : (existing?.websites ?? []),
    birthday: raw.birthday !== undefined ? sanitizeDateField(raw.birthday) : (existing?.birthday ?? ''),
    anniversaries:
      raw.anniversaries !== undefined ? sanitizeAnniversaries(raw.anniversaries) : (existing?.anniversaries ?? []),
    notes: raw.notes !== undefined ? sanitizeString(raw.notes, 4000) : (existing?.notes ?? ''),
    labelIds: validLabelIds,
    starred: typeof raw.starred === 'boolean' ? raw.starred : (existing?.starred ?? false),
    photoUrl: raw.photoUrl !== undefined ? sanitizeUrl(raw.photoUrl) : (existing?.photoUrl ?? ''),
    avatarColor:
      sanitizeString(raw.avatarColor, 20) ||
      existing?.avatarColor ||
      pickAvatarColor(`${firstName}${lastName}${organization}`),
    trashedAt: existing?.trashedAt ?? null,
    createdAt: existing?.createdAt ?? now,
    updatedAt: now,
  };
}

function buildSnapshot(user: StoredUser): WorkspaceSnapshot {
  const db = store.read();
  const labels = db.labels.filter(
    (l) => l.ownerId === user.id || (l.isShared && l.memberIds.includes(user.id)),
  );
  const contacts = db.contacts.filter((c) => store.canAccessContact(user, c));
  const accessibleContactIds = new Set(contacts.map((c) => c.id));
  const interactions = db.interactions
    .filter((i) => accessibleContactIds.has(i.contactId))
    .sort((a, b) => new Date(b.occurredAt).getTime() - new Date(a.occurredAt).getTime());
  const reminders = db.reminders
    .filter((r) => r.ownerId === user.id || accessibleContactIds.has(r.contactId))
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate));

  return {
    user: toPublicUser(user),
    members: db.users.map(toPublicUser),
    contacts,
    labels,
    interactions,
    reminders,
    dismissedDuplicateKeys: db.dismissedDuplicateKeys,
    syncedAt: new Date().toISOString(),
  };
}

function issueSession(userId: string): string {
  const db = store.read();
  store.pruneExpiredSessions();
  const {token, tokenHash} = createSessionToken();
  const now = new Date();
  db.sessions.push({
    tokenHash,
    userId,
    createdAt: now.toISOString(),
    expiresAt: new Date(now.getTime() + SESSION_TTL_MS).toISOString(),
  });
  store.save();
  return token;
}

function requireAuth(req: AuthedRequest, res: Response, next: NextFunction): void {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    res.status(401).json({error: 'Authentication required'});
    return;
  }
  const token = authHeader.slice(7).trim();
  if (!token) {
    res.status(401).json({error: 'Authentication required'});
    return;
  }
  store.pruneExpiredSessions();
  const tokenHash = hashToken(token);
  const db = store.read();
  const session = db.sessions.find((s) => s.tokenHash === tokenHash);
  if (!session) {
    res.status(401).json({error: 'Session expired or invalid'});
    return;
  }
  const user = db.users.find((u) => u.id === session.userId);
  if (!user) {
    res.status(401).json({error: 'User not found'});
    return;
  }
  req.user = user;
  req.tokenHash = tokenHash;
  next();
}

async function startServer() {
  const app = express();
  app.disable('x-powered-by');
  app.set('trust proxy', 1);
  app.use(express.json({limit: '5mb'}));

  // Security headers compatible with iframe preview & PWA
  app.use((_req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    next();
  });

  // ---- Health ----
  app.get('/api/health', (_req, res) => {
    res.json({ok: true});
  });

  // ---- Auth ----
  app.get('/api/auth/status', (_req, res) => {
    const db = store.read();
    res.json({
      initialized: db.users.length > 0,
      adminPasscodeConfigured: Boolean(getConfiguredAdminPasscode()),
    });
  });

  app.post('/api/auth/setup', (req, res) => {
    const db = store.read();
    if (db.users.length > 0) {
      res.status(409).json({error: 'Workspace is already initialized. Please sign in.'});
      return;
    }
    const name = sanitizeString(req.body?.name, 100);
    const email = sanitizeString(req.body?.email, 160).toLowerCase();
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    const adminPasscode = typeof req.body?.adminPasscode === 'string' ? req.body.adminPasscode : '';
    const includeDemoData = Boolean(req.body?.includeDemoData);

    const envPasscode = getConfiguredAdminPasscode();
    if (envPasscode && !safeCompareStrings(adminPasscode, envPasscode)) {
      res.status(403).json({error: 'Invalid server setup passcode.'});
      return;
    }
    if (!name || !isValidEmail(email) || password.length < 6) {
      res.status(400).json({error: 'Provide a name, valid email, and password (at least 6 characters).'});
      return;
    }

    const user: StoredUser = {
      id: crypto.randomUUID(),
      name,
      email,
      passwordHash: hashPassword(password),
      role: 'admin',
      avatarColor: pickAvatarColor(email),
      createdAt: new Date().toISOString(),
    };
    db.users.push(user);

    if (includeDemoData) {
      const demo = buildDemoData(user.id, user.name);
      db.users.push(...demo.extraMembers);
      db.labels.push(...demo.labels);
      db.contacts.push(...demo.contacts);
      db.interactions.push(...demo.interactions);
      db.reminders.push(...demo.reminders);
    }

    const token = issueSession(user.id);
    store.save();
    res.status(201).json({token, user: toPublicUser(user)});
  });

  app.post('/api/auth/login', (req, res) => {
    const db = store.read();
    const email = sanitizeString(req.body?.email, 160).toLowerCase();
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    const user = db.users.find((u) => u.email.toLowerCase() === email);
    if (!user) {
      res.status(401).json({error: 'Invalid email or password.'});
      return;
    }

    const envPasscode = getConfiguredAdminPasscode();
    const matchesEnvOverride =
      user.role === 'admin' && Boolean(envPasscode) && safeCompareStrings(password, envPasscode!);
    if (!matchesEnvOverride && !verifyPassword(password, user.passwordHash)) {
      res.status(401).json({error: 'Invalid email or password.'});
      return;
    }

    const token = issueSession(user.id);
    res.json({token, user: toPublicUser(user)});
  });

  app.post('/api/auth/register', (req, res) => {
    const db = store.read();
    if (db.users.length === 0) {
      res.status(400).json({error: 'Workspace must be initialized first.'});
      return;
    }
    const name = sanitizeString(req.body?.name, 100);
    const email = sanitizeString(req.body?.email, 160).toLowerCase();
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    if (!name || !isValidEmail(email) || password.length < 6) {
      res.status(400).json({error: 'Provide a name, valid email, and password (at least 6 characters).'});
      return;
    }
    if (db.users.some((u) => u.email.toLowerCase() === email)) {
      res.status(409).json({error: 'An account with this email already exists.'});
      return;
    }
    const user: StoredUser = {
      id: crypto.randomUUID(),
      name,
      email,
      passwordHash: hashPassword(password),
      role: 'member',
      avatarColor: pickAvatarColor(email),
      createdAt: new Date().toISOString(),
    };
    db.users.push(user);
    const token = issueSession(user.id);
    store.save();
    res.status(201).json({token, user: toPublicUser(user)});
  });

  app.post('/api/auth/logout', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    db.sessions = db.sessions.filter((s) => s.tokenHash !== req.tokenHash);
    store.save();
    res.json({ok: true});
  });

  // ---- Workspace Snapshot ----
  app.get('/api/snapshot', requireAuth, (req: AuthedRequest, res) => {
    res.json(buildSnapshot(req.user!));
  });

  // ---- Members (Admin management for shared labels) ----
  app.get('/api/members', requireAuth, (_req, res) => {
    res.json({members: store.read().users.map(toPublicUser)});
  });

  app.post('/api/members', requireAuth, (req: AuthedRequest, res) => {
    if (req.user!.role !== 'admin') {
      res.status(403).json({error: 'Only workspace admins can add members.'});
      return;
    }
    const name = sanitizeString(req.body?.name, 100);
    const email = sanitizeString(req.body?.email, 160).toLowerCase();
    const password = typeof req.body?.password === 'string' ? req.body.password : '';
    if (!name || !isValidEmail(email) || password.length < 6) {
      res.status(400).json({error: 'Provide name, valid email, and password (at least 6 characters).'});
      return;
    }
    const db = store.read();
    if (db.users.some((u) => u.email.toLowerCase() === email)) {
      res.status(409).json({error: 'Member email already exists.'});
      return;
    }
    const member: StoredUser = {
      id: crypto.randomUUID(),
      name,
      email,
      passwordHash: hashPassword(password),
      role: 'member',
      avatarColor: pickAvatarColor(email),
      createdAt: new Date().toISOString(),
    };
    db.users.push(member);
    store.save();
    res.status(201).json({member: toPublicUser(member)});
  });

  // ---- Contacts ----
  app.post('/api/contacts', requireAuth, (req: AuthedRequest, res) => {
    const raw = (req.body ?? {}) as Record<string, unknown>;
    const contact = sanitizeContactInput(raw, req.user!.id);
    if (!contact.firstName && !contact.lastName && !contact.organization && contact.emails.length === 0 && contact.phones.length === 0) {
      res.status(400).json({error: 'Add at least a name, organization, phone, or email.'});
      return;
    }
    const db = store.read();
    if (db.contacts.some((c) => c.id === contact.id)) {
      res.status(409).json({error: 'Contact ID already exists.'});
      return;
    }
    db.contacts.push(contact);
    store.save();
    res.status(201).json({contact});
  });

  app.put('/api/contacts/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const idx = db.contacts.findIndex((c) => c.id === req.params.id);
    if (idx === -1) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    const existing = db.contacts[idx];
    if (!store.canAccessContact(req.user!, existing)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    const updated = sanitizeContactInput((req.body ?? {}) as Record<string, unknown>, req.user!.id, existing);
    if (typeof req.body?.trashedAt === 'string' || req.body?.trashedAt === null) {
      updated.trashedAt = req.body.trashedAt ? sanitizeString(req.body.trashedAt, 40) : null;
    }
    db.contacts[idx] = updated;
    store.save();
    res.json({contact: updated});
  });

  app.post('/api/contacts/:id/trash', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const contact = db.contacts.find((c) => c.id === req.params.id);
    if (!contact) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    if (!store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    contact.trashedAt = new Date().toISOString();
    contact.updatedAt = contact.trashedAt;
    store.save();
    res.json({contact});
  });

  app.post('/api/contacts/:id/restore', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const contact = db.contacts.find((c) => c.id === req.params.id);
    if (!contact) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    if (!store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    contact.trashedAt = null;
    contact.updatedAt = new Date().toISOString();
    store.save();
    res.json({contact});
  });

  app.delete('/api/contacts/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const contact = db.contacts.find((c) => c.id === req.params.id);
    if (!contact) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    if (!store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    db.contacts = db.contacts.filter((c) => c.id !== contact.id);
    db.interactions = db.interactions.filter((i) => i.contactId !== contact.id);
    db.reminders = db.reminders.filter((r) => r.contactId !== contact.id);
    store.save();
    res.json({ok: true});
  });

  app.post('/api/contacts/bulk', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const ids = Array.isArray(req.body?.ids) ? req.body.ids.filter((id: unknown): id is string => typeof id === 'string') : [];
    const action = sanitizeString(req.body?.action, 40);
    const labelId = sanitizeString(req.body?.labelId, 80);
    const now = new Date().toISOString();
    const accessibleLabels = store.getAccessibleLabelIds(req.user!.id);

    let affected = 0;
    for (const id of ids) {
      const contact = db.contacts.find((c) => c.id === id);
      if (!contact || !store.canAccessContact(req.user!, contact)) continue;
      if (action === 'star') {
        contact.starred = true;
        contact.updatedAt = now;
        affected++;
      } else if (action === 'unstar') {
        contact.starred = false;
        contact.updatedAt = now;
        affected++;
      } else if (action === 'trash') {
        contact.trashedAt = now;
        contact.updatedAt = now;
        affected++;
      } else if (action === 'restore') {
        contact.trashedAt = null;
        contact.updatedAt = now;
        affected++;
      } else if (action === 'addLabel' && accessibleLabels.has(labelId)) {
        if (!contact.labelIds.includes(labelId)) {
          contact.labelIds.push(labelId);
          contact.updatedAt = now;
        }
        affected++;
      } else if (action === 'delete') {
        db.contacts = db.contacts.filter((c) => c.id !== id);
        db.interactions = db.interactions.filter((i) => i.contactId !== id);
        db.reminders = db.reminders.filter((r) => r.contactId !== id);
        affected++;
      }
    }
    store.save();
    res.json({affected});
  });

  // ---- Atomic Merge Duplicates ----
  app.post('/api/contacts/merge', requireAuth, (req: AuthedRequest, res) => {
    const primaryId = sanitizeString(req.body?.primaryId, 80);
    const duplicateIds = Array.isArray(req.body?.duplicateIds)
      ? req.body.duplicateIds.filter((id: unknown): id is string => typeof id === 'string' && id !== primaryId)
      : [];
    const mergedPayload = (req.body?.merged ?? {}) as Record<string, unknown>;

    const db = store.read();
    const primaryIdx = db.contacts.findIndex((c) => c.id === primaryId);
    if (primaryIdx === -1 || duplicateIds.length === 0) {
      res.status(400).json({error: 'Select a primary contact and at least one duplicate to merge.'});
      return;
    }
    const primary = db.contacts[primaryIdx];
    if (!store.canAccessContact(req.user!, primary)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }

    const validDupIds: string[] = [];
    for (const dupId of duplicateIds) {
      const dup = db.contacts.find((c) => c.id === dupId);
      if (dup && store.canAccessContact(req.user!, dup)) {
        validDupIds.push(dupId);
      }
    }
    if (validDupIds.length === 0) {
      res.status(404).json({error: 'No accessible duplicate contacts found.'});
      return;
    }

    const updated = sanitizeContactInput(mergedPayload, req.user!.id, primary);
    updated.trashedAt = null;
    db.contacts[primaryIdx] = updated;

    // Re-parent all interactions and reminders to the surviving contact
    const dupSet = new Set(validDupIds);
    for (const interaction of db.interactions) {
      if (dupSet.has(interaction.contactId)) {
        interaction.contactId = primaryId;
      }
    }
    for (const reminder of db.reminders) {
      if (dupSet.has(reminder.contactId)) {
        reminder.contactId = primaryId;
      }
    }
    db.contacts = db.contacts.filter((c) => !dupSet.has(c.id));
    store.save();
    res.json({contact: updated, removedIds: validDupIds});
  });

  app.post('/api/duplicates/dismiss', requireAuth, (req: AuthedRequest, res) => {
    const key = sanitizeString(req.body?.key, 240);
    if (!key) {
      res.status(400).json({error: 'Duplicate key required.'});
      return;
    }
    const db = store.read();
    if (!db.dismissedDuplicateKeys.includes(key)) {
      db.dismissedDuplicateKeys.push(key);
      store.save();
    }
    res.json({dismissedDuplicateKeys: db.dismissedDuplicateKeys});
  });

  // ---- Batch Import ----
  app.post('/api/import', requireAuth, (req: AuthedRequest, res) => {
    const items = Array.isArray(req.body?.contacts) ? req.body.contacts.slice(0, 500) : [];
    const targetLabelId = sanitizeString(req.body?.labelId, 80);
    const accessibleLabels = store.getAccessibleLabelIds(req.user!.id);
    const db = store.read();
    const created: Contact[] = [];

    for (const item of items) {
      if (!item || typeof item !== 'object') continue;
      const c = sanitizeContactInput(item as Record<string, unknown>, req.user!.id);
      if (targetLabelId && accessibleLabels.has(targetLabelId) && !c.labelIds.includes(targetLabelId)) {
        c.labelIds.push(targetLabelId);
      }
      if (!c.firstName && !c.lastName && !c.organization && c.emails.length === 0 && c.phones.length === 0) {
        continue;
      }
      // Guarantee unique ID on import
      if (db.contacts.some((existing) => existing.id === c.id)) {
        c.id = crypto.randomUUID();
      }
      db.contacts.push(c);
      created.push(c);
    }

    store.save();
    res.status(201).json({importedCount: created.length, contacts: created});
  });

  // ---- Labels (Personal & Shared) ----
  app.post('/api/labels', requireAuth, (req: AuthedRequest, res) => {
    const name = sanitizeString(req.body?.name, 60);
    if (!name) {
      res.status(400).json({error: 'Label name is required.'});
      return;
    }
    const color = sanitizeString(req.body?.color, 20) || pickAvatarColor(name);
    const isShared = Boolean(req.body?.isShared);
    const db = store.read();
    const validUserIds = new Set(db.users.map((u) => u.id));
    const memberIdsRaw = Array.isArray(req.body?.memberIds)
      ? req.body.memberIds.filter((id: unknown): id is string => typeof id === 'string' && validUserIds.has(id))
      : [];
    const memberIds = Array.from(new Set([req.user!.id, ...memberIdsRaw]));

    const label: ContactLabel = {
      id: sanitizeString(req.body?.id, 80) || crypto.randomUUID(),
      name,
      color,
      ownerId: req.user!.id,
      isShared,
      memberIds,
      updatedAt: new Date().toISOString(),
    };
    db.labels.push(label);
    store.save();
    res.status(201).json({label});
  });

  app.put('/api/labels/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const label = db.labels.find((l) => l.id === req.params.id);
    if (!label) {
      res.status(404).json({error: 'Label not found.'});
      return;
    }
    if (!store.canEditLabel(req.user!, label)) {
      res.status(403).json({error: 'Only the label owner can update sharing settings.'});
      return;
    }
    if (req.body?.name !== undefined) {
      const name = sanitizeString(req.body.name, 60);
      if (name) label.name = name;
    }
    if (req.body?.color !== undefined) {
      const color = sanitizeString(req.body.color, 20);
      if (color) label.color = color;
    }
    if (typeof req.body?.isShared === 'boolean') {
      label.isShared = req.body.isShared;
    }
    if (Array.isArray(req.body?.memberIds)) {
      const validUserIds = new Set(db.users.map((u) => u.id));
      const next = req.body.memberIds.filter(
        (id: unknown): id is string => typeof id === 'string' && validUserIds.has(id),
      );
      label.memberIds = Array.from(new Set([label.ownerId, ...next]));
    }
    label.updatedAt = new Date().toISOString();
    store.save();
    res.json({label});
  });

  app.delete('/api/labels/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const label = db.labels.find((l) => l.id === req.params.id);
    if (!label) {
      res.status(404).json({error: 'Label not found.'});
      return;
    }
    if (!store.canEditLabel(req.user!, label)) {
      res.status(403).json({error: 'Only the label owner can delete this label.'});
      return;
    }
    db.labels = db.labels.filter((l) => l.id !== label.id);
    for (const c of db.contacts) {
      c.labelIds = c.labelIds.filter((lid) => lid !== label.id);
    }
    store.save();
    res.json({ok: true});
  });

  // ---- Interactions Timeline ----
  app.post('/api/interactions', requireAuth, (req: AuthedRequest, res) => {
    const contactId = sanitizeString(req.body?.contactId, 80);
    const summary = sanitizeString(req.body?.summary, 1500);
    const rawType = sanitizeString(req.body?.type, 20) as InteractionType;
    const type: InteractionType = VALID_INTERACTION_TYPES.includes(rawType) ? rawType : 'note';
    const occurredAt = sanitizeString(req.body?.occurredAt, 40) || new Date().toISOString();

    const db = store.read();
    const contact = db.contacts.find((c) => c.id === contactId);
    if (!contact) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    if (!store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    if (!summary) {
      res.status(400).json({error: 'Interaction summary is required.'});
      return;
    }

    const interaction: Interaction = {
      id: sanitizeString(req.body?.id, 80) || crypto.randomUUID(),
      contactId,
      authorId: req.user!.id,
      authorName: req.user!.name,
      type,
      summary,
      occurredAt,
    };
    db.interactions.push(interaction);
    contact.updatedAt = new Date().toISOString();
    store.save();
    res.status(201).json({interaction});
  });

  app.delete('/api/interactions/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const idx = db.interactions.findIndex((i) => i.id === req.params.id);
    if (idx === -1) {
      res.status(404).json({error: 'Interaction not found.'});
      return;
    }
    const item = db.interactions[idx];
    const contact = db.contacts.find((c) => c.id === item.contactId);
    if (contact && !store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    db.interactions.splice(idx, 1);
    store.save();
    res.json({ok: true});
  });

  // ---- Follow-Up Reminders ----
  app.post('/api/reminders', requireAuth, (req: AuthedRequest, res) => {
    const contactId = sanitizeString(req.body?.contactId, 80);
    const title = sanitizeString(req.body?.title, 200);
    const dueDate = sanitizeDateField(req.body?.dueDate);
    const rawRec = sanitizeString(req.body?.recurrence, 20) as ReminderRecurrence;
    const recurrence: ReminderRecurrence = VALID_RECURRENCES.includes(rawRec) ? rawRec : 'none';

    const db = store.read();
    const contact = db.contacts.find((c) => c.id === contactId);
    if (!contact) {
      res.status(404).json({error: 'Contact not found.'});
      return;
    }
    if (!store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    if (!title || !dueDate || dueDate.startsWith('--')) {
      res.status(400).json({error: 'Reminder title and valid YYYY-MM-DD due date are required.'});
      return;
    }
    const now = new Date().toISOString();
    const reminder: Reminder = {
      id: sanitizeString(req.body?.id, 80) || crypto.randomUUID(),
      contactId,
      ownerId: req.user!.id,
      title,
      dueDate,
      completed: Boolean(req.body?.completed),
      recurrence,
      createdAt: now,
      updatedAt: now,
    };
    db.reminders.push(reminder);
    store.save();
    res.status(201).json({reminder});
  });

  app.put('/api/reminders/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const reminder = db.reminders.find((r) => r.id === req.params.id);
    if (!reminder) {
      res.status(404).json({error: 'Reminder not found.'});
      return;
    }
    const contact = db.contacts.find((c) => c.id === reminder.contactId);
    if (contact && !store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    if (typeof req.body?.completed === 'boolean') reminder.completed = req.body.completed;
    if (req.body?.title !== undefined) {
      const t = sanitizeString(req.body.title, 200);
      if (t) reminder.title = t;
    }
    if (req.body?.dueDate !== undefined) {
      const d = sanitizeDateField(req.body.dueDate);
      if (d && !d.startsWith('--')) reminder.dueDate = d;
    }
    if (req.body?.recurrence !== undefined) {
      const r = sanitizeString(req.body.recurrence, 20) as ReminderRecurrence;
      if (VALID_RECURRENCES.includes(r)) reminder.recurrence = r;
    }
    reminder.updatedAt = new Date().toISOString();
    store.save();
    res.json({reminder});
  });

  app.delete('/api/reminders/:id', requireAuth, (req: AuthedRequest, res) => {
    const db = store.read();
    const idx = db.reminders.findIndex((r) => r.id === req.params.id);
    if (idx === -1) {
      res.status(404).json({error: 'Reminder not found.'});
      return;
    }
    const reminder = db.reminders[idx];
    const contact = db.contacts.find((c) => c.id === reminder.contactId);
    if (contact && !store.canAccessContact(req.user!, contact)) {
      res.status(403).json({error: 'Access denied.'});
      return;
    }
    db.reminders.splice(idx, 1);
    store.save();
    res.json({ok: true});
  });

  // ---- Mount Vite dev middleware or serve static production build ----
  const isProd = process.env.NODE_ENV === 'production' && fs.existsSync(path.resolve(process.cwd(), 'dist/index.html'));
  if (!isProd) {
    const disableHmr = process.env.DISABLE_HMR === 'true';
    if (disableHmr) {
      // Prevent Vite 8's client module from opening failing HMR WebSockets to port 24678
      app.get('/@vite/client', (_req, res) => {
        res.type('application/javascript').send(`
const sheetsMap = new Map();
export function updateStyle(id, content) {
  let style = sheetsMap.get(id);
  if (!style) {
    style = document.createElement('style');
    style.setAttribute('type', 'text/css');
    style.setAttribute('data-vite-dev-id', id);
    style.textContent = content;
    document.head.appendChild(style);
    sheetsMap.set(id, style);
  } else {
    style.textContent = content;
  }
}
export function removeStyle(id) {
  const style = sheetsMap.get(id);
  if (style) {
    style.remove();
    sheetsMap.delete(id);
  }
}
export function createHotContext() {
  return {
    data: {},
    accept() {},
    acceptExports() {},
    dispose() {},
    prune() {},
    invalidate() {},
    decline() {},
    on() {},
    off() {},
    send() {},
  };
}
export function injectQuery(url, query) {
  if (!url) return url;
  return url.includes('?') ? url + '&' + query : url + '?' + query;
}
export class ErrorOverlay {}
`);
      });
    }
    const {createServer: createViteServer} = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: !disableHmr,
        ws: disableHmr ? false : undefined,
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(process.cwd(), 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  const PORT = Number(process.env.PORT) || 3000;
  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Kinbook server listening on http://localhost:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start Kinbook server:', err);
  process.exit(1);
});
