import {Mail, MessageSquare, Phone, Star} from 'lucide-react';
import {type PointerEvent, useRef, useState} from 'react';
import {
  getDisplayName,
  safeMailtoHref,
  safeSmsHref,
  safeTelHref,
} from '../lib/format.ts';
import type {Contact, ContactLabel} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface SwipeContactRowProps {
  contact: Contact;
  labels: ContactLabel[];
  selected: boolean;
  active?: boolean;
  selectionMode: boolean;
  compact?: boolean;
  position?: 'single' | 'first' | 'middle' | 'last';
  onSelectToggle: (id: string) => void;
  onOpen: (contact: Contact) => void;
  onToggleStar: (contact: Contact) => void;
  onNotify: (msg: string) => void;
}

const MAX_REVEAL = 132;
const SNAP_THRESHOLD = 54;

function radiusForPosition(pos: NonNullable<SwipeContactRowProps['position']>): string {
  if (pos === 'single') return 'rounded-[24px]';
  if (pos === 'first') return 'rounded-t-[24px] rounded-b-[6px]';
  if (pos === 'last') return 'rounded-t-[6px] rounded-b-[24px]';
  return 'rounded-[6px]';
}

function triggerHaptic() {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    try {
      navigator.vibrate(10);
    } catch {
      // ignore unsupported environments
    }
  }
}

