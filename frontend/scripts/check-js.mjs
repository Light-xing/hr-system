// 对 webapp/static/js 下自己写的脚本做 ES Module 语法检查（跳过 vendor/）。
// 说明：node --check <文件> 对不在 "type":"module" 包内的 .js 文件会漏报语法错误，
// 所以逐个以 --input-type=module 从标准输入检查。
import { readdirSync, readFileSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../../src/main/webapp/static/js');

function walk(dir) {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const full = join(dir, entry.name);
    if (entry.isDirectory()) return entry.name === 'vendor' ? [] : walk(full);
    return entry.name.endsWith('.js') ? [full] : [];
  });
}

const files = walk(root);
let failed = 0;
for (const file of files) {
  const result = spawnSync(process.execPath, ['--input-type=module', '--check'], {
    input: readFileSync(file),
    encoding: 'utf8',
  });
  if (result.status !== 0) {
    failed += 1;
    console.error(`✗ ${relative(root, file)}\n${(result.stderr || '').split('\n').slice(0, 4).join('\n')}`);
  }
}

if (failed) {
  console.error(`JS 语法检查：${failed} / ${files.length} 个文件有错误`);
  process.exit(1);
}
console.log(`JS 语法检查通过：${files.length} 个文件`);
