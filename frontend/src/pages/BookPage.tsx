import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { useAuth } from '@/context/AuthContext';
import { siteService } from '@/services/siteService';
import { ErrorBar, Field, Stepper } from '@/components/site/FormBits';
import { NumberedHeading } from '@/components/site/bits';
import { useGuardedCart } from '@/components/site/useGuardedCart';
import { addDays, cleanPhone, isValidPhone, isoDate, prettyDate, prettyTime } from '@/lib/site';

const SEATINGS = [
  { key: 'INDOOR', label: 'Indoor' },
  { key: 'OUTDOOR', label: 'Outdoor' },
  { key: 'BAR', label: 'Bar seats' },
];
const OCCASIONS = [
  { key: 'none', label: 'Just dinner' },
  { key: 'birthday', label: 'Birthday' },
  { key: 'anniversary', label: 'Anniversary' },
  { key: 'client meeting', label: 'Client meeting' },
  { key: 'other', label: 'Other' },
];

export default function BookPage() {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const { add, dialog } = useGuardedCart();

  const rules = useQuery({ queryKey: ['booking-rules'], queryFn: siteService.bookingRules });
  const items = useQuery({ queryKey: ['menu', 'table'], queryFn: () => siteService.menu('table') });

  const initialParty = Math.min(30, Math.max(1, Number(params.get('party')) || (params.get('item') === 'group' ? 10 : 2)));
  const [date, setDate] = useState(isoDate(new Date()));
  const [seating, setSeating] = useState('INDOOR');
  const [party, setParty] = useState(initialParty);
  const [slot, setSlot] = useState('');
  const [occasion, setOccasion] = useState('none');
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [notes, setNotes] = useState(params.get('notes') ?? '');
  const [touched, setTouched] = useState(false);

  const maxDays = rules.data?.maxDaysAhead ?? 30;
  const minDate = isoDate(new Date());
  const maxDate = isoDate(addDays(new Date(), maxDays));
  const group = party > 8;
  const blackout = rules.data?.blackoutDates.find((b) => b.blackoutDate === date && (!b.workflowCode || b.workflowCode === 'table'));

  const slots = useQuery({
    queryKey: ['booking-slots', date, seating, party],
    queryFn: () => siteService.bookingSlots(date, seating, party),
    enabled: !!date && date >= minDate && date <= maxDate,
  });
  useEffect(() => { setSlot(''); }, [date, seating, party]);

  const errors = useMemo(() => {
    const e: string[] = [];
    if (!date || date < minDate || date > maxDate) e.push(`Pick a date within the next ${maxDays} days`);
    if (blackout) e.push('We are closed for bookings on that date');
    if (!slot) e.push('Pick a time');
    if (!name.trim()) e.push('Enter a name for the booking');
    if (!isValidPhone(phone)) e.push('Enter a 10-digit Indian mobile number');
    if (notes.length > 300) e.push('Notes can be up to 300 characters');
    return e;
  }, [date, minDate, maxDate, maxDays, blackout, slot, name, phone, notes]);

  const product = items.data?.find((i) => i.slug === (group ? 'table-group' : 'table-standard'));
  const canSave = errors.length === 0 && !!product;

  const submit = () => {
    setTouched(true);
    if (!canSave || !product) return;
    add(
      [{
        item: {
          id: `PRODUCT:${product.id}`,
          name: `${group ? 'Group table' : 'Table'} for ${party}, ${prettyDate(date)} ${prettyTime(slot)}`,
          unitPrice: 0,
          variantKey: `${date}|${slot}|${seating}`,
          metadata: {
            itemType: 'PRODUCT',
            itemId: product.id,
            workflowCode: 'table',
            details: { date, time: slot, seating, partySize: party, occasion, name: name.trim(), phone: cleanPhone(phone), notes: notes.trim() || undefined },
          },
        },
        quantity: 1,
      }],
      'table',
      { replaceSame: true, after: () => navigate('/checkout') },
    );
  };

  const dateChips = [0, 1, 2].map((n) => isoDate(addDays(new Date(), n)));
  const bad = (cond: boolean) => touched && cond;

  return (
    <div className="page page--narrow space-y-6">
      <NumberedHeading n="BOOK" title="Book a table">
        Reserve for 1 to 8 here. For 9 to 30 guests we confirm the table personally. There is nothing to pay.
      </NumberedHeading>

      {touched && <ErrorBar errors={errors} />}
      {!isAuthenticated && (
        <p className="rounded border border-border bg-card p-3 text-sm text-card-foreground">
          You can pick your table now. We will ask you to log in or sign up when you confirm. <Link to="/login?redirect=%2Fbook" className="text-link underline">Log in</Link>
        </p>
      )}

      <section className="space-y-4 rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="when-h">
        <h2 id="when-h" className="text-xl font-extrabold">1. When</h2>
        <div className="flex flex-wrap gap-2">
          {dateChips.map((d, i) => (
            <button key={d} type="button" aria-pressed={date === d} onClick={() => { setDate(d); setTouched(true); }}
              className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${date === d ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>
              {i === 0 ? 'Today' : i === 1 ? 'Tomorrow' : prettyDate(d)}
            </button>
          ))}
        </div>
        <Field id="bk-date" label="Or pick a date" invalid={bad(!date || date < minDate || date > maxDate || !!blackout)} hint={`Up to ${maxDays} days ahead. Tuesdays we open at noon.`}>
          <Input id="bk-date" type="date" min={minDate} max={maxDate} value={date} onChange={(e) => { setDate(e.target.value); setTouched(true); }} className="max-w-xs" />
        </Field>
        <div>
          <p className="mb-2 text-sm font-medium">Seating</p>
          <div role="radiogroup" aria-label="Seating" className="flex flex-wrap gap-2">
            {SEATINGS.filter((s) => !rules.data || rules.data.seatings.length === 0 || rules.data.seatings.includes(s.key)).map((s) => (
              <button key={s.key} type="button" role="radio" aria-checked={seating === s.key} onClick={() => setSeating(s.key)}
                className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${seating === s.key ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>
                {s.label}
              </button>
            ))}
          </div>
        </div>
        <div>
          <p className="mb-2 text-sm font-medium">How many of you?</p>
          <Stepper value={party} min={1} max={30} onChange={setParty} label="guests" />
          {group && <p className="mt-2 text-sm text-muted-foreground">For 9 to 30 guests the manager confirms your table personally.</p>}
        </div>
      </section>

      <section className="space-y-3 rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="time-h">
        <h2 id="time-h" className="text-xl font-extrabold">2. Pick a time</h2>
        {blackout ? (
          <p className="text-sm">We are not taking bookings on that date{blackout.reason ? ` (${blackout.reason})` : ''}. Please try another day.</p>
        ) : slots.isLoading ? (
          <p className="text-sm text-muted-foreground">Checking tables…</p>
        ) : !slots.data || slots.data.length === 0 ? (
          <p className="text-sm text-muted-foreground">No tables left for those choices. Try another time of day, seating, or date.</p>
        ) : (
          <div className="grid grid-cols-3 gap-2 sm:grid-cols-4 lg:grid-cols-6" role="radiogroup" aria-label="Time slots">
            {slots.data.map((s) => (
              <button key={s.time} type="button" role="radio" aria-checked={slot === s.time} disabled={!s.available}
                onClick={() => { setSlot(s.time); setTouched(true); }}
                className={`min-h-11 rounded border px-2 text-sm font-semibold disabled:opacity-40 ${slot === s.time ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>
                {prettyTime(s.time)}
              </button>
            ))}
          </div>
        )}
        {new Date(date + 'T00:00:00').getDay() === 0 && (
          <p className="text-sm">It is a Sunday. <Link to="/brunch" className="text-link font-semibold underline">Try Sunday Brunch</Link> with live music.</p>
        )}
      </section>

      <section className="space-y-4 rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="you-h">
        <h2 id="you-h" className="text-xl font-extrabold">3. Your details</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field id="bk-name" label="Name" invalid={bad(!name.trim())}>
            <Input id="bk-name" autoComplete="name" maxLength={80} value={name} onChange={(e) => { setName(e.target.value); setTouched(true); }} />
          </Field>
          <Field id="bk-phone" label="Mobile (+91)" invalid={bad(!isValidPhone(phone))}>
            <Input id="bk-phone" inputMode="tel" autoComplete="tel" placeholder="98765 43210" value={phone} onChange={(e) => { setPhone(e.target.value); setTouched(true); }} />
          </Field>
        </div>
        <div>
          <p className="mb-2 text-sm font-medium">Occasion</p>
          <div role="radiogroup" aria-label="Occasion" className="flex flex-wrap gap-2">
            {OCCASIONS.map((o) => (
              <button key={o.key} type="button" role="radio" aria-checked={occasion === o.key} onClick={() => setOccasion(o.key)}
                className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${occasion === o.key ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>
                {o.label}
              </button>
            ))}
          </div>
        </div>
        <Field id="bk-notes" label="Notes (dietary needs, high chair)" invalid={bad(notes.length > 300)} hint={`${notes.length}/300`}>
          <Textarea id="bk-notes" rows={3} value={notes} onChange={(e) => setNotes(e.target.value)} />
        </Field>
      </section>

      <div className="flex flex-wrap items-center gap-3">
        <Button size="lg" className="min-h-12" disabled={!canSave} onClick={submit}>Reserve, no charge</Button>
        {!canSave && <p className="text-sm text-muted-foreground">Choose a time and fill in your details to continue.</p>}
      </div>
      <p className="text-sm text-muted-foreground">Large party or a question? <a className="text-link underline" href="https://wa.me/918956575607" target="_blank" rel="noopener noreferrer">WhatsApp us</a> or <Link to="/support" className="text-link underline">write to Support</Link>.</p>
      {dialog}
    </div>
  );
}
