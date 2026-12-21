import {
  ArrowLeft,
  Bell,
  Cake,
  CalendarHeart,
  Check,
  Download,
  Edit3,
  ExternalLink,
  Mail,
  MapPin,
  MessageSquare,
  Phone,
  Plus,
  Star,
  StickyNote,
  Trash2,
  Users,
} from 'lucide-react';
import {type FormEvent, useState} from 'react';
import {
  daysUntilNextOccurrence,
  formatRelativeTimestamp,
  formatShortDate,
  getDisplayName,
  safeExternalHref,
  safeMailtoHref,
  safeSmsHref,
  safeTelHref,
  todayYMD,
  turningAge,
} from '../lib/format.ts';
import {downloadTextFile, exportContactsToVCard} from '../lib/vcard.ts';
import type {
  Contact,
  ContactLabel,
  Interaction,
  InteractionType,
  Reminder,
  ReminderRecurrence,
} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface ContactDetailProps {
  contact: Contact;
  labels: ContactLabel[];
  interactions: Interaction[];
  reminders: Reminder[];
  isSplitPane?: boolean;
  onBack: () => void;
  onEdit: (contact: Contact) => void;
  onToggleStar: (contact: Contact) => void;
  onTrash: (contact: Contact) => Promise<void>;
  onAddInteraction: (contactId: string, type: InteractionType, summary: string) => Promise<void>;
  onDeleteInteraction: (id: string) => Promise<void>;
  onAddReminder: (
    contactId: string,
    title: string,
    dueDate: string,
    recurrence: ReminderRecurrence,
  ) => Promise<void>;
  onToggleReminder: (reminder: Reminder) => Promise<void>;
}

const INTERACTION_META: Record<InteractionType, {label: string}> = {
  call: {label: 'Call'},
  email: {label: 'Email'},
  message: {label: 'Message'},
  meeting: {label: 'Meeting'},
  note: {label: 'Note'},
};

