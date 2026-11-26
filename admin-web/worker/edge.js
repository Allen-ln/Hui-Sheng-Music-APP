/**
 * 回声音乐 · 边缘 Worker
 *
 * 只做两件事：
 *   1. /api/* 与 /uploads/* 反向代理到本机后端（地址来自环境变量 BACKEND_ORIGIN，是 Cloudflare 隧道域名）
 *   2. 其余请求交给静态资源（admin-web/dist 里的构建产物）
 *
 * 为什么不在前端写死后端地址：隧道是临时域名，换一次就要重新构建前端。
 * 放在 Worker 变量里，地址变了只改变量 + 重新部署，前端代码一行都不用动。
 *
 * 为什么可以直接用相对路径 /api：经 Worker 反代后前后端同源，浏览器不会再触发跨域，
 * 后端的 CORS 配置也就不重要了。
 */

const PROXY_PREFIXES = ['/api/', '/uploads/'];

function isProxyPath(pathname) {
  return PROXY_PREFIXES.some(
    (prefix) => pathname === prefix.slice(0, -1) || pathname.startsWith(prefix),
  );
}

function fail(status, message) {
  return new Response(JSON.stringify({ code: status, message }), {
    status,
    headers: { 'content-type': 'application/json; charset=utf-8' },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (!isProxyPath(url.pathname)) {
      return env.ASSETS.fetch(request);
    }

    const origin = String(env.BACKEND_ORIGIN || '').trim().replace(/\/+$/, '');
    if (!origin) {
      return fail(503, '后端地址未配置：请在 Worker 的环境变量里设置 BACKEND_ORIGIN');
    }

    // 用原请求构造，method / body / 各类头（含 Authorization）自动带过去；
    // Host 是禁止改写的头，fetch 会按目标地址自动重算，不用手动处理。
    let upstream;
    try {
      upstream = await fetch(new Request(origin + url.pathname + url.search, request), {
        redirect: 'manual',
      });
    } catch (err) {
      return fail(502, `连不上本机后端，隧道可能已断开：${err && err.message ? err.message : err}`);
    }

    // 204 / 304 不允许带 body，否则构造 Response 会抛错
    const noBody = upstream.status === 204 || upstream.status === 304;

    // 头原样透传：音频拖动进度条依赖 206 与 Content-Range，不能被改写
    return new Response(noBody ? null : upstream.body, {
      status: upstream.status,
      statusText: upstream.statusText,
      headers: upstream.headers,
    });
  },
};
