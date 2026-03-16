import { LitElement, html, nothing } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/app-header'
import '../styles/settings-studio.css'
import { appStore } from '../state/store'
import { actions } from '../state/actions'
import { api } from '../services/api'
import { wsClient } from '../services/ws-client'
import type { LearnMode, StudySummaryResp, UpdateUserSettingsReq, UserSettingsResp, WordbookItemResp } from '../types'
import { ApiError } from '../services/api-client'
import { zUpdateUserSettingsReq } from '../schemas'
import { z } from 'zod'
import { zodToFieldErrors } from '../utils/validation'
import { iconChevronRight, iconMonitor, iconMoon, iconSun, iconX } from '../utils/icons'
import { applyThemePreference, getThemePreference, THEME_CHANGE_EVENT, type ThemePreference } from '../utils/theme'

const COMMON_TIMEZONES = [
  'Asia/Shanghai',
  'Asia/Singapore',
  'Asia/Tokyo',
  'Europe/London',
  'Europe/Paris',
  'America/Los_Angeles',
  'America/New_York',
  'UTC'
]


const TIMEZONE_COUNTRY_LABELS: Record<string, { country: string; city: string }> = {
  'Asia/Shanghai': { country: '中国', city: '上海' },
  'Asia/Singapore': { country: '新加坡', city: '新加坡' },
  'Asia/Tokyo': { country: '日本', city: '东京' },
  'Europe/London': { country: '英国', city: '伦敦' },
  'Europe/Paris': { country: '法国', city: '巴黎' },
  'America/Los_Angeles': { country: '美国', city: '洛杉矶' },
  'America/New_York': { country: '美国', city: '纽约' },
  UTC: { country: '协调世界时', city: 'UTC' }
}

const AREA_LABELS: Record<string, string> = {
  Africa: '非洲',
  America: '美洲',
  Antarctica: '南极洲',
  Arctic: '北极地区',
  Asia: '亚洲',
  Atlantic: '大西洋地区',
  Australia: '澳大利亚',
  Europe: '欧洲',
  Indian: '印度洋地区',
  Pacific: '太平洋地区'
}

const BATCH_IMPACT_FIELDS: (keyof UserSettingsResp)[] = [
  'currentWordbookId',
  'groupSize',
  'learnAheadMinutes',
  'fsrsEnabled',
  'fsrsDesiredRetention',
  'fsrsMaxIntervalDays',
  'fsrsFuzzEnabled',
  'learningSteps',
  'relearningSteps'
]
type TimeZoneOption = {
  value: string
  country: string
  city: string
  label: string
  searchText: string
}

type NumericPickerField =
  | 'groupSize'
  | 'learnAheadMinutes'
  | 'dayStartHour'
  | 'a4PopupSeconds'
  | 'listPageSize'
  | 'fsrsDesiredRetention'
  | 'fsrsMaxIntervalDays'

type TextPickerField = 'learningSteps' | 'relearningSteps'

type NumberPickerState = {
  kind: 'number'
  field: NumericPickerField
  title: string
  description: string
  value: number
  presets: number[]
  min: number
  max: number
  step: number
  unit?: string
  formatter?: (value: number) => string
  placeholder: string
}

type TextPickerState = {
  kind: 'text'
  field: TextPickerField
  title: string
  description: string
  value: string
  presets: string[]
  placeholder: string
}

type SettingsPickerState = NumberPickerState | TextPickerState

