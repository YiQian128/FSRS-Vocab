export type ApiResponse<T> = {
  code: number
  message: string
  data: T | null
}

export type EmailCodePurpose = 'REGISTER' | 'RESET_PWD' | 'CHANGE_PWD' | 'CHANGE_EMAIL'
export type VoicePreference = 'US' | 'UK'
export type LearnMode = 'CARD' | 'A4' | 'LIST'
export type WordListView = 'ALL' | 'NEW' | 'REVIEW'
export type WordSearchView = WordListView | 'LEARNING'
export type WordListSort = 'SEQUENCE' | 'RETENTION' | 'DUE_AT'
export type UserWordStatus = 'NEW' | 'LEARNING' | 'RELEARNING' | 'REVIEW' | 'SUSPENDED'
export type StudyGroupType = 'NEW' | 'REVIEW'
export type StudyGroupStatus = 'IN_PROGRESS' | 'FINISHED' | 'ABORTED'
export type StudyGroupItemStatus = 'PENDING' | 'DONE'
export type A4DisplayMode = 'STEP' | 'FULL'

export type AuthTokenResp = {
  accessToken: string
  tokenType: string
  expiresIn: number
  profile: UserProfileResp
}

export type UserProfileResp = {
  userId: number
  email: string
  nickname: string
}

export type SendEmailCodeReq = {
  email: string
  purpose: EmailCodePurpose
}

export type RegisterReq = {
  email: string
  code: string
  nickname: string
  password: string
}

export type LoginReq = {
  account: string
  password: string
}

export type ResetPwdReq = {
  email: string
  code: string
  newPassword: string
}

export type ChangeNicknameReq = {
  newNickname: string
}

export type ChangePasswordReq = {
  currentPassword: string
  newPassword: string
}

export type ChangeEmailReq = {
  newEmail: string
  code: string
}

export type UserSettingsResp = {
  currentWordbookId: number
  groupSize: number
  voicePreference: VoicePreference
  autoPlayAudio: 0 | 1
  learnMode: LearnMode
  listPageSize: number
  listDefaultView: WordListView
  listHideWordDefault: 0 | 1
  listHideMeaningDefault: 0 | 1
  allowSkipReview: 0 | 1
  learnAheadMinutes: number
  timezoneId: string
  dayStartHour: number
  a4DisplayMode: A4DisplayMode
  a4PopupSeconds: number
  fsrsEnabled: 0 | 1
  fsrsDesiredRetention: number
  fsrsMaxIntervalDays: number
  fsrsFuzzEnabled: 0 | 1
  learningSteps: string
  relearningSteps: string
}

export type UpdateUserSettingsReq = Partial<UserSettingsResp>

export type WordbookItemResp = {
  id: number
  code: string
  name: string
  level: string
  description: string
  totalWords: number
  current: boolean
  reviewStageWords: number
}

export type SwitchWordbookResp = {
  currentWordbookId: number
  currentWordbookName: string
}

export type WordListItemResp = {
  wordId: number
  seqNo: number
  indexInList: number
  word: string
  coreMeaning: string
  phoneticUk: string
  phoneticUs: string
  audioUk: string | null
  audioUs: string | null
  userStatus: UserWordStatus
  dueAt: string | null
}

export type WordGroupResp = {
  wordbookId: number
  groupSize: number
  totalLists: number
  totalWords: number
  currentListNo: number
  items: WordListItemResp[]
}

export type WordSearchResp = {
  wordbookId: number
  view: WordSearchView
  sort: WordListSort
  page: number
  pageSize: number
  totalPages: number
  totalWords: number
  items: WordListItemResp[]
}

export type WordDetailResp = {
  wordId: number
  wordbookId: number
  seqNo: number
  word: string | null
  level: string | null
  phoneticUk: string | null
  phoneticUs: string | null
  audioUk: string | null
  audioUs: string | null
  coreMeaning: string | null
  examMeaning: string | null
  fullMeaning: string | null
  morpheme: string | null
  etymologyStory: string | null
  examFrequency: string | null
  examExamples: string | null
  extraExamples: string | null
  inflections: string | null
  derivSynAnt: string | null
  collocations: string | null
  examContextData: string | null
  examInflectionData: string | null
  examCollocationData: string | null
}

export type StudySummaryResp = {
  dueCount: number
  newAvailableCount: number
  hasActiveGroup: boolean
  activeGroupType: StudyGroupType | null
  nextDueAt: string | null
}

export type StudyGroupItemResp = {
  wordId: number
  orderNo?: number
  itemStatus?: StudyGroupItemStatus
  word: string
  phoneticUk?: string
  phoneticUs?: string
  coreMeaning: string
}

export type StudyGroupResp = {
  groupId: number
  groupType: StudyGroupType
  status: StudyGroupStatus
  wordbookId: number
  groupSize: number
  totalCount: number
  doneCount: number
  startedAt: string | null
  finishedAt: string | null
  nextItem: StudyGroupItemResp | null
  nextDueAt: string | null
  items: StudyGroupItemResp[]
}

export type StudyGradeReq = {
  wordId: number
  grade: 1 | 2 | 3 | 4
  requestId: string
  reviewDurationMs?: number
}

export type StudyGradeResp = {
  wordId: number
  rating: number
  prevStatus: UserWordStatus
  nextStatus: UserWordStatus
  dueAt: string | null
  group: StudyGroupResp | null
}

export type TodayStatsResp = {
  statDate: string
  newDone: number
  reviewDone: number
  againCount: number
  hardCount: number
  goodCount: number
  easyCount: number
}

export type HeatmapPointResp = {
  statDate: string
  newDone: number
  reviewDone: number
  totalDone: number
}

export type UserBackupImportResp = {
  importedAt: string
  settingsApplied: boolean
  wordStateCount: number
  studyGroupCount: number
  studyGroupItemCount: number
  reviewLogCount: number
  dailyStatsCount: number
}

export type WsEnvelope<T> = {
  type: string
  requestId?: string | null
  ts?: number | null
  payload?: T | null
}

export type WsAckPayload = {
  command: string
  ts?: number
  data?: unknown
}

export type WsErrorPayload = {
  errorCode: string
  message: string
  requestId?: string | null
  ts?: number | null
}

export type DashboardStatePayload = {
  summary: StudySummaryResp
  today: TodayStatsResp
  ts: number
}

export type HeatmapFullPayload = {
  days: number
  points: HeatmapPointResp[]
  ts: number
}

export type HeatmapPointPatchPayload = {
  statDate?: string
  newDone?: number
  reviewDone?: number
  totalDone?: number
  againCount?: number
  hardCount?: number
  goodCount?: number
  easyCount?: number
  ts?: number
}

export type WordStatePatchPayload = {
  wordId: number
  prevStatus: UserWordStatus
  nextStatus: UserWordStatus
  dueAt?: string | null
  grade?: number
  reviewedAtTs?: number
}

export type WordbookSwitchedPayload = {
  wordbookId: number
  ts: number
}
