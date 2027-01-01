export class RequestError extends Error {
  constructor(public status: number, message: string) {
    super(message)
  }
}

export async function request<T = void>(path: string, method = 'GET', csrf?: string, data?: unknown): Promise<T> {
  const headers = new Headers()
  if (csrf) headers.set('X-CSRF-TOKEN', csrf)
  let body: BodyInit | undefined
  if (data instanceof URLSearchParams) body = data
  else if (data !== undefined) {
    body = JSON.stringify(data)
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetch('/api' + path, { method, headers, body, credentials: 'same-origin', cache: 'no-store' })
  const text = await response.text()
  let parsed: unknown
  if (text) {
    try { parsed = JSON.parse(text) }
    catch { throw new RequestError(response.status, '服务器回应异常，请稍后再试') }
  }
  if (!response.ok) {
    const reason = response.status === 401 ? '登录已过期，请重新登录'
      : response.status === 403 ? '操作未获授权，请刷新页面后再试' : '操作失败，请稍后再试'
    const detail = parsed && typeof parsed === 'object' && 'message' in parsed ? parsed.message : undefined
    throw new RequestError(response.status, typeof detail === 'string' ? detail : reason)
  }
  return parsed as T
}
