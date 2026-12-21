import test from 'node:test';
import assert from 'node:assert/strict';
import {selectMeals,validateMenuFiles,updatePreviewEntry,canConfirmPreview,uploadStatusMessage} from '../src/menuLogic.js';

test('weekly menu selection respects both day and meal',()=>{
  const menu={meals:[{dayOfWeek:1,mealType:'BREAKFAST'},{dayOfWeek:1,mealType:'DINNER'},{dayOfWeek:2,mealType:'LUNCH'}]};
  assert.equal(selectMeals(menu,1,'ALL').length,2);
  assert.deepEqual(selectMeals(menu,2,'BREAKFAST'),[]);
  assert.equal(selectMeals(menu,1,'DINNER')[0].mealType,'DINNER');
});
test('preview corrections must be resolved before confirmation',()=>{
  const entries=[{dayOfWeek:null,mealType:null,itemName:'Demo item',uncertain:true}];
  assert.equal(canConfirmPreview(entries),false);
  const edited=updatePreviewEntry(entries,0,'dayOfWeek',1);
  edited[0]={...edited[0],mealType:'BREAKFAST',uncertain:false};
  assert.equal(canConfirmPreview(edited),true);
  assert.equal(entries[0].dayOfWeek,null);
});
test('failed extraction explains manual fallback',()=>{
  assert.match(uploadStatusMessage({status:'FAILED',errorDetails:'OCR unavailable.'}),/OCR unavailable.*manually/);
  assert.equal(uploadStatusMessage({status:'CONFIRMED'}),'Confirmed private menu.');
});
test('upload selection checks format, count and size',()=>{
  const png={type:'image/png',size:1024};
  assert.equal(validateMenuFiles([png]),true);
  assert.equal(validateMenuFiles([]),false);
  assert.equal(validateMenuFiles([{type:'text/plain',size:100}]),false);
  assert.equal(validateMenuFiles([{...png,size:10485761}]),false);
  assert.equal(validateMenuFiles(Array(6).fill(png)),false);
});
test('full-week selection includes all days while retaining the meal filter', () => {
  const menu={meals:[{dayOfWeek:1,mealType:'LUNCH'},{dayOfWeek:7,mealType:'LUNCH'},{dayOfWeek:7,mealType:'DINNER'}]};
  assert.deepEqual(selectMeals(menu,0,'LUNCH').map(m=>m.dayOfWeek),[1,7]);
  assert.equal(selectMeals(menu,7,'ALL').length,2);
});
