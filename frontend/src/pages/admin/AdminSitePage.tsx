import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import type { ColDef } from 'ag-grid-community';
import { Input } from '@/components/ui/input';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import ResourcePanel, { type Row } from '@/components/site/ResourcePanel';
import { siteService } from '@/services/siteService';
import { isoDate, prettyTime } from '@/lib/site';

const yn = (p: { value?: unknown }) => (p.value ? 'Yes' : 'No');
const col = (field: string, headerName?: string, extra: Partial<ColDef<Row>> = {}): ColDef<Row> => ({ field, headerName, ...extra });

function TodayCovers() {
  const [date, setDate] = useState(isoDate(new Date()));
  const { data, isLoading } = useQuery({ queryKey: ['staff-day', date], queryFn: () => siteService.staffBookingDay(date) });
  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-4">
        <div><h2 className="text-xl font-bold">Covers by day</h2><p className="text-sm text-muted-foreground">Bookings and covers for the chosen date.</p></div>
        <Input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="max-w-xs" aria-label="Date" />
      </div>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : data && (
        <>
          <p className="font-semibold">{data.totalBookings} bookings · {data.totalCovers} covers</p>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead><tr className="border-b text-left"><th className="py-2">Time</th><th>Seating</th><th>Covers</th><th>Bookings</th><th>Capacity</th></tr></thead>
              <tbody>
                {data.bySlot.map((s, i) => <tr key={i} className="border-b"><td className="py-2">{prettyTime(s.time)}</td><td>{s.seating}</td><td>{s.covers}</td><td>{s.bookings}</td><td>{s.capacity}</td></tr>)}
              </tbody>
            </table>
          </div>
          <ul className="space-y-1 text-sm">
            {data.bookings.map((b) => <li key={b.orderId}>{b.time ? prettyTime(b.time) : ''} · {b.name} · {b.partySize} · {b.seating} · {b.stageCode} · {b.phone}{b.notes ? ` · ${b.notes}` : ''}</li>)}
          </ul>
        </>
      )}
    </div>
  );
}

const TABS = [
  'covers', 'capacity', 'blackouts', 'brunch', 'menu', 'taps', 'facts', 'suggestions',
] as const;
const LABELS: Record<(typeof TABS)[number], string> = {
  covers: 'Today', capacity: 'Capacity', blackouts: 'Blackouts', brunch: 'Brunch dates', menu: 'Menu', taps: 'Bar board', facts: 'Site facts', suggestions: 'Suggestions',
};

