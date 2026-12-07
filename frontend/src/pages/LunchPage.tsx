import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Button } from '@/components/ui/button';
import { siteService } from '@/services/siteService';
import DishCard from '@/components/site/DishCard';
import { NumberedHeading } from '@/components/site/bits';
import { pickupCartItem, useGuardedCart } from '@/components/site/useGuardedCart';
import { prettyTime } from '@/lib/site';

export default function LunchPage() {
  const { add, dialog } = useGuardedCart();
  const menu = useQuery({ queryKey: ['menu', 'pickup'], queryFn: () => siteService.menu('pickup') });
  const rules = useQuery({ queryKey: ['pickup-rules'], queryFn: siteService.pickupRules });
  const earn = useQuery({ queryKey: ['earn-rules'], queryFn: siteService.earnRules });
  const reviewCoins = earn.data?.find((r) => /REVIEW/i.test(r.eventType))?.coins;
  const sets = (menu.data ?? []).filter((m) => m.lunchSet);
  const others = (menu.data ?? []).filter((m) => !m.lunchSet).slice(0, 6);
  const r = rules.data;

  return (
    <div className="page space-y-8">
      <NumberedHeading n="PICKUP" title="Ready when you walk in">
        Order for pickup and skip the queue. Choose a pickup time and we plate it fresh.
        {r ? ` Pickup slots run every ${r.slotMinutes} minutes, at least ${r.leadMinutes} minutes from now, until ${prettyTime(r.lastSlot)}.` : ''}
      </NumberedHeading>

      <section aria-labelledby="sets-h" className="space-y-4">
        <h2 id="sets-h" className="text-xl font-extrabold">Weekday lunch sets</h2>
        {sets.length > 0 ? (
          <>
            {r && <p className="text-sm text-muted-foreground">Available Monday and Wednesday to Friday, {prettyTime(r.lunchStart)} to {prettyTime(r.lunchEnd)}. Student sets: show your college ID at pickup.</p>}
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
              {sets.map((m) => (
                <DishCard key={m.id} item={m} reviewCoins={reviewCoins} onAdd={(i) => add([{ item: pickupCartItem(i), quantity: 1 }], 'pickup', {})} />
              ))}
            </div>
          </>
        ) : (
          <p className="rounded border border-border bg-card p-4 text-card-foreground">
            Weekday lunch sets are coming soon. Until then, any plate on the menu can be ordered for pickup in the lunch hours.
          </p>
        )}
      </section>

      {others.length > 0 && (
        <section aria-labelledby="pop-h" className="space-y-4">
          <h2 id="pop-h" className="text-xl font-extrabold">Easy to carry</h2>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
            {others.map((m) => (
              <DishCard key={m.id} item={m} reviewCoins={reviewCoins} onAdd={(i) => add([{ item: pickupCartItem(i), quantity: 1 }], 'pickup', {})} />
            ))}
          </div>
          <Button asChild className="min-h-11"><Link to="/menu">See the whole menu</Link></Button>
        </section>
      )}

      <section className="rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="team-h">
        <h2 id="team-h" className="font-brush text-3xl">Team lunch for 10 or more?</h2>
        <p className="mt-1 text-muted-foreground">Book a group table for 9 to 30. The manager confirms it personally and plans the plates with you.</p>
        <Button asChild className="mt-3 min-h-11"><Link to="/book?item=group">Book a group table</Link></Button>
      </section>
      {dialog}
    </div>
  );
}
