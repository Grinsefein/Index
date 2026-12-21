import {Bell, Cake, CalendarPlus, Check, Info, Plus, X} from 'lucide-react';
import {useMemo, useState} from 'react';
import {daysUntilNextOccurrence, formatShortDate, getDisplayName, todayYMD} from '../lib/format.ts';
import type {Contact, Reminder} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface BirthdaySidebarCardProps {
  contacts: Contact[];
  reminders: Reminder[];
  onOpenContact: (contact: Contact) => void;
  onSaveBirthday: (contact: Contact, birthday: string) => Promise<void>;
  onOpenCalendar: () => void;
  onOpenReminders: () => void;
}

export function BirthdaySidebarCard({
  contacts,
  reminders,
  onOpenContact,
  onSaveBirthday,
  onOpenCalendar,
  onOpenReminders,
}: BirthdaySidebarCardProps) {
  const [editingId, setEditingId] = useState<string | null>(null);
  const [draftDate, setDraftDate] = useState('');
  const [savingId, setSavingId] = useState<string | null>(null);
  const [showAllMissing, setShowAllMissing] = useState(false);

  const missingBirthday = useMemo(
    () =>
      contacts
        .filter((c) => !c.trashedAt && !c.birthday)
        .sort((a, b) => getDisplayName(a).localeCompare(getDisplayName(b))),
    [contacts],
  );

  const upcomingBirthdays = useMemo(
    () =>
      contacts
        .filter((c) => !c.trashedAt && Boolean(c.birthday))
        .map((c) => ({contact: c, days: daysUntilNextOccurrence(c.birthday) ?? 999}))
        .filter((item) => item.days <= 45)
        .sort((a, b) => a.days - b.days)
        .slice(0, 4),
    [contacts],
  );

  const pendingReminders = useMemo(() => {
    const today = todayYMD();
    return reminders
      .filter((r) => !r.completed)
      .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
      .slice(0, 3)
      .map((r) => ({
        reminder: r,
        overdue: r.dueDate < today,
        contact: contacts.find((c) => !c.trashedAt && c.id === r.contactId),
      }));
  }, [contacts, reminders]);

  const visibleMissing = showAllMissing ? missingBirthday.slice(0, 6) : missingBirthday.slice(0, 3);

  const handleSave = async (contact: Contact) => {
    if (!draftDate) return;
    setSavingId(contact.id);
    try {
      await onSaveBirthday(contact, draftDate);
      setEditingId(null);
      setDraftDate('');
    } finally {
      setSavingId(null);
    }
  };

  return (
    <div className="flex flex-col gap-4 h-full overflow-y-auto pr-0.5 pb-4">
      {/* Primary Google Contacts "Add birthdays" companion card */}
      {missingBirthday.length > 0 && (
        <section className="rounded-[18px] bg-white dark:bg-[#1E1F20] border border-[#E0E3E8] dark:border-[#2E3033] p-4 shadow-[0_1px_2px_rgba(60,64,67,0.06)]">
          <div className="flex items-start justify-between gap-2">
            <h2 className="text-[15px] font-medium text-[#1F1F1F] dark:text-[#E3E3E3]">
              Add birthdays
            </h2>
            <span
              className="text-[#444746] dark:text-[#C4C7C5] mt-0.5 shrink-0"
              title="Saved birthdays sync to your Kinbook Calendar and reminders."
            >
              <Info className="h-4 w-4" />
            </span>
          </div>
          <p className="mt-1.5 text-[12px] leading-[1.45] text-[#444746] dark:text-[#C4C7C5]">
            When you save your contacts&apos; birthdays, they appear in your birthday calendar and you get helpful reminders here.
          </p>

          <div className="mt-4 space-y-2.5">
            {visibleMissing.map((c) => {
              const isEditing = editingId === c.id;
              const sub = c.emails[0]?.value || c.phones[0]?.value || c.organization || 'No email';
              return (
                <div key={c.id} className="space-y-2">
                  <div className="flex items-center justify-between gap-2.5">
                    <button
                      type="button"
                      onClick={() => onOpenContact(c)}
                      className="flex items-center gap-2.5 min-w-0 flex-1 text-left cursor-pointer group"
                    >
                      <Avatar contact={c} size="sm" />
                      <div className="min-w-0 flex-1">
                        <div className="text-[13px] font-normal text-[#1F1F1F] dark:text-[#E3E3E3] truncate group-hover:text-[#0B57D0] dark:group-hover:text-[#A8C7FA]">
                          {getDisplayName(c)}
                        </div>
                        <div className="text-[11px] text-[#5E6368] dark:text-[#9AA0A6] truncate">
                          {sub}
                        </div>
                      </div>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        if (isEditing) {
                          setEditingId(null);
                          setDraftDate('');
                        } else {
                          setEditingId(c.id);
                          setDraftDate('');
                        }
                      }}
                      className="h-8 w-8 rounded-full flex items-center justify-center text-[#0B57D0] dark:text-[#A8C7FA] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] shrink-0 cursor-pointer"
                      aria-label={`Add birthday for ${getDisplayName(c)}`}
                      title="Add birthday"
                    >
                      {isEditing ? <X className="h-4 w-4" /> : <CalendarPlus className="h-4 w-4" />}
                    </button>
                  </div>

                  {isEditing && (
                    <div className="flex items-center gap-1.5 pl-11">
                      <input
                        type="date"
                        value={draftDate}
                        onChange={(e) => setDraftDate(e.target.value)}
                        className="flex-1 min-w-0 h-8 rounded-lg border border-[#C4C7C5] dark:border-[#444746] bg-[#F8FAFD] dark:bg-[#131314] px-2 text-[11px] tabular-nums focus:border-[#0B57D0] focus:outline-none"
                      />
                      <button
                        type="button"
                        disabled={!draftDate || savingId === c.id}
                        onClick={() => void handleSave(c)}
                        className="h-8 w-8 rounded-full bg-[#0B57D0] text-white dark:bg-[#A8C7FA] dark:text-[#062E6F] flex items-center justify-center shrink-0 disabled:opacity-45 cursor-pointer"
                        aria-label="Save birthday"
                        title="Save birthday"
                      >
                        <Check className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>

          {missingBirthday.length > 3 && (
            <button
              type="button"
              onClick={() => setShowAllMissing((v) => !v)}
              className="mt-4 flex items-center gap-1.5 text-[13px] font-medium text-[#0B57D0] dark:text-[#A8C7FA] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] px-2 py-1.5 -ml-2 rounded-full cursor-pointer"
            >
              <Plus className="h-4 w-4" />
              <span>{showAllMissing ? 'Show fewer' : 'Add more birthdays'}</span>
            </button>
          )}
        </section>
      )}

      {/* Upcoming Birthdays Card */}
      {upcomingBirthdays.length > 0 && (
        <section className="rounded-[18px] bg-white dark:bg-[#1E1F20] border border-[#E0E3E8] dark:border-[#2E3033] p-4 shadow-[0_1px_2px_rgba(60,64,67,0.06)]">
          <div className="flex items-center justify-between gap-2 mb-3">
            <h2 className="text-[14px] font-medium text-[#1F1F1F] dark:text-[#E3E3E3] flex items-center gap-2">
              <Cake className="h-4 w-4 text-[#0B57D0] dark:text-[#A8C7FA]" />
              <span>Upcoming birthdays</span>
            </h2>
            <button
              type="button"
              onClick={onOpenCalendar}
              className="text-[12px] font-medium text-[#0B57D0] dark:text-[#A8C7FA] hover:underline cursor-pointer whitespace-nowrap"
            >
              Calendar
            </button>
          </div>
          <div className="space-y-2.5">
            {upcomingBirthdays.map(({contact: c, days}) => (
              <button
                key={c.id}
                type="button"
                onClick={() => onOpenContact(c)}
                className="w-full flex items-center gap-2.5 text-left rounded-xl p-1.5 -mx-1.5 hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
              >
                <Avatar contact={c} size="sm" />
                <div className="min-w-0 flex-1">
                  <div className="text-[13px] text-[#1F1F1F] dark:text-[#E3E3E3] truncate">
                    {getDisplayName(c)}
                  </div>
                  <div className="text-[11px] text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                    {formatShortDate(c.birthday)} · {days === 0 ? 'Today' : days === 1 ? 'Tomorrow' : `In ${days}d`}
                  </div>
                </div>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Upcoming Follow-ups Card */}
      {pendingReminders.length > 0 && (
        <section className="rounded-[18px] bg-white dark:bg-[#1E1F20] border border-[#E0E3E8] dark:border-[#2E3033] p-4 shadow-[0_1px_2px_rgba(60,64,67,0.06)]">
          <div className="flex items-center justify-between gap-2 mb-3">
            <h2 className="text-[14px] font-medium text-[#1F1F1F] dark:text-[#E3E3E3] flex items-center gap-2">
              <Bell className="h-4 w-4 text-[#0B57D0] dark:text-[#A8C7FA]" />
              <span>Follow-ups</span>
            </h2>
            <button
              type="button"
              onClick={onOpenReminders}
              className="text-[12px] font-medium text-[#0B57D0] dark:text-[#A8C7FA] hover:underline cursor-pointer whitespace-nowrap"
            >
              View all
            </button>
          </div>
          <div className="space-y-2.5">
            {pendingReminders.map(({reminder: r, overdue, contact: c}) => (
              <button
                key={r.id}
                type="button"
                onClick={() => {
                  if (c) onOpenContact(c);
                  else onOpenReminders();
                }}
                className="w-full text-left rounded-xl p-1.5 -mx-1.5 hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
              >
                <div className="text-[13px] text-[#1F1F1F] dark:text-[#E3E3E3] truncate">
                  {r.title}
                </div>
                <div
                  className={`text-[11px] tabular-nums mt-0.5 ${
                    overdue ? 'text-[#B3261E] dark:text-[#F2B8B5]' : 'text-[#5E6368] dark:text-[#9AA0A6]'
                  }`}
                >
                  {overdue ? 'Overdue · ' : ''}
                  {formatShortDate(r.dueDate)}
                  {c ? ` · ${c.firstName || getDisplayName(c)}` : ''}
                </div>
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
