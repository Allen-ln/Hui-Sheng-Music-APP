<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { api, GENRE_LABELS, type Album, type Track } from '../api'

const loading = ref(false)
const rows = ref<Album[]>([])
const total = ref(0)
const query = reactive({ keyword: '', genre: 'ALL', status: 'ALL', page: 1, size: 10 })

const grades = [
  'linear-gradient(135deg,#667eea,#764ba2)',
  'linear-gradient(135deg,#4facfe,#00f2fe)',
  'linear-gradient(135deg,#f093fb,#f5576c)',
  'linear-gradient(135deg,#fa709a,#fee140)',
  'linear-gradient(135deg,#30cfd0,#330867)',
  'linear-gradient(135deg,#a18cd1,#fbc2eb)',
  'linear-gradient(135deg,#ec4141,#a78bfa)',
  'linear-gradient(135deg,#f6d365,#fda085)',
]

const genreOptions = Object.entries(GENRE_LABELS).map(([value, label]) => ({ value, label }))

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({
  title: '',
  artist: '',
  genre: 'POP',
  releaseDate: '',
  trackCount: 10,
  coverGrad: grades[0],
  coverUrl: null as string | null,
})

/** 封面两种来源：预设渐变 / 自定义图片 */
const coverMode = ref<'grad' | 'image'>('grad')
const uploading = ref(false)
const fileInput = ref<HTMLInputElement>()

const rules: FormRules = {
  title: [{ required: true, message: '请输入专辑名', trigger: 'blur' }],
  artist: [{ required: true, message: '请输入音乐人', trigger: 'blur' }],
}

const emptyForm = {
  title: '',
  artist: '',
  genre: 'POP',
  releaseDate: '',
  trackCount: 10,
  coverGrad: grades[0],
  coverUrl: null as string | null,
}

function pickGrad(g: string) {
  form.coverGrad = g
  form.coverUrl = null
  coverMode.value = 'grad'
}

async function onPickFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = '' // 允许连续选同一张图
  if (!file) return

  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5 MB')
    return
  }

  uploading.value = true
  try {
    const result = await api.uploadImage(file)
    form.coverUrl = result.url
    coverMode.value = 'image'
    ElMessage.success('封面已上传')
  } catch {
    // 具体错误已由拦截器提示
  } finally {
    uploading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const result = await api.albums({ ...query })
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

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm, { coverUrl: null })
  coverMode.value = 'grad'
  dialogVisible.value = true
}

function openEdit(row: Album) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    artist: row.artist,
    genre: row.genre,
    releaseDate: row.releaseDate ?? '',
    trackCount: row.trackCount,
    coverGrad: row.coverGrad ?? grades[0],
    coverUrl: row.coverUrl || null,
  })
  coverMode.value = row.coverUrl ? 'image' : 'grad'
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (editingId.value) {
      await api.updateAlbum(editingId.value, { ...form })
      ElMessage.success('已保存')
    } else {
      await api.createAlbum({ ...form })
      ElMessage.success('已新增')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: Album) {
  const next = row.status === 'ON' ? '下架' : '上架'
  await ElMessageBox.confirm(`确定${next}《${row.title}》？`, '提示', { type: 'warning' })
  await api.toggleAlbum(row.id)
  ElMessage.success(`已${next}`)
  load()
}

async function remove(row: Album) {
  await ElMessageBox.confirm(`删除后不可恢复，确定删除《${row.title}》？`, '危险操作', { type: 'error' })
  await api.deleteAlbum(row.id)
  ElMessage.success('已删除')
  if (rows.value.length === 1 && query.page > 1) query.page -= 1
  load()
}

onMounted(load)

/* ===================== 曲目管理 =====================
 * 加歌原本只能改 data.sql 再灌库，这里改成后台点鼠标：
 * 上传音频 → 自动读出真实时长 → 填曲目名 → 保存。
 * 曲目数由后端回写 album.track_count，保存后顺手刷新列表避免数字对不上。
 */
