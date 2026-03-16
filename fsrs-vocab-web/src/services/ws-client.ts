import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { env } from '../utils/env'
import { actions } from '../state/actions'
import { appStore } from '../state/store'
import {
  zDashboardStatePayload,
  zHeatmapFullPayload,
  zHeatmapPointPatchPayload,
  zStudyGradeResp,
  zStudyGroupResp,
  zUserSettingsResp,
  zWordbookSwitchedPayload,
  zWsAckPayload,
  zWsEnvelope,
  zWsErrorPayload
} from '../schemas'
import { getErrorInfo } from '../utils/errors'
import type { HeatmapPointPatchPayload, StudyGradeReq, TodayStatsResp, WsEnvelope } from '../types'

type PendingRequest = {
  resolve: (value: unknown) => void
  reject: (reason?: unknown) => void
  timeoutId: number
  type: string
}

const DEFAULT_FORCE_XHR = (import.meta.env.VITE_WS_FORCE_XHR || '').toString() === '1'
const MAX_WEBSOCKET_FAILURES_BEFORE_XHR = 3
const NON_DEGRADING_CLOSE_CODES = new Set([1000, 1001])

class WsClient {
  private client: Client | null = null
  private token: string | null = null
  private reconnectAttempts = 0
  private reconnectTimer: number | null = null
  private pendingRequests = new Map<string, PendingRequest>()
  private visibilityHandlerBound = false
  private syncTimer: number | null = null
  private ready = false
  private readyPromise: Promise<boolean> | null = null
  private readyResolve: ((value: boolean) => void) | null = null
  private forceXhr = DEFAULT_FORCE_XHR
  private autoDowngraded = false
  private consecutiveSocketFailures = 0
  private pendingDowngradeNotice = false

  private scheduleDashboardSync(delayMs = 0) {
    if (!this.isConnected()) return
    const doSync = () => void this.sendDashboardSync().catch((e) => console.warn('[WS] DASHBOARD_SYNC fallback failed:', e))
    if (delayMs > 0) {
      window.setTimeout(doSync, delayMs)
    } else {
      doSync()
    }
  }

  private applyTodayPatch(patch: HeatmapPointPatchPayload) {
    const current = appStore.getState().study.today
    const statDate = patch.statDate ?? current?.statDate
    if (!statDate) return

    const nextToday: TodayStatsResp = {
      statDate,
      newDone: patch.newDone ?? current?.newDone ?? 0,
      reviewDone: patch.reviewDone ?? current?.reviewDone ?? 0,
      againCount: patch.againCount ?? current?.againCount ?? 0,
      hardCount: patch.hardCount ?? current?.hardCount ?? 0,
      goodCount: patch.goodCount ?? current?.goodCount ?? 0,
      easyCount: patch.easyCount ?? current?.easyCount ?? 0
    }
    actions.setToday(nextToday)
  }
  private debugEnabled = (import.meta.env.VITE_WS_DEBUG || '').toString() === '1'

  isConnected() {
    return !!this.client?.connected
  }

