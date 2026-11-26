# 回声音乐（Echo Music）

独立音乐发现、评分与乐评社区。C 端安卓 App + B 端 Web 管理后台，共用一套 Spring Boot 接口与 MySQL 数据库。

当前版本 **v0.6.0**（App `versionCode 7`）。三端均可运行：后台可管理专辑、维护曲目与上传音频、给歌词边听边打轴、审核乐评、封禁用户，App 可浏览、播放、写乐评、收藏、看播放历史。

## 目录结构

```
echo-music/
├── server/                后端 · Spring Boot 4.2 + MyBatis-Plus + MySQL（:8080）
│   ├── src/main/java/fm/echo/server/
│   │   ├── module/album/    专辑增删改查、上下架
│   │   ├── module/review/   乐评提交与审核
│   │   ├── module/user/     C 端用户、音乐人认证
│   │   ├── module/app/      App 专用接口（开放 + 登录态）、收藏、播放历史
│   │   ├── module/auth/     后台登录（JWT）
│   │   ├── module/stats/    概览统计
│   │   ├── module/upload/   图片落盘（封面 / 头像共用）
│   │   └── security/        两个拦截器：管理端与 App 端互不串用
│   ├── src/main/resources/db/   schema.sql（幂等建表）+ data.sql（种子数据）
│   └── uploads/             audio/ 为内置音轨，按年月存放上传的图片
├── admin-web/             后台前端 · Vue 3 + TS + Vite + Element Plus（:5173）
├── android/               App · Kotlin + Jetpack Compose
├── tools/                 一次性脚本，不参与运行
│   ├── make_demo_audio.py   合成 36 段多风格音频（12 张专辑 × 3 首），并生成 albums.sql / tracks.sql
│   └── fetch_audio.py       接真实 CC 曲库的备用脚本（各站限速，未采用）
├── start-server.bat       启动后端（含端口占用检查、打印本机 IPv4）
├── stop-server.bat        结束占用 8080 的 Java 进程（执行前确认）
├── start-admin.bat        启动后台前端（开发态，:5173）
├── start-public.bat       发布到公网（页面 + 接口同一个地址），需先 build
├── start-tunnel.bat       仅把后端 8080 映射到公网，给 App 用
├── fix-firewall.bat       放行 8080 入站，需「以管理员身份运行」
├── 回声音乐-v0.6.0.apk     安装包，可直接覆盖安装
├── .gitignore
└── README.md
```

## 环境要求

| 依赖 | 版本 | 说明 |
|------|------|------|
| JDK | 17 | 后端编译与运行 |
| MySQL | 8.x | 默认 3306，库名 `echo_music` 会自动创建 |
| Node.js | **20.19+ 或 22.12+** | 后台前端。Vite 8 的硬要求，Node 18 会报 `does not provide an export named 'styleText'` |
| Android SDK | compileSdk 35 / minSdk 24 | 打包 App 时需要 |
| Gradle | 8.9 | Android 端**没有** gradle wrapper，打包要显式指定本机路径 |

## 快速开始

1. **启动后端**：双击 `start-server.bat`（脚本内置 `DB_PASSWORD=123456`，首次启动会自动建库建表，并灌入 12 张专辑、36 首曲目、42 条乐评，首页与趋势图才有数据）。
2. **启动后台**：双击 `start-admin.bat`，浏览器打开 <http://localhost:5173>。
   脚本会自动挑一个 20.19+ 的 Node（顺序：`%ECHO_NODE_DIR%` → WorkBuddy 自带的新版 → `Program Files\nodejs` → PATH），找到的版本会打印在窗口顶部；都没有时会给出提示而不是抛堆栈。
3. **装 App**：把 `回声音乐-v0.6.0.apk` 传到手机安装。首次进入有 3 页引导，之后用 `demo / 123456` 登录，或自行注册。

命令行等价写法：

```bash
# 后端（-o 离线、-s 指定阿里云镜像；不指定镜像会卡在下载）
cd server && DB_PASSWORD=123456 ./mvnw.cmd -s .mvn/settings-aliyun.xml spring-boot:run

# 后台前端
cd admin-web && npm install && npm run dev
```

### 手机连不上后端时

按顺序排查：

1. 手机与电脑在同一 Wi-Fi，且电脑防火墙放行了 8080 —— 右键 `fix-firewall.bat`「以管理员身份运行」。
2. 浏览器在手机上打开 `http://<电脑内网IP>:8080/api/app/home`，看到 `{"code":0,...}` 说明网络已通。
3. 若电脑 IP 变了，不用重新打包：App「我的」页**连点底部版本号 6 次**，弹出地址编辑框改完保存；或改 `android/app/build.gradle.kts` 里的 `API_BASE_URL` 重新编译。

内网 IP 变化时，`start-server.bat` 启动窗口会打印当前 IPv4，直接对照即可。

