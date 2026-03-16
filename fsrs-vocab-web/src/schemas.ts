import { z } from 'zod'

export const zEmailCodePurpose = z.enum(['REGISTER', 'RESET_PWD', 'CHANGE_PWD', 'CHANGE_EMAIL'])
export const zVoicePreference = z.enum(['US', 'UK'])
export const zLearnMode = z.enum(['CARD', 'A4', 'LIST'])
export const zWordListView = z.enum(['ALL', 'NEW', 'REVIEW'])
export const zWordSearchView = z.enum(['ALL', 'NEW', 'REVIEW', 'LEARNING'])
export const zWordListSort = z.enum(['SEQUENCE', 'RETENTION', 'DUE_AT'])
export const zUserWordStatus = z.enum(['NEW', 'LEARNING', 'RELEARNING', 'REVIEW', 'SUSPENDED'])
export const zStudyGroupType = z.enum(['NEW', 'REVIEW'])
export const zStudyGroupStatus = z.enum(['IN_PROGRESS', 'FINISHED', 'ABORTED'])
export const zStudyGroupItemStatus = z.enum(['PENDING', 'DONE'])
export const zA4DisplayMode = z.enum(['STEP', 'FULL'])

const zNonEmpty = z.string().min(1)
const zDateString = z.string()
const zNullableDate = z.string().nullable()

export const zUserProfileResp = z
  .object({
    userId: z.number(),
    email: z.string().email(),
    nickname: zNonEmpty
  })
  .strict()

export const zAuthTokenResp = z
  .object({
    accessToken: zNonEmpty,
    tokenType: zNonEmpty,
    expiresIn: z.number(),
    profile: zUserProfileResp
  })
  .strict()

export const zSendEmailCodeReq = z
  .object({
    email: z.string().email(),
    purpose: zEmailCodePurpose
  })
  .strict()

export const zRegisterReq = z
  .object({
    email: z.string().email(),
    code: z.string().min(4).max(10),
    nickname: z.string().min(2).max(50),
    password: z.string().min(8).max(72)
  })
  .strict()

export const zLoginReq = z
  .object({
    account: zNonEmpty,
    password: zNonEmpty
  })
  .strict()

export const zResetPwdReq = z
  .object({
    email: z.string().email(),
    code: zNonEmpty,
    newPassword: z.string().min(8).max(72)
  })
  .strict()

export const zChangeNicknameReq = z
  .object({
    newNickname: z.string().min(2).max(50)
  })
  .strict()

export const zChangePasswordReq = z
  .object({
    currentPassword: zNonEmpty,
    newPassword: z.string().min(8).max(72)
  })
  .strict()

export const zChangeEmailReq = z
  .object({
    newEmail: z.string().email(),
    code: zNonEmpty
  })
  .strict()

export const zUserSettingsResp = z
  .object({
    currentWordbookId: z.number().positive(),
    groupSize: z.number().min(1).max(200),
    voicePreference: zVoicePreference,
    autoPlayAudio: z.union([z.literal(0), z.literal(1)]).optional().transform((value) => value ?? 0),
    learnMode: zLearnMode,
    listPageSize: z.number().min(10).max(200),
    listDefaultView: zWordListView,
    listHideWordDefault: z.union([z.literal(0), z.literal(1)]),
    listHideMeaningDefault: z.union([z.literal(0), z.literal(1)]),
    allowSkipReview: z.union([z.literal(0), z.literal(1)]),
    learnAheadMinutes: z.number().min(0).max(60),
    timezoneId: z.string().min(1),
    dayStartHour: z.number().min(0).max(12),
    a4DisplayMode: zA4DisplayMode,
    a4PopupSeconds: z.number().min(1).max(60),
    fsrsEnabled: z.union([z.literal(0), z.literal(1)]),
    fsrsDesiredRetention: z.number().min(0.8).max(0.95),
    fsrsMaxIntervalDays: z.number().min(1).max(36500),
    fsrsFuzzEnabled: z.union([z.literal(0), z.literal(1)]),
    learningSteps: z.string(),
    relearningSteps: z.string()
  })
  .strict()

export const zUpdateUserSettingsReq = zUserSettingsResp.partial().strict()

export const zWordbookItemResp = z
  .object({
    id: z.number(),
    code: zNonEmpty,
    name: zNonEmpty,
    level: zNonEmpty,
    description: z.string().nullable().optional().transform((v) => v ?? ''),
    totalWords: z.number(),
    current: z.boolean(),
    reviewStageWords: z.number().optional().transform((v) => v ?? 0)
  })
  .strict()

export const zSwitchWordbookResp = z
  .object({
    currentWordbookId: z.number(),
    currentWordbookName: zNonEmpty
  })
  .strict()

export const zWordListItemResp = z
  .object({
    wordId: z.number(),
    seqNo: z.number(),
    indexInList: z.number(),
    word: zNonEmpty,
    coreMeaning: z.string(),
    phoneticUk: z.string(),
    phoneticUs: z.string(),
    audioUk: z.string().nullable(),
    audioUs: z.string().nullable(),
    userStatus: zUserWordStatus,
    dueAt: zDateString.nullable()
  })
  .strict()

export const zWordGroupResp = z
  .object({
    wordbookId: z.number(),
    groupSize: z.number(),
    totalLists: z.number(),
    totalWords: z.number(),
    currentListNo: z.number(),
    items: z.array(zWordListItemResp)
  })
  .strict()

export const zWordSearchResp = z
  .object({
    wordbookId: z.number(),
    view: zWordSearchView.catch('ALL'),
    sort: zWordListSort.catch('SEQUENCE'),
    page: z.number(),
    pageSize: z.number(),
    totalPages: z.number(),
    totalWords: z.number(),
    items: z.array(zWordListItemResp)
  })
  .strict()

