import {
  Bell,
  Cake,
  CalendarHeart,
  ChevronLeft,
  ChevronRight,
  Mail,
  MessageSquare,
} from 'lucide-react';
import {useMemo, useState} from 'react';
import {
  daysUntilNextOccurrence,
  formatShortDate,
  getDisplayName,
  parseMilestoneDate,
  safeMailtoHref,
  safeSmsHref,
  todayYMD,
  toYMD,
  turningAge,
} from '../lib/format.ts';
import type {Contact, Reminder} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface CalendarViewProps {
  contacts: Contact[];
  reminders: Reminder[];
  onOpenContact: (contact: Contact) => void;
}

interface CalendarEvent {
  id: string;
  dateYMD: string;
  kind: 'birthday' | 'anniversary' | 'reminder';
  title: string;
  subtitle: string;
  contact: Contact;
}

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export function CalendarView({contacts, reminders, onOpenContact}: CalendarViewProps) {
  const [viewMode, setViewMode] = useState<'month' | 'agenda'>('month');
  const [cursor, setCursor] = useState(() => {
    const d = new Date();
    return {year: d.getFullYear(), month: d.getMonth()};
  });
  const [selectedYMD, setSelectedYMD] = useState(todayYMD());

  const activeContacts = useMemo(() => contacts.filter((c) => !c.trashedAt), [contacts]);
  const contactMap = useMemo(() => {
    const m = new Map<string, Contact>();
    for (const c of activeContacts) m.set(c.id, c);
    return m;
  }, [activeContacts]);

  const monthEvents = useMemo(() => {
    const events: CalendarEvent[] = [];
    const targetMonth = cursor.month + 1;

    for (const c of activeContacts) {
      if (c.birthday) {
        const parsed = parseMilestoneDate(c.birthday);
        if (parsed && parsed.month === targetMonth) {
          const ymd = `${cursor.year}-${String(parsed.month).padStart(2, '0')}-${String(parsed.day).padStart(2, '0')}`;
          const age = turningAge(c.birthday, cursor.year);
          events.push({
            id: `bday-${c.id}-${cursor.year}`,
            dateYMD: ymd,
            kind: 'birthday',
            title: `${getDisplayName(c)}'s birthday`,
            subtitle: age ? `Turning ${age}` : 'Birthday',
            contact: c,
          });
        }
      }
      for (const ann of c.anniversaries) {
        const parsed = parseMilestoneDate(ann.date);
        if (parsed && parsed.month === targetMonth) {
          const ymd = `${cursor.year}-${String(parsed.month).padStart(2, '0')}-${String(parsed.day).padStart(2, '0')}`;
          const yrs = turningAge(ann.date, cursor.year);
          events.push({
            id: `ann-${ann.id}-${cursor.year}`,
            dateYMD: ymd,
            kind: 'anniversary',
            title: `${getDisplayName(c)} · ${ann.label}`,
            subtitle: yrs ? `${yrs} year${yrs === 1 ? '' : 's'}` : ann.label,
            contact: c,
          });
        }
      }
    }

    for (const r of reminders) {
      if (r.completed) continue;
      const c = contactMap.get(r.contactId);
      if (!c) continue;
      const [y, m] = r.dueDate.split('-').map(Number);
      if (y === cursor.year && m === targetMonth) {
        events.push({
          id: `rem-${r.id}`,
          dateYMD: r.dueDate,
          kind: 'reminder',
          title: r.title,
          subtitle: `Follow-up · ${getDisplayName(c)}`,
          contact: c,
        });
      }
    }

    return events.sort((a, b) => a.dateYMD.localeCompare(b.dateYMD));
  }, [activeContacts, contactMap, cursor.month, cursor.year, reminders]);

  const upcomingAgenda = useMemo(() => {
    const items: Array<CalendarEvent & {daysAway: number}> = [];
    for (const c of activeContacts) {
      if (c.birthday) {
        const d = daysUntilNextOccurrence(c.birthday);
        if (d !== null && d <= 90) {
          items.push({
            id: `ag-bday-${c.id}`,
            dateYMD: formatShortDate(c.birthday),
            kind: 'birthday',
            title: `${getDisplayName(c)}'s birthday`,
            subtitle: d === 0 ? 'Today' : d === 1 ? 'Tomorrow' : `In ${d} days`,
            contact: c,
            daysAway: d,
          });
        }
      }
      for (const ann of c.anniversaries) {
        const d = daysUntilNextOccurrence(ann.date);
        if (d !== null && d <= 90) {
          items.push({
            id: `ag-ann-${ann.id}`,
            dateYMD: formatShortDate(ann.date),
            kind: 'anniversary',
            title: `${getDisplayName(c)} · ${ann.label}`,
            subtitle: d === 0 ? 'Today' : d === 1 ? 'Tomorrow' : `In ${d} days`,
            contact: c,
            daysAway: d,
          });
        }
      }
    }
    const today = todayYMD();
    for (const r of reminders) {
      if (r.completed) continue;
      const c = contactMap.get(r.contactId);
      if (!c) continue;
      const diff = Math.round(
        (new Date(`${r.dueDate}T00:00:00`).getTime() - new Date(`${today}T00:00:00`).getTime()) /
          86400000,
      );
      if (diff >= -7 && diff <= 90) {
        items.push({
          id: `ag-rem-${r.id}`,
          dateYMD: formatShortDate(r.dueDate),
          kind: 'reminder',
          title: r.title,
          subtitle: diff < 0 ? `Overdue · ${getDisplayName(c)}` : diff === 0 ? `Today · ${getDisplayName(c)}` : `In ${diff} days · ${getDisplayName(c)}`,
          contact: c,
          daysAway: diff,
        });
      }
    }
    return items.sort((a, b) => a.daysAway - b.daysAway);
  }, [activeContacts, contactMap, reminders]);

  const calendarCells = useMemo(() => {
    const firstDay = new Date(cursor.year, cursor.month, 1);
    const startOffset = (firstDay.getDay() + 6) % 7; // Monday = 0
    const cells: Array<{date: Date; ymd: string; inMonth: boolean}> = [];
    for (let i = 0; i < 42; i++) {
      const dt = new Date(cursor.year, cursor.month, 1 - startOffset + i);
      cells.push({
        date: dt,
        ymd: toYMD(dt),
        inMonth: dt.getMonth() === cursor.month,
      });
    }
    return cells;
  }, [cursor.month, cursor.year]);

  const monthLabel = new Date(cursor.year, cursor.month, 1).toLocaleDateString(undefined, {
    month: 'long',
    year: 'numeric',
  });

  const shiftMonth = (delta: number) => {
    setCursor((prev) => {
      const d = new Date(prev.year, prev.month + delta, 1);
      return {year: d.getFullYear(), month: d.getMonth()};
    });
  };

  const jumpToday = () => {
    const d = new Date();
    setCursor({year: d.getFullYear(), month: d.getMonth()});
    setSelectedYMD(todayYMD());
  };

  const selectedEvents = monthEvents.filter((e) => e.dateYMD === selectedYMD);
  const today = todayYMD();

  return (
    <div className="flex flex-col h-full overflow-y-auto pb-24 md:pb-8">
      {/* Header matching Google Calendar toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-3 px-4 sm:px-6 pt-5 pb-4 border-b border-[#E0E3E8] dark:border-[#2E3033]">
        <div className="flex items-center gap-3 flex-wrap">
          <h1 className="text-2xl font-semibold tracking-tight">{monthLabel}</h1>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={jumpToday}
              className="h-9 px-4 rounded-full border border-[#C7CCD4] dark:border-[#444746] text-xs font-medium hover:bg-[#F1F5FB] dark:hover:bg-[#282A2C] cursor-pointer"
            >
              Today
            </button>
            <button
              type="button"
              onClick={() => shiftMonth(-1)}
              className="h-9 w-9 rounded-full flex items-center justify-center hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
              aria-label="Previous month"
            >
              <ChevronLeft className="h-5 w-5" />
            </button>
            <button
              type="button"
              onClick={() => shiftMonth(1)}
              className="h-9 w-9 rounded-full flex items-center justify-center hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
              aria-label="Next month"
            >
              <ChevronRight className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="flex items-center gap-1 p-1 rounded-full bg-[#E9EEF6] dark:bg-[#282A2C]">
          <button
            type="button"
            onClick={() => setViewMode('month')}
            className={`h-8 px-4 rounded-full text-xs font-medium transition-colors cursor-pointer ${
              viewMode === 'month'
                ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                : 'text-[#5E6368] dark:text-[#9AA0A6]'
            }`}
          >
            Month
          </button>
          <button
            type="button"
            onClick={() => setViewMode('agenda')}
            className={`h-8 px-4 rounded-full text-xs font-medium transition-colors cursor-pointer ${
              viewMode === 'agenda'
                ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                : 'text-[#5E6368] dark:text-[#9AA0A6]'
            }`}
          >
            Upcoming (90d)
          </button>
        </div>
      </div>

      {viewMode === 'month' ? (
        <div className="flex-1 flex flex-col lg:grid lg:grid-cols-12">
          {/* Month Grid */}
          <div className="lg:col-span-8 p-3 sm:p-5">
            <div className="grid grid-cols-7 mb-1.5">
              {WEEKDAYS.map((day) => (
                <div
                  key={day}
                  className="text-center text-[11px] font-medium text-[#5E6368] dark:text-[#9AA0A6] py-1"
                >
                  {day}
                </div>
              ))}
            </div>
            <div className="grid grid-cols-7 border-t border-l border-[#E0E3E8] dark:border-[#2E3033] rounded-2xl overflow-hidden">
              {calendarCells.map((cell) => {
                const cellEvents = monthEvents.filter((e) => e.dateYMD === cell.ymd);
                const isToday = cell.ymd === today;
                const isSelected = cell.ymd === selectedYMD;
                return (
                  <button
                    key={cell.ymd}
                    type="button"
                    onClick={() => setSelectedYMD(cell.ymd)}
                    className={`min-h-[64px] sm:min-h-[88px] p-1.5 sm:p-2 border-r border-b border-[#E0E3E8] dark:border-[#2E3033] text-left flex flex-col gap-1 transition-colors cursor-pointer ${
                      isSelected
                        ? 'bg-[#E9F2FF] dark:bg-[#1A2A3F]'
                        : cell.inMonth
                          ? 'bg-white dark:bg-[#1E1F20] hover:bg-[#F8FAFD] dark:hover:bg-[#26282A]'
                          : 'bg-[#F8FAFD] dark:bg-[#131314] text-[#9AA0A6]'
                    }`}
                  >
                    <span
                      className={`h-6 w-6 rounded-full flex items-center justify-center text-xs tabular-nums font-medium ${
                        isToday
                          ? 'bg-[#0B57D0] text-white dark:bg-[#A8C7FA] dark:text-[#062E6F]'
                          : ''
                      }`}
                    >
                      {cell.date.getDate()}
                    </span>
                    <div className="space-y-0.5 w-full overflow-hidden">
                      {cellEvents.slice(0, 2).map((ev) => (
                        <div
                          key={ev.id}
                          className={`truncate rounded px-1.5 py-0.5 text-[10px] font-medium hidden sm:block ${
                            ev.kind === 'birthday'
                              ? 'bg-[#C2E7FF] text-[#001D35] dark:bg-[#004A77] dark:text-[#C2E7FF]'
                              : ev.kind === 'anniversary'
                                ? 'bg-[#E6F4EA] text-[#146C2E] dark:bg-[#0F3D1E] dark:text-[#A8DAB5]'
                                : 'bg-[#FEF7E0] text-[#B06000] dark:bg-[#4A3000] dark:text-[#FDD663]'
                          }`}
                        >
                          {ev.kind === 'birthday' ? ev.contact.firstName : ev.title}
                        </div>
                      ))}
                      {/* Mobile compact dots */}
                      {cellEvents.length > 0 && (
                        <div className="flex sm:hidden items-center gap-1 pt-0.5">
                          {cellEvents.slice(0, 3).map((ev) => (
                            <span
                              key={ev.id}
                              className={`h-1.5 w-1.5 rounded-full ${
                                ev.kind === 'birthday'
                                  ? 'bg-[#0B57D0]'
                                  : ev.kind === 'anniversary'
                                    ? 'bg-[#146C2E]'
                                    : 'bg-[#B06000]'
                              }`}
                            />
                          ))}
                        </div>
                      )}
                      {cellEvents.length > 2 && (
                        <div className="hidden sm:block text-[10px] text-[#5E6368] px-1 tabular-nums">
                          +{cellEvents.length - 2} more
                        </div>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Right Day Detail Panel */}
          <div className="lg:col-span-4 border-t lg:border-t-0 lg:border-l border-[#E0E3E8] dark:border-[#2E3033] p-5 space-y-4">
            <div>
              <h2 className="text-base font-semibold tabular-nums">
                {formatShortDate(selectedYMD)}
              </h2>
              <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                {selectedEvents.length} event{selectedEvents.length === 1 ? '' : 's'}
              </p>
            </div>

            {selectedEvents.length === 0 ? (
              <p className="text-sm text-[#5E6368] dark:text-[#9AA0A6] py-6">
                No birthdays, anniversaries, or follow-ups on this date.
              </p>
            ) : (
              <div className="space-y-3">
                {selectedEvents.map((ev) => (
                  <div
                    key={ev.id}
                    className="rounded-2xl bg-[#F8FAFD] dark:bg-[#131314] p-4 space-y-3"
                  >
                    <button
                      type="button"
                      onClick={() => onOpenContact(ev.contact)}
                      className="w-full flex items-center gap-3 text-left cursor-pointer"
                    >
                      <Avatar contact={ev.contact} size="md" />
                      <div className="min-w-0 flex-1">
                        <div className="text-sm font-semibold truncate">{ev.title}</div>
                        <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] flex items-center gap-1.5">
                          {ev.kind === 'birthday' ? (
                            <Cake className="h-3.5 w-3.5 text-[#0B57D0] dark:text-[#A8C7FA]" />
                          ) : ev.kind === 'anniversary' ? (
                            <CalendarHeart className="h-3.5 w-3.5 text-[#146C2E] dark:text-[#6DD58C]" />
                          ) : (
                            <Bell className="h-3.5 w-3.5 text-[#B06000] dark:text-[#FDD663]" />
                          )}
                          <span>{ev.subtitle}</span>
                        </div>
                      </div>
                    </button>
                    <div className="flex items-center gap-2 pt-1">
                      {ev.contact.phones[0]?.value && (
                        <a
                          href={safeSmsHref(
                            ev.contact.phones[0].value,
                            ev.kind === 'birthday'
                              ? `Happy birthday, ${ev.contact.firstName}!`
                              : undefined,
                          )}
                          className="h-8 px-3 rounded-full bg-white dark:bg-[#282A2C] text-xs font-medium flex items-center gap-1.5 hover:bg-[#E9EEF6]"
                        >
                          <MessageSquare className="h-3.5 w-3.5" />
                          {ev.kind === 'birthday' ? 'Send wish' : 'Text'}
                        </a>
                      )}
                      {ev.contact.emails[0]?.value && (
                        <a
                          href={safeMailtoHref(
                            ev.contact.emails[0].value,
                            ev.kind === 'birthday' ? `Happy birthday, ${ev.contact.firstName}!` : undefined,
                          )}
                          className="h-8 px-3 rounded-full bg-white dark:bg-[#282A2C] text-xs font-medium flex items-center gap-1.5 hover:bg-[#E9EEF6]"
                        >
                          <Mail className="h-3.5 w-3.5" />
                          Email
                        </a>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="p-4 sm:p-6 max-w-3xl space-y-2">
          {upcomingAgenda.length === 0 ? (
            <p className="text-sm text-[#5E6368] dark:text-[#9AA0A6] py-12 text-center">
              No birthdays, anniversaries, or follow-ups in the next 90 days.
            </p>
          ) : (
            upcomingAgenda.map((ev) => (
              <div
                key={ev.id}
                onClick={() => onOpenContact(ev.contact)}
                className="flex items-center justify-between gap-4 rounded-2xl p-3.5 hover:bg-[#F1F5FB] dark:hover:bg-[#282A2C] cursor-pointer transition-colors"
              >
                <div className="flex items-center gap-3.5 min-w-0">
                  <Avatar contact={ev.contact} size="md" />
                  <div className="min-w-0">
                    <div className="text-sm font-semibold truncate">{ev.title}</div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                      {ev.dateYMD} · {ev.subtitle}
                    </div>
                  </div>
                </div>
                <span className="shrink-0 text-[#5E6368] dark:text-[#9AA0A6]">
                  {ev.kind === 'birthday' ? (
                    <Cake className="h-4.5 w-4.5 text-[#0B57D0] dark:text-[#A8C7FA]" />
                  ) : ev.kind === 'anniversary' ? (
                    <CalendarHeart className="h-4.5 w-4.5 text-[#146C2E] dark:text-[#6DD58C]" />
                  ) : (
                    <Bell className="h-4.5 w-4.5 text-[#B06000] dark:text-[#FDD663]" />
                  )}
                </span>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
