// 把第三方浏览器脚本从 node_modules 拷到 webapp/static/js/vendor/（npm run vendor）
import { copyFileSync, mkdirSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const dest = resolve(root, '../src/main/webapp/static/js/vendor');
mkdirSync(dest, { recursive: true });
copyFileSync(resolve(root, 'node_modules/echarts/dist/echarts.min.js'), resolve(dest, 'echarts.min.js'));
console.log('已拷贝 echarts.min.js →', dest);
