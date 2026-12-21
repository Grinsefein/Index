export type UserRole = 'admin' | 'member';

export interface PublicUser {
  id: string;
  name: string;
  email: string;
  role: UserRole;
  avatarColor: string;
  createdAt: string;
}

export interface LabeledValue {
  id: string;
  label: string;
  value: string;
}

export interface AddressValue {
  id: string;
  label: string;
  street: string;
  city: string;
  region: string;
  postalCode: string;
  country: string;
}

export interface AnniversaryValue {
  id: string;
  label: string;
  date: string; // YYYY-MM-DD or --MM-DD
}

export interface Contact {
  id: string;
  ownerId: string;
  firstName: string;
  lastName: string;
  nickname: string;
  organization: string;
  jobTitle: string;
  phones: LabeledValue[];
  emails: LabeledValue[];
  addresses: AddressValue[];
  websites: LabeledValue[];
  birthday: string; // YYYY-MM-DD or --MM-DD or ''
  anniversaries: AnniversaryValue[];
  notes: string;
  labelIds: string[];
  starred: boolean;
  photoUrl: string;
  avatarColor: string;
  trashedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ContactLabel {
  id: string;
  name: string;
  color: string;
  ownerId: string;
  isShared: boolean;
  memberIds: string[];
  updatedAt: string;
}

export type InteractionType = 'call' | 'email' | 'message' | 'meeting' | 'note';

export interface Interaction {
  id: string;
  contactId: string;
  authorId: string;
  authorName: string;
  type: InteractionType;
  summary: string;
  occurredAt: string;
}

export type ReminderRecurrence = 'none' | 'monthly' | 'quarterly' | 'yearly';

export interface Reminder {
  id: string;
  contactId: string;
  ownerId: string;
  title: string;
  dueDate: string; // YYYY-MM-DD
  completed: boolean;
  recurrence: ReminderRecurrence;
  createdAt: string;
  updatedAt: string;
}

export interface WorkspaceSnapshot {
  user: PublicUser;
  members: PublicUser[];
  contacts: Contact[];
  labels: ContactLabel[];
  interactions: Interaction[];
  reminders: Reminder[];
  dismissedDuplicateKeys: string[];
  syncedAt: string;
}

export interface AuthStatusResponse {
  initialized: boolean;
  adminPasscodeConfigured: boolean;
}

export interface AuthSessionResponse {
  token: string;
  user: PublicUser;
}

export type NavView =
  | 'contacts'
  | 'favorites'
  | 'calendar'
  | 'reminders'
  | 'merge'
  | 'labels'
  | 'organize'
  | 'trash'
  | 'settings';
