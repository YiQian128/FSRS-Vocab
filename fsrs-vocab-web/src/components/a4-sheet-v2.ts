import { LitElement, html } from 'lit'
import { customElement, property, query, state } from 'lit/decorators.js'
import { packRects } from '../utils/a4'

export type A4WordItem = {
  wordId: number
  word: string
  coreMeaning: string
}

type PopupMeaningRow = {
  pos: string | null
  text: string
}

type WordRect = {
  x: number
  y: number
  w: number
  h: number
}

@customElement('a4-sheet-v2')
export class A4SheetV2 extends LitElement {
  @property({ attribute: false }) words: A4WordItem[] = []
  @property({ type: String }) mode: 'STEP' | 'FULL' = 'STEP'
  @property({ type: Number }) popupSeconds = 3
  @property({ type: Boolean }) reusePositions = false
  @property({ type: Number }) layoutTrigger = 0
  @property({ attribute: false }) popupMap: Record<number, string> = {}

  @state() private positions: WordRect[] = []
  @state() private revealedCount = 0
  @state() private activePopupId: number | null = null
  @query('.a4-paper') private paper!: HTMLElement

  private resizeObserver?: ResizeObserver
  private popupTimer?: number
  private clickTimer?: number
  private lastTap: { id: number; ts: number } | null = null
  private hoveredWordId: number | null = null
  private layoutRaf = 0
  private resizeRaf = 0
  private lastLayoutBounds: { width: number; height: number } | null = null
  private lastWordsKey = ''

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.resizeObserver = new ResizeObserver(() => {
      if (this.resizeRaf) cancelAnimationFrame(this.resizeRaf)
      this.resizeRaf = requestAnimationFrame(() => {
        this.resizeRaf = 0
        this.layoutPositions()
      })
    })
  }

  disconnectedCallback() {
    if (this.layoutRaf) cancelAnimationFrame(this.layoutRaf)
    if (this.resizeRaf) cancelAnimationFrame(this.resizeRaf)
    if (this.popupTimer) window.clearTimeout(this.popupTimer)
    if (this.clickTimer) window.clearTimeout(this.clickTimer)
    this.layoutRaf = 0
    this.resizeRaf = 0
    this.popupTimer = undefined
    this.clickTimer = undefined
    this.resizeObserver?.disconnect()
    this.resizeObserver = undefined
    super.disconnectedCallback()
  }

  firstUpdated() {
    if (this.paper) this.resizeObserver?.observe(this.paper)
    if (this.layoutRaf) cancelAnimationFrame(this.layoutRaf)
    this.layoutRaf = requestAnimationFrame(() => {
      this.layoutRaf = 0
      this.resetReveal()
      this.layoutPositions()
    })
  }

  updated(changed: Map<string, unknown>) {
    const runLayout =
      changed.has('words') ||
      (changed.has('reusePositions') && !this.reusePositions) ||
      changed.has('layoutTrigger')
    const wordsKey = this.words.map((word) => word.wordId).join(',')
    const wordsActuallyChanged = this.lastWordsKey !== wordsKey
    if (changed.has('words')) this.lastWordsKey = wordsKey
    const runReveal = changed.has('mode') || (changed.has('words') && wordsActuallyChanged)
    if (!runLayout && !runReveal) return

    if (this.layoutRaf) cancelAnimationFrame(this.layoutRaf)
    this.layoutRaf = requestAnimationFrame(() => {
      this.layoutRaf = 0
      if (runReveal) this.resetReveal()
      if (runLayout) this.layoutPositions()
    })
  }

  private resetReveal() {
    this.revealedCount = this.mode === 'FULL' ? this.words.length : 0
    this.activePopupId = null
    this.hoveredWordId = null
    this.dispatchEvent(
      new CustomEvent('reveal-change', {
        detail: this.revealedCount,
        bubbles: true,
        composed: true
      })
    )
  }

  private measureSizes() {
    const ctx = document.createElement('canvas').getContext('2d')
    if (!ctx) return this.words.map(() => ({ w: 92, h: 40 }))
    const fontSize = this.paper
      ? Math.max(20, Math.min(40, this.paper.clientWidth * 0.046))
      : 20
    ctx.font = `600 ${fontSize}px "Times New Roman", Georgia, serif`
    return this.words.map((word) => {
      const metrics = ctx.measureText(word.word)
      const width = Math.min(metrics.width + fontSize * 1.4, 360)
      const height = Math.max(40, Math.round(fontSize * 1.76))
      return { w: Math.max(92, width), h: height }
    })
  }

  private remapPositions(bounds: { width: number; height: number }, sizes: { w: number; h: number }[]) {
    const prev = this.lastLayoutBounds
    if (!prev) return packRects(bounds, sizes, 160)
    const scaleX = prev.width > 0 ? bounds.width / prev.width : 1
    const scaleY = prev.height > 0 ? bounds.height / prev.height : 1

    return sizes.map((size, index) => {
      const current = this.positions[index]
      if (!current) {
        return {
          x: Math.max(0, bounds.width - size.w),
          y: Math.max(0, bounds.height - size.h),
          w: size.w,
          h: size.h
        }
      }

      const maxX = Math.max(0, bounds.width - size.w)
      const maxY = Math.max(0, bounds.height - size.h)
      return {
        x: Math.min(maxX, Math.max(0, current.x * scaleX)),
        y: Math.min(maxY, Math.max(0, current.y * scaleY)),
        w: size.w,
        h: size.h
      }
    })
  }

  private layoutPositions() {
    if (!this.paper) return
    const bounds = {
      width: this.paper.clientWidth,
      height: this.paper.clientHeight
    }
    const sizes = this.measureSizes()
    const canReuseMappedLayout =
      this.reusePositions &&
      this.positions.length === this.words.length &&
      !!this.lastLayoutBounds

    this.positions = canReuseMappedLayout
      ? this.remapPositions(bounds, sizes)
      : packRects(bounds, sizes, 160)
    this.lastLayoutBounds = bounds
  }

  private clearPopupTimer() {
    if (!this.popupTimer) return
    window.clearTimeout(this.popupTimer)
    this.popupTimer = undefined
  }

  private schedulePopupHide(wordId: number) {
    this.clearPopupTimer()
    this.popupTimer = window.setTimeout(() => {
      if (this.hoveredWordId === wordId) return
      if (this.activePopupId === wordId) this.activePopupId = null
      this.popupTimer = undefined
    }, Math.max(1, this.popupSeconds) * 1000)
  }

  private showPopup(wordId: number) {
    this.clearPopupTimer()
    this.activePopupId = wordId
    if (this.hoveredWordId !== wordId) this.schedulePopupHide(wordId)
  }

  private handlePaperClick(e: MouseEvent) {
    if (this.mode !== 'STEP') return
    if ((e.target as HTMLElement).closest('.a4-word')) return
    this.activePopupId = null
    this.hoveredWordId = null
    if (this.revealedCount < this.words.length) {
      this.revealedCount += 1
      this.dispatchEvent(
        new CustomEvent('reveal-change', {
          detail: this.revealedCount,
          bubbles: true,
          composed: true
        })
      )
    }
    this.dispatchEvent(new CustomEvent('paper-click', { bubbles: true, composed: true }))
  }

  private handleWordEnter(wordId: number) {
    this.hoveredWordId = wordId
    if (this.activePopupId === wordId) this.clearPopupTimer()
  }

  private handleWordLeave(wordId: number) {
    if (this.hoveredWordId === wordId) this.hoveredWordId = null
    if (this.activePopupId === wordId) this.schedulePopupHide(wordId)
  }

  private handleWordTap(word: A4WordItem) {
    const now = Date.now()
    if (this.lastTap && this.lastTap.id === word.wordId && now - this.lastTap.ts < 350) {
      this.lastTap = null
      if (this.clickTimer) {
        window.clearTimeout(this.clickTimer)
        this.clickTimer = undefined
      }
      this.dispatchEvent(
        new CustomEvent('word-dblclick', { detail: word, bubbles: true, composed: true })
      )
      return
    }

    this.lastTap = { id: word.wordId, ts: now }
    this.clickTimer = window.setTimeout(() => {
      this.clickTimer = undefined
      this.showPopup(word.wordId)
      this.dispatchEvent(
        new CustomEvent('word-click', { detail: word, bubbles: true, composed: true })
      )
    }, 220)
  }

  private togglePopupPause(wordId: number) {
    if (this.activePopupId !== wordId) return
    if (this.popupTimer) this.clearPopupTimer()
    else this.activePopupId = null
  }

  private formatPopupMeanings(raw: string): PopupMeaningRow[] {
    const text = raw.replace(/\s+/g, ' ').trim()
    if (!text) return [{ pos: null, text: '暂无释义' }]

    const posPattern = /\b(adj|adv|n|v|vt|vi|prep|pron|conj|int|num|art|aux|modal)\./gi
    const matches = Array.from(text.matchAll(posPattern))
    if (matches.length === 0) return [{ pos: null, text }]

    const rows: PopupMeaningRow[] = []
    for (let i = 0; i < matches.length; i += 1) {
      const match = matches[i]
      const pos = match[0]
      const start = match.index ?? 0
      const contentStart = start + pos.length
      const end = i + 1 < matches.length ? (matches[i + 1].index ?? text.length) : text.length
      const body = text
        .slice(contentStart, end)
        .replace(/^[\s;；、,，:：]+/, '')
        .trim()
      if (!body) continue
      rows.push({ pos, text: body })
    }

    return rows.length > 0 ? rows : [{ pos: null, text }]
  }

  private getPopupPlacement(pos: WordRect) {
    const bounds = this.lastLayoutBounds
    if (!bounds) return 'a4-popup--below'

    const classes = ['a4-popup--below']
    const centerX = pos.x + pos.w / 2
    const centerY = pos.y + pos.h / 2
    if (centerY > bounds.height * 0.72) classes[0] = 'a4-popup--above'
    if (centerX < bounds.width * 0.22) classes.push('a4-popup--left')
    else if (centerX > bounds.width * 0.78) classes.push('a4-popup--right')
    return classes.join(' ')
  }

  private getPopupWidth(rows: PopupMeaningRow[]) {
    const ctx = document.createElement('canvas').getContext('2d')
    const bounds = this.lastLayoutBounds
    const availableWidth = Math.max(240, Math.min(720, (bounds?.width ?? window.innerWidth) - 40))
    if (!ctx) return availableWidth

    const fontSize = this.paper
      ? Math.max(16, Math.min(20, this.paper.clientWidth * 0.018))
      : 18
    ctx.font = `500 ${fontSize}px "Noto Sans SC", "Microsoft YaHei", sans-serif`
    const widest = rows.reduce((max, row) => {
      const content = `${row.pos ? `${row.pos} ` : ''}${row.text}`
      return Math.max(max, ctx.measureText(content).width)
    }, 0)

    return Math.min(availableWidth, Math.ceil(widest + 78))
  }

  private renderWord(word: A4WordItem, index: number) {
    if (index >= this.revealedCount) return null
    const pos = this.positions[index] || { x: 0, y: 0, w: 92, h: 40 }
    const style = `left:${pos.x}px; top:${pos.y}px; width:${pos.w}px; height:${pos.h}px;`
    const popupRows = this.formatPopupMeanings(
      this.popupMap[word.wordId] || word.coreMeaning || '暂无释义'
    )
    const popupPlacement = this.getPopupPlacement(pos)
    const popupWidth = this.getPopupWidth(popupRows)

    return html`
      <div
        class="a4-word ${this.activePopupId === word.wordId ? 'is-popup-open' : ''}"
        style=${style}
        @click=${() => this.handleWordTap(word)}
        @dblclick=${() =>
          this.dispatchEvent(
            new CustomEvent('word-dblclick', { detail: word, bubbles: true, composed: true })
          )}
        @mouseenter=${() => this.handleWordEnter(word.wordId)}
        @mouseleave=${() => this.handleWordLeave(word.wordId)}
        @keydown=${(e: KeyboardEvent) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault()
            this.handleWordTap(word)
          }
        }}
        role="button"
        tabindex="0"
      >
        ${word.word}
        ${this.activePopupId === word.wordId
          ? html`
              <div
                class="a4-popup ${popupPlacement}"
                style=${`width:${popupWidth}px; max-width:${popupWidth}px;`}
                @click=${(e: Event) => {
                  e.stopPropagation()
                  this.togglePopupPause(word.wordId)
                }}
                role="button"
                tabindex="0"
                title="点击暂停或关闭"
              >
                ${popupRows.map(
                  (row) => html`
                    <div class="a4-popup-row">
                      ${row.pos ? html`<span class="a4-popup-pos">${row.pos}</span>` : null}
                      <span class="a4-popup-text">${row.text}</span>
                    </div>
                  `
                )}
              </div>
            `
          : null}
      </div>
    `
  }

  render() {
    return html`
      <div class="a4-stage" @click=${this.handlePaperClick}>
        <div class="a4-paper">
          ${this.words.map((word, index) => this.renderWord(word, index))}
          ${this.mode === 'STEP' && this.revealedCount < this.words.length
            ? html`<div class="a4-hint">点击空白处出现下一个单词</div>`
            : null}
        </div>
      </div>
    `
  }
}
