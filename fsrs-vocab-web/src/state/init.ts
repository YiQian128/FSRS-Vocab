import { api } from '../services/api'
import { wsClient } from '../services/ws-client'
import { clearSession } from '../utils/session'
import { loadAuth } from '../utils/storage'
import { actions } from './actions'
import { appStore } from './store'

export const initApp = async () => {
  const { token, remember } = loadAuth()

  if (!token) {
    actions.logout()
    return
  }

  actions.setAuthToken(token, remember)
  await initAuthenticated(token)
}

export const initAuthenticated = async (token: string) => {
  actions.setAuthToken(token, appStore.getState().auth.remember)

  try {
    const profile = await api.auth.me()
    actions.setProfile(profile)
  } catch {
    await clearSession({ redirectHome: true })
    return
  }

  try {
    const settings = await api.settings.get()
    actions.setSettings(settings)
  } catch {
    actions.setSettings(null)
  }

  try {
    const wordbooks = await api.wordbook.list()
    actions.setWordbooks(wordbooks)
  } catch {
    actions.setWordbooks([])
  }

  await wsClient.ensureConnected(token, 4000)
  await refreshDashboardRest()
}

export const refreshDashboardRest = async () => {
  if (!appStore.getState().auth.token) {
    actions.setSummary(null)
    actions.setToday(null)
    actions.setHeatmap([], 365)
    return
  }

  const settings = appStore.getState().settings.data
  if (!settings?.currentWordbookId) {
    actions.setSummary(null)
    actions.setToday(null)
    actions.setHeatmap([], 365)
    return
  }

  try {
    const summary = await api.study.summary(settings.currentWordbookId)
    actions.setSummary(summary)
  } catch {
    actions.setSummary(null)
  }

  try {
    const today = await api.stats.today()
    actions.setToday(today)
  } catch {
    actions.setToday(null)
  }

  try {
    const heatmap = await api.stats.heatmap(365)
    actions.setHeatmap(heatmap, 365)
  } catch {
    actions.setHeatmap([], 365)
  }
}
