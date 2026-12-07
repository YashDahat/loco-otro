import { useState, type ReactNode } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCart } from '@/cart';
import type { CartItem } from '@/cart';
import { WORKFLOW_LABEL } from '@/lib/site';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { toast } from 'sonner';

/** Workflow of a cart line (set by our add buttons; foundation product pages default to pickup). */
export const lineWorkflow = (i: CartItem): string =>
  String((i.metadata as { workflowCode?: string } | undefined)?.workflowCode ?? 'pickup');

/**
 * Adds items while keeping the cart to ONE workflow, so a customer never reaches checkout's mixed-cart
 * conflict. If the cart holds another workflow's lines, a dialog offers: go to the cart, or clear and continue.
 */
export function useGuardedCart(): {
  add: (items: { item: Omit<CartItem, 'quantity'>; quantity: number }[], workflowCode: string, opts?: { replaceSame?: boolean; after?: () => void }) => void;
  dialog: ReactNode;
} {
  const { cartItems, addItem, removeItem, clearCart } = useCart();
  const navigate = useNavigate();
  const [pending, setPending] = useState<null | { items: { item: Omit<CartItem, 'quantity'>; quantity: number }[]; wf: string; opts?: { replaceSame?: boolean; after?: () => void } }>(null);

  const doAdd = (items: { item: Omit<CartItem, 'quantity'>; quantity: number }[], wf: string, opts?: { replaceSame?: boolean; after?: () => void }) => {
    if (opts?.replaceSame) {
      cartItems.filter((i) => lineWorkflow(i) === wf).forEach((i) => removeItem(i.id, i.variantKey));
    }
    items.forEach(({ item, quantity }) => addItem(item, quantity));
    if (opts?.after) opts.after();
    else toast.success('Added to your order');
  };

  const add = (items: { item: Omit<CartItem, 'quantity'>; quantity: number }[], wf: string, opts?: { replaceSame?: boolean; after?: () => void }) => {
    const other = cartItems.find((i) => lineWorkflow(i) !== wf);
    if (other) {
      setPending({ items, wf, opts });
      return;
    }
    doAdd(items, wf, opts);
  };

  const existing = cartItems[0] ? lineWorkflow(cartItems[0]) : null;
  const dialog = (
    <Dialog open={pending != null} onOpenChange={(o) => !o && setPending(null)}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>One thing at a time</DialogTitle>
          <DialogDescription>
            Your cart has a {existing ? WORKFLOW_LABEL[existing] ?? existing : 'different'} in it. A {pending ? WORKFLOW_LABEL[pending.wf] ?? pending.wf : ''} is a separate order. Check the first one out, or start fresh?
          </DialogDescription>
        </DialogHeader>
        <DialogFooter className="gap-2 sm:gap-2">
          <Button variant="outline" onClick={() => { setPending(null); navigate('/cart'); }}>Go to cart</Button>
          <Button
            onClick={() => {
              if (!pending) return;
              clearCart();
              const p = pending;
              setPending(null);
              // clearCart is async state: add on next tick so the new line lands in the emptied cart
              setTimeout(() => doAdd(p.items, p.wf, { after: p.opts?.after }), 0);
            }}
          >
            Clear and continue
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );

  return { add, dialog };
}

export const pickupCartItem = (m: { id: number; name: string; price: number; imageUrl?: string | null; workflowCode: string; lunchSet?: boolean }): Omit<CartItem, 'quantity'> => ({
  id: `PRODUCT:${m.id}`,
  name: m.name,
  unitPrice: m.price,
  imageUrl: m.imageUrl ?? undefined,
  metadata: { itemType: 'PRODUCT', itemId: m.id, workflowCode: m.workflowCode, lunchSet: !!m.lunchSet },
});
