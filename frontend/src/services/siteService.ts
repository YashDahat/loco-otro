// Typed client for the Loco Otro site endpoints (backend com.webappfoundation.site.*).
import apiClient from '@/api/client';
import type { OrderDto } from '@/types/order';
import type { CatalogItemDto } from '@/types/catalog';
import type { BulkUploadResult } from '@/types/bulkUpload';

export type DayPart = 'DAY' | 'NIGHT' | 'ALL';

export interface MenuItem {
  id: number;
  itemType: string;
  slug: string;
  name: string;
  description?: string | null;
  price: number;
  category?: string | null;
  imageUrl?: string | null;
  workflowCode: string;
  active: boolean;
  veg: boolean;
  tags: string[];
  dayPart: DayPart;
  priceConfirmed: boolean;
  lunchSet: boolean;
  ageRestricted: boolean;
  priceNote?: string | null;
  sortOrder: number;
}

export interface Slot { time: string; available: boolean; coversLeft?: number | null }

export interface BlackoutDate { id: number; blackoutDate: string; workflowCode?: string | null; reason?: string | null }

export interface BookingRules {
  today: string;
  maxDaysAhead: number;
  slotMinutes: number;
  lastSlot: string;
  standardPartyMin: number;
  standardPartyMax: number;
  groupPartyMin: number;
  groupPartyMax: number;
  notesMax: number;
  occasions: string[];
  seatings: string[];
  blackoutDates: BlackoutDate[];
}

export interface PickupRules {
  today: string;
  maxDaysAhead: number;
  slotMinutes: number;
  leadMinutes: number;
  lastSlot: string;
  lunchDays: string[];
  lunchStart: string;
  lunchEnd: string;
  notesMax: number;
}

export interface BrunchDate {
  id: number;
  date: string;
  seatCap: number;
  seatsSold: number;
  seatsLeft: number;
  soldOut: boolean;
  bookingOpen: boolean;
  bookingClosesAt: string;
  menuNote?: string | null;
  active: boolean;
}

export interface BarTap { id: number; name: string; style?: string | null; note?: string | null; available: boolean; sortOrder: number }
export interface SiteFact { id: number; factKey: string; label?: string | null; factValue: string; sortOrder: number }
export interface EarnRule { eventType: string; label: string; coins: number; perDayCap?: number | null; onceOnly?: boolean }
export interface DoneSuggestion { id: number; text: string; category?: string | null; publicNote?: string | null; updatedAt: string }
export interface Suggestion { id: number; userId?: number; text: string; category?: string | null; status: 'NEW' | 'PLANNED' | 'DONE'; publicNote?: string | null; createdAt: string; updatedAt?: string }

export interface GettingStarted {
  triedTable: boolean;
  triedBrunch: boolean;
  triedPickup: boolean;
  leftFeedback: boolean;
  reviewedItem: boolean;
  madeSuggestion: boolean;
  addedFavourite: boolean;
  completed: number;
  total: number;
  nextBooking?: { orderId: number; orderNumber: string; workflowCode: string; stageCode?: string | null; date?: string | null; time?: string | null; partySize?: number | null; seats?: number | null } | null;
  lastPickupOrderId?: number | null;
}

export interface Favourite { itemType: string; itemId: number; createdAt: string; item?: CatalogItemDto | null }

export interface SiteStage {
  code: string;
  label: string;
  ordinal: number;
  initial: boolean;
  onPaidEntry: boolean;
  terminal: boolean;
  cancellable: boolean;
  refundPolicy?: string | null;
  refundPercent?: number | null;
  targetMinutes?: number | null;
}

export interface SiteOrderDetail {
  orderId: number;
  workflowCode: string;
  date?: string | null;
  time?: string | null;
  seating?: string | null;
  partySize?: number | null;
  seats?: number | null;
  occasion?: string | null;
  name?: string | null;
  phone?: string | null;
  teamName?: string | null;
  notes?: string | null;
  ageConfirmed?: boolean | null;
  createdAt?: string | null;
}

export interface SiteOrderView {
  order: OrderDto;
  details?: SiteOrderDetail | null;
  workflowLabel?: string | null;
  stages: SiteStage[];
  history: { stageCode: string; stageLabel?: string | null; enteredAt: string }[];
}

