import { defineUnlistedScript } from 'wxt/utils/define-unlisted-script';
import { browser } from 'wxt/browser';

const COSMETICS = [
  'ytd-promoted-sparkles-web-renderer',
  'ytd-promoted-sparkles-text-search-renderer',
  'ytd-display-ad-renderer',
  'ytd-in-feed-ad-layout-renderer',
  'ytd-ad-slot-renderer',
  'ytd-companion-slot-renderer',
].join(',');
const SKIP = '.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button';

export default defineUnlistedScript(() => {
  if (location.origin !== 'https://www.youtube.com' || window !== window.top) return;
  const observed = new WeakSet<Element>();
  const clicked = new WeakSet<HTMLButtonElement>();
  let timer: ReturnType<typeof setTimeout> | undefined;
  let playerNode: Element | null = null;
  const playerObserver = new MutationObserver(schedule);

  function check() {
    timer = undefined;
    let cosmetics = 0;
    let skips = 0;
    for (const node of document.querySelectorAll(COSMETICS)) {
      if (observed.has(node) || getComputedStyle(node).display !== 'none') continue;
      observed.add(node);
      cosmetics++;
    }
    const nextPlayer = document.querySelector('#movie_player');
    if (nextPlayer !== playerNode) {
      playerObserver.disconnect();
      playerNode = nextPlayer;
      if (playerNode) playerObserver.observe(playerNode, {
        attributes: true, subtree: true, attributeFilter: ['class', 'disabled', 'style'],
      });
    }
    const button = playerNode?.classList.contains('ad-showing') ?
      playerNode.querySelector<HTMLButtonElement>(SKIP) : null;
    if (button instanceof HTMLButtonElement && !button.disabled &&
      !clicked.has(button) && button.getClientRects().length > 0 &&
      getComputedStyle(button).visibility === 'visible' &&
      getComputedStyle(button).opacity !== '0') {
      clicked.add(button);
      button.click();
      skips++;
    }
    if (cosmetics || skips) void browser.runtime.sendMessage({
      kind: 'noads-observed-actions', cosmetics: Math.min(cosmetics, 200), skips,
    }).catch(() => { /* Extension reload or removal. */ });
  }

  function schedule() { timer ??= setTimeout(check, 250); }
  // Document exists even if no documentElement is available yet at document_start.
  new MutationObserver(schedule).observe(document, { childList: true, subtree: true });
  window.addEventListener('yt-navigate-finish', schedule);
  schedule();
});
