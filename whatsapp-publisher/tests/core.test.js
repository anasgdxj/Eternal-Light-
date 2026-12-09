import test from 'node:test';
import assert from 'node:assert/strict';
import { CRON_SCHEDULES, buildPublicationText, escapeHtml, getIstanbulSlot, sortContentByUsage } from '../core.js';

test('08:00 Istanbul maps to morning', () => assert.deepEqual(getIstanbulSlot('2026-12-09T05:00:00.000Z'), {localDate:'2026-12-09',hour:8,slot:'morning'}));
test('14:00 Istanbul maps to midday', () => assert.deepEqual(getIstanbulSlot('2026-12-09T11:00:00.000Z'), {localDate:'2026-12-09',hour:14,slot:'midday'}));
test('20:00 Istanbul maps to evening', () => assert.deepEqual(getIstanbulSlot('2026-12-09T17:00:00.000Z'), {localDate:'2026-12-09',hour:20,slot:'evening'}));
test('unconfigured hours do not create slots', () => assert.equal(getIstanbulSlot('2026-12-09T18:00:00.000Z').slot, null));
test('invalid dates are rejected', () => assert.throws(() => getIstanbulSlot('not-a-date'), {name:'TypeError'}));
test('content rotates by usage, previous use and stable ID', () => {
  const items=[{id:'c',times_used:2,last_used:'2026-12-08'},{id:'b',times_used:1,last_used:'2026-12-07'},{id:'a',times_used:1,last_used:null}];
  assert.deepEqual(sortContentByUsage(items).map(x=>x.id), ['a','b','c']);
});
test('publication includes provenance and app footer', () => {
  const value=buildPublicationText({title:'ذكر',body:'نص',source_label:'البخاري 6306',source_url:'https://sunnah.com/bukhari:6306'});
  assert.match(value,/البخاري 6306/); assert.match(value,/sunnah.com/); assert.match(value,/noor-alabad.pages.dev/);
});
test('HTML text is escaped', () => assert.equal(escapeHtml('<b>&"\''), '&lt;b&gt;&amp;&quot;&#39;'));
test('Cron expression is Istanbul 08:00, 14:00 and 20:00 UTC-adjusted', () => assert.deepEqual(CRON_SCHEDULES,['0 5,11,17 * * *']));
