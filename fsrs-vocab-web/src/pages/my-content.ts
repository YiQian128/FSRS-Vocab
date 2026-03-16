import { LitElement, html } from 'lit'
import { customElement, state } from 'lit/decorators.js'
import '../components/app-header'
import { appStore } from '../state/store'
import { navigate } from '../router'
import { iconBookOpen, iconChevronRight, iconList } from '../utils/icons'
import { fetchAllWordbookItems, summarizeWordbookItems } from '../utils/word-search'

type MyContentCounts = {
  newCount: number
  learningCount: number
  masteredCount: number
}

@customElement('page-my-content')
export class PageMyContent extends LitElement {
  @state() private wordbooks = appStore.getState().wordbook.list
  @state() private settings = appStore.getState().settings.data
  @state() private counts: MyContentCounts = {
    newCount: 0,
    learningCount: 0,
    masteredCount: 0
  }
  private lastWordbookId: number | null = null
  private loadToken = 0
  private unsubscribe?: () => void

  createRenderRoot() {
    return this
  }

  connectedCallback() {
    super.connectedCallback()
    this.unsubscribe = appStore.subscribe((state) => {
      this.wordbooks = state.wordbook.list
      this.settings = state.settings.data
      const nextWordbookId = state.settings.data?.currentWordbookId ?? state.wordbook.currentId ?? null
      if (nextWordbookId !== this.lastWordbookId) {
        this.lastWordbookId = nextWordbookId
        void this.loadCounts()
      }
    })
    this.lastWordbookId = this.currentWordbook?.id ?? null
    void this.loadCounts()
  }

  disconnectedCallback() {
    this.unsubscribe?.()
    this.unsubscribe = undefined
    super.disconnectedCallback()
  }

  private get currentWordbook() {
    const currentWordbookId =
      this.settings?.currentWordbookId ?? this.wordbooks.find((wordbook) => wordbook.current)?.id ?? null
    return this.wordbooks.find((wordbook) => wordbook.id === currentWordbookId) ?? null
  }

  private async loadCounts() {
    const wordbookId = this.currentWordbook?.id
    if (!wordbookId) {
      this.counts = { newCount: 0, learningCount: 0, masteredCount: 0 }
      return
    }

    const requestId = ++this.loadToken
    try {
      const items = await fetchAllWordbookItems(wordbookId)
      if (requestId !== this.loadToken) return
      this.counts = summarizeWordbookItems(items)
    } catch {
      if (requestId !== this.loadToken) return
      this.counts = { newCount: 0, learningCount: 0, masteredCount: 0 }
    }
  }

  render() {
    const currentWordbook = this.currentWordbook
    const totalWords = currentWordbook?.totalWords ?? 0
    const from = new URLSearchParams(window.location.search).get('from')
    const backHref = from === 'dashboard' ? '/dashboard' : '/'

    return html`
      <div class="my-content-page">
        <app-header title="我的内容" back-href=${backHref}></app-header>

        <section class="my-content-board">
          <section class="my-content-hero">
            <div class="my-content-hero-copy">
              <h1>${currentWordbook?.name ?? '当前词书概览'}</h1>
              <p class="my-content-subtitle">查看当前词书里未学习、学习中和已掌握的单词状态。</p>
            </div>
            <div class="my-content-stats">
              <div class="my-content-stat">
                <span class="my-content-stat-label">未学习单词</span>
                <strong>${this.counts.newCount}</strong>
              </div>
              <div class="my-content-stat">
                <span class="my-content-stat-label">已掌握单词</span>
                <strong>${this.counts.masteredCount}</strong>
              </div>
            </div>
          </section>

          <button type="button" class="my-content-item my-content-item--featured" @click=${() => navigate('/list?view=ALL')}>
            <div class="my-content-item-left">
              <span class="my-content-item-icon">${iconBookOpen}</span>
              <div class="my-content-item-copy">
                <span class="my-content-item-title">全部单词</span>
                <span class="my-content-item-desc">按词书顺序浏览当前词书的全部内容。</span>
              </div>
            </div>
            <div class="my-content-item-right">
              <span class="my-content-item-count">${totalWords}</span>
              ${iconChevronRight}
            </div>
          </button>

          <button type="button" class="my-content-item my-content-item--secondary" @click=${() => navigate('/list?view=LEARNING')}>
            <div class="my-content-item-left">
              <span class="my-content-item-icon">${iconList}</span>
              <div class="my-content-item-copy">
                <span class="my-content-item-title">FSRS 学习中</span>
                <span class="my-content-item-desc">只显示仍在学习或重新学习阶段、尚未稳定掌握的单词。</span>
              </div>
            </div>
            <div class="my-content-item-right">
              <span class="my-content-item-count">${this.counts.learningCount}</span>
              ${iconChevronRight}
            </div>
          </button>

          <button type="button" class="my-content-item my-content-item--secondary" @click=${() => navigate('/list?view=REVIEW')}>
            <div class="my-content-item-left">
              <span class="my-content-item-icon">${iconList}</span>
              <div class="my-content-item-copy">
                <span class="my-content-item-title">已掌握单词</span>
                <span class="my-content-item-desc">查看已进入稳定复习阶段、由 FSRS 判定已掌握的单词。</span>
              </div>
            </div>
            <div class="my-content-item-right">
              <span class="my-content-item-count">${this.counts.masteredCount}</span>
              ${iconChevronRight}
            </div>
          </button>
        </section>
      </div>
    `
  }
}
