<template>
  <div class="dashboard" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>运营总览</h2>
        <p>实时掌握店铺经营动态</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新数据</el-button>
    </div>

    <div class="kpi-grid">
      <div class="kpi card-panel" v-for="item in kpis" :key="item.label">
        <div class="kpi-icon" :style="{ background: item.bg, color: item.color }">
          <el-icon :size="22"><component :is="item.icon" /></el-icon>
        </div>
        <div class="kpi-body">
          <div class="kpi-label">{{ item.label }}</div>
          <div class="kpi-value">{{ item.value }}</div>
          <div class="kpi-foot">{{ item.foot }}</div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="chart-card card-panel">
        <div class="card-head">
          <div>
            <h3>销售趋势</h3>
            <p>近 {{ days }} 天支付金额与订单量</p>
          </div>
          <el-radio-group v-model="days" size="small" @change="load">
            <el-radio-button :value="7">7 天</el-radio-button>
            <el-radio-button :value="14">14 天</el-radio-button>
          </el-radio-group>
        </div>
        <div ref="trendRef" class="trend-chart"></div>
      </div>

      <div class="pie-card card-panel">
        <div class="card-head">
          <div>
            <h3>分类销售占比</h3>
            <p>按已支付订单统计</p>
          </div>
        </div>
        <div ref="pieRef" class="pie-chart"></div>
      </div>
    </div>

    <div class="bottom-grid">
      <div class="hot card-panel">
        <div class="card-head">
          <div><h3>热销商品 TOP5</h3><p>按累计销量排序</p></div>
        </div>
        <div class="hot-list">
          <div class="hot-item" v-for="(p, i) in hotProducts" :key="p.id">
            <span class="rank" :class="'r' + i">{{ i + 1 }}</span>
            <img class="hot-img" :src="p.cover" />
            <div class="hot-info">
              <div class="hot-name">{{ p.name }}</div>
              <div class="hot-bar"><span :style="{ width: barWidth(p) }"></span></div>
            </div>
            <div class="hot-sales">{{ p.sales }}<small> 件</small></div>
          </div>
          <el-empty v-if="!hotProducts.length" description="暂无数据" :image-size="70" />
        </div>
      </div>

      <div class="latest card-panel">
        <div class="card-head">
          <div><h3>最新订单</h3><p>实时同步用户下单动态</p></div>
          <el-button text type="primary" @click="$router.push('/orders')">查看全部</el-button>
        </div>
        <el-table :data="latestOrders" size="small">
          <el-table-column prop="orderNo" label="订单号" min-width="150" />
          <el-table-column label="用户" min-width="90">
            <template #default="{ row }">{{ row.nickname || '—' }}</template>
          </el-table-column>
          <el-table-column label="金额" width="100">
            <template #default="{ row }">¥{{ money(row.payAmount) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="130">
            <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import * as echarts from 'echarts';
import dayjs from 'dayjs';
import { Refresh, Money, ShoppingCart, Goods, User } from '@element-plus/icons-vue';
import { getDashboard } from '../api';

const loading = ref(true);
const days = ref(7);
const summary = ref({});
const trend = ref({ dates: [], sales: [], orders: [] });
const categories = ref([]);
const hotProducts = ref([]);
const latestOrders = ref([]);

const trendRef = ref();
const pieRef = ref();
let trendChart = null;
let pieChart = null;
let resizeObserver = null;

const kpis = computed(() => {
  const s = summary.value;
  const growth = calcGrowth(s.todaySales, s.yesterdaySales);
  return [
    {
      label: '今日销售额',
      value: '¥' + money(s.todaySales),
      foot: growth === null ? '暂无昨日对比数据' : `较昨日 ${growth >= 0 ? '+' : ''}${growth}%`,
      icon: Money,
      bg: '#f0edff',
      color: '#6d5cff'
    },
    {
      label: '今日订单',
      value: (s.todayOrders || 0) + ' 单',
      foot: `待发货 ${s.pendingShip || 0} 单`,
      icon: ShoppingCart,
      bg: '#fff4e8',
      color: '#f09a3c'
    },
    {
      label: '在售商品',
      value: (s.totalProducts || 0) + ' 件',
      foot: '全部上架商品',
      icon: Goods,
      bg: '#e9f8f2',
      color: '#2fae86'
    },
    {
      label: '注册用户',
      value: (s.totalUsers || 0) + ' 人',
      foot: '累计小程序用户',
      icon: User,
      bg: '#eaf1ff',
      color: '#3f6fe0'
    }
  ];
});

const maxSales = computed(() => Math.max(1, ...hotProducts.value.map((p) => Number(p.sales) || 0)));

function barWidth(p) {
  return Math.max(6, Math.round(((Number(p.sales) || 0) / maxSales.value) * 100)) + '%';
}

function calcGrowth(today, yesterday) {
  const t = Number(today || 0);
  const y = Number(yesterday || 0);
  if (!y) {
    return null;
  }
  return (((t - y) / y) * 100).toFixed(1);
}

