<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { ChatDotRound, Fold, Headset, Odometer, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const collapsed = ref(localStorage.getItem('echo_admin_sidebar') === '1')
const tip = ref<{ title: string; top: number } | null>(null)

function toggleSidebar() {
  collapsed.value = !collapsed.value
  tip.value = null
  localStorage.setItem('echo_admin_sidebar', collapsed.value ? '1' : '0')
}

// 折叠态才需要提示，且要贴着鼠标所在的那个菜单项（原来固定贴屏幕中线，看着很飘）
function showTip(e: MouseEvent, title: string) {
  if (!collapsed.value) return
  const rect = (e.currentTarget as HTMLElement).getBoundingClientRect()
  tip.value = { title, top: rect.top + rect.height / 2 }
}

function hideTip() {
  tip.value = null
}

const menus = [
  { path: '/dashboard', title: '数据概览', icon: Odometer, group: '概览' },
  { path: '/albums', title: '专辑管理', icon: Headset, group: '内容运营' },
  { path: '/reviews', title: '乐评审核', icon: ChatDotRound, group: '内容运营' },
  { path: '/users', title: '用户管理', icon: User, group: '内容运营' },
]

const groups = computed(() => {
  const map = new Map<string, typeof menus>()
  menus.forEach((m) => {
    const list = map.get(m.group) ?? []
    list.push(m)
    map.set(m.group, list)
  })
  return [...map.entries()].map(([name, items]) => ({ name, items }))
})

const currentTitle = computed(() => (route.meta.title as string) || '数据概览')
const initial = computed(() => auth.displayName.slice(0, 1))

async function handleLogout() {
  await ElMessageBox.confirm('确定退出登录？', '提示', { type: 'warning' })
  auth.logout()
  router.push('/login')
}

onMounted(() => {
  if (!auth.profile) {
    router.push('/login')
  }
  // 窄窗口（如内置预览面板、分屏）自动收成图标轨道，
  // 否则 224px 侧栏会把内容区挤到只剩几十像素，KPI 卡片会被压成竖排文字
  if (window.innerWidth < 1080) {
    collapsed.value = true
  }
})
</script>

<template>
  <div class="shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="logo">
        <div class="logo-mark">回</div>
        <div class="logo-txt">
          <b>回声音乐</b>
          <span>CONTENT ADMIN</span>
        </div>
      </div>

      <nav class="nav">
        <template v-for="group in groups" :key="group.name">
          <div class="nav-group"><span>{{ group.name }}</span></div>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: route.path === item.path }"
            :data-label="item.title"
            @mouseenter="showTip($event, item.title)"
            @mouseleave="hideTip"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span class="lbl">{{ item.title }}</span>
          </router-link>
        </template>
      </nav>

      <div class="sidebar-foot">
        <div class="side-avatar">{{ initial }}</div>
        <div class="who">
          <b>{{ auth.displayName }}</b>
          <span>{{ auth.profile?.username }}@echo.fm</span>
        </div>
      </div>
    </aside>

    <transition name="tip">
      <div v-if="collapsed && tip" class="nav-tip" :style="{ top: `${tip.top}px` }">{{ tip.title }}</div>
    </transition>

    <div class="main">
      <header class="topbar">
        <div class="top-left">
          <button class="sb-toggle" :class="{ collapsed }" :title="collapsed ? '展开侧边栏' : '收起侧边栏'" @click="toggleSidebar">
            <el-icon><Fold /></el-icon>
          </button>
          <div class="crumb"><span>回声音乐</span> / <b>{{ currentTitle }}</b></div>
        </div>
        <div class="top-right">
          <el-tag v-if="auth.profile?.role" effect="plain" round size="small">{{ auth.roleText }}</el-tag>
          <el-button text size="small" @click="handleLogout">退出</el-button>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  /* 侧栏伸缩统一节奏：宽度、内边距、文字收放同一条缓动，避免文字先跳、宽度后到 */
  --sb-ease: cubic-bezier(0.4, 0, 0.2, 1);
  --sb-dur: 0.28s;
}

.sidebar {
  width: 224px;
  background: #fff;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  flex-shrink: 0;
  overflow: hidden;
  transition: width var(--sb-dur) var(--sb-ease);
}

.sidebar.collapsed {
  width: 68px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 22px 20px 26px;
  transition: padding var(--sb-dur) var(--sb-ease), gap var(--sb-dur) var(--sb-ease);
}

.logo-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #ff6b6b, #ec4141);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  flex-shrink: 0;
}

.logo-txt {
  min-width: 0;
  max-width: 150px;
  overflow: hidden;
  white-space: nowrap;
  transition: max-width var(--sb-dur) var(--sb-ease), opacity 0.16s var(--sb-ease),
    transform var(--sb-dur) var(--sb-ease);
}

