import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Heart, Plus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { inr } from '@/lib/site';
import { siteService, type MenuItem } from '@/services/siteService';
import { VegDot } from './bits';
import { pickupCartItem } from './useGuardedCart';

export function useFavourites() {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['favourites'], queryFn: siteService.favourites, enabled: isAuthenticated });
}

export default function DishCard({
  item,
  onAdd,
  reviewCoins,
  large = false,
}: {
  item: MenuItem;
  onAdd: (item: MenuItem) => void;
  reviewCoins?: number;
  large?: boolean;
}) {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const { data: favs } = useFavourites();
  const [busy, setBusy] = useState(false);
  const isFav = !!favs?.some((f) => f.itemType === item.itemType && f.itemId === item.id);

  const toggleFav = async () => {
    if (!isAuthenticated) {
      navigate(`/login?redirect=${encodeURIComponent('/menu')}`);
      return;
    }
    setBusy(true);
    try {
      if (isFav) await siteService.removeFavourite(item.itemType, item.id);
      else await siteService.addFavourite(item.itemType, item.id);
      await qc.invalidateQueries({ queryKey: ['favourites'] });
    } finally {
      setBusy(false);
    }
  };

  return (
    <article className={`flex h-full flex-col justify-between rounded border border-border bg-card p-4 text-card-foreground ${large ? 'sm:p-6' : ''}`}>
      <div>
        <div className="flex items-start justify-between gap-3">
          <h3 className={`${large ? 'text-xl' : 'text-lg'} font-extrabold leading-tight`}>
            <span className="mr-2 inline-block align-middle"><VegDot veg={item.veg} /></span>
            {item.name}
          </h3>
          <button
            type="button"
            onClick={toggleFav}
            disabled={busy}
            aria-pressed={isFav}
            aria-label={isFav ? `Remove ${item.name} from favourites` : `Save ${item.name} to favourites`}
            className="-m-2 flex h-11 w-11 shrink-0 items-center justify-center rounded-full"
          >
            <Heart size={20} className={isFav ? 'fill-[hsl(var(--terracotta))] text-[hsl(var(--terracotta))]' : 'text-muted-foreground'} />
          </button>
        </div>
        {item.description && <p className="mt-2 text-sm text-muted-foreground">{item.description}</p>}
        {item.tags.length > 0 && (
          <p className="mt-2 flex flex-wrap gap-1.5">
            {item.tags.map((t) => (
              <span key={t} className="rounded-full border border-border px-2 py-0.5 text-xs font-semibold">{t === 'GF' ? 'Gluten-free' : t === 'VEGAN' ? 'Vegan' : 'Spicy'}</span>
            ))}
          </p>
        )}
      </div>
      <div className="mt-4">
        <div className="flex items-center justify-between gap-2">
          <p className="text-lg font-extrabold">{inr(item.price)}</p>
          <Button onClick={() => onAdd(item)} className="min-h-11" aria-label={`Add ${item.name} for pickup`}>
            <Plus size={16} aria-hidden="true" /> Add for pickup
          </Button>
        </div>
        <p className="mt-2 flex flex-wrap items-center justify-between gap-2 text-xs text-muted-foreground">
          <Link to={`/products/${item.slug}`} className="text-link underline">
            Rate it{reviewCoins ? ` · earns ${reviewCoins} coins` : ''}
          </Link>
          {!item.priceConfirmed && <span>Price shown is indicative</span>}
        </p>
      </div>
    </article>
  );
}

export { pickupCartItem };
