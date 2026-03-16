import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/app-header'
import '../components/account-editor-modal'
import { appStore } from '../state/store'
import { actions } from '../state/actions'
import { iconChevronRight, iconSettings, iconUserCog } from '../utils/icons'
import { THEME_STORAGE_KEY } from '../utils/theme'

type EditorDialog = 'nickname' | 'password' | 'email'

@customElement('page-account-settings')
export class PageAccountSettings extends LitElement {
  @state() private profile = appStore.getState().auth.profile

  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.profile = state.auth.profile
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  private openAccountEditor(dialog: EditorDialog) {
    this.dispatchEvent(new CustomEvent('open-account-editor', {
      bubbles: true,
      composed: true,
      detail: { dialog }
    }))
  }

  private confirmClearCache() {
    actions.showModal(
      '清除本地缓存',
      '这会移除当前浏览器里的本地缓存数据，页面随后会自动刷新。确定继续吗？',
      [
        { label: '取消', action: () => actions.closeModal(), variant: 'ghost' },
        {
          label: '确认清除',
          action: () => {
            actions.closeModal()
            const theme = localStorage.getItem(THEME_STORAGE_KEY)
            localStorage.clear()
            if (theme) {
              localStorage.setItem(THEME_STORAGE_KEY, theme)
            }
            window.location.reload()
          },
          variant: 'primary'
        }
      ]
    )
  }

  private confirmDeleteAccount() {
    actions.showModal(
      '确认注销账号',
      '此操作不可撤销，所有账户数据都会被永久删除。确定继续吗？',
      [
        { label: '取消', action: () => actions.closeModal(), variant: 'ghost' },
        {
          label: '确认注销',
          action: () => {
            actions.closeModal()
            actions.addToast('注销账号功能暂未开放，请联系管理员处理', 'info')
          },
          variant: 'danger'
        }
      ]
    )
  }

  render() {
    const nickname = this.profile?.nickname ?? '未设置昵称'
    const email = this.profile?.email ?? '未绑定邮箱'

    return html`
      <div class="account-settings-page">
        <app-header title="账户设置" back-href="/account"></app-header>

        <div class="account-settings-shell">
          <article class="account-settings-panel">
            <div class="account-settings-panel-head">
              <span class="account-settings-panel-icon">${iconUserCog}</span>
              <div class="account-settings-panel-copy">
                <h2 class="account-settings-panel-title">个人资料</h2>
                <p class="account-settings-panel-desc">查看昵称和当前绑定邮箱。</p>
              </div>
            </div>

            <div class="account-settings-list">
              <button class="account-settings-item" @click=${() => this.openAccountEditor('nickname')}>
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">昵称</span>
                  <span class="account-settings-item-desc">用于页面展示和个人资料识别。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-value">${nickname}</span>
                  <span class="account-settings-item-arrow">${iconChevronRight}</span>
                </span>
              </button>

              <div class="account-settings-item account-settings-item--static">
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">当前邮箱</span>
                  <span class="account-settings-item-desc">登录账号和验证码通知都会使用这个邮箱。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-value account-settings-item-value--muted">${email}</span>
                </span>
              </div>
            </div>
          </article>

          <article class="account-settings-panel">
            <div class="account-settings-panel-head">
              <span class="account-settings-panel-icon">${iconSettings}</span>
              <div class="account-settings-panel-copy">
                <h2 class="account-settings-panel-title">安全与登录</h2>
                <p class="account-settings-panel-desc">管理密码和绑定邮箱等账户安全操作。</p>
              </div>
            </div>

            <div class="account-settings-list">
              <button class="account-settings-item" @click=${() => this.openAccountEditor('password')}>
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">修改密码</span>
                  <span class="account-settings-item-desc">更新当前账户的登录密码。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-arrow">${iconChevronRight}</span>
                </span>
              </button>

              <button class="account-settings-item" @click=${() => this.openAccountEditor('email')}>
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">修改邮箱</span>
                  <span class="account-settings-item-desc">仅支持更换为尚未注册的新邮箱。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-value account-settings-item-value--muted">${email}</span>
                  <span class="account-settings-item-arrow">${iconChevronRight}</span>
                </span>
              </button>
            </div>
          </article>

          <article class="account-settings-panel account-settings-panel--danger">
            <div class="account-settings-panel-head">
              <span class="account-settings-panel-icon account-settings-panel-icon--danger">${iconSettings}</span>
              <div class="account-settings-panel-copy">
                <h2 class="account-settings-panel-title">数据与账户</h2>
                <p class="account-settings-panel-desc">处理本地缓存和账户注销等危险操作。</p>
              </div>
            </div>

            <div class="account-settings-list">
              <button class="account-settings-item" @click=${() => this.confirmClearCache()}>
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">清除本地缓存</span>
                  <span class="account-settings-item-desc">移除本地缓存数据并刷新页面。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-arrow">${iconChevronRight}</span>
                </span>
              </button>

              <button class="account-settings-item account-settings-item--danger" @click=${() => this.confirmDeleteAccount()}>
                <span class="account-settings-item-main">
                  <span class="account-settings-item-title">注销账号</span>
                  <span class="account-settings-item-desc">永久删除账户和所有关联数据，此操作不可撤销。</span>
                </span>
                <span class="account-settings-item-side">
                  <span class="account-settings-item-arrow">${iconChevronRight}</span>
                </span>
              </button>
            </div>
          </article>

          <p class="account-settings-footer">本地版本 v${__APP_VERSION__}</p>
        </div>

        <account-editor-modal></account-editor-modal>
      </div>
    `
  }
}
