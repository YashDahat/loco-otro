import type { ReactNode } from 'react';
import { Label } from '@/components/ui/label';

/** One error bar at the top of a form. Listed once the person has interacted. */
export function ErrorBar({ errors }: { errors: string[] }) {
  if (errors.length === 0) return null;
  return (
    <div role="alert" className="rounded border border-destructive bg-destructive/10 p-3 text-sm text-destructive">
      <p className="font-semibold">Please fix:</p>
      <ul className="list-disc pl-5">
        {errors.map((e) => <li key={e}>{e}</li>)}
      </ul>
    </div>
  );
}

export function Field({ id, label, invalid, hint, children }: { id: string; label: string; invalid?: boolean; hint?: string; children: ReactNode }) {
  return (
    <div className="grid gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <div className={invalid ? 'rounded ring-2 ring-destructive' : ''}>{children}</div>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
    </div>
  );
}

export function Stepper({ value, min, max, onChange, label }: { value: number; min: number; max: number; onChange: (n: number) => void; label: string }) {
  return (
    <div className="flex items-center gap-3" role="group" aria-label={label}>
      <button type="button" className="flex h-11 w-11 items-center justify-center rounded border border-input text-lg" aria-label={`Decrease ${label}`} onClick={() => onChange(Math.max(min, value - 1))} disabled={value <= min}>-</button>
      <span className="w-10 text-center text-xl font-extrabold" aria-live="polite">{value}</span>
      <button type="button" className="flex h-11 w-11 items-center justify-center rounded border border-input text-lg" aria-label={`Increase ${label}`} onClick={() => onChange(Math.min(max, value + 1))} disabled={value >= max}>+</button>
    </div>
  );
}