export function SwipeContactRow({
  contact,
  labels,
  selected,
  active = false,
  selectionMode,
  compact = false,
  position = 'single',
  onSelectToggle,
  onOpen,
  onToggleStar,
  onNotify,
}: SwipeContactRowProps) {
  const [offsetX, setOffsetX] = useState(0);
  const [dragging, setDragging] = useState(false);
  const startXRef = useRef(0);
  const startYRef = useRef(0);
  const baseOffsetRef = useRef(0);
  const lockRef = useRef<'none' | 'h' | 'v'>('none');
  const didSwipeRef = useRef(false);

  const primaryPhone = contact.phones[0]?.value ?? '';
  const primaryEmail = contact.emails[0]?.value ?? '';
  const contactLabels = labels.filter((l) => contact.labelIds.includes(l.id));
  const subtitle = [contact.jobTitle, contact.organization].filter(Boolean).join(' · ');
  const shapeClass = radiusForPosition(position);

  const handlePointerDown = (e: PointerEvent<HTMLDivElement>) => {
    if (e.pointerType !== 'touch') return;
    startXRef.current = e.clientX;
    startYRef.current = e.clientY;
    baseOffsetRef.current = offsetX;
    lockRef.current = 'none';
    didSwipeRef.current = false;
    setDragging(true);
  };

  const handlePointerMove = (e: PointerEvent<HTMLDivElement>) => {
    if (!dragging || e.pointerType !== 'touch') return;
    const dx = e.clientX - startXRef.current;
    const dy = e.clientY - startYRef.current;

    if (lockRef.current === 'none') {
      if (Math.abs(dx) > 8 || Math.abs(dy) > 8) {
        lockRef.current = Math.abs(dx) > Math.abs(dy) ? 'h' : 'v';
      }
    }
    if (lockRef.current !== 'h') return;

    didSwipeRef.current = true;
    const next = Math.max(-MAX_REVEAL, Math.min(MAX_REVEAL, baseOffsetRef.current + dx));
    setOffsetX(next);
  };

  const handlePointerEnd = () => {
    if (!dragging) return;
    setDragging(false);
    if (offsetX > SNAP_THRESHOLD) {
      if (baseOffsetRef.current !== MAX_REVEAL) triggerHaptic();
      setOffsetX(MAX_REVEAL);
    } else if (offsetX < -SNAP_THRESHOLD) {
      if (baseOffsetRef.current !== -MAX_REVEAL) triggerHaptic();
      setOffsetX(-MAX_REVEAL);
    } else {
      setOffsetX(0);
    }
    lockRef.current = 'none';
  };

  const closeSwipe = () => setOffsetX(0);

  return (
    <div className={`relative overflow-hidden ${shapeClass}`}>
      {/* Left revealed actions (swipe right): Call & SMS */}
      <div
        className={`absolute inset-y-0 left-0 flex items-center gap-1.5 pl-2 md:hidden ${
          offsetX > 4 ? 'opacity-100' : 'opacity-0 pointer-events-none'
        } transition-opacity`}
        aria-hidden={offsetX <= 4}
      >
        {primaryPhone ? (
          <>
            <a
              href={safeTelHref(primaryPhone)}
              onClick={closeSwipe}
              className="m3-press h-11 w-14 rounded-2xl bg-[#146C2E] text-white flex flex-col items-center justify-center text-[10px] font-medium gap-0.5"
              aria-label={`Call ${getDisplayName(contact)}`}
            >
              <Phone className="h-4 w-4" />
              Call
            </a>
            <a
              href={safeSmsHref(primaryPhone)}
              onClick={closeSwipe}
              className="m3-press h-11 w-14 rounded-2xl bg-[#0B57D0] text-white flex flex-col items-center justify-center text-[10px] font-medium gap-0.5"
              aria-label={`Text ${getDisplayName(contact)}`}
            >
              <MessageSquare className="h-4 w-4" />
              Text
            </a>
          </>
        ) : (
          <button
            type="button"
            onClick={() => {
              closeSwipe();
              onNotify('No phone number saved for this contact.');
            }}
            className="h-11 px-3 rounded-2xl bg-[#E9EEF6] text-[#444746] text-xs font-medium"
          >
            No phone
          </button>
        )}
      </div>

      {/* Right revealed actions (swipe left): Email & Star */}
      <div
        className={`absolute inset-y-0 right-0 flex items-center gap-1.5 pr-2 md:hidden ${
          offsetX < -4 ? 'opacity-100' : 'opacity-0 pointer-events-none'
        } transition-opacity`}
        aria-hidden={offsetX >= -4}
      >
        {primaryEmail ? (
          <a
            href={safeMailtoHref(primaryEmail)}
            onClick={closeSwipe}
            className="m3-press h-11 w-14 rounded-2xl bg-[#6D28D9] text-white flex flex-col items-center justify-center text-[10px] font-medium gap-0.5"
            aria-label={`Email ${getDisplayName(contact)}`}
          >
            <Mail className="h-4 w-4" />
            Email
          </a>
        ) : (
          <button
            type="button"
            onClick={() => {
              closeSwipe();
              onNotify('No email address saved for this contact.');
            }}
            className="h-11 px-3 rounded-2xl bg-[#E9EEF6] text-[#444746] text-xs font-medium"
          >
            No email
          </button>
        )}
        <button
          type="button"
          onClick={() => {
            triggerHaptic();
            onToggleStar(contact);
            closeSwipe();
          }}
          className="m3-press h-11 w-14 rounded-2xl bg-[#B06000] text-white flex flex-col items-center justify-center text-[10px] font-medium gap-0.5"
          aria-label={contact.starred ? 'Remove star' : 'Star contact'}
        >
          <Star className={`h-4 w-4 ${contact.starred ? 'fill-white' : ''}`} />
          {contact.starred ? 'Unstar' : 'Star'}
        </button>
      </div>

      {/* Main row foreground: Material 3 Expressive segmented tonal item on mobile, flat Google Contacts row on desktop */}
      <div
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerEnd}
        onPointerCancel={handlePointerEnd}
        onClick={() => {
          if (didSwipeRef.current) {
            didSwipeRef.current = false;
            return;
          }
          if (offsetX !== 0) {
            closeSwipe();
            return;
          }
          onOpen(contact);
        }}
        style={{
          transform: `translate3d(${offsetX}px, 0, 0)`,
          transition: dragging ? 'none' : 'transform 200ms cubic-bezier(0.05, 0.7, 0.1, 1)',
          touchAction: 'pan-y',
        }}
        className={`group relative ${
          compact
            ? 'flex items-center justify-between gap-2 px-3 py-2.5 min-h-[58px]'
            : `grid grid-cols-1 md:grid-cols-12 items-center gap-2 md:gap-4 px-3.5 md:px-4 py-2.5 md:py-1.5 min-h-[64px] md:min-h-[56px] ${shapeClass} md:rounded-[10px]`
        } cursor-pointer transition-colors ${compact ? shapeClass : ''} ${
          selected || active
            ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
            : compact
              ? 'bg-[#F0F4F9] dark:bg-[#282A2C] hover:bg-[#E4EBF4] dark:hover:bg-[#313335]'
              : 'bg-[#F0F4F9] md:bg-transparent dark:bg-[#282A2C] md:dark:bg-transparent hover:bg-[#E9EEF6] md:hover:bg-[#F0F4F9] dark:hover:bg-[#313335] md:dark:hover:bg-[#282A2C]'
        }`}
      >
        {/* Column 1: Avatar + Name (checkbox on hover/select) */}
        <div className={`${compact ? 'flex-1' : 'md:col-span-3 lg:col-span-4'} flex items-center gap-3.5 md:gap-4 min-w-0`}>
          <div
            onClick={(e) => {
              e.stopPropagation();
              onSelectToggle(contact.id);
            }}
            className="relative h-10 w-10 md:h-9 md:w-9 shrink-0 flex items-center justify-center"
            role="checkbox"
            aria-checked={selected}
            aria-label={`Select ${getDisplayName(contact)}`}
          >
            {selected || selectionMode ? (
              <div
                className={`h-5 w-5 rounded-[5px] border-2 flex items-center justify-center transition-colors ${
                  selected
                    ? 'border-[#0B57D0] bg-[#0B57D0] text-white dark:border-[#A8C7FA] dark:bg-[#A8C7FA] dark:text-[#062E6F]'
                    : 'border-[#5E6368] bg-transparent'
                }`}
              >
                {selected && <span className="text-[11px] font-bold leading-none">✓</span>}
              </div>
            ) : (
              <>
                <Avatar contact={contact} size="sm" className="group-hover:hidden" />
                <div className="hidden group-hover:flex h-5 w-5 rounded-[5px] border-2 border-[#5E6368] dark:border-[#9AA0A6] items-center justify-center" />
              </>
            )}
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-[15px] md:text-[14px] font-medium md:font-normal text-[#1F1F1F] dark:text-[#E3E3E3] truncate flex items-center gap-1.5">
              <span className="truncate">{getDisplayName(contact)}</span>
            </div>
            <div
              className={`${compact ? 'block' : 'md:hidden'} text-xs truncate tabular-nums mt-0.5 ${
                selected || active
                  ? 'text-[#001D35]/80 dark:text-[#C2E7FF]/80'
                  : 'text-[#5E6368] dark:text-[#9AA0A6]'
              }`}
            >
              {subtitle || primaryPhone || primaryEmail || 'Tap to view details'}
            </div>
          </div>
        </div>

        {/* Trailing star indicator on mobile / compact list */}
        <div className={`${compact ? 'flex' : 'flex md:hidden'} items-center shrink-0`}>
          {contact.starred && (
            <Star
              className={`h-4 w-4 ${
                selected || active
                  ? 'text-[#001D35] fill-[#001D35] dark:text-[#C2E7FF] dark:fill-[#C2E7FF]'
                  : 'text-[#0B57D0] fill-[#0B57D0] dark:text-[#A8C7FA] dark:fill-[#A8C7FA]'
              }`}
            />
          )}
        </div>

        {!compact && (
          <>
            {/* Column 2: Email (desktop) */}
            <div
              className={`hidden md:block md:col-span-3 text-[14px] truncate ${
                selected || active
                  ? 'text-[#001D35]/90 dark:text-[#C2E7FF]/90'
                  : 'text-[#1F1F1F] dark:text-[#C4C7C5]'
              }`}
            >
              {primaryEmail || ''}
            </div>

            {/* Column 3: Phone number (desktop) */}
            <div
              className={`hidden md:block md:col-span-2 text-[14px] truncate tabular-nums ${
                selected || active
                  ? 'text-[#001D35]/90 dark:text-[#C2E7FF]/90'
                  : 'text-[#1F1F1F] dark:text-[#C4C7C5]'
              }`}
            >
              {primaryPhone || ''}
            </div>

            {/* Column 4: Job title & company + hover quick actions */}
            <div className="hidden md:flex md:col-span-4 lg:col-span-3 items-center justify-between gap-2 min-w-0">
              <div
                className={`text-[14px] truncate group-hover:hidden ${
                  selected || active
                    ? 'text-[#001D35]/85 dark:text-[#C2E7FF]/85'
                    : 'text-[#444746] dark:text-[#9AA0A6]'
                }`}
              >
                {subtitle || (contactLabels.length > 0 ? contactLabels.map((l) => l.name).join(', ') : '')}
              </div>
              <div
                className="hidden group-hover:flex items-center gap-0.5 ml-auto"
                onClick={(e) => e.stopPropagation()}
              >
                {primaryPhone && (
                  <>
                    <a
                      href={safeTelHref(primaryPhone)}
                      className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] hover:bg-[#DDE3EA] hover:text-[#041E49] dark:text-[#C4C7C5] dark:hover:bg-[#3A3D40]"
                      aria-label="Call"
                      title="Call"
                    >
                      <Phone className="h-4 w-4" />
                    </a>
                    <a
                      href={safeSmsHref(primaryPhone)}
                      className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] hover:bg-[#DDE3EA] hover:text-[#041E49] dark:text-[#C4C7C5] dark:hover:bg-[#3A3D40]"
                      aria-label="Text"
                      title="Text"
                    >
                      <MessageSquare className="h-4 w-4" />
                    </a>
                  </>
                )}
                {primaryEmail && (
                  <a
                    href={safeMailtoHref(primaryEmail)}
                    className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] hover:bg-[#DDE3EA] hover:text-[#041E49] dark:text-[#C4C7C5] dark:hover:bg-[#3A3D40]"
                    aria-label="Email"
                    title="Email"
                  >
                    <Mail className="h-4 w-4" />
                  </a>
                )}
                <button
                  type="button"
                  onClick={() => onToggleStar(contact)}
                  className="h-8 w-8 rounded-full flex items-center justify-center text-[#444746] hover:bg-[#DDE3EA] dark:text-[#C4C7C5] dark:hover:bg-[#3A3D40] cursor-pointer"
                  aria-label={contact.starred ? 'Remove star' : 'Star contact'}
                  title={contact.starred ? 'Remove star' : 'Star'}
                >
                  <Star
                    className={`h-4 w-4 ${
                      contact.starred
                        ? 'text-[#0B57D0] fill-[#0B57D0] dark:text-[#A8C7FA] dark:fill-[#A8C7FA]'
                        : ''
                    }`}
                  />
                </button>
              </div>
              {contact.starred && (
                <Star
                  className={`h-4 w-4 shrink-0 group-hover:hidden ${
                    selected || active
                      ? 'text-[#001D35] fill-[#001D35] dark:text-[#C2E7FF] dark:fill-[#C2E7FF]'
                      : 'text-[#0B57D0] fill-[#0B57D0] dark:text-[#A8C7FA] dark:fill-[#A8C7FA]'
                  }`}
                />
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}
