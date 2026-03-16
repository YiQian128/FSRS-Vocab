import { LitElement, html } from 'lit'
import { customElement, state, query } from 'lit/decorators.js'
import { appStore } from '../state/store'
import { actions } from '../state/actions'

@customElement('app-modal')
export class AppModal extends LitElement {
  @state() private modal = appStore.getState().ui.modal
  @query('dialog') private dialog!: HTMLDialogElement
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.modal = state.ui.modal
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  private syncDialogState() {
    if (!this.dialog || !this.dialog.isConnected) return
    if (this.modal && !this.dialog.open) {
      this.dialog.showModal()
      return
    }
    if (!this.modal && this.dialog.open) {
      this.dialog.close()
    }
  }

  firstUpdated() {
    this.syncDialogState()
  }

  updated() {
    this.syncDialogState()
  }

  private onCancel(event: Event) {
    if (this.modal?.blocking) {
      event.preventDefault()
      return
    }
    actions.closeModal()
  }

  render() {
    if (!this.modal) {
      return html`<dialog></dialog>`
    }
    return html`
      <dialog class="app-modal" @cancel=${this.onCancel}>
        <div class="modal-body">
          <h3>${this.modal.title}</h3>
          <p>${this.modal.message}</p>
        </div>
        <div class="modal-actions">
          ${this.modal.actions.map(
            (action) => html`
              <button class="btn ${action.variant || 'primary'}" @click=${() => action.action()}>
                ${action.label}
              </button>
            `
          )}
        </div>
      </dialog>
    `
  }
}
