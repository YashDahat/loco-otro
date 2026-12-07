import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Button } from '@/components/ui/button';
import { Textarea } from '@/components/ui/textarea';
import { useAuth } from '@/context/AuthContext';
import { siteService } from '@/services/siteService';
import { ErrorBar, Field } from '@/components/site/FormBits';
import { NumberedHeading } from '@/components/site/bits';

const CATS = [
  { key: 'FOOD', label: 'Food' },
  { key: 'DRINK', label: 'Drinks' },
  { key: 'SERVICE', label: 'Service' },
  { key: 'OTHER', label: 'Something else' },
];

export default function SuggestPage() {
  const { isAuthenticated } = useAuth();
  const qc = useQueryClient();
  const [text, setText] = useState('');
  const [cat, setCat] = useState('FOOD');
  const [touched, setTouched] = useState(false);
  const [busy, setBusy] = useState(false);
  const done = useQuery({ queryKey: ['suggestions-done'], queryFn: siteService.doneSuggestions });
  const mine = useQuery({ queryKey: ['suggestions-mine'], queryFn: siteService.mySuggestions, enabled: isAuthenticated });
  const earn = useQuery({ queryKey: ['earn-rules'], queryFn: siteService.earnRules });
  const coins = earn.data?.find((r) => /SUGGEST/i.test(r.eventType))?.coins;

  const t = text.trim();
  const errors = [...(t.length < 5 ? ['Write at least 5 characters'] : []), ...(t.length > 500 ? ['Keep it under 500 characters'] : [])];

  const submit = async () => {
    setTouched(true);
    if (errors.length) return;
    setBusy(true);
    try {
      const res = await siteService.suggest(t, cat);
      toast.success(res.coinsEarned > 0 ? `Thank you. +${res.coinsEarned} coins for your idea` : 'Thank you. We read every idea.');
      setText('');
      setTouched(false);
      await qc.invalidateQueries({ queryKey: ['suggestions-mine'] });
      await qc.invalidateQueries({ queryKey: ['getting-started'] });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="page page--form space-y-6">
      <NumberedHeading n="IDEAS" title="Suggest an idea">
        A dish, a drink, a Sunday theme, something we got wrong.{coins ? ` Sending one earns ${coins} coins.` : ''} Coins are for sharing, not for praise.
      </NumberedHeading>
      {!isAuthenticated ? (
        <p className="rounded border border-border bg-card p-4 text-card-foreground">Please <Link to="/login?redirect=%2Fsuggest" className="text-link underline">log in</Link> or <Link to="/signup" className="text-link underline">sign up</Link> to send an idea.</p>
      ) : (
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); void submit(); }}>
          {touched && <ErrorBar errors={errors} />}
          <div role="radiogroup" aria-label="Category" className="flex flex-wrap gap-2">
            {CATS.map((c) => (
              <button key={c.key} type="button" role="radio" aria-checked={cat === c.key} onClick={() => setCat(c.key)}
                className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${cat === c.key ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>{c.label}</button>
            ))}
          </div>
          <Field id="sg-text" label="Your idea" invalid={touched && errors.length > 0} hint={`${text.length}/500`}>
            <Textarea id="sg-text" rows={5} value={text} onChange={(e) => { setText(e.target.value); setTouched(true); }} />
          </Field>
          <Button type="submit" className="min-h-11" disabled={busy || errors.length > 0}>{busy ? 'Sending…' : 'Send idea'}</Button>
        </form>
      )}

      {mine.data && mine.data.length > 0 && (
        <section aria-labelledby="mine-h">
          <h2 id="mine-h" className="text-xl font-extrabold">Your ideas</h2>
          <ul className="mt-2 space-y-2">
            {mine.data.map((s) => (
              <li key={s.id} className="rounded border border-border bg-card p-3 text-sm text-card-foreground">
                <span className="font-semibold">{s.status === 'NEW' ? 'New' : s.status === 'PLANNED' ? 'Planned' : 'Done'}</span> · {s.text}
                {s.publicNote && <span className="block text-muted-foreground">{s.publicNote}</span>}
              </li>
            ))}
          </ul>
        </section>
      )}

      <section aria-labelledby="acted-h">
        <h2 id="acted-h" className="text-xl font-extrabold">Ideas we acted on</h2>
        {done.data && done.data.length > 0 ? (
          <ul className="mt-2 space-y-2">
            {done.data.map((s) => (
              <li key={s.id} className="rounded border border-border bg-card p-3 text-sm text-card-foreground">
                {s.text}
                {s.publicNote && <span className="block text-muted-foreground">{s.publicNote}</span>}
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-sm text-muted-foreground">Nothing here yet. Be the first idea we act on.</p>
        )}
      </section>
    </div>
  );
}
