import { useState } from 'react';
import { Button } from '@/components/ui/button';
import type { MenuItem } from '@/services/siteService';

const MOODS = [
  { key: 'light', label: 'Light', perTwo: 2 },
  { key: 'hungry', label: 'Hungry', perTwo: 3 },
  { key: 'feast', label: 'Feast', perTwo: 4 },
] as const;

/** "How much should we order?" Tapas are small by design: this counts plates for the table. */
export default function SharePlatePlanner({
  items,
  onAddAll,
  onNote,
}: {
  items: MenuItem[];
  onAddAll: (picks: MenuItem[]) => void;
  onNote: (picks: MenuItem[], party: number) => void;
}) {
  const [party, setParty] = useState(4);
  const [mood, setMood] = useState<(typeof MOODS)[number]['key']>('hungry');
  const perTwo = MOODS.find((m) => m.key === mood)!.perTwo;
  const plates = Math.max(2, Math.ceil((party * perTwo) / 2));

  // One pick per category, round-robin, until we reach the plate count.
  const picks = (() => {
    const cats = new Map<string, MenuItem[]>();
    items
      .filter((i) => !i.lunchSet && i.category && !/drink|coffee/i.test(i.category))
      .forEach((i) => cats.set(i.category as string, [...(cats.get(i.category as string) ?? []), i]));
    const lists = Array.from(cats.values());
    const out: MenuItem[] = [];
    let round = 0;
    while (out.length < plates && lists.some((l) => l[round])) {
      for (const l of lists) {
        if (l[round] && out.length < plates) out.push(l[round]);
      }
      round++;
    }
    return out;
  })();

  return (
    <section aria-labelledby="planner-h" className="rounded border border-border bg-card p-5 text-card-foreground">
      <h2 id="planner-h" className="font-brush text-3xl">How much should we order?</h2>
      <p className="mt-1 text-sm text-muted-foreground">Tapas are small by design. Tell us how many of you and how hungry, and we will count the plates.</p>
      <div className="mt-4 flex flex-wrap items-center gap-6">
        <div className="flex items-center gap-2">
          <span className="text-sm font-semibold" id="planner-party">People</span>
          <Button type="button" variant="outline" size="icon" className="min-h-11 min-w-11" aria-label="Fewer people" onClick={() => setParty((p) => Math.max(2, p - 1))}>-</Button>
          <span aria-labelledby="planner-party" className="w-8 text-center text-lg font-extrabold">{party}</span>
          <Button type="button" variant="outline" size="icon" className="min-h-11 min-w-11" aria-label="More people" onClick={() => setParty((p) => Math.min(12, p + 1))}>+</Button>
        </div>
        <div role="radiogroup" aria-label="How hungry" className="flex gap-2">
          {MOODS.map((m) => (
            <button
              key={m.key}
              type="button"
              role="radio"
              aria-checked={mood === m.key}
              onClick={() => setMood(m.key)}
              className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${mood === m.key ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}
            >
              {m.label}
            </button>
          ))}
        </div>
      </div>
      <p className="mt-4 text-lg font-extrabold">About {plates} plates for {party} people.</p>
      {picks.length > 0 && (
        <>
          <ul className="mt-2 list-disc pl-5 text-sm">
            {picks.map((p) => <li key={p.id}>{p.name}</li>)}
          </ul>
          <div className="mt-4 flex flex-wrap gap-3">
            <Button type="button" className="min-h-11" onClick={() => onAddAll(picks)}>Add all for pickup</Button>
            <Button type="button" variant="outline" className="min-h-11" onClick={() => onNote(picks, party)}>Note these for my table</Button>
          </div>
        </>
      )}
    </section>
  );
}
