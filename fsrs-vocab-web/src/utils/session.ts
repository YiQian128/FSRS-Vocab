import { navigate } from '../router'
import { wsClient } from '../services/ws-client'
import { actions } from '../state/actions'
import { clearAuth } from './storage'

export const clearSession = async (options: { redirectHome?: boolean } = {}) => {
  const { redirectHome = false } = options

  clearAuth()
  actions.logout()

  if (redirectHome) {
    navigate('/', true)
  }

  try {
    await wsClient.resetSession()
  } catch {
    // Ignore local socket cleanup failures during logout/auth reset.
  }
}
