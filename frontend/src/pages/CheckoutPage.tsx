import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { toast } from 'sonner';
import { useCart } from '@/cart';
import type { CartItem } from '@/cart';
import { useBranch } from '@/context/BranchContext';
import { orderService } from '@/services/orderService';
import { loyaltyService } from '@/services/loyaltyService';
import { verifyPayment } from '@/services/paymentService';
import { loadRazorpay, openRazorpay } from '@/lib/razorpay';
import { siteService, type SiteOrderDetails } from '@/services/siteService';
import type { QuoteResponse } from '@/types/order';
import type { OfferValidationResult } from '@/types/loyalty';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';
import { ErrorBar, Field } from '@/components/site/FormBits';
import { lineWorkflow } from '@/components/site/useGuardedCart';
import { WORKFLOW_LABEL, cleanPhone, inr, isValidPhone, isoDate, prettyDate, prettyTime } from '@/lib/site';

const COIN_CONNECTOR = 'loyalty.coins';
const DISCOUNT_CONNECTOR = 'loyalty.discount';

const toLine = (item: CartItem) => {
  const md = (item.metadata ?? {}) as { itemType?: string; itemId?: number };
  let itemType = md.itemType;
  let itemId = md.itemId;
  if (!itemType || itemId == null) {
    const parts = String(item.id).split(':');
    itemType = parts.length === 2 ? parts[0] : 'PRODUCT';
    itemId = Number(parts.length === 2 ? parts[1] : item.id);
  }
  return { itemType: String(itemType), itemId: Number(itemId), quantity: item.quantity };
};

