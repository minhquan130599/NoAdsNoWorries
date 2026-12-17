import tailwindcss from '@tailwindcss/vite';
import { defineConfig } from 'wxt';

export default defineConfig({
  manifestVersion: 3,
  vite: () => ({ plugins: [tailwindcss()] }),
  manifest: {
    name: 'NoAdsNoWorries Preview',
    description: 'Tùy chọn bộ lọc YouTube và tên miền quảng cáo/theo dõi bên thứ ba.',
    permissions: ['declarativeNetRequest', 'scripting', 'storage'],
    optional_host_permissions: ['https://www.youtube.com/*', 'https://sponsor.ajay.app/*'],
    declarative_net_request: {
      rule_resources: [
        { id: 'basic_third_party', enabled: false, path: 'rules/basic-third-party.json' },
      ],
    },
  },
});
