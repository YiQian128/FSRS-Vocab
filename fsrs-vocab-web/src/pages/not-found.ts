import { LitElement, html } from 'lit'
import { customElement } from 'lit/decorators.js'
import { navigate } from '../router'

@customElement('page-not-found')
export class PageNotFound extends LitElement {
  createRenderRoot() {
    return this
  }

  render() {
    return html`
      <section class="not-found-page">
        <svg width="120" height="100" viewBox="0 0 120 100" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
          <circle cx="60" cy="40" r="22" stroke="var(--c-border)" stroke-width="3"/>
          <circle cx="52" cy="36" r="3" fill="var(--c-text-3)"/>
          <circle cx="68" cy="36" r="3" fill="var(--c-text-3)"/>
          <path d="M50 48 Q60 43 70 48" stroke="var(--c-text-3)" stroke-width="2.5" stroke-linecap="round" fill="none"/>
          <path d="M20 70 Q60 55 100 70" stroke="var(--c-border)" stroke-width="2.5" stroke-linecap="round" fill="none" stroke-dasharray="5 3"/>
          <circle cx="20" cy="70" r="4" fill="var(--c-border)"/>
          <circle cx="100" cy="70" r="4" fill="var(--c-border)"/>
        </svg>

        <div class="not-found-num">404</div>
        <h1 class="not-found-title">页面不存在</h1>
        <p class="not-found-sub">页面可能已删除或链接有误</p>

        <button class="not-found-btn" @click=${() => navigate('/')}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
            <path d="M19 12H5M12 5l-7 7 7 7"/>
          </svg>
          返回首页
        </button>
      </section>
    `
  }
}
