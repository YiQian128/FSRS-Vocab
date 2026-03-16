const TOKEN_KEY = 'fsrs.token'
const REMEMBER_KEY = 'fsrs.remember'

export type StoredAuth = {
  token: string | null
  remember: boolean
}

export const loadAuth = (): StoredAuth => {
  const remember = localStorage.getItem(REMEMBER_KEY) === '1'
  const token = remember
    ? localStorage.getItem(TOKEN_KEY)
    : sessionStorage.getItem(TOKEN_KEY)
  return { token, remember }
}

export const saveAuth = (token: string, remember: boolean) => {
  sessionStorage.setItem(TOKEN_KEY, token)
  if (remember) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(REMEMBER_KEY, '1')
  } else {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(REMEMBER_KEY)
  }
}

export const clearAuth = () => {
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REMEMBER_KEY)
}
