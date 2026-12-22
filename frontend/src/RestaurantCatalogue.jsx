import React, {useEffect, useState} from 'react';
import {Link} from 'react-router-dom';
import {api} from './services/api';
import {catalogueCategories, filterCatalogue} from './catalogueLogic';
import './catalogue.css';

import {CatalogueMenu, DemoNotice} from './CatalogueParts';
const label = value => value?.toLowerCase().replaceAll('_', ' ') || 'Unspecified';

export function useCatalogue() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    let active = true;
    setError('');
    setData(null);
    api.get('/catalogue/restaurants').then(r => {
      if (active) setData(r.data);
    }).catch(() => {
      if (active) setError('Could not load the campus catalogue. Please try again.');
    });
    return () => { active = false; };
  }, [revision]);
  return {data, error, retry: () => setRevision(n => n + 1)};
}

export function RestaurantDiscoveryPage() {
  const {data, error, retry} = useCatalogue();
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const [expanded, setExpanded] = useState(null);
  const restaurants = data ? filterCatalogue(data, query, category) : [];
  const categories = catalogueCategories(data || []);
  return <>
    <span className="badge">CAMPUS CATALOGUE</span>
    <h1>Restaurant <em>discovery.</em></h1>
    <p>Browse your campus demo catalogue and plan a group meal.</p>
    <DemoNotice/>
    <section className="card catalogue-filters" aria-label="Catalogue filters">
      <label>Search restaurants or dishes
        <input type="search" value={query} onChange={e => setQuery(e.target.value)} placeholder="Restaurant or dish name"/>
      </label>
      <label>Dietary category
        <select value={category} onChange={e => setCategory(e.target.value)}>
          <option value="">All categories</option>
          {categories.map(c => <option key={c} value={c}>{label(c)}</option>)}
        </select>
      </label>
    </section>
    {error && <div className="card"><p className="error" role="alert">{error}</p>
      <button className="chip" onClick={retry}>Try again</button></div>}
    {!data && !error && <div className="skeleton" role="status" aria-label="Loading restaurants"/>}
    {data && !restaurants.length && <div className="empty">
      {data.length ? 'No restaurants match your search.' : 'No demo restaurants are available for this campus.'}
      {data.length > 0 && <button className="chip" onClick={() => {setQuery(''); setCategory('');}}>Clear filters</button>}
    </div>}
    <div className="catalogue-grid">{restaurants.map(r => <section className="card restaurant-card" key={r.id}>
      <span className="badge">DEMO DATA</span>
      <h2>{r.name}</h2>
      <p>{r.items.length} catalogue {r.items.length === 1 ? 'item' : 'items'}</p>
      <button className="chip" aria-expanded={expanded === r.id} onClick={() => setExpanded(expanded === r.id ? null : r.id)}>
        {expanded === r.id ? 'Close menu' : 'Browse menu'}
      </button>
      {expanded === r.id && <>
        <CatalogueMenu restaurant={r} query={r.name.toLowerCase().includes(query.trim().toLowerCase()) ? '' : query} category={category}/>
        <Link className="btn" to="/group-orders" state={{restaurantId: r.id}}>Use in group order</Link>
      </>}
    </section>)}</div>
    <Link className="chip catalogue-link" to="/group-orders">Open group orders →</Link>
  </>;
}
