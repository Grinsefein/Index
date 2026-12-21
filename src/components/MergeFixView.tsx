import {CheckCircle2, Merge, Sparkles, X} from 'lucide-react';
import {useMemo} from 'react';
import {
  buildMergedContact,
  type DuplicateGroup,
  findCleanupSuggestions,
  findDuplicateGroups,
} from '../lib/duplicates.ts';
import {getDisplayName} from '../lib/format.ts';
import type {Contact} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface MergeFixViewProps {
  contacts: Contact[];
  dismissedKeys: string[];
  onMerge: (primaryId: string, duplicateIds: string[], merged: Contact) => Promise<void>;
  onDismiss: (key: string) => Promise<void>;
  onOpenContact: (contact: Contact) => void;
}

export function MergeFixView({
  contacts,
  dismissedKeys,
  onMerge,
  onDismiss,
  onOpenContact,
}: MergeFixViewProps) {
  const duplicateGroups = useMemo(
    () => findDuplicateGroups(contacts, dismissedKeys),
    [contacts, dismissedKeys],
  );
  const suggestions = useMemo(() => findCleanupSuggestions(contacts), [contacts]);

  const handleMergeGroup = async (group: DuplicateGroup) => {
    const [primary, ...others] = group.contacts;
    const merged = buildMergedContact(primary, others);
    await onMerge(
      primary.id,
      others.map((o) => o.id),
      merged,
    );
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-24 md:pb-10 space-y-8">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Merge &amp; fix</h1>
        <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5 tabular-nums">
          {duplicateGroups.length} duplicate group{duplicateGroups.length === 1 ? '' : 's'} · {suggestions.length} cleanup suggestion{suggestions.length === 1 ? '' : 's'}
        </p>
      </div>

      {/* Duplicates */}
      <section className="max-w-4xl space-y-4">
        <h2 className="text-base font-semibold">Duplicate contacts</h2>
        {duplicateGroups.length === 0 ? (
          <div className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-8 flex items-center gap-4">
            <CheckCircle2 className="h-8 w-8 text-[#146C2E] dark:text-[#6DD58C] shrink-0" />
            <div>
              <div className="text-sm font-semibold">No duplicates detected</div>
              <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">
                Every contact has a unique name, phone number, and email address.
              </p>
            </div>
          </div>
        ) : (
          <div className="space-y-4">
            {duplicateGroups.map((group) => {
              const preview = buildMergedContact(group.contacts[0], group.contacts.slice(1));
              return (
                <div
                  key={group.key}
                  className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-5 space-y-4"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                      {group.reason} · {group.contacts.length} entries
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => void onDismiss(group.key)}
                        className="h-9 px-4 rounded-full text-xs font-medium text-[#444746] dark:text-[#C4C7C5] hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] flex items-center gap-1 cursor-pointer"
                      >
                        <X className="h-3.5 w-3.5" />
                        Dismiss
                      </button>
                      <button
                        type="button"
                        onClick={() => void handleMergeGroup(group)}
                        className="h-9 px-5 rounded-full bg-[#0B57D0] text-white text-xs font-medium hover:bg-[#0842A0] dark:bg-[#A8C7FA] dark:text-[#062E6F] flex items-center gap-1.5 cursor-pointer"
                      >
                        <Merge className="h-3.5 w-3.5" />
                        Merge
                      </button>
                    </div>
                  </div>

                  {/* Side-by-side duplicate cards */}
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {group.contacts.map((c) => (
                      <div
                        key={c.id}
                        className="rounded-2xl bg-white dark:bg-[#1E1F20] p-4 flex items-start gap-3"
                      >
                        <Avatar contact={c} size="md" />
                        <div className="min-w-0 flex-1 space-y-0.5 text-xs">
                          <div className="text-sm font-semibold truncate">{getDisplayName(c)}</div>
                          {c.organization && (
                            <div className="text-[#5E6368] dark:text-[#9AA0A6] truncate">
                              {[c.jobTitle, c.organization].filter(Boolean).join(' · ')}
                            </div>
                          )}
                          {c.phones.map((p) => (
                            <div key={p.id} className="tabular-nums text-[#444746] dark:text-[#C4C7C5]">
                              {p.value}
                            </div>
                          ))}
                          {c.emails.map((e) => (
                            <div key={e.id} className="truncate text-[#444746] dark:text-[#C4C7C5]">
                              {e.value}
                            </div>
                          ))}
                        </div>
                      </div>
                    ))}
                  </div>

                  {/* Merged result preview */}
                  <div className="pt-2 border-t border-[#E0E3E8] dark:border-[#2E3033] text-xs text-[#5E6368] dark:text-[#9AA0A6] flex flex-wrap items-center gap-x-2 gap-y-1">
                    <span className="font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
                      Merged result:
                    </span>
                    <span>{getDisplayName(preview)}</span>
                    <span aria-hidden="true">·</span>
                    <span className="tabular-nums">{preview.phones.length} phone{preview.phones.length === 1 ? '' : 's'}</span>
                    <span aria-hidden="true">·</span>
                    <span className="tabular-nums">{preview.emails.length} email{preview.emails.length === 1 ? '' : 's'}</span>
                    {preview.birthday && (
                      <>
                        <span aria-hidden="true">·</span>
                        <span>Birthday kept</span>
                      </>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Cleanup Suggestions */}
      <section className="max-w-4xl space-y-4">
        <h2 className="text-base font-semibold">Smart cleanup suggestions</h2>
        {suggestions.length === 0 ? (
          <div className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 flex items-center gap-3 text-sm text-[#5E6368] dark:text-[#9AA0A6]">
            <Sparkles className="h-5 w-5 text-[#146C2E] dark:text-[#6DD58C] shrink-0" />
            All contacts have both a phone number and an email address.
          </div>
        ) : (
          <div className="divide-y divide-[#E0E3E8] dark:divide-[#2E3033] rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] px-4">
            {suggestions.map((s) => (
              <div
                key={s.id}
                onClick={() => onOpenContact(s.contact)}
                className="py-3.5 flex items-center justify-between gap-4 cursor-pointer hover:opacity-80 transition-opacity"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <Avatar contact={s.contact} size="md" />
                  <div className="min-w-0">
                    <div className="text-sm font-semibold truncate">{getDisplayName(s.contact)}</div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                      {s.issue} · {s.recommendation}
                    </div>
                  </div>
                </div>
                <span className="text-xs font-medium text-[#0B57D0] dark:text-[#A8C7FA] shrink-0">
                  Open
                </span>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
