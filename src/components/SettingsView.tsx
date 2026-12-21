import {
  Download,
  LogOut,
  Moon,
  RefreshCw,
  Sun,
  Upload,
  UserPlus,
} from 'lucide-react';
import {type FormEvent, useState} from 'react';
import {ApiError} from '../lib/api.ts';
import type {PublicUser} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';
import {PWAInstallButton} from './PWAInstallButton.tsx';

interface SettingsViewProps {
  user: PublicUser;
  members: PublicUser[];
  darkMode: boolean;
  isOnline: boolean;
  pendingCount: number;
  syncedAt: string | null;
  onToggleDarkMode: () => void;
  onSyncNow: () => Promise<void>;
  onOpenImportExport: (tab: 'import' | 'export') => void;
  onAddMember: (payload: {name: string; email: string; password: string}) => Promise<void>;
  onLogout: () => Promise<void>;
}

export function SettingsView({
  user,
  members,
  darkMode,
  isOnline,
  pendingCount,
  syncedAt,
  onToggleDarkMode,
  onSyncNow,
  onOpenImportExport,
  onAddMember,
  onLogout,
}: SettingsViewProps) {
  const [mName, setMName] = useState('');
  const [mEmail, setMEmail] = useState('');
  const [mPassword, setMPassword] = useState('');
  const [memberError, setMemberError] = useState<string | null>(null);
  const [adding, setAdding] = useState(false);

  const handleAddMember = async (e: FormEvent) => {
    e.preventDefault();
    setMemberError(null);
    setAdding(true);
    try {
      await onAddMember({name: mName.trim(), email: mEmail.trim(), password: mPassword});
      setMName('');
      setMEmail('');
      setMPassword('');
    } catch (err) {
      setMemberError(err instanceof ApiError ? err.message : 'Could not add member.');
    } finally {
      setAdding(false);
    }
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-24 md:pb-10 space-y-6 max-w-3xl">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Settings</h1>
        <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">
          Manage appearance, offline sync, data portability, and workspace members.
        </p>
      </div>

      {/* Account Card */}
      <section className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-4 min-w-0">
          <Avatar name={user.name} color={user.avatarColor} size="lg" />
          <div className="min-w-0">
            <div className="text-base font-semibold truncate">{user.name}</div>
            <div className="text-sm text-[#5E6368] dark:text-[#9AA0A6] truncate">
              {user.email} · {user.role === 'admin' ? 'Admin' : 'Member'}
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => void onLogout()}
          className="h-10 px-5 rounded-full bg-white dark:bg-[#282A2C] text-sm font-medium flex items-center gap-2 hover:bg-[#FCE8E6] hover:text-[#B3261E] cursor-pointer"
        >
          <LogOut className="h-4 w-4" />
          Sign out
        </button>
      </section>

      {/* Theme, PWA Install & Sync */}
      <section className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 space-y-5">
        <div className="flex items-center justify-between gap-4">
          <div>
            <div className="text-sm font-semibold">Theme</div>
            <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              Switch between light and dark Material 3 surfaces
            </div>
          </div>
          <button
            type="button"
            onClick={onToggleDarkMode}
            className="h-10 px-4 rounded-full bg-white dark:bg-[#282A2C] text-sm font-medium flex items-center gap-2 cursor-pointer"
          >
            {darkMode ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            {darkMode ? 'Light mode' : 'Dark mode'}
          </button>
        </div>

        <div className="pt-4 border-t border-[#E0E3E8] dark:border-[#2E3033] flex flex-wrap items-center justify-between gap-4">
          <div>
            <div className="text-sm font-semibold">Sync &amp; offline cache</div>
            <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
              {isOnline ? 'Connected to self-hosted server' : 'Working offline with cached contacts'}
              {pendingCount > 0 ? ` · ${pendingCount} change${pendingCount === 1 ? '' : 's'} queued` : ''}
              {syncedAt ? ` · Last synced ${new Date(syncedAt).toLocaleTimeString([], {hour: '2-digit', minute: '2-digit'})}` : ''}
            </div>
          </div>
          <button
            type="button"
            onClick={() => void onSyncNow()}
            disabled={!isOnline}
            className="h-10 px-4 rounded-full bg-white dark:bg-[#282A2C] text-sm font-medium flex items-center gap-2 disabled:opacity-50 cursor-pointer"
          >
            <RefreshCw className="h-4 w-4" />
            Sync now
          </button>
        </div>

        <div className="pt-4 border-t border-[#E0E3E8] dark:border-[#2E3033] flex flex-wrap items-center justify-between gap-4">
          <div>
            <div className="text-sm font-semibold">Install on mobile or desktop</div>
            <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
              Use Kinbook as a standalone app with offline contact access
            </div>
          </div>
          <PWAInstallButton compact />
        </div>
      </section>

      {/* Import / Export */}
      <section className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 space-y-4">
        <div className="text-sm font-semibold">Portability &amp; backups</div>
        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() => onOpenImportExport('import')}
            className="h-10 px-5 rounded-full bg-white dark:bg-[#282A2C] text-sm font-medium flex items-center gap-2 hover:bg-[#E9EEF6] cursor-pointer"
          >
            <Upload className="h-4 w-4" />
            Import .vcf / .csv
          </button>
          <button
            type="button"
            onClick={() => onOpenImportExport('export')}
            className="h-10 px-5 rounded-full bg-white dark:bg-[#282A2C] text-sm font-medium flex items-center gap-2 hover:bg-[#E9EEF6] cursor-pointer"
          >
            <Download className="h-4 w-4" />
            Export .vcf / .csv
          </button>
        </div>
      </section>

      {/* Workspace Members (Admin) */}
      <section className="rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] p-6 space-y-4">
        <div>
          <div className="text-sm font-semibold">Workspace members</div>
          <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
            People who can be added to shared family or team labels
          </div>
        </div>

        <div className="divide-y divide-[#E0E3E8] dark:divide-[#2E3033]">
          {members.map((m) => (
            <div key={m.id} className="py-2.5 flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <Avatar name={m.name} color={m.avatarColor} size="sm" />
                <div className="min-w-0">
                  <div className="text-sm font-medium truncate">{m.name}</div>
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6] truncate">{m.email}</div>
                </div>
              </div>
              <span className="text-xs text-[#5E6368] dark:text-[#9AA0A6] shrink-0">
                {m.role === 'admin' ? 'Admin' : 'Member'}
              </span>
            </div>
          ))}
        </div>

        {user.role === 'admin' && (
          <form onSubmit={(e) => void handleAddMember(e)} className="pt-4 border-t border-[#E0E3E8] dark:border-[#2E3033] space-y-3">
            <div className="text-xs font-semibold flex items-center gap-1.5">
              <UserPlus className="h-3.5 w-3.5" /> Add member account
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
              <input
                type="text"
                required
                value={mName}
                onChange={(e) => setMName(e.target.value)}
                placeholder="Full name"
                className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3.5 text-sm border border-[#C7CCD4] dark:border-[#444746] focus:outline-none"
              />
              <input
                type="email"
                required
                value={mEmail}
                onChange={(e) => setMEmail(e.target.value)}
                placeholder="Email"
                className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3.5 text-sm border border-[#C7CCD4] dark:border-[#444746] focus:outline-none"
              />
              <input
                type="password"
                required
                minLength={6}
                value={mPassword}
                onChange={(e) => setMPassword(e.target.value)}
                placeholder="Temp password (6+)"
                className="h-10 rounded-2xl bg-white dark:bg-[#1E1F20] px-3.5 text-sm border border-[#C7CCD4] dark:border-[#444746] focus:outline-none"
              />
            </div>
            {memberError && <p className="text-xs text-[#B3261E]">{memberError}</p>}
            <button
              type="submit"
              disabled={adding}
              className="h-9 px-5 rounded-full bg-[#0B57D0] text-white text-xs font-medium dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer"
            >
              {adding ? 'Adding…' : 'Add member'}
            </button>
          </form>
        )}
      </section>
    </div>
  );
}