export default function CheckoutPage() {
  const { cartItems, totals, clearCart } = useCart();
  const { selectedBranchId } = useBranch();
  const navigate = useNavigate();

  const workflows = useMemo(() => Array.from(new Set(cartItems.map(lineWorkflow))), [cartItems]);
  const wf = workflows[0] ?? 'pickup';
  const mixed = workflows.length > 1;
  const savedDetails = (cartItems[0]?.metadata as { details?: SiteOrderDetails } | undefined)?.details;
  const hasLunchSet = cartItems.some((i) => (i.metadata as { lunchSet?: boolean } | undefined)?.lunchSet);
  const lines = useMemo(() => cartItems.map(toLine), [cartItems]);

  // Pickup inputs (table and brunch details were captured on their own pages)
  const [pDate, setPDate] = useState(isoDate(new Date()));
  const [pTime, setPTime] = useState('');
  const [pName, setPName] = useState('');
  const [pPhone, setPPhone] = useState('');
  const [pTeam, setPTeam] = useState('');
  const [pNotes, setPNotes] = useState('');
  const [atCounter, setAtCounter] = useState(false);
  const [touched, setTouched] = useState(false);

  const [useCoins, setUseCoins] = useState(false);
  const [codeInput, setCodeInput] = useState('');
  const [codeResult, setCodeResult] = useState<OfferValidationResult | null>(null);
  const [quote, setQuote] = useState<QuoteResponse | null>(null);
  const [placing, setPlacing] = useState(false);

  const rules = useQuery({ queryKey: ['pickup-rules'], queryFn: siteService.pickupRules, enabled: wf === 'pickup' });
  const slots = useQuery({
    queryKey: ['pickup-slots', pDate, hasLunchSet],
    queryFn: () => siteService.pickupSlots(pDate, hasLunchSet),
    enabled: wf === 'pickup' && !mixed,
  });
  useEffect(() => { setPTime(''); }, [pDate]);

  const payable = totals.total > 0;
  useEffect(() => {
    if (!payable || cartItems.length === 0 || mixed) { setQuote(null); return; }
    let live = true;
    orderService.quote({ items: lines.map((l) => ({ ...l, variantKey: null })), fulfillmentType: 'SELF_PICKUP' })
      .then((q) => { if (live) setQuote(q); })
      .catch(() => { if (live) setQuote(null); });
    return () => { live = false; };
  }, [payable, cartItems.length, lines, mixed]);
  useEffect(() => { setCodeResult(null); }, [totals.total]);

  const coinOption = quote?.options.find((o) => o.connectorId === COIN_CONNECTOR) ?? null;
  const coinDiscount = useCoins && coinOption ? coinOption.amount : 0;
  const codeDiscount = codeResult?.valid ? -codeResult.amount : 0;
  const grand = Math.max(0, totals.total + coinDiscount + codeDiscount);

  const errors = useMemo(() => {
    const e: string[] = [];
    if (mixed) e.push('Your cart mixes a booking and a pickup order. Clear it and start one at a time');
    if (wf === 'pickup') {
      if (!pTime) e.push('Pick a pickup time');
      if (!pName.trim()) e.push('Enter the name for the order');
      if (!isValidPhone(pPhone)) e.push('Enter a 10-digit Indian mobile number');
      if (pNotes.length > 300) e.push('Notes can be up to 300 characters');
    } else if (!savedDetails) {
      e.push('Your booking details are missing. Please start again');
    }
    return e;
  }, [mixed, wf, pTime, pName, pPhone, pNotes, savedDetails]);
  const canPlace = errors.length === 0 && cartItems.length > 0;
  const bad = (c: boolean) => touched && c;

  const applyCode = async () => {
    const code = codeInput.trim().toUpperCase();
    if (code) setCodeResult(await loyaltyService.validateOffer(code, totals.total));
  };

  const place = async () => {
    setTouched(true);
    if (!canPlace) return;
    const details: SiteOrderDetails = wf === 'pickup'
      ? { date: pDate, time: pTime, name: pName.trim(), phone: cleanPhone(pPhone), teamName: pTeam.trim() || undefined, notes: pNotes.trim() || undefined }
      : (savedDetails as SiteOrderDetails);
    const connectorSelections: Record<string, string> = {};
    if (payable && useCoins && coinOption) connectorSelections[coinOption.connectorId] = coinOption.code;
    if (payable && codeResult?.valid && codeResult.code) connectorSelections[DISCOUNT_CONNECTOR] = codeResult.code;
    setPlacing(true);
    try {
      const view = await siteService.placeOrder({
        items: lines,
        branchId: selectedBranchId ?? undefined,
        paymentMode: wf === 'pickup' && atCounter ? 'PAY_AT_COUNTER' : 'ONLINE',
        connectorSelections,
        details,
      });
      const order = view.order;
      if (order.payment) {
        if (order.payment.gatewayKeyId === 'demo_key') {
          await verifyPayment({ gatewayOrderId: order.payment.gatewayOrderId, gatewayPaymentId: `demo_pay_${order.payment.gatewayOrderId}`, signature: 'demo_signature' });
          clearCart();
          toast.success('Payment successful (demo mode)');
          navigate(`/orders/${order.id}`);
          return;
        }
        const ok = await loadRazorpay();
        if (!ok) {
          toast.error('Could not load the payment window');
          navigate(`/orders/${order.id}`);
          return;
        }
        try {
          const result = await openRazorpay({
            keyId: order.payment.gatewayKeyId,
            orderId: order.payment.gatewayOrderId,
            amount: order.payment.amount,
            currency: order.payment.currency,
            name: 'Loco Otro',
            description: order.orderNumber,
          });
          await verifyPayment({ gatewayOrderId: result.razorpay_order_id, gatewayPaymentId: result.razorpay_payment_id, signature: result.razorpay_signature });
          clearCart();
          toast.success('Payment successful');
        } catch {
          toast.message('Payment not completed. You can cancel and try again from your order.');
        }
        navigate(`/orders/${order.id}`);
      } else {
        clearCart();
        toast.success(wf === 'table' ? 'Table requested. We will confirm shortly.' : 'Order placed');
        navigate(`/orders/${order.id}`);
      }
    } finally {
      setPlacing(false);
    }
  };

  if (cartItems.length === 0) {
    return (
      <div className="page page--narrow space-y-3" data-testid="checkout-empty">
        <h1 className="font-brush text-4xl">Nothing to check out</h1>
        <p className="text-muted-foreground">Your cart is empty. <Link to="/book" className="text-link underline">Book a table</Link>, <Link to="/brunch" className="text-link underline">book brunch</Link> or <Link to="/menu" className="text-link underline">order for pickup</Link>.</p>
      </div>
    );
  }

  const sd = savedDetails;
  return (
    <div className="page page--narrow space-y-6">
      <h1 className="font-brush text-4xl">{wf === 'table' ? 'Confirm your table' : wf === 'brunch' ? 'Confirm Sunday Brunch' : 'Checkout'}</h1>
      {touched && <ErrorBar errors={errors} />}
      {mixed && <Button variant="outline" className="min-h-11" onClick={clearCart}>Clear cart</Button>}

      <section className="rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="sum-h">
        <h2 id="sum-h" className="text-lg font-extrabold">Your {WORKFLOW_LABEL[wf] ?? 'order'}</h2>
        <ul className="mt-2 space-y-1 text-sm">
          {cartItems.map((i) => (
            <li key={`${i.id}:${i.variantKey ?? ''}`} className="flex justify-between gap-3"><span>{i.name} × {i.quantity}</span><span>{inr(i.unitPrice * i.quantity)}</span></li>
          ))}
        </ul>
        {wf !== 'pickup' && sd && (
          <p className="mt-3 text-sm text-muted-foreground">
            {sd.date ? prettyDate(sd.date) : ''}{sd.time ? ` at ${prettyTime(sd.time)}` : ''}{sd.seating ? `, ${sd.seating.toLowerCase()} seating` : ''}{sd.partySize ? `, party of ${sd.partySize}` : ''} · {sd.name} {sd.phone}
          </p>
        )}
      </section>

      {wf === 'pickup' && !mixed && (
        <section className="space-y-4 rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="pk-h">
          <h2 id="pk-h" className="text-lg font-extrabold">Pickup details</h2>
          <Field id="pk-date" label="Pickup day" hint={rules.data ? `Up to ${rules.data.maxDaysAhead} days ahead` : undefined}>
            <Input id="pk-date" type="date" min={isoDate(new Date())} max={rules.data ? rules.data.maxDaysAhead ? isoDate(new Date(Date.now() + rules.data.maxDaysAhead * 86400000)) : undefined : undefined} value={pDate} onChange={(e) => setPDate(e.target.value)} className="max-w-xs" />
          </Field>
          <div>
            <p className="mb-2 text-sm font-medium">Pickup time</p>
            {slots.isLoading ? <p className="text-sm text-muted-foreground">Loading times…</p> : !slots.data || slots.data.length === 0 ? (
              <p className="text-sm text-muted-foreground">No pickup times left for that day{hasLunchSet ? ' (lunch sets are for weekday lunch only)' : ''}. Try another day.</p>
            ) : (
              <div className={`grid grid-cols-3 gap-2 sm:grid-cols-4 lg:grid-cols-6 ${bad(!pTime) ? 'rounded ring-2 ring-destructive' : ''}`} role="radiogroup" aria-label="Pickup times">
                {slots.data.map((s) => (
                  <button key={s.time} type="button" role="radio" aria-checked={pTime === s.time} disabled={!s.available} onClick={() => setPTime(s.time)}
                    className={`min-h-11 rounded border px-2 text-sm font-semibold disabled:opacity-40 ${pTime === s.time ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>{prettyTime(s.time)}</button>
                ))}
              </div>
            )}
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field id="pk-name" label="Name" invalid={bad(!pName.trim())}><Input id="pk-name" autoComplete="name" maxLength={80} value={pName} onChange={(e) => setPName(e.target.value)} /></Field>
            <Field id="pk-phone" label="Mobile (+91)" invalid={bad(!isValidPhone(pPhone))}><Input id="pk-phone" inputMode="tel" autoComplete="tel" value={pPhone} onChange={(e) => setPPhone(e.target.value)} /></Field>
          </div>
          <Field id="pk-team" label="Team name (office orders, optional)"><Input id="pk-team" maxLength={80} value={pTeam} onChange={(e) => setPTeam(e.target.value)} /></Field>
          <Field id="pk-notes" label="Notes (allergies)" invalid={bad(pNotes.length > 300)} hint={`${pNotes.length}/300`}><Textarea id="pk-notes" rows={2} value={pNotes} onChange={(e) => setPNotes(e.target.value)} /></Field>
          <div className="flex items-center gap-3">
            <Checkbox id="pk-counter" checked={atCounter} onCheckedChange={(v) => setAtCounter(v === true)} />
            <Label htmlFor="pk-counter" className="font-normal">Pay at the counter when I pick up</Label>
          </div>
        </section>
      )}

      {payable && !mixed && (
        <section className="space-y-3 rounded border border-border bg-card p-5 text-card-foreground" aria-labelledby="pay-h">
          <h2 id="pay-h" className="text-lg font-extrabold">Coins and codes</h2>
          {coinOption && (
            <label htmlFor="use-coins" className="flex min-h-11 items-center justify-between gap-3 rounded border border-border p-3">
              <span className="text-sm font-medium">{coinOption.label}{coinOption.detail ? <span className="text-muted-foreground"> · {coinOption.detail}</span> : null}</span>
              <input id="use-coins" data-testid="checkout-use-coins" type="checkbox" className="h-5 w-5" checked={useCoins} onChange={(e) => setUseCoins(e.target.checked)} />
            </label>
          )}
          <div className="flex gap-2">
            <Label htmlFor="offer-code" className="sr-only">Discount code</Label>
            <Input id="offer-code" placeholder="Discount code" value={codeInput} onChange={(e) => setCodeInput(e.target.value)} className="uppercase" />
            <Button type="button" variant="outline" className="min-h-11" onClick={applyCode} disabled={!codeInput.trim()}>Apply</Button>
          </div>
          {codeResult && <p className={`text-xs ${codeResult.valid ? 'text-green-700 dark:text-green-400' : 'text-destructive'}`}>{codeResult.message}</p>}
          <p className="text-xs text-muted-foreground">Pay by UPI, card or netbanking. UPI is the quickest.</p>
        </section>
      )}

      <section className="rounded border border-border bg-card p-5 text-card-foreground" aria-label="Total">
        <div className="flex justify-between text-muted-foreground"><span>Subtotal</span><span>{inr(totals.total)}</span></div>
        {coinDiscount < 0 && <div className="flex justify-between text-muted-foreground"><span>{coinOption?.label}</span><span>-{inr(Math.abs(coinDiscount))}</span></div>}
        {codeDiscount < 0 && <div className="flex justify-between text-muted-foreground"><span>Code {codeResult?.code}</span><span>-{inr(Math.abs(codeDiscount))}</span></div>}
        {wf === 'brunch' && <p className="text-xs text-muted-foreground">Brunch prices are per person plus taxes; the final total is shown on your order.</p>}
        <div className="mt-1 flex justify-between text-lg font-extrabold"><span>{payable ? 'Total' : 'To pay'}</span><span data-testid="checkout-total">{payable ? inr(grand) : '₹0, nothing to pay'}</span></div>
      </section>

      <div className="flex flex-wrap items-center gap-3">
        <Button size="lg" className="min-h-12" data-testid="place-order" disabled={placing || !canPlace} onClick={place}>
          {placing ? 'Placing…' : wf === 'table' ? 'Reserve, no charge' : wf === 'pickup' && atCounter ? 'Place order (pay at counter)' : 'Place order and pay'}
        </Button>
        <Link to="/support" className="text-link inline-flex min-h-11 items-center underline">Need help? Support</Link>
      </div>
    </div>
  );
}