## 内置账号

| 端 | 账号 | 密码 | 角色 |
|----|------|------|------|
| 后台 | admin | admin123 | SUPER_ADMIN，全部权限 |
| 后台 | auditor | audit123 | AUDITOR，审核为主 |
| App | demo | 123456 | 普通用户 |
| App | musician | 123456 | 音乐人 |

> 登录页不再预填或展示这些账号，需要手动输入。生产环境必须改密码，并用 `JWT_SECRET` 环境变量覆盖默认密钥。

## 技术栈与选型理由

| 层 | 选型 | 理由 |
|----|------|------|
| 后端 | Spring Boot 4.2 / Java 17 | 当前 Initializr 默认版本 |
| 持久层 | MyBatis-Plus 3.5.18.1 | 后台以多条件筛选 + 分页为主，QueryWrapper 比 JPA Specification 短 |
| 分页 | mybatis-plus-jsqlparser | 3.5.9 起分页插件拆为独立模块，必须单独引入 |
| 鉴权 | 自研 JWT（HS256）+ HandlerInterceptor | 双端三角色，无需 Spring Security 全量配置 |
| 密码 | spring-security-crypto 的 BCrypt | 只取工具类，不引入整条安全链 |
| 后台 | Vue 3 + TS + Element Plus + Pinia | 表格 / 表单 / 上传控件覆盖最全 |
| App | Kotlin 2.0.21 + Compose（bom 2024.10.01）+ AGP 8.7.3 | 纯声明式 UI，动效（唱片旋转、呼吸光斑）好写 |
| App 网络 | 原生 `HttpURLConnection` + `JSONObject` | 接口仅十余个，不引 Retrofit / OkHttp，避免版本兼容问题 |
| App 图片 | `BitmapFactory` 降采样 + `LruCache`（24MB） | 不引 Coil，封面与头像量级很小 |
| 音频 | `MediaPlayer` 封装 `PlaybackManager` | 单曲播放够用；服务端静态资源支持 Range 才能拖动进度 |

## 接口一览

统一响应 `{ code, message, data }`，`code=0` 为成功；401 由拦截器直接返回。

**管理端**（需 `Authorization: Bearer <token>`）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/login` | 登录，返回 token |
| GET | `/api/auth/me` | 当前登录人 |
| GET | `/api/stats/overview` | 概览：KPI、环比、近 7 日趋势、曲风分布、热门专辑 |
| GET | `/api/albums` | 专辑分页（keyword / genre / status） |
| GET | `/api/albums/{id}` | 专辑详情（含曲目） |
| POST | `/api/albums` | 新增专辑 |
| PUT | `/api/albums/{id}` | 编辑专辑 |
| PATCH | `/api/albums/{id}/status` | 上架 / 下架 |
| DELETE | `/api/albums/{id}` | 删除专辑 |
| GET | `/api/tracks?albumId=` | 某张专辑的曲目列表 |
| POST | `/api/tracks` | 新增曲目（seq 自动取最大值 +1） |
| PUT | `/api/tracks/{id}` | 编辑曲目（标题 / 时长 / 音频 / 歌词） |
| DELETE | `/api/tracks/{id}` | 删除曲目（自动重排 seq、回写专辑曲目数） |
| GET | `/api/reviews` | 乐评分页（status） |
| POST | `/api/reviews/{id}/approve` | 审核通过 |
| POST | `/api/reviews/{id}/reject` | 驳回（必填理由） |
| GET | `/api/users` | 用户分页（keyword / role / status） |
| PATCH | `/api/users/{id}/status` | 封禁 / 解封 |
| POST | `/api/users/{id}/approve-musician` | 音乐人认证通过 |
| POST | `/api/upload/image` | 上传封面，返回可访问 URL |
| POST | `/api/upload/audio` | 上传曲目音频（mp3/wav/flac/ogg/m4a/aac，≤40MB） |

**App 免登录**

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/app/auth/register` | 注册（用户名 + 密码 + 昵称） |
| POST | `/api/app/auth/login` | 登录，返回 App 端 token |
| GET | `/api/app/home` | 首页：轮播、推荐歌单、排行榜、热门乐评 |
| GET | `/api/app/albums` | 专辑分页，`sort=hot\|rating\|new\|random` |
| GET | `/api/app/albums/{id}` | 专辑详情 + 曲目 + 已通过乐评 |
| GET | `/api/app/tracks/{id}` | 曲目音频地址、LRC 歌词、署名与许可 |
| GET | `/api/app/reviews` | 公开乐评分页 |