  async connect(token: string, options: { force?: boolean } = {}) {
    this.token = token
    if (this.client?.connected) {
      return
    }
    if (this.client?.active && !this.client.connected && !options.force) {
      return
    }
    if (this.client?.active && !this.client.connected && options.force) {
      try {
        await this.client.deactivate()
      } catch {
        // ignore deactivation errors
      }
      this.client = null
    }
    const url = this.buildWsUrl(token)
    const connectHeaders: Record<string, string> = {}
    if (token) {
      connectHeaders.Authorization = `Bearer ${token}`
      connectHeaders.token = token
    }
    const sockjsOptions = this.forceXhr
      ? { transports: ['xhr-streaming', 'xhr-polling'] }
      : undefined
    this.resetReady()
    this.client = new Client({
      webSocketFactory: () => new SockJS(url, undefined, sockjsOptions),
      connectHeaders,
      reconnectDelay: 0,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: (msg) => this.debugLog(msg),
      onConnect: () => {
        const downgradedFallbackConnected = this.forceXhr && this.autoDowngraded && this.pendingDowngradeNotice
        this.reconnectAttempts = 0
        this.consecutiveSocketFailures = 0
        actions.setWsConnected(true)
        this.subscribe()
        this.markReady()
        this.schedulePostConnectSync()
        if (downgradedFallbackConnected) {
          this.pendingDowngradeNotice = false
          actions.addToast('WebSocket 连续重试失败，已切换为轮询模式', 'warn', 4200)
        }
      },
      onDisconnect: () => {
        actions.setWsConnected(false)
        this.ready = false
      },
      onStompError: (frame) => {
        actions.setWsConnected(false, 'STOMP_ERROR')
        this.debugWarn(`STOMP error: ${frame.headers['message'] || 'unknown'}`)
        this.ready = false
        this.scheduleReconnect()
      },
      onWebSocketError: () => {
        actions.setWsConnected(false, 'SOCKET_ERROR')
        this.debugWarn('WebSocket error')
        this.ready = false
        this.maybeDowngradeTransport('SOCKET_ERROR')
        this.scheduleReconnect()
      },
      onWebSocketClose: (evt) => {
        actions.setWsConnected(false, 'SOCKET_CLOSE')
        this.debugWarn(`WebSocket closed: code=${evt.code} reason=${evt.reason || ''}`)
        this.ready = false
        this.maybeDowngradeTransport('SOCKET_CLOSE', evt.code)
        this.scheduleReconnect()
      }
    })
    this.client.activate()
    if (!this.visibilityHandlerBound) {
      document.addEventListener('visibilitychange', this.handleVisibilityChange)
      this.visibilityHandlerBound = true
    }
  }

  private handleVisibilityChange = () => {
    if (document.visibilityState === 'visible' && !this.isConnected()) {
      this.scheduleReconnect(true)
    }
  }

  private schedulePostConnectSync() {
    if (!this.token) return
    if (this.syncTimer) {
      window.clearTimeout(this.syncTimer)
    }
    // 等待订阅建立，避免 ACK 在订阅前到达而丢失（SockJS/多会话下需给服务端足够时间处理 SUBSCRIBE）
    this.syncTimer = window.setTimeout(() => {
      this.syncTimer = null
      if (!this.isConnected()) return
      void this.sendDashboardSync().catch(() => {})
      void this.sendSettingsSync().catch(() => {})
    }, 400)
  }

  private resetReady() {
    this.ready = false
    this.readyPromise = new Promise<boolean>((resolve) => {
      this.readyResolve = resolve
    })
  }

  private markReady() {
    this.ready = true
    if (this.readyResolve) {
      this.readyResolve(true)
      this.readyResolve = null
    }
  }

  private async waitForReady(timeoutMs = 1500) {
    if (this.ready) return true
    if (!this.readyPromise) {
      this.resetReady()
    }
    const readyPromise = this.readyPromise!
    const timeout = new Promise<boolean>((resolve) => {
      window.setTimeout(() => resolve(false), timeoutMs)
    })
    const result = await Promise.race([readyPromise, timeout])
    return result === true
  }

  async ensureConnected(token?: string, timeoutMs = 4000) {
    if (this.isConnected()) return true
    const useToken = token ?? this.token
    if (!useToken) return false
    void this.connect(useToken)
    return this.waitForConnected(timeoutMs)
  }

  async resetSession() {
    this.token = null
    this.reconnectAttempts = 0
    this.forceXhr = DEFAULT_FORCE_XHR
    this.autoDowngraded = false
    this.consecutiveSocketFailures = 0
    this.pendingDowngradeNotice = false

    if (this.reconnectTimer) {
      window.clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }

    if (this.syncTimer) {
      window.clearTimeout(this.syncTimer)
      this.syncTimer = null
    }

    for (const pending of this.pendingRequests.values()) {
      window.clearTimeout(pending.timeoutId)
      pending.reject(new Error('WS_SESSION_RESET'))
    }
    this.pendingRequests.clear()

    if (this.visibilityHandlerBound) {
      document.removeEventListener('visibilitychange', this.handleVisibilityChange)
      this.visibilityHandlerBound = false
    }

    this.ready = false
    if (this.readyResolve) {
      this.readyResolve(false)
      this.readyResolve = null
    }
    this.readyPromise = null

    const currentClient = this.client
    this.client = null
    if (currentClient) {
      try {
        await currentClient.deactivate()
      } catch {
        // ignore deactivation errors
      }
    }

    actions.setWsConnected(false)
  }