export interface SiteOrderDetails {
  date?: string;
  time?: string;
  seating?: string;
  partySize?: number;
  occasion?: string;
  name?: string;
  phone?: string;
  teamName?: string;
  notes?: string;
  ageConfirmed?: boolean;
}

export interface SiteOrderRequest {
  items: { itemType: string; itemId: number; quantity: number }[];
  branchId?: number | null;
  paymentMode?: 'ONLINE' | 'PAY_AT_COUNTER';
  connectorSelections?: Record<string, string>;
  details: SiteOrderDetails;
}

const get = <T,>(url: string, params?: Record<string, unknown>) => apiClient.get<T>(url, { params }).then((r) => r.data);

export const siteService = {
  menu: (workflowCode?: string) => get<MenuItem[]>('/api/v1/menu', workflowCode ? { workflowCode } : undefined),
  bookingRules: () => get<BookingRules>('/api/v1/booking/rules'),
  bookingSlots: (date: string, seating: string, partySize: number) =>
    get<Slot[]>('/api/v1/booking/slots', { date, seating, partySize }),
  brunchDates: () => get<BrunchDate[]>('/api/v1/brunch/dates'),
  pickupRules: () => get<PickupRules>('/api/v1/pickup/rules'),
  pickupSlots: (date: string, lunch: boolean) => get<Slot[]>('/api/v1/pickup/slots', { date, lunch }),
  barBoard: () => get<BarTap[]>('/api/v1/bar-board'),
  siteFacts: () => get<SiteFact[]>('/api/v1/site-facts'),
  earnRules: () => get<EarnRule[]>('/api/v1/earn-rules'),
  doneSuggestions: () => get<DoneSuggestion[]>('/api/v1/suggestions/done'),

  mySuggestions: () => get<Suggestion[]>('/api/v1/suggestions/mine'),
  suggest: (text: string, category: string) =>
    apiClient.post<{ suggestion: Suggestion; coinsEarned: number }>('/api/v1/suggestions', { text, category }).then((r) => r.data),
  gettingStarted: () => get<GettingStarted>('/api/v1/me/getting-started'),
  favourites: () => get<Favourite[]>('/api/v1/favourites'),
  addFavourite: (itemType: string, itemId: number) =>
    apiClient.post<Favourite>('/api/v1/favourites', { itemType, itemId }).then((r) => r.data),
  removeFavourite: (itemType: string, itemId: number) =>
    apiClient.delete(`/api/v1/favourites/${itemType}/${itemId}`).then(() => undefined),

  placeOrder: (req: SiteOrderRequest) => apiClient.post<SiteOrderView>('/api/v1/site-orders', req).then((r) => r.data),
  getOrder: (id: number) => get<SiteOrderView>(`/api/v1/site-orders/${id}`),
  myOrderDetails: () => get<SiteOrderDetail[]>('/api/v1/site-orders/details/mine'),
  downloadIcs: async (id: number) => {
    const { data } = await apiClient.get<Blob>(`/api/v1/site-orders/${id}/calendar.ics`, { responseType: 'blob' });
    const url = URL.createObjectURL(data);
    const a = document.createElement('a');
    a.href = url;
    a.download = `loco-otro-${id}.ics`;
    a.click();
    URL.revokeObjectURL(url);
  },

  // Staff
  staffBookingDay: (date: string) => get<StaffDay>('/api/v1/staff/booking/day', { date }),

  // Admin generic CRUD
  adminList: <T,>(path: string) => get<T[]>(`/api/v1/admin/${path}`),
  adminCreate: (path: string, body: unknown) => apiClient.post(`/api/v1/admin/${path}`, body).then((r) => r.data),
  adminUpdate: (path: string, id: number | string, body: unknown) => apiClient.put(`/api/v1/admin/${path}/${id}`, body).then((r) => r.data),
  adminDelete: (path: string, id: number | string) => apiClient.delete(`/api/v1/admin/${path}/${id}`).then(() => undefined),
  adminBulk: (path: string, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return apiClient.post<BulkUploadResult>(`/api/v1/admin/${path}/bulk-upload`, form, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
  },
};

export interface StaffDay {
  date: string;
  totalCovers: number;
  totalBookings: number;
  bySlot: { time: string; seating: string; covers: number; bookings: number; capacity: number }[];
  bookings: { orderId: number; orderNumber: string; stageCode: string; time?: string | null; seating?: string | null; partySize?: number | null; name?: string | null; phone?: string | null; notes?: string | null }[];
}
