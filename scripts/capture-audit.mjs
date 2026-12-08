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
await page.evaluate((token, info) => {
  localStorage.setItem('mall_admin_token', token);
  localStorage.setItem('mall_admin_info', info);
}, login.data.token, JSON.stringify(login.data.admin));

await page.goto('http://localhost:5173/products', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1200));
await page.screenshot({ path: path.join(OUT, 'products-pending.png') });
console.log('captured products-pending');

await page.goto('http://localhost:5173/audits', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1200));
await page.screenshot({ path: path.join(OUT, 'audits.png') });
console.log('captured audits');

const opened = await page.evaluate(() => {
  const buttons = [...document.querySelectorAll('button')];
  const btn = buttons.find((b) => b.textContent.replace(/\s/g, '') === '详情');
  if (btn) {
    btn.click();
    return true;
  }
  return false;
});
if (opened) {
  await new Promise((r) => setTimeout(r, 1200));
  await page.screenshot({ path: path.join(OUT, 'audit-detail.png') });
  console.log('captured audit-detail');
}

await page.goto('http://localhost:5173/logs', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1000));
await page.screenshot({ path: path.join(OUT, 'logs.png') });
console.log('captured logs');

await browser.close();
console.log('done');