  private waitForConnected(timeoutMs: number) {
    if (this.isConnected()) return Promise.resolve(true)
    return new Promise<boolean>((resolve) => {
      const startedAt = Date.now()
      const timer = window.setInterval(() => {
        if (this.isConnected()) {
          window.clearInterval(timer)
          resolve(true)
          return
        }
        if (Date.now() - startedAt >= timeoutMs) {
          window.clearInterval(timer)
          resolve(false)
        }
      }, 200)
    })
  }

  private buildWsUrl(token: string) {
    const base = env.wsUrl ? env.wsUrl.replace(/\/$/, '') : '/ws'
    if (!token) return base
    if (env.wsUrl && env.wsUrl.includes('token=')) return base
    const useQuery = (import.meta.env.VITE_WS_QUERY_TOKEN || '').toString() === '1'
    if (!useQuery) return base
    const url = new URL(base, window.location.origin)
    url.searchParams.set('token', token)
    return url.toString()
  }

  private subscribe() {
    this.client?.subscribe('/user/queue/events', (msg) => this.handleMessage(msg.body))
    this.client?.subscribe('/user/queue/reply', (msg) => this.handleMessage(msg.body))
  }

  private scheduleReconnect(force = false) {
    if (!force && this.reconnectTimer) return
    if (!this.token) return
    if (this.reconnectTimer) {
      window.clearTimeout(this.reconnectTimer)
    }
    const attempt = Math.min(this.reconnectAttempts, 6)
    const baseDelay = 1000 * Math.pow(2, attempt)
    const jitter = Math.random() * 400
    const delay = Math.min(30000, baseDelay + jitter)
    this.reconnectAttempts += 1
    this.reconnectTimer = window.setTimeout(() => {
      this.reconnectTimer = null
      void this.connect(this.token!, { force: true })
    }, delay)
  }

  private maybeDowngradeTransport(reason: 'SOCKET_ERROR' | 'SOCKET_CLOSE', closeCode?: number) {
    if (this.forceXhr || this.isConnected()) return
    if (reason === 'SOCKET_CLOSE' && closeCode != null && NON_DEGRADING_CLOSE_CODES.has(closeCode)) {
      return
    }

    this.consecutiveSocketFailures += 1
    const retriesLeft = MAX_WEBSOCKET_FAILURES_BEFORE_XHR - this.consecutiveSocketFailures
    if (retriesLeft > 0) {
      this.debugWarn(`WebSocket transport retry scheduled: reason=${reason}, retriesLeft=${retriesLeft}`)
      return
    }

    this.forceXhr = true
    this.autoDowngraded = true
    this.pendingDowngradeNotice = true
    this.debugWarn(`WebSocket transport fallback activated after repeated ${reason.toLowerCase()} failures`)
  }

  private debugLog(msg: string) {
    if (!this.debugEnabled) return
    const sanitized = msg
      .replace(/(Authorization: Bearer )[^\n]+/gi, '$1***')
      .replace(/(token:)[^\n]+/gi, '$1***')
      .replace(/(token=)[^&\s]+/gi, '$1***')
    console.info('[WS]', sanitized)
  }

  private debugWarn(msg: string) {
    if (!this.debugEnabled) return
    console.warn('[WS]', msg)
  }

