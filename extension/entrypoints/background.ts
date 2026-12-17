import { defineBackground } from 'wxt/utils/define-background';
import { browser } from 'wxt/browser';
import { fetchSponsorSegments, watchVideoId } from '../utils/sponsorblock';

export default defineBackground(() => {
  let pending = Promise.resolve();
  const sponsorOrigin = { origins: ['https://sponsor.ajay.app/*'] };
  const inflight = new Map<number, AbortController>();
  const abortAll = () => { for (const controller of inflight.values()) controller.abort(); };
  browser.storage.onChanged.addListener((changes, area) => {
    if (area === 'local' && changes.sponsorBlockEnabled?.newValue === false) abortAll();
  });
  browser.permissions.onRemoved.addListener(({ origins }) => {
    if (origins?.some((origin) => origin.includes('sponsor.ajay.app'))) abortAll();
  });
  browser.runtime.onMessage.addListener((message: unknown, sender, reply) => {
    if (!message || typeof message !== 'object' || !('kind' in message) ||
      sender.frameId !== 0 || !sender.url?.startsWith('https://www.youtube.com/')) return false;
    if (message.kind === 'noads-sponsor-watch') {
      const videoId = watchVideoId(sender.url);
      const tab = sender.tab?.id;
      if (!videoId || !('videoId' in message) || message.videoId !== videoId || tab === undefined) return false;
      if (inflight.size >= 32 && !inflight.has(tab)) return false;
      inflight.get(tab)?.abort();
      const controller = new AbortController();
      inflight.set(tab, controller);
      const lookup = async () => {
        const permitted = await browser.permissions.contains(sponsorOrigin);
        const setting = await browser.storage.local.get('sponsorBlockEnabled');
        if (!permitted || setting.sponsorBlockEnabled !== true || controller.signal.aborted) return [];
        return fetchSponsorSegments(videoId, controller.signal);
      };
      void lookup().then(reply, () => reply([])).finally(() => {
        if (inflight.get(tab) === controller) inflight.delete(tab);
      });
      return true;
    }
    if (message.kind !== 'noads-observed-actions') return false;
    const { cosmetics, skips } = message as { cosmetics?: unknown; skips?: unknown };
    if (typeof cosmetics !== 'number' || typeof skips !== 'number' ||
      !Number.isSafeInteger(cosmetics) || cosmetics < 0 || cosmetics > 200 ||
      !Number.isSafeInteger(skips) || skips < 0 || skips > 1) return false;
    pending = pending.catch(() => {}).then(async () => {
      const stored = await browser.storage.local.get(['youtubeCosmetics', 'youtubeSkips']);
      const prior = (value: unknown) => typeof value === 'number' && Number.isSafeInteger(value) && value >= 0 ? value : 0;
      await browser.storage.local.set({
        youtubeCosmetics: Math.min(Number.MAX_SAFE_INTEGER, prior(stored.youtubeCosmetics) + cosmetics),
        youtubeSkips: Math.min(Number.MAX_SAFE_INTEGER, prior(stored.youtubeSkips) + skips),
      });
    });
    void pending.then(() => reply(true), () => reply(false));
    return true;
  });
});
