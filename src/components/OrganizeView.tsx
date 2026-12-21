import {
  Bell,
  ChevronRight,
  Download,
  Settings,
  Tag,
  Trash2,
  Upload,
  Users,
  Wand2,
} from 'lucide-react';
import type {NavView} from '../shared/types.ts';
import {PWAInstallButton} from './PWAInstallButton.tsx';

interface OrganizeViewProps {
  duplicateCount: number;
  labelCount: number;
  sharedLabelCount: number;
  pendingReminderCount: number;
  trashCount: number;
  contactCount: number;
  onNavigate: (view: NavView) => void;
  onOpenImportExport: (tab: 'import' | 'export') => void;
}

export function OrganizeView({
  duplicateCount,
  labelCount,
  sharedLabelCount,
  pendingReminderCount,
  trashCount,
  contactCount,
  onNavigate,
  onOpenImportExport,
}: OrganizeViewProps) {
  const rowRadius = (idx: number, len: number) => {
    if (len === 1) return 'rounded-[24px]';
    if (idx === 0) return 'rounded-t-[24px] rounded-b-[6px]';
    if (idx === len - 1) return 'rounded-t-[6px] rounded-b-[24px]';
    return 'rounded-[6px]';
  };

  const primaryGroup = [
    {
      id: 'merge',
      title: 'Merge & fix',
      subtitle:
        duplicateCount > 0
          ? `${duplicateCount} duplicate group${duplicateCount === 1 ? '' : 's'} ready to review`
          : 'No duplicate contacts found',
      icon: Wand2,
      iconBg: 'bg-[#D3E3FD] text-[#041E49] dark:bg-[#0842A0] dark:text-[#D3E3FD]',
      onClick: () => onNavigate('merge'),
      trailingCount: duplicateCount,
    },
    {
      id: 'labels',
      title: 'Labels & shared groups',
      subtitle: `${labelCount} label${labelCount === 1 ? '' : 's'} · ${sharedLabelCount} shared`,
      icon: Tag,
      iconBg: 'bg-[#C4EED0] text-[#072711] dark:bg-[#0F5223] dark:text-[#C4EED0]',
      onClick: () => onNavigate('labels'),
      trailingCount: 0,
    },
    {
      id: 'reminders',
      title: 'Follow-ups',
      subtitle:
        pendingReminderCount > 0
          ? `${pendingReminderCount} scheduled check-in${pendingReminderCount === 1 ? '' : 's'}`
          : 'All caught up',
      icon: Bell,
      iconBg: 'bg-[#FEEFC3] text-[#4A2E00] dark:bg-[#5E3A00] dark:text-[#FEEFC3]',
      onClick: () => onNavigate('reminders'),
      trailingCount: pendingReminderCount,
    },
  ];

  const dataGroup = [
    {
      id: 'import',
      title: 'Import from file',
      subtitle: 'Add contacts from a vCard (.vcf) or CSV file',
      icon: Upload,
      iconBg: 'bg-[#E8DEF8] text-[#1D192B] dark:bg-[#4A4458] dark:text-[#E8DEF8]',
      onClick: () => onOpenImportExport('import'),
    },
    {
      id: 'export',
      title: 'Export to file',
      subtitle: `Save all ${contactCount} active contacts as .vcf or .csv`,
      icon: Download,
      iconBg: 'bg-[#E8DEF8] text-[#1D192B] dark:bg-[#4A4458] dark:text-[#E8DEF8]',
      onClick: () => onOpenImportExport('export'),
    },
    {
      id: 'trash',
      title: 'Trash',
      subtitle:
        trashCount > 0
          ? `${trashCount} deleted contact${trashCount === 1 ? '' : 's'} waiting to recover`
          : 'Empty',
      icon: Trash2,
      iconBg: 'bg-[#F9DEDC] text-[#410E0B] dark:bg-[#601410] dark:text-[#F9DEDC]',
      onClick: () => onNavigate('trash'),
    },
  ];

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-28 md:pb-10 space-y-6">
      <div className="max-w-2xl">
        <h1 className="text-[28px] leading-tight font-semibold tracking-tight text-[#1F1F1F] dark:text-[#E3E3E3]">
          Organize
        </h1>
        <p className="text-sm text-[#444746] dark:text-[#C4C7C5] mt-1">
          Clean up duplicates, manage shared directories, and back up your contacts.
        </p>
      </div>

      {/* Section 1: Tools */}
      <section className="max-w-2xl space-y-2">
        <h2 className="px-2 text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">
          Workspace tools
        </h2>
        <div className="flex flex-col gap-[2px]">
          {primaryGroup.map((item, idx) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                type="button"
                onClick={item.onClick}
                className={`m3-press w-full flex items-center gap-4 px-4 py-4 bg-[#F0F4F9] dark:bg-[#282A2C] hover:bg-[#E4EBF4] dark:hover:bg-[#313335] text-left cursor-pointer ${rowRadius(idx, primaryGroup.length)}`}
              >
                <div className={`h-11 w-11 rounded-2xl flex items-center justify-center shrink-0 ${item.iconBg}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="text-[15px] font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
                    {item.title}
                  </div>
                  <div className="text-xs text-[#444746] dark:text-[#C4C7C5] mt-0.5 truncate">
                    {item.subtitle}
                  </div>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  {item.trailingCount > 0 && (
                    <span className="min-w-[24px] h-6 px-2 rounded-full bg-[#0B57D0] text-white dark:bg-[#A8C7FA] dark:text-[#062E6F] text-xs font-semibold flex items-center justify-center tabular-nums">
                      {item.trailingCount}
                    </span>
                  )}
                  <ChevronRight className="h-5 w-5 text-[#5E6368] dark:text-[#9AA0A6]" />
                </div>
              </button>
            );
          })}
        </div>
      </section>

      {/* Section 2: This device & backups */}
      <section className="max-w-2xl space-y-2">
        <h2 className="px-2 text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">
          This device &amp; backups
        </h2>
        <div className="flex flex-col gap-[2px]">
          {dataGroup.map((item, idx) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                type="button"
                onClick={item.onClick}
                className={`m3-press w-full flex items-center gap-4 px-4 py-4 bg-[#F0F4F9] dark:bg-[#282A2C] hover:bg-[#E4EBF4] dark:hover:bg-[#313335] text-left cursor-pointer ${rowRadius(idx, dataGroup.length)}`}
              >
                <div className={`h-11 w-11 rounded-2xl flex items-center justify-center shrink-0 ${item.iconBg}`}>
                  <Icon className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="text-[15px] font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
                    {item.title}
                  </div>
                  <div className="text-xs text-[#444746] dark:text-[#C4C7C5] mt-0.5 truncate">
                    {item.subtitle}
                  </div>
                </div>
                <ChevronRight className="h-5 w-5 text-[#5E6368] dark:text-[#9AA0A6] shrink-0" />
              </button>
            );
          })}
        </div>
      </section>

      {/* Section 3: App & settings */}
      <section className="max-w-2xl space-y-2">
        <h2 className="px-2 text-xs font-semibold text-[#444746] dark:text-[#C4C7C5]">
          App &amp; account
        </h2>
        <div className="flex flex-col gap-[2px]">
          <button
            type="button"
            onClick={() => onNavigate('settings')}
            className="m3-press w-full flex items-center gap-4 px-4 py-4 bg-[#F0F4F9] dark:bg-[#282A2C] hover:bg-[#E4EBF4] dark:hover:bg-[#313335] text-left rounded-[24px] cursor-pointer"
          >
            <div className="h-11 w-11 rounded-2xl bg-[#DDE3EA] dark:bg-[#3C4043] text-[#1F1F1F] dark:text-[#E3E3E3] flex items-center justify-center shrink-0">
              <Settings className="h-5 w-5" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="text-[15px] font-semibold text-[#1F1F1F] dark:text-[#E3E3E3]">
                Settings &amp; members
              </div>
              <div className="text-xs text-[#444746] dark:text-[#C4C7C5] mt-0.5">
                Theme, offline sync, and workspace accounts
              </div>
            </div>
            <ChevronRight className="h-5 w-5 text-[#5E6368] dark:text-[#9AA0A6] shrink-0" />
          </button>
        </div>
        <div className="pt-2">
          <PWAInstallButton />
        </div>
      </section>

      {/* Quiet self-hosted note */}
      <div className="max-w-2xl px-2 flex items-center gap-2 text-xs text-[#5E6368] dark:text-[#9AA0A6]">
        <Users className="h-3.5 w-3.5 shrink-0" />
        <span>Synced with your self-hosted Kinbook server</span>
      </div>
    </div>
  );
}
