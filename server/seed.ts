import crypto from 'crypto';
import type {Contact, ContactLabel, Interaction, Reminder} from '../src/shared/types.ts';
import {hashPassword} from './auth.ts';

export interface StoredUser {
  id: string;
  name: string;
  email: string;
  passwordHash: string;
  role: 'admin' | 'member';
  avatarColor: string;
  createdAt: string;
}

function isoOffsetDays(days: number): string {
  const d = new Date();
  d.setHours(12, 0, 0, 0);
  d.setDate(d.getDate() + days);
  return d.toISOString();
}

function dateOffsetDays(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

function birthdayOffsetDays(days: number, birthYear: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${birthYear}-${m}-${day}`;
}

export function buildDemoData(ownerId: string, ownerName: string): {
  extraMembers: StoredUser[];
  labels: ContactLabel[];
  contacts: Contact[];
  interactions: Interaction[];
  reminders: Reminder[];
} {
  const now = new Date().toISOString();

  // Create two local workspace member accounts with random inaccessible passwords until reset by admin
  // so shared labels immediately demonstrate real team/family sharing.
  const memberMayaId = crypto.randomUUID();
  const memberTomId = crypto.randomUUID();

  const extraMembers: StoredUser[] = [
    {
      id: memberMayaId,
      name: 'Maya Lin',
      email: 'maya.lin@household.local',
      passwordHash: hashPassword(crypto.randomBytes(24).toString('hex')),
      role: 'member',
      avatarColor: '#0F766E',
      createdAt: now,
    },
    {
      id: memberTomId,
      name: 'Tom Berger',
      email: 'tom.berger@studio.local',
      passwordHash: hashPassword(crypto.randomBytes(24).toString('hex')),
      role: 'member',
      avatarColor: '#7C3AED',
      createdAt: now,
    },
  ];

  const lblFamily = crypto.randomUUID();
  const lblTeam = crypto.randomUUID();
  const lblClients = crypto.randomUUID();
  const lblFriends = crypto.randomUUID();

  const labels: ContactLabel[] = [
    {
      id: lblFamily,
      name: 'Family',
      color: '#146C2E',
      ownerId,
      isShared: true,
      memberIds: [ownerId, memberMayaId],
      updatedAt: now,
    },
    {
      id: lblTeam,
      name: 'Product Team',
      color: '#0B57D0',
      ownerId,
      isShared: true,
      memberIds: [ownerId, memberTomId],
      updatedAt: now,
    },
    {
      id: lblClients,
      name: 'Key Clients',
      color: '#B06000',
      ownerId,
      isShared: false,
      memberIds: [ownerId],
      updatedAt: now,
    },
    {
      id: lblFriends,
      name: 'Close Friends',
      color: '#6D28D9',
      ownerId,
      isShared: false,
      memberIds: [ownerId],
      updatedAt: now,
    },
  ];

  const cElena = crypto.randomUUID();
  const cMarcus = crypto.randomUUID();
  const cAmara = crypto.randomUUID();
  const cJulian = crypto.randomUUID();
  const cSofia = crypto.randomUUID();
  const cDavid = crypto.randomUUID();
  const cHannah = crypto.randomUUID();
  const cNoah = crypto.randomUUID();
  const cPriya = crypto.randomUUID();
  const cElenaDup = crypto.randomUUID();
  const cMarcusDup = crypto.randomUUID();
  const cTrashed = crypto.randomUUID();

  const contacts: Contact[] = [
    {
      id: cElena,
      ownerId,
      firstName: 'Elena',
      lastName: 'Rostova',
      nickname: 'Lena',
      organization: 'Nordic Freight Systems',
      jobTitle: 'VP of Operations',
      phones: [
        {id: crypto.randomUUID(), label: 'Mobile', value: '+44 20 7946 0821'},
        {id: crypto.randomUUID(), label: 'Work', value: '+44 20 7946 0104'},
      ],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'elena.rostova@nordicfreight.example'}],
      addresses: [
        {
          id: crypto.randomUUID(),
          label: 'Work',
          street: '14 Bishopsgate',
          city: 'London',
          region: 'Greater London',
          postalCode: 'EC2N 4BQ',
          country: 'United Kingdom',
        },
      ],
      websites: [{id: crypto.randomUUID(), label: 'Work', value: 'https://nordicfreight.example'}],
      birthday: birthdayOffsetDays(2, 1993),
      anniversaries: [{id: crypto.randomUUID(), label: 'Work Anniversary', date: birthdayOffsetDays(18, 2021)}],
      notes: 'Prefers concise morning check-ins. Planning Q1 logistics summit in Copenhagen.',
      labelIds: [lblClients, lblTeam],
      starred: true,
      photoUrl: '/src/assets/images/avatar_elena_rostova_1797811272815.jpg',
      avatarColor: '#0B57D0',
      trashedAt: null,
      createdAt: isoOffsetDays(-90),
      updatedAt: isoOffsetDays(-1),
    },
    {
      id: cMarcus,
      ownerId,
      firstName: 'Marcus',
      lastName: 'Chen',
      nickname: '',
      organization: 'Kinbook Studio',
      jobTitle: 'Staff Android Engineer',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+1 415 555 0194'}],
      emails: [
        {id: crypto.randomUUID(), label: 'Work', value: 'marcus.chen@kinbook.example'},
        {id: crypto.randomUUID(), label: 'Home', value: 'mchen.sf@mail.example'},
      ],
      addresses: [
        {
          id: crypto.randomUUID(),
          label: 'Home',
          street: '742 Valencia St',
          city: 'San Francisco',
          region: 'CA',
          postalCode: '94110',
          country: 'United States',
        },
      ],
      websites: [],
      birthday: birthdayOffsetDays(0, 1990),
      anniversaries: [],
      notes: 'Leading Material 3 Expressive motion polish and offline sync testing.',
      labelIds: [lblTeam],
      starred: true,
      photoUrl: '/src/assets/images/avatar_marcus_chen_1797811271276.jpg',
      avatarColor: '#0F766E',
      trashedAt: null,
      createdAt: isoOffsetDays(-120),
      updatedAt: isoOffsetDays(-2),
    },
    {
      id: cAmara,
      ownerId,
      firstName: 'Amara',
      lastName: 'Okafor',
      nickname: 'Amy',
      organization: 'Solstice Architecture',
      jobTitle: 'Principal Architect',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+44 7700 900412'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'amara@solstice-arch.example'}],
      addresses: [],
      websites: [{id: crypto.randomUUID(), label: 'Portfolio', value: 'https://solstice-arch.example'}],
      birthday: birthdayOffsetDays(9, 1996),
      anniversaries: [{id: crypto.randomUUID(), label: 'Wedding', date: birthdayOffsetDays(-6, 2022)}],
      notes: 'Loves pour-over coffee and architectural monographs. Send gallery invite next month.',
      labelIds: [lblFriends, lblClients],
      starred: true,
      photoUrl: '/src/assets/images/avatar_amara_okafor_1797811271362.jpg',
      avatarColor: '#146C2E',
      trashedAt: null,
      createdAt: isoOffsetDays(-65),
      updatedAt: isoOffsetDays(-3),
    },
    {
      id: cJulian,
      ownerId,
      firstName: 'Julian',
      lastName: 'Weber',
      nickname: 'Jules',
      organization: 'Alpen Audio GmbH',
      jobTitle: 'Acoustic Designer',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+49 89 5550 2841'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'julian.weber@alpenaudio.example'}],
      addresses: [
        {
          id: crypto.randomUUID(),
          label: 'Work',
          street: 'Maximilianstraße 35',
          city: 'Munich',
          region: 'Bavaria',
          postalCode: '80539',
          country: 'Germany',
        },
      ],
      websites: [],
      birthday: birthdayOffsetDays(14, 1984),
      anniversaries: [],
      notes: 'Visiting London late January. Interested in studio monitor feedback.',
      labelIds: [lblClients],
      starred: false,
      photoUrl: '/src/assets/images/avatar_julian_weber_1797811270518.jpg',
      avatarColor: '#374151',
      trashedAt: null,
      createdAt: isoOffsetDays(-50),
      updatedAt: isoOffsetDays(-4),
    },
    {
      id: cSofia,
      ownerId,
      firstName: 'Sofia',
      lastName: 'Alvarez',
      nickname: 'Sofi',
      organization: 'Family',
      jobTitle: 'Sister',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+34 612 555 883'}],
      emails: [{id: crypto.randomUUID(), label: 'Home', value: 'sofia.alvarez@home.example'}],
      addresses: [],
      websites: [],
      birthday: birthdayOffsetDays(5, 1995),
      anniversaries: [{id: crypto.randomUUID(), label: 'Housewarming', date: birthdayOffsetDays(22, 2024)}],
      notes: 'Vegetarian dinner ideas for Sunday family gathering.',
      labelIds: [lblFamily, lblFriends],
      starred: true,
      photoUrl: '',
      avatarColor: '#BE185D',
      trashedAt: null,
      createdAt: isoOffsetDays(-200),
      updatedAt: isoOffsetDays(-2),
    },
    {
      id: cDavid,
      ownerId,
      firstName: 'David',
      lastName: 'Kowalski',
      nickname: '',
      organization: 'Riverbend Pediatric Clinic',
      jobTitle: 'Family Physician',
      phones: [{id: crypto.randomUUID(), label: 'Clinic', value: '+44 20 7946 0332'}],
      emails: [],
      addresses: [],
      websites: [],
      birthday: '',
      anniversaries: [],
      notes: 'Annual checkup clinic hours: Mon–Fri 08:30 to 17:00.',
      labelIds: [lblFamily],
      starred: false,
      photoUrl: '',
      avatarColor: '#0369A1',
      trashedAt: null,
      createdAt: isoOffsetDays(-140),
      updatedAt: isoOffsetDays(-10),
    },
    {
      id: cHannah,
      ownerId,
      firstName: 'Hannah',
      lastName: 'Lindqvist',
      nickname: '',
      organization: 'Kinbook Studio',
      jobTitle: 'Product Designer',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+46 70 555 0147'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'hannah@kinbook.example'}],
      addresses: [],
      websites: [],
      birthday: birthdayOffsetDays(-3, 1992),
      anniversaries: [],
      notes: 'Owns typography and dark-mode contrast reviews.',
      labelIds: [lblTeam],
      starred: false,
      photoUrl: '',
      avatarColor: '#6D28D9',
      trashedAt: null,
      createdAt: isoOffsetDays(-80),
      updatedAt: isoOffsetDays(-5),
    },
    {
      id: cNoah,
      ownerId,
      firstName: 'Noah',
      lastName: 'Patel',
      nickname: '',
      organization: 'Greenway Bakery',
      jobTitle: 'Founder',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+44 7700 900118'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'noah@greenwaybakery.example'}],
      addresses: [],
      websites: [],
      birthday: birthdayOffsetDays(26, 1988),
      anniversaries: [],
      notes: 'Great sourdough catering for studio workshops.',
      labelIds: [lblFriends],
      starred: false,
      photoUrl: '',
      avatarColor: '#B06000',
      trashedAt: null,
      createdAt: isoOffsetDays(-35),
      updatedAt: isoOffsetDays(-6),
    },
    {
      id: cPriya,
      ownerId,
      firstName: 'Priya',
      lastName: 'Nair',
      nickname: '',
      organization: 'Harbor Legal',
      jobTitle: 'Contract Counsel',
      phones: [],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'priya.nair@harborlegal.example'}],
      addresses: [],
      websites: [],
      birthday: '',
      anniversaries: [],
      notes: 'Missing phone number — ask during next contract review.',
      labelIds: [lblClients],
      starred: false,
      photoUrl: '',
      avatarColor: '#0F766E',
      trashedAt: null,
      createdAt: isoOffsetDays(-25),
      updatedAt: isoOffsetDays(-7),
    },
    // Intentional duplicate #1 (matches Elena Rostova email & phone) to showcase Merge & Fix
    {
      id: cElenaDup,
      ownerId,
      firstName: 'Elena',
      lastName: 'Rostova',
      nickname: '',
      organization: 'Nordic Freight',
      jobTitle: 'Operations Lead',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '+442079460821'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'elena.rostova@nordicfreight.example'}],
      addresses: [],
      websites: [],
      birthday: '',
      anniversaries: [],
      notes: 'Imported from legacy conference badge list.',
      labelIds: [lblClients],
      starred: false,
      photoUrl: '',
      avatarColor: '#1D4ED8',
      trashedAt: null,
      createdAt: isoOffsetDays(-14),
      updatedAt: isoOffsetDays(-14),
    },
    // Intentional duplicate #2 (matches Marcus Chen phone)
    {
      id: cMarcusDup,
      ownerId,
      firstName: 'M.',
      lastName: 'Chen',
      nickname: 'Marcus',
      organization: '',
      jobTitle: '',
      phones: [{id: crypto.randomUUID(), label: 'Mobile', value: '(415) 555-0194'}],
      emails: [{id: crypto.randomUUID(), label: 'Personal', value: 'marcus.old@mail.example'}],
      addresses: [],
      websites: [],
      birthday: '',
      anniversaries: [],
      notes: 'Old phone backup entry.',
      labelIds: [],
      starred: false,
      photoUrl: '',
      avatarColor: '#475569',
      trashedAt: null,
      createdAt: isoOffsetDays(-40),
      updatedAt: isoOffsetDays(-40),
    },
    // One contact already in Trash so Trash recovery is immediately testable
    {
      id: cTrashed,
      ownerId,
      firstName: 'Liam',
      lastName: 'O’Connor',
      nickname: '',
      organization: 'Former Vendor Co.',
      jobTitle: 'Account Manager',
      phones: [{id: crypto.randomUUID(), label: 'Work', value: '+353 1 555 0129'}],
      emails: [{id: crypto.randomUUID(), label: 'Work', value: 'liam@formervendor.example'}],
      addresses: [],
      websites: [],
      birthday: '',
      anniversaries: [],
      notes: 'Contract wrapped up last quarter.',
      labelIds: [],
      starred: false,
      photoUrl: '',
      avatarColor: '#64748B',
      trashedAt: isoOffsetDays(-3),
      createdAt: isoOffsetDays(-200),
      updatedAt: isoOffsetDays(-3),
    },
  ];

  const interactions: Interaction[] = [
    {
      id: crypto.randomUUID(),
      contactId: cElena,
      authorId: ownerId,
      authorName: ownerName,
      type: 'call',
      summary: 'Confirmed Q1 shipping timeline and agreed to share the revised forecast PDF before Friday.',
      occurredAt: isoOffsetDays(-2),
    },
    {
      id: crypto.randomUUID(),
      contactId: cElena,
      authorId: ownerId,
      authorName: ownerName,
      type: 'meeting',
      summary: 'Intro coffee in London — discussed multi-warehouse rollout and regional team handoffs.',
      occurredAt: isoOffsetDays(-16),
    },
    {
      id: crypto.randomUUID(),
      contactId: cMarcus,
      authorId: ownerId,
      authorName: ownerName,
      type: 'note',
      summary: 'Shared updated swipe gesture curve specs for Android PWA testing.',
      occurredAt: isoOffsetDays(-1),
    },
    {
      id: crypto.randomUUID(),
      contactId: cAmara,
      authorId: ownerId,
      authorName: ownerName,
      type: 'email',
      summary: 'Sent reference photos for the daylight studio renovation proposal.',
      occurredAt: isoOffsetDays(-5),
    },
    {
      id: crypto.randomUUID(),
      contactId: cSofia,
      authorId: ownerId,
      authorName: ownerName,
      type: 'message',
      summary: 'Coordinated cake pickup and birthday dinner reservation for next week.',
      occurredAt: isoOffsetDays(-1),
    },
  ];

  const reminders: Reminder[] = [
    {
      id: crypto.randomUUID(),
      contactId: cElena,
      ownerId,
      title: 'Send Q1 forecast summary',
      dueDate: dateOffsetDays(-2), // Overdue
      completed: false,
      recurrence: 'none',
      createdAt: isoOffsetDays(-7),
      updatedAt: isoOffsetDays(-7),
    },
    {
      id: crypto.randomUUID(),
      contactId: cMarcus,
      ownerId,
      title: 'Wish happy birthday & review PWA build',
      dueDate: dateOffsetDays(0), // Today
      completed: false,
      recurrence: 'none',
      createdAt: isoOffsetDays(-3),
      updatedAt: isoOffsetDays(-3),
    },
    {
      id: crypto.randomUUID(),
      contactId: cAmara,
      ownerId,
      title: 'Monthly studio catch-up call',
      dueDate: dateOffsetDays(4), // Upcoming
      completed: false,
      recurrence: 'monthly',
      createdAt: isoOffsetDays(-10),
      updatedAt: isoOffsetDays(-10),
    },
    {
      id: crypto.randomUUID(),
      contactId: cJulian,
      ownerId,
      title: 'Confirm London coffee date',
      dueDate: dateOffsetDays(11),
      completed: false,
      recurrence: 'none',
      createdAt: isoOffsetDays(-4),
      updatedAt: isoOffsetDays(-4),
    },
    {
      id: crypto.randomUUID(),
      contactId: cSofia,
      ownerId,
      title: 'Order birthday flowers',
      dueDate: dateOffsetDays(2),
      completed: false,
      recurrence: 'yearly',
      createdAt: isoOffsetDays(-5),
      updatedAt: isoOffsetDays(-5),
    },
  ];

  return {extraMembers, labels, contacts, interactions, reminders};
}
