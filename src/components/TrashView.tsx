import {RotateCcw, Trash2} from 'lucide-react';
import {useState} from 'react';
import {formatRelativeTimestamp, getDisplayName} from '../lib/format.ts';
import type {Contact} from '../shared/types.ts';
import {Avatar} from './Avatar.tsx';

interface TrashViewProps {
  contacts: Contact[];
  onRestore: (id: string) => Promise<void>;
  onPermanentDelete: (id: string) => Promise<void>;
  onEmptyTrash: () => Promise<void>;
}

export function TrashView({contacts, onRestore, onPermanentDelete, onEmptyTrash}: TrashViewProps) {
  const [confirmEmpty, setConfirmEmpty] = useState(false);

  return (
    <div className="flex flex-col h-full overflow-y-auto px-4 sm:px-6 pt-5 pb-24 md:pb-10 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Trash</h1>
          <p className="text-xs text-[#5E6368] dark:text-[#9AA0A6] mt-0.5 tabular-nums">
            {contacts.length} deleted contact{contacts.length === 1 ? '' : 's'}
          </p>
        </div>
        {contacts.length > 0 && !confirmEmpty && (
          <button
            type="button"
            onClick={() => setConfirmEmpty(true)}
            className="h-9 px-4 rounded-full text-xs font-medium text-[#B3261E] dark:text-[#F2B8B5] hover:bg-[#FCE8E6] dark:hover:bg-[#601410] cursor-pointer"
          >
            Empty trash
          </button>
        )}
      </div>

      {confirmEmpty && (
        <div className="max-w-2xl rounded-2xl bg-[#FCE8E6] dark:bg-[#601410] p-4 flex flex-wrap items-center justify-between gap-3">
          <span className="text-sm text-[#B3261E] dark:text-[#F2B8B5]">
            Permanently delete all {contacts.length} contacts in Trash? This cannot be undone.
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setConfirmEmpty(false)}
              className="h-8 px-4 rounded-full bg-white text-xs font-medium text-[#1F1F1F] cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={async () => {
                await onEmptyTrash();
                setConfirmEmpty(false);
              }}
              className="h-8 px-4 rounded-full bg-[#B3261E] text-white text-xs font-medium cursor-pointer"
            >
              Delete forever
            </button>
          </div>
        </div>
      )}

      {contacts.length === 0 ? (
        <div className="py-20 text-center space-y-2">
          <div className="mx-auto h-16 w-16 rounded-3xl bg-[#E9EEF6] dark:bg-[#282A2C] flex items-center justify-center text-[#5E6368] dark:text-[#9AA0A6]">
            <Trash2 className="h-7 w-7" />
          </div>
          <h3 className="text-lg font-semibold pt-2">Trash is empty</h3>
          <p className="text-sm text-[#5E6368] dark:text-[#9AA0A6]">
            Contacts you delete appear here before permanent removal.
          </p>
        </div>
      ) : (
        <div className="max-w-3xl divide-y divide-[#E0E3E8] dark:divide-[#2E3033] rounded-3xl bg-[#F8FAFD] dark:bg-[#131314] px-4">
          {contacts.map((c) => (
            <div key={c.id} className="py-3.5 flex flex-wrap sm:flex-nowrap items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <Avatar contact={c} size="md" />
                <div className="min-w-0">
                  <div className="text-sm font-semibold truncate">{getDisplayName(c)}</div>
                  <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                    Deleted {c.trashedAt ? formatRelativeTimestamp(c.trashedAt) : 'recently'}
                  </div>
                </div>
              </div>
              <div className="flex items-center gap-2 ml-auto shrink-0">
                <button
                  type="button"
                  onClick={() => void onRestore(c.id)}
                  className="h-9 px-3.5 rounded-full bg-white dark:bg-[#282A2C] text-xs font-medium text-[#0B57D0] dark:text-[#A8C7FA] flex items-center gap-1.5 hover:bg-[#E9EEF6] cursor-pointer"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Restore
                </button>
                <button
                  type="button"
                  onClick={() => void onPermanentDelete(c.id)}
                  className="h-9 px-3.5 rounded-full text-xs font-medium text-[#B3261E] dark:text-[#F2B8B5] hover:bg-[#FCE8E6] dark:hover:bg-[#601410] cursor-pointer"
                >
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
