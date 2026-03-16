import { LitElement, html } from 'lit'
import { customElement, property, state } from 'lit/decorators.js'
import { styleMap } from 'lit/directives/style-map.js'

@customElement('virtual-list')
export class VirtualList<T> extends LitElement {
  @property({ attribute: false }) items: T[] = []
  @property({ type: Number }) itemHeight = 56
  @property({ type: Number }) overscan = 6
  @property({ attribute: false }) renderItem?: (item: T, index: number) => unknown

  @state() private start = 0
  @state() private end = 0
  private updateRaf: number | null = null

  createRenderRoot() {
    return this
  }

  firstUpdated() {
    this.scheduleRangeUpdate()
  }

  disconnectedCallback() {
    if (this.updateRaf) {
      window.cancelAnimationFrame(this.updateRaf)
      this.updateRaf = null
    }
    super.disconnectedCallback()
  }

  updated(changed: Map<string, unknown>) {
    if (changed.has('items') || changed.has('itemHeight') || changed.has('overscan')) {
      const viewport = this.querySelector('.virtual-viewport') as HTMLElement | null
      this.scheduleRangeUpdate(viewport?.scrollTop ?? 0)
    }
  }

  private updateRange(scrollTop = 0) {
    const viewport = this.getViewportHeight()
    const visibleCount = Math.ceil(viewport / this.itemHeight)
    const start = Math.max(0, Math.floor(scrollTop / this.itemHeight) - this.overscan)
    const end = Math.min(this.items.length, start + visibleCount + this.overscan * 2)
    this.start = start
    this.end = end
  }

  private scheduleRangeUpdate(scrollTop = 0) {
    if (this.updateRaf) {
      window.cancelAnimationFrame(this.updateRaf)
    }
    this.updateRaf = window.requestAnimationFrame(() => {
      this.updateRaf = null
      this.updateRange(scrollTop)
    })
  }

  private getViewportHeight() {
    const el = this.querySelector('.virtual-viewport') as HTMLElement | null
    return el?.clientHeight || 0
  }

  private onScroll(e: Event) {
    const target = e.currentTarget as HTMLElement
    this.updateRange(target.scrollTop)
  }

  render() {
    const totalHeight = this.items.length * this.itemHeight
    const visible = this.items.slice(this.start, this.end)
    return html`
      <div class="virtual-viewport" @scroll=${this.onScroll}>
        <div class="virtual-spacer" style=${styleMap({ height: `${totalHeight}px` })}>
          ${visible.map((item, index) => {
            const actualIndex = this.start + index
            const translateY = actualIndex * this.itemHeight
            return html`
              <div class="virtual-row" style=${styleMap({ transform: `translateY(${translateY}px)` })}>
                ${this.renderItem ? this.renderItem(item, actualIndex) : ''}
              </div>
            `
          })}
        </div>
      </div>
    `
  }
}
