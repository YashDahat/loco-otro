import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import Reveal from '@/components/site/Reveal';
import { HankoStamp, NumberedHeading } from '@/components/site/bits';

const CHAPTERS = [
  { time: '8:00', stamp: '8 AM', title: 'Coffee and avocado toast', body: 'The doors open early. Light comes in, the room is quiet, and a laptop and a cappuccino are a perfectly good plan.' },
  { time: '1:00 pm', stamp: '1 PM', title: 'Lunch and client meetings', body: 'Offices around Aundh walk over. A table for the team, a few plates in the middle, an unhurried hour.' },
  { time: '7:00 pm', stamp: '7 PM', title: 'Tacos, flatbreads, stout', body: 'The lights drop. Tacos come off the grill, flatbreads and empanadas hit the table, and the stout and tepache start pouring.' },
  { time: 'Sunday', stamp: 'SUN', title: 'Brunch and live music', body: 'Sundays are for the long table: brunch plates, music, and nobody checking the time.' },
  { time: '12:00', stamp: '12 AM', title: 'Midnight, last plates', body: 'Last orders, last laughs. We turn the coat back the other way and go again in the morning.' },
];

export default function StoryPage() {
  return (
    <div>
      <div className="page page--text">
        <NumberedHeading n="STORY" title="The other mood">
          Loco Otro is a tapas bar in Aundh, Pune. “Otro” means “the other”, and the place keeps two hours: a calm room by day, a lively one by night. Here is a day at the table.
        </NumberedHeading>
      </div>

      <section className="band-surface">
        <div className="page page--text">
          <Reveal className="relative space-y-10 pl-14">
            <span className="spine" aria-hidden="true" style={{ left: '1.35rem' }} />
            {CHAPTERS.map((c) => (
              <div key={c.title} className="relative">
                <span className="absolute -left-14 top-0"><HankoStamp label={c.stamp} /></span>
                <p className="num-label">{c.time.toUpperCase()}</p>
                <h2 className="font-brush text-3xl">{c.title}</h2>
                <p className="mt-1 text-muted-foreground">{c.body}</p>
              </div>
            ))}
          </Reveal>
        </div>
      </section>

      <div className="page page--text space-y-4">
        <Reveal>
          <h2 className="font-brush text-3xl">Small things we care about</h2>
          <p className="mt-2 text-muted-foreground">Valet at the door. Wi-Fi that works. A space for kids and for clients. Women's health supplies kept in the ladies' washroom, because it is the sort of thing you only notice when it is missing.</p>
        </Reveal>
        <div className="flex flex-wrap gap-3">
          <Button asChild className="min-h-11"><Link to="/book">Book a table</Link></Button>
          <Button asChild variant="outline" className="min-h-11"><Link to="/menu">Order for pickup</Link></Button>
          <Button asChild variant="ghost" className="min-h-11"><Link to="/suggest">Tell us what to do next</Link></Button>
        </div>
      </div>
    </div>
  );
}
