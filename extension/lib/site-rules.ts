export const GENERAL_RULESET = 'basic_third_party';
export const YOUTUBE_PERMISSIONS = { origins: ['https://www.youtube.com/*'] };
export const YOUTUBE_SCRIPT_IDS: [string, string] = ['noads-youtube-main', 'noads-youtube-isolated'];
export const ALLOW_RULE_ID_MIN = 10000;
export const MAX_EXCEPTIONS = 100;

// Keep list identical to packaged DNR block rules, and don't allow requests outside
// this extension's own third-party filtering scope.
export const SCOPED_REQUEST_DOMAINS = [
  'ad.doubleclick.net', 'googleads.g.doubleclick.net', 'pagead2.googlesyndication.com',
  'www.google-analytics.com', 'region1.google-analytics.com',
];

export function normalizeSite(input: string): string | null {
  const clean = input.trim().toLowerCase().replace(/\.$/, '');
  return clean.length <= 253 &&
    /^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$/.test(clean) &&
    /[a-z]/.test(clean.split('.').at(-1) ?? '') ? clean : null;
}