export default function AdminSitePage() {
  const [tab, setTab] = useState<(typeof TABS)[number]>('covers');
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold">Loco Otro site</h1>
      <Tabs value={tab} onValueChange={(v) => setTab(v as (typeof TABS)[number])}>
        <TabsList className="flex h-auto flex-wrap justify-start">
          {TABS.map((t) => <TabsTrigger key={t} value={t}>{LABELS[t]}</TabsTrigger>)}
        </TabsList>
      </Tabs>

      {tab === 'covers' && <TodayCovers />}
      {tab === 'capacity' && (
        <ResourcePanel
          title="Capacity" path="booking/capacity" description="Covers per 30-minute slot for each seating area. Placeholders until the owner confirms."
          fields={[
            { key: 'seating', label: 'Seating', type: 'select', options: ['INDOOR', 'OUTDOOR', 'BAR'], required: true, defaultValue: 'INDOOR' },
            { key: 'capacityCovers', label: 'Covers per slot', type: 'number', required: true },
            { key: 'slotMinutes', label: 'Slot minutes (30)', type: 'number', required: true, defaultValue: 30 },
            { key: 'dayOfWeek', label: 'Day of week 1-7 (blank = every day)', type: 'number' },
            { key: 'active', label: 'Active', type: 'bool', defaultValue: true },
          ]}
          columns={[col('seating', 'Seating'), col('capacityCovers', 'Covers'), col('slotMinutes', 'Slot min'), col('dayOfWeek', 'Day'), col('active', 'Active', { valueFormatter: yn })]}
          csvColumns={['seating', 'capacityCovers', 'slotMinutes', 'dayOfWeek', 'active']} csvSample={['INDOOR', '60', '30', '', 'true']}
        />
      )}
      {tab === 'blackouts' && (
        <ResourcePanel
          title="Blackout dates" path="booking/blackouts" description="Dates with no bookings. Leave workflow blank to close everything."
          fields={[
            { key: 'date', rowKey: 'blackoutDate', label: 'Date', type: 'date', required: true },
            { key: 'workflowCode', label: 'Workflow', type: 'select', options: ['table', 'brunch', 'pickup'] },
            { key: 'reason', label: 'Reason', type: 'text' },
          ]}
          columns={[col('blackoutDate', 'Date'), col('workflowCode', 'Workflow'), col('reason', 'Reason')]}
          csvColumns={['date', 'workflowCode', 'reason']} csvSample={['2026-12-25', '', 'Private event']}
        />
      )}
      {tab === 'brunch' && (
        <ResourcePanel
          title="Brunch dates" path="brunch/dates" description="Sundays open for brunch, with a seat cap each. Bookings close Saturday 6 pm."
          fields={[
            { key: 'date', label: 'Sunday', type: 'date', required: true },
            { key: 'seatCap', label: 'Seat cap', type: 'number', required: true, defaultValue: 80 },
            { key: 'menuNote', label: 'Note shown to guests', type: 'text' },
            { key: 'active', label: 'Active', type: 'bool', defaultValue: true },
          ]}
          columns={[col('date', 'Sunday'), col('seatCap', 'Seat cap'), col('menuNote', 'Note', { flex: 1.5 }), col('active', 'Active', { valueFormatter: yn })]}
          csvColumns={['date', 'seatCap', 'menuNote', 'active']} csvSample={['2027-02-07', '80', 'Live music on Sundays', 'true']}
        />
      )}
      {tab === 'menu' && (
        <ResourcePanel
          title="Menu" path="menu" description="Menu items, brunch packages, table items and lunch sets. Tick Price confirmed once the owner has approved a price. Lunch sets stay inactive until confirmed."
          idOf={(r) => (r.productId ?? r.id) as number}
          fields={[
            { key: 'name', label: 'Name', type: 'text', required: true },
            { key: 'price', label: 'Price (INR)', type: 'number', required: true },
            { key: 'category', label: 'Category', type: 'text', required: true },
            { key: 'workflowCode', label: 'Workflow', type: 'select', options: ['pickup', 'table', 'brunch'], required: true, defaultValue: 'pickup' },
            { key: 'description', label: 'Description', type: 'textarea' },
            { key: 'veg', label: 'Vegetarian', type: 'bool', defaultValue: true },
            { key: 'tags', label: 'Tags (VEGAN, GF, SPICY)', type: 'tags' },
            { key: 'dayPart', label: 'Day part', type: 'select', options: ['ALL', 'DAY', 'NIGHT'], required: true, defaultValue: 'ALL' },
            { key: 'priceConfirmed', label: 'Price confirmed', type: 'bool' },
            { key: 'lunchSet', label: 'Lunch set', type: 'bool' },
            { key: 'ageRestricted', label: 'Age 25+ (alcohol package)', type: 'bool' },
            { key: 'active', label: 'Active', type: 'bool', defaultValue: true },
            { key: 'priceNote', label: 'Price note', type: 'text' },
            { key: 'sortOrder', label: 'Sort order', type: 'number', defaultValue: 0 },
          ]}
          columns={[col('name', 'Name', { flex: 1.4 }), col('category', 'Category'), col('workflowCode', 'Workflow'), col('price', 'Price'), col('veg', 'Veg', { valueFormatter: yn }), col('dayPart', 'Day part'), col('priceConfirmed', 'Confirmed', { valueFormatter: yn }), col('active', 'Active', { valueFormatter: yn })]}
          csvColumns={['name', 'price', 'category', 'workflowCode', 'description', 'veg', 'tags', 'dayPart', 'priceConfirmed', 'lunchSet', 'ageRestricted', 'active', 'priceNote', 'sortOrder']}
          csvSample={['Classic Nachos', '325', 'Tapas', 'pickup', 'Corn chips, cheese, salsa', 'true', 'GF', 'ALL', 'false', 'false', 'false', 'true', '', '0']}
        />
      )}
      {tab === 'taps' && (
        <ResourcePanel
          title="Bar board" path="bar-taps" description="What is pouring. Information only."
          fields={[
            { key: 'name', label: 'Name', type: 'text', required: true },
            { key: 'style', label: 'Style', type: 'text' },
            { key: 'note', label: 'Note', type: 'text' },
            { key: 'available', label: 'Available', type: 'bool', defaultValue: true },
            { key: 'sortOrder', label: 'Sort order', type: 'number', defaultValue: 0 },
          ]}
          columns={[col('name', 'Name'), col('style', 'Style'), col('note', 'Note', { flex: 1.5 }), col('available', 'Available', { valueFormatter: yn })]}
          csvColumns={['name', 'style', 'note', 'available', 'sortOrder']} csvSample={['Stout', 'Dry stout', 'Roasty', 'true', '0']}
        />
      )}
      {tab === 'facts' && (
        <ResourcePanel
          title="Site facts" path="site-facts" description="Short facts shown on the site, such as the accessibility note."
          fields={[
            { key: 'key', rowKey: 'factKey', label: 'Key (a-z, 0-9, _)', type: 'text', required: true },
            { key: 'label', label: 'Label', type: 'text' },
            { key: 'value', rowKey: 'factValue', label: 'Value', type: 'textarea', required: true },
            { key: 'sortOrder', label: 'Sort order', type: 'number', defaultValue: 0 },
          ]}
          columns={[col('factKey', 'Key'), col('label', 'Label'), col('factValue', 'Value', { flex: 2 })]}
          csvColumns={['key', 'label', 'value', 'sortOrder']} csvSample={['valet', 'Valet', 'Valet at the entrance', '0']}
        />
      )}
      {tab === 'suggestions' && (
        <ResourcePanel
          title="Suggestions" path="suggestions" allowCreate={false} description="Set status and a public note. Done ideas with a note appear under Ideas we acted on."
          fields={[
            { key: 'status', label: 'Status', type: 'select', options: ['NEW', 'PLANNED', 'DONE'], required: true, defaultValue: 'NEW' },
            { key: 'category', label: 'Category', type: 'select', options: ['FOOD', 'DRINK', 'SERVICE', 'OTHER'] },
            { key: 'publicNote', label: 'Public note', type: 'textarea' },
          ]}
          columns={[col('text', 'Idea', { flex: 2 }), col('category', 'Category'), col('status', 'Status'), col('publicNote', 'Public note', { flex: 1.5 })]}
          csvColumns={['text', 'category', 'status', 'publicNote']} csvSample={['Add a mango dessert', 'FOOD', 'NEW', '']}
        />
      )}
    </div>
  );
}
