import axios from 'axios'
import { ElMessage } from 'element-plus'

export interface PageResult<T> {
  total: number
  page: number
  size: number
  records: T[]
}

export interface Album {
  id: number
  title: string
  artist: string
  genre: string
  coverGrad: string | null
  coverUrl: string | null
  releaseDate: string | null
  trackCount: number
  playCount: number
  avgRating: number
  ratingCount: number
  status: 'ON' | 'OFF'
  createdAt: string
  updatedAt: string
}

/** 曲目。audioUrl 为空表示「有信息但还没上传音频」，App 端会显示为不可播放 */
export interface Track {
  id: number
  albumId: number
  seq: number
  title: string
  durationSec: number
  audioUrl: string | null
  lyric: string | null
  sourceCredit: string | null
  license: string | null
}

export interface ReviewItem {
  id: number
  albumId: number
  albumTitle: string
  userId: number
  userNickname: string
  avatarGrad: string | null
  rating: number
  content: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED'
  reportCount: number
  createdAt: string
}

export interface AppUser {
  id: number
  nickname: string
  avatarGrad: string | null
  role: 'USER' | 'MUSICIAN'
  status: 'NORMAL' | 'PENDING' | 'BAN'
  reviewCount: number
  createdAt: string
}

export interface TrendPoint {
  date: string
  label: string
  dau: number
  reviews: number
}

export interface Overview {
  albumTotal: number
  albumOnSale: number
  albumOff: number
  userTotal: number
  reviewTotal: number
  pendingReviews: number
  reviewToday: number
  reviewYesterday: number
  albumWeekNew: number
  dau: number
  prevDau: number
  avgRating: number
  avgRatingWeek: number
  avgRatingPrevWeek: number
  genres: { genre: string; count: number }[]
  hotAlbums: Album[]
  trend: TrendPoint[]
}

export interface Profile {
  id: number
  username: string
  name: string
  role: string
}

export interface LoginResult {
  token: string
  user: Profile
}

export interface UploadResult {
  url: string
  size: number
  name: string
}

const http = axios.create({ baseURL: '/api', timeout: 15000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('echo_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body.data
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      localStorage.removeItem('echo_token')
      localStorage.removeItem('echo_profile')
      if (!location.hash.includes('/login')) {
        location.hash = '#/login'
      }
      ElMessage.error('登录已过期，请重新登录')
    } else {
      ElMessage.error(error.response?.data?.message || error.message || '网络错误')
    }
    return Promise.reject(error)
  },
)

export const api = {
  login: (username: string, password: string) =>
    http.post<never, LoginResult>('/auth/login', { username, password }),
  me: () => http.get<never, Profile>('/auth/me'),

  overview: () => http.get<never, Overview>('/stats/overview'),

  albums: (params: Record<string, unknown>) => http.get<never, PageResult<Album>>('/albums', { params }),
  createAlbum: (data: Partial<Album>) => http.post<never, Album>('/albums', data),
  updateAlbum: (id: number, data: Partial<Album>) => http.put<never, Album>(`/albums/${id}`, data),
  toggleAlbum: (id: number) => http.patch<never, Album>(`/albums/${id}/status`),
  deleteAlbum: (id: number) => http.delete<never, void>(`/albums/${id}`),

  uploadImage: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return http.post<never, UploadResult>('/upload/image', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },

  uploadAudio: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return http.post<never, UploadResult>('/upload/audio', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      // 音频动辄几十 MB，给足上传时间，否则大文件会被 axios 主动超时掐断
      timeout: 300000,
    })
  },

  tracks: (albumId: number) => http.get<never, Track[]>('/tracks', { params: { albumId } }),
  createTrack: (data: Partial<Track>) => http.post<never, Track>('/tracks', data),
  updateTrack: (id: number, data: Partial<Track>) => http.put<never, Track>(`/tracks/${id}`, data),
  deleteTrack: (id: number) => http.delete<never, void>(`/tracks/${id}`),

  reviews: (params: Record<string, unknown>) => http.get<never, PageResult<ReviewItem>>('/reviews', { params }),
  approveReview: (id: number) => http.post<never, unknown>(`/reviews/${id}/approve`),
  rejectReview: (id: number, reason: string) => http.post<never, unknown>(`/reviews/${id}/reject`, { reason }),

  users: (params: Record<string, unknown>) => http.get<never, PageResult<AppUser>>('/users', { params }),
  changeUserStatus: (id: number, status: string) =>
    http.patch<never, AppUser>(`/users/${id}/status`, { status }),
  approveMusician: (id: number) => http.post<never, AppUser>(`/users/${id}/approve-musician`),
}

export const GENRE_LABELS: Record<string, string> = {
  GUOFENG: '国风',
  ROCK: '摇滚',
  POP: '流行',
  FOLK: '民谣',
  ELEC: '电子',
  JAZZ: '爵士',
  OTHER: '其他',
}
