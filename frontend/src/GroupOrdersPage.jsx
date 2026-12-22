import React, {useCallback, useEffect, useState} from 'react';
import {Link, useLocation} from 'react-router-dom';
import {useAuth} from './AuthContext';
import {api} from './services/api';
import {useCatalogue} from './RestaurantCatalogue';
import {CatalogueMenu, DemoNotice, formatInr} from './CatalogueParts';
import {cartQuantity} from './catalogueLogic';

const errorMessage = e => e.response?.data?.message || 'The request could not be completed. Please try again.';

export function GroupOrdersPage() {
  const {user} = useAuth();
  const {state} = useLocation();
  const catalogue = useCatalogue();
  const [groups, setGroups] = useState(null);
  const [listError, setListError] = useState('');
  const [selected, setSelected] = useState(null);
  const [name, setName] = useState('');
  const [restaurantId, setRestaurant] = useState(state?.restaurantId || '');
  const [destination, setDestination] = useState(user?.hostelName || '');
  const [code, setCode] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);
  const [revision, setRevision] = useState(0);
  const [query, setQuery] = useState('');
  const refresh = useCallback(() => setRevision(n => n + 1), []);
  useEffect(() => {
    let active = true;
    setListError('');
    api.get('/group-orders').then(r => { if (active) setGroups(r.data); })
      .catch(() => { if (active) setListError('Could not load campus groups. Please try again.'); });
    return () => { active = false; };
  }, [revision]);

  const available = catalogue.data || [];
  const chosenId = available.some(r => r.id === restaurantId) ? restaurantId : available[0]?.id || '';
  const restaurant = available.find(r => r.name === selected?.restaurantName);
  async function act(request, notice) {
    if (busy) return;
    setBusy(true); setError(''); setSuccess('');
    try {
      const response = await request();
      setSelected(response.data);
      setQuery('');
      setSuccess(notice);
      refresh();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }
  function create(e) {
    e.preventDefault();
    act(() => api.post('/group-orders', {name: name.trim(), restaurantId: chosenId, destination: destination.trim()}),
      'Group created. Share the invitation code with classmates.');
  }
  function join(e) {
    e.preventDefault();
    act(() => api.post('/group-orders/join', {code: code.trim()}), 'Joined group.');
  }
  function open(id) { act(() => api.get('/group-orders/' + id), ''); }
  function quantity(itemId, value) {
    act(() => api.put('/group-orders/' + selected.id + '/cart', {itemId, quantity: value}), 'Your demo cart was updated.');
  }
  return <>
    <span className="badge">GROUP MEALS</span>
    <h1>Group <em>Orders.</em></h1>
    <p>Create or join a campus group, then build your individual cart.</p>
    <DemoNotice/>
    <div className="chips"><Link className="chip" to="/restaurants">Browse demo restaurants →</Link></div>
    {error && <p className="error" role="alert">{error}</p>}
    {success && <p className="success" role="status">{success}</p>}
    {selected && <section className="card group-detail">
      <span className="badge">DEMO ORDER · {selected.status}</span>
      <h2>{selected.name}</h2>
      <p>{selected.restaurantName} · {selected.destination}</p>
      <p>Invitation code <strong>{selected.inviteCode}</strong></p>
      <button className="chip" disabled={busy} onClick={() => open(selected.id)}>Refresh group</button>
      {selected.status === 'OPEN' && restaurant && <>
        <h3>Build your cart</h3>
        <label>Search this menu<input type="search" value={query} onChange={e => setQuery(e.target.value)} placeholder="Find a dish"/></label>
        <CatalogueMenu restaurant={restaurant} query={query} busy={busy}
          quantityFor={id => cartQuantity(selected, user?.id, id)} onQuantity={quantity}/>
      </>}
      {selected.status === 'OPEN' && catalogue.error && <p className="error" role="alert">{catalogue.error}</p>}
      <h3>Participants and shares</h3>
      {selected.members.map(m => <p key={m.userId}>{m.name} · {formatInr(m.shareInr)}</p>)}
      <h3>Group total {formatInr(selected.totalInr)}</h3>
      {selected.status === 'OPEN' && selected.ownerId === user?.id && <div className="chips">
        <button className="btn" disabled={busy || !selected.totalInr} onClick={() => {
          if (window.confirm('Confirm simulated checkout? No real order will be placed.'))
            act(() => api.post('/group-orders/' + selected.id + '/checkout'), 'Simulated checkout recorded.');
        }}>Simulate checkout</button>
        <button className="chip" disabled={busy} onClick={() => {
          if (window.confirm('Cancel this group?'))
            act(() => api.post('/group-orders/' + selected.id + '/cancel'), 'Group cancelled.');
        }}>Cancel group</button>
      </div>}
      {selected.status === 'CHECKED_OUT' && <p>Demo confirmation saved to participating students’ budgets and points. No real order was placed.</p>}
    </section>}
    <div className="grid group-forms">
      <section className="card"><h2>Create a group</h2>
        <form onSubmit={create}>
          <label>Group name<input required maxLength={120} value={name} onChange={e => setName(e.target.value)}/></label>
          <label>Demo restaurant<select value={chosenId} onChange={e => setRestaurant(e.target.value)} required>
            {!available.length && <option value="">No restaurants available</option>}
            {available.map(r => <option key={r.id} value={r.id}>{r.name}</option>)}
          </select></label>
          <label>Delivery destination<input required maxLength={160} value={destination} onChange={e => setDestination(e.target.value)}/></label>
          <button className="btn" disabled={busy || !chosenId || !name.trim() || !destination.trim()}>Create group</button>
        </form>
        {catalogue.error && <p className="error" role="alert">{catalogue.error} <button className="chip" onClick={catalogue.retry}>Retry</button></p>}
        {!catalogue.data && !catalogue.error && <div className="skeleton" role="status" aria-label="Loading catalogue"/>}
      </section>
      <section className="card"><h2>Join by code</h2>
        <form onSubmit={join}>
          <label>Invitation code<input required maxLength={12} value={code} onChange={e => setCode(e.target.value.toUpperCase())}/></label>
          <button className="btn" disabled={busy || !code.trim()}>Join group</button>
        </form>
      </section>
    </div>
    <h2>Campus groups</h2>
    {listError ? <p className="error" role="alert">{listError} <button className="chip" onClick={refresh}>Retry</button></p>
      : !groups ? <div className="skeleton" role="status" aria-label="Loading groups"/>
      : !groups.length ? <div className="empty">No groups yet. Create one to get started.</div>
      : groups.map(g => <section className="card" key={g.id}>
        <span className="badge">{g.status}</span><h3>{g.name}</h3>
        <p>{g.restaurantName} · {g.destination}</p>
        {g.joined ? <button className="chip" disabled={busy} onClick={() => open(g.id)}>View group</button>
          : <small>Join with the creator’s invitation code.</small>}
      </section>)}
  </>;
}
