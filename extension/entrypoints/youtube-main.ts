import { defineUnlistedScript } from 'wxt/utils/define-unlisted-script';
import { installInitialPlayerFilter, isYouTubePlayerResponse, stripPlayerAdFields } from '../lib/youtube-player';

export default defineUnlistedScript(() => {
  if (location.origin !== 'https://www.youtube.com' || window !== window.top) return;
  try {
    installInitialPlayerFilter(window);
  } catch { /* Unsupported descriptor: leave playback untouched. */ }

  // Only successful decoded JSON from this exact first-party player endpoint.
  // Keep the original body, headers, stream, parsing errors and all unrelated responses.
  const descriptor = Object.getOwnPropertyDescriptor(Response.prototype, 'json');
  const original = descriptor?.value;
  if (!descriptor?.configurable || typeof original !== 'function') return;
  try {
    Object.defineProperty(Response.prototype, 'json', {
      ...descriptor,
      value: function json(this: Response): Promise<unknown> {
        const result = Reflect.apply(original, this, []) as Promise<unknown>;
        return this.ok && isYouTubePlayerResponse(this.url) ? result.then(stripPlayerAdFields) : result;
      },
    });
  } catch { /* Safe fallback to cosmetic filtering. */ }
});
