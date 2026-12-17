const VIDEO_ID = /^[A-Za-z0-9_-]{11}$/;
const API = 'https://sponsor.ajay.app/api/skipSegments';
const MAX_RESPONSE_BYTES = 128 * 1024;
const MAX_SECONDS = 24 * 60 * 60;
const MAX_ROWS = 256;

export type SponsorSegment = Readonly<{
  start: number;
  end: number;
  duration: number | null;
}>;

export function isYouTubeVideoId(value: unknown): value is string {
  return typeof value === 'string' && VIDEO_ID.test(value);
}

export function watchVideoId(url: string): string | null {
  try {
    const parsed = new URL(url);
    if (parsed.protocol !== 'https:' || parsed.port || parsed.username || parsed.password
      || !['www.youtube.com', 'youtube.com'].includes(parsed.hostname) || parsed.pathname !== '/watch') return null;
    const ids = parsed.searchParams.getAll('v');
    return ids.length === 1 && isYouTubeVideoId(ids[0]) ? ids[0] : null;
  } catch {
    return null;
  }
}

export function parseSponsorSegments(data: unknown, videoId: string): SponsorSegment[] {
  if (!isYouTubeVideoId(videoId) || !Array.isArray(data) || data.length > MAX_ROWS) return [];
  const rows: SponsorSegment[] = [];
  for (const item of data) {
    if (!item || typeof item !== 'object' || item.category !== 'sponsor'
      || (item.actionType !== undefined && item.actionType !== 'skip')
      || (item.videoID !== undefined && item.videoID !== videoId)
      || !Array.isArray(item.segment) || item.segment.length !== 2) continue;
    const [start, end] = item.segment;
    if (!Number.isFinite(start) || !Number.isFinite(end)
      || start < 0 || end - start < 0.15 || end > MAX_SECONDS) continue;
    const declared = item.videoDuration;
    if (declared !== undefined && declared !== 0
      && (!Number.isFinite(declared) || declared <= 0 || declared > MAX_SECONDS || end > declared + 0.5)) continue;
    rows.push({ start, end, duration: declared || null });
  }
  return normalizeSegments(rows);
}

/** Only fixed-origin background code should call this. The caller verifies opt-in and sender. */
export async function fetchSponsorSegments(
  videoId: string,
  signal: AbortSignal,
  fetcher: typeof fetch = fetch,
): Promise<SponsorSegment[]> {
  if (!isYouTubeVideoId(videoId) || signal.aborted) return [];
  const url = new URL(API);
  // Server defaults to the sponsor category. Do not send full YouTube URLs, account, or history.
  url.searchParams.set('videoID', videoId);
  const controller = new AbortController();
  const cancel = () => controller.abort();
  const timer = setTimeout(cancel, 6000);
  signal.addEventListener('abort', cancel, { once: true });
  try {
    const response = await fetcher(url, {
      signal: controller.signal,
      credentials: 'omit',
      referrerPolicy: 'no-referrer',
      redirect: 'error',
      cache: 'no-store',
    });
    if (!response.ok || !response.body) return [];
    const encodedLength = response.headers.get('content-length');
    if (encodedLength !== null && Number(encodedLength) > MAX_RESPONSE_BYTES) return [];
    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8', { fatal: true });
    let length = 0;
    let body = '';
    try {
      while (true) {
        const part = await reader.read();
        if (part.done) break;
        length += part.value.byteLength;
        if (length > MAX_RESPONSE_BYTES) return [];
        body += decoder.decode(part.value, { stream: true });
      }
      body += decoder.decode();
    } finally {
      void reader.cancel().catch(() => {});
      reader.releaseLock();
    }
    return controller.signal.aborted ? [] : parseSponsorSegments(JSON.parse(body), videoId);
  } catch {
    return []; // Never interrupt playback because an optional API is unavailable.
  } finally {
    clearTimeout(timer);
    signal.removeEventListener('abort', cancel);
  }
}

function normalizeSegments(value: unknown): SponsorSegment[] {
  if (!Array.isArray(value) || value.length > MAX_ROWS) return [];
  return value.filter((row): row is SponsorSegment => row !== null && typeof row === 'object'
    && Number.isFinite(row.start) && Number.isFinite(row.end) && row.start >= 0
    && row.end - row.start >= 0.15 && row.end <= MAX_SECONDS
    && (row.duration === null || (Number.isFinite(row.duration)
      && row.duration > 0 && row.duration <= MAX_SECONDS && row.end <= row.duration + 0.5)))
    .map(({ start, end, duration }) => ({ start, end, duration }))
    .sort((a, b) => a.start - b.start || b.end - a.end);
}

export function pickSponsorSeek(
  segments: readonly SponsorSegment[],
  position: number,
  duration: number,
  skipped: ReadonlySet<string>,
): { time: number; key: string } | null {
  if (!Number.isFinite(duration) || duration <= 0 || duration > MAX_SECONDS
    || !Number.isFinite(position) || position < 0 || position >= duration) return null;
  let seek: { time: number; key: string } | null = null;
  for (const segment of segments) {
    if (!Number.isFinite(segment.start) || !Number.isFinite(segment.end) || segment.start < 0
      || segment.end > duration || segment.end - segment.start < 0.15
      || (segment.duration !== null && (!Number.isFinite(segment.duration)
      || Math.abs(segment.duration - duration) > 2))) continue;
    if (position < segment.start || position >= segment.end - 0.05) continue;
    const key = `${segment.start}:${segment.end}`;
    if (skipped.has(key)) continue;
    // Leave the browser in charge of the natural end of the video.
    const time = Math.min(segment.end, duration - 0.05);
    if (time - position >= 0.1 && (seek === null || time > seek.time)) seek = { time, key };
  }
  return seek;
}

