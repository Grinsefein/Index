import type {Contact} from '../shared/types.ts';

function makeId(): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID();
  return `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;
}

function unescapeVCard(val: string): string {
  return val
    .replace(/\\n/gi, '\n')
    .replace(/\\,/g, ',')
    .replace(/\\;/g, ';')
    .replace(/\\\\/g, '\\')
    .trim();
}

function escapeVCard(val: string): string {
  return val
    .replace(/\\/g, '\\\\')
    .replace(/\r?\n/g, '\\n')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,');
}

function unfoldVCard(text: string): string[] {
  const rawLines = text.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n');
  const lines: string[] = [];
  for (const line of rawLines) {
    if ((line.startsWith(' ') || line.startsWith('\t')) && lines.length > 0) {
      lines[lines.length - 1] += line.slice(1);
    } else if (line.trim().length > 0) {
      lines.push(line);
    }
  }
  return lines;
}

function extractTypeLabel(params: string, fallback: string): string {
  const match = /TYPE=([^;:]+)/i.exec(params);
  if (!match) return fallback;
  const raw = match[1].split(',')[0].replace(/"/g, '').trim().toLowerCase();
  if (!raw) return fallback;
  if (raw === 'cell' || raw === 'mobile') return 'Mobile';
  if (raw === 'work') return 'Work';
  if (raw === 'home') return 'Home';
  return raw.charAt(0).toUpperCase() + raw.slice(1);
}

function normalizeVCardDate(raw: string): string {
  const s = raw.trim().replace(/^value=date:/i, '');
  if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s;
  if (/^--\d{2}-\d{2}$/.test(s)) return s;
  const compact = /^(\d{4})(\d{2})(\d{2})$/.exec(s);
  if (compact) return `${compact[1]}-${compact[2]}-${compact[3]}`;
  const partial = /^--(\d{2})(\d{2})$/.exec(s);
  if (partial) return `--${partial[1]}-${partial[2]}`;
  return '';
}

export function parseVCard(text: string): Partial<Contact>[] {
  const lines = unfoldVCard(text);
  const results: Partial<Contact>[] = [];
  let current: Partial<Contact> | null = null;

  for (const line of lines) {
    const upper = line.toUpperCase();
    if (upper === 'BEGIN:VCARD') {
      current = {
        firstName: '',
        lastName: '',
        nickname: '',
        organization: '',
        jobTitle: '',
        phones: [],
        emails: [],
        addresses: [],
        websites: [],
        birthday: '',
        anniversaries: [],
        notes: '',
        labelIds: [],
        starred: false,
      };
      continue;
    }
    if (upper === 'END:VCARD') {
      if (current) {
        if (
          current.firstName ||
          current.lastName ||
          current.organization ||
          (current.emails?.length ?? 0) > 0 ||
          (current.phones?.length ?? 0) > 0
        ) {
          results.push(current);
        }
      }
      current = null;
      continue;
    }
    if (!current) continue;

    const colonIdx = line.indexOf(':');
    if (colonIdx === -1) continue;
    const keyPart = line.slice(0, colonIdx);
    const valuePart = line.slice(colonIdx + 1);
    const semiIdx = keyPart.indexOf(';');
    const prop = (semiIdx === -1 ? keyPart : keyPart.slice(0, semiIdx))
      .replace(/^[^.]+\./, '')
      .toUpperCase();
    const params = semiIdx === -1 ? '' : keyPart.slice(semiIdx + 1);

    switch (prop) {
      case 'N': {
        const parts = valuePart.split(';').map(unescapeVCard);
        if (parts[0]) current.lastName = parts[0];
        if (parts[1]) current.firstName = parts[1];
        break;
      }
      case 'FN': {
        const fn = unescapeVCard(valuePart);
        if (!current.firstName && !current.lastName && fn) {
          const split = fn.split(/\s+/);
          current.firstName = split[0] ?? '';
          current.lastName = split.slice(1).join(' ');
        }
        break;
      }
      case 'NICKNAME':
        current.nickname = unescapeVCard(valuePart);
        break;
      case 'ORG':
        current.organization = unescapeVCard(valuePart.split(';')[0] ?? '');
        break;
      case 'TITLE':
        current.jobTitle = unescapeVCard(valuePart);
        break;
      case 'TEL': {
        const val = unescapeVCard(valuePart);
        if (val) {
          current.phones!.push({id: makeId(), label: extractTypeLabel(params, 'Mobile'), value: val});
        }
        break;
      }
      case 'EMAIL': {
        const val = unescapeVCard(valuePart);
        if (val) {
          current.emails!.push({id: makeId(), label: extractTypeLabel(params, 'Work'), value: val});
        }
        break;
      }
      case 'URL': {
        const val = unescapeVCard(valuePart);
        if (val) {
          current.websites!.push({id: makeId(), label: extractTypeLabel(params, 'Website'), value: val});
        }
        break;
      }
      case 'ADR': {
        const p = valuePart.split(';').map(unescapeVCard);
        const street = p[2] ?? '';
        const city = p[3] ?? '';
        const region = p[4] ?? '';
        const postalCode = p[5] ?? '';
        const country = p[6] ?? '';
        if (street || city || region || postalCode || country) {
          current.addresses!.push({
            id: makeId(),
            label: extractTypeLabel(params, 'Home'),
            street,
            city,
            region,
            postalCode,
            country,
          });
        }
        break;
      }
      case 'BDAY':
        current.birthday = normalizeVCardDate(valuePart);
        break;
      case 'ANNIVERSARY': {
        const dt = normalizeVCardDate(valuePart);
        if (dt) {
          current.anniversaries!.push({id: makeId(), label: 'Anniversary', date: dt});
        }
        break;
      }
      case 'NOTE':
        current.notes = current.notes ? `${current.notes}\n${unescapeVCard(valuePart)}` : unescapeVCard(valuePart);
        break;
    }
  }
  return results;
}

export function exportContactsToVCard(contacts: Contact[]): string {
  const blocks = contacts.map((c) => {
    const lines: string[] = [
      'BEGIN:VCARD',
      'VERSION:3.0',
      `UID:${escapeVCard(c.id)}`,
      `N:${escapeVCard(c.lastName)};${escapeVCard(c.firstName)};;;`,
      `FN:${escapeVCard(`${c.firstName} ${c.lastName}`.trim() || c.organization || 'Contact')}`,
    ];
    if (c.nickname) lines.push(`NICKNAME:${escapeVCard(c.nickname)}`);
    if (c.organization) lines.push(`ORG:${escapeVCard(c.organization)}`);
    if (c.jobTitle) lines.push(`TITLE:${escapeVCard(c.jobTitle)}`);
    for (const p of c.phones) {
      lines.push(`TEL;TYPE=${p.label.toUpperCase()}:${escapeVCard(p.value)}`);
    }
    for (const e of c.emails) {
      lines.push(`EMAIL;TYPE=${e.label.toUpperCase()}:${escapeVCard(e.value)}`);
    }
    for (const a of c.addresses) {
      lines.push(
        `ADR;TYPE=${a.label.toUpperCase()}:;;${escapeVCard(a.street)};${escapeVCard(a.city)};${escapeVCard(a.region)};${escapeVCard(a.postalCode)};${escapeVCard(a.country)}`,
      );
    }
    for (const w of c.websites) {
      lines.push(`URL:${escapeVCard(w.value)}`);
    }
    if (c.birthday) lines.push(`BDAY:${c.birthday}`);
    if (c.anniversaries[0]?.date) lines.push(`ANNIVERSARY:${c.anniversaries[0].date}`);
    if (c.notes) lines.push(`NOTE:${escapeVCard(c.notes)}`);
    lines.push('END:VCARD');
    return lines.join('\r\n');
  });
  return blocks.join('\r\n') + (blocks.length ? '\r\n' : '');
}

function parseCsvRows(text: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let field = '';
  let inQuotes = false;

  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    const next = text[i + 1];
    if (inQuotes) {
      if (ch === '"' && next === '"') {
        field += '"';
        i++;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        field += ch;
      }
    } else if (ch === '"') {
      inQuotes = true;
    } else if (ch === ',') {
      row.push(field.trim());
      field = '';
    } else if (ch === '\n' || (ch === '\r' && next === '\n')) {
      if (ch === '\r') i++;
      row.push(field.trim());
      if (row.some((cell) => cell.length > 0)) rows.push(row);
      row = [];
      field = '';
    } else if (ch === '\r') {
      row.push(field.trim());
      if (row.some((cell) => cell.length > 0)) rows.push(row);
      row = [];
      field = '';
    } else {
      field += ch;
    }
  }
  row.push(field.trim());
  if (row.some((cell) => cell.length > 0)) rows.push(row);
  return rows;
}

function csvEscape(value: string): string {
  if (/[",\n\r]/.test(value)) {
    return `"${value.replace(/"/g, '""')}"`;
  }
  return value;
}

