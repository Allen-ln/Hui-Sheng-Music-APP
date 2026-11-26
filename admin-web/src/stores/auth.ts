import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api, type Profile } from '../api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem('echo_token') || '')
  const profile = ref<Profile | null>(JSON.parse(localStorage.getItem('echo_profile') || 'null'))

  const isLoggedIn = computed(() => Boolean(token.value))
  const displayName = computed(() => profile.value?.name || profile.value?.username || '未登录')

  /** 后端存的是 SUPER_ADMIN 这类枚举，界面上直接显示英文会很怪 */
  const roleText = computed(() => {
    switch (profile.value?.role) {
      case 'SUPER_ADMIN':
        return '超级管理员'
      case 'OPERATOR':
        return '运营'
      case 'AUDITOR':
        return '审核员'
      default:
        return profile.value?.role || ''
    }
  })

  async function login(username: string, password: string) {
    const result = await api.login(username, password)
    token.value = result.token
    profile.value = result.user
    localStorage.setItem('echo_token', result.token)
    localStorage.setItem('echo_profile', JSON.stringify(result.user))
  }

  function logout() {
    token.value = ''
    profile.value = null
    localStorage.removeItem('echo_token')
    localStorage.removeItem('echo_profile')
  }

  return { token, profile, isLoggedIn, displayName, roleText, login, logout }
})