  private handleMessage(body: string) {
    if (this.debugEnabled && body) {
      console.info('[WS] <<< RECV', body.length > 200 ? body.substring(0, 200) + '...' : body)
    }
    const parsed = (() => {
      try {
        return JSON.parse(body)
      } catch (e) {
        console.error('[WS] JSON parse failed:', e, 'body:', body?.substring?.(0, 300))
        return null
      }
    })()
    const envelope = zWsEnvelope.safeParse(parsed)
    if (!envelope.success) {
      console.error('[WS] envelope parse failed:', envelope.error.flatten(), 'body:', body?.substring?.(0, 300))
      return
    }
    const { type, requestId, payload } = envelope.data

    if (type === 'ACK') {
      const ack = zWsAckPayload.safeParse(payload)
      if (!ack.success) {
        console.error('[WS] ACK payload parse failed:', ack.error.flatten(), 'payload:', payload)
        return
      }
      if (requestId) {
        const pending = this.pendingRequests.get(requestId)
        const cmd = ack.data?.command
        const rawData = ack.data?.data
        this.resolvePending(requestId, ack.data)

        // 仅对 study 相关 ACK 的 data 当作 study group 解析
        const isStudyAck =
          cmd === 'STUDY_START_NEW' ||
          cmd === 'STUDY_START_REVIEW' ||
          cmd === 'STUDY_SYNC' ||
          pending?.type === 'STUDY_GRADE'
        const studyData =
          isStudyAck && rawData != null ? zStudyGroupResp.safeParse(rawData) : null
        if (studyData?.success) {
          const g = studyData.data
          if (this.debugEnabled) console.info('[WS] setStudyGroup', cmd, 'nextItem=', g?.nextItem?.word ?? null, 'doneCount=', g?.doneCount, 'totalCount=', g?.totalCount)
          actions.setStudyGroup(g)
          actions.setSettingsLocked(g.status === 'IN_PROGRESS')
        } else if (isStudyAck && rawData == null) {
          // 仅当明确表示「无进行中批次」的命令才清空；STUDY_GRADE 的 ACK 通常无 data，不能清空 group
          if (cmd === 'STUDY_SYNC') {
            actions.setStudyGroup(null)
            actions.setSettingsLocked(false)
          } else if (cmd === 'STUDY_GRADE' && this.isConnected()) {
            window.setTimeout(() => void this.sendStudySync().catch((e) => console.warn('[WS] STUDY_SYNC after GRADE failed:', e)), 200)
          }
        } else if (isStudyAck) {
          if (rawData != null) {
            console.warn('[WS] ACK study data parse failed, command=', cmd, 'error=', studyData?.error?.flatten?.(), 'payload=', rawData)
          }
          const needSync =
            cmd !== 'STUDY_SYNC' &&
            (pending?.type === 'STUDY_GRADE' ||
              cmd === 'STUDY_START_NEW' ||
              cmd === 'STUDY_START_REVIEW')
          if (needSync && this.isConnected()) {
            const delayMs = pending?.type === 'STUDY_GRADE' ? 200 : 0
            const doSync = () => void this.sendStudySync().catch((e) => console.warn('[WS] STUDY_SYNC fallback failed:', e))
            if (delayMs > 0) {
              window.setTimeout(doSync, delayMs)
            } else {
              doSync()
            }
          }
        }

        // SETTINGS_SYNC / SETTINGS_UPDATE 的 ACK data 当作 settings 解析并更新
        if ((cmd === 'SETTINGS_SYNC' || cmd === 'SETTINGS_UPDATE') && rawData != null) {
          const settingsResult = zUserSettingsResp.safeParse(rawData)
          if (settingsResult.success) {
            actions.setSettings(settingsResult.data)
          }
        }

        const needDashboardSync =
          cmd !== 'DASHBOARD_SYNC' &&
          (pending?.type === 'STUDY_GRADE' ||
            cmd === 'STUDY_START_NEW' ||
            cmd === 'STUDY_START_REVIEW' ||
            cmd === 'WORDBOOK_SWITCH')
        if (needDashboardSync) {
          const delayMs = pending?.type === 'STUDY_GRADE' ? 260 : 80
          this.scheduleDashboardSync(delayMs)
        }
      }
      return
    }

    if (type === 'ERROR') {
      const error = zWsErrorPayload.safeParse(payload)
      if (error.success) {
        const pending = requestId ? this.pendingRequests.get(requestId) : null
        if (requestId) {
          this.rejectPending(requestId, error.data)
        }
        // 无进行中批次时清空 group，避免学习页继续发请求导致 43006 循环
        if (String(error.data.errorCode) === '43006') {
          actions.setStudyGroup(null)
          actions.setSettingsLocked(false)
        }
        // 学新词时 43003（必须先复习）、复习时 43005（没有到期复习）由首页 catch 统一提示，此处不再 toast，避免重复
        const isStartNewReviewRequired =
          String(error.data.errorCode) === '43003' && pending?.type === 'STUDY_START_NEW'
        const isStartNewNoWords =
          String(error.data.errorCode) === '43004' && pending?.type === 'STUDY_START_NEW'
        const isStartReviewNoDue =
          String(error.data.errorCode) === '43005' && pending?.type === 'STUDY_START_REVIEW'
        if (!isStartNewReviewRequired && !isStartNewNoWords && !isStartReviewNoDue) {
          const info = getErrorInfo(error.data.errorCode, error.data.message)
          const toastText = info.title && info.title !== info.message ? `${info.title}：${info.message}` : info.message
          actions.addToast(toastText, 'error', 4200)
        }
      } else {
        console.error('[WS] ERROR payload parse failed:', payload)
      }
      return
    }

    if (type === 'STUDY_STATE') {
      if (payload == null) {
        actions.setStudyGroup(null)
        actions.setSettingsLocked(false)
      } else {
        const result = zStudyGroupResp.safeParse(payload)
        if (result.success) {
          actions.setStudyGroup(result.data)
          actions.setSettingsLocked(result.data.status === 'IN_PROGRESS')
        } else {
          console.error('[WS] STUDY_STATE payload parse failed:', result.error.flatten(), 'payload:', payload)
        }
      }
    }
    if (type === 'STUDY_GRADE_RESULT') {
      const result = zStudyGradeResp.safeParse(payload)
      if (result.success) {
        actions.setLastGrade(result.data)
      } else {
        console.error('[WS] STUDY_GRADE_RESULT payload parse failed:', result.error.flatten(), 'payload:', payload)
      }
    }
    if (type === 'DASHBOARD_STATE') {
      const result = zDashboardStatePayload.safeParse(payload)
      if (result.success) {
        actions.setSummary(result.data.summary)
        actions.setToday(result.data.today)
      } else {
        console.error('[WS] DASHBOARD_STATE payload parse failed:', result.error.flatten(), 'payload:', payload)
      }
    }
    if (type === 'HEATMAP_FULL') {
      const result = zHeatmapFullPayload.safeParse(payload)
      if (result.success) {
        actions.setHeatmap(result.data.points, result.data.days)
      }
    }
    if (type === 'HEATMAP_POINT_PATCH') {
      const result = zHeatmapPointPatchPayload.safeParse(payload)
      if (result.success && result.data.statDate) {
        this.applyTodayPatch(result.data)
        const state = appStore.getState().study
        const existing = state.heatmap.filter((p) => p.statDate !== result.data.statDate)
        existing.push({
          statDate: result.data.statDate,
          newDone: result.data.newDone ?? 0,
          reviewDone: result.data.reviewDone ?? 0,
          totalDone: result.data.totalDone ?? 0
        })
        actions.setHeatmap(existing, state.heatmapDays)
      }
    }
    if (type === 'SETTINGS_UPDATED') {
      const result = zUserSettingsResp.safeParse(payload)
      if (result.success) {
        actions.setSettings(result.data)
      }
    }
    if (type === 'WORDBOOK_SWITCHED') {
      const result = zWordbookSwitchedPayload.safeParse(payload)
      if (result.success) {
        actions.setCurrentWordbook(result.data.wordbookId)
      }
    }
  }

