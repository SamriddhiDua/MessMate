import {campusToday} from './journeyLogic';
import BudgetInsights from './BudgetInsights';
import React,{useCallback,useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {api} from './services/api';
import {useAuth} from './AuthContext';

const money=value=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(value||0);
const today=campusToday;
const title=value=>value?.toLowerCase().replaceAll('_',' ')||'';
const message=e=>e.response?.data?.message||'Could not reach the service. Please try again.';
function Card({children}){return <section className="card">{children}</section>}
function Badge({children}){return <span className="badge">{children}</span>}
function Notice({error,success}){return <>{error&&<p className="error" role="alert">{error}</p>}{success&&<p className="success" role="status">{success}</p>}</>}
function useLoad(path,params={}){
 const [data,D]=useState(null),[error,E]=useState(''),[loading,L]=useState(true),[revision,R]=useState(0);
 const key=JSON.stringify(params);
 const refresh=useCallback(()=>R(n=>n+1),[]);
 useEffect(()=>{let live=true;L(true);E('');api.get(path,{params:JSON.parse(key)}).then(r=>{if(live)D(r.data)}).catch(e=>{if(live)E(message(e))}).finally(()=>{if(live)L(false)});return()=>{live=false}},[path,key,revision]);
 return {data,error,loading,refresh};
}
export function RadarPage(){let [date,T]=useState(today),[meal,M]=useState('ALL'),[error,E]=useState(''),[success,S]=useState(''),[busy,B]=useState(false);
 const {data,error:loadError,loading,refresh}=useLoad('/radar',{date});
 async function signal(id,value){B(true);E('');S('');try{await api.put(`/radar/meals/${id}/feedback`,{signal:value},{params:{date}});S('Meal feedback saved.');refresh()}catch(e){E(message(e))}finally{B(false)}}
 let rows=(data?.meals||[]).filter(m=>m.date===date&&(meal==='ALL'||m.mealType===meal));
 return <><Badge>RULE BASED ANALYSIS</Badge><h1>Mess-Gap <em>Radar.</em></h1><p>Review published meals and share your own preference signals.</p>
 {data?.recurring&&<Card><Badge>{title(data.meals[0]?.provenance)}</Badge><h2>{data.menuName}</h2><small>{data.sourceDescription}</small></Card>}
 <Card><label>Date<input type="date" value={date} onChange={e=>T(e.target.value)}/></label><label>Meal<select value={meal} onChange={e=>M(e.target.value)}><option value="ALL">All meals</option>{['BREAKFAST','LUNCH','EVENING_SNACKS','DINNER'].map(x=><option key={x} value={x}>{title(x)}</option>)}</select></label></Card>
 <Notice error={error||loadError} success={success}/>{loading?<div className="skeleton"/>:!rows.length?<div className="empty">No published meals for this date and selection.</div>:rows.map(m=><Card key={m.mealId}><Badge>{title(m.provenance)}</Badge><h2>{title(m.mealType)} {m.startsAt&&`· ${m.startsAt}`}</h2><p>{m.items.join(', ')||'No items listed'}</p><p>{m.responses} responses · {m.likes} likes · {m.skips} skips · {m.notInterested} not interested</p><small>{m.gapScore==null?"Gap score pending":`Gap score: ${m.gapScore}%`} · {m.explanation}</small><div className="chips">{[['LIKE','Like'],['SKIP','Skip'],['NOT_INTERESTED','Not interested']].map(([v,l])=><button key={v} disabled={busy} className={'chip '+(m.ownSignal===v?'on':'')} onClick={()=>signal(m.mealId,v)}>{l}</button>)}</div></Card>)}
 <h2>Affordable alternatives</h2><p>Rule based suggestions from the simulated catalogue. Prices are demo values.</p>{!loading&&!data?.alternatives?.length?<div className="empty">No suitable catalogue items match your preferences and budget estimate.</div>:data?.alternatives?.map(a=><Card key={a.itemId}><Badge>DEMO DATA</Badge><h3>{a.itemName} · {money(a.priceInr)}</h3><p>{a.restaurantName} · {a.reason}</p><Link to="/group-orders">Explore group orders →</Link></Card>)}<Link to="/profile">Update food preferences →</Link></>;
}

export function GroupOrdersPage(){let {user}=useAuth();const groups=useLoad('/group-orders'),catalogue=useLoad('/catalogue/restaurants');
 const [selected,G]=useState(null),[name,N]=useState(''),[restaurant,R]=useState(''),[destination,D]=useState(user?.hostelName||''),[code,C]=useState(''),[error,E]=useState(''),[success,S]=useState(''),[busy,B]=useState(false);
 async function act(fn,notice){B(true);E('');S('');try{let r=await fn();G(r.data);S(notice);groups.refresh()}catch(e){E(message(e))}finally{B(false)}}
 function create(e){e.preventDefault();act(()=>api.post('/group-orders',{name,restaurantId:restaurant||catalogue.data?.[0]?.id,destination}),'Group created. Share its code with classmates.')}
 function join(e){e.preventDefault();act(()=>api.post('/group-orders/join',{code}),'Joined group.')}
 function open(id){act(()=>api.get(`/group-orders/${id}`),'')}
 function cart(id,quantity){act(()=>api.put(`/group-orders/${selected.id}/cart`,{itemId:id,quantity}),'Cart updated.')}
 let rest=catalogue.data?.find(r=>r.name===selected?.restaurantName),own=selected?.members.find(m=>m.userId===user?.id);
 return <><Badge>SIMULATED CHECKOUT</Badge><h1>Group <em>Orders.</em></h1><p>Share one restaurant and delivery destination. Checkout records a demo order only.</p><Notice error={error||groups.error||catalogue.error} success={success}/>
 <div className="grid"><Card><h2>Create a group</h2><form onSubmit={create}><label>Group name<input required maxLength="120" value={name} onChange={e=>N(e.target.value)}/></label><label>Demo restaurant<select value={restaurant||catalogue.data?.[0]?.id||''} onChange={e=>R(e.target.value)} required>{catalogue.data?.map(r=><option key={r.id} value={r.id}>{r.name} · {r.provenance}</option>)}</select></label><label>Delivery destination<input required maxLength="160" value={destination} onChange={e=>D(e.target.value)}/></label><button className="btn" disabled={busy||!catalogue.data?.length}>Create group</button></form></Card>
 <Card><h2>Join by code</h2><form onSubmit={join}><label>Invitation code<input required maxLength="12" value={code} onChange={e=>C(e.target.value.toUpperCase())}/></label><button className="btn" disabled={busy}>Join group</button></form></Card></div>
 <h2>Campus groups</h2>{groups.loading?<div className="skeleton"/>:!groups.data?.length?<div className="empty">No open groups yet.</div>:groups.data.map(g=><Card key={g.id}><h3>{g.name}</h3><p>{g.restaurantName} · {g.destination} · {g.status}</p>{g.joined?<button className="chip" disabled={busy} onClick={()=>open(g.id)}>View group</button>:<small>Join with the creator’s invitation code.</small>}</Card>)}
 {selected&&<Card><Badge>DEMO ORDER · {selected.status}</Badge><h2>{selected.name}</h2><button className="chip" disabled={busy} onClick={()=>open(selected.id)}>Refresh group</button><p>Invitation code <b>{selected.inviteCode}</b> · {selected.destination}</p><p>{selected.restaurantName}</p>
 {selected.status==='OPEN'&&rest?.items.map(i=>{let qty=own?.items.find(x=>x.itemId===i.id)?.quantity||0;return <div className="menurow" key={i.id}><b>{i.name}</b><span>{money(i.priceInr)}</span><div className="chips"><button className="chip" disabled={busy||!qty} onClick={()=>cart(i.id,qty-1)}>−</button><span>{qty}</span><button className="chip" disabled={busy||qty>=20} onClick={()=>cart(i.id,qty+1)}>+</button></div></div>})}
 <h3>Participants and shares</h3>{selected.members.map(m=><p key={m.userId}>{m.name} · {money(m.shareInr)}</p>)}<h3>Total {money(selected.totalInr)}</h3>
 {selected.status==='OPEN'&&selected.ownerId===user?.id&&<div className="chips"><button className="btn" disabled={busy||!selected.totalInr} onClick={()=>{if(window.confirm('Confirm simulated checkout? No real order will be placed.'))act(()=>api.post(`/group-orders/${selected.id}/checkout`),'Simulated checkout recorded.')}}>Simulate checkout</button><button className="chip" disabled={busy} onClick={()=>{if(window.confirm('Cancel this group?'))act(()=>api.post(`/group-orders/${selected.id}/cancel`),'Group cancelled.')}}>Cancel group</button></div>}
 {selected.status==='CHECKED_OUT'&&<p>Simulated confirmation saved to participating students’ budgets and points.</p>}</Card>}
 </>;
}

export function BudgetPage(){const {data,error,loading,refresh}=useLoad('/budgets/me');let [amount,A]=useState(''),[failure,F]=useState(''),[success,S]=useState(''),[busy,B]=useState(false);
 useEffect(()=>{if(data)A(String(data.budgetInr))},[data]);
 async function save(e){e.preventDefault();B(true);F('');S('');try{await api.put('/budgets/me',{amountInr:amount});S('Monthly budget saved.');refresh()}catch(x){F(message(x))}finally{B(false)}}
 return <><Badge>PROTOTYPE SPENDING</Badge><h1>Pocket-Money <em>Mode.</em></h1><Notice error={failure||error} success={success}/>{loading&&!data?<div className="skeleton"/>:data&&<><div className="grid">{[['Monthly budget',data.budgetInr],['Spent this month',data.spentInr],['Remaining',data.remainingInr],['Today',data.todayInr],['This week',data.weekInr]].map(([l,v])=><Card key={l}><small>{l}</small><h2>{money(v)}</h2></Card>)}</div><BudgetInsights transactions={data.transactions} spent={data.spentInr}/><Card><h2>Update monthly budget</h2><form onSubmit={save}><label>Budget in INR<input type="number" min="0" max="9999999999" step="0.01" required value={amount} onChange={e=>A(e.target.value)}/></label><button className="btn" disabled={busy}>Save budget</button></form></Card><h2>Transaction history</h2>{!data.transactions.length?<div className="empty">No simulated checkouts recorded yet.</div>:data.transactions.map(t=><Card key={t.id}><div className="row"><div><b>{t.groupName}</b><p>{new Date(t.createdAt).toLocaleString('en-IN')}</p></div><b>{money(t.amountInr)}</b></div><Badge>SIMULATED ORDER</Badge></Card>)}</> }</>;
}

export function WarsPage(){const {data,error,loading}=useLoad('/mess-wars');let {user}=useAuth();return <><Badge>DEMO POINTS AND REWARDS</Badge><h1>Mess <em>Wars.</em></h1><p>Successful simulated group checkouts award 10 points to each participating student and their hostel.</p><Notice error={error}/>{loading?<div className="skeleton"/>:data&&<><div className="grid"><Card><small>Your points</small><h2>{data.personalPoints}</h2></Card><Card><small>Your hostel points</small><h2>{data.hostelPoints}</h2></Card></div><Card><h2>Hostel leaderboard</h2>{data.leaderboard.map(l=><div className="menurow" key={l.hostelId}><b>#{l.rank}</b><span>{l.hostelName}{l.hostelId===user?.hostelId?' · Your hostel':''}</span><b>{l.points} pts</b></div>)}</Card><Card><h2>Weekly group challenge</h2><p>{data.challengeProgress} / {data.challengeTarget} qualifying group meals</p><progress value={Math.min(data.challengeProgress,data.challengeTarget)} max={data.challengeTarget}/><p>{data.rewardLabel}</p><Link to="/group-orders">Open group orders →</Link></Card><Card><h2>Achievements</h2>{data.achievements.length?data.achievements.map(a=><p key={a}>✦ {a}</p>):<p>Complete a simulated group checkout to earn your first achievement.</p>}</Card><h2>Points history</h2>{data.history.length?data.history.map(h=><Card key={h.groupId}>{h.groupName} · +{h.points} pts</Card>):<div className="empty">No points recorded yet.</div>}</>}</>}

export function LiveDashboard(){let {user}=useAuth();const budget=useLoad('/budgets/me'),wars=useLoad('/mess-wars'),radar=useLoad('/radar',{date:today()});
 return <><Badge>YOUR STUDENT SPACE</Badge><h1>Hey, <em>{user?.fullName?.split(' ')[0]||'student'}.</em></h1><p>{user?.campusName} · {user?.hostelName}</p><div className="grid"><Card><h2>Food budget</h2><Notice error={budget.error}/><p>{budget.loading?'Loading…':`${money(budget.data?.remainingInr)} remaining`}</p><Link to="/pocket-money">View spending →</Link></Card><Card><h2>Today’s menu</h2><Notice error={radar.error}/>{radar.data?.meals.filter(m=>m.date===today()).map(m=><p key={m.mealId}>{title(m.mealType)} · {m.items.join(', ')}</p>)}<Link to="/mess-radar">Open Radar →</Link></Card><Card><h2>Hostel points</h2><Notice error={wars.error}/><p>{wars.loading?'Loading…':`${wars.data?.hostelPoints??0} points`}</p><Link to="/mess-wars">View leaderboard →</Link></Card><Card><h2>Group meals</h2><p>Create or join a simulated group order.</p><Link to="/group-orders">Open groups →</Link></Card></div><div className="chips"><Link className="chip" to="/weekly-menu">Weekly menu</Link><Link className="chip" to="/menu-upload">Upload menu</Link></div></>;
}
