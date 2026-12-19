const TZ = 'Asia/Kolkata';

export const inr = (n?: number | null) =>
  n === undefined || n === null ? '-' : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n);

export const fmtDate = (d?: string | null) =>
  d ? new Date(d.length === 10 ? d + 'T00:00:00' : d).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : '-';

export const fmtDateTime = (d?: string | null) =>
  d ? new Date(d).toLocaleString('en-IN', { timeZone: TZ, weekday: 'short', day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' }) : '-';

export const fmtTime = (d: string) => new Date(d).toLocaleTimeString('en-IN', { timeZone: TZ, hour: 'numeric', minute: '2-digit' });

export const label = (s?: string | null) =>
  !s ? '' : s.replace(/_/g, ' ').toLowerCase().replace(/(^|\s)\S/g, (c) => c.toUpperCase());

export function age(dob?: string, months?: number) {
  let m = months;
  if (dob) {
    const d = new Date(dob);
    const now = new Date();
    m = (now.getFullYear() - d.getFullYear()) * 12 + now.getMonth() - d.getMonth();
  }
  if (m === undefined || m === null || isNaN(m)) return '';
  if (m < 12) return `${m} mo`;
  const y = Math.floor(m / 12);
  const r = m % 12;
  return r ? `${y} yr ${r} mo` : `${y} yr`;
}

export const timeAgo = (d: string) => {
  const s = (Date.now() - new Date(d).getTime()) / 1000;
  if (s < 60) return 'just now';
  if (s < 3600) return `${Math.floor(s / 60)}m ago`;
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`;
  if (s < 86400 * 30) return `${Math.floor(s / 86400)}d ago`;
  return fmtDate(d);
};

/** yyyy-mm-dd for a date offset from today (local time). */
export const isoDay = (offset = 0) => {
  const d = new Date();
  d.setDate(d.getDate() + offset);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};

export const ANIMAL_TYPES = ['DOG', 'CAT', 'BIRD', 'RABBIT', 'FISH', 'HAMSTER', 'GUINEA_PIG', 'TURTLE', 'HORSE', 'COW', 'GOAT', 'OTHER'];
export const MARKET_TYPES = ['DOG', 'CAT', 'BIRD', 'RABBIT', 'FISH', 'HAMSTER', 'GUINEA_PIG'];
export const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
export const CONSULT_TYPES = ['IN_CLINIC', 'HOME_VISIT', 'ONLINE'];
