import {
  Bell,
  BookUser,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Download,
  LayoutGrid,
  LogOut,
  Menu,
  Moon,
  Plus,
  Search,
  Settings,
  Star,
  Sun,
  Trash2,
  Users,
  Wand2,
  WifiOff,
  X,
} from 'lucide-react';
import {useCallback, useEffect, useMemo, useState} from 'react';
import {AuthScreen} from './components/AuthScreen.tsx';
import {Avatar} from './components/Avatar.tsx';
import {BirthdaySidebarCard} from './components/BirthdaySidebarCard.tsx';
import {CalendarView} from './components/CalendarView.tsx';
import {ContactDetail} from './components/ContactDetail.tsx';
import {ContactDirectory} from './components/ContactDirectory.tsx';
import {ContactEditor} from './components/ContactEditor.tsx';
import {ImportExportModal} from './components/ImportExportModal.tsx';
import {LabelsView} from './components/LabelsView.tsx';
import {MergeFixView} from './components/MergeFixView.tsx';
import {OrganizeView} from './components/OrganizeView.tsx';
import {PWAInstallButton} from './components/PWAInstallButton.tsx';
import {RemindersView} from './components/RemindersView.tsx';
import {SettingsView} from './components/SettingsView.tsx';
import {TrashView} from './components/TrashView.tsx';
import {useOnlineStatus} from './hooks/useOnlineStatus.ts';
import {
  api,
  ApiError,
  cacheSnapshot,
  enqueueMutation,
  flushPendingQueue,
  getPendingQueueCount,
  readCachedSnapshot,
  setAuthToken,
} from './lib/api.ts';
import {findDuplicateGroups} from './lib/duplicates.ts';
import {daysUntilNextOccurrence, formatShortDate, getDisplayName, todayYMD} from './lib/format.ts';
import type {
  AuthStatusResponse,
  Contact,
  ContactLabel,
  Interaction,
  InteractionType,
  NavView,
  PublicUser,
  Reminder,
  ReminderRecurrence,
  WorkspaceSnapshot,
} from './shared/types.ts';

const THEME_STORAGE_KEY = 'kinbook_theme_v1';

interface ToastState {
  message: string;
  undo?: () => void;
}

function GoogleContactsLogo({className = 'h-8 w-8'}: {className?: string}) {
  return (
    <svg viewBox="0 0 40 40" className={className} aria-hidden="true">
      <circle cx="20" cy="20" r="18" fill="#1A73E8" />
      <circle cx="20" cy="15.5" r="5.5" fill="#FFFFFF" />
      <path
        d="M10.8 29.2c1.6-4.2 5-6.7 9.2-6.7s7.6 2.5 9.2 6.7a15 15 0 0 1-18.4 0Z"
        fill="#FFFFFF"
      />
      <rect x="4" y="13" width="4.5" height="4" rx="1.2" fill="#0B57D0" />
      <rect x="4" y="23" width="4.5" height="4" rx="1.2" fill="#0B57D0" />
    </svg>
  );
}

function FilledLabelIcon({color = 'currentColor', className = 'h-[18px] w-[18px]'}: {color?: string; className?: string}) {
  return (
    <svg viewBox="0 0 24 24" className={className} fill={color} aria-hidden="true">
      <path d="M17.63 5.84C17.27 5.33 16.67 5 16 5L5 5.01C3.9 5.01 3 5.9 3 7v10c0 1.1.9 1.99 2 1.99L16 19c.67 0 1.27-.33 1.63-.84L22 12l-4.37-6.16Z" />
    </svg>
  );
}

