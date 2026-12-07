import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowRight, MapPin, MessageCircle } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useTheme } from '@/components/theme/ThemeProvider';
import { useAuth } from '@/context/AuthContext';
import { loyaltyService } from '@/services/loyaltyService';
import { siteService, type MenuItem } from '@/services/siteService';
import Reveal from '@/components/site/Reveal';
import DishCard from '@/components/site/DishCard';
import GetStarted, { useGettingStarted } from '@/components/site/GetStarted';
import { EarnRules, NumberedHeading, RatingBadge, ReviewHistogram } from '@/components/site/bits';
import { pickupCartItem, useGuardedCart } from '@/components/site/useGuardedCart';
import { ADDRESS, ARRIVAL_NOTE, HOURS, MAPS_URL, WHATSAPP_URL, inr, prettyDate, RATING } from '@/lib/site';
import { AMBER_BTN, OUTLINE_LIGHT_BTN } from '@/lib/ui';

export default function HomePage() {
  const { isAuthenticated } = useAuth();
  const { resolvedTheme } = useTheme();
  const night = resolvedTheme === 'dark';
  const { add, dialog } = useGuardedCart();

  const menu = useQuery({ queryKey: ['menu', 'pickup'], queryFn: () => siteService.menu('pickup') });
  const brunch = useQuery({ queryKey: ['brunch-dates'], queryFn: siteService.brunchDates });
  const bar = useQuery({ queryKey: ['bar-board'], queryFn: siteService.barBoard });
  const earn = useQuery({ queryKey: ['earn-rules'], queryFn: siteService.earnRules });
  const me = useQuery({ queryKey: ['loyalty-me'], queryFn: loyaltyService.getMe, enabled: isAuthenticated });
  const started = useGettingStarted();

  const dishes: MenuItem[] = (menu.data ?? [])
    .filter((m) => !m.lunchSet && (m.dayPart === 'ALL' || m.dayPart === (night ? 'NIGHT' : 'DAY')))
    .slice(0, 6);
  const nextSunday = brunch.data?.[0];
  const reviewCoins = earn.data?.find((r) => /REVIEW/i.test(r.eventType))?.coins;

  const addDish = (m: MenuItem) =>
    add([{ item: pickupCartItem(m), quantity: 1 }], 'pickup', {});

  const next = started.data?.nextBooking;

  return (
    <div>
      {/* HERO: a reversible coat. The current face is wider; the other lines it. */}
      <section aria-label="Welcome to Loco Otro" className="overflow-hidden border-b border-border">
        <div className="site-container relative grid gap-0 py-6 lg:grid-cols-[62fr_38fr] lg:dark:grid-cols-[38fr_62fr]">
          <div className="band-cream flex flex-col justify-center gap-5 p-6 sm:p-10 lg:p-14">
            <p className="num-label">AUNDH, PUNE · 8 AM TO MIDNIGHT</p>
            {isAuthenticated && (
              <p className="rounded border border-[hsl(var(--slate)/0.3)] p-3 text-sm" data-testid="welcome-back">
                Welcome back{me.data ? <> · <strong>{new Intl.NumberFormat('en-IN').format(me.data.coinBalance)} coins</strong></> : null}.{' '}
                {next ? (
                  <Link to={`/orders/${next.orderId}`} className="text-link font-semibold underline">
                    Your {next.workflowCode === 'brunch' ? 'brunch' : 'table'} is on {next.date ? prettyDate(next.date) : 'the books'}
                  </Link>
                ) : started.data?.lastPickupOrderId ? (
                  <Link to="/orders" className="text-link font-semibold underline">Reorder your last pickup</Link>
                ) : (
                  <Link to="/menu" className="text-link font-semibold underline">Try a pickup order</Link>
                )}{' '}
                · <Link to="/account/hub" className="text-link underline">My account</Link>
              </p>
            )}
            <h1 className="hero-title font-brush">
              Same table.<br />
              <span className="text-link">Otro</span> mood.
            </h1>
            <p className="max-w-xl text-lg">
              Coffee and avocado toast from 8 am. Tacos, stout and live Sundays till midnight, in Aundh.
            </p>
            <div className="flex flex-wrap items-center gap-3">
              <Button asChild size="lg" className="min-h-12"><Link to="/book">Book a table</Link></Button>
              <Button asChild size="lg" variant="outline" className="min-h-12 border-[hsl(var(--slate))] bg-transparent text-[hsl(var(--slate))] hover:bg-[hsl(var(--slate))] hover:text-[hsl(var(--cream))]"><Link to="/brunch">Book Sunday Brunch</Link></Button>
              <Link to="/menu" className="text-link inline-flex min-h-11 items-center gap-1 font-semibold underline">Order for pickup <ArrowRight size={16} aria-hidden="true" /></Link>
            </div>
            {!isAuthenticated && (
              <p className="text-sm">
                New here? <Link to="/signup" className="text-link font-semibold underline">Join free</Link> to earn coins for reviews and feedback, then spend them at checkout. You can browse everything without signing up.
              </p>
            )}
          </div>
          <div className="band-slate tile-bg hero-night flex flex-col justify-between gap-8 p-6 sm:p-10">
            <p className="num-label num-label-light">NOCHE</p>
            <div>
              <p className="font-brush text-6xl text-[hsl(var(--amber))] sm:text-7xl">12 AM</p>
              <p className="mt-2 max-w-xs">Flip the coat and the lining shows: tacos, stout, tepache, low light, a long table.</p>
            </div>
            <p className="text-sm opacity-80">Use the sun/moon switch in the header to turn the coat.</p>
          </div>
          <p
            aria-hidden="true"
            className="font-brush pointer-events-none absolute left-[62%] top-1/2 hidden -translate-x-1/2 -translate-y-1/2 text-7xl text-[hsl(var(--terracotta))] lg:block lg:dark:left-[38%]"
            style={{ writingMode: 'vertical-rl' }}
          >
            Loco Otro
          </p>
        </div>
      </section>

      {/* 01 Who we are */}
      <section className="section">
        <div className="site-container grid gap-10 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <NumberedHeading n="01" title="Two moods, one table" />
            <Reveal>
              <p className="max-w-2xl text-lg">
                Loco Otro is a small-plates kitchen that keeps two hours. By day it is a calm room for coffee, avocado toast and a laptop. After dark it turns over: tacos off the grill, a stout in hand, friends pulling chairs in. Same table, other mood. “Otro” means “the other”.
              </p>
              <p className="mt-4 max-w-2xl text-muted-foreground">
                Tapas are small by design. Not sure how much to order? The share-plate planner on the menu does the counting for you.
              </p>
            </Reveal>
          </div>
          <Reveal className="rounded border border-border bg-card p-6 text-card-foreground lg:col-span-5 lg:translate-y-8">
            <RatingBadge />
            <div className="mt-4"><ReviewHistogram /></div>
          </Reveal>
        </div>
      </section>

      {/* 02 What we make */}
      <section className="band-surface">
        <div className="site-container section">
          <NumberedHeading n="02" title={night ? 'After dark' : 'In the daylight'}>
            A few plates people come back for. Add them to a pickup order, or book a table and share.
          </NumberedHeading>
          {menu.isLoading ? (
            <p className="text-muted-foreground">Loading the menu…</p>
          ) : dishes.length === 0 ? (
            <p className="text-muted-foreground">The menu is being updated. <Link to="/menu" className="text-link underline">See the full menu</Link>.</p>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-6">
              {dishes.map((d, i) => (
                <div key={d.id} className={i < 2 ? 'xl:col-span-3' : 'xl:col-span-2'}>
                  <DishCard item={d} onAdd={addDish} reviewCoins={reviewCoins} large={i < 2} />
                </div>
              ))}
            </div>
          )}
          <p className="mt-6"><Link to="/menu" className="text-link inline-flex min-h-11 items-center gap-1 font-semibold underline">See the whole menu <ArrowRight size={16} aria-hidden="true" /></Link></p>
        </div>
      </section>

      {/* 03 Sundays */}
      <section className="band-olive">
        <div className="site-container section grid gap-8 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <NumberedHeading n="03" title="Sunday, unhurried" light>
              A long table, live music on Sundays, plates that keep coming. Pick a package, pick a Sunday.
            </NumberedHeading>
            <Button asChild size="lg" className={`min-h-12 ${AMBER_BTN}`}><Link to="/brunch">Book Sunday Brunch</Link></Button>
          </div>
          <Reveal className="rounded border border-[hsl(var(--cream)/0.4)] p-6 lg:col-span-5">
            <p className="num-label num-label-light">NEXT SUNDAY</p>
            {nextSunday ? (
              <>
                <p className="font-brush mt-1 text-4xl">{prettyDate(nextSunday.date)}</p>
                <p className="mt-1">{nextSunday.soldOut ? 'Sold out. Try the next Sunday.' : nextSunday.seatsLeft < 15 ? `${nextSunday.seatsLeft} seats left` : 'Seats available'}</p>
                {nextSunday.menuNote && <p className="mt-2 text-sm opacity-90">{nextSunday.menuNote}</p>}
              </>
            ) : (
              <p className="mt-2">New Sundays open soon.</p>
            )}
          </Reveal>
        </div>
      </section>

      {/* 04 Why people return */}
      <section className="section">
        <div className="site-container">
          <NumberedHeading n="04" title="Why people return">
            Regulars have been coming for a couple of years: for friends and drinks, for client meetings, for the Sunday music. {new Intl.NumberFormat('en-IN').format(RATING.count)} Google reviews average {RATING.average} stars.
          </NumberedHeading>
          <Reveal className="flex flex-wrap items-center gap-4">
            <Button asChild variant="outline" className="min-h-11"><a href={MAPS_URL} target="_blank" rel="noopener noreferrer">Read all on Google</a></Button>
            <Button asChild variant="ghost" className="min-h-11"><Link to="/story">Our story</Link></Button>
          </Reveal>
        </div>
      </section>

      {/* 05 What's pouring */}
      <section className="band-slate tile-bg">
        <div className="site-container section">
          <NumberedHeading n="05" title="What is pouring" light>Taps and pours change. Ask us for today's list.</NumberedHeading>
          {bar.data && bar.data.length > 0 ? (
            <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
              {bar.data.map((t) => (
                <li key={t.id} className="rounded border border-[hsl(var(--cream)/0.3)] p-4">
                  <p className="font-extrabold">{t.name}</p>
                  {t.style && <p className="text-sm opacity-80">{t.style}</p>}
                  {t.note && <p className="mt-1 text-sm">{t.note}</p>}
                </li>
              ))}
            </ul>
          ) : (
            <p className="opacity-80">Today's pours are on the board at the bar.</p>
          )}
        </div>
      </section>

      {/* 06 Ways to earn */}
      <section className="section">
        <div className="site-container">
          <NumberedHeading n="06" title="Ways to earn">Reward coins for helping us get better. Spend them at checkout.</NumberedHeading>
          <EarnRules rules={earn.data} signedIn={isAuthenticated} />
          {isAuthenticated && <div className="mt-8"><GetStarted /></div>}
        </div>
      </section>

      {/* 07 Visit */}
      <section className="band-surface">
        <div className="site-container section grid gap-8 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <NumberedHeading n="07" title="Come by" />
            <Reveal>
              <p className="flex items-start gap-2"><MapPin className="mt-1 shrink-0" size={18} aria-hidden="true" />{ADDRESS}</p>
              <p className="mt-2 text-muted-foreground">{ARRIVAL_NOTE}</p>
              <div className="mt-5 flex flex-wrap gap-3">
                <Button asChild className="min-h-11"><Link to="/book">Book a table</Link></Button>
                <Button asChild variant="outline" className="min-h-11"><a href={MAPS_URL} target="_blank" rel="noopener noreferrer">Get directions</a></Button>
                <Button asChild variant="outline" className="min-h-11"><a href={WHATSAPP_URL} target="_blank" rel="noopener noreferrer"><MessageCircle size={16} aria-hidden="true" /> WhatsApp us</a></Button>
                <Button asChild variant="ghost" className="min-h-11"><Link to="/visit">Plan your visit</Link></Button>
              </div>
            </Reveal>
          </div>
          <Reveal className="lg:col-span-5">
            <table className="w-full text-sm">
              <caption className="sr-only">Opening hours</caption>
              <tbody>
                {HOURS.map((h) => (
                  <tr key={h.day} className="border-b border-border">
                    <th scope="row" className="py-2 pr-4 text-left font-semibold">{h.day}</th>
                    <td className="py-2">{h.hours}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <p className="mt-2 text-xs text-muted-foreground">Tuesdays we open at noon.</p>
          </Reveal>
        </div>
      </section>

      <div className="band-slate">
        <div className="site-container flex flex-wrap items-center justify-between gap-3 py-6">
          <p className="font-brush text-3xl">Loco Otro · लोको ओत्रो</p>
          <Button asChild className={`min-h-11 ${AMBER_BTN}`}><Link to="/suggest">Suggest an idea</Link></Button>
          <Button asChild className={`min-h-11 ${OUTLINE_LIGHT_BTN}`}><Link to="/support">Need help? Support</Link></Button>
        </div>
      </div>
      <p className="sr-only">Prices from {inr(195)}</p>
      {dialog}
    </div>
  );
}