.logo-txt b {
  display: block;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.logo-txt span {
  font-size: 10px;
  color: var(--text3);
  letter-spacing: 0.04em;
}

/* 收成图标轨时，靠 padding 把 34px 的 logo-mark 推到正中(68-34)/2=17，
   而不是换 justify-content —— 那样标记会“弹”到左边，看着很跳 */
.sidebar.collapsed .logo {
  gap: 0;
  padding-left: 17px;
  padding-right: 17px;
  justify-content: flex-start;
}

.sidebar.collapsed .logo-txt {
  max-width: 0;
  opacity: 0;
  transform: translateX(-6px);
}

.nav {
  flex: 1;
  padding: 0 12px;
  transition: padding var(--sb-dur) var(--sb-ease);
}

.nav-group {
  height: 15px;
  line-height: 15px;
  font-size: 10px;
  color: #b0b0b8;
  letter-spacing: 0.1em;
  padding: 0 10px;
  margin: 10px 0 8px;
  white-space: nowrap;
  overflow: hidden;
  transition: height var(--sb-dur) var(--sb-ease), margin var(--sb-dur) var(--sb-ease),
    padding var(--sb-dur) var(--sb-ease), background var(--sb-dur) var(--sb-ease);
}

.nav-group span {
  display: block;
  transition: opacity 0.14s var(--sb-ease);
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 12px;
  border-radius: 9px;
  font-size: 13px;
  color: var(--text2);
  cursor: pointer;
  margin-bottom: 3px;
  transition: background 0.15s var(--sb-ease), color 0.15s var(--sb-ease),
    padding var(--sb-dur) var(--sb-ease), gap var(--sb-dur) var(--sb-ease);
}

.nav-item:hover {
  background: #f7f7f9;
  color: var(--text);
}

.nav-item.active {
  background: var(--red-soft);
  color: var(--red);
  font-weight: 600;
}

.nav-item .el-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.nav-item .lbl {
  max-width: 130px;
  overflow: hidden;
  white-space: nowrap;
  transition: max-width var(--sb-dur) var(--sb-ease), opacity 0.16s var(--sb-ease);
}

.sidebar.collapsed .nav {
  padding: 0 10px;
}

.sidebar.collapsed .nav-group {
  height: 1px;
  padding: 0;
  margin: 14px 10px 12px;
  background: var(--line);
  font-size: 0;
}

.sidebar.collapsed .nav-group span {
  opacity: 0;
}

/* 图标位置全部交给 padding 驱动，不用 justify-content 切换，
   否则宽度动画进行到一半时图标会突然“跳”到中间 */
.sidebar.collapsed .nav-item {
  padding: 11px 15px;
  gap: 0;
}

.sidebar.collapsed .nav-item .lbl {
  max-width: 0;
  opacity: 0;
}

.sidebar-foot {
  padding: 16px;
  border-top: 1px solid var(--line);
  display: flex;
  align-items: center;
  gap: 10px;
  transition: padding var(--sb-dur) var(--sb-ease), gap var(--sb-dur) var(--sb-ease);
}

.side-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #ec4141, #a78bfa);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.sidebar-foot .who {
  min-width: 0;
  max-width: 140px;
  overflow: hidden;
  white-space: nowrap;
  transition: max-width var(--sb-dur) var(--sb-ease), opacity 0.16s var(--sb-ease);
}

.sidebar-foot .who b {
  display: block;
  font-size: 12px;
}

.sidebar-foot .who span {
  font-size: 10px;
  color: var(--text3);
}

.sidebar.collapsed .sidebar-foot {
  padding-left: 17px;
  padding-right: 17px;
  gap: 0;
}

.sidebar.collapsed .sidebar-foot .who {
  max-width: 0;
  opacity: 0;
}

.nav-tip {
  position: fixed;
  left: 78px;
  transform: translateY(-50%);
  background: rgba(32, 32, 38, 0.94);
  color: #fff;
  font-size: 12px;
  padding: 6px 11px;
  border-radius: 7px;
  white-space: nowrap;
  pointer-events: none;
  z-index: 999;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.16);
}

.tip-enter-active,
.tip-leave-active {
  transition: opacity 0.14s ease, transform 0.14s ease;
}

.tip-enter-from,
.tip-leave-to {
  opacity: 0;
  transform: translateY(-50%) translateX(-5px);
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 62px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 26px;
  position: sticky;
  top: 0;
  z-index: 20;
}

.top-left,
.top-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.sb-toggle {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  border: 1px solid var(--line);
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #555;
  transition: 0.15s;
}

.sb-toggle:hover {
  background: #f7f7f9;
  color: var(--text);
  border-color: #d5d5db;
}

.sb-toggle .el-icon {
  transition: transform 0.26s cubic-bezier(0.4, 0, 0.2, 1);
}

.sb-toggle.collapsed .el-icon {
  transform: rotate(180deg);
}

.crumb {
  font-size: 14px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

.crumb span {
  color: var(--text3);
  font-weight: 400;
  font-size: 12px;
}

.content {
  padding: 24px 26px 40px;
}
</style>
