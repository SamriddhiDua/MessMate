function campusDate(value) {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit'
  }).formatToParts(new Date(value));
  const get = type => Number(parts.find(p => p.type === type).value);
  return new Date(Date.UTC(get('year'), get('month') - 1, get('day')));
}

export function campusToday(now = new Date()) {
  return campusDate(now).toISOString().slice(0, 10);
}

export function campusMonday(now = new Date()) {
  const date = campusDate(now);
  date.setUTCDate(date.getUTCDate() - (date.getUTCDay() + 6) % 7);
  return date.toISOString().slice(0, 10);
}

export function spendingSeries(transactions, period, now = new Date()) {
  const today = campusDate(now);
  const monday = new Date(today);
  monday.setUTCDate(monday.getUTCDate() - (monday.getUTCDay() + 6) % 7);
  const series = period === 'Week'
    ? ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map(day => ({ day, amount: 0 }))
    : Array.from({ length: 5 }, (_, i) => ({ day: `Days ${i * 7 + 1}–${Math.min(i * 7 + 7, 31)}`, amount: 0 }));
  for (const transaction of transactions) {
    const date = campusDate(transaction.createdAt);
    const index = period === 'Week'
      ? Math.round((date - monday) / 86400000)
      : date.getUTCFullYear() === today.getUTCFullYear() && date.getUTCMonth() === today.getUTCMonth()
        ? Math.floor((date.getUTCDate() - 1) / 7) : -1;
    if (index >= 0 && index < series.length) series[index].amount += Number(transaction.amountInr);
  }
  return series;
}
