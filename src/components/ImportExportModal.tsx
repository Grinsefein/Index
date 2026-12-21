import {Download, FileSpreadsheet, FileUp, Upload, X} from 'lucide-react';
import {type ChangeEvent, useState} from 'react';
import {getDisplayName} from '../lib/format.ts';
import {
  downloadTextFile,
  exportContactsToCsv,
  exportContactsToVCard,
  parseCsvContacts,
  parseVCard,
} from '../lib/vcard.ts';
import type {Contact, ContactLabel} from '../shared/types.ts';

interface ImportExportModalProps {
  initialTab?: 'import' | 'export';
  contacts: Contact[];
  labels: ContactLabel[];
  onClose: () => void;
  onImportContacts: (items: Partial<Contact>[], labelId?: string) => Promise<void>;
}

export function ImportExportModal({
  initialTab = 'import',
  contacts,
  labels,
  onClose,
  onImportContacts,
}: ImportExportModalProps) {
  const [tab, setTab] = useState<'import' | 'export'>(initialTab);
  const [preview, setPreview] = useState<Partial<Contact>[]>([]);
  const [fileName, setFileName] = useState('');
  const [targetLabelId, setTargetLabelId] = useState('');
  const [exportLabelId, setExportLabelId] = useState('');
  const [exportFormat, setExportFormat] = useState<'vcf' | 'csv'>('vcf');
  const [error, setError] = useState<string | null>(null);
  const [importing, setImporting] = useState(false);

  const activeContacts = contacts.filter((c) => !c.trashedAt);
  const exportFiltered = exportLabelId
    ? activeContacts.filter((c) => c.labelIds.includes(exportLabelId))
    : activeContacts;

  const handleFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    setError(null);
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      setFileName(file.name);
      const lower = file.name.toLowerCase();
      const parsed = lower.endsWith('.csv') ? parseCsvContacts(text) : parseVCard(text);
      if (parsed.length === 0) {
        setError('No valid contacts were found in that file.');
        setPreview([]);
        return;
      }
      setPreview(parsed);
    } catch {
      setError('Could not read the selected file.');
      setPreview([]);
    }
  };

  const handleConfirmImport = async () => {
    if (preview.length === 0) return;
    setImporting(true);
    setError(null);
    try {
      await onImportContacts(preview, targetLabelId || undefined);
      onClose();
    } catch {
      setError('Import failed. Please check your connection and try again.');
    } finally {
      setImporting(false);
    }
  };

  const handleExport = () => {
    const labelName = labels.find((l) => l.id === exportLabelId)?.name;
    const slug = labelName ? labelName.toLowerCase().replace(/[^a-z0-9]+/g, '-') : 'all';
    if (exportFormat === 'vcf') {
      downloadTextFile(
        `kinbook-contacts-${slug}.vcf`,
        exportContactsToVCard(exportFiltered),
        'text/vcard;charset=utf-8',
      );
    } else {
      downloadTextFile(
        `kinbook-contacts-${slug}.csv`,
        exportContactsToCsv(exportFiltered),
        'text/csv;charset=utf-8',
      );
    }
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-t-[28px] sm:rounded-[28px] bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-xl max-h-[90vh] flex flex-col overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="sm:hidden w-10 h-1.5 rounded-full bg-[#C7CCD4] dark:bg-[#444746] mx-auto mt-3" />

        <div className="flex items-center justify-between px-6 pt-5 pb-4">
          <h2 className="text-xl font-bold tracking-tight">Import &amp; Export</h2>
          <button
            type="button"
            onClick={onClose}
            className="h-10 w-10 flex items-center justify-center rounded-full hover:bg-[#E9EEF6] dark:hover:bg-[#282A2C] cursor-pointer"
            aria-label="Close"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="px-6">
          <div className="flex items-center gap-1 p-1 rounded-full bg-[#E9EEF6] dark:bg-[#282A2C]">
            <button
              type="button"
              onClick={() => setTab('import')}
              className={`flex-1 h-9 rounded-full text-sm font-medium flex items-center justify-center gap-2 transition-colors cursor-pointer ${
                tab === 'import'
                  ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                  : 'text-[#5E6368] dark:text-[#9AA0A6]'
              }`}
            >
              <Upload className="h-4 w-4" />
              Import
            </button>
            <button
              type="button"
              onClick={() => setTab('export')}
              className={`flex-1 h-9 rounded-full text-sm font-medium flex items-center justify-center gap-2 transition-colors cursor-pointer ${
                tab === 'export'
                  ? 'bg-white dark:bg-[#1E1F20] text-[#1F1F1F] dark:text-[#E3E3E3] shadow-sm'
                  : 'text-[#5E6368] dark:text-[#9AA0A6]'
              }`}
            >
              <Download className="h-4 w-4" />
              Export
            </button>
          </div>
        </div>

        <div className="p-6 overflow-y-auto space-y-5 flex-1">
          {tab === 'import' ? (
            <>
              <label className="flex flex-col items-center justify-center rounded-3xl border-2 border-dashed border-[#C7CCD4] dark:border-[#444746] bg-[#F8FAFD] dark:bg-[#131314] px-6 py-8 text-center cursor-pointer hover:border-[#0B57D0] dark:hover:border-[#A8C7FA] transition-colors">
                <FileUp className="h-8 w-8 text-[#0B57D0] dark:text-[#A8C7FA]" />
                <span className="mt-3 text-sm font-semibold">
                  {fileName || 'Choose a vCard (.vcf) or CSV file'}
                </span>
                <span className="mt-1 text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                  Compatible with Google Contacts, Apple Contacts, and CardDAV exports
                </span>
                <input
                  type="file"
                  accept=".vcf,.vcard,.csv,text/vcard,text/csv"
                  onChange={(e) => void handleFileChange(e)}
                  className="sr-only"
                />
              </label>

              <div>
                <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                  Assign imported contacts to label (optional)
                </label>
                <select
                  value={targetLabelId}
                  onChange={(e) => setTargetLabelId(e.target.value)}
                  className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
                >
                  <option value="">No extra label</option>
                  {labels.map((l) => (
                    <option key={l.id} value={l.id}>
                      {l.name} {l.isShared ? '(Shared)' : ''}
                    </option>
                  ))}
                </select>
              </div>

              {preview.length > 0 && (
                <div>
                  <div className="text-xs font-semibold text-[#444746] dark:text-[#C4C7C5] mb-2 tabular-nums">
                    Ready to import {preview.length} contact{preview.length === 1 ? '' : 's'}
                  </div>
                  <div className="divide-y divide-[#E0E3E8] dark:divide-[#2E3033] rounded-2xl border border-[#E0E3E8] dark:border-[#2E3033] max-h-48 overflow-y-auto">
                    {preview.slice(0, 12).map((c, idx) => (
                      <div key={idx} className="px-4 py-2.5 text-sm flex items-center justify-between gap-4">
                        <span className="font-medium truncate">{getDisplayName(c)}</span>
                        <span className="text-xs text-[#5E6368] dark:text-[#9AA0A6] truncate tabular-nums">
                          {c.emails?.[0]?.value || c.phones?.[0]?.value || c.organization || ''}
                        </span>
                      </div>
                    ))}
                    {preview.length > 12 && (
                      <div className="px-4 py-2 text-xs text-[#5E6368] dark:text-[#9AA0A6] tabular-nums">
                        + {preview.length - 12} more contacts
                      </div>
                    )}
                  </div>
                </div>
              )}

              {error && (
                <div className="rounded-2xl bg-[#FCE8E6] dark:bg-[#601410] px-4 py-3 text-sm text-[#B3261E] dark:text-[#F2B8B5]">
                  {error}
                </div>
              )}
            </>
          ) : (
            <>
              <div>
                <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5] mb-1.5">
                  Contacts to export
                </label>
                <select
                  value={exportLabelId}
                  onChange={(e) => setExportLabelId(e.target.value)}
                  className="w-full h-11 rounded-2xl border border-[#C7CCD4] dark:border-[#444746] bg-white dark:bg-[#1E1F20] px-4 text-sm focus:border-[#0B57D0] focus:outline-none"
                >
                  <option value="">All active contacts ({activeContacts.length})</option>
                  {labels.map((l) => {
                    const count = activeContacts.filter((c) => c.labelIds.includes(l.id)).length;
                    return (
                      <option key={l.id} value={l.id}>
                        {l.name} ({count})
                      </option>
                    );
                  })}
                </select>
              </div>

              <div className="space-y-2.5">
                <label className="block text-xs font-medium text-[#444746] dark:text-[#C4C7C5]">
                  File format
                </label>
                <button
                  type="button"
                  onClick={() => setExportFormat('vcf')}
                  className={`w-full flex items-center gap-4 rounded-2xl border p-4 text-left transition-colors cursor-pointer ${
                    exportFormat === 'vcf'
                      ? 'border-[#0B57D0] bg-[#E9F2FF] dark:border-[#A8C7FA] dark:bg-[#1B2B44]'
                      : 'border-[#E0E3E8] dark:border-[#2E3033] hover:bg-[#F8FAFD] dark:hover:bg-[#282A2C]'
                  }`}
                >
                  <FileUp className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0" />
                  <div>
                    <div className="text-sm font-semibold">vCard (.vcf)</div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                      Best for iOS, Android, Apple Contacts, and Nextcloud CardDAV
                    </div>
                  </div>
                </button>
                <button
                  type="button"
                  onClick={() => setExportFormat('csv')}
                  className={`w-full flex items-center gap-4 rounded-2xl border p-4 text-left transition-colors cursor-pointer ${
                    exportFormat === 'csv'
                      ? 'border-[#0B57D0] bg-[#E9F2FF] dark:border-[#A8C7FA] dark:bg-[#1B2B44]'
                      : 'border-[#E0E3E8] dark:border-[#2E3033] hover:bg-[#F8FAFD] dark:hover:bg-[#282A2C]'
                  }`}
                >
                  <FileSpreadsheet className="h-5 w-5 text-[#0B57D0] dark:text-[#A8C7FA] shrink-0" />
                  <div>
                    <div className="text-sm font-semibold">Spreadsheet (.csv)</div>
                    <div className="text-xs text-[#5E6368] dark:text-[#9AA0A6]">
                      Best for Google Contacts, Excel, and backups
                    </div>
                  </div>
                </button>
              </div>
            </>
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
          {tab === 'import' ? (
            <button
              type="button"
              disabled={preview.length === 0 || importing}
              onClick={() => void handleConfirmImport()}
              className="h-10 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-medium hover:bg-[#0842A0] disabled:opacity-45 dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer tabular-nums"
            >
              {importing ? 'Importing…' : `Import ${preview.length || ''}`.trim()}
            </button>
          ) : (
            <button
              type="button"
              disabled={exportFiltered.length === 0}
              onClick={handleExport}
              className="h-10 px-6 rounded-full bg-[#0B57D0] text-white text-sm font-medium hover:bg-[#0842A0] disabled:opacity-45 dark:bg-[#A8C7FA] dark:text-[#062E6F] cursor-pointer tabular-nums"
            >
              Export {exportFiltered.length}
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