/** 单词详情：后端 DB 可能返回 null，统一按可空字符串解析避免校验失败导致「加载单词详情失败」 */
const zOptionalString = z.string().nullable()
export const zWordDetailResp = z
  .object({
    wordId: z.number(),
    wordbookId: z.number(),
    seqNo: z.number(),
    word: z.string().nullable(),
    level: z.string().nullable(),
    phoneticUk: zOptionalString,
    phoneticUs: zOptionalString,
    audioUk: zOptionalString,
    audioUs: zOptionalString,
    coreMeaning: zOptionalString,
    examMeaning: zOptionalString,
    fullMeaning: zOptionalString,
    morpheme: zOptionalString,
    etymologyStory: zOptionalString,
    examFrequency: zOptionalString,
    examExamples: zOptionalString,
    extraExamples: zOptionalString,
    inflections: zOptionalString,
    derivSynAnt: zOptionalString,
    collocations: zOptionalString,
    examContextData: zOptionalString,
    examInflectionData: zOptionalString,
    examCollocationData: zOptionalString
  })
  .strict()

export const zStudySummaryResp = z
  .object({
    dueCount: z.number(),
    newAvailableCount: z.number(),
    hasActiveGroup: z.boolean(),
    activeGroupType: zStudyGroupType.nullable(),
    nextDueAt: zNullableDate
  })
  .strict()

export const zStudyGroupItemResp = z
  .object({
    wordId: z.number(),
    orderNo: z.number().optional(),
    itemStatus: zStudyGroupItemStatus.optional(),
    word: z.string(),
    phoneticUk: z.string().optional(),
    phoneticUs: z.string().optional(),
    coreMeaning: z.string()
  })
  .passthrough()

export const zStudyGroupResp = z
  .object({
    groupId: z.number(),
    groupType: zStudyGroupType,
    status: zStudyGroupStatus,
    wordbookId: z.number(),
    groupSize: z.number(),
    totalCount: z.number(),
    doneCount: z.number(),
    startedAt: zNullableDate,
    finishedAt: zNullableDate,
    nextItem: zStudyGroupItemResp.nullable(),
    nextDueAt: zNullableDate,
    items: z.array(zStudyGroupItemResp)
  })
  .passthrough()

export const zStudyGradeResp = z
  .object({
    wordId: z.number(),
    rating: z.number(),
    prevStatus: zUserWordStatus,
    nextStatus: zUserWordStatus,
    dueAt: zNullableDate,
    group: zStudyGroupResp.nullable()
  })
  .strict()

export const zTodayStatsResp = z
  .object({
    statDate: z.string(),
    newDone: z.number(),
    reviewDone: z.number(),
    againCount: z.number(),
    hardCount: z.number(),
    goodCount: z.number(),
    easyCount: z.number()
  })
  .strict()

export const zHeatmapPointResp = z
  .object({
    statDate: z.string(),
    newDone: z.number(),
    reviewDone: z.number(),
    totalDone: z.number()
  })
  .strict()

export const zUserBackupImportResp = z
  .object({
    importedAt: zDateString,
    settingsApplied: z.boolean(),
    wordStateCount: z.number(),
    studyGroupCount: z.number(),
    studyGroupItemCount: z.number(),
    reviewLogCount: z.number(),
    dailyStatsCount: z.number()
  })
  .strict()

export const zUserBackupPayload = z
  .object({
    meta: z.object({}).passthrough(),
    data: z.object({}).passthrough()
  })
  .strict()

export const zWsEnvelope = z
  .object({
    type: z.string(),
    requestId: z.string().nullable().optional(),
    ts: z.number().nullable().optional(),
    payload: z.unknown().nullable().optional()
  })
  .strict()

export const zWsAckPayload = z
  .object({
    command: z.string(),
    ts: z.number().optional(),
    data: z.unknown().optional()
  })
  .strict()

export const zWsErrorPayload = z
  .object({
    errorCode: z.union([z.string(), z.number()]).transform((v) => String(v)),
    message: z.string(),
    requestId: z.string().nullable().optional(),
    ts: z.number().nullable().optional()
  })
  .strict()

export const zDashboardStatePayload = z
  .object({
    summary: zStudySummaryResp,
    today: zTodayStatsResp,
    ts: z.number()
  })
  .strict()

export const zHeatmapFullPayload = z
  .object({
    days: z.number(),
    points: z.array(zHeatmapPointResp),
    ts: z.number()
  })
  .strict()

export const zHeatmapPointPatchPayload = z
  .object({
    statDate: z.string().optional(),
    newDone: z.number().optional(),
    reviewDone: z.number().optional(),
    totalDone: z.number().optional(),
    againCount: z.number().optional(),
    hardCount: z.number().optional(),
    goodCount: z.number().optional(),
    easyCount: z.number().optional(),
    ts: z.number().optional()
  })
  .strict()

export const zWordStatePatchPayload = z
  .object({
    wordId: z.number(),
    prevStatus: zUserWordStatus,
    nextStatus: zUserWordStatus,
    dueAt: z.string().optional().nullable(),
    grade: z.number().optional(),
    reviewedAtTs: z.number().optional()
  })
  .strict()

export const zWordbookSwitchedPayload = z
  .object({
    wordbookId: z.number(),
    ts: z.number()
  })
  .strict()

export const apiResponseSchema = <T>(dataSchema: z.ZodType<T>) =>
  z
    .object({
      code: z.number(),
      message: z.string(),
      data: dataSchema.nullable()
    })
    .strict()
