import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Star } from 'lucide-react';
import { RATING } from '@/lib/site';
import type { EarnRule } from '@/services/siteService';
import Reveal from './Reveal';

export function VegDot({ veg }: { veg: boolean }) {
  return (
    <span
      className={`veg-dot ${veg ? '' : 'veg-dot--non'}`}
      role="img"
      aria-label={veg ? 'Vegetarian' : 'Non-vegetarian'}
    />
  );
}

export function HankoStamp({ label = 'OTRO', done = false }: { label?: string; done?: boolean }) {
  return (
    <span className={`hanko ${done ? 'hanko-done' : ''}`} aria-hidden="true">
      {label}
    </span>
  );
}

/** Numbered section heading with a brush rule that draws in. */
export function NumberedHeading({ n, title, light = false, children }: { n: string; title: string; light?: boolean; children?: ReactNode }) {
  return (
    <Reveal className="mb-8 max-w-3xl">
      <p className={`num-label ${light ? 'num-label-light' : ''}`}>{n}</p>
      <h2 className="font-brush text-4xl sm:text-5xl">{title}</h2>
      <span className="brush-rule" aria-hidden="true" />
      {children && <p className="mt-4 text-base opacity-90">{children}</p>}
    </Reveal>
  );
}

export function ReviewHistogram() {
  const total = Object.values(RATING.histogram).reduce((a, b) => a + b, 0);
  return (
    <div className="space-y-2" aria-label="Google rating distribution">
      {[5, 4, 3, 2, 1].map((s) => {
        const n = RATING.histogram[s];
        const pct = Math.round((n / total) * 100);
        return (
          <div key={s} className="flex items-center gap-3 text-sm">
            <span className="w-8 shrink-0">{s}★</span>
            <div className="h-2.5 flex-1 overflow-hidden rounded-full bg-muted">
              <div className="h-full rounded-full bg-[hsl(var(--terracotta))]" style={{ width: `${pct}%` }} />
            </div>
            <span className="w-14 shrink-0 text-right text-muted-foreground">{n}</span>
          </div>
        );
      })}
    </div>
  );
}

export function RatingBadge() {
  return (
    <p className="flex items-center gap-2 font-semibold">
      <Star className="fill-[hsl(var(--amber))] text-[hsl(var(--amber))]" size={20} aria-hidden="true" />
      {RATING.average} from {new Intl.NumberFormat('en-IN').format(RATING.count)} Google reviews
    </p>
  );
}

export function EarnRules({ rules, signedIn }: { rules?: EarnRule[]; signedIn: boolean }) {
  if (!rules) return <p className="text-sm text-muted-foreground">Loading ways to earn…</p>;
  if (rules.length === 0) return <p className="text-sm text-muted-foreground">Ways to earn will appear here.</p>;
  return (
    <div>
      <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
        {rules.map((r) => (
          <li key={r.eventType} className="flex items-center gap-4 rounded border border-border bg-card p-4 text-card-foreground">
            <HankoStamp label={`+${r.coins}`} />
            <div>
              <p className="font-semibold">{r.label}</p>
              <p className="text-sm text-muted-foreground">
                {r.coins} coins{r.onceOnly ? ', once' : ''}{r.perDayCap ? `, up to ${r.perDayCap} a day` : ''}
              </p>
            </div>
          </li>
        ))}
      </ul>
      <p className="mt-4 text-sm text-muted-foreground">
        Coins are for writing a review, not for a good one. Spend them at checkout.{' '}
        <Link to="/loyalty-terms" className="text-link underline">Loyalty terms</Link>
        {!signedIn && (<> · <Link to="/signup" className="text-link underline">Join free</Link></>)}
      </p>
    </div>
  );
}
