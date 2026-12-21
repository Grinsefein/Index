import {Lock, Plus, Trash2, Users} from 'lucide-react';
import {type FormEvent, useState} from 'react';
import type {Contact, ContactLabel, PublicUser} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

const LABEL_COLORS = ['#0B57D0', '#146C2E', '#B06000', '#6D28D9', '#BE185D', '#0F766E'];

interface LabelsViewProps {
  currentUser: PublicUser;
  members: PublicUser[];
  labels: ContactLabel[];
  contacts: Contact[];
  onCreateLabel: (payload: {
    name: string;
    color: string;
    isShared: boolean;
    memberIds: string[];
  }) => Promise<void>;
  onUpdateLabel: (id: string, payload: Partial<ContactLabel>) => Promise<void>;
  onDeleteLabel: (id: string) => Promise<void>;
  onOpenLabelContacts: (labelId: string) => void;
}

export function LabelsView({
  currentUser,
  members,
  labels,
  contacts,
  onCreateLabel,
  onUpdateLabel,
  onDeleteLabel,
  onOpenLabelContacts,
}: LabelsViewProps) {
  const [name, setName] = useState('');
  const [color, setColor] = useState('#0B57D0');
  const [isShared, setIsShared] = useState(true);
  const [selectedMembers, setSelectedMembers] = useState<string[]>([currentUser.id]);

  const activeContacts = contacts.filter((c) => !c.trashedAt);

  const toggleMember = (id: string) => {
    if (id === currentUser.id) return;
    setSelectedMembers((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await onCreateLabel({
      name: name.trim(),
      color,
      isShared,
      memberIds: isShared ? selectedMembers : [currentUser.id],
    });
    setName('');
  };

  const toggleLabelMember = async (label: ContactLabel, memberId: string) => {
    if (memberId === label.ownerId) return;
    const next = label.memberIds.includes(memberId)
      ? label.memberIds.filter((x) => x !== memberId)
      : [...label.memberIds, memberId];
    await onUpdateLabel(label.id, {memberIds: next, isShared: true});
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-24 md:pb-10 space-y-8">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Labels &amp; shared groups</h1>
        <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">
          Keep personal lists private or share household and team directories with local workspace members.
        </p>
      </div>

      {/* Create Label Form */}
      <form
        onSubmit={(e) => void handleCreate(e)}
        className="max-w-2xl rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 space-y-4"
      >
        <h2 className="text-base font-semibold">Create new label</h2>
        <div className="flex flex-col sm:flex-row gap-3">
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Label name (e.g. Household, Engineering)"
            className="flex-1 h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
          />
          <button
            type="submit"
            className="h-11 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-medium flex items-center justify-center gap-2 hover:bg-[#0842A0] dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer shrink-0"
          >
            <Plus className="h-4 w-4" />
            Create
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-4">
          <div className="flex items-center gap-1.5">
            {LABEL_COLORS.map((c) => (
              <button
                key={c}
                type="button"
                onClick={() => setColor(c)}
                className={`h-6 w-6 rounded-full cursor-pointer ${color === c ? 'ring-2 ring-offset-2 ring-[#0B57D0]' : ''}`}
                style={{backgroundColor: c}}
                aria-label={`Select color ${c}`}
              />
            ))}
          </div>

          <label className="flex items-center gap-2 text-sm cursor-pointer select-none">
            <input
              type="checkbox"
              checked={isShared}
              onChange={(e) => setIsShared(e.target.checked)}
              className="h-4 w-4 accent-[#0B57D0]"
            />
            Share with workspace members
          </label>
        </div>

        {isShared && members.length > 1 && (
          <div className="flex flex-wrap gap-2 pt-1">
            {members.map((m) => {
              const active = selectedMembers.includes(m.id) || m.id === currentUser.id;
              return (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => toggleMember(m.id)}
                  className={`h-9 px-3 rounded-full text-xs font-medium flex items-center gap-2 transition-colors cursor-pointer ${
                    active
                      ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                      : 'bg-white dark:bg-[#282A2C] text-[#444746] dark:text-[#C4C7C5]'
                  }`}
                >
                  <Avatar name={m.name} color={m.avatarColor} size="xs" />
                  <span>{m.id === currentUser.id ? `${m.name} (you)` : m.name}</span>
                </button>
              );
            })}
          </div>
        )}
      </form>

      {/* Existing Labels */}
      <div className="max-w-3xl space-y-3">
        {labels.length === 0 ? (
          <p className="text-sm text-[#5E6368] dark:text-[#9AA0A6]">No labels created yet.</p>
        ) : (
          labels.map((label) => {
            const count = activeContacts.filter((c) => c.labelIds.includes(label.id)).length;
            const canEdit = label.ownerId === currentUser.id || currentUser.role === 'admin';
            return (
              <div
                key={label.id}
                className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-5 space-y-4"
              >
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => onOpenLabelContacts(label.id)}
                    className="flex items-center gap-3 text-left cursor-pointer"
                  >
                    <span
                      className="h-4 w-4 rounded-full shrink-0"
                      style={{backgroundColor: label.color}}
                    />
                    <div>
                      <div className="text-base font-semibold hover:text-[#0B57D0] dark:hover:text-[#A8C7FA]">
                        {label.name}
                      </div>
                      <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] flex items-center gap-1.5 tabular-nums">
                        {label.isShared ? (
                          <Users className="h-3.5 w-3.5" />
                        ) : (
                          <Lock className="h-3.5 w-3.5" />
                        )}
                        <span>
                          {count} contact{count === 1 ? '' : 's'} ·{' '}
                          {label.isShared ? `Shared (${label.memberIds.length})` : 'Private'}
                        </span>
                      </div>
                    </div>
                  </button>

                  {canEdit && (
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => void onUpdateLabel(label.id, {isShared: !label.isShared})}
                        className="h-8 px-3.5 rounded-full bg-white dark:bg-[#282A2C] text-xs font-medium hover:bg-[#E9EEF6] cursor-pointer"
                      >
                        {label.isShared ? 'Make private' : 'Share'}
                      </button>
                      <button
                        type="button"
                        onClick={() => void onDeleteLabel(label.id)}
                        className="h-8 w-8 rounded-full flex items-center justify-center text-[#5E6368] hover:text-[#B3261E] hover:bg-[#FCE8E6] dark:hover:bg-[#601410] cursor-pointer"
                        aria-label={`Delete ${label.name}`}
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  )}
                </div>

                {label.isShared && canEdit && members.length > 1 && (
                  <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-[#E0E3E8] dark:border-[#2E3033]">
                    <span className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mr-1">Access:</span>
                    {members.map((m) => {
                      const has = label.memberIds.includes(m.id);
                      const isOwner = m.id === label.ownerId;
                      return (
                        <button
                          key={m.id}
                          type="button"
                          disabled={isOwner}
                          onClick={() => void toggleLabelMember(label, m.id)}
                          className={`h-8 px-3 rounded-full text-xs font-medium flex items-center gap-1.5 transition-colors ${
                            isOwner ? 'opacity-80 cursor-default' : 'cursor-pointer'
                          } ${
                            has
                              ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                              : 'bg-white dark:bg-[#282A2C] text-[#5E6368] dark:text-[#9AA0A6]'
                          }`}
                        >
                          <Avatar name={m.name} color={m.avatarColor} size="xs" />
                          <span>{m.name}</span>
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
