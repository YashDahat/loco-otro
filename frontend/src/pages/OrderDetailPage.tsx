import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarPlus, MapPin, MessageCircle } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Textarea } from '@/components/ui/textarea';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import FeedbackForm from '@/components/FeedbackForm';
import { useCancelOrder } from '@/hooks/orderHooks';
import { siteService, type SiteStage } from '@/services/siteService';
import { HankoStamp } from '@/components/site/bits';
import { ARRIVAL_NOTE, MAPS_URL, WORKFLOW_LABEL, WHATSAPP_URL, inr, prettyDate, prettyTime } from '@/lib/site';

const SUCCESS = new Set(['COMPLETED', 'PICKED_UP']);

export default function OrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const orderId = Number(id);
  const qc = useQueryClient();
  const cancel = useCancelOrder();
  const [confirming, setConfirming] = useState(false);
  const [reason, setReason] = useState('');

  const view = useQuery({
    queryKey: ['site-order', orderId],
    queryFn: () => siteService.getOrder(orderId),
    enabled: Number.isFinite(orderId),
    refetchInterval: (q) => {
      const o = q.state.data?.order;
      const stage = q.state.data?.stages.find((s) => s.code === o?.currentStageCode);
      return stage?.terminal ? false : 30000;
    },
  });
  const menu = useQuery({ queryKey: ['menu', 'all'], queryFn: () => siteService.menu() });

  if (view.isLoading) return <p className="page page--narrow text-muted-foreground">Loading…</p>;
  if (view.isError || !view.data) {
    return (
      <div className="page page--narrow space-y-2">
        <p className="text-muted-foreground">We could not find that order.</p>
        <Button asChild variant="link" className="px-0"><Link to="/orders">Back to orders</Link></Button>
      </div>
    );
  }

  const { order, details, stages, history } = view.data;
  const wf = order.workflowCode;
  const current = order.currentStageCode ?? '';
  const doneCodes = new Set(history.map((h) => h.stageCode));
  const currentStage = stages.find((s) => s.code === current);
  const failed = current === 'CANCELLED' || current === 'NO_SHOW';
  const timeline: SiteStage[] = stages
    .filter((s) => !(wf === 'table' && s.code === 'PLACED' && current !== 'PLACED'))
    .filter((s) => (s.code === 'CANCELLED' || s.code === 'NO_SHOW') ? s.code === current : true)
    .sort((a, b) => a.ordinal - b.ordinal);
  const success = SUCCESS.has(current);
  const slugById = new Map((menu.data ?? []).map((m) => [m.id, m.slug]));

  const doCancel = () =>
    cancel.mutate({ id: order.id, reason: reason.trim() }, {
      onSuccess: () => { setConfirming(false); void qc.invalidateQueries({ queryKey: ['site-order', orderId] }); void qc.invalidateQueries({ queryKey: ['orders', 'mine'] }); },
    });

  return (
    <div className="page page--narrow space-y-6">
      <div>
        <Button asChild variant="link" className="px-0 text-muted-foreground"><Link to="/orders">My orders and bookings</Link></Button>
        <h1 className="font-brush text-4xl">{WORKFLOW_LABEL[wf] ? WORKFLOW_LABEL[wf].replace(/^./, (c) => c.toUpperCase()) : 'Order'}</h1>
        <p className="text-muted-foreground">{order.orderNumber} · {order.paymentState === 'AWAITING_PAYMENT' ? 'Awaiting payment' : order.paymentState === 'PAID' ? 'Paid' : order.paymentState === 'REFUNDED' ? 'Refunded' : order.paymentState === 'REFUND_PENDING' ? 'Refund on its way' : order.total === 0 ? 'No payment needed' : order.paymentState}</p>
      </div>

      {order.paymentState === 'AWAITING_PAYMENT' && order.total > 0 && order.paymentMode === 'ONLINE' && (
        <p className="rounded border border-border bg-card p-3 text-sm text-card-foreground">Payment is still pending. If you closed the payment window, cancel this order below and place it again.</p>
      )}

      <section aria-labelledby="tl-h" className="rounded border border-border bg-card p-5 text-card-foreground">
        <h2 id="tl-h" className="text-lg font-extrabold">Where it stands</h2>
        <ol className="mt-4 space-y-4">
          {timeline.map((s) => {
            const done = doneCodes.has(s.code) && s.code !== current;
            const isCurrent = s.code === current;
            return (
              <li key={s.code} className="flex items-center gap-4" aria-current={isCurrent ? 'step' : undefined}>
                <HankoStamp label={done ? 'DONE' : isCurrent ? 'NOW' : String(s.ordinal)} done={done || isCurrent} />
                <div>
                  <p className={`font-semibold ${!done && !isCurrent ? 'text-muted-foreground' : ''}`}>{s.label}</p>
                  {isCurrent && !s.terminal && s.targetMinutes ? <p className="text-sm text-muted-foreground">Usually within about {s.targetMinutes >= 120 ? `${Math.round(s.targetMinutes / 60)} hours` : `${s.targetMinutes} minutes`}</p> : null}
                  {isCurrent && wf === 'table' && current === 'REQUESTED' && <p className="text-sm text-muted-foreground">We will confirm within about 20 minutes.</p>}
                  {isCurrent && wf === 'brunch' && current === 'BOOKED' && <p className="text-sm text-muted-foreground">Free cancellation until your table is set (Saturday 6 pm).</p>}
                </div>
              </li>
            );
          })}
        </ol>
        {failed && <p className="mt-3 text-sm text-muted-foreground">{current === 'CANCELLED' ? (order.refundAmount ? `Refund of ${inr(order.refundAmount)} is ${order.paymentState === 'REFUNDED' ? 'complete' : 'on its way'}.` : 'This was cancelled.') : 'The table was not used.'}</p>}
      </section>

      {details && (
        <section aria-labelledby="dt-h" className="space-y-2 rounded border border-border bg-card p-5 text-card-foreground">
          <h2 id="dt-h" className="text-lg font-extrabold">Details</h2>
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
            {details.date && <><dt className="text-muted-foreground">When</dt><dd>{prettyDate(details.date)}{details.time ? ` at ${prettyTime(details.time)}` : ''}</dd></>}
            {details.seating && <><dt className="text-muted-foreground">Seating</dt><dd>{details.seating.toLowerCase()}</dd></>}
            {details.partySize ? <><dt className="text-muted-foreground">Party</dt><dd>{details.partySize}</dd></> : null}
            {details.seats ? <><dt className="text-muted-foreground">Seats</dt><dd>{details.seats}</dd></> : null}
            {details.occasion && details.occasion !== 'none' && <><dt className="text-muted-foreground">Occasion</dt><dd>{details.occasion}</dd></>}
            {details.name && <><dt className="text-muted-foreground">Name</dt><dd>{details.name} {details.phone}</dd></>}
            {details.teamName && <><dt className="text-muted-foreground">Team</dt><dd>{details.teamName}</dd></>}
            {details.notes && <><dt className="text-muted-foreground">Notes</dt><dd>{details.notes}</dd></>}
          </dl>
          <div className="flex flex-wrap gap-3 pt-2">
            <Button variant="outline" className="min-h-11" onClick={() => siteService.downloadIcs(order.id)}><CalendarPlus size={16} aria-hidden="true" /> Add to calendar</Button>
            <Button asChild variant="outline" className="min-h-11"><a href={MAPS_URL} target="_blank" rel="noopener noreferrer"><MapPin size={16} aria-hidden="true" /> Get directions</a></Button>
            {wf === 'brunch' && <Button asChild variant="outline" className="min-h-11"><a target="_blank" rel="noopener noreferrer" href={`https://wa.me/?text=${encodeURIComponent('Sunday brunch at Loco Otro, Aundh? ' + window.location.origin + '/brunch')}`}>Share on WhatsApp</a></Button>}
          </div>
          {wf !== 'pickup' && <p className="pt-2 text-sm text-muted-foreground">{ARRIVAL_NOTE}</p>}
        </section>
      )}

      <section aria-labelledby="it-h" className="rounded border border-border bg-card p-5 text-card-foreground">
        <h2 id="it-h" className="text-lg font-extrabold">Items</h2>
        <ul className="mt-2 space-y-1 text-sm">
          {order.items.map((it, i) => <li key={i} className="flex justify-between gap-3"><span>{it.name} × {it.quantity}</span><span>{inr(it.unitPrice * it.quantity)}</span></li>)}
        </ul>
        {order.adjustments.map((a, i) => <p key={i} className="flex justify-between text-sm text-muted-foreground"><span>{a.label}</span><span>{inr(a.amount)}</span></p>)}
        <p className="mt-2 flex justify-between font-extrabold"><span>Total</span><span>{order.total > 0 ? inr(order.total) : 'Free'}</span></p>
      </section>

      {success && !order.feedbackSubmitted && <FeedbackForm orderId={order.id} />}
      {success && (
        <section aria-labelledby="rate-h" className="rounded border border-border bg-card p-5 text-card-foreground">
          <h2 id="rate-h" className="text-lg font-extrabold">{wf === 'table' ? 'Rate the dishes you had' : 'Rate what you had'}</h2>
          <p className="text-sm text-muted-foreground">Reviews earn coins for writing them, whatever you rate. Details are in the <Link to="/loyalty-terms" className="text-link underline">loyalty terms</Link>.</p>
          <ul className="mt-2 space-y-1">
            {wf === 'table' ? (
              <li><Link to="/menu" className="text-link inline-flex min-h-11 items-center underline">Pick a dish on the menu to review</Link></li>
            ) : order.items.map((it, i) => {
              const slug = slugById.get(it.itemId);
              return slug ? <li key={i}><Link to={`/products/${slug}`} className="text-link inline-flex min-h-11 items-center underline">Review {it.name}</Link></li> : null;
            })}
          </ul>
        </section>
      )}

      <div className="flex flex-wrap items-center gap-3">
        {order.cancellable && currentStage && <Button variant="destructive" className="min-h-11" onClick={() => setConfirming(true)}>Cancel {wf === 'table' ? 'booking' : 'order'}</Button>}
        <Button asChild variant="outline" className="min-h-11"><Link to="/support">Need help with this {wf === 'table' ? 'booking' : 'order'}?</Link></Button>
        <Button asChild variant="ghost" className="min-h-11"><a href={WHATSAPP_URL} target="_blank" rel="noopener noreferrer"><MessageCircle size={16} aria-hidden="true" /> WhatsApp us</a></Button>
        <Button asChild variant="ghost" className="min-h-11"><Link to="/account/hub">My account</Link></Button>
      </div>

      <Dialog open={confirming} onOpenChange={setConfirming}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Cancel this {wf === 'table' ? 'booking' : 'order'}?</DialogTitle>
            <DialogDescription>
              {order.refundPreview != null && order.refundPreview > 0 ? `You will be refunded ${inr(order.refundPreview)}.` : 'Nothing was charged for this, so there is nothing to refund.'}
            </DialogDescription>
          </DialogHeader>
          <Textarea placeholder="Reason (optional)" value={reason} onChange={(e) => setReason(e.target.value)} />
          <DialogFooter>
            <Button variant="outline" onClick={() => setConfirming(false)}>Keep it</Button>
            <Button variant="destructive" disabled={cancel.isPending} onClick={doCancel}>{cancel.isPending ? 'Cancelling…' : 'Cancel'}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
