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

const clickByText = async (text) => {
  const clicked = await page.evaluate((label) => {
    const buttons = [...document.querySelectorAll('button')];
    const target = buttons.find((b) => b.textContent.replace(/\s/g, '').includes(label));
    if (target) {
      target.click();
      return true;
    }
    return false;
  }, text);
  return clicked;
};

await page.goto('http://localhost:5173/orders', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1200));
await clickByText('详情');
await new Promise((r) => setTimeout(r, 1400));
await page.screenshot({ path: path.join(OUT, 'order-drawer.png') });
console.log('captured order-drawer');

await page.goto('http://localhost:5173/products', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1200));
await clickByText('新增商品');
await new Promise((r) => setTimeout(r, 900));
await page.screenshot({ path: path.join(OUT, 'product-dialog.png') });
console.log('captured product-dialog');

await page.goto('http://localhost:5173/users', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1000));
await page.screenshot({ path: path.join(OUT, 'users.png') });

await page.goto('http://localhost:5173/categories', { waitUntil: 'networkidle0' });
await new Promise((r) => setTimeout(r, 1000));
await page.screenshot({ path: path.join(OUT, 'categories.png') });

await browser.close();
console.log('done');