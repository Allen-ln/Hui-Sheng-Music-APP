<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, type AppUser } from '../api'

const loading = ref(false)
const rows = ref<AppUser[]>([])
const total = ref(0)
const query = reactive({ keyword: '', role: 'ALL', status: 'ALL', page: 1, size: 10 })

const ROLE_LABEL: Record<string, string> = { USER: '普通用户', MUSICIAN: '认证音乐人' }
const STATUS_LABEL: Record<string, string> = { NORMAL: '正常', PENDING: '认证中', BAN: '已封禁' }
const STATUS_TYPE: Record<string, 'success' | 'warning' | 'danger'> = {
  NORMAL: 'success',
  PENDING: 'warning',
  BAN: 'danger',
}

async function load() {
  loading.value = true
  try {
    const result = await api.users({ ...query })
    rows.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

async function ban(row: AppUser) {
  await ElMessageBox.confirm(`封禁后该用户无法发布乐评与评论，确定封禁「${row.nickname}」？`, '危险操作', { type: 'warning' })
  await api.changeUserStatus(row.id, 'BAN')
  ElMessage.success('已封禁')
  load()
}

async function unban(row: AppUser) {
  await api.changeUserStatus(row.id, 'NORMAL')
  ElMessage.success('已解封')
  load()
}

async function approveMusician(row: AppUser) {
  await ElMessageBox.confirm(`确认「${row.nickname}」的音乐人身份？通过后可认领作品页。`, '认证复核', { type: 'info' })
  await api.approveMusician(row.id)
  ElMessage.success('已通过认证')
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>用户管理</h1>
        <p>C 端用户与音乐人认证；封禁为软状态，数据保留</p>
      </div>
    </div>

    <div class="panel table-panel">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="昵称或用户 ID" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-select v-model="query.role" style="width: 130px" @change="search">
          <el-option label="全部角色" value="ALL" />
          <el-option label="普通用户" value="USER" />
          <el-option label="认证音乐人" value="MUSICIAN" />
        </el-select>
        <el-select v-model="query.status" style="width: 120px" @change="search">
          <el-option label="全部状态" value="ALL" />
          <el-option label="正常" value="NORMAL" />
          <el-option label="认证中" value="PENDING" />
          <el-option label="已封禁" value="BAN" />
        </el-select>
        <el-button @click="search">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="cell-cover">
              <div class="avatar" :style="{ background: row.avatarGrad || '#ddd' }">{{ row.nickname.slice(0, 1) }}</div>
              <div class="t">
                <b>{{ row.nickname }}</b>
                <span>ID {{ row.id }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="110">
          <template #default="{ row }">{{ ROLE_LABEL[row.role] || row.role }}</template>
        </el-table-column>
        <el-table-column label="注册时间" width="120">
          <template #default="{ row }">{{ (row.createdAt || '').slice(0, 10) }}</template>
        </el-table-column>
        <el-table-column prop="reviewCount" label="乐评数" width="90" align="right" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="STATUS_TYPE[row.status]" size="small" effect="light">
              {{ STATUS_LABEL[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" link type="primary" size="small" @click="approveMusician(row)">
              认证通过
            </el-button>
            <el-button v-if="row.status === 'BAN'" link size="small" @click="unban(row)">解封</el-button>
            <el-button v-else link type="danger" size="small" @click="ban(row)">封禁</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="load"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.table-panel {
  padding: 0;
  overflow: hidden;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 18px;
  border-bottom: 1px solid var(--line);
  flex-wrap: wrap;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 18px;
  font-size: 11px;
}

.cell-cover {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.cell-cover .t b {
  display: block;
  font-size: 12px;
  font-weight: 600;
}

.cell-cover .t span {
  font-size: 10px;
  color: var(--text3);
}
</style>
