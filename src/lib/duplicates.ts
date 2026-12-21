import type {Contact} from '../shared/types.ts';
import {normalizePhone} from './format.ts';

export interface DuplicateGroup {
  key: string;
  reason: string;
  contacts: Contact[];
}

export interface CleanupSuggestion {
  id: string;
  contact: Contact;
  issue: string;
  recommendation: string;
}

export function findDuplicateGroups(
  contacts: Contact[],
  dismissedKeys: string[],
): DuplicateGroup[] {
  const active = contacts.filter((c) => !c.trashedAt);
  const dismissed = new Set(dismissedKeys);
  const visitedPairs = new Set<string>();
  const parent = new Map<string, string>();

  const find = (x: string): string => {
    const p = parent.get(x) ?? x;
    if (p === x) return x;
    const root = find(p);
    parent.set(x, root);
    return root;
  };
  const union = (a: string, b: string) => {
    const ra = find(a);
    const rb = find(b);
    if (ra !== rb) parent.set(rb, ra);
  };

  const reasons = new Map<string, Set<string>>();
  const recordReason = (a: string, b: string, label: string) => {
    const key = [a, b].sort().join('|');
    if (visitedPairs.has(key)) {
      reasons.get(key)?.add(label);
      return;
    }
    visitedPairs.add(key);
    reasons.set(key, new Set([label]));
    union(a, b);
  };

  const emailMap = new Map<string, string[]>();
  const phoneMap = new Map<string, string[]>();
  const nameMap = new Map<string, string[]>();

  for (const c of active) {
    parent.set(c.id, c.id);
    for (const e of c.emails) {
      const k = e.value.trim().toLowerCase();
      if (k) {
        const list = emailMap.get(k) ?? [];
        list.push(c.id);
        emailMap.set(k, list);
      }
    }
    for (const p of c.phones) {
      const digits = normalizePhone(p.value);
      // Compare trailing 9 digits to match different country code formatting
      const k = digits.length >= 7 ? digits.slice(-9) : '';
      if (k) {
        const list = phoneMap.get(k) ?? [];
        list.push(c.id);
        phoneMap.set(k, list);
      }
    }
    const fullName = `${c.firstName} ${c.lastName}`.trim().toLowerCase();
    if (fullName.length >= 4) {
      const list = nameMap.get(fullName) ?? [];
      list.push(c.id);
      nameMap.set(fullName, list);
    }
  }

  for (const [, ids] of emailMap) {
    for (let i = 1; i < ids.length; i++) recordReason(ids[0], ids[i], 'Matching email');
  }
  for (const [, ids] of phoneMap) {
    for (let i = 1; i < ids.length; i++) recordReason(ids[0], ids[i], 'Matching phone');
  }
  for (const [, ids] of nameMap) {
    for (let i = 1; i < ids.length; i++) recordReason(ids[0], ids[i], 'Matching name');
  }

  const byRoot = new Map<string, Contact[]>();
  for (const c of active) {
    const r = find(c.id);
    const list = byRoot.get(r) ?? [];
    list.push(c);
    byRoot.set(r, list);
  }

  const groups: DuplicateGroup[] = [];
  for (const list of byRoot.values()) {
    if (list.length < 2) continue;
    const key = list
      .map((c) => c.id)
      .sort()
      .join('__');
    if (dismissed.has(key)) continue;

    const reasonSet = new Set<string>();
    for (let i = 0; i < list.length; i++) {
      for (let j = i + 1; j < list.length; j++) {
        const pk = [list[i].id, list[j].id].sort().join('|');
        const rs = reasons.get(pk);
        if (rs) rs.forEach((r) => reasonSet.add(r));
      }
    }
    groups.push({
      key,
      reason: Array.from(reasonSet).join(' · ') || 'Possible duplicate',
      contacts: list.sort((a, b) => {
        const score = (x: Contact) =>
          (x.photoUrl ? 3 : 0) +
          (x.birthday ? 2 : 0) +
          x.emails.length +
          x.phones.length +
          x.addresses.length;
        return score(b) - score(a);
      }),
    });
  }
  return groups;
}

export function buildMergedContact(primary: Contact, others: Contact[]): Contact {
  const all = [primary, ...others];

  const dedupeLabeled = <T extends {value: string}>(lists: T[][], normalize: (v: string) => string): T[] => {
    const seen = new Set<string>();
    const out: T[] = [];
    for (const list of lists) {
      for (const item of list) {
        const key = normalize(item.value);
        if (!key || seen.has(key)) continue;
        seen.add(key);
        out.push(item);
      }
    }
    return out;
  };

  const uniqueNotes = Array.from(new Set(all.map((c) => c.notes.trim()).filter(Boolean)));
  const uniqueLabels = Array.from(new Set(all.flatMap((c) => c.labelIds)));
  const uniqueAddresses = all.flatMap((c) => c.addresses).filter((addr, idx, arr) => {
    const key = `${addr.street}|${addr.city}|${addr.postalCode}`.toLowerCase();
    return arr.findIndex((x) => `${x.street}|${x.city}|${x.postalCode}`.toLowerCase() === key) === idx;
  });
  const uniqueAnniversaries = all.flatMap((c) => c.anniversaries).filter((ann, idx, arr) => {
    return arr.findIndex((x) => x.date === ann.date && x.label.toLowerCase() === ann.label.toLowerCase()) === idx;
  });

  return {
    ...primary,
    firstName: all.find((c) => c.firstName.trim().length > 2)?.firstName || primary.firstName,
    lastName: all.find((c) => c.lastName.trim().length > 0)?.lastName || primary.lastName,
    nickname: all.find((c) => c.nickname.trim())?.nickname || '',
    organization: all.find((c) => c.organization.trim().length > 0)?.organization || '',
    jobTitle: all.find((c) => c.jobTitle.trim().length > 0)?.jobTitle || '',
    photoUrl: all.find((c) => c.photoUrl)?.photoUrl || '',
    birthday: all.find((c) => c.birthday)?.birthday || '',
    starred: all.some((c) => c.starred),
    phones: dedupeLabeled(
      all.map((c) => c.phones),
      (v) => normalizePhone(v).slice(-9) || v.toLowerCase(),
    ),
    emails: dedupeLabeled(
      all.map((c) => c.emails),
      (v) => v.trim().toLowerCase(),
    ),
    websites: dedupeLabeled(
      all.map((c) => c.websites),
      (v) => v.trim().toLowerCase(),
    ),
    addresses: uniqueAddresses,
    anniversaries: uniqueAnniversaries,
    labelIds: uniqueLabels,
    notes: uniqueNotes.join('\n\n'),
  };
}

export function findCleanupSuggestions(contacts: Contact[]): CleanupSuggestion[] {
  const out: CleanupSuggestion[] = [];
  for (const c of contacts) {
    if (c.trashedAt) continue;
    if (c.phones.length === 0 && c.emails.length === 0) {
      out.push({
        id: `${c.id}-no-reach`,
        contact: c,
        issue: 'Missing phone & email',
        recommendation: 'Add a phone number or email address so you can reach out.',
      });
    } else if (c.phones.length === 0) {
      out.push({
        id: `${c.id}-no-phone`,
        contact: c,
        issue: 'Missing phone number',
        recommendation: 'Add a mobile number to enable one-swipe call and text.',
      });
    } else if (c.emails.length === 0) {
      out.push({
        id: `${c.id}-no-email`,
        contact: c,
        issue: 'Missing email address',
        recommendation: 'Add an email address for quick messages and invites.',
      });
    }
  }
  return out;
}
