import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import test from 'node:test';

const build = new URL('../.output/chrome-mv3/', import.meta.url);
const read = (file) => readFileSync(new URL(file, build), 'utf8');
const manifest = JSON.parse(read('manifest.json'));

test('MV3 package requests narrow opt-in origins, no permanent host grants or default content scripts', () => {
  assert.equal(manifest.manifest_version, 3);
  assert.deepEqual(manifest.permissions.sort(), ['declarativeNetRequest','scripting','storage']);
  assert.deepEqual(manifest.optional_host_permissions.sort(), ['https://sponsor.ajay.app/*','https://www.youtube.com/*']);
  for (const field of ['host_permissions', 'content_scripts', 'externally_connectable', 'web_accessible_resources']) {
    assert.equal(field in manifest, false, field);
  }
  assert.match(read(manifest.action.default_popup), /id="app"/);
  for (const path of ['youtube-main.js','youtube-isolated.js','sponsorblock-content.js','rules/youtube-cosmetic.css']) {
    assert.ok(read(path).length > 100, path);
  }
});

test('general rules are off by default and only block five third-party hosts as subresources', () => {
  const resources = manifest.declarative_net_request.rule_resources;
  assert.deepEqual(resources, [{ id: 'basic_third_party', enabled: false, path: 'rules/basic-third-party.json' }]);
  const rules = JSON.parse(read(resources[0].path));
  assert.deepEqual(rules.flatMap((rule) => rule.condition.requestDomains).sort(), [
    'ad.doubleclick.net', 'googleads.g.doubleclick.net', 'pagead2.googlesyndication.com',
    'region1.google-analytics.com', 'www.google-analytics.com',
  ]);
  for (const { action, condition } of rules) {
    assert.deepEqual(action, { type: 'block' });
    assert.equal(condition.domainType, 'thirdParty');
    assert.ok(condition.resourceTypes.length > 0 && condition.resourceTypes.every((type) =>
      ['image', 'script', 'sub_frame', 'xmlhttprequest', 'ping'].includes(type)));
  }
});

function makeWorld(origin) {
  class Response {
    constructor(url, body, ok = true) { Object.assign(this, {url, body, ok}); }
    json() { return Promise.resolve(this.body); }
    text() { return Promise.resolve(JSON.stringify(this.body)); }
  }
  const win = {};
  win.top = win;
  runInNewContext(read('youtube-main.js'), { window: win, Response, location: { origin }, URL });
  return { win, Response };
}

const original = {
  videoDetails: { videoId: 'dQw4w9WgXcQ', title: 'A public video', playerAds: ['metadata remains'] },
  playabilityStatus: { status: 'OK' },
  adPlacements: [{ sample: true }], playerAds: [{}], adSlots: [{}],
  streamingData: { formats: [{ itag: 18 }] },
};
const expected = { videoDetails: original.videoDetails, playabilityStatus: original.playabilityStatus,
  streamingData: original.streamingData };
const plain = (value) => JSON.parse(JSON.stringify(value));

test('built MAIN script filters only the three root keys in initial objects or JSON strings', () => {
  const {win} = makeWorld('https://www.youtube.com');
  win.ytInitialPlayerResponse = original;
  assert.deepEqual(plain(win.ytInitialPlayerResponse), expected);
  assert.ok(original.playerAds.length);
  win.ytInitialPlayerResponse = JSON.stringify(original);
  assert.deepEqual(JSON.parse(win.ytInitialPlayerResponse), expected);
  const untouched = '{"videoDetails":{"videoId":"dQw4w9WgXcQ"}, "playabilityStatus":{"status":"LOGIN_REQUIRED"}}';
  win.ytInitialPlayerResponse = untouched;
  assert.equal(win.ytInitialPlayerResponse, untouched);
  win.ytInitialPlayerResponse = '{ invalid';
  assert.equal(win.ytInitialPlayerResponse, '{ invalid');
});

test('built MAIN script filters player JSON only, preserving text, login, rejected and unrelated results', async () => {
  const {Response} = makeWorld('https://www.youtube.com');
  const endpoint = 'https://www.youtube.com/youtubei/v1/player?fixture=1';
  assert.deepEqual(plain(await new Response(endpoint, original).json()), expected);
  assert.equal(await new Response(endpoint, original).text(), JSON.stringify(original));
  for (const candidate of [
    new Response('https://www.youtube.com/youtubei/v1/browse', original),
    new Response('https://unrelated.example/youtubei/v1/player', original),
    new Response(endpoint, original, false),
  ]) assert.equal(await candidate.json(), original);
  const auth = { playabilityStatus: {status:'LOGIN_REQUIRED'}, adSlots:['preserve unknown schema'] };
  assert.equal(await new Response(endpoint, auth).json(), auth);
  const off = makeWorld('https://unrelated.example');
  assert.equal(await new off.Response(endpoint, original).json(), original);
  assert.ok(!Object.hasOwn(off.win, 'ytInitialPlayerResponse'));
});

test('built isolated script observes Document before documentElement exists', () => {
  const document = { documentElement: null, querySelector: () => null, querySelectorAll: () => [] };
  const observed = [];
  const tasks = [];
  const window = { addEventListener() {} };
  window.top = window;
  runInNewContext(read('youtube-isolated.js'), {
    window, document, location: { origin: 'https://www.youtube.com' },
    chrome: { runtime: { sendMessage: async () => true } },
    HTMLButtonElement: class {},
    MutationObserver: class {
      observe(node, options) { observed.push([node, options]); }
      disconnect() {}
    },
    setTimeout(callback) { tasks.push(callback); return tasks.length; },
  });
  assert.equal(observed[0][0], document);
  assert.equal(observed[0][1].subtree, true);
  assert.equal(tasks.length, 1);
  tasks[0]();
});
