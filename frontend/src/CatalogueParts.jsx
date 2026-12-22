import React from 'react';
import {visibleItems} from './catalogueLogic';

export const formatInr = value => new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', maximumFractionDigits: 2
}).format(value || 0);
const label = value => value?.toLowerCase().replaceAll('_', ' ') || 'Unspecified';

export function DemoNotice() {
  return <div className="demo-notice" role="note">
    <strong>Demo mode</strong>
    <span>Catalogue prices and checkout are simulated. Live Swiggy connectivity is unavailable.</span>
  </div>;
}

export function CatalogueMenu({restaurant, quantityFor, onQuantity, busy = false, query = '', category = ''}) {
  const items = visibleItems(restaurant.items || [], query, category);
  if (!items.length) return <div className="empty">No menu items match this selection.</div>;
  return <div className="catalogue-items">{items.map(item => {
    const quantity = quantityFor?.(item.id) || 0;
    return <div className="catalogue-item" key={item.id}>
      <div className="catalogue-item-info">
        <strong>{item.name}</strong>
        <small>{label(item.dietaryType)} · {formatInr(item.priceInr)}</small>
      </div>
      {onQuantity && <div className="quantity-control" aria-label={'Quantity for ' + item.name}>
        <button type="button" aria-label={'Remove one ' + item.name} disabled={busy || !quantity}
          onClick={() => onQuantity(item.id, quantity - 1)}>−</button>
        <span aria-live="polite">{quantity}</span>
        <button type="button" aria-label={'Add one ' + item.name} disabled={busy || quantity >= 20}
          onClick={() => onQuantity(item.id, quantity + 1)}>+</button>
      </div>}
    </div>;
  })}</div>;
}

