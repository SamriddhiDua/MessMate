import React,{useEffect,useRef,useState} from 'react';
import {api} from './services/api';
import {recommendationStatus} from './recommendationLogic';

export default function MealRecommendation({date,mealType}) {
  const [result,R]=useState(null),[loading,L]=useState(false),[error,E]=useState(false);
  const request=useRef(null);
  useEffect(()=>()=>request.current?.abort(),[]);
  async function generate() {
    request.current?.abort();
    const controller=new AbortController();
    request.current=controller; L(true); E(false); R(null);
    try {
      const response=await api.post('/radar/recommendations',{date,mealType},
        {signal:controller.signal,timeout:35000});
      if(!controller.signal.aborted) R(response.data);
    } catch {
      if(!controller.signal.aborted) E(true);
    } finally {
      if(!controller.signal.aborted) L(false);
    }
  }
  return <div className="meal-recommendation">
    <button className="chip" disabled={loading} onClick={generate}>
      {loading?recommendationStatus({loading}):result?'Refresh recommendation':'Explain this meal'}
    </button>
    {error&&<p className="error" role="alert">{recommendationStatus({error})}</p>}
    {result&&<div role="status">
      <span className="badge">{recommendationStatus({result})}</span>
      <h3>{result.summary}</h3><p>{result.preferenceGap}</p><p>{result.explanation}</p>
      <small>Evidence confidence · {result.confidence} · Source · {result.provenance?.join(', ')}</small>
      {result.alternatives?.map(a=><div className="menurow" key={a.itemId}>
        <b>{a.itemName}</b><span>{a.restaurantName} · {new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(a.priceInr)}</span>
        <small>{a.provenance} · {a.explanation}</small>
      </div>)}
    </div>}
  </div>;
}
