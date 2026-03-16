import { getRouteByPath } from './routes'
import { actions } from './state/actions'
import { appStore } from './state/store'
import { loadAuth } from './utils/storage'

const normalizePath = (path: string) => (path.endsWith('/') && path.length > 1 ? path.slice(0, -1) : path)
let routerInitialized = false

const openAuthModal = (panel: 'login' | 'register' = 'login') => {
  window.setTimeout(() => {
    document.dispatchEvent(
      new CustomEvent('open-auth-modal', {
        bubbles: true,
        composed: true,
        detail: { panel }
      })
    )
  }, 0)
}

const buildRouteState = (path: string, search: string) => {
  const target = getRouteByPath(path) || getRouteByPath('/404')!
  return {
    path,
    title: target.title,
    component: target.component,
    params: {},
    query: new URLSearchParams(search),
    layout: target.layout,
    nav: target.nav
  }
}

const handleRoute = async (path: string, search = '') => {
  const normalized = normalizePath(path)

  if (normalized === '/login' || normalized === '/register') {
    navigate('/', true)
    openAuthModal(normalized === '/register' ? 'register' : 'login')
    return
  }

  if (normalized === '/home') {
    return navigate('/' + (search || ''), true)
  }

  const target = getRouteByPath(normalized)
  const hasToken = Boolean(appStore.getState().auth.token || loadAuth().token)

  if (target?.auth && !hasToken) {
    navigate('/', true)
    openAuthModal('login')
    return
  }

  if (!target) {
    return navigate('/404')
  }

  await target.load()
  const routeState = buildRouteState(normalized, search)
  actions.setRoute(routeState)
  document.title = `FSRS Vocab | ${routeState.title}`
  window.setTimeout(() => actions.setRouteTransition(null), 420)
}

export const navigate = (to: string, replace = false) => {
  const url = new URL(to, window.location.origin)
  if (replace) {
    window.history.replaceState(null, '', url.pathname + url.search)
  } else {
    window.history.pushState(null, '', url.pathname + url.search)
  }
  void handleRoute(url.pathname, url.search)
}

export const initRouter = () => {
  if (routerInitialized) return
  routerInitialized = true
  window.addEventListener('popstate', () => {
    void handleRoute(window.location.pathname, window.location.search)
  })
  void handleRoute(window.location.pathname, window.location.search)
}
