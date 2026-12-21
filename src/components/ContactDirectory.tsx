import {
  Cake,
  MessageSquare,
  MoreVertical,
  Plus,
  Printer,
  Star,
  Tag,
  Trash2,
  Upload,
  Users,
  X,
} from 'lucide-react';
import {useMemo, useRef, useState} from 'react';
import {
  daysUntilNextOccurrence,
  formatShortDate,
  getDisplayName,
  safeSmsHref,
} from '../lib/format.ts';
import type {Contact, ContactLabel} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';
import {SwipeContactRow} from './SwipeContactRow.tsx';

interface ContactDirectoryProps {
  title: string;
  subtitle?: string;
  contacts: Contact[];
  labels: ContactLabel[];
  searchQuery: string;
  activeLabel?: ContactLabel | null;
  selectedContactId?: string | null;
  compact?: boolean;
  showHighlights?: boolean;
  onOpenContact: (contact: Contact) => void;
  onCreateContact: () => void;
  onToggleStar: (contact: Contact) => void;
  onBulkAction: (ids: string[], action: 'star' | 'trash' | 'addLabel', labelId?: string) => Promise<void>;
  onOpenImportExport: (tab: 'import' | 'export') => void;
  onOpenCalendar?: () => void;
  onNotify: (msg: string) => void;
}

type SortKey = 'firstName' | 'lastName' | 'updatedAt';

