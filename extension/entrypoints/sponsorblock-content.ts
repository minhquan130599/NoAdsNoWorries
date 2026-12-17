import { defineUnlistedScript } from 'wxt/utils/define-unlisted-script';
import { browser } from 'wxt/browser';
import { mountSponsorBlock, type SponsorSegment } from '../utils/sponsorblock';

export default defineUnlistedScript(() => {
  if (location.origin !== 'https://www.youtube.com' || window !== window.top) return;
  const query = async (videoId: string, signal: AbortSignal): Promise<SponsorSegment[]> => {
    if (signal.aborted) return [];
    const response: unknown = await browser.runtime.sendMessage({ kind: 'noads-sponsor-watch', videoId });
    return !signal.aborted && Array.isArray(response) ? response : [];
  };
  const instance = mountSponsorBlock({ requestSegments: query });
  const switchState = (enabled: unknown) => instance.setEnabled(enabled === true);
  browser.storage.onChanged.addListener((changes, area) => {
    if (area === 'local' && changes.sponsorBlockEnabled) switchState(changes.sponsorBlockEnabled.newValue);
  });
  const boot = async () => {
    const setting = await browser.storage.local.get('sponsorBlockEnabled');
    switchState(setting.sponsorBlockEnabled);
  };
  void boot().catch(() => {});
});
