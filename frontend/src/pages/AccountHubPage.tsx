import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ClipboardList, Heart, LifeBuoy, Lightbulb, UserRound, Wallet } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { loyaltyService } from '@/services/loyaltyService';
import { siteService } from '@/services/siteService';
import GetStarted from '@/components/site/GetStarted';
import { EarnRules, NumberedHeading } from '@/components/site/bits';
import { inr } from '@/lib/site';

export default function AccountHubPage() {
  const { user } = useAuth();
  const me = useQuery({ queryKey: ['loyalty-me'], queryFn: loyaltyService.getMe });
  const favs = useQuery({ queryKey: ['favourites'], queryFn: siteService.favourites });
  const mine = useQuery({ queryKey: ['suggestions-mine'], queryFn: siteService.mySuggestions });
  const earn = useQuery({ queryKey: ['earn-rules'], queryFn: siteService.earnRules });
  const isAdmin = user?.role === 'ADMIN' || user?.role === 'SUPER_ADMIN';

  const links = [
    { to: '/account', label: 'Profile, password, addresses and coins', icon: UserRound },
    { to: '/orders', label: 'Orders and bookings', icon: ClipboardList },
    { to: '/suggest', label: 'Suggest an idea', icon: Lightbulb },
    { to: '/support', label: 'Support', icon: LifeBuoy },
    { to: '/loyalty-terms', label: 'Loyalty terms', icon: Wallet },
  ];

  return (
    <div className="page page--narrow space-y-8">
      <NumberedHeading n="ACCOUNT" title="Your Loco Otro">
        {me.data ? `You have ${new Intl.NumberFormat('en-IN').format(me.data.coinBalance)} coins. Spend them at checkout.` : 'Your orders, ideas and coins in one place.'}
      </NumberedHeading>

      <ul className="grid gap-3 sm:grid-cols-2">
        {links.map((l) => (
          <li key={l.to}>
            <Link to={l.to} className="flex min-h-14 items-center gap-3 rounded border border-border bg-card p-4 text-card-foreground hover:bg-accent">
              <l.icon size={20} aria-hidden="true" /> <span className="font-semibold">{l.label}</span>
            </Link>
          </li>
        ))}
        {isAdmin && (
          <li><Link to="/admin/site" className="flex min-h-14 items-center gap-3 rounded border border-border bg-card p-4 text-card-foreground hover:bg-accent"><ClipboardList size={20} aria-hidden="true" /> <span className="font-semibold">Site admin: bookings, brunch, menu, taps</span></Link></li>
        )}
      </ul>

      <GetStarted />

      <section aria-labelledby="fav-h">
        <h2 id="fav-h" className="flex items-center gap-2 text-xl font-extrabold"><Heart size={18} aria-hidden="true" /> Favourites</h2>
        {favs.data && favs.data.length > 0 ? (
          <ul className="mt-2 grid gap-2 sm:grid-cols-2">
            {favs.data.map((f) => (
              <li key={`${f.itemType}:${f.itemId}`} className="flex items-center justify-between rounded border border-border bg-card p-3 text-card-foreground">
                <span>{f.item?.name ?? 'Item'}</span>
                <span className="text-sm text-muted-foreground">{f.item ? inr(f.item.price) : ''}</span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-sm text-muted-foreground">No favourites yet. Tap the heart on a dish in the <Link to="/menu" className="text-link underline">menu</Link>.</p>
        )}
      </section>

      <section aria-labelledby="idea-h">
        <h2 id="idea-h" className="text-xl font-extrabold">Saved suggestions</h2>
        {mine.data && mine.data.length > 0 ? (
          <ul className="mt-2 space-y-2">
            {mine.data.map((s) => (
              <li key={s.id} className="rounded border border-border bg-card p-3 text-sm text-card-foreground"><strong>{s.status === 'NEW' ? 'New' : s.status === 'PLANNED' ? 'Planned' : 'Done'}</strong> · {s.text}</li>
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-sm text-muted-foreground">You have not sent any ideas yet. <Link to="/suggest" className="text-link underline">Suggest one</Link>.</p>
        )}
      </section>

      <section aria-labelledby="earn-h">
        <h2 id="earn-h" className="text-xl font-extrabold">Ways to earn</h2>
        <div className="mt-3"><EarnRules rules={earn.data} signedIn /></div>
      </section>
    </div>
  );
}
