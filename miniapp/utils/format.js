function price(value) {
  const n = Number(value || 0);
  return Number.isInteger(n) ? String(n) : n.toFixed(2);
}

function sales(value) {
  const n = Number(value || 0);
  if (n >= 10000) {
    return (n / 10000).toFixed(1).replace('.0', '') + '万';
  }
  return String(n);
}

function time(value) {
  if (!value) {
    return '';
  }
  return String(value).replace(/-/g, '.').slice(5, 16);
}

module.exports = { price, sales, time };