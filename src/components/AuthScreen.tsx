import {BookUser, CalendarDays, ShieldCheck, Smartphone, Users} from 'lucide-react';
import {type FormEvent, useState} from 'react';
import {ApiError, api, setAuthToken} from '../lib/api.ts';
import type {AuthStatusResponse, PublicUser} from '../shared/types.ts';

interface AuthScreenProps {
  status: AuthStatusResponse;
  onAuthenticated: (user: PublicUser) => void;
}

export function AuthScreen({status, onAuthenticated}: AuthScreenProps) {
  const [mode, setMode] = useState<'setup' | 'login' | 'register'>(
    status.initialized ? 'login' : 'setup',
  );
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [adminPasscode, setAdminPasscode] = useState('');
  const [includeDemoData, setIncludeDemoData] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      let res;
      if (mode === 'setup') {
        res = await api.setup({
          name: name.trim(),
          email: email.trim(),
          password,
          adminPasscode: status.adminPasscodeConfigured ? adminPasscode : undefined,
          includeDemoData,
        });
      } else if (mode === 'register') {
        res = await api.register({
          name: name.trim(),
          email: email.trim(),
          password,
        });
      } else {
        res = await api.login({
          email: email.trim(),
          password,
        });
      }
      setAuthToken(res.token);
      onAuthenticated(res.user);
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Could not reach the Kinbook server. Please try again.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8FAFD] dark:bg-[#131314] text-[#1F1F1F] dark:text-[#E3E3E3] flex items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-5xl grid grid-cols-1 lg:grid-cols-12 items-stretch rounded-[32px] bg-white dark:bg-[#1E1F20] overflow-hidden shadow-sm border border-[#E0E3E8] dark:border-[#2E3033]">
        {/* Left editorial welcome panel */}
        <div className="lg:col-span-6 bg-[#E9EEF6] dark:bg-[#1B222C] p-8 sm:p-12 flex flex-col justify-between gap-10">
          <div>
            <div className="flex items-center gap-3">
              <div className="h-11 w-11 rounded-2xl bg-[#0B57D0] flex items-center justify-center text-white shrink-0">
                <BookUser className="h-6 w-6" />
              </div>
              <span className="font-display text-2xl font-bold tracking-tight">Kinbook</span>
            </div>

            <h1 className="mt-8 text-3xl sm:text-4xl font-bold tracking-tight leading-tight">
              Your contacts, calendar, and shared groups in one self-hosted place.
            </h1>
            <p className="mt-4 text-sm sm:text-base text-[#444746] dark:text-[#C4C7C5] leading-relaxed max-w-md">
              Built with a calm Material 3 Expressive interface that runs seamlessly on desktop web and as an installable Android or iOS app.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
            <div className="flex items-start gap-3">
              <CalendarDays className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0 mt-0.5" />
              <div>
                <div className="font-semibold">Birthdays &amp; reminders</div>
                <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">Month grid, agenda, and follow-up timeline.</p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <Users className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0 mt-0.5" />
              <div>
                <div className="font-semibold">Shared labels</div>
                <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">Share family and team directories securely.</p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <Smartphone className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0 mt-0.5" />
              <div>
                <div className="font-semibold">Mobile swipe &amp; offline</div>
                <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">Call, text, email swipes and local caching.</p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <ShieldCheck className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0 mt-0.5" />
              <div>
                <div className="font-semibold">Self-hosted &amp; portable</div>
                <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5">Full vCard (.vcf) and CSV import/export.</p>
              </div>
            </div>
          </div>
        </div>

        {/* Right form panel */}
        <div className="lg:col-span-6 p-8 sm:p-12 flex flex-col justify-center">
          <div>
            <h2 className="text-2xl font-bold tracking-tight">
              {mode === 'setup'
                ? 'Set up your workspace'
                : mode === 'register'
                  ? 'Create member account'
                  : 'Sign in to Kinbook'}
            </h2>
            <p className="mt-1.5 text-sm text-[#5E6368] dark:text-[#9AA0A6]">
              {mode === 'setup'
                ? 'Create the administrator account for this self-hosted instance.'
                : mode === 'register'
                  ? 'Join this workspace to manage personal and shared contacts.'
                  : 'Enter your self-hosted account credentials to sync.'}
            </p>
          </div>

          {status.initialized && (
            <div className="mt-6 flex items-center gap-1 p-1 rounded-full bg-[#E9EEF6] dark:bg-[#282A2C]">
              <button
                type="button"
                onClick={() => {
                  setMode('login');
                  setError(null);
                }}
                className={`flex-1 h-9 rounded-full text-sm font-medium transition-colors cursor-pointer ${
                  mode === 'login'
                    ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                    : 'text-[#5E6368] dark:text-[#9AA0A6] hover:text-[#1F1F1F] dark:hover:text-[#E3E3E3]'
                }`}
              >
                Sign in
              </button>
              <button
                type="button"
                onClick={() => {
                  setMode('register');
                  setError(null);
                }}
                className={`flex-1 h-9 rounded-full text-sm font-medium transition-colors cursor-pointer ${
                  mode === 'register'
                    ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                    : 'text-[#5E6368] dark:text-[#9AA0A6] hover:text-[#1F1F1F] dark:hover:text-[#E3E3E3]'
                }`}
              >
                Create account
              </button>
            </div>
          )}

          <form onSubmit={(e) => void handleSubmit(e)} className="mt-6 space-y-4">
            {(mode === 'setup' || mode === 'register') && (
              <div>
                <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                  Full name
                </label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Alex Rivera"
                  className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] dark:focus:border-[#A8C7FA] focus:outline-none"
                />
              </div>
            )}

            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                Email address
              </label>
              <input
                type="email"
                required
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="alex@example.com"
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] dark:focus:border-[#A8C7FA] focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                Password
              </label>
              <input
                type="password"
                required
                minLength={mode === 'login' ? 1 : 6}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={mode === 'login' ? 'Enter your password' : 'At least 6 characters'}
                className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] dark:focus:border-[#A8C7FA] focus:outline-none"
              />
            </div>

            {mode === 'setup' && status.adminPasscodeConfigured && (
              <div>
                <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                  Server setup passcode
                </label>
                <input
                  type="password"
                  required
                  value={adminPasscode}
                  onChange={(e) => setAdminPasscode(e.target.value)}
                  placeholder="Configured via ADMIN_PASSCODE"
                  className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-transparent px-4 text-sm focus:border-[#0B57D0] dark:focus:border-[#A8C7FA] focus:outline-none"
                />
              </div>
            )}

            {mode === 'setup' && (
              <label className="flex items-start gap-3 pt-1 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={includeDemoData}
                  onChange={(e) => setIncludeDemoData(e.target.checked)}
                  className="mt-0.5 h-4 w-4 rounded accent-[#0B57D0]"
                />
                <span className="text-sm text-[#444746] dark:text-[#C4C7C5]">
                  Load starter contacts, birthdays, follow-up reminders, shared labels, and sample duplicates to explore.
                </span>
              </label>
            )}

            {error && (
              <div className="rounded-2xl bg-[#FCE8E6] dark:bg-[#601410] px-4 py-3 text-sm text-[#B3261E] dark:text-[#F2B8B5]">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={submitting}
              className="w-full h-12 rounded-full bg-[#0B57D0] text-white text-sm font-semibold hover:bg-[#0842A0] disabled:opacity-60 dark:bg-[#A8C7FA] dark:text-[#062E6F] dark:hover:bg-[#8AB4F8] transition-colors cursor-pointer"
            >
              {submitting
                ? 'Please wait…'
                : mode === 'setup'
                  ? 'Create workspace'
                  : mode === 'register'
                    ? 'Create account'
                    : 'Sign in'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