export function parseCsvContacts(text: string): Partial<Contact>[] {
  const rows = parseCsvRows(text);
  if (rows.length < 2) return [];
  const headers = rows[0].map((h) => h.toLowerCase().trim());

  const findIdx = (patterns: string[]) =>
    headers.findIndex((h) => patterns.some((p) => h === p || h.includes(p)));

  const firstIdx = findIdx(['first name', 'given name', 'firstname', 'first']);
  const lastIdx = findIdx(['last name', 'family name', 'lastname', 'last']);
  const nameIdx = findIdx(['name', 'full name']);
  const nickIdx = findIdx(['nickname']);
  const orgIdx = findIdx(['organization', 'company', 'org']);
  const titleIdx = findIdx(['job title', 'title', 'role']);
  const phoneIdx = findIdx(['phone 1 - value', 'mobile', 'phone', 'telephone']);
  const emailIdx = findIdx(['e-mail 1 - value', 'email', 'e-mail']);
  const bdayIdx = findIdx(['birthday', 'bday', 'birth']);
  const notesIdx = findIdx(['notes', 'note']);

  const parsed: Partial<Contact>[] = [];
  for (let i = 1; i < rows.length; i++) {
    const r = rows[i];
    const get = (idx: number) => (idx >= 0 ? (r[idx] ?? '').trim() : '');
    let firstName = get(firstIdx);
    let lastName = get(lastIdx);
    if (!firstName && !lastName && nameIdx >= 0) {
      const full = get(nameIdx).split(/\s+/);
      firstName = full[0] ?? '';
      lastName = full.slice(1).join(' ');
    }
    const phone = get(phoneIdx);
    const email = get(emailIdx);
    const organization = get(orgIdx);
    if (!firstName && !lastName && !organization && !phone && !email) continue;

    parsed.push({
      firstName,
      lastName,
      nickname: get(nickIdx),
      organization,
      jobTitle: get(titleIdx),
      phones: phone ? [{id: makeId(), label: 'Mobile', value: phone}] : [],
      emails: email ? [{id: makeId(), label: 'Work', value: email}] : [],
      addresses: [],
      websites: [],
      birthday: normalizeVCardDate(get(bdayIdx)),
      anniversaries: [],
      notes: get(notesIdx),
      labelIds: [],
      starred: false,
    });
  }
  return parsed;
}

export function exportContactsToCsv(contacts: Contact[]): string {
  const header = [
    'First Name',
    'Last Name',
    'Nickname',
    'Organization',
    'Job Title',
    'Phone',
    'Email',
    'Birthday',
    'Notes',
  ];
  const lines = [header.join(',')];
  for (const c of contacts) {
    lines.push(
      [
        c.firstName,
        c.lastName,
        c.nickname,
        c.organization,
        c.jobTitle,
        c.phones[0]?.value ?? '',
        c.emails[0]?.value ?? '',
        c.birthday,
        c.notes,
      ]
        .map(csvEscape)
        .join(','),
    );
  }
  return lines.join('\r\n') + '\r\n';
}

export function downloadTextFile(filename: string, content: string, mimeType: string): void {
  const blob = new Blob([content], {type: mimeType});
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
