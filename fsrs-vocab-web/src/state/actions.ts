import { appStore } from './store'
import type {
  HeatmapPointResp,
  StudyGradeResp,
  StudyGroupResp,
  StudySummaryResp,
  TodayStatsResp,
  UserProfileResp,
  UserSettingsResp,
  WordbookItemResp
} from '../types'
import {
  createDefaultAuthState,
  createDefaultSettingsState,
  createDefaultStudyState,
  createDefaultWordbookState,
  createDefaultWsState
} from './store'

const syncWordbookSelection = (list: WordbookItemResp[], currentId: number | null) =>
  list.map((item) => ({ ...item, current: currentId != null && item.id === currentId }))

export const actions = {
  setAuthToken(token: string | null, remember: boolean) {
    appStore.update('auth', (prev) => ({ ...prev, token, remember }))
  },
  setProfile(profile: UserProfileResp | null) {
    appStore.update('auth', (prev) => ({ ...prev, profile }))
  },
  logout() {
    const currentUi = appStore.getState().ui
    appStore.setState({
      auth: createDefaultAuthState(),
      settings: createDefaultSettingsState(),
      study: createDefaultStudyState(),
      wordbook: createDefaultWordbookState(),
      ws: createDefaultWsState(),
      ui: {
        ...currentUi,
        busy: false,
        modal: null,
        drawer: null,
        routeTransition: null
      }
    })
  },
  setSettings(data: UserSettingsResp | null) {
    appStore.update('settings', (prev) => ({ ...prev, data }))
    if (data?.currentWordbookId != null) {
      appStore.update('wordbook', (prev) => ({
        ...prev,
        currentId: data.currentWordbookId,
        list: syncWordbookSelection(prev.list, data.currentWordbookId)
      }))
    }
  },
  setSettingsLocked(locked: boolean) {
    appStore.update('settings', (prev) => ({ ...prev, locked }))
  },
  setWordbooks(list: WordbookItemResp[]) {
    const currentId = appStore.getState().settings.data?.currentWordbookId ?? list.find((item) => item.current)?.id ?? null
    appStore.update('wordbook', (prev) => ({
      ...prev,
      list: syncWordbookSelection(list, currentId),
      currentId: currentId ?? prev.currentId
    }))
  },
  setCurrentWordbook(id: number | null) {
    appStore.update('wordbook', (prev) => ({
      ...prev,
      currentId: id,
      list: syncWordbookSelection(prev.list, id)
    }))
    if (id != null) {
      appStore.update('settings', (prev) => ({
        ...prev,
        data: prev.data ? { ...prev.data, currentWordbookId: id } : prev.data
      }))
    }
  },
  setSummary(summary: StudySummaryResp | null) {
    appStore.update('study', (prev) => ({ ...prev, summary }))
    if (summary) {
      appStore.update('settings', (prev) => ({ ...prev, locked: summary.hasActiveGroup }))
    }
  },
  setToday(today: TodayStatsResp | null) {
    appStore.update('study', (prev) => ({ ...prev, today }))
  },
  setHeatmap(points: HeatmapPointResp[], days: number) {
    appStore.update('study', (prev) => ({ ...prev, heatmap: points, heatmapDays: days }))
  },
  setStudyGroup(group: StudyGroupResp | null) {
    appStore.update('study', (prev) => ({ ...prev, group }))
  },
  setLastGrade(grade: StudyGradeResp | null) {
    appStore.update('study', (prev) => ({ ...prev, lastGrade: grade }))
  },
  setStudyMode(mode: 'NEW' | 'REVIEW' | null) {
    appStore.update('study', (prev) => ({ ...prev, mode }))
  },
  setPendingGrade(pending: boolean) {
    appStore.update('study', (prev) => ({ ...prev, pendingGrade: pending }))
  },
  setPendingStart(pending: boolean) {
    appStore.update('study', (prev) => ({ ...prev, pendingStart: pending }))
  },
  setWsConnected(connected: boolean, lastError?: string) {
    appStore.update('ws', (prev) => ({ ...prev, connected, lastError }))
  },
  addToast(message: string, level: 'info' | 'success' | 'warn' | 'error' = 'info', duration = 3200) {
    const id = crypto.randomUUID()
    appStore.update('ui', (prev) => ({
      ...prev,
      toasts: [...prev.toasts, { id, message, level, duration }]
    }))
    return id
  },
  removeToast(id: string) {
    appStore.update('ui', (prev) => ({ ...prev, toasts: prev.toasts.filter((t) => t.id !== id) }))
  },
  showModal(title: string, message: string, actions: { label: string; action: () => void; variant?: 'primary' | 'ghost' | 'danger' }[], blocking = false) {
    appStore.update('ui', (prev) => ({ ...prev, modal: { title, message, actions, blocking } }))
  },
  closeModal() {
    appStore.update('ui', (prev) => ({ ...prev, modal: null }))
  },
  showDrawer(drawer: { type: 'word-detail'; title: string; payload: unknown }) {
    appStore.update('ui', (prev) => ({ ...prev, drawer }))
  },
  closeDrawer() {
    appStore.update('ui', (prev) => ({ ...prev, drawer: null }))
  },
  setRoute(route: import('./store').RouteState) {
    appStore.update('ui', (prev) => ({ ...prev, route }))
  },
  setRouteTransition(transition: 'learn' | 'review' | null) {
    appStore.update('ui', (prev) => ({ ...prev, routeTransition: transition }))
  },
  setBusy(busy: boolean) {
    appStore.update('ui', (prev) => ({ ...prev, busy }))
  }
}