export function ContactDetail({
  contact,
  labels,
  interactions,
  reminders,
  isSplitPane = false,
  onBack,
  onEdit,
  onToggleStar,
  onTrash,
  onAddInteraction,
  onDeleteInteraction,
  onAddReminder,
  onToggleReminder,
}: ContactDetailProps) {
  const [interactionType, setInteractionType] = useState<InteractionType>('call');
  const [interactionSummary, setInteractionSummary] = useState('');
  const [showReminderForm, setShowReminderForm] = useState(false);
  const [reminderTitle, setReminderTitle] = useState('');
  const [reminderDate, setReminderDate] = useState(todayYMD());
  const [reminderRecurrence, setReminderRecurrence] = useState<ReminderRecurrence>('none');
  const [confirmTrash, setConfirmTrash] = useState(false);

  const primaryPhone = contact.phones[0]?.value ?? '';
  const primaryEmail = contact.emails[0]?.value ?? '';
  const contactLabels = labels.filter((l) => contact.labelIds.includes(l.id));
  const birthdayDays = contact.birthday ? daysUntilNextOccurrence(contact.birthday) : null;
  const age = contact.birthday ? turningAge(contact.birthday) : null;

  const handleLogInteraction = async (e: FormEvent) => {
    e.preventDefault();
    if (!interactionSummary.trim()) return;
    await onAddInteraction(contact.id, interactionType, interactionSummary.trim());
    setInteractionSummary('');
  };

  const handleCreateReminder = async (e: FormEvent) => {
    e.preventDefault();
    if (!reminderTitle.trim() || !reminderDate) return;
    await onAddReminder(contact.id, reminderTitle.trim(), reminderDate, reminderRecurrence);
    setReminderTitle('');
    setShowReminderForm(false);
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto bg-white dark:bg-[#1E1F20]">
      {/* Material 3 Expressive Top App Bar */}
      <div className="sticky top-0 z-10 flex items-center justify-between gap-2 px-3 sm:px-5 py-2.5 bg-white/95 dark:bg-[#1E1F20]/95 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          className="m3-press h-10 w-10 sm:w-auto sm:px-3 rounded-full flex items-center justify-center gap-1.5 text-sm font-medium text-[#1F1F1F] dark:text-[#E3E3E3] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
          aria-label={isSplitPane ? 'Close contact panel' : 'Back to contacts'}
        >
          <ArrowLeft className="h-5 w-5" />
          <span className="hidden sm:inline">{isSplitPane ? 'Close' : 'Back'}</span>
        </button>

        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => onEdit(contact)}
            className="m3-press h-10 w-10 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
            title="Edit contact"
            aria-label="Edit contact"
          >
            <Edit3 className="h-4.5 w-4.5" />
          </button>
          <button
            type="button"
            onClick={() => onToggleStar(contact)}
            className="m3-press h-10 w-10 rounded-full flex items-center justify-center hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label={contact.starred ? 'Remove from favorites' : 'Add to favorites'}
            title={contact.starred ? 'Unstar' : 'Star'}
          >
            <Star
              className={`h-5 w-5 ${
                contact.starred
                  ? 'text-[#0B57D0] fill-[#0B57D0] dark:text-[#A8C7FA] dark:fill-[#A8C7FA]'
                  : 'text-[#444746] dark:text-[#C4C7C5]'
              }`}
            />
          </button>
          <button
            type="button"
            onClick={() =>
              downloadTextFile(
                `${getDisplayName(contact).toLowerCase().replace(/[^a-z0-9]+/g, '-') || 'contact'}.vcf`,
                exportContactsToVCard([contact]),
                'text/vcard;charset=utf-8',
              )
            }
            className="m3-press h-10 w-10 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
            title="Export vCard"
            aria-label="Export vCard"
          >
            <Download className="h-4.5 w-4.5" />
          </button>
          <button
            type="button"
            onClick={() => setConfirmTrash(true)}
            className="m3-press h-10 w-10 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F9DEDC] hover:text-[#B3261E] dark:hover:bg-[#601410] dark:hover:text-[#F2B8B5] cursor-pointer"
            title="Move to trash"
            aria-label="Move to trash"
          >
            <Trash2 className="h-4.5 w-4.5" />
          </button>
        </div>
      </div>

      {/* Inline trash confirmation */}
      {confirmTrash && (
        <div className="mx-4 sm:mx-6 mb-3 rounded-[20px] bg-[#F9DEDC] dark:bg-[#601410] p-4 flex flex-wrap items-center justify-between gap-3">
          <span className="text-sm text-[#410E0B] dark:text-[#F9DEDC]">
            Move {getDisplayName(contact)} to Trash?
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setConfirmTrash(false)}
              className="h-8 px-4 rounded-full text-xs font-medium text-[#1F1F1F] bg-white/80 cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={() => void onTrash(contact)}
              className="h-8 px-4 rounded-full text-xs font-medium text-white bg-[#B3261E] cursor-pointer"
            >
              Move to trash
            </button>
          </div>
        </div>
      )}

      {/* Centered Expressive Hero (Signature Google Contacts Android M3 Expressive layout) */}
      <div className="px-4 sm:px-6 pt-3 pb-24 md:pb-10 max-w-3xl mx-auto w-full space-y-6">
        <div className="flex flex-col items-center text-center pt-2">
          <Avatar contact={contact} size="hero" shape="squircle" className="shadow-sm" />
          <h1 className="mt-5 text-[28px] sm:text-3xl font-semibold tracking-tight text-[#1F1F1F] dark:text-[#E3E3E3]">
            {getDisplayName(contact)}
          </h1>
          {(contact.jobTitle || contact.organization) && (
            <p className="mt-1 text-sm text-[#444746] dark:text-[#C4C7C5]">
              {[contact.jobTitle, contact.organization].filter(Boolean).join(' · ')}
            </p>
          )}
          {contact.nickname && (
            <p className="mt-0.5 text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              &ldquo;{contact.nickname}&rdquo;
            </p>
          )}
          {contactLabels.length > 0 && (
            <div className="mt-2.5 flex flex-wrap items-center justify-center gap-x-2 gap-y-1 text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              {contactLabels.map((l, idx) => (
                <span key={l.id} className="inline-flex items-center gap-1">
                  {idx > 0 && <span aria-hidden="true">·</span>}
                  {l.isShared && <Users className="h-3 w-3" />}
                  <span>{l.name}</span>
                </span>
              ))}
            </div>
          )}
        </div>

        {/* 4-Tile Expressive Action Bar (Call / Message / Email / Follow-up) */}
        <div className="grid grid-cols-4 gap-2.5 max-w-md mx-auto">
          {primaryPhone ? (
            <a
              href={safeTelHref(primaryPhone)}
              className="m3-press flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]"
            >
              <Phone className="h-5 w-5" />
              <span className="text-[11px] font-semibold">Call</span>
            </a>
          ) : (
            <div className="flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#F0F4F9]/60 text-[#9AA0A6] dark:bg-[#282A2C]/50">
              <Phone className="h-5 w-5" />
              <span className="text-[11px] font-medium">Call</span>
            </div>
          )}

          {primaryPhone ? (
            <a
              href={safeSmsHref(primaryPhone)}
              className="m3-press flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]"
            >
              <MessageSquare className="h-5 w-5" />
              <span className="text-[11px] font-semibold">Text</span>
            </a>
          ) : (
            <div className="flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#F0F4F9]/60 text-[#9AA0A6] dark:bg-[#282A2C]/50">
              <MessageSquare className="h-5 w-5" />
              <span className="text-[11px] font-medium">Text</span>
            </div>
          )}

          {primaryEmail ? (
            <a
              href={safeMailtoHref(primaryEmail)}
              className="m3-press flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]"
            >
              <Mail className="h-5 w-5" />
              <span className="text-[11px] font-semibold">Email</span>
            </a>
          ) : (
            <div className="flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#F0F4F9]/60 text-[#9AA0A6] dark:bg-[#282A2C]/50">
              <Mail className="h-5 w-5" />
              <span className="text-[11px] font-medium">Email</span>
            </div>
          )}

          <button
            type="button"
            onClick={() => setShowReminderForm((v) => !v)}
            className="m3-press flex flex-col items-center justify-center gap-1.5 py-3.5 rounded-[22px] bg-[#F0F4F9] text-[#1F1F1F] dark:bg-[#282A2C] dark:text-[#E3E3E3] cursor-pointer"
          >
            <Bell className="h-5 w-5" />
            <span className="text-[11px] font-semibold">Remind</span>
          </button>
        </div>

        {/* Contact Info Tonal Card */}
        <section className="rounded-[24px] bg-[#F0F4F9] dark:bg-[#282A2C] p-5 space-y-4">
          <h2 className="text-sm font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
            Contact info
          </h2>

          {contact.phones.map((p) => (
            <div key={p.id} className="flex items-center justify-between gap-3">
              <div className="flex items-start gap-3.5 min-w-0">
                <Phone className="h-4.5 w-4.5 mt-0.5 text-[#444746] dark:text-[#C4C7C5] shrink-0" />
                <div className="min-w-0">
                  <a
                    href={safeTelHref(p.value)}
                    className="text-sm font-medium text-[#1F1F1F] dark:text-[#E3E3E3] hover:text-[#0B57D0] dark:hover:text-[#A8C7FA] tabular-nums"
                  >
                    {p.value}
                  </a>
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">{p.label}</div>
                </div>
              </div>
              <a
                href={safeSmsHref(p.value)}
                className="h-9 w-9 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#DDE3EA] dark:hover:bg-[#3A3D40] shrink-0"
                aria-label="Send message"
              >
                <MessageSquare className="h-4 w-4" />
              </a>
            </div>
          ))}

          {contact.emails.map((e) => (
            <div key={e.id} className="flex items-start gap-3.5">
              <Mail className="h-4.5 w-4.5 mt-0.5 text-[#444746] dark:text-[#C4C7C5] shrink-0" />
              <div className="min-w-0">
                <a
                  href={safeMailtoHref(e.value)}
                  className="text-sm font-medium text-[#1F1F1F] dark:text-[#E3E3E3] hover:text-[#0B57D0] dark:hover:text-[#A8C7FA] break-all"
                >
                  {e.value}
                </a>
                <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">{e.label}</div>
              </div>
            </div>
          ))}

          {contact.addresses.map((a) => (
            <div key={a.id} className="flex items-start gap-3.5">
              <MapPin className="h-4.5 w-4.5 mt-0.5 text-[#444746] dark:text-[#C4C7C5] shrink-0" />
              <div className="text-sm">
                <div>{[a.street, a.city, a.region, a.postalCode, a.country].filter(Boolean).join(', ')}</div>
                <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">{a.label}</div>
              </div>
            </div>
          ))}

          {contact.websites.map((w) => {
            const href = safeExternalHref(w.value);
            return (
              <div key={w.id} className="flex items-start gap-3.5">
                <ExternalLink className="h-4.5 w-4.5 mt-0.5 text-[#444746] dark:text-[#C4C7C5] shrink-0" />
                <div className="min-w-0">
                  {href ? (
                    <a
                      href={href}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-sm font-medium text-[#0B57D0] dark:text-[#A8C7FA] hover:underline break-all"
                    >
                      {w.value}
                    </a>
                  ) : (
                    <span className="text-sm break-all">{w.value}</span>
                  )}
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">{w.label}</div>
                </div>
              </div>
            );
          })}

          {contact.phones.length === 0 &&
            contact.emails.length === 0 &&
            contact.addresses.length === 0 &&
            contact.websites.length === 0 && (
              <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                No phone, email, or address added yet.
              </p>
            )}
        </section>

        {/* Significant Dates & Notes */}
        {(contact.birthday || contact.anniversaries.length > 0 || contact.notes) && (
          <section className="rounded-[24px] bg-[#F0F4F9] dark:bg-[#282A2C] p-5 space-y-4">
            <h2 className="text-sm font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
              About {contact.firstName || 'this contact'}
            </h2>

            {contact.birthday && (
              <div className="flex items-start gap-3.5">
                <Cake className="h-4.5 w-4.5 mt-0.5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0" />
                <div className="text-sm">
                  <div className="font-medium tabular-nums">{formatShortDate(contact.birthday)}</div>
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                    Birthday
                    {birthdayDays === 0 ? ' · Today!' : birthdayDays !== null ? ` · In ${birthdayDays} days` : ''}
                    {age !== null && birthdayDays !== null
                      ? ` · Turning ${birthdayDays === 0 ? age : age + (new Date().getMonth() + 1 > Number(contact.birthday.split('-')[1]) ? 1 : 0)}`
                      : ''}
                  </div>
                </div>
              </div>
            )}

            {contact.anniversaries.map((ann) => (
              <div key={ann.id} className="flex items-start gap-3.5">
                <CalendarHeart className="h-4.5 w-4.5 mt-0.5 text-[#146C2E] dark:text-[#6DD58C] shrink-0" />
                <div className="text-sm">
                  <div className="font-medium tabular-nums">{formatShortDate(ann.date)}</div>
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">{ann.label}</div>
                </div>
              </div>
            ))}

            {contact.notes && (
              <div className="flex items-start gap-3.5 pt-2 border-t border-[#E0E3E8] dark:border-[#3A3D40]">
                <StickyNote className="h-4.5 w-4.5 mt-0.5 text-[#444746] dark:text-[#C4C7C5] shrink-0" />
                <p className="text-sm text-[#444746] dark:text-[#C4C7C5] whitespace-pre-wrap leading-relaxed">
                  {contact.notes}
                </p>
              </div>
            )}
          </section>
        )}

        {/* Follow-up Reminders */}
        <section className="rounded-[24px] bg-[#F0F4F9] dark:bg-[#282A2C] p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold">Follow-up reminders</h2>
            <button
              type="button"
              onClick={() => setShowReminderForm((v) => !v)}
              className="h-8 px-3 rounded-full text-xs font-semibold text-[#0B57D0] dark:text-[#A8C7FA] hover:bg-[#D3E3FD]/60 dark:hover:bg-[#3A3D40] flex items-center gap-1 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" />
              Add
            </button>
          </div>

          {showReminderForm && (
            <form onSubmit={(e) => void handleCreateReminder(e)} className="space-y-3">
              <input
                type="text"
                required
                value={reminderTitle}
                onChange={(e) => setReminderTitle(e.target.value)}
                placeholder="e.g. Check in about Q1 proposal"
                className="w-full h-11 rounded-2xl border border-[#C4C7C5] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
              <div className="flex flex-wrap items-center gap-2">
                <input
                  type="date"
                  required
                  value={reminderDate}
                  onChange={(e) => setReminderDate(e.target.value)}
                  className="h-9 rounded-xl border border-[#C4C7C5] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-3 text-xs tabular-nums focus:outline-none"
                />
                <select
                  value={reminderRecurrence}
                  onChange={(e) => setReminderRecurrence(e.target.value as ReminderRecurrence)}
                  className="h-9 rounded-xl border border-[#C4C7C5] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-3 text-xs focus:outline-none"
                >
                  <option value="none">One-time</option>
                  <option value="monthly">Monthly</option>
                  <option value="quarterly">Quarterly</option>
                  <option value="yearly">Yearly</option>
                </select>
                <button
                  type="submit"
                  className="m3-press h-9 px-4 rounded-full bg-[#0B57D0] text-white text-xs font-semibold dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer ml-auto"
                >
                  Save
                </button>
              </div>
            </form>
          )}

          {reminders.length === 0 && !showReminderForm ? (
            <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              No follow-ups scheduled for {contact.firstName || 'this contact'}.
            </p>
          ) : (
            <div className="space-y-2">
              {reminders.map((r) => (
                <div key={r.id} className="flex items-start gap-3 py-1">
                  <button
                    type="button"
                    onClick={() => void onToggleReminder(r)}
                    className={`mt-0.5 h-5 w-5 rounded-full border-2 flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                      r.completed
                        ? 'border-[#146C2E] bg-[#146C2E] text-white dark:border-[#6DD58C] dark:bg-[#6DD58C] dark:text-[#0A3818]'
                        : 'border-[#5E6368] hover:border-[#0B57D0]'
                    }`}
                    aria-label={r.completed ? 'Mark incomplete' : 'Mark complete'}
                  >
                    {r.completed && <Check className="h-3 w-3" />}
                  </button>
                  <div className="min-w-0 flex-1">
                    <div className={`text-sm ${r.completed ? 'line-through text-[#5E6368]' : 'font-medium'}`}>
                      {r.title}
                    </div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                      {formatShortDate(r.dueDate)}
                      {r.recurrence !== 'none' ? ` · ${r.recurrence}` : ''}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Interaction Timeline */}
        <section className="rounded-[24px] bg-[#F0F4F9] dark:bg-[#282A2C] p-5 space-y-4">
          <h2 className="text-sm font-semibold">Interaction timeline</h2>

          <form onSubmit={(e) => void handleLogInteraction(e)} className="space-y-3">
            <div className="flex items-center gap-1 p-1 rounded-full bg-white/75 dark:bg-[#1E1F20]">
              {(['call', 'email', 'message', 'meeting', 'note'] as InteractionType[]).map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => setInteractionType(t)}
                  className={`flex-1 h-8 px-1.5 rounded-full text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    interactionType === t
                      ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                      : 'text-[#5E6368] dark:text-[#9AA0A6]'
                  }`}
                >
                  {INTERACTION_META[t].label}
                </button>
              ))}
            </div>
            <textarea
              rows={2}
              value={interactionSummary}
              onChange={(e) => setInteractionSummary(e.target.value)}
              placeholder={`Log a ${interactionType} note…`}
              className="w-full rounded-2xl border border-[#C4C7C5] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-3.5 py-2.5 text-sm focus:border-[#0B57D0] focus:outline-none resize-none"
            />
            <div className="flex justify-end">
              <button
                type="submit"
                disabled={!interactionSummary.trim()}
                className="m3-press h-9 px-5 rounded-full bg-[#0B57D0] text-white text-xs font-semibold disabled:opacity-45 dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
              >
                Log activity
              </button>
            </div>
          </form>

          {interactions.length === 0 ? (
            <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              No interactions logged yet.
            </p>
          ) : (
            <div className="divide-y divide-[#E0E3E8] dark:divide-[#3A3D40]">
              {interactions.map((item) => (
                <div key={item.id} className="py-3 flex items-start justify-between gap-3 group">
                  <div className="min-w-0">
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                      {INTERACTION_META[item.type].label} · {item.authorName} · {formatRelativeTimestamp(item.occurredAt)}
                    </div>
                    <p className="mt-1 text-sm text-[#1F1F1F] dark:text-[#E3E3E3] leading-relaxed whitespace-pre-wrap">
                      {item.summary}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => void onDeleteInteraction(item.id)}
                    className="opacity-0 group-hover:opacity-100 h-7 w-7 rounded-full flex items-center justify-center text-[#5E6368] hover:text-[#B3261E] shrink-0 transition-opacity cursor-pointer"
                    aria-label="Delete interaction"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
