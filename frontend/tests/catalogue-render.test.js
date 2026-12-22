import test from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {createServer} from 'vite';

test('catalogue renders demo disclosure and accessible cart quantity controls', async () => {
  const server = await createServer({server: {middlewareMode: true}, appType: 'custom'});
  try {
    const {DemoNotice, CatalogueMenu} = await server.ssrLoadModule('/src/CatalogueParts.jsx');
    const notice = renderToStaticMarkup(React.createElement(DemoNotice));
    assert.match(notice, /Demo mode/);
    assert.match(notice, /checkout are simulated/);
    assert.match(notice, /Live Swiggy connectivity is unavailable/);
    const menu = renderToStaticMarkup(React.createElement(CatalogueMenu, {
      restaurant: {items: [{id: '1', name: 'Dal bowl', dietaryType: 'VEGAN', priceInr: 90}]},
      quantityFor: () => 2,
      onQuantity: () => {}
    }));
    assert.match(menu, /Add one Dal bowl/);
    assert.match(menu, /Remove one Dal bowl/);
    assert.match(menu, /₹90/);
    assert.match(menu, />2</);
  } finally {
    await server.close();
  }
});
