import { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';
import { siteService } from '@/services/siteService';
import { ErrorBar, Field, Stepper } from '@/components/site/FormBits';
import { NumberedHeading } from '@/components/site/bits';
import { useGuardedCart } from '@/components/site/useGuardedCart';
import { cleanPhone, inr, isValidPhone, prettyDate } from '@/lib/site';

export default function BrunchPage() {
  const navigate = useNavigate();
  const { add, dialog } = useGuardedCart();
  const packages = useQuery({ queryKey: ['menu', 'brunch'], queryFn: () => siteService.menu('brunch') });
  const dates = useQuery({ queryKey: ['brunch-dates'], queryFn: siteService.brunchDates });

  const [date, setDate] = useState('');
  const [qty, setQty] = useState<Record<string, number>>({});
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [notes, setNotes] = useState('');
  const [age, setAge] = useState(false);
  const [touched, setTouched] = useState(false);

  const pkgs = packages.data ?? [];
  const chosen = dates.data?.find((d) => d.date === date);
  const total = Object.values(qty).reduce((a, b) => a + b, 0);
  const barQty = pkgs.filter((p) => p.ageRestricted).reduce((a, p) => a + (qty[p.slug] ?? 0), 0);
  const amount = pkgs.reduce((a, p) => a + (qty[p.slug] ?? 0) * p.price, 0);

  const errors = useMemo(() => {
    const e: string[] = [];
    if (!date) e.push('Pick a Sunday');
    else if (chosen && (chosen.soldOut || !chosen.bookingOpen)) e.push('That Sunday is closed for booking');
    if (total < 1) e.push('Choose at least 1 seat');
    if (total > 12) e.push('You can book up to 12 seats at once');
    if (chosen && total > chosen.seatsLeft) e.push(`Only ${chosen.seatsLeft} seats left that Sunday`);
    if (!name.trim()) e.push('Enter a name for the booking');
    if (!isValidPhone(phone)) e.push('Enter a 10-digit Indian mobile number');
    if (barQty > 0 && !age) e.push('Confirm that every guest on the beer and wine package is 25 or older');
    return e;
  }, [date, chosen, total, name, phone, barQty, age]);
  const canSave = errors.length === 0;
  const bad = (c: boolean) => touched && c;

  const submit = () => {
    setTouched(true);
    if (!canSave) return;
    const details = { date, name: name.trim(), phone: cleanPhone(phone), notes: notes.trim() || undefined, ageConfirmed: barQty > 0 ? age : undefined };
    add(
      pkgs.filter((p) => (qty[p.slug] ?? 0) > 0).map((p) => ({
        item: {
          id: `PRODUCT:${p.id}`,
          name: `${p.name}, ${prettyDate(date)}`,
          unitPrice: p.price,
          variantKey: date,
          metadata: { itemType: 'PRODUCT', itemId: p.id, workflowCode: 'brunch', details },
        },
        quantity: qty[p.slug],
      })),
      'brunch',
      { replaceSame: true, after: () => navigate('/checkout') },
    );
  };

  return (
    <div className="page space-y-8">
      <NumberedHeading n="SUNDAY" title="Sunday Brunch at Loco Otro">
        A long table, live music on Sundays, unhurried plates. Pick a package and a Sunday. Free cancellation until your table is set on Saturday at 6 pm.
      </NumberedHeading>
      {touched && <ErrorBar errors={errors} />}

      <section aria-labelledby="pk-h" className="space-y-3">
        <h2 id="pk-h" className="text-xl font-extrabold">1. Choose your package</h2>
        {packages.isLoading ? <p className="text-muted-foreground">Loading…</p> : pkgs.length === 0 ? <p className="text-muted-foreground">Brunch packages are not open for booking yet. <Link className="text-link underline" to="/book">Book a table instead</Link>.</p> : (
          <div className="grid gap-4 md:grid-cols-2">
            {pkgs.map((p) => (
              <article key={p.id} className="flex flex-col justify-between gap-4 rounded border border-border bg-card p-5 text-card-foreground">
                <div>
                  <h3 className="font-brush text-3xl">{p.name.replace('Brunch: ', '')}</h3>
                  <p className="mt-1 text-2xl font-extrabold">{inr(p.price)} <span className="text-sm font-normal text-muted-foreground">{p.priceNote ?? 'per person + taxes'}</span></p>
                  {p.ageRestricted && <p className="mt-2 text-sm">Guests must be 25 or older. Drinks are served at the venue.</p>}
                  {p.description && <p className="mt-2 text-sm text-muted-foreground">{p.description}</p>}
                  {!p.priceConfirmed && <p className="mt-2 text-xs text-muted-foreground">Price shown is indicative until the owner confirms it.</p>}
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Seats</span>
                  <Stepper value={qty[p.slug] ?? 0} min={0} max={12} label={`${p.name} seats`} onChange={(n) => { setQty((q) => ({ ...q, [p.slug]: n })); setTouched(true); }} />
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <section aria-labelledby="sd-h" className="space-y-3">
        <h2 id="sd-h" className="text-xl font-extrabold">2. Choose a Sunday</h2>
        {dates.isLoading ? <p className="text-muted-foreground">Loading Sundays…</p> : !dates.data || dates.data.length === 0 ? <p className="text-muted-foreground">New Sundays open soon.</p> : (
          <div className="flex flex-wrap gap-3" role="radiogroup" aria-label="Sundays">
            {dates.data.map((d) => {
              const closed = d.soldOut || !d.bookingOpen;
              return (
                <button key={d.id} type="button" role="radio" aria-checked={date === d.date} disabled={closed}
                  onClick={() => { setDate(d.date); setTouched(true); }}
                  className={`min-h-14 rounded border px-4 py-2 text-left disabled:opacity-40 ${date === d.date ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>
                  <span className="block font-extrabold">{prettyDate(d.date)}</span>
                  <span className="block text-xs">{d.soldOut ? 'Sold out' : !d.bookingOpen ? 'Booking closed' : d.seatsLeft < 15 ? `${d.seatsLeft} seats left` : 'Seats available'}</span>
                </button>
              );
            })}
          </div>
        )}
        {chosen?.menuNote && <p className="text-sm text-muted-foreground">{chosen.menuNote}</p>}
      </section>

      <section aria-labelledby="yd-h" className="space-y-4">
        <h2 id="yd-h" className="text-xl font-extrabold">3. Your details</h2>
        <div className="grid max-w-2xl gap-4 sm:grid-cols-2">
          <Field id="br-name" label="Name" invalid={bad(!name.trim())}>
            <Input id="br-name" autoComplete="name" maxLength={80} value={name} onChange={(e) => { setName(e.target.value); setTouched(true); }} />
          </Field>
          <Field id="br-phone" label="Mobile (+91)" invalid={bad(!isValidPhone(phone))}>
            <Input id="br-phone" inputMode="tel" autoComplete="tel" value={phone} onChange={(e) => { setPhone(e.target.value); setTouched(true); }} />
          </Field>
        </div>
        <div className="max-w-2xl">
          <Field id="br-notes" label="Dietary notes">
            <Textarea id="br-notes" rows={2} maxLength={300} value={notes} onChange={(e) => setNotes(e.target.value)} />
          </Field>
        </div>
        {barQty > 0 && (
          <div className={`flex max-w-2xl items-start gap-3 rounded p-2 ${bad(!age) ? 'ring-2 ring-destructive' : ''}`}>
            <Checkbox id="br-age" checked={age} onCheckedChange={(v) => setAge(v === true)} className="mt-1" />
            <Label htmlFor="br-age" className="font-normal">Every guest on the beer and wine package is 25 or older.</Label>
          </div>
        )}
      </section>

      <div className="flex flex-wrap items-center gap-4">
        <Button size="lg" className="min-h-12" disabled={!canSave} onClick={submit}>Book Sunday Brunch{amount > 0 ? ` · ${inr(amount)} + taxes` : ''}</Button>
        <a className="text-link inline-flex min-h-11 items-center underline" target="_blank" rel="noopener noreferrer" href={`https://wa.me/?text=${encodeURIComponent('Sunday brunch at Loco Otro, Aundh? ' + window.location.origin + '/brunch')}`}>Share on WhatsApp</a>
      </div>

      <section className="max-w-3xl space-y-3" aria-labelledby="faq-h">
        <h2 id="faq-h" className="text-xl font-extrabold">Good to know</h2>
        <p><strong>Cancelling:</strong> free until your table is set on Saturday at 6 pm, with a full refund to where you paid.</p>
        <p><strong>Kids:</strong> welcome. The venue is kid-friendly; tell us in the notes if you need a high chair.</p>
        <p><strong>Diet:</strong> write allergies or preferences in the notes and the kitchen will plan around them.</p>
        <p><strong>Questions?</strong> <Link to="/support" className="text-link underline">Support</Link> or <a className="text-link underline" href="https://wa.me/918956575607" target="_blank" rel="noopener noreferrer">WhatsApp</a>.</p>
      </section>
      {dialog}
    </div>
  );
}
