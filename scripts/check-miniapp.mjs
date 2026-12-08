import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', 'miniapp');
const app = JSON.parse(fs.readFileSync(path.join(root, 'app.json'), 'utf8'));
let errors = [];

for (const page of app.pages) {
  for (const ext of ['.js', '.json', '.wxml', '.wxss']) {
    const file = path.join(root, page + ext);
    if (!fs.existsSync(file)) errors.push('missing page file: ' + page + ext);
  }
}

function walk(dir, out = []) {
  for (const name of fs.readdirSync(dir)) {
    const full = path.join(dir, name);
    const stat = fs.statSync(full);
    if (stat.isDirectory()) walk(full, out);
    else out.push(full);
  }
  return out;
}

const files = walk(root);
for (const file of files) {
  if (file.endsWith('.wxml')) {
    const content = fs.readFileSync(file, 'utf8');
    for (const match of content.matchAll(/src="(\/assets\/[^"]+)"/g)) {
      const target = path.join(root, match[1].slice(1));
      if (!fs.existsSync(target)) errors.push(`missing asset ${match[1]} referenced by ${path.relative(root, file)}`);
    }
  }
  if (file.endsWith('.wxss')) {
    const content = fs.readFileSync(file, 'utf8');
    const open = (content.match(/{/g) || []).length;
    const close = (content.match(/}/g) || []).length;
    if (open !== close) errors.push(`unbalanced braces in ${path.relative(root, file)} (${open}/${close})`);
    for (const match of content.matchAll(/url\(['"]?(\/[^'")]+)['"]?\)/g)) {
      const target = path.join(root, match[1].slice(1));
      if (!fs.existsSync(target)) errors.push(`missing asset ${match[1]} in ${path.relative(root, file)}`);
    }
  }
}

if (errors.length) {
  console.log('FAIL');
  errors.forEach((e) => console.log(' - ' + e));
  process.exit(1);
}
console.log(`OK: ${app.pages.length} pages, ${files.length} files, assets resolved`);