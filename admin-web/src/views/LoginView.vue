<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const loading = ref(false)
const showPwd = ref(false)
const focusField = ref('')
const err = ref('')
const form = reactive({ username: '', password: '' })

async function submit() {
  err.value = ''
  if (!form.username.trim()) {
    err.value = '请输入账号'
    return
  }
  if (!form.password) {
    err.value = '请输入密码'
    return
  }
  loading.value = true
  try {
    await auth.login(form.username.trim(), form.password)
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.push(redirect)
  } catch (e: any) {
    err.value = e?.message || '账号或密码错误'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="stage">
    <!-- 背景光斑 -->
    <div class="orb orb-a"></div>
    <div class="orb orb-b"></div>
    <div class="orb orb-c"></div>
    <div class="grid"></div>
    <div class="vignette"></div>

    <div class="panel">
      <!-- 左：品牌 -->
      <aside class="brand">
        <div class="mark">
          <svg viewBox="0 0 108 108" aria-hidden="true">
            <rect width="108" height="108" rx="26" fill="#E8302F" />
            <path
              d="M80,54 A26,26 0 1,1 54,28"
              fill="none"
              stroke="#fff"
              stroke-width="5"
              stroke-linecap="round"
              opacity="0.55"
            />
            <path
              d="M70,54 A16,16 0 1,1 54,38"
              fill="none"
              stroke="#fff"
              stroke-width="5.5"
              stroke-linecap="round"
              opacity="0.9"
            />
            <circle cx="54" cy="54" r="7" fill="#fff" />
          </svg>
        </div>

        <h1>回声音乐</h1>
        <p class="tagline">独立音乐社区 · 内容管理后台</p>

        <ul class="points">
          <li><i>01</i> 专辑与曲目管理</li>
          <li><i>02</i> 乐评审核工作流</li>
          <li><i>03</i> 实时数据概览</li>
        </ul>

        <div class="ripple">
          <span></span><span></span><span></span>
        </div>
      </aside>

      <!-- 右：表单 -->
      <section class="form">
        <h2>登录控制台</h2>
        <p class="sub">使用管理员账号继续</p>

        <form @submit.prevent="submit">
          <label class="lbl">账号</label>
          <div class="field" :class="{ on: focusField === 'username' }">
            <svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <circle cx="12" cy="8" r="3.6" />
              <path d="M4.5 20c1.4-3.6 4.1-5.4 7.5-5.4s6.1 1.8 7.5 5.4" stroke-linecap="round" />
            </svg>
            <input
              v-model="form.username"
              placeholder="请输入账号"
              autocomplete="username"
              @focus="focusField = 'username'"
              @blur="focusField = ''"
            />
          </div>

          <label class="lbl">密码</label>
          <div class="field" :class="{ on: focusField === 'password' }">
            <svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <rect x="4.5" y="10.5" width="15" height="9.5" rx="2.6" />
              <path d="M8 10.5V7.8a4 4 0 0 1 8 0v2.7" stroke-linecap="round" />
            </svg>
            <input
              v-model="form.password"
              :type="showPwd ? 'text' : 'password'"
              placeholder="请输入密码"
              autocomplete="current-password"
              @focus="focusField = 'password'"
              @blur="focusField = ''"
            />
            <button type="button" class="eye" @click="showPwd = !showPwd" tabindex="-1">
              <svg v-if="!showPwd" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M2.5 12S6 6.5 12 6.5 21.5 12 21.5 12 18 17.5 12 17.5 2.5 12 2.5 12Z" />
                <circle cx="12" cy="12" r="2.8" />
              </svg>
              <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M3 3l18 18" stroke-linecap="round" />
                <path d="M10.6 6.8A9.7 9.7 0 0 1 12 6.7c6 0 9.5 5.3 9.5 5.3a17 17 0 0 1-3.4 3.7M6.3 8.4A16.8 16.8 0 0 0 2.5 12S6 17.3 12 17.3c1.3 0 2.4-.2 3.4-.6" />
              </svg>
            </button>
          </div>

          <p v-if="err" class="err">{{ err }}</p>

          <button class="submit" type="submit" :disabled="loading">
            <span v-if="!loading">进入后台</span>
            <span v-else class="spinner"></span>
          </button>
        </form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.stage {
  position: relative;
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 28px;
  background: #08080c;
  overflow: hidden;
}

/* ---------- 背景 ---------- */
.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.62;
  will-change: transform;
}
.orb-a {
  width: 620px;
  height: 620px;
  left: -180px;
  top: -220px;
  background: radial-gradient(circle, #ff5b4a 0%, rgba(255, 91, 74, 0) 68%);
  animation: drift1 19s ease-in-out infinite alternate;
}
.orb-b {
  width: 520px;
  height: 520px;
  right: -140px;
  bottom: -180px;
  background: radial-gradient(circle, #7c4dff 0%, rgba(124, 77, 255, 0) 70%);
  animation: drift2 23s ease-in-out infinite alternate;
}
.orb-c {
  width: 380px;
  height: 380px;
  right: 22%;
  top: -120px;
  background: radial-gradient(circle, #1fb6ff 0%, rgba(31, 182, 255, 0) 70%);
  opacity: 0.4;
  animation: drift3 27s ease-in-out infinite alternate;
}
@keyframes drift1 {
  to {
    transform: translate3d(90px, 70px, 0) scale(1.12);
  }
}
@keyframes drift2 {
  to {
    transform: translate3d(-80px, -60px, 0) scale(1.16);
  }
}
@keyframes drift3 {
  to {
    transform: translate3d(-60px, 90px, 0) scale(0.9);
  }
}

.grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: radial-gradient(circle at 50% 45%, #000 0%, transparent 72%);
}

.vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 50% 45%, transparent 40%, rgba(0, 0, 0, 0.62) 100%);
}

/* ---------- 卡片 ---------- */
.panel {
  position: relative;
  z-index: 2;
  width: min(920px, 100%);
  display: grid;
  grid-template-columns: 1fr 1fr;
  border-radius: 24px;
  overflow: hidden;
  background: rgba(18, 18, 24, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.09);
  box-shadow:
    0 40px 100px rgba(0, 0, 0, 0.55),
    inset 0 1px 0 rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(26px);
  animation: rise 0.7s cubic-bezier(0.2, 0.8, 0.2, 1) both;
}
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(22px) scale(0.985);
  }
}

