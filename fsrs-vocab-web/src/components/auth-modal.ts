/**
 * auth-modal.ts — 登录/注册/找回密码弹窗组件 v4
 *
 * 触发方式：
 *  - 移动端：首页右上角头像 / 未登录时 click
 *  - 桌面端：app-nav「登录/注册」胶囊 click → 触发 open-auth-modal 事件 → 本组件监听
 *
 * 使用：在 app-root 或 index.html 中挂载一次：
 *   <auth-modal></auth-modal>
 *
 * 打开：
 *   document.querySelector('auth-modal')?.open()        // 默认打开登录面板
 *   document.querySelector('auth-modal')?.open('register') // 打开注册面板
 *
 * 布局结构（桌面 ≥ 640px）：
 *   全屏遮罩 + 居中卡片（左38% 渐变品牌区 + 右62% 表单区）
 * 布局结构（移动 < 640px）：
 *   全屏遮罩 + 居中卡片（顶部渐变带 + 下方表单区）
 */

import { LitElement, html, nothing } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { api } from '../services/api'
import { ApiError } from '../services/api-client'
import { actions } from '../state/actions'
import { saveAuth } from '../utils/storage'
import { initAuthenticated } from '../state/init'
import { iconX } from '../utils/icons'
import type { UserProfileResp } from '../types'

type Panel = 'login' | 'register' | 'forgot'

@customElement('auth-modal')
export class AuthModal extends LitElement {
  @state() private visible = false
  @state() private panel: Panel = 'login'
  @state() private loading = false
  @state() private globalError = ''
  @state() private fieldErrors: Record<string, string> = {}

  // Login fields
  @state() private loginAccount = ''
  @state() private loginPassword = ''
  @state() private showPwd = false

  // Register fields
  @state() private regNickname = ''
  @state() private regEmail = ''
  @state() private regPassword = ''
  @state() private regConfirm = ''
  @state() private regCode = ''
  @state() private codeCooldown = 0
  private _codeTimer: ReturnType<typeof setInterval> | null = null

