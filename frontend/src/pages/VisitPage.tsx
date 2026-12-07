import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { MapPin, MessageCircle, Phone } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { siteService } from '@/services/siteService';
import Reveal from '@/components/site/Reveal';
import { NumberedHeading } from '@/components/site/bits';
import { ADDRESS, ARRIVAL_NOTE, HOURS, MAPS_URL, PHONE_DISPLAY, PHONE_TEL, WHATSAPP_URL } from '@/lib/site';

const GOOD_TO_KNOW = [
  'Valet parking at the entrance',
  'Indoor and outdoor seating, plus bar seats',
  'Live music on Sundays',
  'Wi-Fi, and calm enough to work in the morning',
  'Kid-friendly',
  'A smoking area',
  'Women\'s health supplies are kept in the ladies\' washroom',
];

export default function VisitPage() {
  const facts = useQuery({ queryKey: ['site-facts'], queryFn: siteService.siteFacts });
  const access = facts.data?.find((f) => f.factKey === 'accessibility')?.factValue;
  const today = new Date().toLocaleDateString('en-GB', { weekday: 'long', timeZone: 'Asia/Kolkata' });

  return (
    <div className="page space-y-10">
      <NumberedHeading n="VISIT" title="Finding us">
        {ARRIVAL_NOTE}
      </NumberedHeading>

      <div className="grid gap-8 lg:grid-cols-12">
        <Reveal className="space-y-4 lg:col-span-7">
          <p className="flex items-start gap-2 text-lg"><MapPin className="mt-1 shrink-0" size={20} aria-hidden="true" />{ADDRESS}</p>
          <div className="flex flex-wrap gap-3">
            <Button asChild className="min-h-11"><a href={MAPS_URL} target="_blank" rel="noopener noreferrer">Get directions</a></Button>
            <Button asChild variant="outline" className="min-h-11"><a href={`tel:${PHONE_TEL}`}><Phone size={16} aria-hidden="true" /> {PHONE_DISPLAY}</a></Button>
            <Button asChild variant="outline" className="min-h-11"><a href={WHATSAPP_URL} target="_blank" rel="noopener noreferrer"><MessageCircle size={16} aria-hidden="true" /> WhatsApp</a></Button>
            <Button asChild variant="ghost" className="min-h-11"><Link to="/book">Book a table</Link></Button>
          </div>
          <h2 className="pt-4 text-xl font-extrabold">Good to know</h2>
          <ul className="list-disc space-y-1 pl-5">
            {GOOD_TO_KNOW.map((g) => <li key={g}>{g}</li>)}
          </ul>
          <h2 className="pt-4 text-xl font-extrabold">Accessibility</h2>
          <p className="text-muted-foreground">{access ?? 'Our entrance and seating are not wheelchair-accessible. The venue is on the 1st and 2nd floor. If you need help getting up, call or WhatsApp us and we will do what we can.'}</p>
        </Reveal>
        <Reveal className="lg:col-span-5">
          <table className="w-full text-sm">
            <caption className="mb-2 text-left text-xl font-extrabold">Opening hours</caption>
            <tbody>
              {HOURS.map((h) => (
                <tr key={h.day} className={`border-b border-border ${h.day === today ? 'font-extrabold' : ''}`}>
                  <th scope="row" className="py-2 pr-4 text-left">{h.day}{h.day === 'Tuesday' ? ' (opens at noon)' : ''}</th>
                  <td className="py-2">{h.hours}{h.day === today ? ' · today' : ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="mt-4 text-sm text-muted-foreground">Written to us and not heard back? Open <Link to="/support" className="text-link underline">Support</Link>. The team replies on your case thread, usually the same day.</p>
        </Reveal>
      </div>
    </div>
  );
}
