<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, type ReviewItem } from '../api'

const status = ref<'PENDING' | 'APPROVED' | 'REJECTED'>('PENDING')
const loading = ref(false)
const rows = ref<ReviewItem[]>([])
const total = ref(0)
const page = reactive({ page: 1, size: 10 })

const rejectVisible = ref(false)
const rejectTarget = ref<ReviewItem | null>(null)
const rejectReason = ref('')
const submitting = ref(false)

const tabs = [
  { key: 'PENDING', label: '待审核' },
  { key: 'APPROVED', label: '已通过' },
  { key: 'REJECTED', label: '已驳回' },
] as const

async function load() {
  loading.value = true
  try {
    const result = await api.reviews({ status: status.value, ...page })
    rows.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function switchStatus(key: typeof status.value) {
  status.value = key
  page.page = 1
  load()
}

async function approve(item: ReviewItem) {
  await ElMessageBox.confirm(`通过 ${item.userNickname} 对《${item.albumTitle}》的乐评？`, '确认', { type: 'success' })
  await api.approveReview(item.id)
  ElMessage.success('已通过')
  load()
}

function openReject(item: ReviewItem) {
  rejectTarget.value = item
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (!rejectTarget.value) return
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请填写驳回理由')
    return
  }
  submitting.value = true
  try {
    await api.rejectReview(rejectTarget.value.id, rejectReason.value.trim())
    ElMessage.success('已驳回')
    rejectVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>乐评审核</h1>
        <p>审核通过后乐评才会在 C 端公开展示</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="panel">
      <div class="tabs">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="tab"
          :class="{ on: status === t.key }"
          @click="switchStatus(t.key)"
        >
          {{ t.label }}
        </button>
      </div>

      <div v-loading="loading" class="list">
        <div v-for="item in rows" :key="item.id" class="review">
          <div class="avatar" :style="{ background: item.avatarGrad || '#ddd' }">
            {{ item.userNickname.slice(0, 1) }}
          </div>
          <div class="body">
            <div class="top">
              <b>{{ item.userNickname }}</b>
              <span class="on-album">《{{ item.albumTitle }}》</span>
              <span class="stars">{{ '★'.repeat(item.rating) }}<span class="dim">{{ '★'.repeat(5 - item.rating) }}</span></span>
              <el-tag v-if="item.reportCount > 0" type="danger" size="small" effect="light">
                被举报 {{ item.reportCount }}
              </el-tag>
            </div>
            <p class="text">{{ item.content }}</p>
            <div class="meta">{{ item.createdAt }} · 用户 ID {{ item.userId }}</div>
          </div>
          <div v-if="status === 'PENDING'" class="ops">
            <el-button type="primary" size="small" @click="approve(item)">通过</el-button>
            <el-button size="small" @click="openReject(item)">驳回</el-button>
          </div>
        </div>

        <div v-if="!loading && rows.length === 0" class="empty muted">
          {{ status === 'PENDING' ? '没有待审核的乐评' : '暂无记录' }}
        </div>
      </div>

      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination
          v-model:current-page="page.page"
          v-model:page-size="page.size"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="rejectVisible" title="驳回乐评" width="460px">
      <p class="dialog-album muted">《{{ rejectTarget?.albumTitle }}》 · {{ rejectTarget?.userNickname }}</p>
      <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请填写驳回理由，用户可见" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.tabs {
  display: flex;
  gap: 4px;
  background: #f5f5f7;
  padding: 4px;
  border-radius: 9px;
  width: fit-content;
  margin-bottom: 8px;
}

.tab {
  border: none;
  background: none;
  padding: 7px 15px;
  font-size: 12px;
  border-radius: 7px;
  cursor: pointer;
  color: var(--text2);
  font-family: var(--font);
}

.tab.on {
  background: #fff;
  color: var(--text);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

.list {
  min-height: 120px;
}

.review {
  display: flex;
  gap: 13px;
  padding: 16px 0;
  border-bottom: 1px solid #f4f4f6;
}

.review:last-child {
  border-bottom: none;
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.body {
  flex: 1;
  min-width: 0;
}

.top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 5px;
  flex-wrap: wrap;
}

.top b {
  font-size: 12px;
}

.on-album {
  font-size: 11px;
  color: var(--blue);
}

.stars {
  font-size: 11px;
  color: var(--orange);
  letter-spacing: 1px;
}

.stars .dim {
  color: #e2e2e8;
}

.text {
  font-size: 12px;
  color: #444;
  line-height: 1.7;
  margin-bottom: 8px;
  white-space: pre-wrap;
}

.meta {
  font-size: 10px;
  color: var(--text3);
}

.ops {
  display: flex;
  flex-direction: column;
  gap: 7px;
  flex-shrink: 0;
}

.ops .el-button + .el-button {
  margin-left: 0;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 14px;
  border-top: 1px solid #f4f4f6;
  font-size: 11px;
}

.empty {
  font-size: 12px;
  padding: 40px 0;
  text-align: center;
}

.dialog-album {
  font-size: 12px;
  margin-bottom: 10px;
}
</style>