  // Forgot password fields
  @state() private fgEmail = ''
  @state() private fgCode = ''
  @state() private fgPassword = ''
  @state() private fgConfirm = ''
  @state() private fgCodeCooldown = 0
  private _fgCodeTimer: ReturnType<typeof setInterval> | null = null
  private readonly openAuthModalHandler = (e: Event) => {
    const detail = (e as CustomEvent).detail as { panel?: Panel } | undefined
    this.open(detail?.panel ?? 'login')
  }

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    document.addEventListener('open-auth-modal', this.openAuthModalHandler)
  }

  disconnectedCallback() {
    document.removeEventListener('open-auth-modal', this.openAuthModalHandler)
    this._clearTimers()
    super.disconnectedCallback()
  }

  /** 公开方法：打开弹窗 */
  open(panel: Panel = 'login') {
    this.panel = panel
    this.visible = true
    this._clearErrors()
  }

  /** 公开方法：关闭弹窗 */
  close() {
    this.visible = false
    this._clearErrors()
  }

  // ─── Error helpers ─────────────────────────────────────────────────────────

  private _touched = new Set<string>()

  private _clearErrors() {
    this.globalError = ''
    this.fieldErrors = {}
    this._touched.clear()
  }

  /** 单字段校验，返回错误文本或空字符串 */
  private _validateOne(field: string): string {
    switch (field) {
      case 'nickname': {
        const v = this.regNickname.trim()
        if (!v) return '昵称不能为空'
        if (v.length < 2) return '昵称至少 2 个字符'
        if (v.length > 50) return '昵称不能超过 50 个字符'
        return ''
      }
      case 'email': {
        const v = this.regEmail.trim()
        if (!v) return '邮箱不能为空'
        if (!this._isValidEmail(v)) return '邮箱格式不正确'
        return ''
      }
      case 'password': {
        const v = this.regPassword
        if (!v) return '密码不能为空'
        if (v.length < 8) return '密码至少 8 位'
        if (v.length > 72) return '密码不能超过 72 位'
        if (!/[A-Za-z]/.test(v) || !/[0-9]/.test(v)) return '密码须同时包含字母和数字'
        return ''
      }
      case 'confirm': {
        if (!this.regConfirm && !this.regPassword) return ''
        if (this.regPassword !== this.regConfirm) return '两次密码不一致'
        return ''
      }
      case 'code': {
        const v = this.regCode.trim()
        if (!v) return '请填写验证码'
        if (!/^\d{6}$/.test(v)) return '验证码为 6 位数字'
        return ''
      }
      case 'fgEmail': {
        const v = this.fgEmail.trim()
        if (!v) return '邮箱不能为空'
        if (!this._isValidEmail(v)) return '邮箱格式不正确'
        return ''
      }
      case 'fgCode': {
        const v = this.fgCode.trim()
        if (!v) return '请填写验证码'
        if (!/^\d{6}$/.test(v)) return '验证码为 6 位数字'
        return ''
      }
      case 'fgPassword': {
        const v = this.fgPassword
        if (!v) return '密码不能为空'
        if (v.length < 8) return '新密码至少 8 位'
        if (v.length > 72) return '密码不能超过 72 位'
        if (!/[A-Za-z]/.test(v) || !/[0-9]/.test(v)) return '密码须同时包含字母和数字'
        return ''
      }
      case 'fgConfirm': {
        if (!this.fgConfirm && !this.fgPassword) return ''
        if (this.fgPassword !== this.fgConfirm) return '两次密码不一致'
        return ''
      }
      default: return ''
    }
  }

  /** 离开字段时调用：标记已触碰 + 立即校验 */
  private _touchField(field: string) {
    this._touched.add(field)
    const err = this._validateOne(field)
    if (err) {
      this.fieldErrors = { ...this.fieldErrors, [field]: err }
    } else {
      const next = { ...this.fieldErrors }
      delete next[field]
      this.fieldErrors = next
    }
  }

  /** 输入时调用：仅在已触碰过的字段上更新错误 */
  private _liveField(...fields: string[]) {
    let changed = false
    const next = { ...this.fieldErrors }
    for (const field of fields) {
      if (!this._touched.has(field)) continue
      const err = this._validateOne(field)
      if (err) { next[field] = err } else { delete next[field] }
      changed = true
    }
    if (changed) this.fieldErrors = next
  }

  private _handleApiError(err: unknown) {
    if (err instanceof ApiError) {
      if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
        this.fieldErrors = err.fieldErrors
        this.globalError = ''
      } else {
        this.globalError = err.message
        this.fieldErrors = {}
      }
    } else {
      this.globalError = '请求失败，请稍后重试。'
    }
  }

  private _clearTimers() {
    if (this._codeTimer) clearInterval(this._codeTimer)
    if (this._fgCodeTimer) clearInterval(this._fgCodeTimer)
  }

  private async _completeAuth(accessToken: string, profile: UserProfileResp) {
    saveAuth(accessToken, true)
    actions.setAuthToken(accessToken, true)
    actions.setProfile(profile)
    await initAuthenticated(accessToken)
    this.close()
  }

  // ─── Countdown helper for email code buttons ────────────────────────────────

  private _startCooldown(
    setter: (v: number) => void,
    timerRef: { val: ReturnType<typeof setInterval> | null }
  ) {
    let secs = 60
    setter(secs)
    timerRef.val = setInterval(() => {
      secs--
      setter(secs)
      if (secs <= 0) {
        clearInterval(timerRef.val!)
        timerRef.val = null
      }
    }, 1000)
  }

  // ─── Submit handlers ───────────────────────────────────────────────────────

  private async _submitLogin() {
    this._clearErrors()
    if (!this.loginAccount.trim() || !this.loginPassword) {
      this.globalError = '账号和密码不能为空。'
      return
    }
    this.loading = true
    try {
      const resp = await api.auth.login({ account: this.loginAccount.trim(), password: this.loginPassword })
      await this._completeAuth(resp.accessToken, resp.profile)
    } catch (err) {
      this._handleApiError(err)
    } finally {
      this.loading = false
    }
  }

  private _isValidEmail(email: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email)
  }

  private async _sendRegCode() {
    const email = this.regEmail.trim()
    if (!email) {
      this.fieldErrors = { ...this.fieldErrors, email: '请先填写邮箱' }
      return
    }
    if (!this._isValidEmail(email)) {
      this.fieldErrors = { ...this.fieldErrors, email: '邮箱格式不正确' }
      return
    }
    try {
      await api.auth.sendEmailCode({ email, purpose: 'REGISTER' })
      const timer = { val: null as ReturnType<typeof setInterval> | null }
      this._startCooldown((v) => { this.codeCooldown = v }, timer)
      this._codeTimer = timer.val
    } catch (err) {
      this._handleApiError(err)
    }
  }

  private async _submitRegister() {
    this._clearErrors()
    const errors: Record<string, string> = {}

    for (const field of ['nickname', 'email', 'password', 'confirm', 'code'] as const) {
      const msg = this._validateOne(field)
      if (msg) errors[field] = msg
    }

    if (Object.keys(errors).length > 0) {
      this.fieldErrors = errors
      return
    }

    const nickname = this.regNickname.trim()
    const email = this.regEmail.trim()
    const code = this.regCode.trim()

    this.loading = true
    try {
      const resp = await api.auth.register({ nickname, email, password: this.regPassword, code })
      await this._completeAuth(resp.accessToken, resp.profile)
    } catch (err) {
      this._handleApiError(err)
    } finally {
      this.loading = false
    }
  }

  private async _sendFgCode() {
    const email = this.fgEmail.trim()
    if (!email) {
      this.fieldErrors = { ...this.fieldErrors, fgEmail: '请先填写邮箱' }
      return
    }
    if (!this._isValidEmail(email)) {
      this.fieldErrors = { ...this.fieldErrors, fgEmail: '邮箱格式不正确' }
      return
    }
    try {
      await api.auth.sendEmailCode({ email, purpose: 'RESET_PWD' })
      const timer = { val: null as ReturnType<typeof setInterval> | null }
      this._startCooldown((v) => { this.fgCodeCooldown = v }, timer)
      this._fgCodeTimer = timer.val
    } catch (err) {
      this._handleApiError(err)
    }
  }

  private async _submitForgot() {
    this._clearErrors()
    const errors: Record<string, string> = {}

    for (const field of ['fgEmail', 'fgCode', 'fgPassword', 'fgConfirm'] as const) {
      const msg = this._validateOne(field)
      if (msg) errors[field] = msg
    }

    if (Object.keys(errors).length > 0) {
      this.fieldErrors = errors
      return
    }

    const email = this.fgEmail.trim()
    const code = this.fgCode.trim()

    this.loading = true
    try {
      await api.auth.resetPassword({ email, code, newPassword: this.fgPassword })
      this.panel = 'login'
      this._clearErrors()
      this.loginAccount = email
    } catch (err) {
      this._handleApiError(err)
    } finally {
      this.loading = false
    }
  }

  // ─── Render ────────────────────────────────────────────────────────────────

  render() {
    if (!this.visible) return nothing

    return html`
      <!-- Backdrop -->
      <div
        class="auth-backdrop"
        @click=${(e: MouseEvent) => { if (e.target === e.currentTarget) this.close() }}
        role="dialog"
        aria-modal="true"
        aria-label="登录/注册"
      >
        <!-- Modal card -->
        <div class="auth-modal" @click=${(e: MouseEvent) => e.stopPropagation()}>
          <!-- Left brand area (desktop only) -->
          <div class="auth-modal-brand" aria-hidden="true">
            <span class="auth-brand-logo"></span>
            <span class="auth-brand-name">FSRS Vocab</span>
            <span class="auth-brand-sub">科学间隔重复 · 高效记忆</span>
          </div>

          <!-- Right form area -->
          <div class="auth-modal-form">
            <!-- Close button -->
            <button class="auth-close-btn" @click=${this.close} aria-label="关闭">
              ${iconX}
            </button>

            ${this.panel === 'login'    ? this._renderLogin()    : nothing}
            ${this.panel === 'register' ? this._renderRegister() : nothing}
            ${this.panel === 'forgot'   ? this._renderForgot()   : nothing}
          </div>
        </div>
      </div>
    `
  }

  // ─── Panel: Login ─────────────────────────────────────────────────────────

  private _renderLogin() {
    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">欢迎回来</h2>
        <p class="auth-subtitle">登录以同步学习进度</p>

        ${this._renderTabs()}
        ${this._renderGlobalError()}

        <div class="auth-field-group">
          <input
            class="auth-input${this.fieldErrors['account'] ? ' auth-input--error' : ''}"
            type="text"
            placeholder="昵称或邮箱"
            autocomplete="username"
            .value=${this.loginAccount}
            @input=${(e: InputEvent) => { this.loginAccount = (e.target as HTMLInputElement).value }}
            @keydown=${(e: KeyboardEvent) => { if (e.key === 'Enter') void this._submitLogin() }}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['account'] ? html`<span class="auth-field-error">${this.fieldErrors['account']}</span>` : nothing}

          <div class="auth-input-wrap">
            <input
              class="auth-input${this.fieldErrors['password'] ? ' auth-input--error' : ''}"
              type=${this.showPwd ? 'text' : 'password'}
              placeholder="密码"
              autocomplete="current-password"
              .value=${this.loginPassword}
              @input=${(e: InputEvent) => { this.loginPassword = (e.target as HTMLInputElement).value }}
              @keydown=${(e: KeyboardEvent) => { if (e.key === 'Enter') void this._submitLogin() }}
              ?disabled=${this.loading}
            />
            <button
              type="button"
              class="auth-pwd-toggle"
              @click=${() => { this.showPwd = !this.showPwd }}
              aria-label=${this.showPwd ? '隐藏密码' : '显示密码'}
            >${this.showPwd ? '🙈' : '👁'}</button>
          </div>
          ${this.fieldErrors['password'] ? html`<span class="auth-field-error">${this.fieldErrors['password']}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.loading ? ' auth-submit--loading' : ''}"
          @click=${() => void this._submitLogin()}
          ?disabled=${this.loading}
        >
          ${this.loading ? '登录中…' : '登　录'}
        </button>

        <p class="auth-footer-link">
          <button class="auth-text-btn" @click=${() => { this.panel = 'forgot'; this._clearErrors() }}>
            忘记密码？
          </button>
        </p>
      </div>
    `
  }

  // ─── Panel: Register ──────────────────────────────────────────────────────

  private _renderRegister() {
    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">创建账号</h2>
        <p class="auth-subtitle">注册以保存学习进度</p>

        ${this._renderTabs()}
        ${this._renderGlobalError()}

        <div class="auth-field-group auth-field-group--scroll">
          <input
            class="auth-input${this.fieldErrors['nickname'] ? ' auth-input--error' : ''}"
            type="text"
            placeholder="昵称（2~20 个字符）"
            autocomplete="nickname"
            .value=${this.regNickname}
            @input=${(e: InputEvent) => { this.regNickname = (e.target as HTMLInputElement).value; this._liveField('nickname') }}
            @blur=${() => this._touchField('nickname')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['nickname'] ? html`<span class="auth-field-error">${this.fieldErrors['nickname']}</span>` : nothing}

          <input
            class="auth-input${this.fieldErrors['email'] ? ' auth-input--error' : ''}"
            type="email"
            placeholder="邮箱（用于接收验证码）"
            autocomplete="email"
            .value=${this.regEmail}
            @input=${(e: InputEvent) => { this.regEmail = (e.target as HTMLInputElement).value; this._liveField('email') }}
            @blur=${() => this._touchField('email')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['email'] ? html`<span class="auth-field-error">${this.fieldErrors['email']}</span>` : nothing}

          <input
            class="auth-input${this.fieldErrors['password'] ? ' auth-input--error' : ''}"
            type="password"
            placeholder="密码（至少 8 位）"
            autocomplete="new-password"
            .value=${this.regPassword}
            @input=${(e: InputEvent) => { this.regPassword = (e.target as HTMLInputElement).value; this._liveField('password', 'confirm') }}
            @blur=${() => this._touchField('password')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['password'] ? html`<span class="auth-field-error">${this.fieldErrors['password']}</span>` : nothing}

          <input
            class="auth-input${this.fieldErrors['confirm'] ? ' auth-input--error' : ''}"
            type="password"
            placeholder="确认密码"
            autocomplete="new-password"
            .value=${this.regConfirm}
            @input=${(e: InputEvent) => { this.regConfirm = (e.target as HTMLInputElement).value; this._liveField('confirm') }}
            @blur=${() => this._touchField('confirm')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['confirm'] ? html`<span class="auth-field-error">${this.fieldErrors['confirm']}</span>` : nothing}

          <!-- 验证码行 -->
          <div class="auth-code-row">
            <input
              class="auth-input${this.fieldErrors['code'] ? ' auth-input--error' : ''}"
              type="text"
              inputmode="numeric"
              placeholder="6 位数字验证码"
              maxlength="6"
              .value=${this.regCode}
              @input=${(e: InputEvent) => { this.regCode = (e.target as HTMLInputElement).value; this._liveField('code') }}
              @blur=${() => this._touchField('code')}
              ?disabled=${this.loading}
            />
            <button
              class="auth-code-btn"
              @click=${() => void this._sendRegCode()}
              ?disabled=${this.codeCooldown > 0 || this.loading}
            >
              ${this.codeCooldown > 0 ? `${this.codeCooldown}s 后重试` : '获取验证码'}
            </button>
          </div>
          ${this.fieldErrors['code'] ? html`<span class="auth-field-error">${this.fieldErrors['code']}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.loading ? ' auth-submit--loading' : ''}"
          @click=${() => void this._submitRegister()}
          ?disabled=${this.loading}
        >
          ${this.loading ? '注册中…' : '注　册'}
        </button>

        <p class="auth-footer-link">
          已有账号？
          <button class="auth-text-btn" @click=${() => { this.panel = 'login'; this._clearErrors() }}>去登录</button>
        </p>
      </div>
    `
  }

  // ─── Panel: Forgot Password ───────────────────────────────────────────────

  private _renderForgot() {
    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">重置密码</h2>
        <p class="auth-subtitle">通过邮箱验证重置密码</p>

        ${this._renderGlobalError()}

        <div class="auth-field-group">
          <input
            class="auth-input${this.fieldErrors['fgEmail'] ? ' auth-input--error' : ''}"
            type="email"
            placeholder="注册邮箱"
            autocomplete="email"
            .value=${this.fgEmail}
            @input=${(e: InputEvent) => { this.fgEmail = (e.target as HTMLInputElement).value; this._liveField('fgEmail') }}
            @blur=${() => this._touchField('fgEmail')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['fgEmail'] ? html`<span class="auth-field-error">${this.fieldErrors['fgEmail']}</span>` : nothing}

          <!-- 验证码行 -->
          <div class="auth-code-row">
            <input
              class="auth-input${this.fieldErrors['fgCode'] ? ' auth-input--error' : ''}"
              type="text"
              inputmode="numeric"
              placeholder="6 位数字验证码"
              maxlength="6"
              .value=${this.fgCode}
              @input=${(e: InputEvent) => { this.fgCode = (e.target as HTMLInputElement).value; this._liveField('fgCode') }}
              @blur=${() => this._touchField('fgCode')}
              ?disabled=${this.loading}
            />
            <button
              class="auth-code-btn"
              @click=${() => void this._sendFgCode()}
              ?disabled=${this.fgCodeCooldown > 0 || this.loading}
            >
              ${this.fgCodeCooldown > 0 ? `${this.fgCodeCooldown}s 后重试` : '获取验证码'}
            </button>
          </div>
          ${this.fieldErrors['fgCode'] ? html`<span class="auth-field-error">${this.fieldErrors['fgCode']}</span>` : nothing}

          <input
            class="auth-input${this.fieldErrors['fgPassword'] ? ' auth-input--error' : ''}"
            type="password"
            placeholder="新密码（至少 8 位）"
            autocomplete="new-password"
            .value=${this.fgPassword}
            @input=${(e: InputEvent) => { this.fgPassword = (e.target as HTMLInputElement).value; this._liveField('fgPassword', 'fgConfirm') }}
            @blur=${() => this._touchField('fgPassword')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['fgPassword'] ? html`<span class="auth-field-error">${this.fieldErrors['fgPassword']}</span>` : nothing}

          <input
            class="auth-input${this.fieldErrors['fgConfirm'] ? ' auth-input--error' : ''}"
            type="password"
            placeholder="确认新密码"
            autocomplete="new-password"
            .value=${this.fgConfirm}
            @input=${(e: InputEvent) => { this.fgConfirm = (e.target as HTMLInputElement).value; this._liveField('fgConfirm') }}
            @blur=${() => this._touchField('fgConfirm')}
            ?disabled=${this.loading}
          />
          ${this.fieldErrors['fgConfirm'] ? html`<span class="auth-field-error">${this.fieldErrors['fgConfirm']}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.loading ? ' auth-submit--loading' : ''}"
          @click=${() => void this._submitForgot()}
          ?disabled=${this.loading}
        >
          ${this.loading ? '提交中…' : '重置密码'}
        </button>

        <p class="auth-footer-link">
          <button class="auth-text-btn" @click=${() => { this.panel = 'login'; this._clearErrors() }}>返回登录</button>
        </p>
      </div>
    `
  }

  // ─── Sub-render helpers ───────────────────────────────────────────────────

  private _renderTabs() {
    return html`
      <div class="auth-tabs" role="tablist">
        <button
          class="auth-tab${this.panel === 'login' ? ' auth-tab--active' : ''}"
          role="tab"
          aria-selected=${this.panel === 'login'}
          @click=${() => { this.panel = 'login'; this._clearErrors() }}
        >登录</button>
        <button
          class="auth-tab${this.panel === 'register' ? ' auth-tab--active' : ''}"
          role="tab"
          aria-selected=${this.panel === 'register'}
          @click=${() => { this.panel = 'register'; this._clearErrors() }}
        >注册</button>
      </div>
    `
  }

  private _renderGlobalError() {
    return this.globalError
      ? html`<p class="auth-error-msg" role="alert">${this.globalError}</p>`
      : nothing
  }
}
