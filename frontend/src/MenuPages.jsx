import {campusMonday} from './journeyLogic';
import React,{useEffect,useState} from 'react';
import {Link,useNavigate,useParams} from 'react-router-dom';
import {api} from './services/api';
import {menuDays,mealTypes,selectMeals,validateMenuFiles,updatePreviewEntry,canConfirmPreview,uploadStatusMessage} from './menuLogic';
import {useAuth} from './AuthContext';

const days=menuDays;
const meals=mealTypes;
const tags=['VEGETARIAN','VEGAN','CONTAINS_DAIRY','CONTAINS_GLUTEN','CONTAINS_NUTS'];
const label=s=>s?.toLowerCase().replaceAll('_',' ')||'Unassigned';
const errorText=e=>e.response?.data?.message||'Request failed. Check the backend connection and try again.';
const monday=campusMonday;
function Notice({error}){return error?<p className="error" role="alert">{error}</p>:null}
function MenuLinks(){let {user}=useAuth();return <div className="chips"><Link className="chip" to="/weekly-menu">Weekly menu</Link><Link className="chip" to="/menu-upload">Upload menu</Link><Link className="chip" to="/menu-history">My uploads</Link>{user?.role==='ADMIN'&&<Link className="chip" to="/menu-admin">Menu management</Link>}</div>}
export function WeeklyMenuPage(){
  const [data,D]=useState([]),[date,T]=useState(monday),[day,S]=useState(0),[meal,M]=useState('ALL'),
    [history,H]=useState(false),[error,E]=useState(''),[loading,L]=useState(true);
  useEffect(()=>{
    let live=true; L(true); E('');
    api.get('/menus',{params:{date,history}}).then(r=>{if(live)D(r.data)})
      .catch(e=>{if(live)E(errorText(e))}).finally(()=>{if(live)L(false)});
    return()=>{live=false};
  },[date,history]);
  return <>
    <span className="badge">CAMPUS MENU</span><h1>Weekly <em>mess menu.</em></h1><MenuLinks/>
    <div className="card">
      <label>Browse date<input type="date" value={date} required onChange={e=>{if(e.target.value)T(e.target.value)}}/></label>
      <label><input type="checkbox" checked={history} onChange={e=>H(e.target.checked)}/> Previous published versions</label>
      <div className="chips">
        <button className={'chip '+(day===0?'on':'')} onClick={()=>S(0)}>Full week</button>
        {days.map((d,i)=><button key={d} className={'chip '+(day===i+1?'on':'')} onClick={()=>S(i+1)}>{d}</button>)}
      </div>
      <label>Meal<select value={meal} onChange={e=>M(e.target.value)}><option>ALL</option>
        {meals.map(m=><option key={m} value={m}>{label(m)}</option>)}</select></label>
    </div>
    <Notice error={error}/>
    {loading?<div className="skeleton"/>:!data.length?<div className="empty">No published menu for this date.</div>:
      data.map(m=><section className="card" key={m.id}>
        <span className="badge">{label(m.provenance)} · {m.status}</span>
        <h2>{m.menuName||(m.recurring?'Recurring weekly menu':'Week of '+m.weekStart)}{history?' · v'+m.version:''}</h2>
        {m.recurring&&<p>Repeats weekly · {m.sourceDescription}</p>}
        {!m.recurring&&<p>{m.sourceDescription}</p>}
        {days.map((d,i)=>{
          const selected=selectMeals(m,day,meal).filter(x=>x.dayOfWeek===i+1);
          return selected.length>0&&<div className="menu-day" key={d}>
            <h3>{d}</h3>{selected.map(x=><div key={x.mealType}>
              <h4>{label(x.mealType)} {x.startsAt&&'· '+x.startsAt}</h4>
              {x.items.map((item,n)=><div className="menurow" key={n}><b>{item.name}</b>
                <span>{item.description}</span><small>{item.tags?.map(label).join(' · ')}</small></div>)}
            </div>)}
          </div>
        })}
        {!selectMeals(m,day,meal).length&&<p>No meals for this selection.</p>}
      </section>)}
  </>;
}
export function UploadPage(){let [files,F]=useState([]),[progress,P]=useState(0),[busy,B]=useState(false),[error,E]=useState('');let nav=useNavigate();
function select(list){let next=Array.from(list);E('');if(!validateMenuFiles(next)){E('Choose up to 5 PDF, JPEG or PNG files, each at most 10 MB.');return}F(next)}
async function submit(e){e.preventDefault();if(!files.length)return;B(true);E('');P(0);let form=new FormData();files.forEach(f=>form.append('files',f));try{let r=await api.post('/menu-uploads',form,{headers:{'Content-Type':undefined},onUploadProgress:e=>P(e.total?Math.round(e.loaded/e.total*100):0)});nav(r.data.length===1?`/menu-uploads/${r.data[0].id}`:'/menu-history')}catch(x){E(errorText(x))}finally{B(false)}}
return <><span className="badge">PRIVATE MENU</span><h1>Upload a <em>menu.</em></h1><MenuLinks/><form className="card" onSubmit={submit}><div className="empty" onDragOver={e=>e.preventDefault()} onDrop={e=>{e.preventDefault();select(e.dataTransfer.files)}}><p>Drop PDF, JPEG or PNG files here, or choose files.</p><input type="file" accept="application/pdf,image/jpeg,image/png" multiple onChange={e=>select(e.target.files)}/></div><p>Up to 5 files, 10 MB each. Your uploads are private.</p>{files.map((f,i)=><p key={i}>{f.name}</p>)}{busy&&<progress value={progress} max="100" aria-label="Upload progress"/>}<Notice error={error}/><button className="btn" disabled={busy||!files.length}>{busy?`Uploading ${progress}% · processing`:'Upload and process'}</button></form></>}
export function UploadHistory(){let [data,D]=useState([]),[error,E]=useState('');useEffect(()=>{api.get('/menu-uploads').then(r=>D(r.data)).catch(e=>E(errorText(e)))},[]);return <><h1>My <em>uploads.</em></h1><MenuLinks/><Notice error={error}/>{!data.length&&!error?<div className="empty">No uploads yet.</div>:data.map(u=><section className="card" key={u.id}><b>{u.originalFilename}</b><p>{u.status} · {u.createdAt}</p><Link className="btn outline" to={`/menu-uploads/${u.id}`}>Review upload</Link></section>)}</>}

