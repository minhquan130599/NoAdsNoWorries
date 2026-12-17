import { render } from 'preact';
import { useEffect, useState } from 'preact/hooks';
import { browser } from 'wxt/browser';
import {
  ALLOW_RULE_ID_MIN, GENERAL_RULESET, MAX_EXCEPTIONS, SCOPED_REQUEST_DOMAINS,
  YOUTUBE_PERMISSIONS, YOUTUBE_SCRIPT_IDS, normalizeSite,
} from '../../lib/site-rules';

const FILTER_OPTIONS = {
  matches: YOUTUBE_PERMISSIONS.origins,
  runAt: 'document_start' as const,
  persistAcrossSessions: true,
};
const SPONSOR_ID = 'noads-youtube-sponsor';
const SPONSOR_ORIGIN = 'https://sponsor.ajay.app/*';

type PopupState = {
  youtube: boolean;
  sponsor: boolean;
  general: boolean;
  exceptions: { id: number; site: string }[];
  cosmetics: number;
  skips: number;
};

async function readState(): Promise<PopupState> {
  const [scripts, youtubeGranted, sponsorGranted, rulesets, rules, stats] = await Promise.all([
    browser.scripting.getRegisteredContentScripts(),
    browser.permissions.contains(YOUTUBE_PERMISSIONS),
    browser.permissions.contains({ origins: [SPONSOR_ORIGIN] }),
    browser.declarativeNetRequest.getEnabledRulesets(),
    browser.declarativeNetRequest.getDynamicRules(),
    browser.storage.local.get(['youtubeCosmetics', 'youtubeSkips', 'sponsorBlockEnabled']),
  ]);
  const enabled = new Set(scripts.map(({ id }) => id));
  const exceptions = rules.filter(({ id, action }) =>
    id >= ALLOW_RULE_ID_MIN && id < ALLOW_RULE_ID_MIN + MAX_EXCEPTIONS && action.type === 'allow')
    .flatMap((rule) => rule.condition.initiatorDomains?.slice(0, 1).map((site) => ({ id: rule.id, site })) ?? []);
  return {
    youtube: youtubeGranted && YOUTUBE_SCRIPT_IDS.every((id) => enabled.has(id)),
    sponsor: youtubeGranted && sponsorGranted &&
      stats.sponsorBlockEnabled === true && enabled.has(SPONSOR_ID),
    general: rulesets.includes(GENERAL_RULESET),
    exceptions,
    cosmetics: typeof stats.youtubeCosmetics === 'number' ? stats.youtubeCosmetics : 0,
    skips: typeof stats.youtubeSkips === 'number' ? stats.youtubeSkips : 0,
  };
}

async function unregister(ids: string[]) {
  const current = await browser.scripting.getRegisteredContentScripts({ ids });
  if (current.length) await browser.scripting.unregisterContentScripts({ ids: current.map(({ id }) => id) });
}

async function setYouTube(enabled: boolean): Promise<boolean> {
  if (enabled && !await browser.permissions.request(YOUTUBE_PERMISSIONS)) return false;
  await unregister(YOUTUBE_SCRIPT_IDS);
  if (!enabled) return true;
  await browser.scripting.registerContentScripts([
    { ...FILTER_OPTIONS, id: YOUTUBE_SCRIPT_IDS[0], world: 'MAIN', js: ['youtube-main.js'] },
    { ...FILTER_OPTIONS, id: YOUTUBE_SCRIPT_IDS[1], world: 'ISOLATED',
      js: ['youtube-isolated.js'], css: ['rules/youtube-cosmetic.css'] },
  ]);
  return true;
}

async function setSponsor(enabled: boolean): Promise<boolean> {
  if (enabled && !await browser.permissions.request({
    origins: [...YOUTUBE_PERMISSIONS.origins, SPONSOR_ORIGIN],
  })) return false;
  if (!enabled) {
    await browser.storage.local.set({ sponsorBlockEnabled: false });
    await unregister([SPONSOR_ID]);
    await browser.permissions.remove({ origins: [SPONSOR_ORIGIN] });
    return true;
  }
  await unregister([SPONSOR_ID]);
  await browser.scripting.registerContentScripts([{
    ...FILTER_OPTIONS, id: SPONSOR_ID, world: 'ISOLATED', js: ['sponsorblock-content.js'],
  }]);
  await browser.storage.local.set({ sponsorBlockEnabled: true });
  return true;
}

function Switch({ label, checked, readonly, change }: {
  label: string; checked: boolean; readonly: boolean; change: (enabled: boolean) => void;
}) {
  return <label class="flex items-center gap-2 py-1.5 font-semibold">
    <input type="checkbox" checked={checked} disabled={readonly} onChange={(event) => change(event.currentTarget.checked)} />
    {label}
  </label>;
}

