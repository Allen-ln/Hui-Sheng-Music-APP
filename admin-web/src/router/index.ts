import { createRouter, createWebHashHistory } from 'vue-router'
import AdminLayout from '../layout/AdminLayout.vue'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/',
      component: AdminLayout,
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('../views/DashboardView.vue'),
          meta: { title: '数据概览' },
        },
        {
          path: 'albums',
          name: 'albums',
          component: () => import('../views/AlbumView.vue'),
          meta: { title: '专辑管理' },
        },
        {
          path: 'reviews',
          name: 'reviews',
          component: () => import('../views/ReviewView.vue'),
          meta: { title: '乐评审核' },
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('../views/UserView.vue'),
          meta: { title: '用户管理' },
        },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

router.beforeEach((to) => {
  const hasToken = Boolean(localStorage.getItem('echo_token'))
  if (!to.meta.public && !hasToken) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  // 已登录时 /login 默认回首页；带 preview=1 可直接预览登录页
  if (to.path === '/login' && hasToken && to.query.preview !== '1') {
    return { path: '/dashboard' }
  }
  return true
})

export default router