/* ---------- 左侧品牌 ---------- */
.brand {
  position: relative;
  padding: 46px 42px;
  background:
    radial-gradient(circle at 18% 6%, rgba(232, 48, 47, 0.46), transparent 62%),
    radial-gradient(circle at 96% 96%, rgba(124, 77, 255, 0.22), transparent 58%),
    linear-gradient(160deg, rgba(255, 255, 255, 0.06), rgba(255, 255, 255, 0.01));
  border-right: 1px solid rgba(255, 255, 255, 0.07);
  overflow: hidden;
}

.mark {
  width: 56px;
  height: 56px;
  margin-bottom: 26px;
  filter: drop-shadow(0 8px 22px rgba(232, 48, 47, 0.5));
}
.mark svg {
  width: 100%;
  height: 100%;
  display: block;
}

.brand h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: 0.5px;
  color: #fff;
  margin: 0 0 10px;
}
.tagline {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.5);
  margin: 0 0 34px;
}

.points {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.points li {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
}
.points i {
  font-style: normal;
  font-size: 10px;
  font-weight: 700;
  color: #ff8d80;
  border: 1px solid rgba(255, 141, 128, 0.35);
  border-radius: 6px;
  padding: 3px 6px;
  line-height: 1;
}

/* 品牌区右下角呼吸光环 */
.ripple {
  position: absolute;
  right: -70px;
  bottom: -70px;
  width: 220px;
  height: 220px;
}
.ripple span {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.16);
  animation: ripple 4.4s ease-out infinite;
}
.ripple span:nth-child(2) {
  animation-delay: 1.4s;
}
.ripple span:nth-child(3) {
  animation-delay: 2.8s;
}
@keyframes ripple {
  0% {
    transform: scale(0.35);
    opacity: 0;
  }
  30% {
    opacity: 0.8;
  }
  100% {
    transform: scale(1);
    opacity: 0;
  }
}

