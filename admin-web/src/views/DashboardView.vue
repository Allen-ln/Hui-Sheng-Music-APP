<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Download, Refresh } from '@element-plus/icons-vue'
import { api, GENRE_LABELS, type Overview } from '../api'

const router = useRouter()
const loading = ref(true)
const data = ref<Overview | null>(null)

async function load() {
  loading.value = true
  try {
    data.value = await api.overview()
  } finally {
    loading.value = false
  }
}

onMounted(load)

const todayText = computed(() => {
  const d = new Date()
  return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月 ${d.getDate()} 日`
})

/** 环比百分比：基数为 0 时无法计算，返回 null 由模板降级显示 */
function pct(cur: number | undefined, prev: number | undefined) {
  if (cur == null || prev == null || prev <= 0) return null
  return ((cur - prev) / prev) * 100
}

function deltaClass(d: number | null) {
  if (d === null || Math.abs(d) < 0.05) return 'flat'
  return d > 0 ? 'up' : 'down'
}

interface Kpi {
  label: string
  tag: string
  value: string
  delta: number | null
  deltaLabel: string
  tip: string
}

const kpis = computed<Kpi[]>(() => {
  const ov = data.value
  if (!ov) return []
  return [
    {
      label: '今日活跃用户',
      tag: 'DAU',
      value: ov.dau.toLocaleString(),
      delta: pct(ov.dau, ov.prevDau),
      deltaLabel: '较昨日',
      tip: '口径：今日登录 App / 发表乐评 / 新注册 的去重用户数',
    },
    {
      label: '新增乐评',
      tag: '今日',
      value: ov.reviewToday.toLocaleString(),
      delta: pct(ov.reviewToday, ov.reviewYesterday),
      deltaLabel: '较昨日',
      tip: `昨日新增 ${ov.reviewYesterday} 条`,
    },
    {
      label: '专辑总数',
      tag: '全站',
      value: ov.albumTotal.toLocaleString(),
      delta: pct(ov.albumTotal, ov.albumTotal - ov.albumWeekNew),
      deltaLabel: '较上周',
      tip: `近 7 日新增 ${ov.albumWeekNew} 张，上架 ${ov.albumOnSale} 张`,
    },
    {
      label: '平均评分',
      tag: '5 分制',
      value: ov.avgRating.toFixed(2),
      delta: pct(ov.avgRatingWeek, ov.avgRatingPrevWeek),
      deltaLabel: '较上周',
      tip: `本周新增乐评均分 ${ov.avgRatingWeek.toFixed(2)}，上周 ${ov.avgRatingPrevWeek.toFixed(2)}`,
    },
  ]
})

/** 近 7 日趋势：SVG 坐标换算，双线（活跃用户 / 乐评互动量） */
const chart = computed(() => {
  const t = data.value?.trend ?? []
  const LEFT = 30
  const RIGHT = 600
  const TOP = 22
  const BOTTOM = 165
  const maxV = Math.max(1, ...t.map((p) => Math.max(p.dau, p.reviews)))
  const step = t.length > 1 ? (RIGHT - LEFT) / (t.length - 1) : 0
  const x = (i: number) => LEFT + i * step
  const y = (v: number) => BOTTOM - (v / (maxV * 1.15)) * (BOTTOM - TOP)
  const ptsA = t.map((p, i) => `${x(i).toFixed(1)},${y(p.dau).toFixed(1)}`).join(' ')
  const ptsB = t.map((p, i) => `${x(i).toFixed(1)},${y(p.reviews).toFixed(1)}`).join(' ')
  const area = t.length ? `M${x(0).toFixed(1)},${BOTTOM} L${ptsA.replaceAll(' ', ' L')} L${x(t.length - 1).toFixed(1)},${BOTTOM} Z` : ''
  const dots = t.map((p, i) => ({ cx: x(i), cy: y(p.dau), tip: `${p.date} 活跃 ${p.dau}` }))
  const labels = t.map((p, i) => ({ x: x(i), y: 184, text: p.label }))
  return { ptsA, ptsB, area, dots, labels, hasData: t.length > 0 }
})

const PALETTE = ['#ec4141', '#f5a623', '#3b7bf5', '#22a06b', '#c9c9d2']

/** 曲风占比：前 4 类单列，其余合并为「其他」 */
const genres = computed(() => {
  const list = data.value?.genres ?? []
  if (!list.length) return { items: [], total: 0, gradient: '#f1f1f4' }
  const head = list.slice(0, 4).map((g) => ({ name: GENRE_LABELS[g.genre] || g.genre, count: g.count }))
  const restCount = list.slice(4).reduce((s, g) => s + g.count, 0)
  if (restCount > 0) head.push({ name: '其他', count: restCount })
  const total = head.reduce((s, g) => s + g.count, 0) || 1
  let acc = 0
  const items = head.map((g, i) => {
    const start = acc
    const p = (g.count / total) * 100
    acc += p
    return { ...g, percent: Math.round(p), color: PALETTE[i] ?? PALETTE[4], start, end: acc }
  })
  const gradient = `conic-gradient(${items
    .map((it) => `${it.color} ${it.start.toFixed(2)}% ${it.end.toFixed(2)}%`)
    .join(', ')})`
  return { items, total, gradient }
})

const todos = computed(() => {
  const ov = data.value
  if (!ov) return []
  return [
    {
      title: '待审核乐评',
      desc: '审核后才会进入 C 端公开展示',
      num: ov.pendingReviews,
      bg: '#fdecec',
      color: '#ec4141',
      to: '/reviews',
      icon: 'chat',
    },
    {
      title: '已下架专辑',
      desc: '下架后 C 端不可见，数据保留',
      num: ov.albumOff,
      bg: '#fff4e5',
      color: '#f5a623',
      to: '/albums',
      icon: 'disc',
    },
    {
      title: '今日新增乐评',
      desc: `昨日 ${ov.reviewYesterday} 条`,
      num: ov.reviewToday,
      bg: '#e8f5ff',
      color: '#3b7bf5',
      to: '/reviews',
      icon: 'message',
    },
    {
      title: '本周新增专辑',
      desc: '近 7 日新录入曲库',
      num: ov.albumWeekNew,
      bg: '#eafaf1',
      color: '#22a06b',
      to: '/albums',
      icon: 'check',
    },
  ]
})

function fmtPlay(n: number | null | undefined) {
  const v = Number(n ?? 0)
  if (v >= 10000) return (v / 10000).toFixed(1) + '万'
  return v.toLocaleString()
}

function exportReport() {
  const ov = data.value
  if (!ov) return
  const rows: (string | number)[][] = [
    ['回声音乐 · 数据概览', todayText.value],
    [],
    ['指标', '数值'],
    ['今日活跃用户 (DAU)', ov.dau],
    ['昨日活跃用户', ov.prevDau],
    ['今日新增乐评', ov.reviewToday],
    ['昨日新增乐评', ov.reviewYesterday],
    ['专辑总数', ov.albumTotal],
    ['已上架专辑', ov.albumOnSale],
    ['已下架专辑', ov.albumOff],
    ['近 7 日新增专辑', ov.albumWeekNew],
    ['注册用户', ov.userTotal],
    ['乐评总数', ov.reviewTotal],
    ['待审核乐评', ov.pendingReviews],
    ['专辑平均评分', ov.avgRating],
    [],
    ['日期', '活跃用户', '乐评数'],
    ...ov.trend.map((t) => [t.date, t.dau, t.reviews]),
    [],
    ['曲风', '专辑数', '占比'],
    ...genres.value.items.map((g) => [
      g.name,
      g.count,
      ((g.count / genres.value.total) * 100).toFixed(1) + '%',
    ]),
  ]
  const csv = rows.map((r) => r.join(',')).join('\r\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `回声音乐-数据概览-${new Date().toISOString().slice(0, 10)}.csv`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('报表已导出')
}
</script>

<template>
  <div v-loading="loading">
    <div class="page-head">
      <div>
        <h1>数据概览</h1>
        <p>{{ todayText }} · 数据实时统计，每次刷新重新计算</p>
      </div>
      <div class="head-ops">
        <el-button :icon="Refresh" :loading="loading" circle title="刷新" @click="load" />
        <el-button :icon="Download" @click="exportReport">导出报表</el-button>
        <el-button type="primary" @click="router.push('/reviews')">查看待办</el-button>
      </div>
    </div>

    <div class="kpi-grid">
      <div v-for="k in kpis" :key="k.label" class="kpi" :title="k.tip">
        <div class="label">
          {{ k.label }}
          <span class="tag">{{ k.tag }}</span>
        </div>
        <div class="val">{{ k.value }}</div>
        <div class="delta" :class="deltaClass(k.delta)">
          <template v-if="k.delta !== null && Math.abs(k.delta) >= 0.05">
            <span class="arrow">{{ k.delta > 0 ? '▲' : '▼' }}</span>
            {{ Math.abs(k.delta).toFixed(1) }}%
            <span class="muted">{{ k.deltaLabel }}</span>
          </template>
          <template v-else-if="k.delta !== null">
            <span class="muted">持平 · {{ k.deltaLabel }}</span>
          </template>
          <template v-else>
            <span class="muted">暂无对比数据</span>
          </template>
        </div>
      </div>
    </div>

    <div class="row two">
      <div class="panel">
        <div class="panel-head">
          <h2>近 7 日趋势</h2>
          <div class="legend">
            <span><i style="background: #ec4141" />活跃用户</span>
            <span><i style="background: #3b7bf5" />乐评互动量</span>
          </div>
        </div>
        <svg viewBox="0 0 620 190" width="100%" height="190" role="img" aria-label="近七日活跃与互动趋势">
          <defs>
            <linearGradient id="fillRed" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#ec4141" stop-opacity=".18" />
              <stop offset="100%" stop-color="#ec4141" stop-opacity="0" />
            </linearGradient>
          </defs>
          <line x1="30" y1="30" x2="600" y2="30" stroke="#f0f0f2" stroke-width="1" />
          <line x1="30" y1="75" x2="600" y2="75" stroke="#f0f0f2" stroke-width="1" />
          <line x1="30" y1="120" x2="600" y2="120" stroke="#f0f0f2" stroke-width="1" />
          <line x1="30" y1="165" x2="600" y2="165" stroke="#e8e8ec" stroke-width="1" />
          <path :d="chart.area" fill="url(#fillRed)" />
          <polyline
            :points="chart.ptsA"
            fill="none"
            stroke="#ec4141"
            stroke-width="2.4"
            stroke-linejoin="round"
            stroke-linecap="round"
          />
          <!-- 虚线后画，数据与红线重合时也能看出第二条线 -->
          <polyline
            :points="chart.ptsB"
            fill="none"
            stroke="#3b7bf5"
            stroke-width="2"
            stroke-dasharray="5 4"
            stroke-linejoin="round"
            stroke-linecap="round"
          />
          <g>
            <circle
              v-for="(d, i) in chart.dots"
              :key="i"
              :cx="d.cx"
              :cy="d.cy"
              r="3.2"
              fill="#fff"
              stroke="#ec4141"
              stroke-width="2"
            >
              <title>{{ d.tip }}</title>
            </circle>
          </g>
          <g>
            <text
              v-for="(l, i) in chart.labels"
              :key="i"
              :x="l.x"
              :y="l.y"
              text-anchor="middle"
              font-size="10"
              fill="#9a9aa2"
            >
              {{ l.text }}
            </text>
          </g>
        </svg>
        <p v-if="!chart.hasData" class="empty muted">暂无趋势数据</p>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2>内容占比</h2>
          <span class="sub">按曲风</span>
        </div>
        <div v-if="genres.items.length" class="donut-wrap">
          <div class="donut" :style="{ background: genres.gradient }">
            <div class="donut-center">
              <b>{{ genres.total.toLocaleString() }}</b>
              <span>专辑总数</span>
            </div>
          </div>
          <div class="donut-legend">
            <div v-for="g in genres.items" :key="g.name">
              <i :style="{ background: g.color }" />{{ g.name }}<b>{{ g.percent }}%</b>
            </div>
          </div>
        </div>
        <p v-else class="empty muted">暂无专辑数据</p>
      </div>
    </div>

    <div class="row two">
      <div class="panel">
        <div class="panel-head">
          <h2>热门专辑</h2>
          <span class="sub">全站累计播放</span>
        </div>
        <table v-if="data?.hotAlbums.length" class="mini-table">
          <thead>
            <tr>
              <th>专辑</th>
              <th>曲风</th>
              <th class="num">播放量</th>
              <th class="num">评分</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="a in data.hotAlbums" :key="a.id">
              <td>
                <div class="cell-cover">
                  <div class="thumb" :style="a.coverUrl ? undefined : { background: a.coverGrad || '#ddd' }">
                    <img v-if="a.coverUrl" :src="a.coverUrl" :alt="a.title" loading="lazy" />
                    <template v-else>{{ a.title.slice(0, 1) }}</template>
                  </div>
                  <div class="t">
                    <b>{{ a.title }}</b>
                    <span>{{ a.artist }}</span>
                  </div>
                </div>
              </td>
              <td>{{ GENRE_LABELS[a.genre] || a.genre }}</td>
              <td class="num">{{ fmtPlay(a.playCount) }}</td>
              <td class="num score">{{ Number(a.avgRating).toFixed(1) }}</td>
            </tr>
          </tbody>
        </table>
        <p v-else class="empty muted">暂无专辑数据</p>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2>待办事项</h2>
          <span class="sub">今日</span>
        </div>
        <div v-for="t in todos" :key="t.title" class="todo" @click="router.push(t.to)">
          <div class="ic" :style="{ background: t.bg }">
            <svg
              width="17"
              height="17"
              viewBox="0 0 24 24"
              fill="none"
              :stroke="t.color"
              stroke-width="1.8"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <template v-if="t.icon === 'chat'">
                <path d="M21 11.5a8.4 8.4 0 01-9 8.4 9 9 0 01-3.5-.7L3 21l1.4-4.2A8.4 8.4 0 013 11.5 8.4 8.4 0 0112 3a8.4 8.4 0 019 8.5z" />
              </template>
              <template v-else-if="t.icon === 'disc'">
                <circle cx="12" cy="12" r="9" />
                <circle cx="12" cy="12" r="2.5" />
              </template>
              <template v-else-if="t.icon === 'message'">
                <path d="M4 4h16v12H5.2L4 18z" />
              </template>
              <template v-else>
                <path d="M20 6L9 17l-5-5" />
              </template>
            </svg>
          </div>
          <div class="tx">
            <b>{{ t.title }}</b>
            <span>{{ t.desc }}</span>
          </div>
          <div class="num">{{ t.num }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head-ops {
  display: flex;
  align-items: center;
  gap: 8px;
}

.kpi-grid {
  display: grid;
  /* auto-fit + minmax：宽屏四列，窄屏自动降为两列/一列，避免被压成单字竖排 */
  grid-template-columns: repeat(auto-fit, minmax(178px, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.kpi {
  background: var(--card);
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  padding: 17px 18px;
}

.kpi .label {
  font-size: 12px;
  color: var(--text3);
  margin-bottom: 9px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.kpi .label .tag {
  font-size: 10px;
  color: var(--text3);
  background: #f5f5f7;
  border-radius: 6px;
  padding: 2px 6px;
  white-space: nowrap;
}

.kpi .val {
  font-size: 27px;
  font-weight: 700;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}

.kpi .delta {
  font-size: 11px;
  margin-top: 7px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.kpi .delta.up {
  color: var(--green);
}

.kpi .delta.down {
  color: var(--red);
}

.kpi .delta.flat {
  color: var(--text3);
}

.kpi .delta .arrow {
  font-size: 9px;
}

.row {
  display: grid;
  gap: 14px;
  margin-bottom: 16px;
}

.row.two {
  grid-template-columns: 1.6fr 1fr;
}

/* 窄屏（<1180px）趋势图与环形图改为上下堆叠 */
@media (max-width: 1180px) {
  .row.two {
    grid-template-columns: 1fr;
  }
}

.legend {
  display: flex;
  gap: 14px;
  font-size: 11px;
  color: var(--text2);
}

.legend i {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 3px;
  margin-right: 5px;
  vertical-align: middle;
}

.donut-wrap {
  display: flex;
  align-items: center;
  gap: 22px;
}

.donut {
  width: 132px;
  height: 132px;
  border-radius: 50%;
  position: relative;
  flex-shrink: 0;
}

.donut::after {
  content: '';
  position: absolute;
  inset: 22px;
  background: #fff;
  border-radius: 50%;
}

.donut-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  z-index: 2;
}

.donut-center b {
  font-size: 19px;
  font-weight: 700;
}

.donut-center span {
  font-size: 10px;
  color: var(--text3);
}

.donut-legend {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 9px;
  min-width: 0;
}

.donut-legend div {
  display: flex;
  align-items: center;
  font-size: 11px;
  color: var(--text2);
}

.donut-legend i {
  width: 8px;
  height: 8px;
  border-radius: 3px;
  margin-right: 8px;
  flex-shrink: 0;
}

.donut-legend b {
  margin-left: auto;
  color: var(--text);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.mini-table {
  width: 100%;
  border-collapse: collapse;
}

.mini-table th {
  text-align: left;
  font-size: 11px;
  color: var(--text3);
  font-weight: 500;
  padding: 0 0 9px;
  border-bottom: 1px solid var(--line);
}

/* 第一列限宽，避免专辑名把曲风/播放量挤到很远 */
.mini-table th:first-child,
.mini-table td:first-child {
  width: 44%;
}

.mini-table td {
  padding: 10px 0;
  font-size: 12px;
  border-bottom: 1px solid #f4f4f6;
  vertical-align: middle;
}

.mini-table tbody tr:last-child td {
  border-bottom: none;
}

.mini-table .num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.mini-table .score {
  color: var(--orange);
  font-weight: 600;
}

.cell-cover {
  display: flex;
  align-items: center;
  gap: 10px;
}

.thumb {
  width: 36px;
  height: 36px;
  border-radius: 7px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
  overflow: hidden;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cell-cover .t {
  min-width: 0;
}

.cell-cover .t b {
  display: block;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 1px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cell-cover .t span {
  font-size: 10px;
  color: var(--text3);
}

.todo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 0;
  border-bottom: 1px solid #f4f4f6;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.15s ease;
}

.todo:hover {
  background: #fafafb;
}

.todo:last-child {
  border-bottom: none;
}

.todo .ic {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.todo .tx {
  flex: 1;
  min-width: 0;
}

.todo .tx b {
  display: block;
  font-size: 12px;
  margin-bottom: 1px;
}

.todo .tx span {
  font-size: 10px;
  color: var(--text3);
}

.todo .num {
  font-size: 15px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.empty {
  font-size: 12px;
  padding: 20px 0;
  text-align: center;
}
</style>
