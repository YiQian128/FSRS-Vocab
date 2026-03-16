import { LitElement, html, type TemplateResult } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { appStore, type AppState } from '../state/store'
import { navigate } from '../router'
import { clearSession } from '../utils/session'
import {
  iconLayoutGrid,
  iconBarChart2,
  iconSettings,
  iconLogOut,
  iconUser,
  iconChevronRight,
} from '../utils/icons'

type MobileNavItem = {
  path: string
  label: string
  icon: TemplateResult
  requiresAuth?: boolean
  onClick?: () => void
}

@customElement('app-nav')
export class AppNav extends LitElement {
  @state() private path = ''
  @state() private layout = 'default'
  @state() private token: string | null = null
  @state() private profile: { userId: number; email: string; nickname: string } | null = null
  @state() private menuOpen = false

  private closeTimer: ReturnType<typeof setTimeout> | null = null
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.sync(appStore.getState())
    this.unsubscribe = appStore.subscribe((state) => this.sync(state))
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    if (this.closeTimer) clearTimeout(this.closeTimer)
    super.disconnectedCallback()
  }

  private sync(state: AppState) {
    this.path = state.ui.route?.path ?? '/'
    this.layout = state.ui.route?.layout ?? 'default'
    this.token = state.auth.token
    this.profile = state.auth.profile
  }

  private isStudy() {
    return this.path.startsWith('/study')
  }

  private isImmersive() {
    return this.layout === 'immersive'
  }

  private isActive(path: string) {
    if (path === '/') return this.path === '/' || this.path === '/home'
    if (path === '/my-content') return this.path.startsWith('/my-content') || this.path.startsWith('/list')
    return this.path.startsWith(path)
  }

  private avatarLetter() {
    return (this.profile?.nickname?.[0] ?? this.profile?.email?.[0] ?? '?').toUpperCase()
  }

  private openMenu = () => {
    if (this.closeTimer) clearTimeout(this.closeTimer)
    this.menuOpen = true
  }

  private closeMenuDelayed = () => {
    this.closeTimer = setTimeout(() => {
      this.menuOpen = false
    }, 150)
  }

  private keepMenu = () => {
    if (this.closeTimer) clearTimeout(this.closeTimer)
  }

  private goto(path: string) {
    this.menuOpen = false
    navigate(path)
  }

  private logout = () => {
    this.menuOpen = false
    void clearSession({ redirectHome: true })
  }

  private openAuthModal = () => {
    this.dispatchEvent(new CustomEvent('open-auth-modal', { bubbles: true, composed: true }))
  }

  private gotoOrPromptAuth(item: MobileNavItem) {
    if (item.onClick) {
      item.onClick()
      return
    }
    if (item.requiresAuth && !this.token) {
      this.openAuthModal()
      return
    }
    this.goto(item.path)
  }

  private getMobileTabs(): MobileNavItem[] {
    return [
      { path: '/my-content', label: '内容', icon: iconLayoutGrid, requiresAuth: true },
      { path: '/dashboard', label: '仪表盘', icon: iconBarChart2, requiresAuth: true },
      { path: '/settings', label: '设置', icon: iconSettings, requiresAuth: true }
    ]
  }

  render() {
    const isStudy = this.isStudy()
    const isImmersive = this.isImmersive()
    const loggedIn = !!this.token
    const showDesktopChrome = isImmersive && !isStudy

    return html`
      <nav
        class="app-nav${isStudy ? ' app-nav--hidden' : ''}${isImmersive ? ' app-nav--immersive' : ''}"
        style=${`--app-nav-count:${this.getMobileTabs().length}`}
        aria-label="主导航"
      >
        ${this.getMobileTabs().map((item) => this.renderTab(item))}
      </nav>

      ${showDesktopChrome
        ? html`
            <div class="topnav-logo-wrap topnav--home">
              <button class="topnav-logo" @click=${() => this.goto('/')} aria-label="返回首页">
                <span class="topnav-logo-icon" aria-hidden="true"></span>
                <span class="topnav-logo-text">FSRS Vocab</span>
              </button>
            </div>

            <div
              class="topnav-avatar-wrap topnav--home"
              @mouseenter=${this.openMenu}
              @mouseleave=${this.closeMenuDelayed}
            >
              ${loggedIn
                ? html`
                    <button class="topnav-avatar" aria-label="账户菜单" aria-expanded=${this.menuOpen}>
                      <span class="topnav-avatar-letter">${this.avatarLetter()}</span>
                    </button>
                    ${this.menuOpen ? this.renderDropdown() : ''}
                  `
                : html`
                    <button class="topnav-login-btn" @click=${this.openAuthModal} aria-label="登录或注册">
                      登录&nbsp;/&nbsp;注册
                    </button>
                  `}
            </div>
          `
        : ''}
    `
  }

  private renderTab(item: MobileNavItem) {
    const active = this.isActive(item.path)
    const locked = Boolean(item.requiresAuth && !this.token)
    return html`
      <button
        class="nav-item${active ? ' active' : ''}"
        @click=${() => this.gotoOrPromptAuth(item)}
        aria-label=${locked ? `${item.label}，需要登录` : item.label}
        aria-current=${active ? 'page' : 'false'}
        aria-disabled=${locked ? 'true' : 'false'}
      >
        <span class="nav-icon">${item.icon}</span>
        <span class="nav-label">${item.label}</span>
      </button>
    `
  }

  private renderDropdown() {
    return html`
      <div
        class="topnav-dropdown"
        @mouseenter=${this.keepMenu}
        @mouseleave=${this.closeMenuDelayed}
        role="menu"
      >
        <button class="dropdown-user" @click=${() => this.goto('/account')} role="menuitem">
          <span class="dropdown-avatar-sm">${this.avatarLetter()}</span>
          <span class="dropdown-info">
            <span class="dropdown-name">${this.profile?.nickname ?? '-'}</span>
            <span class="dropdown-email">${this.profile?.email ?? ''}</span>
          </span>
          <span class="dropdown-chevron">${iconChevronRight}</span>
        </button>

        <hr class="dropdown-divider" />

        ${this.renderMenuItem('/my-content', '我的内容', iconLayoutGrid)}
        ${this.renderMenuItem('/dashboard', '仪表盘', iconBarChart2)}
        ${this.renderMenuItem('/settings', '设置', iconSettings)}

        <hr class="dropdown-divider" />

        ${this.renderMenuItem('/account', '账户', iconUser)}

        <button class="dropdown-item dropdown-item--danger" @click=${this.logout} role="menuitem">
          <span class="dropdown-item-icon">${iconLogOut}</span>
          <span>退出登录</span>
        </button>
      </div>
    `
  }

  private renderMenuItem(path: string, label: string, icon: TemplateResult) {
    const active = this.isActive(path)
    return html`
      <button
        class="dropdown-item${active ? ' dropdown-item--active' : ''}"
        @click=${() => this.goto(path)}
        role="menuitem"
      >
        <span class="dropdown-item-icon">${icon}</span>
        <span>${label}</span>
      </button>
    `
  }
}
