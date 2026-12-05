// fetch 封装：统一带 X-Requested-With 与 CSRF 头，统一解析 {ok, data, msg}
import { contextPath, csrfToken } from './dom.js';

/** 业务失败或网络失败；message 可直接展示给用户 */
export class RequestError extends Error {
  constructor(message, status = 0) {
    super(message);
    this.name = 'RequestError';
    this.status = status;
  }
}

async function request(url, { method = 'GET', body, headers = {}, signal } = {}) {
  const finalHeaders = {
    Accept: 'application/json',
    'X-Requested-With': 'fetch',
    ...headers,
  };
  if (method !== 'GET') finalHeaders['X-CSRF-Token'] = csrfToken();

  let response;
  try {
    response = await fetch(url, { method, body, headers: finalHeaders, credentials: 'same-origin', signal });
  } catch (err) {
    if (err?.name === 'AbortError') throw err; // 调用方主动取消，原样抛出
    throw new RequestError('网络连接失败，请检查网络后重试');
  }

  // 会话过期：回到登录页
  if (response.status === 401) {
    window.location.assign(`${contextPath()}/login`);
    throw new RequestError('登录已过期，请重新登录', 401);
  }

  let payload = null;
  try {
    payload = await response.json();
  } catch {
    // 非 JSON 响应（如代理错误页）
  }

  if (!payload) throw new RequestError(`请求失败（HTTP ${response.status}）`, response.status);
  if (!payload.ok) throw new RequestError(payload.msg || `请求失败（HTTP ${response.status}）`, response.status);
  return payload.data;
}

/** 把对象拼成查询串；数组值重复同名参数（empNos=1&empNos=2） */
export function toQuery(params = {}) {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === null || value === undefined || value === '') continue;
    if (Array.isArray(value)) value.forEach((v) => search.append(key, v));
    else search.append(key, value);
  }
  const text = search.toString();
  return text ? `?${text}` : '';
}

/** GET JSON，返回 data；可传 { signal } 取消过期请求 */
export function getJson(url, params, { signal } = {}) {
  return request(url + toQuery(params), { signal });
}

/**
 * POST 表单（application/x-www-form-urlencoded），返回 data。
 * 第二个参数可以是 <form>、FormData 或普通对象。
 */
export function postForm(url, data) {
  let body;
  if (data instanceof HTMLFormElement) body = new URLSearchParams(new FormData(data));
  else if (data instanceof FormData) body = new URLSearchParams(data);
  else body = new URLSearchParams(data ?? {});
  return request(url, {
    method: 'POST',
    body,
    headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
  });
}
