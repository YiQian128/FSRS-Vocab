import { LitElement } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { html, unsafeStatic } from 'lit/static-html.js'
import { appStore } from './state/store'
import { initRouter } from './router'
import './components/app-toast'
import './components/app-modal'
import './components/app-drawer'
import './components/app-nav'
import './components/auth-modal'

@customElement('app-root')
export class AppRoot extends LitElement {
  @state() private route = appStore.getState().ui.route
  @state() private layout = appStore.getState().ui.route?.layout ?? 'auth'
  @state() private transition = appStore.getState().ui.routeTransition
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.route = state.ui.route
      this.layout = state.ui.route?.layout ?? 'auth'
      this.transition = state.ui.routeTransition
    })
    initRouter()
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  render() {
    if (!this.route) {
      return html`
        <div class="app-shell" data-layout=${this.layout} data-transition=${this.transition || ''}>
          <main class="app-main">
            <div class="center">
              <h2>加载中</h2>
              <p class="muted">正在准备页面资源…</p>
            </div>
          </main>
          <app-toast></app-toast>
          <app-modal></app-modal>
          <app-drawer></app-drawer>
        </div>
      `
    }

    const View = unsafeStatic(this.route.component)
    const hasNav = Boolean(this.route?.nav)
    return html`
      <div class="app-shell" data-layout=${this.layout} data-transition=${this.transition || ''} data-has-nav=${hasNav ? 'true' : 'false'}>
        ${hasNav ? html`<app-nav></app-nav>` : null}
        <main class="app-main ${hasNav ? 'has-nav' : ''}">
          <${View}></${View}>
        </main>
        <app-toast></app-toast>
        <app-modal></app-modal>
        <app-drawer></app-drawer>
        <auth-modal></auth-modal>
      </div>
    `
  }
}
