import { z } from 'zod'
import { env } from '../utils/env'
import { parseFieldErrors } from '../utils/errors'
import { saveAuth } from '../utils/storage'
import { clearSession } from '../utils/session'

export type RequestOptions<T> = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  query?: Record<string, string | number | boolean | undefined | null>
  body?: unknown
  schema?: z.ZodType<T>
  auth?: boolean
}

export class ApiError extends Error {
  code: number | string
  httpStatus?: number
  fieldErrors?: Record<string, string>

  constructor(message: string, code: number | string, httpStatus?: number, fieldErrors?: Record<string, string>) {
    super(message)
    this.code = code
    this.httpStatus = httpStatus
    this.fieldErrors = fieldErrors
  }
}

const buildUrl = (path: string, query?: RequestOptions<unknown>['query']) => {
  const base = env.apiBaseUrl ? env.apiBaseUrl.replace(/\/$/, '') : ''
  const url = new URL(base + path, window.location.origin)
  if (query) {
    Object.entries(query).forEach(([key, value]) => {
      if (value === undefined || value === null || value === '') return
      url.searchParams.set(key, String(value))
    })
  }
  return url.toString()
}

const parseJsonSafely = (text: string) => {
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

const shouldAuthReset = (code?: number | string) => {
  return code === 41007 || code === 41008
}

export class ApiClient {
  async request<T>(path: string, options: RequestOptions<T> = {}): Promise<T> {
    const { method = 'GET', query, body, schema, auth = true } = options
    const headers: Record<string, string> = { Accept: 'application/json' }
    const token = auth ? window.sessionStorage.getItem('fsrs.token') || window.localStorage.getItem('fsrs.token') : null

    if (token) {
      headers.Authorization = `Bearer ${token}`
    }

    let payload: BodyInit | undefined
    if (body !== undefined && body !== null) {
      if (body instanceof FormData || body instanceof Blob) {
        payload = body
      } else {
        headers['Content-Type'] = 'application/json'
        payload = JSON.stringify(body)
      }
    }

    const url = buildUrl(path, query)
    let response: Response
    try {
      response = await fetch(url, { method, headers, body: payload })
    } catch (err) {
      throw new ApiError('网络异常，请检查连接。', 'NETWORK_ERROR')
    }

    const text = await response.text()
    const json = text ? parseJsonSafely(text) : null
    if (!json || typeof json !== 'object') {
      throw new ApiError('响应格式错误，请联系管理员。', 'UNKNOWN_RESPONSE', response.status)
    }

    const envelopeSchema = z.object({
      code: z.number(),
      message: z.string(),
      data: z.unknown().nullable()
    })
    const envelope = envelopeSchema.safeParse(json)
    if (!envelope.success) {
      throw new ApiError('响应结构异常，请稍后重试。', 'UNKNOWN_RESPONSE', response.status)
    }

    const { code, message, data } = envelope.data
    if (code !== 0) {
      const fieldErrors = code === 40001 ? parseFieldErrors(message) : undefined
      if (response.status === 401 || response.status === 403 || shouldAuthReset(code)) {
        void clearSession({ redirectHome: true })
      }
      throw new ApiError(message || '请求失败', code, response.status, fieldErrors)
    }

    if (!schema) {
      return data as T
    }
    const parsed = schema.safeParse(data)
    if (!parsed.success) {
      throw new ApiError('响应数据校验失败，请联系管理员。', 'INVALID_RESPONSE', response.status)
    }
    return parsed.data
  }

  async download(path: string, options: RequestOptions<Blob> = {}): Promise<Blob> {
    const { method = 'GET', query, auth = true } = options
    const headers: Record<string, string> = {}
    const token = auth ? window.sessionStorage.getItem('fsrs.token') || window.localStorage.getItem('fsrs.token') : null
    if (token) headers.Authorization = `Bearer ${token}`
    const url = buildUrl(path, query)
    const response = await fetch(url, { method, headers })
    if (response.status === 401 || response.status === 403) {
      void clearSession({ redirectHome: true })
    }
    if (!response.ok) {
      throw new ApiError('下载失败，请稍后重试。', response.status)
    }
    return response.blob()
  }
}

export const apiClient = new ApiClient()

export const persistToken = (token: string, remember: boolean) => {
  saveAuth(token, remember)
}
