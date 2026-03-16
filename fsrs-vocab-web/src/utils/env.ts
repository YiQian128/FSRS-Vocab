type EnvConfig = {
  apiBaseUrl: string
  wsUrl: string
  buildMode: string
}

const normalize = (value: string | undefined) => (value ?? '').trim()

export const env: EnvConfig = {
  apiBaseUrl: normalize(
    import.meta.env.VITE_API_BASE_URL || import.meta.env.API_BASE_URL
  ),
  wsUrl: normalize(import.meta.env.VITE_WS_URL || import.meta.env.WS_URL),
  buildMode: normalize(
    import.meta.env.VITE_BUILD_MODE || import.meta.env.BUILD_MODE || 'dev'
  )
}