type SponsorBlockOptions = {
  initialEnabled?: boolean;
  requestSegments: (videoId: string, signal: AbortSignal) => Promise<SponsorSegment[]>;
  pageWindow?: Window;
  pageDocument?: Document;
};

/** Bind only on YouTube; default off, and disable/dispose in response to storage changes or teardown. */
export function mountSponsorBlock(options: SponsorBlockOptions) {
  const pageWindow = options.pageWindow ?? window;
  const pageDocument = options.pageDocument ?? document;
  let enabled = false;
  let disposed = false;
  let navigating = false;
  let videoId: string | null = null;
  let controller: AbortController | null = null;
  let video: HTMLVideoElement | null = null;
  let retired: { video: HTMLVideoElement; source: string } | null = null;
  let interval: ReturnType<Window['setInterval']> | null = null;
  let segments: SponsorSegment[] = [];
  const skipped = new Set<string>();

  function reset(nextId: string | null) {
    controller?.abort();
    controller = null;
    videoId = nextId;
    segments = [];
    skipped.clear();
  }

  function bind(next: HTMLVideoElement | null) {
    if (next === video) return;
    video?.removeEventListener('timeupdate', tick);
    video?.removeEventListener('loadedmetadata', metadata);
    video = next;
    video?.addEventListener('timeupdate', tick);
    video?.addEventListener('loadedmetadata', metadata);
  }

  function metadata() {
    if (retired && video === retired.video && video.currentSrc !== retired.source) retired = null;
    tick();
  }

  function ineligible(element: HTMLVideoElement) {
    return element.paused || element.seeking || element.ended || element.readyState < 2
      || !Number.isFinite(element.duration) || element.duration <= 0
      || element.duration > MAX_SECONDS
      || element.closest('#movie_player')?.matches('.ad-showing, .ad-interrupting, .ytp-live') === true;
  }

  function tick() {
    if (!enabled || disposed || navigating) return;
    const currentId = watchVideoId(pageWindow.location.href);
    if (currentId !== videoId) {
      if (video) retired = { video, source: video.currentSrc };
      reset(currentId);
    }
    if (currentId === null) {
      bind(null);
      return;
    }
    bind(pageDocument.querySelector<HTMLVideoElement>('#movie_player video.html5-main-video'));
    const current = video;
    if (!current || !current.currentSrc || ineligible(current)) return;
    if (retired?.video === current && retired.source === current.currentSrc) return;
    retired = null;

    if (!controller) {
      const lookup = new AbortController();
      controller = lookup;
      void Promise.resolve().then(() =>
        enabled && !disposed && !lookup.signal.aborted && controller === lookup
          && watchVideoId(pageWindow.location.href) === currentId
          ? options.requestSegments(currentId, lookup.signal) : [],
      ).then((results) => {
        if (enabled && !disposed && !lookup.signal.aborted && controller === lookup
          && videoId === currentId && watchVideoId(pageWindow.location.href) === currentId) {
          segments = normalizeSegments(results);
          tick();
        }
      }).catch(() => {});
      return;
    }
    const action = pickSponsorSeek(segments, current.currentTime, current.duration, skipped);
    if (!action) return;
    // Mark every overlapping segment passed by this seek so intentional rewinds are respected.
    for (const segment of segments) {
      if (segment.start <= current.currentTime && segment.end <= action.time + 0.05) {
        skipped.add(`${segment.start}:${segment.end}`);
      }
    }
    skipped.add(action.key);
    try { current.currentTime = action.time; } catch { /* Unseekable media: fail open. */ }
  }

  function startNavigation() {
    navigating = true;
    if (video) retired = { video, source: video.currentSrc };
    reset(null);
    bind(null);
  }

  function finishNavigation() {
    navigating = false;
    tick();
  }

  function setEnabled(next: boolean) {
    if (disposed || enabled === next) return;
    enabled = next;
    if (next) {
      pageDocument.addEventListener('yt-navigate-start', startNavigation);
      pageDocument.addEventListener('yt-navigate-finish', finishNavigation);
      pageWindow.addEventListener('popstate', finishNavigation);
      interval = pageWindow.setInterval(tick, 500);
      tick();
    } else {
      pageDocument.removeEventListener('yt-navigate-start', startNavigation);
      pageDocument.removeEventListener('yt-navigate-finish', finishNavigation);
      pageWindow.removeEventListener('popstate', finishNavigation);
      if (interval !== null) pageWindow.clearInterval(interval);
      interval = null;
      navigating = false;
      reset(null);
      retired = null;
      bind(null);
    }
  }

  setEnabled(options.initialEnabled === true);
  return {
    setEnabled,
    dispose() {
      setEnabled(false);
      disposed = true;
    },
  };
}
