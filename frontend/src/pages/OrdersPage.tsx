import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Button } from '@/components/ui/button';
import { useMyOrders } from '@/hooks/orderHooks';
import { siteService } from '@/services/siteService';
import { HankoStamp } from '@/components/site/bits';
import { pickupCartItem, useGuardedCart } from '@/components/site/useGuardedCart';
import { WORKFLOW_LABEL, inr, prettyDate, prettyTime } from '@/lib/site';

const FILTERS = [
  { key: 'all', label: 'All' },
  { key: 'table', label: 'Tables' },
  { key: 'brunch', label: 'Brunch' },
  { key: 'pickup', label: 'Pickup' },
];

const friendly = (code?: string | null) => (code ? code.toLowerCase().replace(/_/g, ' ').replace(/^./, (c) => c.toUpperCase()) : '-');

export default function OrdersPage() {
  const navigate = useNavigate();
  const { add, dialog } = useGuardedCart();
  const { data: orders, isLoading } = useMyOrders();
  const details = useQuery({ queryKey: ['site-order-details'], queryFn: siteService.myOrderDetails });
  const [filter, setFilter] = useState('all');

  const byId = new Map((details.data ?? []).map((d) => [d.orderId, d]));
  const shown = (orders ?? []).filter((o) => filter === 'all' || o.workflowCode === filter);

  return (
    <div className="page page--narrow space-y-5">
      <h1 className="font-brush text-4xl">Orders and bookings</h1>
      <div className="flex flex-wrap gap-2" role="group" aria-label="Filter">
        {FILTERS.map((f) => (
          <button key={f.key} type="button" aria-pressed={filter === f.key} onClick={() => setFilter(f.key)}
            className={`min-h-11 rounded-full border px-4 text-sm font-semibold ${filter === f.key ? 'border-primary bg-primary text-primary-foreground' : 'border-border'}`}>{f.label}</button>
        ))}
      </div>

      {isLoading ? <p className="text-muted-foreground">Loading…</p> : shown.length === 0 ? (
        <div className="rounded border border-border bg-card p-5 text-card-foreground">
          <p>Nothing yet. Book a table or order for pickup.</p>
          <div className="mt-3 flex flex-wrap gap-3">
            <Button asChild className="min-h-11"><Link to="/book">Book a table</Link></Button>
            <Button asChild variant="outline" className="min-h-11"><Link to="/menu">Order for pickup</Link></Button>
          </div>
        </div>
      ) : (
        <ul className="space-y-3">
          {shown.map((o) => {
            const d = byId.get(o.id);
            return (
              <li key={o.id} className="flex flex-wrap items-center justify-between gap-3 rounded border border-border bg-card p-4 text-card-foreground">
                <Link to={`/orders/${o.id}`} className="flex min-w-0 flex-1 items-center gap-3">
                  <HankoStamp label={(o.workflowCode ?? '').slice(0, 5).toUpperCase()} />
                  <span className="min-w-0">
                    <span className="block font-extrabold">{WORKFLOW_LABEL[o.workflowCode] ? WORKFLOW_LABEL[o.workflowCode].replace(/^./, (c) => c.toUpperCase()) : o.orderNumber} · {o.orderNumber}</span>
                    <span className="block text-sm text-muted-foreground">
                      {d?.date ? `${prettyDate(d.date)}${d.time ? ' at ' + prettyTime(d.time) : ''}` : new Date(o.createdAt).toLocaleDateString('en-IN')} · {friendly(o.currentStageCode)}
                    </span>
                  </span>
                </Link>
                <span className="font-extrabold">{o.total > 0 ? inr(o.total) : 'Free'}</span>
                {o.workflowCode === 'pickup' && (
                  <Button variant="outline" className="min-h-11" onClick={() => add(
                    o.items.map((it) => ({ item: pickupCartItem({ id: it.itemId, name: it.name, price: it.unitPrice, imageUrl: it.imageUrl, workflowCode: 'pickup' }), quantity: it.quantity })),
                    'pickup',
                    { after: () => navigate('/cart') },
                  )}>Order again</Button>
                )}
              </li>
            );
          })}
        </ul>
      )}
      <p className="text-sm text-muted-foreground">Need help with an order? <Link to="/support" className="text-link underline">Support</Link> · <Link to="/account/hub" className="text-link underline">My account</Link></p>
      {dialog}
    </div>
  );
}
