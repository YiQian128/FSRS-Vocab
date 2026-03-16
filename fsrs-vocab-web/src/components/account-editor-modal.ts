import { LitElement, html, nothing } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { api } from '../services/api'
import { ApiError } from '../services/api-client'
import { wsClient } from '../services/ws-client'
import { actions } from '../state/actions'
import { appStore } from '../state/store'
import { saveAuth } from '../utils/storage'
import { iconX } from '../utils/icons'

type EditorDialog = 'nickname' | 'password' | 'email'

const EMAIL_PATTERN = /^[^@\s]+@[^@\s]+\.[^@\s]+$/
const NICKNAME_MIN_LENGTH = 2
const NICKNAME_MAX_LENGTH = 50
const PASSWORD_MIN_LENGTH = 8
const PASSWORD_MAX_LENGTH = 72

@customElement('account-editor-modal')
export class AccountEditorModal extends LitElement {
  @state() private visible = false
  @state() private dialog: EditorDialog = 'nickname'
  @state() private profile = appStore.getState().auth.profile
  @state() private globalError = ''
  @state() private fieldErrors: Record<string, string> = {}
  @state() private nicknameInput = ''
  @state() private savingNickname = false
  @state() private pwdCurrent = ''
  @state() private pwdNew = ''
  @state() private pwdConfirm = ''
  @state() private savingPassword = false
  @state() private emailInput = ''
  @state() private emailCode = ''
  @state() private sendingEmailCode = false
  @state() private savingEmail = false
  @state() private emailCodeCooldown = 0

  private unsubscribe?: () => void
  private emailCodeTimer: ReturnType<typeof setInterval> | null = null

  private readonly openEditorHandler = (event: Event) => {
    const detail = (event as CustomEvent<{ dialog?: EditorDialog }>).detail
    this.open(detail?.dialog ?? 'nickname')
  }