const trackDrawer = ref(false)
const trackAlbum = ref<Album | null>(null)
const trackRows = ref<Track[]>([])
const trackLoading = ref(false)

const trackDialog = ref(false)
const trackEditingId = ref<number | null>(null)
const trackSaving = ref(false)
// 这里用 ref 而非 reactive：reactive 对象在模板类型生成中会被误判为 ref，
// 报「Property 'value' does not exist on type ...」，换 ref 后模板自动解包，两端写法一致。
const trackEdit = ref({
  title: '',
  durationSec: 0,
  audioUrl: null as string | null,
  lyric: '',
  sourceCredit: '',
  license: '',
})

const audioUploading = ref(false)
const audioUploadingName = ref('')
const audioInput = ref<HTMLInputElement>()

function openTracks(row: Album) {
  trackAlbum.value = row
  trackDrawer.value = true
  loadTracks()
}

async function loadTracks() {
  if (!trackAlbum.value) return
  trackLoading.value = true
  try {
    trackRows.value = await api.tracks(trackAlbum.value.id)
  } finally {
    trackLoading.value = false
  }
}

function openTrackCreate() {
  trackEditingId.value = null
  Object.assign(trackEdit.value, {
    title: '',
    durationSec: 0,
    audioUrl: null,
    lyric: '',
    sourceCredit: '',
    license: '',
  })
  trackDialog.value = true
}

function openTrackEdit(t: Track) {
  trackEditingId.value = t.id
  Object.assign(trackEdit.value, {
    title: t.title,
    durationSec: t.durationSec ?? 0,
    audioUrl: t.audioUrl || null,
    lyric: t.lyric || '',
    sourceCredit: t.sourceCredit || '',
    license: t.license || '',
  })
  trackDialog.value = true
}

/** 用浏览器解码音频读出真实时长，比服务端按比特率估准得多 */
function readAudioDuration(url: string): Promise<number> {
  return new Promise((resolve) => {
    const audio = new Audio()
    let settled = false
    const done = (v: number) => {
      if (settled) return
      settled = true
      audio.onloadedmetadata = null
      audio.onerror = null
      audio.src = ''
      resolve(v)
    }
    audio.preload = 'metadata'
    audio.onloadedmetadata = () => done(Math.round(audio.duration) || 0)
    audio.onerror = () => done(0)
    // 网络卡住或代理异常时别让弹窗一直转
    setTimeout(() => done(0), 8000)
    audio.src = url
  })
}

async function onPickAudio(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  if (!/\.(mp3|wav|flac|ogg|m4a|aac)$/i.test(file.name)) {
    ElMessage.error('仅支持 mp3 / wav / flac / ogg / m4a / aac')
    return
  }
  if (file.size > 40 * 1024 * 1024) {
    ElMessage.error('音频不能超过 40 MB')
    return
  }

  audioUploading.value = true
  audioUploadingName.value = file.name
  try {
    const result = await api.uploadAudio(file)
    trackEdit.value.audioUrl = result.url
    const seconds = await readAudioDuration(result.url)
    if (seconds > 0) {
      trackEdit.value.durationSec = seconds
    }
    // 曲目名还空着时，用文件名兜底（去掉扩展名与开头的序号）
    if (!trackEdit.value.title.trim()) {
      trackEdit.value.title = file.name
        .replace(/\.[^.]+$/, '')
        .replace(/^[\d\s._-]+/, '')
        .slice(0, 120)
    }
    ElMessage.success(seconds > 0 ? `音频已上传，时长 ${fmtDuration(seconds)}` : '音频已上传')
  } catch {
    // 具体错误已由拦截器提示
  } finally {
    audioUploading.value = false
    audioUploadingName.value = ''
  }
}

