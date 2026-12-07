import { Link, useParams } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { NumberedHeading } from '@/components/site/bits';
import HomePage from '@/pages/HomePage';

const AREAS: Record<string, { name: string; h1: string; p1: string; p2: string }> = {
  baner: {
    name: 'Baner',
    h1: 'Tapas near Baner, a short ride to Aundh',
    p1: 'From Baner, Loco Otro is a short drive across Aundh: head for Anand Park and look for the Aquila building next to Kirloskar House. We are on the 1st and 2nd floor, and valet is at the entrance.',
    p2: 'Come for tacos, flatbreads and eggplant feta rolls to share, or book Sunday Brunch with live music. Not in the mood to travel? Order for pickup and collect on your way home.',
  },
  'pimple-saudagar': {
    name: 'Pimple Saudagar',
    h1: 'Tapas near Pimple Saudagar',
    p1: 'Coming from Pimple Saudagar, cross over to Aundh and find Anand Park. The Aquila building is next to Kirloskar House, and we are upstairs on the 1st and 2nd floor.',
    p2: 'A table of friends does well here: order a few small plates, add a stout or a tepache, and stay as long as you like. Groups of 9 to 30 can book a table that the manager confirms personally.',
  },
  'bopodi-khadki': {
    name: 'Bopodi and Khadki',
    h1: 'Tapas near Bopodi and Khadki',
    p1: 'From Bopodi and Khadki, the way to us is via Aundh: aim for Anand Park, then the Aquila building beside Kirloskar House. Valet is at the entrance.',
    p2: 'Weekday lunch, an evening with colleagues, or Sunday Brunch: book ahead, or order for pickup and we will have it plated when you arrive.',
  },
  'university-road': {
    name: 'University Road',
    h1: 'Tapas near University Road',
    p1: 'Heading from University Road, Loco Otro is on the Aundh side of the river at Anand Park, in the Aquila building next to Kirloskar House.',
    p2: 'Students and teams: share plates, mind the budget, and use the share-plate planner on our menu to count how much to order.',
  },
};

export default function NearPage() {
  const { area } = useParams<{ area: string }>();
  const a = area ? AREAS[area] : undefined;
  if (!a) return <HomePage />;
  return (
    <div className="page page--text space-y-6">
      <NumberedHeading n={a.name.toUpperCase()} title={a.h1} />
      <p>{a.p1}</p>
      <p>{a.p2}</p>
      <div className="flex flex-wrap gap-3">
        <Button asChild className="min-h-11"><Link to="/book">Book a table</Link></Button>
        <Button asChild variant="outline" className="min-h-11"><Link to="/brunch">Book Sunday Brunch</Link></Button>
        <Button asChild variant="ghost" className="min-h-11"><Link to="/visit">Directions and hours</Link></Button>
      </div>
    </div>
  );
}
