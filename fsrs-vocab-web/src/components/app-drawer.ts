import { LitElement, html } from 'lit'
import { customElement, state, query } from 'lit/decorators.js'
import { appStore } from '../state/store'
import { actions } from '../state/actions'
import type { WordDetailResp } from '../types'

@customElement('app-drawer')
export class AppDrawer extends LitElement {
  @state() private drawer = appStore.getState().ui.drawer
  @query('dialog') private dialog!: HTMLDialogElement
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.drawer = state.ui.drawer
    })
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  updated() {
    if (!this.dialog) return
    // 仅当组件与 dialog 均在 document 中时才操作，避免路由/条件渲染后旧节点已脱离文档
    if (!this.isConnected || !this.dialog.isConnected) return
    if (this.drawer && !this.dialog.open) {
      // 推迟到下一帧，确保新渲染的 dialog 已挂载后再 showModal
      requestAnimationFrame(() => {
        if (this.isConnected && this.dialog?.isConnected && this.drawer && !this.dialog.open) {
          this.dialog.showModal()
        }
      })
    }
    if (!this.drawer && this.dialog.open) {
      this.dialog.close()
    }
  }

  private onCancel(event: Event) {
    event.preventDefault()
    actions.closeDrawer()
  }

  private renderWordDetail(payload: WordDetailResp) {
    return html`
      <div class="drawer-section">
        <h3>${payload.word ?? '—'}</h3>
        <p class="muted">${payload.phoneticUs ?? ''} · ${payload.phoneticUk ?? ''}</p>
        <p class="detail-meaning">${payload.fullMeaning ?? payload.coreMeaning ?? '—'}</p>
      </div>
      <div class="drawer-section">
        <h4>真题释义</h4>
        <p>${payload.examMeaning || payload.coreMeaning}</p>
      </div>
      <div class="drawer-section">
        <h4>词根词缀</h4>
        <p>${payload.morpheme || '—'}</p>
      </div>
      <div class="drawer-section">
        <h4>例句</h4>
        <p>${payload.examExamples || payload.extraExamples || '—'}</p>
      </div>
      <div class="drawer-section">
        <h4>词源故事</h4>
        <p>${payload.etymologyStory || '—'}</p>
      </div>
      <div class="drawer-section">
        <h4>搭配与变形</h4>
        <p>${payload.collocations || '—'}</p>
        <p>${payload.inflections || '—'}</p>
      </div>
      <div class="drawer-section">
        <h4>同反义/派生</h4>
        <p>${payload.derivSynAnt || '—'}</p>
      </div>
    `
  }

  render() {
    if (!this.drawer) {
      return html`<dialog></dialog>`
    }
    return html`
      <dialog class="app-drawer" @cancel=${this.onCancel}>
        <header>
          <h3>${this.drawer.title}</h3>
          <button class="icon-btn" @click=${() => actions.closeDrawer()} aria-label="关闭详情">✕</button>
        </header>
        <div class="drawer-content">
          ${this.drawer.type === 'word-detail'
            ? this.renderWordDetail(this.drawer.payload as WordDetailResp)
            : null}
        </div>
      </dialog>
    `
  }
}