async function saveTrack() {
  if (!trackAlbum.value) return
  if (!trackEdit.value.title.trim()) {
    ElMessage.error('曲目名不能为空')
    return
  }
  trackSaving.value = true
  try {
    const payload = {
      albumId: trackAlbum.value.id,
      title: trackEdit.value.title.trim(),
      durationSec: Number(trackEdit.value.durationSec) || 0,
      audioUrl: trackEdit.value.audioUrl,
      lyric: trackEdit.value.lyric,
      sourceCredit: trackEdit.value.sourceCredit,
      license: trackEdit.value.license,
    }
    if (trackEditingId.value) {
      await api.updateTrack(trackEditingId.value, payload)
      ElMessage.success('曲目已保存')
    } else {
      await api.createTrack(payload)
      ElMessage.success('曲目已新增')
    }
    trackDialog.value = false
    await loadTracks()
    load() // 曲目数会变，刷新表格里的「曲目」列
  } finally {
    trackSaving.value = false
  }
}

async function removeTrack(t: Track) {
  await ElMessageBox.confirm(`确定删除《${t.title}》？`, '提示', { type: 'warning' })
  await api.deleteTrack(t.id)
  ElMessage.success('已删除')
  await loadTracks()
  load()
}

function fmtDuration(sec: number) {
  const s = Math.max(0, Math.round(sec || 0))
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}

/* ===================== 歌词打轴 =====================
 * 手动敲 [00:12.00] 是靠肉眼估时间，误差常在 2~5 秒，App 端就会「词对不上」。
 * 这里改成对着音频打点：贴歌词 → 播放 → 听到某句开口点一下，
 * 时间取 audio.currentTime（浏览器解码后的真实播放位置），不存在估算误差。
 */
type TapLine = { text: string; timeMs: number | null }

const tapOpen = ref(false)
const tapLines = ref<TapLine[]>([])
const tapIndex = ref(0) // 下一句待打的行号；等于 lines.length 表示全部打完
const tapPos = ref(0) // 当前播放位置（毫秒），只用于显示
const tapPlaying = ref(false)
const tapAudioEl = ref<HTMLAudioElement>()

const tapSrc = computed(() => trackEdit.value.audioUrl || '')
const tapDone = computed(() => tapLines.value.length > 0 && tapIndex.value >= tapLines.value.length)
const tapCountText = computed(() => {
  if (tapLines.value.length === 0) return ''
  const cur = Math.min(tapIndex.value + 1, tapLines.value.length)
  return `第 ${cur} / ${tapLines.value.length} 句`
})

/** 去掉已有时间标签、按行拆句（粘贴 LRC 或纯歌词都能用） */
function splitLyricLines(raw: string): string[] {
  return raw
    .replace(/\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?]/g, '')
    .replace(/\r/g, '')
    .split('\n')
    .map((s) => s.trim())
    .filter((s) => s.length > 0)
}

/** 毫秒 -> LRC 时间标签 [mm:ss.xx] */
function toLrcTag(ms: number): string {
  const t = Math.max(0, Math.round(ms))
  const m = Math.floor(t / 60000)
  const s = Math.floor((t % 60000) / 1000)
  const cs = Math.floor((t % 1000) / 10)
  return `[${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}.${String(cs).padStart(2, '0')}]`
}

/** 毫秒 -> m:ss.x，给打轴时候的当前位置用 */
function fmtMs(ms: number): string {
  const t = Math.max(0, Math.round(ms))
  const s = Math.floor((t % 60000) / 1000)
  const tenth = Math.floor((t % 1000) / 100)
  return `${Math.floor(t / 60000)}:${String(s).padStart(2, '0')}.${tenth}`
}