  private resolvePending(requestId: string, data?: unknown) {
    const pending = this.pendingRequests.get(requestId)
    if (!pending) return
    window.clearTimeout(pending.timeoutId)
    pending.resolve(data)
    this.pendingRequests.delete(requestId)
  }

  private rejectPending(requestId: string, err?: unknown) {
    const pending = this.pendingRequests.get(requestId)
    if (!pending) return
    window.clearTimeout(pending.timeoutId)
    pending.reject(err)
    this.pendingRequests.delete(requestId)
  }

  private async publish<T>(envelope: WsEnvelope<T>) {
    if (!this.client || !this.client.connected) {
      throw new Error('WS_NOT_CONNECTED')
    }
    const ok = await this.waitForReady()
    if (!ok) {
      throw new Error('WS_NOT_READY')
    }
    this.client.publish({
      destination: '/app/command',
      body: JSON.stringify(envelope),
      headers: { 'content-type': 'application/json' }
    })
  }

  async sendCommand<T>(type: string, payload?: T, timeoutMs = 12000) {
    const requestId = crypto.randomUUID()
    const envelope: WsEnvelope<T> = {
      type,
      requestId,
      ts: Date.now(),
      payload
    }
    await this.publish(envelope)
    return new Promise((resolve, reject) => {
      const timeoutId = window.setTimeout(() => {
        this.pendingRequests.delete(requestId)
        this.debugWarn(`WS_TIMEOUT: type=${type} requestId=${requestId}`)
        reject(new Error('WS_TIMEOUT'))
      }, timeoutMs)
      this.pendingRequests.set(requestId, { resolve, reject, timeoutId, type })
    })
  }