export default function App() {
  const isOnline = useOnlineStatus();

  const [authStatus, setAuthStatus] = useState<AuthStatusResponse | null>(null);
  const [user, setUser] = useState<PublicUser | null>(null);
  const [members, setMembers] = useState<PublicUser[]>([]);
  const [contacts, setContacts] = useState<Contact[]>([]);
  const [labels, setLabels] = useState<ContactLabel[]>([]);
  const [interactions, setInteractions] = useState<Interaction[]>([]);
  const [reminders, setReminders] = useState<Reminder[]>([]);
  const [dismissedKeys, setDismissedKeys] = useState<string[]>([]);
  const [syncedAt, setSyncedAt] = useState<string | null>(null);
  const [pendingCount, setPendingCount] = useState(0);
  const [bootError, setBootError] = useState<string | null>(null);

  const [view, setView] = useState<NavView>('contacts');
  const [activeLabelId, setActiveLabelId] = useState<string | null>(null);
  const [selectedContactId, setSelectedContactId] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [mobileDrawerOpen, setMobileDrawerOpen] = useState(false);
  const [companionOpen, setCompanionOpen] = useState(true);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);

  const [editingContact, setEditingContact] = useState<Contact | null | 'new'>(null);
  const [importExportTab, setImportExportTab] = useState<'import' | 'export' | null>(null);
  const [toast, setToast] = useState<ToastState | null>(null);

  const [darkMode, setDarkMode] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(THEME_STORAGE_KEY);
      if (saved === 'dark') return true;
      if (saved === 'light') return false;
      return window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false;
    } catch {
      return false;
    }
  });

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
    const color = darkMode ? '#131314' : '#F8FAFD';
    let meta = document.querySelector<HTMLMetaElement>('meta[name="theme-color"]:not([media])');
    if (!meta) {
      meta = document.createElement('meta');
      meta.name = 'theme-color';
      document.head.appendChild(meta);
    }
    meta.content = color;
    try {
      localStorage.setItem(THEME_STORAGE_KEY, darkMode ? 'dark' : 'light');
    } catch {
      // ignore
    }
  }, [darkMode]);

  const showToast = useCallback((message: string, undo?: () => void) => {
    setToast({message, undo});
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), toast.undo ? 5500 : 3200);
    return () => clearTimeout(t);
  }, [toast]);

  const applySnapshot = useCallback((snap: WorkspaceSnapshot) => {
    setUser(snap.user);
    setMembers(snap.members);
    setContacts(snap.contacts);
    setLabels(snap.labels);
    setInteractions(snap.interactions);
    setReminders(snap.reminders);
    setDismissedKeys(snap.dismissedDuplicateKeys);
    setSyncedAt(snap.syncedAt);
    cacheSnapshot(snap);
    setPendingCount(getPendingQueueCount());
  }, []);

  const loadSnapshot = useCallback(async () => {
    try {
      await flushPendingQueue();
      const snap = await api.snapshot();
      applySnapshot(snap);
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setAuthToken(null);
        setUser(null);
        return;
      }
      const cached = readCachedSnapshot();
      if (cached) {
        applySnapshot(cached);
        showToast('Showing cached offline contacts.');
      }
    }
  }, [applySnapshot, showToast]);

  // Initial boot: check auth status & apply PWA shortcut query params
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get('view') === 'calendar') setView('calendar');
    if (params.get('view') === 'organize') setView('organize');
    if (params.get('action') === 'new-contact') setEditingContact('new');

    api
      .authStatus()
      .then((status) => {
        setAuthStatus(status);
        setBootError(null);
      })
      .catch(() => {
        const cached = readCachedSnapshot();
        if (cached) {
          applySnapshot(cached);
          setAuthStatus({initialized: true, adminPasscodeConfigured: false});
        } else {
          setBootError('Unable to reach the Kinbook self-hosted server.');
        }
      });
  }, [applySnapshot]);

  // Replay pending offline mutations when back online
  useEffect(() => {
    if (isOnline && user) {
      void loadSnapshot();
    }
  }, [isOnline, user, loadSnapshot]);

  const persistSnapshotNow = useCallback(
    (patch: {
      contacts?: Contact[];
      labels?: ContactLabel[];
      interactions?: Interaction[];
      reminders?: Reminder[];
      dismissedKeys?: string[];
    }) => {
      if (!user) return;
      cacheSnapshot({
        user,
        members,
        contacts: patch.contacts ?? contacts,
        labels: patch.labels ?? labels,
        interactions: patch.interactions ?? interactions,
        reminders: patch.reminders ?? reminders,
        dismissedDuplicateKeys: patch.dismissedKeys ?? dismissedKeys,
        syncedAt: syncedAt ?? new Date().toISOString(),
      });
    },
    [contacts, dismissedKeys, interactions, labels, members, reminders, syncedAt, user],
  );

  // Filtered views
  const activeContacts = useMemo(() => contacts.filter((c) => !c.trashedAt), [contacts]);
  const trashedContacts = useMemo(() => contacts.filter((c) => Boolean(c.trashedAt)), [contacts]);
  const duplicateCount = useMemo(
    () => findDuplicateGroups(contacts, dismissedKeys).length,
    [contacts, dismissedKeys],
  );

  const filteredContacts = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return activeContacts.filter((c) => {
      if (view === 'favorites' && !c.starred) return false;
      if (activeLabelId && !c.labelIds.includes(activeLabelId)) return false;
      if (!q) return true;
      const hay = [
        c.firstName,
        c.lastName,
        c.nickname,
        c.organization,
        c.jobTitle,
        c.notes,
        ...c.phones.map((p) => p.value),
        ...c.emails.map((e) => e.value),
      ]
        .join(' ')
        .toLowerCase();
      return hay.includes(q);
    });
  }, [activeContacts, activeLabelId, searchQuery, view]);

  const selectedContact = useMemo(
    () => activeContacts.find((c) => c.id === selectedContactId) ?? null,
    [activeContacts, selectedContactId],
  );

  const upcomingBirthdays = useMemo(() => {
    return activeContacts
      .filter((c) => Boolean(c.birthday))
      .map((c) => ({contact: c, days: daysUntilNextOccurrence(c.birthday) ?? 999}))
      .filter((item) => item.days <= 45)
      .sort((a, b) => a.days - b.days);
  }, [activeContacts]);

  const pendingReminders = useMemo(() => {
    const today = todayYMD();
    return reminders
      .filter((r) => !r.completed)
      .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
      .map((r) => ({
        reminder: r,
        overdue: r.dueDate < today,
        contact: activeContacts.find((c) => c.id === r.contactId),
      }));
  }, [activeContacts, reminders]);

  const overdueCount = pendingReminders.filter((x) => x.overdue).length;

  const handleQuickSetBirthday = async (contact: Contact, birthday: string) => {
    await handleSaveContact({birthday}, contact.id);
    showToast(`Saved birthday for ${contact.firstName || getDisplayName(contact)}`);
  };

  // ---- Handlers ----
  const handleAuthenticated = async (authedUser: PublicUser) => {
    setUser(authedUser);
    await loadSnapshot();
  };

  const handleLogout = async () => {
    try {
      await api.logout();
    } catch {
      // ignore offline logout failure
    }
    setAuthToken(null);
    setUser(null);
    setSelectedContactId(null);
    const status = await api.authStatus().catch(() => ({initialized: true, adminPasscodeConfigured: false}));
    setAuthStatus(status);
  };

  const handleSaveContact = async (payload: Partial<Contact>, existingId?: string) => {
    if (existingId) {
      if (isOnline) {
        const {contact} = await api.updateContact(existingId, payload);
        const next = contacts.map((c) => (c.id === existingId ? contact : c));
        setContacts(next);
        persistSnapshotNow({contacts: next});
      } else {
        const now = new Date().toISOString();
        const next = contacts.map((c) =>
          c.id === existingId ? ({...c, ...payload, updatedAt: now} as Contact) : c,
        );
        setContacts(next);
        enqueueMutation('PUT', `/api/contacts/${encodeURIComponent(existingId)}`, payload);
        setPendingCount(getPendingQueueCount());
        persistSnapshotNow({contacts: next});
      }
      showToast('Contact updated');
    } else {
      const localId = crypto.randomUUID?.() ?? `${Date.now()}`;
      if (isOnline) {
        const {contact} = await api.createContact({...payload, id: localId});
        const next = [...contacts, contact];
        setContacts(next);
        setSelectedContactId(contact.id);
        persistSnapshotNow({contacts: next});
      } else {
        const now = new Date().toISOString();
        const optimistic: Contact = {
          id: localId,
          ownerId: user!.id,
          firstName: payload.firstName ?? '',
          lastName: payload.lastName ?? '',
          nickname: payload.nickname ?? '',
          organization: payload.organization ?? '',
          jobTitle: payload.jobTitle ?? '',
          phones: payload.phones ?? [],
          emails: payload.emails ?? [],
          addresses: payload.addresses ?? [],
          websites: payload.websites ?? [],
          birthday: payload.birthday ?? '',
          anniversaries: payload.anniversaries ?? [],
          notes: payload.notes ?? '',
          labelIds: payload.labelIds ?? [],
          starred: Boolean(payload.starred),
          photoUrl: payload.photoUrl ?? '',
          avatarColor: payload.avatarColor ?? '#0B57D0',
          trashedAt: null,
          createdAt: now,
          updatedAt: now,
        };
        const next = [...contacts, optimistic];
        setContacts(next);
        enqueueMutation('POST', '/api/contacts', optimistic);
        setPendingCount(getPendingQueueCount());
        persistSnapshotNow({contacts: next});
      }
      showToast('Contact created');
    }
  };

  const handleToggleStar = async (contact: Contact) => {
    const nextStarred = !contact.starred;
    const next = contacts.map((c) => (c.id === contact.id ? {...c, starred: nextStarred} : c));
    setContacts(next);
    persistSnapshotNow({contacts: next});
    if (isOnline) {
      await api.updateContact(contact.id, {starred: nextStarred});
    } else {
      enqueueMutation('PUT', `/api/contacts/${encodeURIComponent(contact.id)}`, {starred: nextStarred});
      setPendingCount(getPendingQueueCount());
    }
  };

  const handleTrashContact = async (contact: Contact) => {
    const now = new Date().toISOString();
    const next = contacts.map((c) => (c.id === contact.id ? {...c, trashedAt: now} : c));
    setContacts(next);
    setSelectedContactId(null);
    persistSnapshotNow({contacts: next});

    if (isOnline) {
      await api.trashContact(contact.id);
    } else {
      enqueueMutation('POST', `/api/contacts/${encodeURIComponent(contact.id)}/trash`);
      setPendingCount(getPendingQueueCount());
    }

    showToast(`Moved ${getDisplayName(contact)} to Trash`, () => {
      void handleRestoreContact(contact.id);
    });
  };

  const handleRestoreContact = async (id: string) => {
    const next = contacts.map((c) => (c.id === id ? {...c, trashedAt: null} : c));
    setContacts(next);
    persistSnapshotNow({contacts: next});
    if (isOnline) {
      await api.restoreContact(id);
    } else {
      enqueueMutation('POST', `/api/contacts/${encodeURIComponent(id)}/restore`);
      setPendingCount(getPendingQueueCount());
    }
    showToast('Contact restored');
  };

  const handlePermanentDelete = async (id: string) => {
    const next = contacts.filter((c) => c.id !== id);
    setContacts(next);
    setInteractions((prev) => prev.filter((i) => i.contactId !== id));
    setReminders((prev) => prev.filter((r) => r.contactId !== id));
    persistSnapshotNow({contacts: next});
    if (isOnline) {
      await api.deleteContact(id);
    } else {
      enqueueMutation('DELETE', `/api/contacts/${encodeURIComponent(id)}`);
      setPendingCount(getPendingQueueCount());
    }
    showToast('Contact permanently deleted');
  };

  const handleEmptyTrash = async () => {
    const ids = trashedContacts.map((c) => c.id);
    if (ids.length === 0) return;
    await api.bulkContacts({ids, action: 'delete'});
    await loadSnapshot();
    showToast('Trash emptied');
  };

  const handleBulkAction = async (
    ids: string[],
    action: 'star' | 'trash' | 'addLabel',
    labelId?: string,
  ) => {
    if (!isOnline) {
      showToast('Reconnect to perform bulk actions.');
      return;
    }
    await api.bulkContacts({ids, action, labelId});
    await loadSnapshot();
    showToast(`Updated ${ids.length} contact${ids.length === 1 ? '' : 's'}`);
  };

  const handleMerge = async (primaryId: string, duplicateIds: string[], merged: Contact) => {
    const {contact} = await api.mergeContacts({primaryId, duplicateIds, merged});
    const dupSet = new Set(duplicateIds);
    const nextContacts = contacts
      .filter((c) => !dupSet.has(c.id))
      .map((c) => (c.id === primaryId ? contact : c));
    setContacts(nextContacts);
    setInteractions((prev) =>
      prev.map((i) => (dupSet.has(i.contactId) ? {...i, contactId: primaryId} : i)),
    );
    setReminders((prev) =>
      prev.map((r) => (dupSet.has(r.contactId) ? {...r, contactId: primaryId} : r)),
    );
    persistSnapshotNow({contacts: nextContacts});
    showToast('Duplicates merged cleanly');
  };

  const handleDismissDuplicate = async (key: string) => {
    const {dismissedDuplicateKeys} = await api.dismissDuplicate(key);
    setDismissedKeys(dismissedDuplicateKeys);
    persistSnapshotNow({dismissedKeys: dismissedDuplicateKeys});
  };

  const handleImportContacts = async (items: Partial<Contact>[], labelId?: string) => {
    const {importedCount} = await api.importContacts({contacts: items, labelId});
    await loadSnapshot();
    showToast(`Imported ${importedCount} contact${importedCount === 1 ? '' : 's'}`);
  };

  const handleAddInteraction = async (
    contactId: string,
    type: InteractionType,
    summary: string,
  ) => {
    const {interaction} = await api.createInteraction({contactId, type, summary});
    const next = [interaction, ...interactions];
    setInteractions(next);
    persistSnapshotNow({interactions: next});
    showToast('Activity logged');
  };

  const handleDeleteInteraction = async (id: string) => {
    await api.deleteInteraction(id);
    const next = interactions.filter((i) => i.id !== id);
    setInteractions(next);
    persistSnapshotNow({interactions: next});
  };

  const handleAddReminder = async (
    contactId: string,
    title: string,
    dueDate: string,
    recurrence: ReminderRecurrence,
  ) => {
    const {reminder} = await api.createReminder({contactId, title, dueDate, recurrence});
    const next = [...reminders, reminder].sort((a, b) => a.dueDate.localeCompare(b.dueDate));
    setReminders(next);
    persistSnapshotNow({reminders: next});
    showToast('Follow-up scheduled');
  };

  const handleToggleReminder = async (reminder: Reminder) => {
    const {reminder: updated} = await api.updateReminder(reminder.id, {
      completed: !reminder.completed,
    });
    const next = reminders.map((r) => (r.id === reminder.id ? updated : r));
    setReminders(next);
    persistSnapshotNow({reminders: next});
  };

  const handleSnoozeReminder = async (reminder: Reminder, newDate: string) => {
    const {reminder: updated} = await api.updateReminder(reminder.id, {dueDate: newDate});
    const next = reminders
      .map((r) => (r.id === reminder.id ? updated : r))
      .sort((a, b) => a.dueDate.localeCompare(b.dueDate));
    setReminders(next);
    persistSnapshotNow({reminders: next});
    showToast(`Snoozed to ${formatShortDate(newDate)}`);
  };

  const handleDeleteReminder = async (id: string) => {
    await api.deleteReminder(id);
    const next = reminders.filter((r) => r.id !== id);
    setReminders(next);
    persistSnapshotNow({reminders: next});
  };

  const handleCreateLabel = async (payload: {
    name: string;
    color: string;
    isShared: boolean;
    memberIds: string[];
  }) => {
    const {label} = await api.createLabel(payload);
    const next = [...labels, label];
    setLabels(next);
    persistSnapshotNow({labels: next});
    showToast(`Created label "${label.name}"`);
  };

  const handleUpdateLabel = async (id: string, payload: Partial<ContactLabel>) => {
    const {label} = await api.updateLabel(id, payload);
    const next = labels.map((l) => (l.id === id ? label : l));
    setLabels(next);
    persistSnapshotNow({labels: next});
  };

  const handleDeleteLabel = async (id: string) => {
    await api.deleteLabel(id);
    setLabels((prev) => prev.filter((l) => l.id !== id));
    setContacts((prev) => prev.map((c) => ({...c, labelIds: c.labelIds.filter((x) => x !== id)})));
    if (activeLabelId === id) setActiveLabelId(null);
    showToast('Label deleted');
  };

  const handleAddMember = async (payload: {name: string; email: string; password: string}) => {
    const {member} = await api.addMember(payload);
    setMembers((prev) => [...prev, member]);
    showToast(`Added ${member.name} to workspace`);
  };

  const navigate = (nextView: NavView, labelId: string | null = null) => {
    setView(nextView);
    setActiveLabelId(labelId);
    setSelectedContactId(null);
    setMobileDrawerOpen(false);
  };

  // ---- Boot & Auth gates ----
  if (bootError) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#F8FAFD] dark:bg-[#131314] p-6 text-center">
        <div className="max-w-sm space-y-4">
          <h1 className="text-xl font-bold">Connection issue</h1>
          <p className="text-sm text-[#5E6368] dark:text-[#9AA0A6]">{bootError}</p>
          <button
            type="button"
            onClick={() => window.location.reload()}
            className="h-10 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-medium cursor-pointer"
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  if (!authStatus) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#F8FAFD] dark:bg-[#131314]">
        <div className="flex items-center gap-3 text-sm text-[#5E6368] dark:text-[#9AA0A6]">
          <BookUser className="h-6 w-6 text-[#0B57D0] animate-pulse" />
          Loading Kinbook…
        </div>
      </div>
    );
  }

  if (!user) {
    return <AuthScreen status={authStatus} onAuthenticated={handleAuthenticated} />;
  }

  const activeLabel = activeLabelId ? labels.find((l) => l.id === activeLabelId) ?? null : null;

  const renderSidebarContent = () => (
    <div className="flex flex-col h-full py-2 px-3 gap-3 overflow-y-auto">
      <button
        type="button"
        onClick={() => {
          setEditingContact('new');
          setMobileDrawerOpen(false);
        }}
        className="m3-press h-14 px-5 rounded-[16px] active:rounded-[24px] bg-[#C2E7FF] text-[#001D35] hover:bg-[#B2DCFA] dark:bg-[#004A77] dark:text-[#C2E7FF] dark:hover:bg-[#005A91] shadow-[0_1px_2px_rgba(60,64,67,0.12)] hover:shadow-md flex items-center gap-3 text-[14px] font-medium cursor-pointer w-fit mb-1"
      >
        <Plus className="h-5 w-5" />
        <span>Create contact</span>
      </button>

      {/* Primary navigation — matches Google Contacts screenshot */}
      <nav className="space-y-0.5 text-[14px]">
        {[
          {id: 'contacts' as NavView, label: 'Contacts', icon: BookUser, count: activeContacts.length},
          {
            id: 'favorites' as NavView,
            label: 'Favorites',
            icon: Star,
            count: activeContacts.filter((c) => c.starred).length,
          },
          {id: 'calendar' as NavView, label: 'Calendar', icon: CalendarDays, count: upcomingBirthdays.length},
          {id: 'reminders' as NavView, label: 'Follow-ups', icon: Bell, count: pendingReminders.length},
        ].map((item) => {
          const Icon = item.icon;
          const active = view === item.id && !activeLabelId;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => navigate(item.id)}
              className={`w-full h-10 px-4 rounded-full flex items-center justify-between gap-2 transition-colors cursor-pointer ${
                active
                  ? 'bg-[#C2E7FF] text-[#001D35] font-medium dark:bg-[#004A77] dark:text-[#C2E7FF]'
                  : 'text-[#1F1F1F] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
              }`}
            >
              <span className="flex items-center gap-3.5 truncate">
                <Icon className={`h-[18px] w-[18px] shrink-0 ${active ? 'text-[#001D35] dark:text-[#C2E7FF]' : 'text-[#444746] dark:text-[#C4C7C5]'}`} />
                <span className="truncate">{item.label}</span>
              </span>
              {item.count > 0 && (
                <span className="text-[12px] tabular-nums opacity-85 shrink-0">{item.count}</span>
              )}
            </button>
          );
        })}
      </nav>

      {/* Fix and manage — matches screenshot */}
      <div className="pt-2 space-y-0.5 text-[14px]">
        <div className="px-4 pb-1.5 text-[14px] font-medium text-[#444746] dark:text-[#C4C7C5]">
          Fix and manage
        </div>
        <button
          type="button"
          onClick={() => navigate('merge')}
          className={`w-full h-10 px-4 rounded-full flex items-center justify-between gap-2 transition-colors cursor-pointer ${
            view === 'merge'
              ? 'bg-[#C2E7FF] text-[#001D35] font-medium dark:bg-[#004A77] dark:text-[#C2E7FF]'
              : 'text-[#1F1F1F] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
          }`}
        >
          <span className="flex items-center gap-3.5 truncate">
            <Wand2 className="h-[18px] w-[18px] shrink-0 text-[#444746] dark:text-[#C4C7C5]" />
            <span className="truncate">Merge and fix</span>
          </span>
          {duplicateCount > 0 && (
            <span className="text-[12px] tabular-nums font-medium text-[#0B57D0] dark:text-[#A8C7FA] shrink-0">
              {duplicateCount}
            </span>
          )}
        </button>
        <button
          type="button"
          onClick={() => {
            setImportExportTab('import');
            setMobileDrawerOpen(false);
          }}
          className="w-full h-10 px-4 rounded-full flex items-center gap-3.5 text-[#1F1F1F] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
        >
          <Download className="h-[18px] w-[18px] shrink-0 text-[#444746] dark:text-[#C4C7C5]" />
          <span className="truncate">Import</span>
        </button>
        <button
          type="button"
          onClick={() => navigate('trash')}
          className={`w-full h-10 px-4 rounded-full flex items-center justify-between gap-2 transition-colors cursor-pointer ${
            view === 'trash'
              ? 'bg-[#C2E7FF] text-[#001D35] font-medium dark:bg-[#004A77] dark:text-[#C2E7FF]'
              : 'text-[#1F1F1F] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
          }`}
        >
          <span className="flex items-center gap-3.5 truncate">
            <Trash2 className="h-[18px] w-[18px] shrink-0 text-[#444746] dark:text-[#C4C7C5]" />
            <span className="truncate">Trash</span>
          </span>
          {trashedContacts.length > 0 && (
            <span className="text-[12px] tabular-nums opacity-80 shrink-0">{trashedContacts.length}</span>
          )}
        </button>
      </div>

      {/* Labels section with filled tag icons matching Google Contacts screenshot */}
      <div className="pt-2 space-y-0.5 text-[14px]">
        <div className="flex items-center justify-between pl-4 pr-2 pb-1">
          <button
            type="button"
            onClick={() => navigate('labels')}
            className="text-[14px] font-medium text-[#444746] dark:text-[#C4C7C5] hover:text-[#1F1F1F] cursor-pointer"
          >
            Labels
          </button>
          <button
            type="button"
            onClick={() => navigate('labels')}
            className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Create or manage labels"
            title="Create or manage labels"
          >
            <Plus className="h-4.5 w-4.5" />
          </button>
        </div>
        {labels.map((label) => {
          const count = activeContacts.filter((c) => c.labelIds.includes(label.id)).length;
          const active = view === 'contacts' && activeLabelId === label.id;
          return (
            <button
              key={label.id}
              type="button"
              onClick={() => navigate('contacts', label.id)}
              className={`w-full h-9 px-4 rounded-full flex items-center justify-between gap-2 text-[14px] transition-colors cursor-pointer ${
                active
                  ? 'bg-[#C2E7FF] text-[#001D35] font-medium dark:bg-[#004A77] dark:text-[#C2E7FF]'
                  : 'text-[#1F1F1F] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
              }`}
            >
              <span className="flex items-center gap-3.5 min-w-0">
                <FilledLabelIcon
                  color={active ? (darkMode ? '#C2E7FF' : '#001D35') : darkMode ? '#9AA0A6' : '#444746'}
                  className="h-[18px] w-[18px] shrink-0"
                />
                <span className="truncate">{label.name}</span>
                {label.isShared && <Users className="h-3.5 w-3.5 opacity-55 shrink-0" />}
              </span>
              {count > 0 && <span className="text-[12px] tabular-nums opacity-75">{count}</span>}
            </button>
          );
        })}
      </div>

      {/* Bottom utilities (Settings & PWA install) */}
      <div className="mt-auto pt-3 space-y-1.5">
        <button
          type="button"
          onClick={() => navigate('settings')}
          className={`w-full h-9 px-4 rounded-full flex items-center gap-3.5 text-[13px] cursor-pointer md:hidden ${
            view === 'settings'
              ? 'bg-[#C2E7FF] text-[#001D35] font-medium dark:bg-[#004A77] dark:text-[#C2E7FF]'
              : 'text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
          }`}
        >
          <Settings className="h-4 w-4" />
          <span>Settings</span>
        </button>
        <PWAInstallButton />
      </div>
    </div>
  );

  return (
    <div className="h-dvh w-full flex flex-col bg-[#F8FAFD] dark:bg-[#131314] text-[#1F1F1F] dark:text-[#E3E3E3] overflow-hidden pt-safe">
      {/* Desktop Top Header (matches contacts.google.com screenshot) */}
      <header className="hidden md:flex h-16 px-4 items-center justify-between gap-4 shrink-0">
        <div className="flex items-center gap-2 w-[240px] shrink-0">
          <button
            type="button"
            onClick={() => setSidebarOpen((v) => !v)}
            className="h-11 w-11 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Toggle navigation menu"
          >
            <Menu className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={() => navigate('contacts')}
            className="flex items-center gap-2.5 cursor-pointer whitespace-nowrap shrink-0"
          >
            <GoogleContactsLogo className="h-9 w-9 shrink-0" />
            <span className="font-display text-[22px] font-normal tracking-tight text-[#444746] dark:text-[#E3E3E3]">
              Contacts
            </span>
          </button>
        </div>

        {/* Google Contacts rounded search bar */}
        <div className="flex-1 max-w-[720px] mr-auto">
          <div className="relative flex items-center">
            <Search className="h-[18px] w-[18px] text-[#444746] dark:text-[#C4C7C5] absolute left-4 pointer-events-none" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => {
                setSearchQuery(e.target.value);
                if (view !== 'contacts' && view !== 'favorites') {
                  setView('contacts');
                  setActiveLabelId(null);
                  setSelectedContactId(null);
                }
              }}
              placeholder="Search"
              className="w-full h-[46px] rounded-[24px] bg-[#E9EEF6] dark:bg-[#282A2C] pl-12 pr-10 text-[15px] text-[#1F1F1F] dark:text-[#E3E3E3] placeholder:text-[#444746] dark:placeholder:text-[#9AA0A6] focus:bg-white dark:focus:bg-[#1E1F20] focus:shadow-[0_1px_4px_rgba(60,64,67,0.2)] focus:outline-none transition-all"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="absolute right-2.5 h-8 w-8 rounded-full flex items-center justify-center hover:bg-black/10 cursor-pointer"
                aria-label="Clear search"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>
        </div>

        {/* Right utilities matching screenshot: Theme, Settings, Calendar switch, User Avatar */}
        <div className="flex items-center gap-1 shrink-0 relative">
          <button
            type="button"
            onClick={() => setDarkMode((v) => !v)}
            className="h-10 w-10 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Toggle color theme"
            title={darkMode ? 'Light theme' : 'Dark theme'}
          >
            {darkMode ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
          </button>
          <button
            type="button"
            onClick={() => navigate('settings')}
            className="h-10 w-10 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Settings"
            title="Settings"
          >
            <Settings className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={() => navigate(view === 'calendar' ? 'contacts' : 'calendar')}
            className={`h-10 w-10 rounded-full flex items-center justify-center cursor-pointer ${
              view === 'calendar'
                ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                : 'text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C]'
            }`}
            aria-label="Switch to Calendar view"
            title="Birthdays & anniversaries calendar"
          >
            <CalendarDays className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={() => setAccountMenuOpen((v) => !v)}
            className="ml-1 h-10 w-10 rounded-full flex items-center justify-center hover:ring-4 hover:ring-[#E9EEF6] dark:hover:ring-[#282A2C] cursor-pointer"
            aria-label="Account menu"
            title={`${user.name} (${user.email})`}
          >
            <Avatar name={user.name} color={user.avatarColor} size="sm" />
          </button>

          {accountMenuOpen && (
            <>
              <div
                className="fixed inset-0 z-30"
                onClick={() => setAccountMenuOpen(false)}
                aria-hidden="true"
              />
              <div className="absolute right-0 top-12 z-40 w-64 rounded-[20px] bg-[#E9EEF6] dark:bg-[#282A2C] p-3 shadow-xl border border-[#DDE3EA] dark:border-[#3A3D40]">
                <div className="rounded-[16px] bg-white dark:bg-[#1E1F20] p-3.5 flex items-center gap-3">
                  <Avatar name={user.name} color={user.avatarColor} size="md" />
                  <div className="min-w-0">
                    <div className="text-sm font-semibold truncate">{user.name}</div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] truncate">{user.email}</div>
                  </div>
                </div>
                <div className="mt-2 flex flex-col gap-0.5">
                  <button
                    type="button"
                    onClick={() => {
                      setAccountMenuOpen(false);
                      navigate('settings');
                    }}
                    className="w-full h-9 px-3 rounded-xl flex items-center gap-2.5 text-sm hover:bg-white/70 dark:hover:bg-[#3A3D40] cursor-pointer"
                  >
                    <Settings className="h-4 w-4 text-[#444746] dark:text-[#C4C7C5]" />
                    <span>Workspace settings</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setAccountMenuOpen(false);
                      void handleLogout();
                    }}
                    className="w-full h-9 px-3 rounded-xl flex items-center gap-2.5 text-sm text-[#B3261E] dark:text-[#F2B8B5] hover:bg-white/70 dark:hover:bg-[#3A3D40] cursor-pointer"
                  >
                    <LogOut className="h-4 w-4" />
                    <span>Sign out</span>
                  </button>
                </div>
              </div>
            </>
          )}
        </div>
      </header>

      {/* Mobile Android Google Contacts Top Pill Search Bar */}
      <header className="md:hidden px-3 pt-2.5 pb-1.5 shrink-0">
        <div className="h-[52px] w-full rounded-full bg-[#E9EEF6] dark:bg-[#282A2C] flex items-center gap-1.5 pl-1.5 pr-2">
          <button
            type="button"
            onClick={() => setMobileDrawerOpen(true)}
            className="h-10 w-10 rounded-full flex items-center justify-center text-[#1F1F1F] dark:text-[#E3E3E3] shrink-0 cursor-pointer"
            aria-label="Open menu"
          >
            <Menu className="h-5 w-5" />
          </button>
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => {
              setSearchQuery(e.target.value);
              if (view !== 'contacts' && view !== 'favorites') {
                setView('contacts');
                setActiveLabelId(null);
                setSelectedContactId(null);
              }
            }}
            placeholder="Search contacts"
            className="flex-1 min-w-0 h-full bg-transparent text-[15px] text-[#1F1F1F] dark:text-[#E3E3E3] placeholder:text-[#444746] dark:placeholder:text-[#9AA0A6] focus:outline-none"
          />
          {searchQuery ? (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              className="h-9 w-9 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] shrink-0 cursor-pointer"
              aria-label="Clear search"
            >
              <X className="h-4.5 w-4.5" />
            </button>
          ) : (
            <button
              type="button"
              onClick={() => navigate('settings')}
              className="h-9 w-9 rounded-full flex items-center justify-center shrink-0 cursor-pointer"
              aria-label="Account and settings"
            >
              <Avatar name={user.name} color={user.avatarColor} size="sm" />
            </button>
          )}
        </div>
      </header>

      {/* Main Workspace Area */}
      <div className="flex-1 flex min-h-0 overflow-hidden px-0 md:px-4 pb-0 md:pb-4 gap-0 md:gap-4">
        {/* Desktop Left Collapsible Rail */}
        {sidebarOpen && (
          <aside className="hidden md:block w-[256px] shrink-0 overflow-hidden -ml-2">
            {renderSidebarContent()}
          </aside>
        )}

        {/* Primary Elevated White Sheet (matches contacts.google.com screenshot) + seam toggle */}
        <div className="relative flex-1 min-w-0 flex">
          <main className="flex-1 min-w-0 bg-white dark:bg-[#1E1F20] md:rounded-[24px] overflow-hidden flex flex-col">
          {selectedContact && (view === 'contacts' || view === 'favorites') ? (
            <div className="flex h-full min-h-0">
              {/* Compact list pane stays visible on xl desktop/tablet */}
              <div className="hidden xl:block w-[360px] shrink-0 border-r border-[#E0E3E8] dark:border-[#2E3033] overflow-hidden">
                <ContactDirectory
                  title={activeLabel ? activeLabel.name : view === 'favorites' ? 'Favorites' : 'Contacts'}
                  contacts={filteredContacts}
                  labels={labels}
                  searchQuery={searchQuery}
                  activeLabel={activeLabel}
                  selectedContactId={selectedContact.id}
                  compact
                  showHighlights={false}
                  onOpenContact={(c) => setSelectedContactId(c.id)}
                  onCreateContact={() => setEditingContact('new')}
                  onToggleStar={(c) => void handleToggleStar(c)}
                  onBulkAction={handleBulkAction}
                  onOpenImportExport={(tab) => setImportExportTab(tab)}
                  onOpenCalendar={() => navigate('calendar')}
                  onNotify={(msg) => showToast(msg)}
                />
              </div>
              <div className="flex-1 min-w-0 overflow-hidden">
                <ContactDetail
                  contact={selectedContact}
                  labels={labels}
                  interactions={interactions.filter((i) => i.contactId === selectedContact.id)}
                  reminders={reminders.filter((r) => r.contactId === selectedContact.id)}
                  isSplitPane
                  onBack={() => setSelectedContactId(null)}
                  onEdit={(c) => setEditingContact(c)}
                  onToggleStar={(c) => void handleToggleStar(c)}
                  onTrash={handleTrashContact}
                  onAddInteraction={handleAddInteraction}
                  onDeleteInteraction={handleDeleteInteraction}
                  onAddReminder={handleAddReminder}
                  onToggleReminder={handleToggleReminder}
                />
              </div>
            </div>
          ) : selectedContact ? (
            <ContactDetail
              contact={selectedContact}
              labels={labels}
              interactions={interactions.filter((i) => i.contactId === selectedContact.id)}
              reminders={reminders.filter((r) => r.contactId === selectedContact.id)}
              onBack={() => setSelectedContactId(null)}
              onEdit={(c) => setEditingContact(c)}
              onToggleStar={(c) => void handleToggleStar(c)}
              onTrash={handleTrashContact}
              onAddInteraction={handleAddInteraction}
              onDeleteInteraction={handleDeleteInteraction}
              onAddReminder={handleAddReminder}
              onToggleReminder={handleToggleReminder}
            />
          ) : view === 'contacts' || view === 'favorites' ? (
            <ContactDirectory
              title={activeLabel ? activeLabel.name : view === 'favorites' ? 'Favorites' : 'Contacts'}
              contacts={filteredContacts}
              labels={labels}
              searchQuery={searchQuery}
              activeLabel={activeLabel}
              onOpenContact={(c) => setSelectedContactId(c.id)}
              onCreateContact={() => setEditingContact('new')}
              onToggleStar={(c) => void handleToggleStar(c)}
              onBulkAction={handleBulkAction}
              onOpenImportExport={(tab) => setImportExportTab(tab)}
              onOpenCalendar={() => navigate('calendar')}
              onNotify={(msg) => showToast(msg)}
            />
          ) : view === 'calendar' ? (
            <CalendarView
              contacts={contacts}
              reminders={reminders}
              onOpenContact={(c) => {
                setSelectedContactId(c.id);
              }}
            />
          ) : view === 'reminders' ? (
            <RemindersView
              contacts={contacts}
              reminders={reminders}
              onOpenContact={(c) => setSelectedContactId(c.id)}
              onAddReminder={handleAddReminder}
              onToggleReminder={handleToggleReminder}
              onSnoozeReminder={handleSnoozeReminder}
              onDeleteReminder={handleDeleteReminder}
            />
          ) : view === 'merge' ? (
            <MergeFixView
              contacts={contacts}
              dismissedKeys={dismissedKeys}
              onMerge={handleMerge}
              onDismiss={handleDismissDuplicate}
              onOpenContact={(c) => setSelectedContactId(c.id)}
            />
          ) : view === 'organize' ? (
            <OrganizeView
              duplicateCount={duplicateCount}
              labelCount={labels.length}
              sharedLabelCount={labels.filter((l) => l.isShared).length}
              pendingReminderCount={pendingReminders.length}
              trashCount={trashedContacts.length}
              contactCount={activeContacts.length}
              onNavigate={(v) => navigate(v)}
              onOpenImportExport={(tab) => setImportExportTab(tab)}
            />
          ) : view === 'labels' ? (
            <LabelsView
              currentUser={user}
              members={members}
              labels={labels}
              contacts={contacts}
              onCreateLabel={handleCreateLabel}
              onUpdateLabel={handleUpdateLabel}
              onDeleteLabel={handleDeleteLabel}
              onOpenLabelContacts={(lid) => navigate('contacts', lid)}
            />
          ) : view === 'trash' ? (
            <TrashView
              contacts={trashedContacts}
              onRestore={handleRestoreContact}
              onPermanentDelete={handlePermanentDelete}
              onEmptyTrash={handleEmptyTrash}
            />
          ) : (
            <SettingsView
              user={user}
              members={members}
              darkMode={darkMode}
              isOnline={isOnline}
              pendingCount={pendingCount}
              syncedAt={syncedAt}
              onToggleDarkMode={() => setDarkMode((v) => !v)}
              onSyncNow={loadSnapshot}
              onOpenImportExport={(tab) => setImportExportTab(tab)}
              onAddMember={handleAddMember}
              onLogout={handleLogout}
            />
          )}
          </main>

          {/* Floating collapse seam chevron button (exact match to Google Contacts screenshot) */}
          {!selectedContact && (view === 'contacts' || view === 'favorites') && (
            <button
              type="button"
              onClick={() => setCompanionOpen((v) => !v)}
              className="hidden xl:flex print-hidden absolute -right-3.5 top-1/2 -translate-y-1/2 z-20 h-8 w-8 rounded-full bg-white dark:bg-[#282A2C] border border-[#DDE3EA] dark:border-[#3A3D40] shadow-[0_1px_3px_rgba(60,64,67,0.18)] items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#333537] cursor-pointer"
              aria-label={companionOpen ? 'Hide side panel' : 'Show side panel'}
              title={companionOpen ? 'Hide birthdays panel' : 'Show birthdays panel'}
            >
              {companionOpen ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
            </button>
          )}
        </div>

        {/* Desktop Right Companion Card ("Add birthdays", upcoming birthdays, follow-ups) */}
        {companionOpen && !selectedContact && (view === 'contacts' || view === 'favorites') && (
          <aside className="hidden xl:block w-[292px] shrink-0 overflow-hidden pl-1">
            <BirthdaySidebarCard
              contacts={contacts}
              reminders={reminders}
              onOpenContact={(c) => setSelectedContactId(c.id)}
              onSaveBirthday={handleQuickSetBirthday}
              onOpenCalendar={() => navigate('calendar')}
              onOpenReminders={() => navigate('reminders')}
            />
          </aside>
        )}
      </div>

      {/* Mobile Drawer */}
      {mobileDrawerOpen && (
        <div
          className="fixed inset-0 z-50 md:hidden bg-black/40 flex"
          onClick={() => setMobileDrawerOpen(false)}
        >
          <aside
            className="w-[288px] max-w-[85vw] h-full bg-[#F8FAFD] dark:bg-[#131314] shadow-2xl pt-safe pb-safe rounded-r-[28px]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between px-5 pt-4 pb-2">
              <div className="flex items-center gap-2.5">
                <GoogleContactsLogo className="h-8 w-8 shrink-0" />
                <span className="font-display text-[20px] font-normal text-[#444746] dark:text-[#E3E3E3]">
                  Contacts
                </span>
              </div>
              <button
                type="button"
                onClick={() => setMobileDrawerOpen(false)}
                className="h-9 w-9 rounded-full flex items-center justify-center cursor-pointer"
                aria-label="Close menu"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            {renderSidebarContent()}
          </aside>
        </div>
      )}

      {/* Mobile Expressive Morphing FAB */}
      {!selectedContact && (view === 'contacts' || view === 'favorites' || view === 'calendar') && (
        <button
          type="button"
          onClick={() => setEditingContact('new')}
          className="m3-press md:hidden fixed right-4 bottom-24 z-30 h-14 w-14 rounded-[18px] active:rounded-[28px] bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF] shadow-lg flex items-center justify-center cursor-pointer"
          aria-label="Create contact"
        >
          <Plus className="h-6 w-6" />
        </button>
      )}

      {/* Mobile Fixed Material 3 Expressive Bottom Navigation Bar */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-[#F0F4F9]/95 dark:bg-[#1E1F20]/95 backdrop-blur-md border-t border-[#E0E3E8]/70 dark:border-[#2E3033] grid grid-cols-4 items-center px-1 pt-2 pb-safe">
        {[
          {id: 'contacts' as NavView, label: 'Contacts', icon: BookUser},
          {id: 'calendar' as NavView, label: 'Calendar', icon: CalendarDays},
          {id: 'reminders' as NavView, label: 'Follow-ups', icon: Bell},
          {id: 'organize' as NavView, label: 'Organize', icon: LayoutGrid},
        ].map((item) => {
          const Icon = item.icon;
          const isOrganizeSubView =
            item.id === 'organize' &&
            (view === 'organize' || view === 'merge' || view === 'labels' || view === 'trash' || view === 'settings');
          const active = !selectedContact && (view === item.id || isOrganizeSubView);
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => navigate(item.id)}
              className="m3-press flex flex-col items-center justify-center gap-1 min-h-[52px] cursor-pointer"
            >
              <span
                className={`h-8 w-16 rounded-full flex items-center justify-center transition-colors ${
                  active
                    ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                    : 'text-[#444746] dark:text-[#C4C7C5]'
                }`}
              >
                <Icon className="h-5 w-5" />
              </span>
              <span
                className={`text-[11px] tracking-tight whitespace-nowrap ${
                  active ? 'font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]' : 'text-[#5E6368] dark:text-[#9AA0A6]'
                }`}
              >
                {item.label}
              </span>
            </button>
          );
        })}
      </nav>

      {/* Offline banner */}
      {!isOnline && (
        <div className="fixed bottom-20 md:bottom-4 left-4 z-40 flex items-center gap-2 rounded-full bg-[#B06000] text-white px-4 py-2 text-xs font-medium shadow-lg">
          <WifiOff className="h-3.5 w-3.5 shrink-0" />
          <span>Offline · Changes sync when reconnected</span>
        </div>
      )}

      {/* Snackbar Toast */}
      {toast && (
        <div className="fixed bottom-20 md:bottom-6 left-1/2 -translate-x-1/2 z-50 flex items-center gap-4 rounded-2xl bg-[#303134] text-white px-5 py-3 text-sm shadow-xl max-w-[92vw]">
          <span className="truncate">{toast.message}</span>
          {toast.undo && (
            <button
              type="button"
              onClick={() => {
                toast.undo?.();
                setToast(null);
              }}
              className="text-[#A8C7FA] font-semibold shrink-0 cursor-pointer"
            >
              Undo
            </button>
          )}
        </div>
      )}

      {/* Create / Edit Contact Modal / Sheet */}
      {editingContact && (
        <ContactEditor
          initial={editingContact === 'new' ? null : editingContact}
          labels={labels}
          defaultLabelId={activeLabelId ?? undefined}
          onClose={() => setEditingContact(null)}
          onSave={handleSaveContact}
        />
      )}

      {/* Import / Export Modal */}
      {importExportTab && (
        <ImportExportModal
          initialTab={importExportTab}
          contacts={contacts}
          labels={labels}
          onClose={() => setImportExportTab(null)}
          onImportContacts={handleImportContacts}
        />
      )}
    </div>
  );
}
