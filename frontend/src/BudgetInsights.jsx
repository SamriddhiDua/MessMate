import React, {lazy, Suspense, useState} from 'react';
import {spendingSeries} from './journeyLogic';
const SpendChart = lazy(() => import('./SpendChart'));

export default function BudgetInsights({transactions, spent}) {
  const [period, setPeriod] = useState('Week');
  const series = spendingSeries(transactions, period);
  const allTime = transactions.reduce((sum, transaction) => sum + Number(transaction.amountInr), 0);
  return <>
    <section className="card">
      <div className="row"><h2>Spending over time</h2><div className="chips">
        {['Week', 'Month'].map(p => <button key={p} className={'chip ' + (period === p ? 'on' : '')}
          aria-pressed={period === p} onClick={() => setPeriod(p)}>{p}</button>)}
      </div></div>
      <div className="chart"><Suspense fallback={<div className="skeleton" />}><SpendChart data={series} /></Suspense></div>
    </section>
    <section className="card"><h2>Category breakdown</h2>
      <div className="row"><b>Simulated group orders</b><b>{new Intl.NumberFormat('en-IN', {style:'currency',currency:'INR'}).format(spent)}</b></div>
      <progress value={spent ? 1 : 0} max="1" />
      <small>All-time recorded group orders: {new Intl.NumberFormat('en-IN', {style:'currency',currency:'INR'}).format(allTime)}. Other expense sources are not connected.</small>
    </section>
  </>;
}