**App 登录态**（`/api/app/secure/**`，需 App 端 token）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/app/secure/me` | 我的资料 |
| POST | `/api/app/secure/avatar` | 上传头像（multipart，字段名 `file`） |
| POST | `/api/app/secure/reviews` | 提交乐评（进入待审核） |
| GET | `/api/app/secure/reviews` | 我的乐评 |
| POST | `/api/app/secure/favorites/{albumId}` | 收藏 / 取消收藏（切换） |
| GET | `/api/app/secure/favorites/{albumId}` | 是否已收藏 |
| GET | `/api/app/secure/favorites` | 收藏列表 |
| POST | `/api/app/secure/history` | 记录播放（同一首只更新时间） |
| GET | `/api/app/secure/history` | 最近播放 |

## 数据表

| 表 | 说明 |
|----|------|
| `admin_user` | 后台账号（BCrypt 密码，SUPER_ADMIN / OPERATOR / AUDITOR） |
| `app_user` | C 端用户资料（昵称、头像、乐评数、USER / MUSICIAN、NORMAL / PENDING / BAN） |
| `app_account` | C 端登录凭证，与资料分表，`last_login_at` 用于算 DAU |
| `album` | 专辑（曲风、封面上传地址或渐变、播放量、均分、上下架） |
| `track` | 曲目（时长、`audio_url`、`lyric` LRC、来源署名、许可） |
| `review` | 乐评（1-5 星、PENDING / APPROVED / REJECTED、驳回理由、审核人） |
| `favorite` | 收藏，`(user_id, album_id)` 唯一 |
| `play_history` | 播放历史，`(user_id, track_id)` 唯一，重复播放只更新时间 |

`StatsService` 的 DAU 口径：当日「登录 App / 发乐评 / 新注册」三者的去重并集，不是估数。

## 音频与歌词

`server/uploads/audio/` 里的 36 段 mp3 **不是商业录音**，而是 `tools/make_demo_audio.py` 用纯 Python 加法合成的音频（12 张专辑 × 3 首，22.05kHz MPEG-2 Layer III 64kbps，合计约 23MB）。

合成不是「一个正弦波从头响到尾」：脚本按曲风给不同的音阶、泛音组合、鼓组和速度，六种曲风听感能区分开——

| 曲风 | 音阶 | 主音色 | 鼓组 | 速度 |
|---|---|---|---|---|
| 国风 GUOFENG | 五声（宫商角徵羽） | 古筝拨弦 + 笛声 | 太鼓 + 铃 | 58~82 |
| 摇滚 ROCK | 小调五声 | 锯齿波 | 底鼓/军鼓/踩镲 | 112~138 |
| 民谣 FOLK | 五声 | 拨弦 | 稀疏 | 72~94 |
| 流行 POP | 五声 | 柔波 | 标准流行型 | 96~118 |
| 电子 ELEC | 小调 | 方波 | 四拍 | 118~136 |
| 爵士 JAZZ | 七声 | 柔波 | 摇摆 | 78~104 |

每首还有：拨弦音高先高后落的「glide」、长音叠高八度加花、三条梳状延迟做的简易混响、3 秒淡出。这样做的原因和取舍：

- 静态资源支持 `Range` 请求，拖动进度条才正常（返回 206）；
- 每首都有 LRC 歌词（国风 4 张的歌词按专辑意象单独写），App 端 `LyricParser` 支持一行多个时间标签，播放页逐行滚动高亮、点击跳转；
- `track.source_credit` 与 `license` 字段预留了 CC 曲库的署名与协议位。

**要换成真人演唱的中文歌，只能走有授权的来源**：自己或朋友录的、购买的商用授权曲库、或企业资质的音乐平台开放接口。商业平台的音频是加密格式且受版权保护，采集分发属于侵权，本项目不做。拿到有版权的 mp3 后，在后台「专辑管理 → 曲目 → 新增曲目」里上传即可，不用改代码也不用重启。

**没有准确 LRC 怎么办**：手敲 `[00:12.00]` 是靠肉眼估时间，误差常在 2~5 秒，App 端就会「词对不上」。曲目编辑里的「边听边打轴」是给这个场景准备的：把歌词一句一行贴进去 → 播放 → 听到某句开口点一下（或按回车），时间取的是 `audio.currentTime`，即音频真实播放位置，不存在估算误差。空格播放/暂停、退格撤销、点左侧时间可跳回去重听；打完整首点「生成 LRC 并回填」，再保存曲目即可。

## App 功能

- **引导与登录**：首次安装 3 页引导；登录 / 注册胶囊切换，支持注册后直接登录。
- **发现**：顶栏搜索常驻；每日推荐、歌单、排行榜、电台、新碟五个入口均可用（共用列表页，支持曲风筛选与滚动翻页）。
- **播放**：黑胶唱片随播放旋转（含扫光与固定反光）、圆点进度条可拖动、歌词滚动高亮、底部滑出播放列表、迷你播放条。
- **我的**：头像可从相册上传（自动纠正 EXIF 方向、压到 512px 再传）、收藏 / 乐评 / 最近播放三格真实统计、下拉刷新、退出登录二次确认。
- **下拉刷新**：发现、搜索、我的、收藏、最近播放、我的乐评、专辑详情。

## 构建与版本

```bash
# 后端打包
cd server && DB_PASSWORD=123456 ./mvnw.cmd -s .mvn/settings-aliyun.xml -o package

