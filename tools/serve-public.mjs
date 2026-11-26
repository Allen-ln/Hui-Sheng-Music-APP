/**
 * 回声音乐 · 单端口发布服务
 *
 * 一个端口同时干两件事，这样只需要一条 Cloudflare 隧道就能把后台页面和接口一起暴露出去：
 *   1. 静态文件：admin-web/dist 里的构建产物
 *   2. 反向代理：/api/* 与 /uploads/* 转发到本机后端 127.0.0.1:8080
 *
 * 为什么不用 vite dev / vite preview：
 *   dev 是开发态（源码实时编译、跨域代理只在 dev server 里），不适合对外；
 *   这个脚本只依赖 Node 标准库，Node 18 也能跑，Windows 上零额外依赖。
 *
 * 用法：node tools/serve-public.mjs [端口] [后端地址]
 */

import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const DIST = path.resolve(HERE, '..', 'admin-web', 'dist');
const PORT = Number(process.argv[2] || 8787);
const BACKEND = new URL(process.argv[3] || 'http://127.0.0.1:8080');

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.mp3': 'audio/mpeg',
  '.wav': 'audio/wav',
  '.txt': 'text/plain; charset=utf-8',
};

function isProxy(urlPath) {
  return urlPath === '/api' || urlPath.startsWith('/api/')
    || urlPath === '/uploads' || urlPath.startsWith('/uploads/');
}

function proxy(req, res) {
  const opts = {
    hostname: BACKEND.hostname,
    port: BACKEND.port || 80,
    path: req.url,
    method: req.method,
    headers: { ...req.headers, host: BACKEND.host },
  };
  const upstream = http.request(opts, (up) => {
    // 状态码和响应头原样回传：音频拖动进度条依赖 206 与 Content-Range
    res.writeHead(up.statusCode || 502, up.headers);
    up.pipe(res);
  });
  upstream.on('error', (err) => {
    if (res.headersSent) return res.destroy();
    res.writeHead(502, { 'content-type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ code: 502, message: '连不上本机后端：' + err.message }));
  });
  req.pipe(upstream);
}

function serveStatic(req, res, urlPath) {
  let rel = decodeURIComponent(urlPath.split('?')[0]);
  if (rel.endsWith('/')) rel += 'index.html';
  const file = path.join(DIST, path.normalize(rel).replace(/^(\.\.[/\\])+/, ''));

  // 防止路径穿越跑出 dist
  if (!file.startsWith(DIST)) {
    res.writeHead(403).end('Forbidden');
    return;
  }

  fs.stat(file, (err, stat) => {
    if (err || !stat.isFile()) {
      // 前端用的是 hash 路由，正常不会出现这种情况；兜底回首页而不是 404
      if (!path.extname(rel)) return serveStatic(req, res, '/index.html');
      res.writeHead(404, { 'content-type': 'text/plain; charset=utf-8' }).end('Not Found');
      return;
    }
    const ext = path.extname(file).toLowerCase();
    res.writeHead(200, {
      'content-type': MIME[ext] || 'application/octet-stream',
      'content-length': stat.size,
      // 带 hash 的资源可以长缓存，index.html 必须不缓存，否则改了看不到
      'cache-control': rel === '/index.html' ? 'no-cache' : 'public, max-age=31536000',
    });
    fs.createReadStream(file).pipe(res);
  });
}

if (!fs.existsSync(path.join(DIST, 'index.html'))) {
  console.error('[错误] 找不到 admin-web/dist/index.html，请先在 admin-web 目录执行 npm run build');
  process.exit(1);
}

http.createServer((req, res) => {
  const urlPath = req.url || '/';
  if (isProxy(urlPath)) proxy(req, res);
  else serveStatic(req, res, urlPath);
}).listen(PORT, '127.0.0.1', () => {
  console.log('回声音乐发布服务已启动');
  console.log('  本地地址: http://127.0.0.1:' + PORT);
  console.log('  静态目录: ' + DIST);
  console.log('  后端代理: ' + BACKEND.origin + '  (/api/*, /uploads/*)');
});
