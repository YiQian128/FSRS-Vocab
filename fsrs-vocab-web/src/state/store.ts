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

export type ToastLevel = 'info' | 'success' | 'warn' | 'error'

export type Toast = {
  id: string
  message: string
  level: ToastLevel
  duration: number
}

export type ModalAction = {
  label: string
  action: () => void
  variant?: 'primary' | 'ghost' | 'danger'
}

export type ModalState = {
  title: string
  message: string
  actions: ModalAction[]
  blocking?: boolean
}

export type DrawerState =
  | {
      type: 'word-detail'
      title: string
      payload: unknown
    }
  | null

export type RouteState = {
  path: string
  title: string
  component: string
  params: Record<string, string>
  query: URLSearchParams
  layout: 'auth' | 'default' | 'study' | 'immersive'
  nav: boolean
}

export type AuthState = {
  token: string | null
  remember: boolean
  profile: UserProfileResp | null
}

export type SettingsState = {
  data: UserSettingsResp | null
  locked: boolean
}

export type StudyState = {
  summary: StudySummaryResp | null
  today: TodayStatsResp | null
  heatmap: HeatmapPointResp[]
  heatmapDays: number
  group: StudyGroupResp | null
  lastGrade: StudyGradeResp | null
  mode: 'NEW' | 'REVIEW' | null
  pendingGrade: boolean
  pendingStart: boolean
}

export type WordbookState = {
  list: WordbookItemResp[]
  currentId: number | null
}

export type UiState = {
  busy: boolean
  toasts: Toast[]
  modal: ModalState | null
  drawer: DrawerState
  route: RouteState | null
  routeTransition: 'learn' | 'review' | null
}

export type WsState = {
  connected: boolean
  lastError?: string
}

export type AppState = {
  auth: AuthState
  settings: SettingsState
  study: StudyState
  wordbook: WordbookState
  ui: UiState
  ws: WsState
}

export const createDefaultAuthState = (): AuthState => ({
  token: null,
  remember: false,
  profile: null
})

export const createDefaultSettingsState = (): SettingsState => ({
  data: null,
  locked: false
})

export const createDefaultStudyState = (): StudyState => ({
  summary: null,
  today: null,
  heatmap: [],
  heatmapDays: 365,
  group: null,
  lastGrade: null,
  mode: null,
  pendingGrade: false,
  pendingStart: false
})

export const createDefaultWordbookState = (): WordbookState => ({
  list: [],
  currentId: null
})

export const createDefaultUiState = (): UiState => ({
  busy: false,
  toasts: [],
  modal: null,
  drawer: null,
  route: null,
  routeTransition: null
})

export const createDefaultWsState = (): WsState => ({
  connected: false
})

const defaultState: AppState = {
  auth: createDefaultAuthState(),
  settings: createDefaultSettingsState(),
  study: createDefaultStudyState(),
  wordbook: createDefaultWordbookState(),
  ui: createDefaultUiState(),
  ws: createDefaultWsState()
}

type Listener = (state: AppState) => void

export class Store {
  private state: AppState
  private listeners = new Set<Listener>()

  constructor(initial: AppState) {
    this.state = initial
  }

  getState() {
    return this.state
  }

  setState(partial: Partial<AppState>) {
    this.state = { ...this.state, ...partial }
    this.emit()
  }

  update<K extends keyof AppState>(key: K, updater: (prev: AppState[K]) => AppState[K]) {
    this.state = { ...this.state, [key]: updater(this.state[key]) }
    this.emit()
  }

  subscribe(listener: Listener) {
    this.listeners.add(listener)
    return () => this.listeners.delete(listener)
  }

  private emit() {
    for (const listener of this.listeners) {
      listener(this.state)
    }
  }
}

export const appStore = new Store(defaultState)