function money(v) {
  return Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function fmtTime(v) {
  return v ? dayjs(v).format('MM-DD HH:mm') : '—';
}

function statusText(status) {
  return { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消' }[status] || '未知';
}

function statusType(status) {
  return { 0: 'warning', 1: 'primary', 2: 'info', 3: 'success', 4: 'info' }[status] || 'info';
}

function renderTrend() {
  if (!trendRef.value) {
    return;
  }
  if (!trendChart) {
    trendChart = echarts.init(trendRef.value);
  }
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { top: 0, right: 0, itemWidth: 10, itemHeight: 10, textStyle: { color: '#8b90a0' } },
    grid: { left: 8, right: 12, top: 44, bottom: 6, containLabel: true },
    xAxis: {
      type: 'category',
      data: trend.value.dates,
      axisLine: { lineStyle: { color: '#eceef5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8b90a0' }
    },
    yAxis: [
      {
        type: 'value',
        name: '销售额',
        nameTextStyle: { color: '#b4b9c8' },
        axisLabel: { color: '#8b90a0' },
        splitLine: { lineStyle: { type: 'dashed', color: '#f0f1f6' } }
      },
      {
        type: 'value',
        name: '订单数',
        nameTextStyle: { color: '#b4b9c8' },
        axisLabel: { color: '#8b90a0' },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: trend.value.sales,
        lineStyle: { width: 3, color: '#6d5cff' },
        itemStyle: { color: '#6d5cff' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(109,92,255,0.26)' },
            { offset: 1, color: 'rgba(109,92,255,0.02)' }
          ])
        }
      },
      {
        name: '订单数',
        type: 'bar',
        yAxisIndex: 1,
        barWidth: 12,
        data: trend.value.orders,
        itemStyle: { color: 'rgba(255,154,92,0.85)', borderRadius: [6, 6, 0, 0] }
      }
    ]
  }, true);
}

function renderPie() {
  if (!pieRef.value) {
    return;
  }
  if (!pieChart) {
    pieChart = echarts.init(pieRef.value);
  }
  const data = categories.value.map((c) => ({ name: c.name, value: Number(c.amount) || 0 }));
  pieChart.setOption({
    color: ['#6d5cff', '#8f7bff', '#ff9a5c', '#4cc9b0', '#f06a9a', '#3f6fe0'],
    tooltip: { trigger: 'item', formatter: '{b}<br/>¥{c}（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8b90a0' } },
    series: [
      {
        type: 'pie',
        radius: ['48%', '70%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
        label: { show: false },
        emphasis: {
          label: { show: true, fontSize: 13, fontWeight: 600, formatter: '{b}\n{d}%' }
        },
        data
      }
    ],
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '38%',
        style: { text: '分类销售', fill: '#b4b9c8', fontSize: 12 }
      }
    ]
  }, true);
}

async function load() {
  loading.value = true;
  try {
    const data = await getDashboard(days.value);
    summary.value = data.summary || {};
    trend.value = data.trend || { dates: [], sales: [], orders: [] };
    categories.value = data.categories || [];
    hotProducts.value = data.hotProducts || [];
    latestOrders.value = data.latestOrders || [];
    await nextTick();
    renderTrend();
    renderPie();
  } finally {
    loading.value = false;
  }
}

function resize() {
  trendChart?.resize();
  pieChart?.resize();
}

onMounted(() => {
  load();
  window.addEventListener('resize', resize);
  if (typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(resize);
    if (trendRef.value) resizeObserver.observe(trendRef.value);
    if (pieRef.value) resizeObserver.observe(pieRef.value);
  }
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize);
  resizeObserver?.disconnect();
  trendChart?.dispose();
  pieChart?.dispose();
});
</script>

<style scoped>
.dashboard {
  min-height: 300px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.kpi {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 22px;
}

.kpi-icon {
  width: 52px;
  height: 52px;
  border-radius: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.kpi-label {
  font-size: 13px;
  color: #8b90a0;
}

.kpi-value {
  margin-top: 7px;
  font-size: 25px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.kpi-foot {
  margin-top: 6px;
  font-size: 12px;
  color: #b4b9c8;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.7fr 1fr;
  gap: 18px;
  margin-top: 18px;
}

.chart-card,
.pie-card,
.hot,
.latest {
  padding: 20px 22px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}

.card-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}

.card-head p {
  margin: 4px 0 0;
  font-size: 12px;
  color: #a4a9b8;
}

.trend-chart {
  height: 300px;
}

.pie-chart {
  height: 300px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1fr 1.5fr;
  gap: 18px;
  margin-top: 18px;
}

.hot-list {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 14px;
}

.rank {
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: #f2f3f8;
  color: #8b90a0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.rank.r0 {
  background: linear-gradient(135deg, #ffb45c, #ff8a3c);
  color: #fff;
}

.rank.r1 {
  background: linear-gradient(135deg, #b9a6ff, #8f7bff);
  color: #fff;
}

.rank.r2 {
  background: linear-gradient(135deg, #8ad8bd, #4cc9b0);
  color: #fff;
}

.hot-img {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  object-fit: cover;
  background: #f1f2f6;
}

.hot-info {
  flex: 1;
  min-width: 0;
}

.hot-name {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hot-bar {
  margin-top: 8px;
  height: 6px;
  border-radius: 3px;
  background: #f2f3f8;
  overflow: hidden;
}

.hot-bar span {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #a99dff, #6d5cff);
}

.hot-sales {
  font-size: 14px;
  font-weight: 600;
  color: #232838;
  flex-shrink: 0;
}

.hot-sales small {
  font-size: 11px;
  color: #a4a9b8;
  font-weight: 400;
}

@media (max-width: 1280px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}
</style>