# 后台前端（先类型检查再构建）
cd admin-web && npx vue-tsc -b --noEmit && npx vite build

# App（项目无 gradle wrapper，用本机 Gradle）
cd android && D:/gradle-8.9/bin/gradle assembleDebug --offline
# 产物：android/app/build/outputs/apk/debug/app-debug.apk
```

版本号规则：**每次改动都要升**，`versionCode` 必增；`versionName` 修复末位、功能中位、不兼容首位递增（0.5.0 → 0.5.1 → 0.6.0）。

## 部署到公网

后端是 Spring Boot + MySQL，必须跑在一台常驻机器上，所以公网访问的做法是：

```
手机/浏览器 → https://xxx.trycloudflare.com  (Cloudflare 隧道)
                 └─ 本机 127.0.0.1:8787  tools/serve-public.mjs
                        ├─ 静态文件 → admin-web/dist
                        └─ /api、/uploads → 127.0.0.1:8080（Spring Boot）
```

### 一条命令发布（推荐）

前置：`start-server.bat` 已把后端跑起来，且 `admin-web` 执行过 `npm run build`。

双击 **`start-public.bat`**，窗口会打印一个 `https://xxxx.trycloudflare.com`。
浏览器打开它就是管理后台，账号 `admin / admin123`。页面和接口同一个域名，不存在跨域。

它内部做三件事：起 `tools/serve-public.mjs`（单端口同时发静态文件 + 反代接口）、
起 cloudflared 隧道、从 metrics 接口读出公网地址。

**限制**：这个窗口关掉、或电脑睡眠，外网立刻打不开；地址每次重启都会变。
要固定地址需要自有域名 + 具名隧道。

### 只把接口暴露出去

只需要给 App 用接口、不关心后台页面时，用 **`start-tunnel.bat`** 直接把本机 8080 映射成公网地址即可。

### Cloudflare Workers（可选，未完成）

仓库里已备好一套「边缘反代」的实现，但**线上还没跑通**：

| 位置 | 文件 | 作用 |
|---|---|---|
| `admin-web/` | `wrangler.jsonc` | 静态目录 `./dist`、入口 `worker/edge.js`、变量 `BACKEND_ORIGIN` |
| `admin-web/worker/` | `edge.js` | `/api`、`/uploads` 转给隧道，其余交给静态资源 |
| `admin-web/` | `dist/` | 已提交的构建产物，使构建命令为空时也能部署 |

未完成的原因不在代码：这个 Worker 由 Git 集成创建，构建命令为空、且连接时锁定的根目录不是 `admin-web`，
线上至今仍在发 `index.html` 原文（请求 `/src/main.ts` 会被当成 `video/mp2t` 返回，页面白屏、`/api` 404）。
要修好需要在 Workers 构建配置里把 Root directory 改成 `admin-web`、构建命令填 `npm ci && npm run build`，
但重建后的构建在后台长时间卡在「正在进行」，尚未验证通过。

## 已知边界

- **曲库为合成音轨**：能听、能拖、有歌词，但不是版权音乐。
- **无推送**：乐评审核通过后 App 不会收到通知，需手动刷新。
- **无社交**：未做关注、歌单创建、乐评点赞与回复。
- **token 无刷新**：12 小时过期，过期后需重新登录。
- **权限仅登录校验**：拦截器验证 token，未做「审核员不能删专辑」这类接口级 RBAC。
- **上传落本地磁盘**：`server/uploads/` 未接对象存储，换机器需一并迁移。
- **部分封面仍为渐变**：`album.cover_grad` 存 CSS 渐变字符串，后台可上传真实封面写入 `cover_url`。
- **Windows 脚本编码**：`.bat` 必须存为 GBK + CRLF，改成 UTF-8 会让 cmd 按 GBK 解析出现乱码与断行。

## 排障

| 现象 | 处理 |
|------|------|
| 启动后端报 8080 被占用 | 双击 `stop-server.bat`，或直接看是不是已经启动过 |
| `mvnw` 下载依赖极慢 / 卡住 | 必须带 `-s .mvn/settings-aliyun.xml`，并加 `-o` 走本地仓库 |
| 手机 App 显示「加载失败」 | 先按上面「手机连不上后端时」三步排查 |
| 后台登录返回「账号或密码错误」 | 后台走 `/api/auth/login`，App 走 `/api/app/auth/login`，两个 token 互不通用，别拿 App 账号登后台 |
| App 用一段时间后需要重新登录 | token 12 小时过期，属正常，重新登录即可 |
