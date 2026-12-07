import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Progress } from '@/components/ui/progress';
import { useAuth } from '@/context/AuthContext';
import { siteService } from '@/services/siteService';
import { HankoStamp } from './bits';

export function useGettingStarted() {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['getting-started'], queryFn: siteService.gettingStarted, enabled: isAuthenticated });
}

/** "Get started" checklist: each finished step gets a hanko stamp. */
export default function GetStarted() {
  const { data } = useGettingStarted();
  if (!data) return null;
  const items = [
    { done: data.triedTable, label: 'Book a table', to: '/book' },
    { done: data.triedBrunch, label: 'Book Sunday Brunch', to: '/brunch' },
    { done: data.triedPickup, label: 'Order for pickup', to: '/menu' },
    { done: data.leftFeedback, label: 'Leave feedback on an order', to: '/orders' },
    { done: data.reviewedItem, label: 'Rate a dish', to: '/menu' },
    { done: data.addedFavourite, label: 'Save a favourite', to: '/menu' },
    { done: data.madeSuggestion, label: 'Suggest an idea', to: '/suggest' },
  ];
  const pct = Math.round((data.completed / (data.total || items.length)) * 100);
  return (
    <section aria-labelledby="get-started-h" className="rounded border border-border bg-card p-5 text-card-foreground">
      <h2 id="get-started-h" className="font-brush text-3xl">Get started</h2>
      <p className="mt-1 text-sm text-muted-foreground">{data.completed} of {data.total} tried. Each one earns you a stamp.</p>
      <Progress value={pct} className="mt-3" aria-label="Get started progress" />
      <ul className="mt-4 grid gap-3 sm:grid-cols-2">
        {items.map((it) => (
          <li key={it.label}>
            <Link to={it.to} className="flex min-h-11 items-center gap-3 rounded p-1 hover:bg-accent">
              <HankoStamp label={it.done ? 'DONE' : 'TRY'} done={it.done} />
              <span className={it.done ? 'text-muted-foreground line-through' : 'font-semibold'}>{it.label}</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
