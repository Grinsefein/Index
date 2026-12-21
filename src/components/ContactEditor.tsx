import {Plus, Trash2, X} from 'lucide-react';
import {type FormEvent, useState} from 'react';
import type {Contact, ContactLabel, LabeledValue} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

const COLOR_SWATCHES = ['#0B57D0', '#0F766E', '#146C2E', '#B06000', '#6D28D9', '#BE185D', '#0369A1', '#374151'];

interface ContactEditorProps {
  initial?: Contact | null;
  labels: ContactLabel[];
  defaultLabelId?: string;
  onClose: () => void;
  onSave: (payload: Partial<Contact>, existingId?: string) => Promise<void>;
}

function makeLocalId(): string {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
}

export function ContactEditor({initial, labels, defaultLabelId, onClose, onSave}: ContactEditorProps) {
  const [firstName, setFirstName] = useState(initial?.firstName ?? '');
  const [lastName, setLastName] = useState(initial?.lastName ?? '');
  const [nickname, setNickname] = useState(initial?.nickname ?? '');
  const [organization, setOrganization] = useState(initial?.organization ?? '');
  const [jobTitle, setJobTitle] = useState(initial?.jobTitle ?? '');
  const [birthday, setBirthday] = useState(initial?.birthday ?? '');
  const [anniversaryDate, setAnniversaryDate] = useState(initial?.anniversaries?.[0]?.date ?? '');
  const [anniversaryLabel, setAnniversaryLabel] = useState(initial?.anniversaries?.[0]?.label ?? 'Anniversary');
  const [notes, setNotes] = useState(initial?.notes ?? '');
  const [avatarColor, setAvatarColor] = useState(initial?.avatarColor ?? '#0B57D0');
  const [starred, setStarred] = useState(initial?.starred ?? false);
  const [labelIds, setLabelIds] = useState<string[]>(
    initial?.labelIds ?? (defaultLabelId ? [defaultLabelId] : []),
  );
  const [phones, setPhones] = useState<LabeledValue[]>(
    initial?.phones?.length ? initial.phones : [{id: makeLocalId(), label: 'Mobile', value: ''}],
  );
  const [emails, setEmails] = useState<LabeledValue[]>(
    initial?.emails?.length ? initial.emails : [{id: makeLocalId(), label: 'Work', value: ''}],
  );
  const [street, setStreet] = useState(initial?.addresses?.[0]?.street ?? '');
  const [city, setCity] = useState(initial?.addresses?.[0]?.city ?? '');
  const [postalCode, setPostalCode] = useState(initial?.addresses?.[0]?.postalCode ?? '');
  const [country, setCountry] = useState(initial?.addresses?.[0]?.country ?? '');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const toggleLabel = (id: string) => {
    setLabelIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const cleanPhones = phones.filter((p) => p.value.trim().length > 0);
    const cleanEmails = emails.filter((em) => em.value.trim().length > 0);
    if (!firstName.trim() && !lastName.trim() && !organization.trim() && cleanPhones.length === 0 && cleanEmails.length === 0) {
      setError('Enter at least a name, organization, phone number, or email.');
      return;
    }

    setSaving(true);
    setError(null);
    try {
      await onSave(
        {
          firstName: firstName.trim(),
          lastName: lastName.trim(),
          nickname: nickname.trim(),
          organization: organization.trim(),
          jobTitle: jobTitle.trim(),
          phones: cleanPhones,
          emails: cleanEmails,
          addresses:
            street.trim() || city.trim() || postalCode.trim() || country.trim()
              ? [
                  {
                    id: initial?.addresses?.[0]?.id ?? makeLocalId(),
                    label: initial?.addresses?.[0]?.label ?? 'Home',
                    street: street.trim(),
                    city: city.trim(),
                    region: initial?.addresses?.[0]?.region ?? '',
                    postalCode: postalCode.trim(),
                    country: country.trim(),
                  },
                ]
              : [],
          websites: initial?.websites ?? [],
          birthday: birthday.trim(),
          anniversaries: anniversaryDate.trim()
            ? [
                {
                  id: initial?.anniversaries?.[0]?.id ?? makeLocalId(),
                  label: anniversaryLabel.trim() || 'Anniversary',
                  date: anniversaryDate.trim(),
                },
              ]
            : [],
          notes: notes.trim(),
          labelIds,
          starred,
          avatarColor,
          photoUrl: initial?.photoUrl ?? '',
        },
        initial?.id,
      );
      onClose();
    } catch {
      setError('Failed to save contact. Please check your details and try again.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4"
      onClick={onClose}
    >
      <form
        onSubmit={(e) => void handleSubmit(e)}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-2xl rounded-t-[28px] sm:rounded-[28px] bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-xl max-h-[92vh] flex flex-col overflow-hidden"
      >
        <div className="sm:hidden w-10 h-1.5 rounded-full bg-[#C7CCD4] dark:bg-[#444746] mx-auto mt-3" />

        <div className="flex items-center justify-between px-6 pt-5 pb-4 border-b border-[#E0E3E8] dark:border-[#2E3033]">
          <h2 className="text-xl font-bold tracking-tight">
            {initial ? 'Edit contact' : 'Create contact'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="h-10 w-10 rounded-full flex items-center justify-center hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Close"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto px-6 py-5 space-y-6">
          {/* Avatar preview & color picker */}
          <div className="flex items-center gap-5">
            <Avatar
              name={`${firstName} ${lastName}`.trim() || organization || '?'}
              color={avatarColor}
              photoUrl={initial?.photoUrl}
              size="lg"
            />
            <div className="space-y-2">
              <div className="text-xs font-medium text-[#5E6368] dark:text-[#9AA0A6]">Avatar accent</div>
              <div className="flex flex-wrap items-center gap-2">
                {COLOR_SWATCHES.map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setAvatarColor(c)}
                    className={`h-7 w-7 rounded-full cursor-pointer transition-transform ${
                      avatarColor === c ? 'ring-2 ring-offset-2 ring-[#0B57D0] scale-110' : ''
                    }`}
                    style={{backgroundColor: c}}
                    aria-label={`Set color ${c}`}
                  />
                ))}
              </div>
            </div>
          </div>

          {/* Name */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">First name</label>
              <input
                type="text"
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Last name</label>
              <input
                type="text"
                value={lastName}
                onChange={(e) => setLastName(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Organization</label>
              <input
                type="text"
                value={organization}
                onChange={(e) => setOrganization(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Job title</label>
              <input
                type="text"
                value={jobTitle}
                onChange={(e) => setJobTitle(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Nickname</label>
              <input
                type="text"
                value={nickname}
                onChange={(e) => setNickname(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
          </div>

          {/* Phones */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">Phone numbers</span>
              <button
                type="button"
                onClick={() => setPhones((prev) => [...prev, {id: makeLocalId(), label: 'Work', value: ''}])}
                className="text-xs font-medium text-[#0B57D0] dark:text-[#A8C7FA] flex items-center gap-1 cursor-pointer"
              >
                <Plus className="h-3.5 w-3.5" /> Add phone
              </button>
            </div>
            {phones.map((p, idx) => (
              <div key={p.id} className="flex items-center gap-2">
                <input
                  type="tel"
                  value={p.value}
                  onChange={(e) =>
                    setPhones((prev) => prev.map((x, i) => (i === idx ? {...x, value: e.target.value} : x)))
                  }
                  placeholder="+1 555 0100"
                  className="flex-1 h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm tabular-nums focus:border-[#0B57D0] focus:outline-none"
                />
                <select
                  value={p.label}
                  onChange={(e) =>
                    setPhones((prev) => prev.map((x, i) => (i === idx ? {...x, label: e.target.value} : x)))
                  }
                  className="h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-3 text-xs focus:outline-none"
                >
                  <option value="Mobile">Mobile</option>
                  <option value="Work">Work</option>
                  <option value="Home">Home</option>
                  <option value="Other">Other</option>
                </select>
                {phones.length > 1 && (
                  <button
                    type="button"
                    onClick={() => setPhones((prev) => prev.filter((_, i) => i !== idx))}
                    className="h-10 w-10 rounded-full flex items-center justify-center text-[#5E6368] hover:text-[#B3261E] cursor-pointer"
                    aria-label="Remove phone"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                )}
              </div>
            ))}
          </div>

          {/* Emails */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">Email addresses</span>
              <button
                type="button"
                onClick={() => setEmails((prev) => [...prev, {id: makeLocalId(), label: 'Home', value: ''}])}
                className="text-xs font-medium text-[#0B57D0] dark:text-[#A8C7FA] flex items-center gap-1 cursor-pointer"
              >
                <Plus className="h-3.5 w-3.5" /> Add email
              </button>
            </div>
            {emails.map((em, idx) => (
              <div key={em.id} className="flex items-center gap-2">
                <input
                  type="email"
                  value={em.value}
                  onChange={(e) =>
                    setEmails((prev) => prev.map((x, i) => (i === idx ? {...x, value: e.target.value} : x)))
                  }
                  placeholder="name@example.com"
                  className="flex-1 h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
                />
                <select
                  value={em.label}
                  onChange={(e) =>
                    setEmails((prev) => prev.map((x, i) => (i === idx ? {...x, label: e.target.value} : x)))
                  }
                  className="h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-3 text-xs focus:outline-none"
                >
                  <option value="Work">Work</option>
                  <option value="Home">Home</option>
                  <option value="Personal">Personal</option>
                  <option value="Other">Other</option>
                </select>
                {emails.length > 1 && (
                  <button
                    type="button"
                    onClick={() => setEmails((prev) => prev.filter((_, i) => i !== idx))}
                    className="h-10 w-10 rounded-full flex items-center justify-center text-[#5E6368] hover:text-[#B3261E] cursor-pointer"
                    aria-label="Remove email"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                )}
              </div>
            ))}
          </div>

          {/* Dates: Birthday & Anniversary */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Birthday</label>
              <input
                type="date"
                value={birthday.startsWith('--') ? '' : birthday}
                onChange={(e) => setBirthday(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-3 text-sm tabular-nums focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Milestone date</label>
              <input
                type="date"
                value={anniversaryDate.startsWith('--') ? '' : anniversaryDate}
                onChange={(e) => setAnniversaryDate(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-3 text-sm tabular-nums focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Milestone label</label>
              <input
                type="text"
                value={anniversaryLabel}
                onChange={(e) => setAnniversaryLabel(e.target.value)}
                placeholder="Wedding, Work…"
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
          </div>

          {/* Address */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Street address</label>
              <input
                type="text"
                value={street}
                onChange={(e) => setStreet(e.target.value)}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
            <input
              type="text"
              value={city}
              onChange={(e) => setCity(e.target.value)}
              placeholder="City"
              className="h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={postalCode}
                onChange={(e) => setPostalCode(e.target.value)}
                placeholder="Postal code"
                className="h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-3 text-sm tabular-nums focus:border-[#0B57D0] focus:outline-none"
              />
              <input
                type="text"
                value={country}
                onChange={(e) => setCountry(e.target.value)}
                placeholder="Country"
                className="h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-3 text-sm focus:border-[#0B57D0] focus:outline-none"
              />
            </div>
          </div>

          {/* Labels selector (interactive buttons) */}
          {labels.length > 0 && (
            <div className="space-y-2">
              <span className="text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">Labels</span>
              <div className="flex flex-wrap gap-2">
                {labels.map((l) => {
                  const active = labelIds.includes(l.id);
                  return (
                    <button
                      key={l.id}
                      type="button"
                      onClick={() => toggleLabel(l.id)}
                      className={`h-9 px-4 rounded-full text-xs font-medium transition-colors cursor-pointer ${
                        active
                          ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                          : 'bg-[#F1F5FB] text-[#444746] dark:bg-[#282A2C] dark:text-[#C4C7C5] hover:bg-[#E2E8F0]'
                      }`}
                    >
                      {l.name}
                      {l.isShared ? ' (Shared)' : ''}
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* Notes */}
          <div>
            <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1">Notes</label>
            <textarea
              rows={3}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Preferences, how you met, or upcoming topics…"
              className="w-full rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 py-3 text-sm focus:border-[#0B57D0] focus:outline-none resize-none"
            />
          </div>

          <label className="flex items-center gap-2.5 cursor-pointer select-none">
            <input
              type="checkbox"
              checked={starred}
              onChange={(e) => setStarred(e.target.checked)}
              className="h-4 w-4 accent-[#0B57D0]"
            />
            <span className="text-sm text-[#444746] dark:text-[#C4C7C5]">Pin to Favorites</span>
          </label>

          {error && (
            <div className="rounded-2xl bg-[#FCE8E6] dark:bg-[#601410] px-4 py-3 text-sm text-[#B3261E] dark:text-[#F2B8B5]">
              {error}
            </div>
          )}
        </div>

        <div className="px-6 py-4 pb-safe border-t border-[#E0E3E8] dark:border-[#2E3033] flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            className="h-10 px-5 rounded-full text-sm font-medium text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={saving}
            className="h-10 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-medium hover:bg-[#0842A0] disabled:opacity-50 dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
          >
            {saving ? 'Saving…' : 'Save contact'}
          </button>
        </div>
      </form>
    </div>
  );
}
