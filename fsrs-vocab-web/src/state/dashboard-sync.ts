import { api } from '../services/api'
import { actions } from './actions'
import { appStore } from './store'

export const refreshDashboardStatsRest = async () => {
  const state = appStore.getState()
  if (!state.auth.token) return

  const wordbookId = state.settings.data?.currentWordbookId
  if (!wordbookId) return

  const [summaryResult, todayResult] = await Promise.allSettled([
    api.study.summary(wordbookId),
    api.stats.today()
  ])

  if (summaryResult.status === 'fulfilled') {
    actions.setSummary(summaryResult.value)
  }
  if (todayResult.status === 'fulfilled') {
    actions.setToday(todayResult.value)
  }
}
