import { apiClient } from './api-client'
import {
  zAuthTokenResp,
  zChangeEmailReq,
  zChangeNicknameReq,
  zChangePasswordReq,
  zHeatmapPointResp,
  zLoginReq,
  zRegisterReq,
  zResetPwdReq,
  zSendEmailCodeReq,
  zStudySummaryResp,
  zSwitchWordbookResp,
  zTodayStatsResp,
  zUpdateUserSettingsReq,
  zUserBackupImportResp,
  zUserBackupPayload,
  zUserProfileResp,
  zUserSettingsResp,
  zWordDetailResp,
  zWordGroupResp,
  zWordSearchResp,
  zWordbookItemResp
} from '../schemas'
import { z } from 'zod'

export const api = {
  auth: {
    sendEmailCode: async (req: unknown) => {
      const payload = zSendEmailCodeReq.parse(req)
      return apiClient.request<string>('/api/auth/email/code', {
        method: 'POST',
        body: payload,
        schema: z.string()
      })
    },
    register: async (req: unknown) => {
      const payload = zRegisterReq.parse(req)
      return apiClient.request('/api/auth/register', {
        method: 'POST',
        body: payload,
        schema: zAuthTokenResp
      })
    },
    login: async (req: unknown) => {
      const payload = zLoginReq.parse(req)
      return apiClient.request('/api/auth/login', {
        method: 'POST',
        body: payload,
        schema: zAuthTokenResp
      })
    },
    resetPassword: async (req: unknown) => {
      const payload = zResetPwdReq.parse(req)
      return apiClient.request<string>('/api/auth/password/reset', {
        method: 'POST',
        body: payload,
        schema: z.string()
      })
    },
    changeNickname: async (req: unknown) => {
      const payload = zChangeNicknameReq.parse(req)
      return apiClient.request('/api/auth/nickname/change', {
        method: 'POST',
        body: payload,
        schema: zAuthTokenResp
      })
    },
    changePassword: async (req: unknown) => {
      const payload = zChangePasswordReq.parse(req)
      return apiClient.request('/api/auth/password/change', {
        method: 'POST',
        body: payload,
        schema: zAuthTokenResp
      })
    },
    changeEmail: async (req: unknown) => {
      const payload = zChangeEmailReq.parse(req)
      return apiClient.request('/api/auth/email/change', {
        method: 'POST',
        body: payload,
        schema: zAuthTokenResp
      })
    },
    me: async () => {
      return apiClient.request('/api/auth/me', { schema: zUserProfileResp })
    },
    logout: async () => {
      return apiClient.request<string>('/api/auth/logout', {
        method: 'POST',
        schema: z.string()
      })
    }
  },
  settings: {
    get: async () => apiClient.request('/api/user/settings', { schema: zUserSettingsResp }),
    update: async (req: unknown) => {
      const payload = zUpdateUserSettingsReq.parse(req)
      return apiClient.request('/api/user/settings', {
        method: 'PUT',
        body: payload,
        schema: zUserSettingsResp
      })
    }
  },
  wordbook: {
    list: async () => apiClient.request('/api/wordbook/list', { schema: zWordbookItemResp.array() }),
    switch: async (wordbookId: number) =>
      apiClient.request('/api/wordbook/switch', {
        method: 'POST',
        body: { wordbookId },
        schema: zSwitchWordbookResp
      })
  },
  words: {
    group: async (listNo: number, wordbookId?: number) =>
      apiClient.request('/api/words/group', {
        query: { listNo, wordbookId },
        schema: zWordGroupResp
      }),
    search: async (params: { page: number; pageSize: number; view?: string; sort?: string; wordbookId?: number }) =>
      apiClient.request('/api/words/search', {
        query: params,
        schema: zWordSearchResp
      }),
    detail: async (wordId: number) =>
      apiClient.request(`/api/words/${wordId}`, {
        schema: zWordDetailResp
      })
  },
  study: {
    summary: async (wordbookId: number) =>
      apiClient.request('/api/study/summary', {
        query: { wordbookId },
        schema: zStudySummaryResp
      })
  },
  stats: {
    today: async () => apiClient.request('/api/stats/today', { schema: zTodayStatsResp }),
    heatmap: async (days?: number, year?: number) =>
      apiClient.request('/api/stats/heatmap', {
        query: { days, year },
        schema: zHeatmapPointResp.array()
      }),
    years: async () => apiClient.request('/api/stats/years', { schema: z.number().array() })
  },
  backup: {
    export: async () => apiClient.download('/api/backup/export'),
    import: async (payload: unknown) => {
      const data = zUserBackupPayload.parse(payload)
      return apiClient.request('/api/backup/import', {
        method: 'POST',
        body: data,
        schema: zUserBackupImportResp
      })
    }
  },
  health: {
    app: async () => apiClient.request('/api/health', { schema: z.string() }),
    db: async () => apiClient.request('/api/health/db', { schema: z.string() })
  }
}
