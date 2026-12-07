// Loco Otro shared constants and small helpers.
export const PHONE_DISPLAY = '+91 89565 75607';
export const PHONE_TEL = '+918956575607';
export const WHATSAPP_URL = 'https://wa.me/918956575607';
export const MAPS_URL = 'https://www.google.com/maps/place/?q=place_id:ChIJMxgKMCK_wjsRvUtgTVG0c6c';
export const DINEOUT_URL = 'https://www.swiggy.com/restaurants/loco-otro-aundh-pune-774096/dineout';
export const ADDRESS = 'Aquila, next to Kirloskar House, Anand Park, Aundh, Pune, Maharashtra 411067';
export const ARRIVAL_NOTE = 'We are on the 1st and 2nd floor of the Aquila building, next to Kirloskar House. Valet is at the entrance.';

export const HOURS: { day: string; hours: string }[] = [
  { day: 'Monday', hours: '8 am to 12 am' },
  { day: 'Tuesday', hours: '12 pm to 12 am' },
  { day: 'Wednesday', hours: '8 am to 12 am' },
  { day: 'Thursday', hours: '8 am to 12 am' },
  { day: 'Friday', hours: '8 am to 12 am' },
  { day: 'Saturday', hours: '8 am to 12 am' },
  { day: 'Sunday', hours: '8 am to 12 am' },
];

export const RATING = { average: 4.5, count: 1294, histogram: { 5: 891, 4: 268, 3: 66, 2: 31, 1: 38 } as Record<number, number> };

export const WORKFLOW_LABEL: Record<string, string> = {
  table: 'table booking',
  brunch: 'Sunday brunch',
  pickup: 'pickup order',
};

/** Indian-grouped rupees, e.g. 125000 -> ₹1,25,000. */
export const inr = (n: number | null | undefined): string =>
  '₹' + new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(Number(n ?? 0));

/** yyyy-MM-dd in the browser's local calendar. */
export const isoDate = (d: Date): string => {
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
};

export const addDays = (d: Date, n: number): Date => {
  const x = new Date(d);
  x.setDate(x.getDate() + n);
  return x;
};

export const parseIso = (s: string): Date => new Date(`${s}T00:00:00`);

export const prettyDate = (s: string): string =>
  parseIso(s).toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' });

/** "19:30" -> "7:30 pm" */
export const prettyTime = (t: string): string => {
  const [h, m] = t.split(':').map(Number);
  const suffix = h >= 12 ? 'pm' : 'am';
  const hh = h % 12 === 0 ? 12 : h % 12;
  return `${hh}:${String(m).padStart(2, '0')} ${suffix}`;
};

export const cleanPhone = (s: string): string => s.replace(/[\s-]/g, '');
export const isValidPhone = (s: string): boolean => /^(?:\+?91|0)?[6-9]\d{9}$/.test(cleanPhone(s));

/** Mon-Sun face by IST hour: 8:00 to 16:59 is the Dia face, otherwise Noche. */
export const isDayHourIST = (): boolean => {
  const h = Number(new Intl.DateTimeFormat('en-GB', { hour: 'numeric', hour12: false, timeZone: 'Asia/Kolkata' }).format(new Date()));
  return h >= 8 && h < 17;
};
