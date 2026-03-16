import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import { appStore } from '../state/store'
import { actions } from '../state/actions'

@customElement('app-toast')
export class AppToast extends LitElement {
  @state() private toasts = appStore.getState().ui.toasts
  private timers = new Map<string, number>()
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.toasts = state.ui.toasts
      this.setupTimers()
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    for (const timer of this.timers.values()) {
      window.clearTimeout(timer)
    }
    this.timers.clear()
    super.disconnectedCallback()
  }

  private setupTimers() {
    for (const toast of this.toasts) {
      if (this.timers.has(toast.id)) continue
      const timer = window.setTimeout(() => {
        actions.removeToast(toast.id)
        this.timers.delete(toast.id)
      }, toast.duration)
      this.timers.set(toast.id, timer)
    }
  }

  render() {
    return html`
      <div class="toast-stack" aria-live="polite">
        ${this.toasts.map(
          (toast) => html`
            <div class="toast ${toast.level}">
              <span>${toast.message}</span>
              <button class="toast-close" @click=${() => actions.removeToast(toast.id)} aria-label="关闭提示">
                ✕
              </button>
            </div>
          `
        )}
      </div>
    `
  }
}