async function openTap() {
  if (!tapSrc.value) {
    ElMessage.warning('先上传音频，打轴要对着音频听')
    return
  }
  const lines = splitLyricLines(trackEdit.value.lyric)
  if (lines.length === 0) {
    ElMessage.warning('先在「歌词」框里贴上歌词，一句一行')
    return
  }
  if (/\[\d{1,3}:\d{1,2}/.test(trackEdit.value.lyric)) {
    try {
      await ElMessageBox.confirm(
        '这首歌已经有时间轴了，重新打轴会覆盖原来的时间。继续吗？',
        '已有 LRC',
        { type: 'warning', confirmButtonText: '重新打轴', cancelButtonText: '取消' },
      )
    } catch {
      return
    }
  }
  tapLines.value = lines.map((text) => ({ text, timeMs: null }))
  tapIndex.value = 0
  tapPos.value = 0
  tapOpen.value = true
}

function onTapTick() {
  const el = tapAudioEl.value
  if (!el) return
  tapPos.value = el.currentTime * 1000
}

async function toggleTapPlay() {
  const el = tapAudioEl.value
  if (!el) return
  if (el.paused) {
    try {
      await el.play()
    } catch {
      ElMessage.error('音频播放失败，检查文件是否还能访问')
    }
  } else {
    el.pause()
  }
}

/** 把当前播放位置记到待打的那一句上，然后前进一句 */
function markNow() {
  const el = tapAudioEl.value
  if (!el) return
  if (tapLines.value.length === 0) return
  if (tapIndex.value >= tapLines.value.length) {
    ElMessage.info('已经全部打完了，点「生成 LRC 并回填」')
    return
  }
  const line = tapLines.value[tapIndex.value]
  if (!line) return
  line.timeMs = Math.round(el.currentTime * 1000)
  tapIndex.value += 1
  if (tapIndex.value >= tapLines.value.length) {
    ElMessage.success('最后一句打完了，可以生成 LRC 了')
  }
}

function undoMark() {
  if (tapIndex.value === 0) return
  tapIndex.value -= 1
  const line = tapLines.value[tapIndex.value]
  if (line) line.timeMs = null
}

/** 点错了重打：把这一行的时间改成当前播放位置 */
function reMark(i: number) {
  const el = tapAudioEl.value
  if (!el) return
  const line = tapLines.value[i]
  if (!line) return
  line.timeMs = Math.round(el.currentTime * 1000)
  tapIndex.value = i + 1
}

/** 点左侧时间跳回去重听这一句 */
function seekLine(i: number) {
  const el = tapAudioEl.value
  const line = tapLines.value[i]
  if (!el || !line || line.timeMs === null) return
  el.currentTime = line.timeMs / 1000
  onTapTick()
}

/** 歌词一整段没换行时，按句读符号拆开（粘贴网易云那种整段文本会用到） */
function splitByPunct() {
  const text = tapLines.value.map((l) => l.text).join('')
  const parts = text
    .split(/(?<=[。！？；!?;])/)
    .map((s) => s.trim())
    .filter((s) => s.length > 0)
  if (parts.length <= 1) {
    ElMessage.info('没找到能拆的句号、问号或分号')
    return
  }
  tapLines.value = parts.map((text) => ({ text, timeMs: null }))
  tapIndex.value = 0
  ElMessage.success(`已拆成 ${parts.length} 句，重新打轴吧`)
}

function buildLrc(): string {
  return tapLines.value
    .filter((l): l is TapLine & { timeMs: number } => l.timeMs !== null)
    .sort((a, b) => a.timeMs - b.timeMs)
    .map((l) => `${toLrcTag(l.timeMs)}${l.text}`)
    .join('\n')
}

function applyTap() {
  const done = tapLines.value.filter((l) => l.timeMs !== null).length
  if (done === 0) {
    ElMessage.warning('一句都还没打，先播放音频再点「记录本句」')
    return
  }
  trackEdit.value.lyric = buildLrc()
  tapOpen.value = false
  const rest = tapLines.value.length - done
  if (rest > 0) {
    ElMessage.warning(`已回填 ${done} 行，还有 ${rest} 句没打（未打的不写进 LRC）`)
  } else {
    ElMessage.success(`已生成 ${done} 行 LRC，记得点「保存」`)
  }
}

// 空格播放/暂停、回车打点、退格撤销；焦点在输入框里时不拦，避免抢输入
function onTapKey(e: KeyboardEvent) {
  if (!tapOpen.value) return
  const tag = (e.target as HTMLElement | null)?.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA') return
  if (e.code === 'Space') {
    e.preventDefault()
    toggleTapPlay()
  } else if (e.code === 'Enter') {
    e.preventDefault()
    markNow()
  } else if (e.code === 'Backspace') {
    e.preventDefault()
    undoMark()
  }
}

watch(tapOpen, (open) => {
  if (!open) {
    tapAudioEl.value?.pause()
    tapPlaying.value = false
  }
})

onMounted(() => window.addEventListener('keydown', onTapKey))
onUnmounted(() => window.removeEventListener('keydown', onTapKey))
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>专辑管理</h1>
        <p>录入、编辑、上下架；数据直接写入 MySQL</p>
      </div>
      <el-button type="primary" @click="openCreate">+ 新增专辑</el-button>
    </div>

    <div class="panel table-panel">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索专辑名或音乐人" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-select v-model="query.genre" style="width: 120px" @change="search">
          <el-option label="全部曲风" value="ALL" />
          <el-option v-for="g in genreOptions" :key="g.value" :label="g.label" :value="g.value" />
        </el-select>
        <el-select v-model="query.status" style="width: 110px" @change="search">
          <el-option label="全部状态" value="ALL" />
          <el-option label="已上架" value="ON" />
          <el-option label="已下架" value="OFF" />
        </el-select>
        <el-button @click="search">查询</el-button>
        <span class="spacer" />
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="专辑" min-width="240">
          <template #default="{ row }">
            <div class="cell-cover">
              <div class="thumb" :style="row.coverUrl ? undefined : { background: row.coverGrad || '#ddd' }">
                <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.title" loading="lazy" />
                <template v-else>{{ row.title.slice(0, 1) }}</template>
              </div>
              <div class="t">
                <b>{{ row.title }}</b>
                <span>{{ row.artist }} · {{ row.releaseDate || '未填发行日期' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="曲风" width="90">
          <template #default="{ row }">{{ GENRE_LABELS[row.genre] || row.genre }}</template>
        </el-table-column>
        <el-table-column prop="trackCount" label="曲目" width="70" align="right" />
        <el-table-column label="播放量" width="110" align="right">
          <template #default="{ row }">{{ Number(row.playCount).toLocaleString() }}</template>
        </el-table-column>
        <el-table-column label="评分" width="110" align="right">
          <template #default="{ row }">{{ Number(row.avgRating).toFixed(1) }} ({{ row.ratingCount }})</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ON' ? 'success' : 'info'" size="small" effect="light">
              {{ row.status === 'ON' ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" align="right" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openTracks(row)">曲目</el-button>
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link size="small" @click="toggle(row)">{{ row.status === 'ON' ? '下架' : '上架' }}</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="sizes, prev, pager, next"
          background
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑专辑' : '新增专辑'" width="min(520px, 92vw)">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="专辑名" prop="title">
          <el-input v-model="form.title" placeholder="如：夜间飞行" />
        </el-form-item>
        <el-form-item label="音乐人" prop="artist">
          <el-input v-model="form.artist" placeholder="如：陈默" />
        </el-form-item>
        <el-form-item label="曲风">
          <el-select v-model="form.genre" style="width: 100%">
            <el-option v-for="g in genreOptions" :key="g.value" :label="g.label" :value="g.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="发行日期">
          <el-date-picker v-model="form.releaseDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="曲目数">
          <el-input-number v-model="form.trackCount" :min="0" :max="99" />
        </el-form-item>
        <el-form-item label="封面">
          <div class="cover-editor">
            <div class="cover-preview" :style="form.coverUrl ? undefined : { background: form.coverGrad || '#ddd' }">
              <img v-if="form.coverUrl" :src="form.coverUrl" alt="封面预览" @error="form.coverUrl = null" />
              <span v-else>{{ (form.title || '封').slice(0, 1) }}</span>
            </div>

            <div class="cover-side">
              <el-radio-group v-model="coverMode" size="small">
                <el-radio-button value="grad">渐变色</el-radio-button>
                <el-radio-button value="image">自定义图片</el-radio-button>
              </el-radio-group>

              <div v-if="coverMode === 'grad'" class="grade-picker">
                <div
                  v-for="g in grades"
                  :key="g"
                  class="grade"
                  :class="{ on: form.coverGrad === g && !form.coverUrl }"
                  :style="{ background: g }"
                  @click="pickGrad(g)"
                />
              </div>

              <div v-else class="image-picker">
                <input
                  ref="fileInput"
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  hidden
                  @change="onPickFile"
                />
                <el-button size="small" :loading="uploading" @click="fileInput?.click()">
                  {{ form.coverUrl ? '更换图片' : '选择本地图片' }}
                </el-button>
                <el-button v-if="form.coverUrl" size="small" link type="danger" @click="form.coverUrl = null">
                  移除
                </el-button>
                <p class="hint">JPG / PNG / WEBP / GIF，单张不超过 5 MB</p>
                <el-input
                  v-model="form.coverUrl"
                  size="small"
                  placeholder="也可直接粘贴图片地址 https://..."
                  clearable
                />
              </div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 曲目管理：加歌、换音频、补歌词都在这里 -->
    <el-drawer v-model="trackDrawer" size="min(580px, 94vw)" :with-header="false">
      <div class="drawer-head">
        <div>
          <b>{{ trackAlbum?.title }}</b>
          <span>{{ trackAlbum?.artist }} · 共 {{ trackRows.length }} 首</span>
        </div>
        <el-button type="primary" size="small" @click="openTrackCreate">+ 新增曲目</el-button>
      </div>

      <div v-loading="trackLoading" class="track-list">
        <p v-if="!trackLoading && trackRows.length === 0" class="track-empty">
          还没有曲目。点右上角「新增曲目」，上传音频即可，App 端会立刻能听。
        </p>

        <div v-for="t in trackRows" :key="t.id" class="track-row">
          <span class="seq">{{ t.seq }}</span>
          <div class="tt">
            <b>{{ t.title }}</b>
            <div class="meta">
              <em :class="t.audioUrl ? 'ok' : 'off'">{{ t.audioUrl ? '可播放' : '未上传音频' }}</em>
              <em v-if="t.lyric" class="ok">有歌词</em>
              <span>{{ fmtDuration(t.durationSec) }}</span>
            </div>
          </div>
          <el-button link type="primary" size="small" @click="openTrackEdit(t)">编辑</el-button>
          <el-button link type="danger" size="small" @click="removeTrack(t)">删除</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog
      v-model="trackDialog"
      :title="trackEditingId ? '编辑曲目' : '新增曲目'"
      width="min(560px, 94vw)"
    >
      <el-form label-width="76px">
        <el-form-item label="曲目名" required>
          <el-input v-model="trackEdit.title" placeholder="如：青玉案" maxlength="120" />
        </el-form-item>

        <el-form-item label="音频">
          <div class="audio-box">
            <input
              ref="audioInput"
              type="file"
              accept="audio/*,.mp3,.wav,.flac,.ogg,.m4a,.aac"
              hidden
              @change="onPickAudio"
            />
            <el-button size="small" :loading="audioUploading" @click="audioInput?.click()">
              {{ trackEdit.audioUrl ? '更换音频' : '上传音频' }}
            </el-button>
            <el-button
              v-if="trackEdit.audioUrl"
              size="small"
              link
              type="danger"
              @click="trackEdit.audioUrl = null"
            >
              移除
            </el-button>
            <span v-if="audioUploading" class="audio-name">{{ audioUploadingName }} 上传中…</span>
            <span v-else-if="trackEdit.audioUrl" class="audio-name">
              {{ trackEdit.audioUrl.split('/').pop() }}
            </span>
            <p class="hint">mp3 / wav / flac / ogg / m4a / aac，不超过 40 MB。上传后自动读出时长，可再手改。</p>
            <!-- 上传完直接试听，不用等 App 装到手机上才发现音不对 -->
            <audio
              v-if="trackEdit.audioUrl"
              :src="trackEdit.audioUrl"
              controls
              preload="metadata"
              class="audio-player"
            />
          </div>
        </el-form-item>

        <el-form-item label="时长">
          <el-input-number v-model="trackEdit.durationSec" :min="0" :max="3600" />
          <span class="dur-hint">秒，即 {{ fmtDuration(trackEdit.durationSec) }}</span>
        </el-form-item>

        <el-form-item label="歌词">
          <div class="lyric-box">
            <el-input
              v-model="trackEdit.lyric"
              type="textarea"
              :rows="5"
              placeholder="一句一行贴上来即可。没有准确的 LRC 就点下面的「边听边打轴」，不用自己算秒数"
            />
            <div class="lyric-bar">
              <el-button size="small" plain type="primary" :disabled="!trackEdit.audioUrl" @click="openTap">
                边听边打轴
              </el-button>
              <span class="hint">
                {{ trackEdit.audioUrl ? '对着音频点几下，时间轴按真实播放位置生成' : '先上传音频，才能打轴' }}
              </span>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="署名">
          <el-input v-model="trackEdit.sourceCredit" placeholder="音频作者或来源，可留空" />
        </el-form-item>

        <el-form-item label="许可">
          <el-input v-model="trackEdit.license" placeholder="如 CC BY 4.0，可留空" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="trackDialog = false">取消</el-button>
        <el-button type="primary" :loading="trackSaving" @click="saveTrack">保存</el-button>
      </template>
    </el-dialog>

    <!-- 歌词打轴：对着音频点，时间取真实播放位置 -->
    <el-dialog
      v-model="tapOpen"
      title="歌词打轴"
      width="min(760px, 96vw)"
      :close-on-click-modal="false"
    >
      <div class="tap-wrap">
        <audio
          ref="tapAudioEl"
          :src="tapSrc"
          controls
          preload="metadata"
          class="tap-audio"
          @timeupdate="onTapTick"
          @loadedmetadata="onTapTick"
          @play="tapPlaying = true"
          @pause="tapPlaying = false"
        />

        <div class="tap-bar">
          <el-button type="primary" :disabled="tapDone" @click="markNow">
            记录本句<kbd>Enter</kbd>
          </el-button>
          <el-button :disabled="tapIndex === 0" @click="undoMark">
            撤销<kbd>Backspace</kbd>
          </el-button>
          <el-button @click="toggleTapPlay">
            {{ tapPlaying ? '暂停' : '播放' }}<kbd>Space</kbd>
          </el-button>
          <span class="tap-counter">{{ tapCountText }}</span>
          <span class="tap-time">{{ fmtMs(tapPos) }}</span>
        </div>

        <p class="tap-tip">
          听到某一句开口的瞬间点「记录本句」，时间取的是音频真实播放位置，不用估秒数。
          打错了按退格撤销，或点那句的「重打」。点左侧时间可以跳回去重听。
        </p>

        <div class="tap-lines">
          <div
            v-for="(l, i) in tapLines"
            :key="i"
            class="tap-line"
            :class="{ done: l.timeMs !== null, now: i === tapIndex }"
          >
            <span class="tag" @click="seekLine(i)">
              {{ l.timeMs !== null ? toLrcTag(l.timeMs) : '[--:--.--]' }}
            </span>
            <span class="txt">{{ l.text }}</span>
            <el-button
              v-if="l.timeMs !== null && i !== tapIndex"
              link
              size="small"
              type="primary"
              @click="reMark(i)"
            >
              重打
            </el-button>
            <em v-else-if="i === tapIndex" class="now-hint">下一句打这里</em>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="splitByPunct">按标点重新分行</el-button>
        <el-button @click="tapOpen = false">关闭</el-button>
        <el-button type="primary" @click="applyTap">生成 LRC 并回填</el-button>
      </template>
    </el-dialog>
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

.spacer {
  flex: 1;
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

.cell-cover .t b {
  display: block;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 1px;
}

.cell-cover .t span {
  font-size: 10px;
  color: var(--text3);
}

.grade-picker {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.cover-editor {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  width: 100%;
}

.cover-preview {
  width: 84px;
  height: 84px;
  border-radius: 10px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 26px;
  font-weight: 600;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-side {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.image-picker {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.image-picker .hint {
  width: 100%;
  margin: 0;
  font-size: 11px;
  line-height: 1.4;
  color: var(--text3);
}

.grade {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  cursor: pointer;
  border: 2px solid transparent;
  transition: 0.15s;
}

.grade.on {
  border-color: var(--red);
  transform: scale(1.05);
}

/* ---------- 曲目抽屉 ---------- */
.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 4px;
}

.drawer-head b {
  display: block;
  font-size: 15px;
  margin-bottom: 2px;
}

.drawer-head span {
  font-size: 11px;
  color: var(--text3);
}

.track-list {
  min-height: 120px;
}

.track-empty {
  padding: 34px 10px;
  margin: 0;
  font-size: 12px;
  line-height: 1.8;
  color: var(--text3);
  text-align: center;
}

.track-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 2px;
  border-bottom: 1px solid #f2f2f5;
}

.track-row .seq {
  width: 20px;
  flex-shrink: 0;
  font-size: 11px;
  color: var(--text3);
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.track-row .tt {
  flex: 1;
  min-width: 0;
}

.track-row .tt b {
  display: block;
  margin-bottom: 4px;
  font-size: 13px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.track-row .meta {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 10px;
  color: var(--text3);
}

.track-row .meta em {
  font-style: normal;
  padding: 1px 6px;
  border-radius: 4px;
}

.track-row .meta em.ok {
  color: #2f9e44;
  background: #eaf7ee;
}

.track-row .meta em.off {
  color: #c92a2a;
  background: #fdeaea;
}

.audio-box {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.audio-box .hint {
  width: 100%;
  margin: 0;
  font-size: 11px;
  line-height: 1.5;
  color: var(--text3);
}

.audio-name {
  font-size: 11px;
  color: var(--text2);
  font-family: ui-monospace, Menlo, Consolas, monospace;
}

.audio-player {
  width: 100%;
  height: 34px;
  margin-top: 2px;
}

.dur-hint {
  margin-left: 8px;
  font-size: 11px;
  color: var(--text3);
}

/* ---------- 歌词打轴 ---------- */
.lyric-box {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.lyric-bar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.lyric-bar .hint {
  font-size: 11px;
  color: var(--text3);
}

.tap-wrap {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.tap-audio {
  width: 100%;
  height: 34px;
}

.tap-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* 快捷键提示跟着按钮文字走，浅底深底都看得见 */
.tap-bar kbd {
  font-family: var(--font);
  font-size: 10px;
  line-height: 1;
  padding: 2px 4px;
  margin-left: 5px;
  border: 1px solid currentColor;
  border-radius: 3px;
  opacity: 0.5;
  vertical-align: 1px;
}

.tap-counter {
  margin-left: auto;
  font-size: 12px;
  color: var(--text2);
}

.tap-time {
  font-size: 12px;
  color: var(--text3);
  font-variant-numeric: tabular-nums;
  min-width: 44px;
  text-align: right;
}

.tap-tip {
  margin: 0;
  font-size: 11px;
  line-height: 1.7;
  color: var(--text3);
}

.tap-lines {
  max-height: 320px;
  overflow-y: auto;
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 4px;
  background: #fafafb;
}

.tap-line {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 9px;
  border-radius: 7px;
  font-size: 12px;
  color: var(--text3);
  transition: background 0.15s, color 0.15s;
}

.tap-line .tag {
  flex-shrink: 0;
  font-size: 11px;
  font-variant-numeric: tabular-nums;
  color: var(--text3);
}

.tap-line.done {
  color: var(--text);
}

.tap-line.done .tag {
  color: var(--red);
  cursor: pointer;
}

.tap-line .txt {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 下一句待打的行：浅红底 + 左侧色条，扫一眼就知道打到哪了 */
.tap-line.now {
  background: var(--red-soft);
  color: var(--text);
  font-weight: 600;
  box-shadow: inset 3px 0 0 var(--red);
}

.tap-line.now .tag {
  color: var(--red);
}

.now-hint {
  flex-shrink: 0;
  font-size: 10px;
  font-style: normal;
  color: var(--red);
  opacity: 0.75;
}
</style>