  private readonly escapeHandler = (event: KeyboardEvent) => {
    if (event.key === 'Escape' && this.visible) {
      this.close()
    }
  }

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.profile = state.auth.profile
    })
    document.addEventListener('open-account-editor', this.openEditorHandler)
    window.addEventListener('keydown', this.escapeHandler)
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    document.removeEventListener('open-account-editor', this.openEditorHandler)
    window.removeEventListener('keydown', this.escapeHandler)
    this.clearEmailCooldownTimer()
    super.disconnectedCallback()
  }

  open(dialog: EditorDialog) {
    this.dialog = dialog
    this.visible = true
    this.resetErrors()
    this.savingNickname = false
    this.savingPassword = false

    if (dialog === 'nickname') {
      this.nicknameInput = this.profile?.nickname ?? ''
      return
    }

    if (dialog === 'password') {
      this.pwdCurrent = ''
      this.pwdNew = ''
      this.pwdConfirm = ''
      return
    }

    this.emailInput = ''
    this.emailCode = ''
    this.sendingEmailCode = false
    this.savingEmail = false
  }

  close() {
    this.visible = false
    this.resetErrors()
    this.nicknameInput = ''
    this.savingNickname = false
    this.pwdCurrent = ''
    this.pwdNew = ''
    this.pwdConfirm = ''
    this.savingPassword = false
    this.emailInput = ''
    this.emailCode = ''
    this.sendingEmailCode = false
    this.savingEmail = false
  }

  private resetErrors() {
    this.globalError = ''
    this.fieldErrors = {}
  }

  private clearFieldErrors(...fields: string[]) {
    if (!fields.length) return

    const next = { ...this.fieldErrors }
    let changed = false

    for (const field of fields) {
      if (field in next) {
        delete next[field]
        changed = true
      }
    }

    if (changed) {
      this.fieldErrors = next
    }

    if (this.globalError) {
      this.globalError = ''
    }
  }

  private fieldError(...fields: string[]) {
    for (const field of fields) {
      const message = this.fieldErrors[field]
      if (message) {
        return message
      }
    }
    return ''
  }

  private setApiError(err: unknown, fallback: string) {
    if (err instanceof ApiError) {
      if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
        const next = { ...err.fieldErrors }
        const globalMessage = next._global
        if (globalMessage) {
          delete next._global
          this.globalError = globalMessage
        } else {
          this.globalError = ''
        }
        this.fieldErrors = next
        if (!globalMessage && Object.keys(next).length === 0) {
          this.globalError = err.message || fallback
        }
        return
      }

      this.globalError = err.message || fallback
      return
    }

    this.globalError = err instanceof Error ? err.message : fallback
  }

  private validateNickname() {
    const newNickname = this.nicknameInput.trim()
    const currentNickname = this.profile?.nickname?.trim() ?? ''
    const errors: Record<string, string> = {}

    if (!newNickname) {
      errors.newNickname = '请输入新的昵称'
    } else if (newNickname.length < NICKNAME_MIN_LENGTH || newNickname.length > NICKNAME_MAX_LENGTH) {
      errors.newNickname = `昵称长度需为 ${NICKNAME_MIN_LENGTH}~${NICKNAME_MAX_LENGTH} 个字符`
    } else if (currentNickname && newNickname === currentNickname) {
      errors.newNickname = '新昵称不能与当前昵称相同'
    }

    this.fieldErrors = errors
    return Object.keys(errors).length === 0 ? newNickname : null
  }

  private validatePassword() {
    const currentPassword = this.pwdCurrent
    const newPassword = this.pwdNew
    const confirmPassword = this.pwdConfirm
    const errors: Record<string, string> = {}

    if (!currentPassword) {
      errors.currentPassword = '请输入当前密码'
    }

    if (!newPassword) {
      errors.newPassword = '请输入新密码'
    } else if (newPassword.length < PASSWORD_MIN_LENGTH || newPassword.length > PASSWORD_MAX_LENGTH) {
      errors.newPassword = `新密码长度需为 ${PASSWORD_MIN_LENGTH}~${PASSWORD_MAX_LENGTH} 位`
    } else if (!/[A-Za-z]/.test(newPassword) || !/[0-9]/.test(newPassword)) {
      errors.newPassword = '新密码需同时包含字母和数字'
    } else if (currentPassword && newPassword === currentPassword) {
      errors.newPassword = '新密码不能与当前密码相同'
    }

    if (!confirmPassword) {
      errors.confirmPassword = '请再次输入新密码'
    } else if (newPassword !== confirmPassword) {
      errors.confirmPassword = '两次输入的新密码不一致'
    }

    this.fieldErrors = errors
    if (Object.keys(errors).length > 0) {
      return null
    }

    return { currentPassword, newPassword }
  }

  private validateEmail(requireCode: boolean) {
    const newEmail = this.emailInput.trim()
    const currentEmail = this.profile?.email?.trim() ?? ''
    const code = this.emailCode.trim()
    const errors: Record<string, string> = {}

    if (!newEmail) {
      errors.newEmail = '请输入新的邮箱'
    } else if (!EMAIL_PATTERN.test(newEmail)) {
      errors.newEmail = '邮箱格式不正确'
    } else if (currentEmail && newEmail.toLowerCase() === currentEmail.toLowerCase()) {
      errors.newEmail = '新邮箱不能与当前邮箱相同'
    }

    if (requireCode) {
      if (!code) {
        errors.code = '请输入邮箱验证码'
      } else if (!/^\d{6}$/.test(code)) {
        errors.code = '验证码为 6 位数字'
      }
    }

    this.fieldErrors = errors
    if (Object.keys(errors).length > 0) {
      return null
    }

    return { newEmail, code }
  }

  private clearEmailCooldownTimer() {
    if (this.emailCodeTimer) {
      clearInterval(this.emailCodeTimer)
      this.emailCodeTimer = null
    }
  }

  private startEmailCooldown() {
    this.clearEmailCooldownTimer()
    let seconds = 60
    this.emailCodeCooldown = seconds
    this.emailCodeTimer = setInterval(() => {
      seconds -= 1
      this.emailCodeCooldown = seconds
      if (seconds <= 0) {
        this.clearEmailCooldownTimer()
      }
    }, 1000)
  }

  private get emailCodeButtonText() {
    if (this.sendingEmailCode) {
      return '发送中...'
    }
    if (this.emailCodeCooldown > 0) {
      return `${this.emailCodeCooldown}s 后重试`
    }
    return '获取验证码'
  }

  private async submitNickname() {
    if (this.savingNickname) return

    this.resetErrors()
    const newNickname = this.validateNickname()
    if (!newNickname) return

    this.savingNickname = true
    try {
      const resp = await api.auth.changeNickname({ newNickname })
      const remember = appStore.getState().auth.remember
      saveAuth(resp.accessToken, remember)
      actions.setAuthToken(resp.accessToken, remember)
      actions.setProfile(resp.profile)
      actions.addToast('昵称已更新', 'success')
      this.close()
      void wsClient.connect(resp.accessToken, { force: true })
    } catch (err) {
      this.setApiError(err, '昵称修改失败，请稍后重试')
    } finally {
      this.savingNickname = false
    }
  }

  private async submitPassword() {
    if (this.savingPassword) return

    this.resetErrors()
    const payload = this.validatePassword()
    if (!payload) return

    this.savingPassword = true
    try {
      const resp = await api.auth.changePassword(payload)
      const remember = appStore.getState().auth.remember
      saveAuth(resp.accessToken, remember)
      actions.setAuthToken(resp.accessToken, remember)
      actions.setProfile(resp.profile)
      actions.addToast('密码已更新，其他设备需要重新登录', 'success')
      this.close()
      void wsClient.connect(resp.accessToken, { force: true })
    } catch (err) {
      this.setApiError(err, '密码修改失败，请稍后重试')
    } finally {
      this.savingPassword = false
    }
  }

  private async sendEmailCode() {
    if (this.sendingEmailCode || this.emailCodeCooldown > 0) return

    this.resetErrors()
    const payload = this.validateEmail(false)
    if (!payload) return

    this.sendingEmailCode = true
    try {
      await api.auth.sendEmailCode({ email: payload.newEmail, purpose: 'CHANGE_EMAIL' })
      this.startEmailCooldown()
      actions.addToast('验证码已发送到新邮箱', 'success')
    } catch (err) {
      this.setApiError(err, '验证码发送失败，请稍后重试')
    } finally {
      this.sendingEmailCode = false
    }
  }

  private async submitEmail() {
    if (this.savingEmail) return

    this.resetErrors()
    const payload = this.validateEmail(true)
    if (!payload) return

    this.savingEmail = true
    try {
      const resp = await api.auth.changeEmail({
        newEmail: payload.newEmail,
        code: payload.code
      })
      const remember = appStore.getState().auth.remember
      saveAuth(resp.accessToken, remember)
      actions.setAuthToken(resp.accessToken, remember)
      actions.setProfile(resp.profile)
      actions.addToast('邮箱已更新', 'success')
      this.close()
      void wsClient.connect(resp.accessToken, { force: true })
    } catch (err) {
      this.setApiError(err, '邮箱修改失败，请稍后重试')
    } finally {
      this.savingEmail = false
    }
  }

  private renderBrand() {
    const brandTitle =
      this.dialog === 'nickname'
        ? '更新昵称'
        : this.dialog === 'password'
          ? '更新密码'
          : '更新邮箱'

    return html`
      <div class="auth-modal-brand account-editor-brand" aria-hidden="true">
        <span class="auth-brand-logo"></span>
        <span class="auth-brand-name">${brandTitle}</span>
      </div>
    `
  }

  private renderGlobalError() {
    return this.globalError
      ? html`<p class="auth-error-msg" role="alert">${this.globalError}</p>`
      : nothing
  }

  private renderNicknamePanel() {
    const nicknameError = this.fieldError('newNickname', 'nickname')

    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">修改昵称</h2>
        <p class="auth-subtitle">用于页面展示和个人资料识别。</p>
        ${this.renderGlobalError()}

        <div class="auth-field-group">
          <input
            class="auth-input${nicknameError ? ' auth-input--error' : ''}"
            type="text"
            placeholder="昵称（2~50 个字符）"
            autocomplete="nickname"
            .value=${this.nicknameInput}
            @input=${(event: Event) => {
              this.nicknameInput = (event.target as HTMLInputElement).value
              this.clearFieldErrors('newNickname', 'nickname')
            }}
            @keydown=${(event: KeyboardEvent) => {
              if (event.key === 'Enter') {
                void this.submitNickname()
              }
            }}
            ?disabled=${this.savingNickname}
          />
          ${nicknameError ? html`<span class="auth-field-error">${nicknameError}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.savingNickname ? ' auth-submit--loading' : ''}"
          @click=${() => void this.submitNickname()}
          ?disabled=${this.savingNickname}
        >
          ${this.savingNickname ? '保存中...' : '保存昵称'}
        </button>

        <p class="auth-footer-link">
          <button class="auth-text-btn" @click=${() => this.close()}>取消</button>
        </p>
      </div>
    `
  }

  private renderPasswordPanel() {
    const currentError = this.fieldError('currentPassword')
    const newError = this.fieldError('newPassword')
    const confirmError = this.fieldError('confirmPassword')

    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">修改密码</h2>
        <p class="auth-subtitle">修改后，当前设备会自动续签，其他设备会失效。</p>
        ${this.renderGlobalError()}

        <div class="auth-field-group">
          <input
            class="auth-input${currentError ? ' auth-input--error' : ''}"
            type="password"
            placeholder="当前密码"
            autocomplete="current-password"
            .value=${this.pwdCurrent}
            @input=${(event: Event) => {
              this.pwdCurrent = (event.target as HTMLInputElement).value
              this.clearFieldErrors('currentPassword', 'newPassword')
            }}
            ?disabled=${this.savingPassword}
          />
          ${currentError ? html`<span class="auth-field-error">${currentError}</span>` : nothing}

          <input
            class="auth-input${newError ? ' auth-input--error' : ''}"
            type="password"
            placeholder="新密码（8~72 位，包含字母和数字）"
            autocomplete="new-password"
            .value=${this.pwdNew}
            @input=${(event: Event) => {
              this.pwdNew = (event.target as HTMLInputElement).value
              this.clearFieldErrors('newPassword', 'confirmPassword')
            }}
            ?disabled=${this.savingPassword}
          />
          ${newError ? html`<span class="auth-field-error">${newError}</span>` : nothing}

          <input
            class="auth-input${confirmError ? ' auth-input--error' : ''}"
            type="password"
            placeholder="确认新密码"
            autocomplete="new-password"
            .value=${this.pwdConfirm}
            @input=${(event: Event) => {
              this.pwdConfirm = (event.target as HTMLInputElement).value
              this.clearFieldErrors('confirmPassword')
            }}
            @keydown=${(event: KeyboardEvent) => {
              if (event.key === 'Enter') {
                void this.submitPassword()
              }
            }}
            ?disabled=${this.savingPassword}
          />
          ${confirmError ? html`<span class="auth-field-error">${confirmError}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.savingPassword ? ' auth-submit--loading' : ''}"
          @click=${() => void this.submitPassword()}
          ?disabled=${this.savingPassword}
        >
          ${this.savingPassword ? '保存中...' : '保存密码'}
        </button>

        <p class="auth-footer-link">
          <button class="auth-text-btn" @click=${() => this.close()}>取消</button>
        </p>
      </div>
    `
  }

  private renderEmailPanel() {
    const emailError = this.fieldError('newEmail', 'email')
    const codeError = this.fieldError('code')

    return html`
      <div class="auth-form-inner">
        <h2 class="auth-title">修改邮箱</h2>
        <p class="auth-subtitle">新邮箱必须未注册，验证码会发送到新邮箱。</p>
        ${this.renderGlobalError()}

        <div class="auth-field-group">
          <input
            class="auth-input${emailError ? ' auth-input--error' : ''}"
            type="email"
            placeholder="输入新的邮箱地址"
            autocomplete="email"
            .value=${this.emailInput}
            @input=${(event: Event) => {
              this.emailInput = (event.target as HTMLInputElement).value
              this.clearFieldErrors('newEmail', 'email')
            }}
            ?disabled=${this.savingEmail}
          />
          ${emailError ? html`<span class="auth-field-error">${emailError}</span>` : nothing}

          <div class="auth-code-row">
            <input
              class="auth-input${codeError ? ' auth-input--error' : ''}"
              type="text"
              inputmode="numeric"
              placeholder="6 位数字验证码"
              maxlength="6"
              .value=${this.emailCode}
              @input=${(event: Event) => {
                this.emailCode = (event.target as HTMLInputElement).value
                this.clearFieldErrors('code')
              }}
              @keydown=${(event: KeyboardEvent) => {
                if (event.key === 'Enter') {
                  void this.submitEmail()
                }
              }}
              ?disabled=${this.savingEmail}
            />
            <button
              class="auth-code-btn"
              @click=${() => void this.sendEmailCode()}
              ?disabled=${this.sendingEmailCode || this.emailCodeCooldown > 0 || this.savingEmail}
            >
              ${this.emailCodeButtonText}
            </button>
          </div>
          ${codeError ? html`<span class="auth-field-error">${codeError}</span>` : nothing}
        </div>

        <button
          class="auth-submit${this.savingEmail ? ' auth-submit--loading' : ''}"
          @click=${() => void this.submitEmail()}
          ?disabled=${this.savingEmail}
        >
          ${this.savingEmail ? '提交中...' : '确认修改'}
        </button>

        <p class="auth-footer-link">
          <button class="auth-text-btn" @click=${() => this.close()}>取消</button>
        </p>
      </div>
    `
  }

  render() {
    if (!this.visible) return nothing

    const content =
      this.dialog === 'nickname'
        ? this.renderNicknamePanel()
        : this.dialog === 'password'
          ? this.renderPasswordPanel()
          : this.renderEmailPanel()

    return html`
      <div
        class="auth-backdrop"
        @click=${(event: MouseEvent) => {
          if (event.target === event.currentTarget) {
            this.close()
          }
        }}
        role="dialog"
        aria-modal="true"
        aria-label="账户编辑弹窗"
      >
        <div class="auth-modal account-editor-modal" @click=${(event: MouseEvent) => event.stopPropagation()}>
          ${this.renderBrand()}

          <div class="auth-modal-form">
            <button class="auth-close-btn" @click=${() => this.close()} aria-label="关闭">
              ${iconX}
            </button>
            ${content}
          </div>
        </div>
      </div>
    `
  }
}