  async sendStudyStart(type: 'STUDY_START_NEW' | 'STUDY_START_REVIEW') {
    return this.sendCommand(type)
  }

  /**
   * 同步当前学习组状态；按 store 中的 groupType/mode 拉取对应类型组（学新词/复习互不干扰）。
   * 不传参时从 store 读取当前 group?.groupType 或 study.mode。
   */
  sendStudySync(type?: 'NEW' | 'REVIEW' | null): Promise<unknown> {
    const t = type ?? appStore.getState().study.group?.groupType ?? appStore.getState().study.mode
    return this.sendCommand('STUDY_SYNC', t ? { type: t } : undefined)
  }

  async sendStudyGrade(req: Omit<StudyGradeReq, 'requestId'>) {
    const requestId = crypto.randomUUID()
    const payload: StudyGradeReq = { ...req, requestId }
    const envelope: WsEnvelope<StudyGradeReq> = {
      type: 'STUDY_GRADE',
      requestId,
      ts: Date.now(),
      payload
    }
    await this.publish(envelope)
    return new Promise((resolve, reject) => {
      const timeoutId = window.setTimeout(() => {
        this.pendingRequests.delete(requestId)
        this.debugWarn(`WS_TIMEOUT: type=STUDY_GRADE requestId=${requestId}`)
        reject(new Error('WS_TIMEOUT'))
      }, 12000)
      this.pendingRequests.set(requestId, { resolve, reject, timeoutId, type: 'STUDY_GRADE' })
    })
  }

  async sendDashboardSync(days = 365) {
    const wordbookId = appStore.getState().settings.data?.currentWordbookId
    const envelope: WsEnvelope<{ days: number; wordbookId?: number }> = {
      type: 'DASHBOARD_SYNC',
      requestId: crypto.randomUUID(),
      ts: Date.now(),
      payload: { days, wordbookId }
    }
    await this.publish(envelope)
  }

  async sendSettingsSync() {
    return this.sendCommand('SETTINGS_SYNC')
  }

  async sendSettingsUpdate(payload: unknown) {
    return this.sendCommand('SETTINGS_UPDATE', payload)
  }

  async sendWordbookSwitch(wordbookId: number) {
    return this.sendCommand('WORDBOOK_SWITCH', { wordbookId })
  }
}

export const wsClient = new WsClient()
