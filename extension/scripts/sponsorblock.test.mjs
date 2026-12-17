import test from 'node:test';
import assert from 'node:assert/strict';
import { fetchSponsorSegments, mountSponsorBlock, parseSponsorSegments, pickSponsorSeek, watchVideoId } from '../utils/sponsorblock.ts';

const id = 'abcdefghijk';
const other = 'lmnopqrstuv';
const watch = (id) => 'https://www.youtube.com/watch?v=' + id;

test('only standard HTTPS YouTube watch IDs are eligible', () => {
  assert.equal(watchVideoId(watch(id) + '&list=hello'), id);
  assert.equal(watchVideoId(watch(id) + '&v=' + other), null);
  assert.equal(watchVideoId('https://www.youtube.com.example.invalid/watch?v=' + id), null);
  assert.equal(watchVideoId('https://www.youtube.com/shorts/' + id), null);
  assert.equal(watchVideoId('https://www.youtube.com/watch?v=bad'), null);
});

test('validate sponsor category, action, target and ranges from official API', () => {
  assert.deepEqual(parseSponsorSegments([
    { category: 'sponsor', actionType: 'skip', segment: [20, 24], videoDuration: 80 },
    { category: 'sponsor', segment: [1, 2] },
    { category: 'sponsor', actionType: 'mute', segment: [1, 2] },
    { category: 'intro', segment: [3, 6] },
    { category: 'sponsor', segment: [-1, 6] },
    { category: 'sponsor', segment: [6, 3] },
    { category: 'sponsor', segment: ['1', 2] },
    { category: 'sponsor', segment: [1, 7], videoDuration: 3 },
    { category: 'sponsor', segment: [1, 2], videoID: other },
  ], id), [{ start: 1, end: 2, duration: null }, { start: 20, end: 24, duration: 80 }]);
  assert.deepEqual(parseSponsorSegments({ segments: [] }, id), []);
});

test('fixed-origin lookup sends only the video ID and no credentials', async () => {
  let called = 0;
  const result = await fetchSponsorSegments(id, new AbortController().signal, async (url, init) => {
    called++;
    assert.equal(url.href, 'https://sponsor.ajay.app/api/skipSegments?videoID=' + id);
    assert.equal(init.credentials, 'omit');
    assert.equal(init.referrerPolicy, 'no-referrer');
    assert.equal(init.redirect, 'error');
    return Response.json([{ category: 'sponsor', segment: [3, 6] }]);
  });
  assert.equal(called, 1);
  assert.deepEqual(result, [{ start: 3, end: 6, duration: null }]);
});

test('malformed, absent, oversized, aborted and network responses fail open', async () => {
  for (const fetcher of [
    async () => new Response('bad JSON'),
    async () => new Response(null, { status: 404 }),
    async () => new Response('[' + ' '.repeat(140000) + ']'),
    async () => { throw Error('offline'); },
  ]) assert.deepEqual(await fetchSponsorSegments(id, new AbortController().signal, fetcher), []);
  const stop = new AbortController();
  stop.abort();
  let called = false;
  assert.deepEqual(await fetchSponsorSegments(id, stop.signal, async () => { called = true; return new Response(); }), []);
  assert.equal(called, false);
});

test('only seek within a bounded, current sponsor range and never in live media', () => {
  const items = [{ start: 5, end: 8, duration: 30 }, { start: 7, end: 10, duration: 30 }];
  assert.deepEqual(pickSponsorSeek(items, 7.1, 30, new Set()), { time: 10, key: '7:10' });
  assert.equal(pickSponsorSeek(items, 7.1, 30, new Set(['5:8', '7:10'])), null);
  for (const duration of [NaN, Infinity, 0, 9, 120]) {
    assert.equal(pickSponsorSeek(items, 7.1, duration, new Set()), null);
  }
  assert.equal(pickSponsorSeek(items, 4.999, 30, new Set()), null);
  assert.equal(pickSponsorSeek(items, 9.98, 30, new Set()), null);
});

function fakePage() {
  let timer;
  let ad = false;
  const window = Object.assign(new EventTarget(), {
    location: { href: watch(id) },
    setInterval: (tick) => { timer = tick; return 1; },
    clearInterval: () => { timer = undefined; },
  });
  const video = Object.assign(new EventTarget(), {
    currentTime: 6, duration: 30, currentSrc: 'blob:testing-clip', readyState: 4,
    paused: false, seeking: false, ended: false,
    closest: () => ({ matches: () => ad }),
  });
  const document = Object.assign(new EventTarget(), { querySelector: () => video });
  return {
    window, document, video,
    tick: () => timer?.(),
    setAd: (value) => { ad = value; },
  };
}
const flush = () => new Promise((resolve) => setImmediate(resolve));

test('opt-in only, skips once, respects rewinds and stops when disabled', async () => {
  const page = fakePage();
  let calls = 0;
  const controller = mountSponsorBlock({
    pageWindow: page.window,
    pageDocument: page.document,
    requestSegments: async () => {
      calls++;
      return [{ start: 5, end: 10, duration: 30 }];
    },
  });
  page.tick();
  assert.equal(calls, 0);
  controller.setEnabled(true);
  controller.setEnabled(false);
  await flush();
  assert.equal(calls, 0); // opt-out before the request starts
  controller.setEnabled(true);
  await flush();
  assert.equal(calls, 1);
  assert.equal(page.video.currentTime, 10);
  page.video.currentTime = 6;
  page.tick();
  assert.equal(page.video.currentTime, 6);
  controller.setEnabled(false);
  page.tick();
  assert.equal(page.video.currentTime, 6);
  controller.dispose();
});

test('SPA transition aborts old lookup and waits for new media before seeking', async () => {
  const page = fakePage();
  const pending = [];
  const controller = mountSponsorBlock({
    pageWindow: page.window,
    pageDocument: page.document,
    initialEnabled: true,
    requestSegments: (videoId, signal) => new Promise((resolve) => pending.push({ videoId, signal, resolve })),
  });
  await flush();
  assert.equal(pending[0].videoId, id);
  page.document.dispatchEvent(new Event('yt-navigate-start'));
  page.window.location.href = watch(other);
  page.document.dispatchEvent(new Event('yt-navigate-finish'));
  pending[0].resolve([{ start: 5, end: 10, duration: 30 }]);
  await flush();
  assert.equal(pending[0].signal.aborted, true);
  assert.equal(pending.length, 1);
  assert.equal(page.video.currentTime, 6);
  page.video.currentSrc = 'blob:testing-new-clip';
  page.tick();
  await flush();
  assert.equal(pending[1].videoId, other);
  pending[1].resolve([{ start: 5, end: 12, duration: 30 }]);
  await flush();
  assert.equal(page.video.currentTime, 12);
  controller.dispose();
});

test('ads and live/unknown media do not trigger a lookup or seek', async () => {
  const page = fakePage();
  page.setAd(true);
  let calls = 0;
  const controller = mountSponsorBlock({
    pageWindow: page.window,
    pageDocument: page.document,
    initialEnabled: true,
    requestSegments: async () => {
      calls++;
      return [{ start: 5, end: 10, duration: 30 }];
    },
  });
  await flush();
  assert.equal(calls, 0);
  page.setAd(false);
  page.video.duration = Infinity;
  page.tick();
  await flush();
  assert.equal(calls, 0);
  assert.equal(page.video.currentTime, 6);
  controller.dispose();
});
