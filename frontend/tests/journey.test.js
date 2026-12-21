import test from 'node:test';
import assert from 'node:assert/strict';
import {spendingSeries,campusToday,campusMonday} from '../src/journeyLogic.js';

test('menu dates use the campus weekday across the UTC boundary', () => {
  const sundayUtc=new Date('2026-12-20T20:00:00Z');
  assert.equal(campusToday(sundayUtc),'2026-12-21');
  assert.equal(campusMonday(sundayUtc),'2026-12-21');
});

test('spending charts use campus dates and exclude other weeks and months', () => {
  const transactions = [
    {createdAt:'2026-12-20T20:00:00Z',amountInr:90},
    {createdAt:'2026-12-22T10:00:00Z',amountInr:120},
    {createdAt:'2026-11-30T10:00:00Z',amountInr:500}
  ];
  const now = new Date('2026-12-23T10:00:00Z');
  const week = spendingSeries(transactions,'Week',now);
  assert.equal(week[0].amount,90);
  assert.equal(week[1].amount,120);
  assert.equal(week.reduce((n,x)=>n+x.amount,0),210);
  const month = spendingSeries(transactions,'Month',now);
  assert.equal(month.length,5);
  assert.equal(month.reduce((n,x)=>n+x.amount,0),210);
});