const blank=()=>({dayOfWeek:null,date:null,mealType:null,startsAt:null,endsAt:null,itemName:'',uncertain:true,tags:[]});
export function UploadPreview(){let {id}=useParams(),[upload,U]=useState(null),[entries,S]=useState([]),[error,E]=useState(''),[busy,B]=useState(false);
function apply(u){U(u);S(u.entries.length?u.entries:[blank()])}
useEffect(()=>{api.get(`/menu-uploads/${id}`).then(r=>apply(r.data)).catch(e=>E(errorText(e)))},[id]);
function change(i,field,value){S(a=>updatePreviewEntry(a,i,field,value))}
async function action(kind){E('');if(kind==='confirm'&&!canConfirmPreview(entries)){E('Resolve all uncertain fields and add at least one item before confirming.');return}B(true);try{let r=kind==='retry'?await api.post(`/menu-uploads/${id}/retry`):kind==='cancel'?await api.delete(`/menu-uploads/${id}`):kind==='confirm'?await api.post(`/menu-uploads/${id}/confirm`,{entries}):await api.put(`/menu-uploads/${id}/preview`,{entries});if(kind==='cancel'){U({status:'CANCELLED'});return}apply(r.data)}catch(x){E(errorText(x))}finally{B(false)}}
return <><h1>Review <em>extraction.</em></h1><MenuLinks/><Notice error={error}/>{upload&&<><section className="card"><b>{upload.originalFilename}</b><p>Status · {upload.status} / {upload.extractionStatus}</p>{upload.errorDetails&&<p role="status">{uploadStatusMessage(upload)}</p>}<details><summary>Original extracted text</summary><pre>{upload.originalText||'No text extracted.'}</pre></details></section>{upload.status==='CONFIRMED'&&<section className="card"><h2>Confirmed private menu</h2>{upload.entries.map((x,i)=><div className="menurow" key={i}><b>{days[x.dayOfWeek-1]}</b><span>{label(x.mealType)} · {x.itemName}</span><small>{x.tags?.map(label).join(' · ')}</small></div>)}</section>}{!['CONFIRMED','CANCELLED'].includes(upload.status)&&<section className="card">{entries.map((x,i)=><div className="editor-row" key={i}><label>Day<select value={x.dayOfWeek||''} onChange={e=>change(i,'dayOfWeek',e.target.value?Number(e.target.value):null)}><option value="">Choose day</option>{days.map((d,n)=><option key={d} value={n+1}>{d}</option>)}</select></label><label>Meal<select value={x.mealType||''} onChange={e=>change(i,'mealType',e.target.value||null)}><option value="">Choose meal</option>{meals.map(m=><option key={m}>{m}</option>)}</select></label><label>Date (optional)<input type="date" value={x.date||''} onChange={e=>{let v=e.target.value;change(i,'date',v||null);if(v)change(i,'dayOfWeek',((new Date(v+'T12:00:00').getDay()+6)%7)+1)}}/></label><label>Food item<input value={x.itemName} onChange={e=>change(i,'itemName',e.target.value)}/></label><label>Starts<input type="time" value={x.startsAt||''} onChange={e=>change(i,'startsAt',e.target.value||null)}/></label><label>Ends<input type="time" value={x.endsAt||''} onChange={e=>change(i,'endsAt',e.target.value||null)}/></label><label>Dietary tags<select multiple value={x.tags||[]} onChange={e=>change(i,'tags',Array.from(e.target.selectedOptions,o=>o.value))}>{tags.map(t=><option key={t}>{t}</option>)}</select></label><label><input type="checkbox" checked={x.uncertain} onChange={e=>change(i,'uncertain',e.target.checked)}/> Needs review</label><button type="button" className="chip" onClick={()=>S(a=>a.filter((_,n)=>n!==i))}>Remove</button></div>)}<div className="chips"><button className="chip" onClick={()=>S(a=>[...a,blank()])}>Add item</button><button className="chip" disabled={busy} onClick={()=>action('save')}>Save corrections</button><button className="btn" disabled={busy} onClick={()=>action('confirm')}>Confirm private menu</button><button className="chip" disabled={busy} onClick={()=>action('retry')}>Retry extraction</button><button className="chip" disabled={busy} onClick={()=>{if(window.confirm('Cancel this upload?'))action('cancel')}}>Cancel</button></div></section>}</>}</>}

