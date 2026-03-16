import { LitElement, html } from 'lit'
import { customElement, property } from 'lit/decorators.js'
import { navigate } from '../router'
import { iconArrowLeft } from '../utils/icons'

@customElement('app-header')
export class AppHeader extends LitElement {
  @property({ type: String }) title = ''
  @property({ type: String, attribute: 'back-href' }) backHref = ''
  @property({ attribute: false }) rightContent: unknown = null

  createRenderRoot() {
    return this
  }

  private onBack() {
    if (this.backHref) {
      navigate(this.backHref)
    } else if (window.history.length > 1) {
      window.history.back()
    } else {
      navigate('/')
    }
  }

  render() {
    const rightContent =
      this.rightContent == null
        ? html`<span class="page-header-spacer" aria-hidden="true"></span>`
        : html`<div class="page-header-right">${this.rightContent}</div>`

    return html`
      <header class="page-header">
        ${this.backHref
          ? html`
              <button class="back-btn" @click=${() => this.onBack()} aria-label="返回">
                ${iconArrowLeft}
                <span class="back-btn-label">返回</span>
              </button>
            `
          : html`<span></span>`}

        <h2>${this.title}</h2>

        ${rightContent}
      </header>
    `
  }
}
