import { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { Label } from '@/components/ui/label';
import { useTheme } from '@/components/theme/ThemeProvider';
import { siteService, type MenuItem } from '@/services/siteService';
import DishCard from '@/components/site/DishCard';
import SharePlatePlanner from '@/components/site/SharePlatePlanner';
import { NumberedHeading } from '@/components/site/bits';
import { pickupCartItem, useGuardedCart } from '@/components/site/useGuardedCart';

type Face = 'DAY' | 'NIGHT';

export default function MenuPage() {
  const { resolvedTheme } = useTheme();
  const navigate = useNavigate();
  const [faceOverride, setFaceOverride] = useState<Face | null>(null);
  const face: Face = faceOverride ?? (resolvedTheme === 'dark' ? 'NIGHT' : 'DAY');
  const [category, setCategory] = useState<string>('All');
  const [vegOnly, setVegOnly] = useState(false);
  const { add, dialog } = useGuardedCart();

  const menu = useQuery({ queryKey: ['menu', 'pickup'], queryFn: () => siteService.menu('pickup') });
  const bar = useQuery({ queryKey: ['bar-board'], queryFn: siteService.barBoard });
  const earn = useQuery({ queryKey: ['earn-rules'], queryFn: siteService.earnRules });
  const reviewCoins = earn.data?.find((r) => /REVIEW/i.test(r.eventType))?.coins;

  const all = menu.data ?? [];
  const faceItems = useMemo(
    () => all.filter((m) => m.dayPart === 'ALL' || m.dayPart === face).filter((m) => !vegOnly || m.veg),
    [all, face, vegOnly],
  );
  const categories = useMemo(() => ['All', ...Array.from(new Set(faceItems.map((m) => m.category ?? 'Other')))], [faceItems]);
  const shown = faceItems.filter((m) => category === 'All' || (m.category ?? 'Other') === category);

  const addOne = (m: MenuItem) => add([{ item: pickupCartItem(m), quantity: 1 }], 'pickup', {});
  const addMany = (picks: MenuItem[]) =>
    add(picks.map((m) => ({ item: pickupCartItem(m), quantity: 1 })), 'pickup', { after: () => toast.success(`${picks.length} plates added to your pickup order`) });
  const noteForTable = (picks: MenuItem[], party: number) => {
    const notes = `Planned plates: ${picks.map((p) => p.name).join(', ')}`.slice(0, 300);
    navigate(`/book?party=${party}&notes=${encodeURIComponent(notes)}`);
  };

  return (
    <div className="page space-y-8">
      <NumberedHeading n="MENU" title={face === 'NIGHT' ? 'Noche: tapas and the bar' : 'Dia: coffee and plates'}>
        Small plates for sharing. Prices shown are indicative until the kitchen confirms them. Tell us about allergies in the order notes.
      </NumberedHeading>

      <div className="flex flex-wrap items-center gap-4">
        <div role="tablist" aria-label="Menu face" className="flex overflow-hidden rounded-full border border-border">
          {(['DAY', 'NIGHT'] as Face[]).map((f) => (
            <button
              key={f}
              role="tab"
              aria-selected={face === f}
              onClick={() => { setFaceOverride(f); setCategory('All'); }}
              className={`min-h-11 px-5 text-sm font-semibold ${face === f ? 'bg-primary text-primary-foreground' : ''}`}
            >
              {f === 'DAY' ? 'Dia (day)' : 'Noche (night)'}
            </button>
          ))}
        </div>
        <div className="flex min-h-11 items-center gap-2">
          <Switch id="veg-only" checked={vegOnly} onCheckedChange={setVegOnly} />
          <Label htmlFor="veg-only">Veg only</Label>
        </div>
      </div>

      <div className="-mx-1 flex gap-2 overflow-x-auto px-1 pb-1" role="group" aria-label="Categories">
        {categories.map((c) => (
          <button
            key={c}
            onClick={() => setCategory(c)}
            aria-pressed={category === c}
            className={`min-h-11 shrink-0 rounded-full border px-4 text-sm font-semibold ${category === c ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}
          >
            {c}
          </button>
        ))}
      </div>

      {menu.isLoading ? (
        <p className="text-muted-foreground">Loading the menu…</p>
      ) : shown.length === 0 ? (
        <p className="text-muted-foreground">Nothing here yet. Try another category, or switch the face above.</p>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-5">
          {shown.map((m) => <DishCard key={m.id} item={m} onAdd={addOne} reviewCoins={reviewCoins} />)}
        </div>
      )}

      <SharePlatePlanner items={faceItems} onAddAll={addMany} onNote={noteForTable} />

      <section id="bar" aria-labelledby="bar-h">
        <h2 id="bar-h" className="font-brush text-3xl">What is pouring</h2>
        {bar.data && bar.data.length > 0 ? (
          <ul className="mt-3 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            {bar.data.map((t) => (
              <li key={t.id} className="rounded border border-border bg-card p-4 text-card-foreground">
                <p className="font-extrabold">{t.name}</p>
                {t.style && <p className="text-sm text-muted-foreground">{t.style}</p>}
                {t.note && <p className="mt-1 text-sm">{t.note}</p>}
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-muted-foreground">Ask at the bar for today's pours. Drinks are served at the venue; pickup orders have no alcohol.</p>
        )}
      </section>

      <div className="rounded border border-border bg-card p-5 text-card-foreground">
        <p className="font-semibold">Rather sit in?</p>
        <div className="mt-3 flex flex-wrap gap-3">
          <Button asChild className="min-h-11"><Link to="/book">Book a table</Link></Button>
          <Button asChild variant="outline" className="min-h-11"><Link to="/brunch">Sunday Brunch</Link></Button>
          <Button asChild variant="ghost" className="min-h-11"><Link to="/support">Need help? Support</Link></Button>
        </div>
      </div>
      {dialog}
    </div>
  );
}