/* ---------- 右侧表单 ---------- */
.form {
  padding: 46px 42px 38px;
  animation: rise 0.8s 0.12s cubic-bezier(0.2, 0.8, 0.2, 1) both;
}
.form h2 {
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  margin: 0 0 7px;
}
.sub {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.42);
  margin: 0 0 28px;
}

.lbl {
  display: block;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.45);
  margin-bottom: 8px;
}

.field {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 48px;
  padding: 0 14px;
  margin-bottom: 18px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.1);
  transition: border-color 0.22s, box-shadow 0.22s, background 0.22s;
}
.field.on {
  border-color: rgba(255, 92, 80, 0.85);
  background: rgba(255, 92, 80, 0.07);
  box-shadow: 0 0 0 3px rgba(236, 65, 65, 0.14);
}
.ico {
  width: 17px;
  height: 17px;
  flex: none;
  color: rgba(255, 255, 255, 0.38);
  transition: color 0.22s;
}
.field.on .ico {
  color: #ff7a6e;
}
.field input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  background: transparent;
  color: #fff;
  font-size: 14px;
  outline: none;
}
.field input::placeholder {
  color: rgba(255, 255, 255, 0.28);
}
/* 干掉浏览器自动填充的白底 */
.field input:-webkit-autofill {
  -webkit-text-fill-color: #fff;
  transition: background-color 9999s ease-out;
}

.eye {
  flex: none;
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border: 0;
  background: transparent;
  color: rgba(255, 255, 255, 0.36);
  cursor: pointer;
  transition: color 0.2s;
}
.eye:hover {
  color: #fff;
}
.eye svg {
  width: 17px;
  height: 17px;
}

.err {
  margin: -6px 0 14px;
  font-size: 12px;
  color: #ff7a6e;
}

.submit {
  position: relative;
  width: 100%;
  height: 48px;
  border: 0;
  border-radius: 13px;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.4px;
  cursor: pointer;
  overflow: hidden;
  background: linear-gradient(135deg, #ff5f52, #df2320);
  box-shadow: 0 12px 28px rgba(223, 35, 32, 0.34);
  transition: transform 0.18s, box-shadow 0.18s, filter 0.18s;
}
.submit:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 16px 34px rgba(223, 35, 32, 0.44);
}
.submit:active:not(:disabled) {
  transform: translateY(0);
}
.submit:disabled {
  cursor: default;
  filter: saturate(0.7);
}
/* 光扫 */
.submit::after {
  content: '';
  position: absolute;
  top: 0;
  left: -60%;
  width: 45%;
  height: 100%;
  background: linear-gradient(100deg, transparent, rgba(255, 255, 255, 0.42), transparent);
  transform: skewX(-18deg);
  animation: sweep 3.4s ease-in-out infinite;
}
@keyframes sweep {
  0%,
  55% {
    left: -60%;
  }
  100% {
    left: 130%;
  }
}

.spinner {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 820px) {  .panel {
    grid-template-columns: 1fr;
  }
  .brand {
    padding: 32px 28px 26px;
    border-right: 0;
    border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  }
  .mark {
    width: 46px;
    height: 46px;
    margin-bottom: 16px;
  }
  .brand h1 {
    font-size: 22px;
  }
  .points,
  .ripple {
    display: none;
  }
  .form {
    padding: 28px 26px 30px;
  }
}
</style>
