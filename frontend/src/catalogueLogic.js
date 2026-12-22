export function catalogueCategories(restaurants) {
  return [...new Set(restaurants.flatMap(r => (r.items || []).map(i => i.dietaryType).filter(Boolean)))].sort();
}

export function filterCatalogue(restaurants, query, category) {
  const term = query.trim().toLowerCase();
  return restaurants.filter(r => {
    const items = r.items || [];
    const nameMatches = !term || r.name.toLowerCase().includes(term);
    return (!category || items.some(i => i.dietaryType === category)) &&
      (nameMatches || items.some(i => (!category || i.dietaryType === category) && i.name.toLowerCase().includes(term)));
  });
}

export function visibleItems(items, query, category) {
  const term = query.trim().toLowerCase();
  return items.filter(i => (!category || i.dietaryType === category) && (!term || i.name.toLowerCase().includes(term)));
}

export function cartQuantity(group, userId, itemId) {
  return group?.members?.find(m => m.userId === userId)?.items?.find(i => i.itemId === itemId)?.quantity || 0;
}