export function ContactDirectory({
  title,
  subtitle,
  contacts,
  labels,
  searchQuery,
  activeLabel,
  selectedContactId = null,
  compact = false,
  showHighlights = true,
  onOpenContact,
  onCreateContact,
  onToggleStar,
  onBulkAction,
  onOpenImportExport,
  onOpenCalendar,
  onNotify,
}: ContactDirectoryProps) {
  const [sortBy, setSortBy] = useState<SortKey>('firstName');
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());
  const [showLabelMenu, setShowLabelMenu] = useState(false);
  const [showMoreMenu, setShowMoreMenu] = useState(false);
  const scrollRef = useRef<HTMLDivElement | null>(null);

  const sorted = useMemo(() => {
    const list = [...contacts];
    list.sort((a, b) => {
      if (sortBy === 'updatedAt') {
        return new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime();
      }
      if (sortBy === 'lastName') {
        const av = `${a.lastName} ${a.firstName}`.trim().toLowerCase();
        const bv = `${b.lastName} ${b.firstName}`.trim().toLowerCase();
        return av.localeCompare(bv);
      }
      return getDisplayName(a).toLowerCase().localeCompare(getDisplayName(b).toLowerCase());
    });
    return list;
  }, [contacts, sortBy]);

  // Alphabetical grouped sections (authentic Google Contacts Android M3 Expressive pattern)
  const grouped = useMemo(() => {
    if (sortBy === 'updatedAt') {
      return sorted.length > 0 ? [{letter: 'Recent', items: sorted}] : [];
    }
    const map = new Map<string, Contact[]>();
    for (const c of sorted) {
      const basis =
        sortBy === 'lastName' && c.lastName.trim()
          ? c.lastName.trim()
          : getDisplayName(c);
      const firstChar = basis.charAt(0).toUpperCase();
      const letter = /^[A-Z]$/.test(firstChar) ? firstChar : '#';
      const list = map.get(letter) ?? [];
      list.push(c);
      map.set(letter, list);
    }
    return Array.from(map.entries())
      .sort(([a], [b]) => {
        if (a === '#') return 1;
        if (b === '#') return -1;
        return a.localeCompare(b);
      })
      .map(([letter, items]) => ({letter, items}));
  }, [sortBy, sorted]);

  const favorites = useMemo(
    () => contacts.filter((c) => c.starred).slice(0, 10),
    [contacts],
  );

  const soonBirthday = useMemo(() => {
    if (!showHighlights || searchQuery) return null;
    const candidates = contacts
      .filter((c) => Boolean(c.birthday))
      .map((c) => ({contact: c, days: daysUntilNextOccurrence(c.birthday) ?? 999}))
      .filter((x) => x.days <= 7)
      .sort((a, b) => a.days - b.days);
    return candidates[0] ?? null;
  }, [contacts, searchQuery, showHighlights]);

  const toggleSelect = (id: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleBulk = async (action: 'star' | 'trash' | 'addLabel', labelId?: string) => {
    const ids = Array.from(selectedIds);
    if (ids.length === 0) return;
    await onBulkAction(ids, action, labelId);
    setSelectedIds(new Set());
    setShowLabelMenu(false);
  };

  const jumpToLetter = (letter: string) => {
    const el = scrollRef.current?.querySelector(`[data-alpha="${letter}"]`);
    if (el) {
      el.scrollIntoView({behavior: 'smooth', block: 'start'});
    }
  };

  const selectionMode = selectedIds.size > 0;
  const showScrubber = !selectionMode && sortBy !== 'updatedAt' && grouped.length >= 3;

  return (
    <div className="relative flex flex-col h-full">
      {/* Header row — matches Google Contacts Web screenshot: "Contacts (12)" */}
      <div className="flex items-center justify-between gap-3 px-4 sm:px-6 pt-5 pb-3 shrink-0">
        <div className="min-w-0">
          <div className="flex items-baseline gap-2">
            <h1
              className={`${
                compact ? 'text-xl font-medium' : 'text-[22px] sm:text-[24px] font-normal'
              } leading-tight text-[#1F1F1F] dark:text-[#E3E3E3] truncate`}
            >
              {title}
            </h1>
            <span className="text-[14px] text-[#444746] dark:text-[#9AA0A6] tabular-nums shrink-0">
              ({sorted.length})
            </span>
          </div>
          {(subtitle || activeLabel?.isShared) && (
            <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5 flex items-center gap-1.5">
              {activeLabel?.isShared && <Users className="h-3.5 w-3.5 shrink-0" />}
              <span>
                {activeLabel?.isShared
                  ? `Shared label · ${activeLabel.memberIds.length} member${activeLabel.memberIds.length === 1 ? '' : 's'}`
                  : subtitle}
              </span>
            </p>
          )}
        </div>

        {/* Sort selector visible on mobile / compact list; desktop uses the Google Contacts ⋮ toolbar */}
        <div className={`${compact ? 'flex' : 'flex md:hidden'} items-center gap-1.5 shrink-0`}>
          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value as SortKey)}
            aria-label="Sort contacts"
            className="h-9 rounded-full bg-[#F0F4F9] dark:bg-[#282A2C] px-3.5 text-xs font-medium text-[#444746] dark:text-[#E3E3E3] focus:outline-none cursor-pointer"
          >
            <option value="firstName">First name</option>
            <option value="lastName">Last name</option>
            <option value="updatedAt">Recent</option>
          </select>
        </div>
      </div>

      {/* Bulk selection bar */}
      {selectionMode && (
        <div className="mx-4 sm:mx-6 mb-2 flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#C2E7FF] dark:bg-[#004A77] px-4 py-2 text-sm text-[#001D35] dark:text-[#C2E7FF]">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSelectedIds(new Set())}
              className="h-8 w-8 rounded-full hover:bg-black/10 flex items-center justify-center cursor-pointer"
              aria-label="Clear selection"
            >
              <X className="h-4 w-4" />
            </button>
            <span className="font-semibold tabular-nums">{selectedIds.size} selected</span>
          </div>
          <div className="flex items-center gap-1 relative">
            <button
              type="button"
              onClick={() => void handleBulk('star')}
              className="h-8 px-3 rounded-full hover:bg-black/10 flex items-center gap-1.5 text-xs font-medium cursor-pointer"
            >
              <Star className="h-3.5 w-3.5" />
              Star
            </button>
            <button
              type="button"
              onClick={() => setShowLabelMenu((v) => !v)}
              className="h-8 px-3 rounded-full hover:bg-black/10 flex items-center gap-1.5 text-xs font-medium cursor-pointer"
            >
              <Tag className="h-3.5 w-3.5" />
              Label
            </button>
            <button
              type="button"
              onClick={() => void handleBulk('trash')}
              className="h-8 px-3 rounded-full hover:bg-black/10 flex items-center gap-1.5 text-xs font-medium text-[#B3261E] dark:text-[#F2B8B5] cursor-pointer"
            >
              <Trash2 className="h-3.5 w-3.5" />
              Trash
            </button>
            {showLabelMenu && (
              <div className="absolute right-0 top-10 z-20 w-48 rounded-2xl bg-white dark:bg-[#282A2C] shadow-lg border border-[#E0E3E8] dark:border-[#3A3D40] py-1.5">
                {labels.length === 0 ? (
                  <div className="px-3 py-2 text-xs text-[#5E6368]">No labels yet</div>
                ) : (
                  labels.map((l) => (
                    <button
                      key={l.id}
                      type="button"
                      onClick={() => void handleBulk('addLabel', l.id)}
                      className="w-full px-3 py-2 text-left text-xs font-medium text-[#1F1F1F] dark:text-[#E3E3E3] hover:bg-[#F1F5FB] dark:hover:bg-[#333537] cursor-pointer"
                    >
                      {l.name}
                    </button>
                  ))
                )}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Authentic Google Contacts Web Table Header Row (Desktop only, full-width mode) */}
      {!compact && sorted.length > 0 && (
        <div className="hidden md:grid grid-cols-12 items-center gap-4 mx-6 pb-2.5 border-b border-[#E1E3E1] dark:border-[#2E3033] text-[14px] font-medium text-[#444746] dark:text-[#C4C7C5] shrink-0">
          <div className="col-span-3 lg:col-span-4 pl-2">Name</div>
          <div className="col-span-3">Email</div>
          <div className="col-span-2">Phone number</div>
          <div className="col-span-4 lg:col-span-3 flex items-center justify-between gap-2">
            <span className="truncate">Job title &amp; company</span>
            <div className="relative flex items-center gap-0.5 shrink-0 print-hidden">
              <button
                type="button"
                onClick={() => window.print()}
                className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
                title="Print"
                aria-label="Print contacts"
              >
                <Printer className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => onOpenImportExport('export')}
                className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
                title="Export"
                aria-label="Export contacts"
              >
                <Upload className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => setShowMoreMenu((v) => !v)}
                className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] dark:text-[#C4C7C5] hover:bg-[#F0F4F9] dark:hover:bg-[#282A2C] cursor-pointer"
                title="More actions"
                aria-label="More actions"
              >
                <MoreVertical className="h-4 w-4" />
              </button>

              {showMoreMenu && (
                <>
                  <div
                    className="fixed inset-0 z-20"
                    onClick={() => setShowMoreMenu(false)}
                    aria-hidden="true"
                  />
                  <div className="absolute right-0 top-9 z-30 w-48 rounded-xl bg-white dark:bg-[#282A2C] shadow-lg border border-[#E0E3E8] dark:border-[#3A3D40] py-1.5 text-[13px] font-normal text-[#1F1F1F] dark:text-[#E3E3E3]">
                    <div className="px-3 py-1 text-[11px] font-medium text-[#5E6368] dark:text-[#9AA0A6]">
                      Sort by
                    </div>
                    {([
                      ['firstName', 'First name'],
                      ['lastName', 'Last name'],
                      ['updatedAt', 'Recently updated'],
                    ] as const).map(([key, label]) => (
                      <button
                        key={key}
                        type="button"
                        onClick={() => {
                          setSortBy(key);
                          setShowMoreMenu(false);
                        }}
                        className={`w-full px-3 py-1.5 text-left hover:bg-[#F0F4F9] dark:hover:bg-[#333537] cursor-pointer ${
                          sortBy === key ? 'font-semibold text-[#0B57D0] dark:text-[#A8C7FA]' : ''
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                    <div className="my-1 border-t border-[#E1E3E1] dark:border-[#3A3D40]" />
                    <button
                      type="button"
                      onClick={() => {
                        setShowMoreMenu(false);
                        onOpenImportExport('import');
                      }}
                      className="w-full px-3 py-1.5 text-left hover:bg-[#F0F4F9] dark:hover:bg-[#333537] cursor-pointer"
                    >
                      Import (.vcf / .csv)
                    </button>
                  </div>
                </>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Scrollable Directory Content */}
      <div
        ref={scrollRef}
        className={`flex-1 overflow-y-auto px-3 sm:px-5 ${showScrubber ? 'pr-8 sm:pr-10 md:pr-5' : ''} pb-28 md:pb-8 pt-2 md:pt-3`}
      >
        {/* Mobile Expressive Birthday Highlight Banner (hidden on desktop where right sidebar card handles birthdays) */}
        {soonBirthday && !compact && (
          <div className="md:hidden mb-4 rounded-[24px] bg-[#D3E3FD] dark:bg-[#0842A0]/60 p-4 flex flex-wrap items-center justify-between gap-3">
            <button
              type="button"
              onClick={() => onOpenContact(soonBirthday.contact)}
              className="flex items-center gap-3.5 text-left min-w-0 flex-1 cursor-pointer"
            >
              <Avatar contact={soonBirthday.contact} size="lg" shape="squircle" />
              <div className="min-w-0">
                <div className="text-xs font-semibold text-[#041E49] dark:text-[#D3E3FD] flex items-center gap-1.5">
                  <Cake className="h-3.5 w-3.5" />
                  <span>
                    {soonBirthday.days === 0
                      ? 'Birthday today'
                      : soonBirthday.days === 1
                        ? 'Birthday tomorrow'
                        : `Birthday in ${soonBirthday.days} days`}
                  </span>
                </div>
                <div className="text-base font-bold text-[#041E49] dark:text-white truncate mt-0.5">
                  {getDisplayName(soonBirthday.contact)}
                </div>
                <div className="text-xs text-[#041E49]/75 dark:text-[#D3E3FD]/80 tabular-nums">
                  {formatShortDate(soonBirthday.contact.birthday)}
                </div>
              </div>
            </button>
            <div className="flex items-center gap-2 shrink-0">
              {soonBirthday.contact.phones[0]?.value && (
                <a
                  href={safeSmsHref(
                    soonBirthday.contact.phones[0].value,
                    `Happy birthday, ${soonBirthday.contact.firstName || getDisplayName(soonBirthday.contact)}!`,
                  )}
                  className="m3-press h-10 px-4 rounded-full bg-[#0B57D0] text-white dark:bg-[#A8C7FA] dark:text-[#062E6F] text-xs font-semibold flex items-center gap-1.5"
                >
                  <MessageSquare className="h-3.5 w-3.5" />
                  Send wish
                </a>
              )}
              {onOpenCalendar && (
                <button
                  type="button"
                  onClick={onOpenCalendar}
                  className="m3-press h-10 px-3.5 rounded-full bg-white/75 dark:bg-white/10 text-[#041E49] dark:text-[#D3E3FD] text-xs font-semibold cursor-pointer"
                >
                  Calendar
                </button>
              )}
            </div>
          </div>
        )}

        {/* Mobile Horizontal Favorites Quick-Dial Carousel (authentic Google Contacts Android) */}
        {showHighlights && !searchQuery && favorites.length > 0 && !activeLabel && title === 'Contacts' && (
          <section className="md:hidden mb-5">
            <div className="flex items-center justify-between px-1 mb-2.5">
              <h2 className="text-xs font-semibold text-[#444746] dark:text-[#C4C7C5] flex items-center gap-1.5">
                <Star className="h-3.5 w-3.5 fill-[#0B57D0] text-[#0B57D0] dark:fill-[#A8C7FA] dark:text-[#A8C7FA]" />
                Favorites
              </h2>
            </div>
            <div className="flex items-start gap-3 overflow-x-auto no-scrollbar pb-1">
              {favorites.map((fav) => (
                <button
                  key={fav.id}
                  type="button"
                  onClick={() => onOpenContact(fav)}
                  className="m3-press flex flex-col items-center gap-1.5 w-16 shrink-0 cursor-pointer"
                >
                  <Avatar
                    contact={fav}
                    size="lg"
                    shape="squircle"
                    className={
                      selectedContactId === fav.id
                        ? 'ring-2 ring-[#0B57D0] ring-offset-2 dark:ring-[#A8C7FA] dark:ring-offset-[#1E1F20]'
                        : ''
                    }
                  />
                  <span className="text-[11px] font-medium text-[#1F1F1F] dark:text-[#E3E3E3] truncate w-full text-center">
                    {fav.firstName || getDisplayName(fav).split(' ')[0]}
                  </span>
                </button>
              ))}
            </div>
          </section>
        )}

        {/* Empty state */}
        {sorted.length === 0 ? (
          <div className="flex flex-col items-center justify-center text-center py-20 px-6">
            <div className="h-16 w-16 rounded-[24px] bg-[#D3E3FD] dark:bg-[#0842A0]/60 flex items-center justify-center text-[#0B57D0] dark:text-[#A8C7FA]">
              <Users className="h-8 w-8" />
            </div>
            <h3 className="mt-5 text-lg font-semibold">
              {searchQuery ? 'No matching contacts' : 'No contacts here yet'}
            </h3>
            <p className="mt-1.5 text-sm text-[#5E6368] dark:text-[#9AA0A6] max-w-sm">
              {searchQuery
                ? `No contacts match "${searchQuery}". Try another name, phone, or email.`
                : 'Add your first contact manually or import a vCard (.vcf) or CSV file.'}
            </p>
            {!searchQuery && (
              <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
                <button
                  type="button"
                  onClick={onCreateContact}
                  className="m3-press h-11 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-semibold flex items-center gap-2 hover:bg-[#0842A0] dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
                >
                  <Plus className="h-4 w-4" />
                  Create contact
                </button>
                <button
                  type="button"
                  onClick={() => onOpenImportExport('import')}
                  className="m3-press h-11 px-5 rounded-full bg-[#F0F4F9] text-[#1F1F1F] text-sm font-medium flex items-center gap-2 hover:bg-[#E4EBF4] dark:bg-[#282A2C] dark:text-[#E3E3E3] cursor-pointer"
                >
                  <Upload className="h-4 w-4" />
                  Import file
                </button>
              </div>
            )}
          </div>
        ) : (
          <>
            {/* DESKTOP (md+ full-width mode): Clean flat Google Contacts Web list matching screenshot */}
            {!compact && (
              <div className="hidden md:block px-1">
                <div className="px-3 pb-1.5 text-[11px] font-medium text-[#444746] dark:text-[#9AA0A6]">
                  {title}
                </div>
                <div className="flex flex-col">
                  {sorted.map((contact) => (
                    <SwipeContactRow
                      key={contact.id}
                      contact={contact}
                      labels={labels}
                      selected={selectedIds.has(contact.id)}
                      active={selectedContactId === contact.id}
                      selectionMode={selectionMode}
                      compact={false}
                      position="single"
                      onSelectToggle={toggleSelect}
                      onOpen={onOpenContact}
                      onToggleStar={onToggleStar}
                      onNotify={onNotify}
                    />
                  ))}
                </div>
              </div>
            )}

            {/* MOBILE (and compact split-pane): Authentic Android Material 3 Expressive grouped segmented list */}
            <div className={`${compact ? 'block' : 'block md:hidden'} space-y-4`}>
              {grouped.map((group) => (
                <section key={group.letter} data-alpha={group.letter} className="scroll-mt-2">
                  <div className="px-3 pb-1.5 text-xs font-bold text-[#0B57D0] dark:text-[#A8C7FA]">
                    {group.letter}
                  </div>
                  <div className="flex flex-col gap-[2px]">
                    {group.items.map((contact, idx) => {
                      const position =
                        group.items.length === 1
                          ? 'single'
                          : idx === 0
                            ? 'first'
                            : idx === group.items.length - 1
                              ? 'last'
                              : 'middle';
                      return (
                        <SwipeContactRow
                          key={contact.id}
                          contact={contact}
                          labels={labels}
                          selected={selectedIds.has(contact.id)}
                          active={selectedContactId === contact.id}
                          selectionMode={selectionMode}
                          compact={compact}
                          position={position}
                          onSelectToggle={toggleSelect}
                          onOpen={onOpenContact}
                          onToggleStar={onToggleStar}
                          onNotify={onNotify}
                        />
                      );
                    })}
                  </div>
                </section>
              ))}
            </div>
          </>
        )}
      </div>

      {/* Interactive A–Z Scrubber Rail (Android Google Contacts UX on mobile/compact) */}
      {showScrubber && (
        <div
          className={`${
            compact ? 'flex' : 'flex md:hidden'
          } absolute right-1.5 top-20 bottom-24 flex-col items-center justify-center gap-0.5 z-10 select-none`}
          aria-label="Jump to letter"
        >
          {grouped.map((g) => (
            <button
              key={g.letter}
              type="button"
              onClick={() => jumpToLetter(g.letter)}
              className="w-6 h-5 rounded-full text-[10px] font-bold text-[#0B57D0] dark:text-[#A8C7FA] hover:bg-[#D3E3FD] dark:hover:bg-[#0842A0]/70 flex items-center justify-center cursor-pointer transition-colors"
            >
              {g.letter === 'Recent' ? '•' : g.letter}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