@customElement('page-settings')
export class PageSettingsStudio extends LitElement {
  @state() private settings: UserSettingsResp | null = appStore.getState().settings.data
  @state() private locked = appStore.getState().settings.locked
  @state() private wordbooks = appStore.getState().wordbook.list
  @state() private summary: StudySummaryResp | null = appStore.getState().study.summary
  @state() private draft: UpdateUserSettingsReq = {}
  @state() private errors: Record<string, string> = {}
  @state() private saving = false
  @state() private theme: ThemePreference = getThemePreference()
  @state() private timeZoneQuery = ''
  @state() private detectedTimeZone = this.resolveCurrentTimeZone()
  @state() private timeZoneAuto = false
  @state() private picker: SettingsPickerState | null = null
  @state() private pickerDraft = ''
  @state() private pickerError = ''
  private unsubscribe?: () => void
  private readonly onThemeChange = () => {
    this.theme = getThemePreference()
  }

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    window.addEventListener(THEME_CHANGE_EVENT, this.onThemeChange as EventListener)
    this.unsubscribe = appStore.subscribe((state) => {
      this.settings = state.settings.data
      this.locked = state.settings.locked
      this.wordbooks = state.wordbook.list
      this.summary = state.study.summary
      this.detectedTimeZone = this.resolveCurrentTimeZone()
      if (!this.saving && state.settings.data) {
        this.draft = { ...state.settings.data }
        this.timeZoneAuto = this.isAutoTimeZone(state.settings.data.timezoneId)
      }
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    window.removeEventListener(THEME_CHANGE_EVENT, this.onThemeChange as EventListener)
    super.disconnectedCallback()
  }

  private normalizeLearnMode(mode: LearnMode | undefined): 'CARD' | 'A4' {
    return mode === 'A4' ? 'A4' : 'CARD'
  }

  private resolveCurrentTimeZone() {
    try {
      const zone = Intl.DateTimeFormat().resolvedOptions().timeZone?.trim()
      return zone || 'UTC'
    } catch {
      return 'UTC'
    }
  }

  private isAutoTimeZone(timezoneId?: string | null) {
    return Boolean(timezoneId && timezoneId === this.detectedTimeZone)
  }

  private prettifyTimeZoneSegment(segment: string) {
    return segment.replace(/_/g, ' ')
  }

  private buildTimeZoneOption(zone: string): TimeZoneOption {
    const mapped = TIMEZONE_COUNTRY_LABELS[zone]
    const [area = 'UTC', citySegment = area] = zone.split('/')
    const city = mapped?.city ?? this.prettifyTimeZoneSegment(citySegment)
    const country = mapped?.country ?? AREA_LABELS[area] ?? this.prettifyTimeZoneSegment(area)
    const label = zone === 'UTC' ? '协调世界时 · UTC' : `${country} · ${city}`
    return {
      value: zone,
      country,
      city,
      label,
      searchText: `${country} ${city} ${zone}`.toLowerCase()
    }
  }

  private describeTimeZone(zone?: string) {
    return this.buildTimeZoneOption(zone && zone.trim() ? zone : 'Asia/Shanghai')
  }

  private getTimeZoneOptions(current?: string) {
    const intlWithSupportedValues = Intl as typeof Intl & {
      supportedValuesOf?: (key: 'timeZone') => string[]
    }
    const supported = intlWithSupportedValues.supportedValuesOf?.('timeZone') ?? []
    const all = Array.from(new Set([...COMMON_TIMEZONES, ...supported, ...(current ? [current] : [])]))
    const keyword = this.timeZoneQuery.trim().toLowerCase()
    const toOption = (zone: string) => this.buildTimeZoneOption(zone)
    const common = COMMON_TIMEZONES.filter((zone) => all.includes(zone)).map(toOption)
    const others = all
      .filter((zone) => !COMMON_TIMEZONES.includes(zone))
      .sort((left, right) => left.localeCompare(right))
      .map(toOption)
    const matches = (option: TimeZoneOption) =>
      !keyword || option.searchText.includes(keyword) || option.label.toLowerCase().includes(keyword)
    const currentOption = current ? toOption(current) : undefined
    const filterOptions = (options: TimeZoneOption[]) => {
      const filtered = options.filter(matches)
      if (currentOption && currentOption.value && !filtered.some((option) => option.value === currentOption.value)) {
        return [currentOption, ...filtered]
      }
      return filtered
    }
    return {
      common: filterOptions(common),
      all: filterOptions(others)
    }
  }

  private applyDetectedTimeZone(showToast = false) {
    const zone = this.resolveCurrentTimeZone()
    this.detectedTimeZone = zone
    this.timeZoneAuto = true
    this.updateField('timezoneId', zone as UserSettingsResp['timezoneId'])
    if (showToast) {
      const option = this.describeTimeZone(zone)
      actions.addToast(`已切换为 ${option.country} · ${option.city}`, 'success')
    }
  }

  private setTimeZoneAuto(enabled: boolean) {
    this.timeZoneAuto = enabled
    if (enabled) {
      this.applyDetectedTimeZone()
      return
    }
    this.timeZoneQuery = ''
  }

  private get mergedSettings(): UserSettingsResp | null {
    if (!this.settings) return null
    return { ...this.settings, ...this.draft }
  }

  private get currentWordbook() {
    const currentWordbookId =
      this.mergedSettings?.currentWordbookId ??
      this.settings?.currentWordbookId ??
      this.wordbooks.find((wordbook) => wordbook.current)?.id ??
      null
    return this.wordbooks.find((wordbook) => wordbook.id === currentWordbookId)
  }

  private getChangedFields() {
    if (!this.settings) return [] as (keyof UserSettingsResp)[]
    const merged = this.mergedSettings
    if (!merged) return [] as (keyof UserSettingsResp)[]
    return (Object.keys(this.settings) as (keyof UserSettingsResp)[]).filter((key) => this.settings![key] !== merged[key])
  }

  private isLocked(field: keyof UserSettingsResp) {
    return this.locked && BATCH_IMPACT_FIELDS.includes(field)
  }

  private willRefreshActiveBatch() {
    if (!this.locked) return false
    return this.getChangedFields().some((field) => BATCH_IMPACT_FIELDS.includes(field))
  }

  private updateField<K extends keyof UserSettingsResp>(key: K, value: UserSettingsResp[K]) {
    this.draft = { ...this.draft, [key]: value }
    if (this.errors[key as string]) {
      this.errors = { ...this.errors, [key]: '' }
    }
  }

  private setTheme(theme: ThemePreference) {
    this.theme = theme
    const resolved = applyThemePreference(theme)
    actions.addToast(
      theme === 'system'
        ? `已跟随系统外观${resolved === 'dark' ? '（当前为深色）' : '（当前为浅色）'}`
        : resolved === 'dark'
          ? '已切换为深色外观'
          : '已切换为浅色外观',
      'success'
    )
  }

  private resetDraft() {
    if (!this.settings) return
    this.draft = { ...this.settings }
    this.errors = {}
    this.timeZoneQuery = ''
    this.timeZoneAuto = this.isAutoTimeZone(this.settings.timezoneId)
    actions.addToast('已恢复到当前保存的设置', 'success')
  }

  private validateDraft(): Record<string, string> {
    const full = {
      ...this.settings,
      ...this.draft,
      learnMode: this.normalizeLearnMode((this.draft.learnMode ?? this.settings?.learnMode) as LearnMode | undefined)
    } as Record<string, unknown>
    const err: Record<string, string> = {}
    if (full.groupSize != null) {
      const value = Number(full.groupSize)
      if (Number.isNaN(value) || value < 1 || value > 200) err.groupSize = '批次大小需在 1 到 200 之间'
    }
    if (full.voicePreference != null && !['US', 'UK'].includes(String(full.voicePreference))) {
      err.voicePreference = '发音偏好只能是 US 或 UK'
    }
    if (full.learnMode != null && !['CARD', 'A4'].includes(String(full.learnMode))) {
      err.learnMode = '默认学习模式只能是卡片或 A4'
    }
    if (full.listPageSize != null) {
      const value = Number(full.listPageSize)
      if (Number.isNaN(value) || value < 10 || value > 200) err.listPageSize = '列表每页数量需在 10 到 200 之间'
    }
    if (full.learnAheadMinutes != null) {
      const value = Number(full.learnAheadMinutes)
      if (Number.isNaN(value) || value < 0 || value > 60) err.learnAheadMinutes = '提前学习窗口需在 0 到 60 分钟之间'
    }
    if (full.a4PopupSeconds != null) {
      const value = Number(full.a4PopupSeconds)
      if (Number.isNaN(value) || value < 1 || value > 60) err.a4PopupSeconds = 'A4中文提示框需在 1 到 60 秒之间'
    }
    if (full.fsrsDesiredRetention != null) {
      const value = Number(full.fsrsDesiredRetention)
      if (Number.isNaN(value) || value < 0.8 || value > 0.95) err.fsrsDesiredRetention = '目标记住率需在 0.80 到 0.95 之间'
    }
    if (full.fsrsMaxIntervalDays != null) {
      const value = Number(full.fsrsMaxIntervalDays)
      if (Number.isNaN(value) || value < 1 || value > 36500) err.fsrsMaxIntervalDays = '最长间隔天数需在 1 到 36500 之间'
    }
    if (full.dayStartHour != null) {
      const value = Number(full.dayStartHour)
      if (Number.isNaN(value) || value < 0 || value > 12) err.dayStartHour = '换日时间需在 0 到 12 点之间'
    }
    if (full.learningSteps != null) {
      const value = String(full.learningSteps).trim()
      if (!this.isValidStepPattern(value)) err.learningSteps = '新词复习节奏需使用 10m,30m 这样的格式'
    }
    if (full.relearningSteps != null) {
      const value = String(full.relearningSteps).trim()
      if (!this.isValidStepPattern(value)) err.relearningSteps = '忘记后复习节奏需使用 10m 或 10m,1d 这样的格式'
    }
    try {
      zUpdateUserSettingsReq.parse(this.draft)
    } catch (error) {
      if (error instanceof z.ZodError) {
        Object.assign(err, zodToFieldErrors(error))
      }
    }
    return err
  }

  private isValidStepPattern(value: string) {
    if (!value) return false
    return /^(\d+(?:\.\d+)?[mhd])(\s*,\s*\d+(?:\.\d+)?[mhd])*$/i.test(value)
  }

  private formatNumberValue(value: number, unit?: string, digits?: number) {
    if (digits != null) {
      return `${value.toFixed(digits)}${unit ? ` ${unit}` : ''}`
    }
    return `${value}${unit ? ` ${unit}` : ''}`
  }

  private openNumberPicker(config: NumberPickerState) {
    this.picker = config
    this.pickerDraft = config.step < 1 ? String(config.value.toFixed(2)) : String(config.value)
    this.pickerError = ''
  }

  private openTextPicker(config: TextPickerState) {
    this.picker = config
    this.pickerDraft = config.value
    this.pickerError = ''
  }

  private closePicker() {
    this.picker = null
    this.pickerDraft = ''
    this.pickerError = ''
  }

  private applyPickerPreset(value: number | string) {
    if (!this.picker) return
    this.updateField(this.picker.field as keyof UserSettingsResp, value as never)
    this.closePicker()
  }

  private applyPickerCustom() {
    if (!this.picker) return
    if (this.picker.kind === 'number') {
      const raw = this.pickerDraft.trim()
      const value = Number(raw)
      if (!raw || Number.isNaN(value)) {
        this.pickerError = '请输入合法数值'
        return
      }
      if (value < this.picker.min || value > this.picker.max) {
        this.pickerError = `${this.picker.title}需在 ${this.picker.min} 到 ${this.picker.max} 之间`
        return
      }
      this.updateField(this.picker.field, value as never)
      this.closePicker()
      return
    }
    const value = this.pickerDraft.trim()
    if (!this.isValidStepPattern(value)) {
      this.pickerError = `${this.picker.title}需使用 10m,30m 这样的格式`
      return
    }
    this.updateField(this.picker.field, value as never)
    this.closePicker()
  }

  private renderPickerTrigger(options: {
    value: string
    note?: string
    onClick: () => void
    disabled?: boolean
  }) {
    const { value, note = '点击选择', onClick, disabled = false } = options
    return html`
      <button type="button" class="settings-picker-trigger" @click=${onClick} ?disabled=${disabled}>
        <span class="settings-picker-trigger-copy">
          <strong>${value}</strong>
          <small>${note}</small>
        </span>
        <span class="settings-picker-trigger-icon" aria-hidden="true">${iconChevronRight}</span>
      </button>
    `
  }

  private async save() {
    if (!this.settings || !this.draft) return
    const payload: UpdateUserSettingsReq = {
      ...this.draft,
      learnMode: this.normalizeLearnMode((this.draft.learnMode ?? this.settings.learnMode) as LearnMode | undefined)
    }
    this.draft = payload
    this.errors = this.validateDraft()
    if (Object.keys(this.errors).length > 0) {
      this.errors._global = this.errors._global || '请先修正有问题的字段，再保存设置'
      return
    }
    const restartingBatch = this.willRefreshActiveBatch()
    this.saving = true
    try {
      if (wsClient.isConnected()) {
        await wsClient.sendSettingsUpdate(payload)
      } else {
        const updated = await api.settings.update(payload)
        actions.setSettings(updated)
        if (restartingBatch) {
          actions.setStudyGroup(null)
          actions.setSettingsLocked(false)
        }
        try {
          const summary = await api.study.summary(updated.currentWordbookId)
          actions.setSummary(summary)
        } catch {
          // Keep the updated settings locally even if summary refresh fails.
        }
      }
      actions.addToast(
        restartingBatch
          ? '设置已保存，当前批次会按新配置重新整理'
          : '设置已保存',
        'success'
      )
    } catch (error) {
      if (error instanceof ApiError) {
        this.errors = error.fieldErrors || { _global: error.message }
      } else {
        this.errors = { _global: '保存失败，请稍后重试' }
      }
    } finally {
      this.saving = false
    }
  }

  private renderPill<T extends string>(
    options: { value: T; label: string }[],
    current: T | undefined,
    field: keyof UserSettingsResp
  ) {
    const locked = this.isLocked(field)
    return html`
      <div class="settings-pill ${locked ? 'locked' : ''}">
        ${options.map((option) => html`
          <button
            class="settings-pill-opt ${current === option.value ? 'active' : ''}"
            ?disabled=${locked}
            @click=${() => this.updateField(field, option.value as UserSettingsResp[typeof field])}
          >${option.label}</button>
        `)}
      </div>
    `
  }

  private renderToggle(value: 0 | 1 | undefined, field: keyof UserSettingsResp, locked = false) {
    const on = (value ?? 0) === 1
    return html`
      <button
        class="settings-toggle ${on ? 'on' : ''} ${locked ? 'locked' : ''}"
        role="switch"
        aria-checked=${on}
        ?disabled=${locked}
        @click=${() => this.updateField(field, (on ? 0 : 1) as UserSettingsResp[typeof field])}
      >
        <span class="settings-toggle-thumb"></span>
      </button>
    `
  }

  private renderSwitchControl(value: 0 | 1 | undefined, field: keyof UserSettingsResp, locked = false) {
    const on = (value ?? 0) === 1
    return html`
      <div class="settings-switcher ${on ? 'is-on' : ''}">
        <span class="settings-switcher-state">${on ? '已开启' : '已关闭'}</span>
        ${this.renderToggle(value, field, locked)}
      </div>
    `
  }

  private renderThemeControl() {
    const resolvedTheme =
      this.theme === 'system'
        ? (window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
        : this.theme
    const summary =
      this.theme === 'system'
        ? `当前跟随系统，设备为${resolvedTheme === 'dark' ? '深色' : '浅色'}`
        : `当前固定为${this.theme === 'dark' ? '深色' : '浅色'}`
    const options: Array<{ value: ThemePreference; label: string; description: string; icon: unknown }> = [
      { value: 'system', label: '系统', description: '自动跟随设备外观', icon: iconMonitor },
      { value: 'light', label: '浅色', description: '适合白天与高亮环境', icon: iconSun },
      { value: 'dark', label: '深色', description: '降低夜间眩光和刺激', icon: iconMoon }
    ]

    return html`
      <div class="settings-theme-selector">
        <div class="settings-theme-grid">
          ${options.map((option) => {
            const active = this.theme === option.value
            return html`
              <button
                type="button"
                class="settings-theme-option ${active ? 'active' : ''}"
                @click=${() => this.setTheme(option.value)}
                aria-pressed=${active ? 'true' : 'false'}
              >
                <span class="settings-theme-option-icon" aria-hidden="true">${option.icon}</span>
                <span class="settings-theme-option-copy">
                  <strong>${option.label}</strong>
                  <small>${option.description}</small>
                </span>
                ${active ? html`<span class="settings-theme-option-state">当前</span>` : nothing}
              </button>
            `
          })}
        </div>
        <p class="settings-theme-note">${summary}</p>
      </div>
    `
  }

  private renderFieldCard(options: {
    title: string
    description: string
    control: unknown
    error?: string
    locked?: boolean
    wide?: boolean
  }) {
    const { title, description, control, error, locked = false, wide = false } = options
    return html`
      <section class="settings-field-card ${wide ? 'settings-field-card--wide' : ''} ${locked ? 'is-locked' : ''} ${error ? 'has-error' : ''}">
        <div class="settings-field-copy">
          <div class="settings-field-title-row">
            <h3 class="settings-field-title">${title}</h3>
            ${locked ? html`<span class="settings-inline-badge">已锁定</span>` : nothing}
          </div>
          <p class="settings-field-description">${description}</p>
        </div>
        <div class="settings-field-control">${control}</div>
        ${error ? html`<p class="settings-field-error">${error}</p>` : nothing}
      </section>
    `
  }

  private renderPickerModal() {
    const picker = this.picker
    if (!picker) return nothing
    const isNumber = picker.kind === 'number'
    const presets = picker.presets
    const currentValue = isNumber
      ? picker.formatter?.(picker.value) ?? this.formatNumberValue(picker.value, picker.unit)
      : picker.value
    const customInputMode = isNumber && picker.step < 1 ? 'decimal' : 'numeric'

    return html`
      <div class="settings-picker-overlay" @click=${() => this.closePicker()}>
        <section class="settings-picker-modal" @click=${(event: Event) => event.stopPropagation()}>
          <div class="settings-picker-head">
            <div class="settings-picker-copy">
              <span class="settings-picker-kicker">设置选择</span>
              <h3 class="settings-picker-title">${picker.title}</h3>
              <p class="settings-picker-description">${picker.description}</p>
            </div>
            <button type="button" class="settings-picker-close" @click=${() => this.closePicker()} aria-label="关闭">
              ${iconX}
            </button>
          </div>

          <div class="settings-picker-current">
            <span>当前值</span>
            <strong>${currentValue}</strong>
          </div>

          <div class="settings-picker-section">
            <span class="settings-picker-label">常用选项</span>
            <div class="settings-picker-options">
              ${presets.map((preset) => {
                const label = typeof preset === 'number'
                  ? isNumber
                    ? picker.formatter?.(preset) ?? this.formatNumberValue(preset, picker.unit)
                    : String(preset)
                  : preset
                const active = preset === picker.value
                return html`
                  <button
                    type="button"
                    class="settings-picker-option ${active ? 'active' : ''}"
                    @click=${() => this.applyPickerPreset(preset)}
                  >
                    ${label}
                  </button>
                `
              })}
            </div>
          </div>

          <div class="settings-picker-section">
            <span class="settings-picker-label">自定义输入</span>
            <div class="settings-picker-custom">
              <input
                class="settings-text-input settings-picker-input"
                type=${isNumber ? 'number' : 'text'}
                inputmode=${isNumber ? customInputMode : 'text'}
                step=${isNumber ? String(picker.step) : nothing}
                min=${isNumber ? String(picker.min) : nothing}
                max=${isNumber ? String(picker.max) : nothing}
                placeholder=${picker.placeholder}
                .value=${this.pickerDraft}
                @input=${(event: Event) => {
                  this.pickerDraft = (event.target as HTMLInputElement).value
                  if (this.pickerError) this.pickerError = ''
                }}
                @keydown=${(event: KeyboardEvent) => {
                  if (event.key === 'Enter') {
                    event.preventDefault()
                    this.applyPickerCustom()
                  }
                }}
              />
              ${picker.kind === 'text'
                ? html`<p class="settings-picker-hint">使用英文单位：m 表示分钟、h 表示小时、d 表示天，例如 10m,30m,1d。</p>`
                : html`<p class="settings-picker-hint">仅允许保存 ${picker.min} 到 ${picker.max} 之间的数值。</p>`}
            </div>
          </div>

          ${this.pickerError ? html`<p class="settings-picker-error">${this.pickerError}</p>` : nothing}

          <div class="settings-picker-actions">
            <button type="button" class="btn ghost" @click=${() => this.closePicker()}>取消</button>
            <button type="button" class="btn primary" @click=${() => this.applyPickerCustom()}>保存选择</button>
          </div>
        </section>
      </div>
    `
  }

  private renderPanelHead(title: string, description: string, note?: string) {
    return html`
      <div class="settings-panel-head">
        <div class="settings-panel-copy">
          <h2 class="settings-panel-title">${title}</h2>
          <p class="settings-panel-description">${description}</p>
        </div>
        ${note ? html`<span class="settings-panel-note">${note}</span>` : nothing}
      </div>
    `
  }

  private renderWordbookSection(data: UserSettingsResp, currentWordbook: WordbookItemResp | undefined) {
    const totalWords = Math.max(currentWordbook?.totalWords ?? 0, 0)
    const reviewStageWords = Math.max(currentWordbook?.reviewStageWords ?? 0, 0)
    const progress = totalWords > 0 ? Math.min(reviewStageWords / totalWords, 1) : 0
    const progressPercent = Math.round(progress * 100)
    const dueCount = this.summary?.dueCount ?? 0
    const newAvailableCount = this.summary?.newAvailableCount ?? 0
    const accentHue = currentWordbook ? (currentWordbook.id * 37) % 360 : 210
    const currentLetter = (currentWordbook?.name?.trim()?.charAt(0) ?? '词').toUpperCase()

    return html`
      <section class="settings-section-card">
        <div class="settings-wordbook-showcase">
          <div class="settings-wordbook-overview">
            <div class="settings-wordbook-overview-copy">
              <h2 class="settings-wordbook-overview-title">当前词书</h2>
              <p class="settings-wordbook-overview-description">
                切换后，首页、学习页和单词列表都会使用这本词书。
              </p>
            </div>
            <div class="settings-wordbook-overview-meta">
              <span class="settings-wordbook-overview-pill">当前模式 · ${this.normalizeLearnMode(data.learnMode) === 'A4' ? 'A4' : '卡片'}</span>
              <span class="settings-wordbook-overview-pill">批次大小 · ${data.groupSize}</span>
            </div>
          </div>

          <div class="settings-wordbook-highlight">
            <article class="settings-wordbook-feature">
              <div
                class="settings-wordbook-feature-art"
                style="background:linear-gradient(145deg,hsl(${accentHue},68%,62%),hsl(${(accentHue + 24) % 360},72%,48%))"
              >
                ${currentLetter}
              </div>
              <div class="settings-wordbook-feature-body">
                <div class="settings-wordbook-feature-head">
                  <strong class="settings-wordbook-feature-title">${currentWordbook?.name ?? '未选择词书'}</strong>
                  <span class="settings-wordbook-feature-meta">${currentWordbook?.level || '未分类'}</span>
                </div>
                <div class="settings-wordbook-progress-wrap">
                  <div class="settings-wordbook-progress-track">
                    <span class="settings-wordbook-progress-fill" style=${`width:${progressPercent}%`}></span>
                  </div>
                  <div class="settings-wordbook-progress-label">
                    <span>${reviewStageWords} / ${totalWords} 已进入复习阶段</span>
                    <strong>${progressPercent}%</strong>
                  </div>
                </div>
              </div>
            </article>

            <div class="settings-wordbook-stat-grid">
              <article class="settings-wordbook-stat-card">
                <span class="settings-wordbook-stat-label">待复习词数</span>
                <strong class="settings-wordbook-stat-value">${dueCount}</strong>
                <span class="settings-wordbook-stat-meta">当前词书</span>
              </article>
              <article class="settings-wordbook-stat-card">
                <span class="settings-wordbook-stat-label">新词可学</span>
                <strong class="settings-wordbook-stat-value">${newAvailableCount}</strong>
                <span class="settings-wordbook-stat-meta">当前词书</span>
              </article>
            </div>
          </div>
        </div>

        <div class="settings-wordbook-switch-area">
          <div class="settings-wordbook-switch-head">
            <h3 class="settings-panel-title">切换词书</h3>
            ${currentWordbook ? html`<span class="settings-panel-note">${currentWordbook.totalWords} 词</span>` : nothing}
          </div>
        ${this.wordbooks.length === 0
          ? html`<div class="settings-empty-card">当前还没有可用词书，请先回到词书管理页检查数据。</div>`
          : html`
              <div class="settings-wordbook-grid settings-wordbook-grid--studio">
                ${this.wordbooks.map((wordbook) => {
                  const selected = data.currentWordbookId === wordbook.id
                  const hue = (wordbook.id * 37) % 360
                  return html`
                    <button
                      type="button"
                      class="settings-wordbook-card ${selected ? 'selected' : ''}"
                      @click=${() => this.updateField('currentWordbookId', wordbook.id)}
                    >
                      <span class="settings-wordbook-card-top">
                        <span class="settings-wordbook-art" style="background:linear-gradient(145deg,hsl(${hue},72%,62%),hsl(${(hue + 35) % 360},78%,48%))"></span>
                        ${selected ? html`<span class="settings-wordbook-flag">当前使用</span>` : nothing}
                      </span>
                      <span class="settings-wordbook-name">${wordbook.name}</span>
                      <span class="settings-wordbook-meta">${wordbook.level || '未分类'} · ${wordbook.totalWords} 词</span>
                    </button>
                  `
                })}
              </div>
            `}
        </div>
      </section>
    `
  }

  private renderPlanSection(data: UserSettingsResp) {
    const timeZoneOptions = this.getTimeZoneOptions(data.timezoneId)
    const selectedTimeZone = this.describeTimeZone(data.timezoneId)
    const manualTimeZoneOptions = Array.from(
      new Map([...timeZoneOptions.common, ...timeZoneOptions.all].map((zone) => [zone.value, zone])).values()
    )
    return html`
      <section class="settings-section-card">
        ${this.renderPanelHead('学习节奏', '调整批次大小、提前窗口、换日时间和时区。')}
        <div class="settings-field-grid">
          ${this.renderFieldCard({
            title: '批次大小',
            description: '每次开始学习时准备多少个单词。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.groupSize, '词'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'groupSize',
                title: '批次大小',
                description: '每次开始学习时准备多少个单词。',
                value: data.groupSize,
                presets: [10, 15, 20, 25, 30, 40, 50],
                min: 1,
                max: 200,
                step: 1,
                unit: '词',
                placeholder: '输入 1 到 200'
              }),
              disabled: this.isLocked('groupSize')
            }),
            error: this.errors.groupSize,
            locked: this.isLocked('groupSize')
          })}
          ${this.renderFieldCard({
            title: '提前学习窗口',
            description: '把即将到期的复习提前纳入当前批次。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.learnAheadMinutes, '分钟'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'learnAheadMinutes',
                title: '提前学习窗口',
                description: '把即将到期的复习提前纳入当前批次。',
                value: data.learnAheadMinutes,
                presets: [0, 5, 10, 20, 30, 45, 60],
                min: 0,
                max: 60,
                step: 1,
                unit: '分钟',
                placeholder: '输入 0 到 60'
              }),
              disabled: this.isLocked('learnAheadMinutes')
            }),
            error: this.errors.learnAheadMinutes,
            locked: this.isLocked('learnAheadMinutes')
          })}
          ${this.renderFieldCard({
            title: '允许跳过复习',
            description: '开启后，学习页可以跳过当前复习项。',
            control: this.renderSwitchControl(data.allowSkipReview, 'allowSkipReview')
          })}
          ${this.renderFieldCard({
            title: '换日时间',
            description: '统计和到期判断从这个整点开始切到新的一天。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.dayStartHour, '点'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'dayStartHour',
                title: '换日时间',
                description: '统计和到期判断从这个整点开始切到新的一天。',
                value: data.dayStartHour,
                presets: [0, 2, 4, 6, 8, 10, 12],
                min: 0,
                max: 12,
                step: 1,
                unit: '点',
                placeholder: '输入 0 到 12'
              })
            }),
            error: this.errors.dayStartHour
          })}
          ${this.renderFieldCard({
            title: '时区',
            description: '参考系统设置，优先自动识别当前设备时区；关闭后再手动切换。',
            control: html`
              <div class="settings-timezone-picker">
                ${this.timeZoneAuto
                  ? html`
                      <div class="settings-timezone-auto-card">
                        <div class="settings-timezone-auto-head">
                          <div class="settings-timezone-auto-copy">
                            <span class="settings-timezone-current-label">当前自动识别</span>
                            <strong class="settings-timezone-current-value">${selectedTimeZone.country} · ${selectedTimeZone.city}</strong>
                          </div>
                          <button
                            type="button"
                            class="settings-toggle ${this.timeZoneAuto ? 'on' : ''}"
                            role="switch"
                            aria-checked=${this.timeZoneAuto}
                            @click=${() => this.setTimeZoneAuto(!this.timeZoneAuto)}
                          >
                            <span class="settings-toggle-thumb"></span>
                          </button>
                        </div>
                      </div>
                    `
                  : html`
                      <div class="settings-timezone-manual">
                        <div class="settings-timezone-mode">
                          <div class="settings-timezone-mode-copy">
                            <strong>自动设置时区</strong>
                            <span>关闭后再手动切换到其他时区。</span>
                          </div>
                          <button
                            type="button"
                            class="settings-toggle ${this.timeZoneAuto ? 'on' : ''}"
                            role="switch"
                            aria-checked=${this.timeZoneAuto}
                            @click=${() => this.setTimeZoneAuto(!this.timeZoneAuto)}
                          >
                            <span class="settings-toggle-thumb"></span>
                          </button>
                        </div>

                        <div class="settings-timezone-current">
                          <span class="settings-timezone-current-label">当前手动设置</span>
                          <strong class="settings-timezone-current-value">${selectedTimeZone.country} · ${selectedTimeZone.city}</strong>
                        </div>

                        <label class="settings-timezone-search-wrap">
                          <span class="settings-timezone-search-label">搜索时区</span>
                          <input
                            class="settings-text-input settings-text-input--wide settings-timezone-search"
                            type="search"
                            placeholder="输入国家或城市，例如 中国 / 东京 / New York"
                            .value=${this.timeZoneQuery}
                            @input=${(e: Event) => {
                              this.timeZoneQuery = (e.target as HTMLInputElement).value
                            }}
                          />
                        </label>

                        ${manualTimeZoneOptions.length > 0
                          ? html`
                              <div class="settings-timezone-option-list">
                                ${manualTimeZoneOptions.slice(0, this.timeZoneQuery.trim() ? 24 : 12).map((zone) => html`
                                  <button
                                    type="button"
                                    class="settings-timezone-option ${zone.value === data.timezoneId ? 'active' : ''}"
                                    @click=${() => this.updateField('timezoneId', zone.value)}
                                  >
                                    <span class="settings-timezone-option-copy">
                                      <strong>${zone.label}</strong>
                                    </span>
                                  </button>
                                `)}
                              </div>
                            `
                          : html`<div class="settings-timezone-empty">没有找到匹配的时区，请换一个国家、城市或英文关键词。</div>`}
                      </div>
                    `}
              </div>
            `,
            error: this.errors.timezoneId,
            wide: true
          })}
        </div>
      </section>
    `
  }

  private renderDisplaySection(data: UserSettingsResp) {
    return html`
      <section class="settings-section-card">
        ${this.renderPanelHead('显示与模式', '设置外观、首页默认模式，以及列表和 A4 页面的默认展示方式。')}
        <div class="settings-field-grid">
          ${this.renderFieldCard({
            title: '默认学习模式',
            description: '从首页进入学习时默认打开哪种模式。',
            control: this.renderPill([
              { value: 'CARD', label: '卡片' },
              { value: 'A4', label: 'A4' }
            ], this.normalizeLearnMode(data.learnMode), 'learnMode')
          })}
          ${this.renderFieldCard({
            title: 'A4 展示方式',
            description: 'A4 页面是逐步展开还是直接整页显示。',
            control: this.renderPill([
              { value: 'STEP', label: '逐步展开' },
              { value: 'FULL', label: '整页显示' }
            ], data.a4DisplayMode, 'a4DisplayMode')
          })}
          ${this.renderFieldCard({
            title: 'A4中文提示框',
            description: '控制 A4 模式中文提示弹窗停留的秒数。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.a4PopupSeconds, '秒'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'a4PopupSeconds',
                title: 'A4中文提示框',
                description: '控制 A4 模式中文提示弹窗停留的秒数。',
                value: data.a4PopupSeconds,
                presets: [2, 3, 5, 8, 10, 15],
                min: 1,
                max: 60,
                step: 1,
                unit: '秒',
                placeholder: '输入 1 到 60'
              })
            }),
            error: this.errors.a4PopupSeconds
          })}
          ${this.renderFieldCard({
            title: '列表每页数量',
            description: '控制单词列表单页显示的数量。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.listPageSize, '条'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'listPageSize',
                title: '列表每页数量',
                description: '控制单词列表单页显示的数量。',
                value: data.listPageSize,
                presets: [20, 30, 50, 80, 100, 150, 200],
                min: 10,
                max: 200,
                step: 1,
                unit: '条',
                placeholder: '输入 10 到 200'
              })
            }),
            error: this.errors.listPageSize
          })}
          ${this.renderFieldCard({
            title: '发音偏好',
            description: '播放音频时优先使用的发音。',
            control: this.renderPill([
              { value: 'US', label: '美音' },
              { value: 'UK', label: '英音' }
            ], data.voicePreference, 'voicePreference')
          })}
          ${this.renderFieldCard({
            title: '自动播放发音',
            description: '进入卡片学习或打开 A4 详情时，自动播放当前发音偏好的读音。',
            control: this.renderSwitchControl(data.autoPlayAudio, 'autoPlayAudio')
          })}
          ${this.renderFieldCard({
            title: '默认隐藏英文',
            description: '进入单词列表时先隐藏英文。',
            control: this.renderSwitchControl(data.listHideWordDefault, 'listHideWordDefault')
          })}
          ${this.renderFieldCard({
            title: '默认隐藏释义',
            description: '进入单词列表时先隐藏释义。',
            control: this.renderSwitchControl(data.listHideMeaningDefault, 'listHideMeaningDefault')
          })}
          ${this.renderFieldCard({
            title: '外观模式',
            description: '在系统、浅色和深色之间切换，调整后立即生效。',
            control: this.renderThemeControl(),
            wide: true
          })}
        </div>
      </section>
    `
  }

  private renderStrategySection(data: UserSettingsResp) {
    return html`
      <section class="settings-section-card">
        ${this.renderPanelHead('FSRS 参数', '调整记忆曲线和步长，保存后会用于后续安排。')}
        <div class="settings-field-grid">
          ${this.renderFieldCard({
            title: '启用 FSRS',
            description: '开启后按 FSRS 规则安排复习间隔。',
            control: this.renderSwitchControl(data.fsrsEnabled, 'fsrsEnabled', this.isLocked('fsrsEnabled')),
            locked: this.isLocked('fsrsEnabled')
          })}
          ${this.renderFieldCard({
            title: '目标记住率',
            description: '数值越高，复习安排会更密。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.fsrsDesiredRetention, '', 2),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'fsrsDesiredRetention',
                title: '目标记住率',
                description: '数值越高，复习安排会更密。',
                value: data.fsrsDesiredRetention,
                presets: [0.8, 0.85, 0.88, 0.9, 0.92, 0.95],
                min: 0.8,
                max: 0.95,
                step: 0.01,
                formatter: (value) => value.toFixed(2),
                placeholder: '输入 0.80 到 0.95'
              })
            }),
            error: this.errors.fsrsDesiredRetention
          })}
          ${this.renderFieldCard({
            title: '最长间隔天数',
            description: '限制一次复习后最多排到多少天以后。',
            control: this.renderPickerTrigger({
              value: this.formatNumberValue(data.fsrsMaxIntervalDays, '天'),
              note: '点击修改',
              onClick: () => this.openNumberPicker({
                kind: 'number',
                field: 'fsrsMaxIntervalDays',
                title: '最长间隔天数',
                description: '限制一次复习后最多排到多少天以后。',
                value: data.fsrsMaxIntervalDays,
                presets: [30, 90, 180, 365, 730, 3650, 36500],
                min: 1,
                max: 36500,
                step: 1,
                unit: '天',
                placeholder: '输入 1 到 36500'
              })
            }),
            error: this.errors.fsrsMaxIntervalDays
          })}
          ${this.renderFieldCard({
            title: 'FSRS 随机扰动',
            description: '避免大量单词挤在同一天到期。',
            control: this.renderSwitchControl(data.fsrsFuzzEnabled, 'fsrsFuzzEnabled')
          })}
          ${this.renderFieldCard({
            title: '新词复习节奏',
            description: '刚学完一个新单词后，系统会按这些时间再次让你看到它，例如 10m,30m 表示 10 分钟后和 30 分钟后各复习一次。',
            control: this.renderPickerTrigger({
              value: data.learningSteps,
              note: '点击选择或自定义',
              onClick: () => this.openTextPicker({
                kind: 'text',
                field: 'learningSteps',
                title: '新词复习节奏',
                description: '刚学完一个新单词后，系统会按这些时间再次让你看到它。',
                value: data.learningSteps,
                presets: ['1m,10m', '10m,30m', '10m,30m,1d', '5m,20m,1d'],
                placeholder: '例如 10m,30m'
              }),
              disabled: this.isLocked('learningSteps')
            }),
            error: this.errors.learningSteps,
            locked: this.isLocked('learningSteps'),
            wide: true
          })}
          ${this.renderFieldCard({
            title: '忘记后复习节奏',
            description: '如果复习时没想起来，系统会按这里的时间重新安排，例如 10m 表示 10 分钟后再学一次。',
            control: this.renderPickerTrigger({
              value: data.relearningSteps,
              note: '点击选择或自定义',
              onClick: () => this.openTextPicker({
                kind: 'text',
                field: 'relearningSteps',
                title: '忘记后复习节奏',
                description: '如果复习时没想起来，系统会按这里的时间重新安排。',
                value: data.relearningSteps,
                presets: ['10m', '10m,1d', '30m,1d', '10m,30m,1d'],
                placeholder: '例如 10m 或 10m,1d'
              }),
              disabled: this.isLocked('relearningSteps')
            }),
            error: this.errors.relearningSteps,
            locked: this.isLocked('relearningSteps'),
            wide: true
          })}
        </div>
      </section>
    `
  }

  private renderLoading(backHref: string) {
    return html`
      <div class="settings-page settings-page--studio">
        <app-header title="学习设置" back-href=${backHref}></app-header>
        <div class="settings-studio">
          <section class="settings-loading-stack">
            <div class="skeleton" style="height: 98px; border-radius: 26px;"></div>
            <div class="skeleton" style="height: 260px; border-radius: 26px;"></div>
            <div class="skeleton" style="height: 280px; border-radius: 26px;"></div>
            <div class="skeleton" style="height: 280px; border-radius: 26px;"></div>
            <div class="skeleton" style="height: 280px; border-radius: 26px;"></div>
          </section>
        </div>
      </div>
    `
  }

  render() {
    const from = new URLSearchParams(window.location.search).get('from')
    const backHref = from === 'dashboard' ? '/dashboard' : from === 'account' ? '/account' : '/'
    const data = this.mergedSettings

    if (!this.settings || !data) {
      return this.renderLoading(backHref)
    }

    const currentWordbook = this.currentWordbook
    const hasChanges = this.getChangedFields().length > 0

    return html`
      <div class="settings-page settings-page--studio">
        <app-header
          title="学习设置"
          back-href=${backHref}
          .rightContent=${hasChanges
            ? html`
                <div class="settings-header-tools">
                  <button class="btn primary settings-save-btn" @click=${() => this.save()} ?disabled=${this.saving}>
                    ${this.saving ? '保存中' : '保存'}
                  </button>
                  <button class="btn ghost settings-reset-btn" @click=${() => this.resetDraft()} ?disabled=${this.saving}>重置</button>
                </div>
              `
            : null}
        ></app-header>

        <div class="settings-studio">
          <div class="settings-main">
            ${this.renderWordbookSection(data, currentWordbook)}
            ${this.renderPlanSection(data)}
            ${this.renderDisplaySection(data)}
            ${this.renderStrategySection(data)}
            ${this.errors._global ? html`<div class="settings-error-banner">${this.errors._global}</div>` : nothing}
          </div>
        </div>
        ${this.renderPickerModal()}
      </div>
    `
  }
}