export function AdminMenuPage(){let [recurring,R]=useState(false),[menuName,Z]=useState('');let [campuses,C]=useState([]),[campusId,I]=useState(''),[hostels,H]=useState([]),[hostelId,J]=useState(''),[week,W]=useState(monday),[source,Q]=useState('DEMO_DATA'),[description,D]=useState('Illustrative menu entered for demonstration'),[mealsData,M]=useState([]),[list,L]=useState([]),[editing,F]=useState(null),[error,E]=useState(''),[message,G]=useState('');
useEffect(()=>{api.get('/campuses').then(r=>{C(r.data);if(r.data[0])I(r.data[0].id)}).catch(e=>E(errorText(e)))},[]);
useEffect(()=>{if(!campusId)return;api.get(`/campuses/${campusId}/hostels`).then(r=>H(r.data)).catch(e=>E(errorText(e)));api.get('/menus/admin',{params:{campusId}}).then(r=>L(r.data)).catch(e=>E(e.response?.status===403?'Administrator access is required.':errorText(e)))},[campusId]);
function refresh(){return api.get('/menus/admin',{params:{campusId}}).then(r=>L(r.data))}
function edit(m){F(m.id);I(m.campusId);J(m.hostelId||'');W(m.weekStart||monday());R(!!m.recurring);Z(m.menuName||'');Q(m.provenance);D(m.sourceDescription);M(m.meals.map(x=>({...x,items:x.items.map(i=>({...i}))})));G('')}
function fresh(){F(null);R(false);Z('');W(monday());M([]);G('New draft')}
function change(n,patch){M(a=>a.map((x,i)=>i===n?{...x,...patch}:x))}
function item(n,k,patch){change(n,{items:mealsData[n].items.map((x,i)=>i===k?{...x,...patch}:x)})}
async function save(){E('');G('');try{let body={campusId,hostelId:hostelId||null,weekStart:recurring?null:week,recurring,menuName:menuName||null,provenance:source,sourceDescription:description,meals:mealsData};let r=editing?await api.put(`/menus/${editing}`,body):await api.post('/menus',body);F(r.data.id);G('Draft saved.');await refresh()}catch(e){E(errorText(e))}}
async function state(id,action){if(!window.confirm(`${action} this menu version?`))return;try{await api.post(`/menus/${id}/${action}`);G(`Menu ${action} completed.`);await refresh();if(editing===id)fresh()}catch(e){E(errorText(e))}}
return <><span className="badge">ADMINISTRATION</span><h1>Menu <em>management.</em></h1><MenuLinks/><Notice error={error}/>{message&&<p role="status">{message}</p>}<section className="card"><label>Campus<select value={campusId} onChange={e=>{I(e.target.value);J('');fresh()}}>{campuses.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></label><label>Hostel scope<select value={hostelId} onChange={e=>J(e.target.value)}><option value="">Campus wide</option>{hostels.map(h=><option key={h.id} value={h.id}>{h.name}</option>)}</select></label><label><input type="checkbox" checked={recurring} disabled={!!editing} onChange={e=>R(e.target.checked)}/> Recurring weekly template</label>{recurring?<label>Menu name<input value={menuName} maxLength="160" onChange={e=>Z(e.target.value)}/></label>:<label>Monday of week<input type="date" value={week} onChange={e=>W(e.target.value)}/></label>}<label>Provenance<select value={source} onChange={e=>Q(e.target.value)}>{['DEMO_DATA','ADMIN_ENTERED','USER_PROVIDED_INFORMATION','USER_PROVIDED','VERIFIED_PUBLIC_INFORMATION'].map(t=><option key={t}>{t}</option>)}</select></label><label>Source description<input value={description} onChange={e=>D(e.target.value)}/></label>{mealsData.map((m,n)=><div className="editor-row" key={n}><label>Day<select value={m.dayOfWeek} onChange={e=>change(n,{dayOfWeek:Number(e.target.value)})}>{days.map((d,i)=><option key={d} value={i+1}>{d}</option>)}</select></label><label>Meal<select value={m.mealType} onChange={e=>change(n,{mealType:e.target.value})}>{meals.map(t=><option key={t}>{t}</option>)}</select></label><label>Starts<input type="time" value={m.startsAt||''} onChange={e=>change(n,{startsAt:e.target.value||null})}/></label><label>Ends<input type="time" value={m.endsAt||''} onChange={e=>change(n,{endsAt:e.target.value||null})}/></label>{m.items.map((x,k)=><div key={k}><label>Food<input value={x.name} onChange={e=>item(n,k,{name:e.target.value})}/></label><label>Description<input value={x.description||''} onChange={e=>item(n,k,{description:e.target.value})}/></label><label>Tags<select multiple value={x.tags||[]} onChange={e=>item(n,k,{tags:Array.from(e.target.selectedOptions,o=>o.value)})}>{tags.map(t=><option key={t}>{t}</option>)}</select></label><button className="chip" onClick={()=>change(n,{items:m.items.filter((_,i)=>i!==k)})}>Remove food</button></div>)}<button className="chip" onClick={()=>change(n,{items:[...m.items,{name:'',description:'',tags:[]}]})}>Add food</button> <button className="chip" onClick={()=>M(a=>a.filter((_,i)=>i!==n))}>Remove meal</button></div>)}<details><summary>Preview weekly timetable</summary>{days.map((d,i)=><div key={d}><h3>{d}</h3>{mealsData.filter(m=>m.dayOfWeek===i+1).map((m,k)=><p key={k}>{label(m.mealType)} {m.startsAt||''} · {m.items.map(x=>x.name).join(', ')||'No items'}</p>)}</div>)}</details><div className="chips"><button className="chip" onClick={()=>M(a=>[...a,{dayOfWeek:1,mealType:'BREAKFAST',startsAt:null,endsAt:null,items:[]}])}>Add meal</button><button className="btn" onClick={save}>Save draft</button><button className="chip" onClick={fresh}>New draft</button></div></section><h2>Versions</h2>{list.map(m=><section className="card" key={m.id}><b>{m.menuName||(m.recurring?'Recurring template':m.weekStart)} · v{m.version} · {m.status}</b><p>{label(m.provenance)}</p>{m.status==='DRAFT'&&<><button className="chip" onClick={()=>edit(m)}>Edit</button> <button className="chip" onClick={()=>state(m.id,'publish')}>Publish</button></>}<button className="chip" onClick={()=>{F(null);I(m.campusId);J(m.hostelId||'');W(m.weekStart||monday());R(!!m.recurring);Z(m.menuName||'');Q(m.provenance);D(m.sourceDescription);M(m.meals.map(x=>({...x,items:x.items.map(i=>({...i}))})));G('Copied into a new draft.')}}>Copy as new draft</button> {m.status!=='ARCHIVED'&&<button className="chip" onClick={()=>state(m.id,'archive')}>Archive</button>}</section>)}</>}
