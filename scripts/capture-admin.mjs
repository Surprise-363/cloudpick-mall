import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import puppeteer from 'puppeteer-core';

const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';
const OUT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), 'screenshots');
fs.mkdirSync(OUT, { recursive: true });

const login = await (await fetch('http://localhost:8080/api/admin/auth/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username: 'admin', password: 'admin123' })
})).json();

const browser = await puppeteer.launch({
  executablePath: EDGE,
  headless: 'new',
  args: ['--no-sandbox', '--disable-gpu', '--force-device-scale-factor=1']
});
const page = await browser.newPage();
await page.setViewport({ width: 1440, height: 900 });

await page.goto('http://localhost:5173/login', { waitUntil: 'networkidle0' });
await page.screenshot({ path: path.join(OUT, 'login.png') });

await page.evaluate((token, info) => {
  localStorage.setItem('mall_admin_token', token);
  localStorage.setItem('mall_admin_info', info);
}, login.data.token, JSON.stringify(login.data.admin));

const pages = [
  ['dashboard', '/dashboard'],
  ['products', '/products'],
  ['categories', '/categories'],
  ['banners', '/banners'],
  ['orders', '/orders'],
  ['users', '/users'],
  ['settings', '/settings']
];

for (const [name, route] of pages) {
  await page.goto('http://localhost:5173' + route, { waitUntil: 'networkidle0' });
  await new Promise((r) => setTimeout(r, 1500));
  await page.screenshot({ path: path.join(OUT, name + '.png') });
  console.log('captured', name);
}

await browser.close();
console.log('done ->', OUT);