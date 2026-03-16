export type ThemePreference = 'system' | 'light' | 'dark'
export type ResolvedTheme = 'light' | 'dark'

export const THEME_STORAGE_KEY = 'theme'
export const THEME_CHANGE_EVENT = 'fsrs-theme-change'

let initialized = false
let mediaQuery: MediaQueryList | null = null

const isThemePreference = (value: string | null): value is ThemePreference =>
  value === 'system' || value === 'light' || value === 'dark'

export const getThemePreference = (): ThemePreference => {
  const stored = localStorage.getItem(THEME_STORAGE_KEY)
  return isThemePreference(stored) ? stored : 'system'
}

export const resolveThemePreference = (preference: ThemePreference): ResolvedTheme => {
  if (preference === 'system') {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
  }
  return preference
}

const emitThemeChange = (preference: ThemePreference, resolved: ResolvedTheme) => {
  window.dispatchEvent(new CustomEvent(THEME_CHANGE_EVENT, {
    detail: { preference, resolved }
  }))
}

const syncDocumentTheme = (preference: ThemePreference) => {
  const resolved = resolveThemePreference(preference)
  document.documentElement.dataset.theme = resolved
  document.documentElement.dataset.themePreference = preference
  document.documentElement.style.colorScheme = resolved
  return resolved
}

export const applyThemePreference = (preference: ThemePreference, persist = true) => {
  if (persist) {
    localStorage.setItem(THEME_STORAGE_KEY, preference)
  }
  const resolved = syncDocumentTheme(preference)
  emitThemeChange(preference, resolved)
  return resolved
}

export const initTheme = () => {
  if (initialized || typeof window === 'undefined') return
  mediaQuery = window.matchMedia('(prefers-color-scheme: dark)')
  const handleSystemThemeChange = () => {
    const preference = getThemePreference()
    if (preference !== 'system') return
    const resolved = syncDocumentTheme(preference)
    emitThemeChange(preference, resolved)
  }
  if ('addEventListener' in mediaQuery) {
    mediaQuery.addEventListener('change', handleSystemThemeChange)
  }
  syncDocumentTheme(getThemePreference())
  initialized = true
}
