import {Bell, Check, Clock, Plus, Trash2} from 'lucide-react';
import {type FormEvent, useMemo, useState} from 'react';
import {addDaysYMD, formatShortDate, getDisplayName, todayYMD} from '../lib/format.ts';
import type {Contact, Reminder, ReminderRecurrence} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface RemindersViewProps {
  contacts: Contact[];
  reminders: Reminder[];
  onOpenContact: (contact: Contact) => void;
  onAddReminder: (
    contactId: string,
    title: string,
    dueDate: string,
    recurrence: ReminderRecurrence,
  ) => Promise<void>;
  onToggleReminder: (reminder: Reminder) => Promise<void>;
  onSnoozeReminder: (reminder: Reminder, newDate: string) => Promise<void>;
  onDeleteReminder: (id: string) => Promise<void>;
}

export function RemindersView({
  contacts,
  reminders,
  onOpenContact,
  onAddReminder,
  onToggleReminder,
  onSnoozeReminder,
  onDeleteReminder,
}: RemindersViewProps) {
  const activeContacts = useMemo(() => contacts.filter((c) => !c.trashedAt), [contacts]);
  const [contactId, setContactId] = useState(activeContacts[0]?.id ?? '');
  const [title, setTitle] = useState('');
  const [dueDate, setDueDate] = useState(todayYMD());
  const [recurrence, setRecurrence] = useState<ReminderRecurrence>('none');
  const [showForm, setShowForm] = useState(false);

  const contactMap = useMemo(() => {
    const m = new Map<string, Contact>();
    for (const c of activeContacts) m.set(c.id, c);
    return m;
  }, [activeContacts]);

  const today = todayYMD();
  const overdue = reminders.filter((r) => !r.completed && r.dueDate < today);
  const dueToday = reminders.filter((r) => !r.completed && r.dueDate === today);
  const upcoming = reminders.filter((r) => !r.completed && r.dueDate > today);
  const completed = reminders.filter((r) => r.completed);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const target = contactId || activeContacts[0]?.id;
    if (!target || !title.trim() || !dueDate) return;
    await onAddReminder(target, title.trim(), dueDate, recurrence);
    setTitle('');
    setShowForm(false);
  };

  const renderGroup = (label: string, items: Reminder[], tone: 'danger' | 'primary' | 'default' | 'muted') => {
    if (items.length === 0) return null;
    const headingClass =
      tone === 'danger'
        ? 'text-[#B3261E] dark:text-[#F2B8B5]'
        : tone === 'primary'
          ? 'text-[#0B57D0] dark:text-[#A8C7FA]'
          : 'text-[#444746] dark:text-[#C4C7C5]';
    return (
      <section className="space-y-2">
        <h2 className={`text-xs font-semibold px-2 ${headingClass} tabular-nums`}>
          {label} ({items.length})
        </h2>
        <div className="space-y-1">
          {items.map((r) => {
            const c = contactMap.get(r.contactId);
            return (
              <div
                key={r.id}
                className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3 rounded-2xl bg-[#F8FAFD] dark:bg-[#131314] px-4 py-3"
              >
                <div className="flex items-start gap-3 min-w-0 flex-1">
                  <button
                    type="button"
                    onClick={() => void onToggleReminder(r)}
                    className={`mt-1 h-5 w-5 rounded-full border-2 flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                      r.completed
                        ? 'border-[#146C2E] bg-[#146C2E] text-white dark:border-[#6DD58C] dark:bg-[#6DD58C] dark:text-[#0A3818]'
                        : 'border-[#5E6368] hover:border-[#0B57D0]'
                    }`}
                    aria-label={r.completed ? 'Mark incomplete' : 'Mark complete'}
                  >
                    {r.completed && <Check className="h-3 w-3" />}
                  </button>
                  {c && (
                    <button
                      type="button"
                      onClick={() => onOpenContact(c)}
                      className="shrink-0 cursor-pointer"
                    >
                      <Avatar contact={c} size="sm" />
                    </button>
                  )}
                  <div className="min-w-0 flex-1">
                    <div className={`text-sm font-medium ${r.completed ? 'line-through text-[#5E6368]' : ''}`}>
                      {r.title}
                    </div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                      {c ? getDisplayName(c) : 'Contact'} · {formatShortDate(r.dueDate)}
                      {r.recurrence !== 'none' ? ` · Repeats ${r.recurrence}` : ''}
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-1 ml-auto shrink-0">
                  {!r.completed && (
                    <>
                      <button
                        type="button"
                        onClick={() => void onSnoozeReminder(r, addDaysYMD(r.dueDate < today ? today : r.dueDate, 1))}
                        className="h-8 px-2.5 rounded-full text-xs font-medium text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] flex items-center gap-1 cursor-pointer"
                      >
                        <Clock className="h-3 w-3" />
                        +1d
                      </button>
                      <button
                        type="button"
                        onClick={() => void onSnoozeReminder(r, addDaysYMD(r.dueDate < today ? today : r.dueDate, 7))}
                        className="h-8 px-2.5 rounded-full text-xs font-medium text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
                      >
                        +1w
                      </button>
                    </>
                  )}
                  <button
                    type="button"
                    onClick={() => void onDeleteReminder(r.id)}
                    className="h-8 w-8 rounded-full flex items-center justify-center text-[#5E6368] hover:text-[#B3261E] hover:bg-[#FCE8E6] dark:hover:bg-[#601410] cursor-pointer"
                    aria-label="Delete reminder"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </section>
    );
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-24 md:pb-10">
      <div className="flex items-center justify-between gap-4 pb-5">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Follow-ups</h1>
          <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5 tabular-nums">
            {overdue.length} overdue · {dueToday.length} due today · {upcoming.length} upcoming
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowForm((v) => !v)}
          disabled={activeContacts.length === 0}
          className="h-10 px-5 rounded-full bg-[#0B57D0] text-white text-sm font-medium flex items-center gap-2 hover:bg-[#0842A0] disabled:opacity-45 dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer shrink-0"
        >
          <Plus className="h-4 w-4" />
          New follow-up
        </button>
      </div>

      {showForm && activeContacts.length > 0 && (
        <form
          onSubmit={(e) => void handleSubmit(e)}
          className="mb-6 max-w-2xl rounded-3xl bg-[#E9EEF6] dark:bg-[#282A2C] p-5 space-y-3"
        >
          <input
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Follow-up note (e.g. Call to catch up)"
            className="w-full h-11 rounded-2xl bg-white dark:bg-[#1E1F20] px-4 text-sm focus:outline-none focus:ring-2 focus:ring-[#0B57D0]"
          />
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
            <select
              value={contactId || activeContacts[0]?.id}
              onChange={(e) => setContactId(e.target.value)}
              className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3 text-sm focus:outline-none"
            >
              {activeContacts.map((c) => (
                <option key={c.id} value={c.id}>
                  {getDisplayName(c)}
                </option>
              ))}
            </select>
            <input
              type="date"
              required
              value={dueDate}
              onChange={(e) => setDueDate(e.target.value)}
              className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3 text-sm tabular-nums focus:outline-none"
            />
            <select
              value={recurrence}
              onChange={(e) => setRecurrence(e.target.value as ReminderRecurrence)}
              className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3 text-sm focus:outline-none"
            >
              <option value="none">One-time</option>
              <option value="monthly">Monthly</option>
              <option value="quarterly">Quarterly</option>
              <option value="yearly">Yearly</option>
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="h-9 px-4 rounded-full text-xs font-medium cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="h-9 px-5 rounded-full bg-[#0B57D0] text-white text-xs font-medium dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
            >
              Schedule
            </button>
          </div>
        </form>
      )}

      {reminders.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-20 text-center">
          <div className="h-16 w-16 rounded-3xl bg-[#E9EEF6] dark:bg-[#282A2C] flex items-center justify-center text-[#0B57D0] dark:text-[#A8C7FA]">
            <Bell className="h-8 w-8" />
          </div>
          <h3 className="mt-4 text-lg font-semibold">All caught up</h3>
          <p className="mt-1 text-sm text-[#5E6368] dark:text-[#9AA0A6] max-w-sm">
            Schedule a reminder to check in with friends, family, or clients right on time.
          </p>
        </div>
      ) : (
        <div className="max-w-3xl space-y-6">
          {renderGroup('Overdue', overdue, 'danger')}
          {renderGroup('Due today', dueToday, 'primary')}
          {renderGroup('Upcoming', upcoming, 'default')}
          {renderGroup('Completed', completed, 'muted')}
        </div>
      )}
    </div>
  );
}