function App() {
  const [state, setState] = useState<PopupState>();
  const [busy, setBusy] = useState(true);
  const [status, setStatus] = useState('Đang đọc trạng thái…');
  const [input, setInput] = useState('');

  useEffect(() => {
    void readState().then((next) => {
      setState(next);
      setStatus('');
    }).catch(() => setStatus('Không đọc được trạng thái. Hãy mở lại tiện ích.'))
      .finally(() => setBusy(false));
  }, []);

  async function apply(work: () => Promise<void | boolean>, done: string) {
    setBusy(true);
    try {
      const accepted = await work();
      setState(await readState());
      setStatus(accepted === false ? 'Chưa bật: bạn chưa cấp quyền cho mục này.' : done);
    } catch {
      setStatus('Không đổi được trạng thái. Hãy mở lại tiện ích và kiểm tra.');
      try { setState(await readState()); } catch { setState(undefined); }
    } finally {
      setBusy(false);
    }
  }

  async function addException() {
    if (!state) return;
    const site = normalizeSite(input);
    if (!site) { setStatus('Nhập tên miền, ví dụ example.com (không nhập đường dẫn).'); return; }
    if (state.exceptions.some((row) => row.site === site)) { setStatus('Tên miền đã có.'); return; }
    const occupied = new Set(state.exceptions.map((row) => row.id));
    let id = ALLOW_RULE_ID_MIN;
    while (occupied.has(id)) id++;
    if (id >= ALLOW_RULE_ID_MIN + MAX_EXCEPTIONS) { setStatus('Danh sách đã đạt 100 tên miền.'); return; }
    await apply(async () => {
      await browser.declarativeNetRequest.updateDynamicRules({ addRules: [{
        id, priority: 100, action: { type: 'allow' },
        condition: {
          requestDomains: SCOPED_REQUEST_DOMAINS,
          initiatorDomains: [site], domainType: 'thirdParty',
          resourceTypes: ['image', 'script', 'sub_frame', 'xmlhttprequest', 'ping'],
        },
      }] });
      setInput('');
    }, 'Đã thêm ngoại lệ cho bộ lọc tên miền.');
  }

  return <div class="space-y-3 px-4 py-3">
    <h1 class="text-base font-bold">NoAdsNoWorries Preview</h1>
    <section>
      <Switch label="Lọc YouTube" checked={state?.youtube ?? false} readonly={busy || !state}
        change={(enabled) => void apply(() => setYouTube(enabled), 'Đã lưu. Tải lại tab YouTube để áp dụng.')} />
      <p class="text-xs">Chỉ youtube.com (www). Chrome sẽ hỏi quyền cho trang này khi bật.</p>
        <Switch label="SponsorBlock" checked={state?.sponsor ?? false} readonly={busy || !state}
          change={(enabled) => void apply(() => setSponsor(enabled), 'Đã lưu. Tải lại tab YouTube để áp dụng.')} />
        <p class="text-xs">Khi bật, gửi mã video tới SponsorBlock để tìm đoạn tài trợ.</p>
      <Switch label="Lọc tên miền bên thứ ba" checked={state?.general ?? false} readonly={busy || !state}
        change={(enabled) => void apply(() => browser.declarativeNetRequest.updateEnabledRulesets(enabled
          ? { enableRulesetIds: [GENERAL_RULESET] }
          : { disableRulesetIds: [GENERAL_RULESET] }), 'Đã lưu.')} />
    </section>
    <section>
      <h2 class="text-sm font-semibold">Ngoại lệ cho bộ lọc tên miền</h2>
      <form class="my-1 flex gap-2" onSubmit={(event) => { event.preventDefault(); void addException(); }}>
        <input aria-label="Tên miền ngoại lệ" class="min-w-0 flex-1 rounded border px-2 py-1" value={input}
          maxLength={253} placeholder="example.com" disabled={busy || !state}
          onInput={(event) => setInput(event.currentTarget.value)} />
        <button class="rounded border px-2" disabled={busy || !state}>Thêm</button>
      </form>
      <ul class="max-h-28 overflow-auto">
        {state?.exceptions.map(({ id, site }) => <li key={id} class="flex justify-between py-1">
          <span class="break-all">{site}</span>
          <button aria-label={'Xóa ' + site} disabled={busy} class="px-1"
            onClick={() => void apply(() => browser.declarativeNetRequest.updateDynamicRules({ removeRuleIds: [id] }), 'Đã xóa ngoại lệ.')}>Xóa</button>
        </li>)}
      </ul>
    </section>
    <section class="text-xs">
      <p>Trên thiết bị: {state?.cosmetics ?? '—'} ô quảng cáo được ghi nhận là đã ẩn; {state?.skips ?? '—'} lượt bấm nút bỏ qua.</p>
      <p>Không đếm DNR hay số quảng cáo thực tế. Hiệu quả tùy trang và phiên bản trình phát.</p>
    </section>
    <p role="status" class="min-h-5 text-xs">{status}</p>
  </div>;
}

const root = document.querySelector('#app');
if (root) render(<App />, root);
