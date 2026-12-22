import test from 'node:test';
import assert from 'node:assert/strict';
import {catalogueCategories, filterCatalogue, visibleItems, cartQuantity} from '../src/catalogueLogic.js';

const restaurants = [
  {id: 'a', name: 'Campus Kitchen', items: [
    {id: '1', name: 'Dal bowl', dietaryType: 'VEGAN'},
    {id: '2', name: 'Paneer wrap', dietaryType: 'VEGETARIAN'}
  ]},
  {id: 'b', name: 'Demo Cafe', items: [{id: '3', name: 'Rice bowl', dietaryType: 'VEGAN'}]}
];

test('catalogue search finds restaurant and dish names without inventing categories', () => {
  assert.deepEqual(catalogueCategories(restaurants), ['VEGAN', 'VEGETARIAN']);
  assert.deepEqual(filterCatalogue(restaurants, '  DAL ', '').map(r => r.id), ['a']);
  assert.deepEqual(filterCatalogue(restaurants, 'cafe', 'VEGAN').map(r => r.id), ['b']);
  assert.deepEqual(filterCatalogue(restaurants, 'paneer', 'VEGAN'), []);
  assert.deepEqual(filterCatalogue(restaurants, 'unknown', ''), []);
});

test('menu filtering respects dietary category and search together', () => {
  assert.deepEqual(visibleItems(restaurants[0].items, 'bowl', 'VEGAN').map(i => i.id), ['1']);
  assert.deepEqual(visibleItems(restaurants[0].items, 'bowl', 'VEGETARIAN'), []);
});

test('cart quantities belong to the current member and handle removed items', () => {
  const group = {members: [
    {userId: 'one', items: [{itemId: '1', quantity: 2}]},
    {userId: 'two', items: [{itemId: '1', quantity: 5}]}
  ]};
  assert.equal(cartQuantity(group, 'one', '1'), 2);
  assert.equal(cartQuantity(group, 'two', '1'), 5);
  assert.equal(cartQuantity(group, 'one', '2'), 0);
  assert.equal(cartQuantity(null, 'one', '1'), 0);
});
