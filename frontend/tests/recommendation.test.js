import test from 'node:test';
import assert from 'node:assert/strict';
import {recommendationProviderLabel,recommendationStatus} from '../src/recommendationLogic.js';

test('provider labels distinguish Gemini, fallback and unknown results',()=>{
  assert.equal(recommendationProviderLabel('GEMINI'),'Gemini recommendation');
  assert.equal(recommendationProviderLabel('RULE_BASED'),'Rule-based fallback');
  assert.equal(recommendationProviderLabel('unknown'),'Recommendation source unavailable');
  assert.equal(recommendationStatus({result:{provider:'RULE_BASED'}}),'Rule-based fallback');
});
test('loading and errors take precedence over old results',()=>{
  assert.equal(recommendationStatus({loading:true,result:{provider:'GEMINI'}}),'Generating recommendation…');
  assert.equal(recommendationStatus({error:true,result:{provider:'GEMINI'}}),'Recommendation unavailable. Please try again.');
  assert.equal(recommendationStatus({}),'Generate a recommendation');
});
