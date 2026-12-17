const AD_KEYS = ['adPlacements', 'playerAds', 'adSlots'] as const;
type JsonRecord = Record<string, unknown>;
const isRecord = (value: unknown): value is JsonRecord =>
  value !== null && typeof value === 'object' && !Array.isArray(value);

export function stripPlayerAdFields(value: unknown): unknown {
  if (!isRecord(value) || !isRecord(value.videoDetails) ||
    typeof value.videoDetails.videoId !== 'string') return value;
  // Root fields only. Never scan nested metadata, credentials or arbitrary page JSON.
  if (!AD_KEYS.some((key) => Object.hasOwn(value, key))) return value;
  const result = { ...value };
  for (const key of AD_KEYS) delete result[key];
  return result;
}

export function isYouTubePlayerResponse(url: string): boolean {
  try {
    const parsed = new URL(url);
    return parsed.origin === 'https://www.youtube.com' &&
      parsed.pathname === '/youtubei/v1/player';
  } catch {
    return false;
  }
}

function filterInitial(value: unknown): unknown {
  if (typeof value !== 'string') return stripPlayerAdFields(value);
  if (value.length > 2_000_000 || !value.trimStart().startsWith('{')) return value;
  try {
    const parsed: unknown = JSON.parse(value);
    const filtered = stripPlayerAdFields(parsed);
    return filtered !== parsed ? JSON.stringify(filtered) : value;
  } catch {
    return value;
  }
}

export function installInitialPlayerFilter(target: Window): void {
  const key = 'ytInitialPlayerResponse';
  const current = Object.getOwnPropertyDescriptor(target, key);
  if (current && (!current.configurable || current.get || current.set || !current.writable)) return;
  let value = filterInitial(current?.value);
  Object.defineProperty(target, key, {
    configurable: true,
    enumerable: current?.enumerable ?? true,
    get: () => value,
    set: (next: unknown) => { value = filterInitial(next); },
  });
}
